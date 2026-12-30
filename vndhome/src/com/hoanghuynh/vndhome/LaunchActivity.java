package com.hoanghuynh.vndhome;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

/**
 * The app-list entry. Opens the controls panel; if the controls are not running (they crashed, or the
 * firmware switched accessibility services off), restarts them first. Shows nothing of its own.
 */
public final class LaunchActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (ControlService.instance != null) { ControlService.instance.openFromLauncher(); finish(); return; }
        if (!BootReceiver.restartControls(this)) {
            Toast.makeText(this, "VND Home's controls are off and need a computer to switch on: "
                + "run ./vnd.sh home install.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        waitAndOpen(0);
    }

    /** Opens the panel as soon as the restarted service is up, for up to about 5 seconds. */
    private void waitAndOpen(int n) {
        if (ControlService.instance != null) { ControlService.instance.openFromLauncher(); finish(); return; }
        if (n >= 20) {
            Toast.makeText(this, "VND Home's controls did not start. Try again, or run ./vnd.sh home install.",
                Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        h.postDelayed(() -> waitAndOpen(n + 1), 250);
    }
}
