package io.github.tarasverq.wristguard;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;

final class GuardScheduler {
    private static final int CONTENT_JOB_ID = 1;
    private static final int PERIODIC_JOB_ID = 2;

    private static final long CONTENT_UPDATE_DELAY_MS = 1_000;
    private static final long CONTENT_MAX_DELAY_MS = 3_000;
    private static final long SAFETY_NET_PERIOD_MS = 15 * 60 * 1_000;

    private GuardScheduler() {
    }

    static void scheduleAll(Context context) {
        scheduleContentTrigger(context);
        schedulePeriodicSafetyNet(context);
    }

    static void cancelAll(Context context) {
        scheduler(context).cancelAll();
    }

    /** One-shot by design: JobScheduler drops content-trigger jobs after each run, so re-arm every time. */
    static void scheduleContentTrigger(Context context) {
        JobInfo.Builder builder = new JobInfo.Builder(CONTENT_JOB_ID, jobService(context))
                .setTriggerContentUpdateDelay(CONTENT_UPDATE_DELAY_MS)
                .setTriggerContentMaxDelay(CONTENT_MAX_DELAY_MS);
        for (String key : TiltWakeGuard.watchedKeys()) {
            builder.addTriggerContentUri(new JobInfo.TriggerContentUri(Settings.Global.getUriFor(key), 0));
        }
        scheduler(context).schedule(builder.build());
    }

    private static void schedulePeriodicSafetyNet(Context context) {
        JobInfo job = new JobInfo.Builder(PERIODIC_JOB_ID, jobService(context))
                .setPeriodic(SAFETY_NET_PERIOD_MS)
                .setPersisted(true)
                .build();
        scheduler(context).schedule(job);
    }

    private static ComponentName jobService(Context context) {
        return new ComponentName(context, GuardJobService.class);
    }

    private static JobScheduler scheduler(Context context) {
        return context.getSystemService(JobScheduler.class);
    }
}
