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
import android.os.Bundle;
import android.widget.Toast;

/**
 * The PS5 tile for other launchers, started by the separate PS5 app (tools/shortcut-apps). Switches the LG TV
 * to the PS5's input (LgTv, in the background) and closes straight away.
 */
public class ConsoleActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String input = Prefs.consoleInput(this);
        String name = getString(R.string.console_name);
        if (input.length() == 0) {
            Toast.makeText(this, R.string.console_off, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, getString(R.string.tv_switching, name), Toast.LENGTH_SHORT).show();
            LgTv.switchInput(this, input, name);
        }
        finish();
    }
}
