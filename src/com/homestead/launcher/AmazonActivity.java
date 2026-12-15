/*
 * Homestead - a replacement home screen for Fire TV.
 * Copyright (C) 2026 Homestead contributors
 *
 * This program is free software: you can redistribute it and/or modify it under the terms
 * of the GNU General Public License as published by the Free Software Foundation, either
 * version 3 of the License, or (at your option) any later version. It is distributed in
 * the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied
 * warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details. You should have received a copy of the GNU General
 * Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.homestead.launcher;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

/**
 * Opens one of Amazon's own screens (its home, or the Appstore, which Fire OS 8 shows inside
 * Amazon's home app) while another launcher has the Home button. That launcher's watcher would
 * cover the screen at once, so its accessibility service is switched off first; the next Home
 * press (HomeRedirectService) switches it back on. Started by the shortcut apps in
 * tools/shortcut-apps (extra "target": "home" or "appstore").
 */
public class AmazonActivity extends Activity {

    private static final String TAG = "Homestead";
    static final String EXTRA_TARGET = "target";
    /** Long enough for the system to unbind the paused watcher before Amazon's screen shows. */
    private static final long OPEN_DELAY_MS = 400L;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        final Context app = getApplicationContext();
        final String target = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_TARGET);
        boolean paused = pauseOtherWatchers(app);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            public void run() { open(app, target); }
        }, paused ? OPEN_DELAY_MS : 0L);
        finish();
    }

    private static void open(Context c, String target) {
        Intent i;
        if ("appstore".equals(target)) {
            i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(new ComponentName(AppModel.APPSTORE_PKG,
                            AppModel.APPSTORE_PKG + ".launcher.AppstoreLauncherActivity"));
        } else {
            i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    .setPackage(AppModel.AMAZON_LAUNCHER);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            try {
                c.startActivity(i);
            } catch (ActivityNotFoundException e) {
                // Fire OS 7 has no AppstoreLauncherActivity: there the store has a home of its own.
                if (!"appstore".equals(target)) throw e;
                c.startActivity(new Intent().setClassName(AppModel.APPSTORE_PKG, AppModel.APPSTORE_HOME)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        } catch (Throwable t) {
            Log.w(TAG, "could not open Amazon's " + target + ": " + t);
            Toast.makeText(c, "Could not open it: " + t.getMessage(), Toast.LENGTH_LONG).show();
            resumeOtherWatchers(c);
        }
    }

    /** Switches off every accessibility service but ours, remembering them. True if any was on. */
    static boolean pauseOtherWatchers(Context c) {
        String mine = new ComponentName(c, HomeRedirectService.class).flattenToString();
        String now = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (now == null || now.length() == 0) return false;
        StringBuilder keep = new StringBuilder(), paused = new StringBuilder(Prefs.pausedWatchers(c));
        for (String s : now.split(":")) {
            if (s.length() == 0) continue;
            StringBuilder to = s.equals(mine) ? keep : paused;
            if (to == paused && (":" + paused + ":").contains(":" + s + ":")) continue;
            if (to.length() > 0) to.append(':');
            to.append(s);
        }
        if (paused.length() == 0) return false;
        try {
            Prefs.setPausedWatchers(c, paused.toString());
            Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, keep.toString());
            Log.i(TAG, "paused other home watchers for Amazon's screen: " + paused);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "could not pause the other home watchers: " + t);
            Prefs.setPausedWatchers(c, "");
            return false;
        }
    }

    /** Puts back what pauseOtherWatchers switched off. True if there was anything to restore. */
    static boolean resumeOtherWatchers(Context c) {
        String paused = Prefs.pausedWatchers(c);
        if (paused.length() == 0) return false;
        try {
            String now = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            StringBuilder list = new StringBuilder(now == null ? "" : now);
            for (String s : paused.split(":")) {
                if (s.length() == 0 || (":" + list + ":").contains(":" + s + ":")) continue;
                if (list.length() > 0) list.append(':');
                list.append(s);
            }
            Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, list.toString());
            Settings.Secure.putInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            Log.i(TAG, "home watchers back on: " + paused);
        } catch (Throwable t) {
            Log.w(TAG, "could not put the home watchers back: " + t);
        }
        Prefs.setPausedWatchers(c, "");
        return true;
    }
}
