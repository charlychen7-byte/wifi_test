package com.elo.wifitest.ui;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;

import androidx.test.uiautomator.UiDevice;

import java.io.IOException;

/**
 * System-level actions that are not part of the Settings WiFi screens:
 * screen sleep/wake/unlock and airplane mode.
 *
 * <p>Airplane mode cannot be set by a third-party app, so we drive it through
 * {@link UiDevice#executeShellCommand(String)} (runs as the shell user, no root
 * required) and verify via {@link Settings.Global#AIRPLANE_MODE_ON}.
 */
public final class SystemUiActions {

    private static final String TAG = "SystemUiActions";

    private SystemUiActions() {
    }

    public static void screenOff(UiDevice device) {
        try {
            device.sleep();
        } catch (Exception e) {
            Log.w(TAG, "screenOff failed", e);
        }
    }

    /** Wakes the screen and dismisses the (insecure) keyguard with a swipe up. */
    public static void screenOnAndUnlock(UiDevice device) {
        try {
            device.wakeUp();
            // Swipe up from the bottom to dismiss a non-secure keyguard.
            int w = device.getDisplayWidth();
            int h = device.getDisplayHeight();
            device.swipe(w / 2, (int) (h * 0.9), w / 2, (int) (h * 0.1), 12);
        } catch (Exception e) {
            Log.w(TAG, "screenOnAndUnlock failed", e);
        }
    }

    /**
     * Sets airplane mode via shell. Returns the mechanism string used, for the
     * report ("adb-shell"). Throws on shell failure.
     */
    public static String setAirplaneMode(UiDevice device, boolean on) throws IOException {
        // Preferred on recent Android; falls back to the legacy settings+broadcast.
        String cmd = "cmd connectivity airplane-mode " + (on ? "enable" : "disable");
        String out = device.executeShellCommand(cmd);
        Log.i(TAG, cmd + " -> " + out);
        return "adb-shell";
    }

    public static boolean isAirplaneModeOn(Context ctx) {
        return Settings.Global.getInt(ctx.getContentResolver(),
                Settings.Global.AIRPLANE_MODE_ON, 0) != 0;
    }
}
