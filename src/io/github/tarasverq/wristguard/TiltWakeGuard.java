package io.github.tarasverq.wristguard;

import android.content.ContentResolver;
import android.content.Context;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Turns "Raise wrist to wake" back on unless a mode that disables it on purpose is active. */
final class TiltWakeGuard {
    static final String TAG = "WristGuard";

    private static final String TILT_TO_WAKE = "ambient_tilt_to_wake";

    /** Global keys of modes during which the system turns the gesture off intentionally. */
    private static final List<String> SUPPRESSING_MODES = Arrays.asList(
            "low_power",
            "setting_bedtime_mode_running_state",
            "setting_theater_mode_on",
            "setting_water_lock_on");

    private TiltWakeGuard() {
    }

    static List<String> watchedKeys() {
        List<String> keys = new ArrayList<>(SUPPRESSING_MODES);
        keys.add(TILT_TO_WAKE);
        return Collections.unmodifiableList(keys);
    }

    static void enforce(Context context) {
        ContentResolver resolver = context.getContentResolver();

        String activeMode = findActiveSuppressingMode(context, resolver);
        if (activeMode != null) {
            Log.i(TAG, "Skipped: " + activeMode + " is active");
            return;
        }

        if (Settings.Global.getInt(resolver, TILT_TO_WAKE, 1) == 1) {
            return;
        }

        try {
            boolean written = Settings.Global.putInt(resolver, TILT_TO_WAKE, 1);
            Log.i(TAG, "Re-enabled " + TILT_TO_WAKE + ", written=" + written);
        } catch (SecurityException e) {
            Log.e(TAG, "WRITE_SECURE_SETTINGS not granted, cannot re-enable " + TILT_TO_WAKE, e);
        }
    }

    private static String findActiveSuppressingMode(Context context, ContentResolver resolver) {
        PowerManager power = context.getSystemService(PowerManager.class);
        if (power != null && power.isPowerSaveMode()) {
            return "power save mode";
        }
        for (String key : SUPPRESSING_MODES) {
            if (Settings.Global.getInt(resolver, key, 0) != 0) {
                return key;
            }
        }
        return null;
    }
}
