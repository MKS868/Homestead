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
package com.homestead.shortcut;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

/**
 * A launcher entry of its own for one of Homestead's actions (launchers such as Couch TV list
 * one app per package). Its manifest names the Homestead activity ("homestead_activity") and
 * an optional "target" extra; this only hands over to it.
 */
public class ShortcutActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            ActivityInfo ai = getPackageManager().getActivityInfo(getComponentName(), PackageManager.GET_META_DATA);
            String cls = ai.metaData.getString("homestead_activity");
            String target = ai.metaData.getString("target");
            Intent i = new Intent().setClassName("com.homestead.launcher", "com.homestead.launcher." + cls)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (target != null && target.length() > 0) i.putExtra("target", target);
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "This needs Homestead 2.1.0 (glass-shelf build) installed.", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
