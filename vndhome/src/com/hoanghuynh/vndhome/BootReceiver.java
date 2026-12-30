package com.hoanghuynh.vndhome;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.provider.Settings;

/**
 * Keeps Headgaze Navigation on after every boot (unless switched off in VND Home settings), and hand
 * gestures off when the owner chose so. It also turns Wireless debugging on once, at the next boot, on request.
 * Viture's firmware resets both at startup, so they are applied at boot and re-applied after
 * 20 s, 60 s and 180 s while the XR layer starts. Gestures are touched only while the global
 * flag vnd_gestures_off = 1 (set by `vnd.sh apply gestures`, removed by its rollback). Because the
 * XR layer can turn gestures back on later (for example when the glasses connect late), the control
 * service also watches eden_gesture_mode and calls enforceGestures on every change; the timed
 * re-checks stay as a fallback. Thanks to MMagTech for finding this (issue #1).
 * The firmware also clears the list of enabled accessibility services at boot; while the flag
 * vnd_tvhome_controls = 1 (set by `vnd.sh home install`) the control service is added back,
 * keeping any other enabled services as they are.
 */
public class BootReceiver extends BroadcastReceiver {
    static final String ACTION_APPLY = "com.hoanghuynh.vndhome.APPLY_HEAD_GAZE";
    static final long[] DELAYS = {20_000, 60_000, 180_000};

    static final String GESTURES = "eden_gesture_mode", GESTURES_OFF_FLAG = "vnd_gestures_off";
    static final String CONTROLS_FLAG = "vnd_tvhome_controls";
    static final String CONTROL_SERVICE = "com.hoanghuynh.vndhome/com.hoanghuynh.vndhome.ControlService";

    static void ensureControls(Context c) {
        if (Settings.Global.getInt(c.getContentResolver(), CONTROLS_FLAG, 0) != 1) return;
        String list = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (list == null || list.isEmpty() || list.equals("null")) list = "";
        for (String item : list.split(":")) if (item.equalsIgnoreCase(CONTROL_SERVICE)) {
            Settings.Secure.putInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            return;
        }
        Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            list.isEmpty() ? CONTROL_SERVICE : list + ":" + CONTROL_SERVICE);
        Settings.Secure.putInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
    }

    /**
     * Restarts the controls: takes the service out of the enabled list and puts it back, which makes Android
     * bind it again. Used by the app-list entry when the service is not running. False without the
     * secure-settings permission (granted only by vnd.sh over adb).
     */
    static boolean restartControls(Context c) {
        try {
            String list = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (list == null || list.equals("null")) list = "";
            StringBuilder rest = new StringBuilder();
            for (String item : list.split(":"))
                if (!item.isEmpty() && !item.equalsIgnoreCase(CONTROL_SERVICE)) rest.append(rest.length() > 0 ? ":" : "").append(item);
            Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, rest.toString());
            Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                rest.length() == 0 ? CONTROL_SERVICE : rest + ":" + CONTROL_SERVICE);
            Settings.Secure.putInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            Settings.Global.putInt(c.getContentResolver(), CONTROLS_FLAG, 1);   // and keep them on after a reboot
            return true;
        } catch (SecurityException e) { return false; }
    }

    /** True when the owner asked for gestures off (flag = 1) and the firmware has turned them on. */
    static boolean gesturesNeedReset(int flag, int mode) { return flag == 1 && mode != 0; }

    /** Switches hand gestures back off if needed. Writing 0 changes nothing further, so a watcher calling this cannot loop. */
    static void enforceGestures(Context c) {
        try {
            if (gesturesNeedReset(Settings.Global.getInt(c.getContentResolver(), GESTURES_OFF_FLAG, 0),
                    Settings.Global.getInt(c.getContentResolver(), GESTURES, 0)))
                Settings.Global.putInt(c.getContentResolver(), GESTURES, 0);
        } catch (SecurityException ignored) { /* WRITE_SECURE_SETTINGS not granted */ }
    }

    static void apply(Context c) {
        try {
            if (Prefs.getInt(c, Prefs.BOOT_GAZE, 1) == 1)
                Settings.Global.putInt(c.getContentResolver(), HeadGazeTile.KEY, 1);
            // "Wireless debugging at next startup": Android switches it off at boot, so turn it on
            // first minutes after startup. The control service shows the address and clears the request.
            if (Prefs.getInt(c, Prefs.ADB_NEXT_BOOT, 0) == 1 && SystemClock.elapsedRealtime() < 10 * 60_000) {
                if (!Net.adbWifiOn(c)) Net.setAdbWifi(c, true);
                Prefs.putInt(c, Prefs.ADB_POPUP, 1);
            }
            enforceGestures(c);
            ensureControls(c);
        } catch (SecurityException ignored) { /* WRITE_SECURE_SETTINGS not granted */ }
    }

    @Override public void onReceive(Context c, Intent i) {
        apply(c);
        // the re-checks are only needed while Viture's layer starts after a boot, not after an app update
        if (!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) return;
        AlarmManager am = c.getSystemService(AlarmManager.class);
        for (int n = 0; n < DELAYS.length; n++) {
            PendingIntent pi = PendingIntent.getBroadcast(c, n,
                new Intent(c, BootReceiver.class).setAction(ACTION_APPLY), PendingIntent.FLAG_IMMUTABLE);
            am.setWindow(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + DELAYS[n], 5_000, pi);
        }
    }
}
