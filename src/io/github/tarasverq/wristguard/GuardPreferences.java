package io.github.tarasverq.wristguard;

import android.content.Context;
import android.content.SharedPreferences;

/** The user's on/off choice for the guard. On by default. */
final class GuardPreferences {
    private static final String FILE = "guard";
    private static final String KEY_ENABLED = "enabled";

    private GuardPreferences() {
    }

    static boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, true);
    }

    static void setEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
