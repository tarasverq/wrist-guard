package io.github.tarasverq.wristguard;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** On/off switch for the guard. Opening it also lifts the app's stopped state after install. */
public final class MainActivity extends Activity {
    private static final float ROUND_SCREEN_PADDING = 0.15f;

    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Switch toggle = new Switch(this);
        toggle.setText("Keep Raise wrist to wake on");
        toggle.setChecked(GuardPreferences.isEnabled(this));
        toggle.setOnCheckedChangeListener((button, checked) -> {
            GuardPreferences.setEnabled(this, checked);
            GuardController.apply(this);
            refreshStatus();
        });

        status = new TextView(this);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 16, 0, 0);

        setContentView(buildLayout(toggle, status));
        GuardController.apply(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private LinearLayout buildLayout(Switch toggle, TextView statusView) {
        int padding = (int) (getResources().getDisplayMetrics().widthPixels * ROUND_SCREEN_PADDING);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(padding, padding, padding, padding);
        layout.addView(toggle);
        layout.addView(statusView);
        return layout;
    }

    private void refreshStatus() {
        status.setText(statusText());
    }

    private String statusText() {
        if (checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) != PackageManager.PERMISSION_GRANTED) {
            return "Permission missing. Grant WRITE_SECURE_SETTINGS via adb.";
        }
        return GuardPreferences.isEnabled(this) ? "Active" : "Off: the setting is left alone";
    }
}
