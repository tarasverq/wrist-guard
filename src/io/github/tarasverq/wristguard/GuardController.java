package io.github.tarasverq.wristguard;

import android.content.Context;

/** Brings the scheduled jobs in line with the user's on/off choice. */
final class GuardController {
    private GuardController() {
    }

    static void apply(Context context) {
        if (GuardPreferences.isEnabled(context)) {
            GuardScheduler.scheduleAll(context);
            TiltWakeGuard.enforce(context);
        } else {
            GuardScheduler.cancelAll(context);
        }
    }
}
