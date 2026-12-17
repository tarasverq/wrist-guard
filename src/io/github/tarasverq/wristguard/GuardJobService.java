package io.github.tarasverq.wristguard;

import android.app.job.JobParameters;
import android.app.job.JobService;

public final class GuardJobService extends JobService {
    @Override
    public boolean onStartJob(JobParameters params) {
        if (!GuardPreferences.isEnabled(this)) {
            return false;
        }
        TiltWakeGuard.enforce(this);
        GuardScheduler.scheduleContentTrigger(this);
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
