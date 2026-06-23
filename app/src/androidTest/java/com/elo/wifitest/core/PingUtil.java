package com.elo.wifitest.core;

import android.util.Log;

import java.io.IOException;

/** Reachability check via the system {@code ping} binary (no special perms). */
public final class PingUtil {

    private static final String TAG = "PingUtil";

    private PingUtil() {
    }

    /** Returns true if {@code host} answers at least one of {@code count} pings. */
    public static boolean canPing(String host, int count, int perPingTimeoutSec) {
        Process process = null;
        try {
            process = new ProcessBuilder(
                    "/system/bin/ping", "-c", String.valueOf(count),
                    "-W", String.valueOf(perPingTimeoutSec), host)
                    .redirectErrorStream(true)
                    .start();
            int exit = process.waitFor();
            Log.i(TAG, "ping " + host + " exit=" + exit);
            return exit == 0;
        } catch (IOException | InterruptedException e) {
            Log.w(TAG, "ping failed for " + host, e);
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return false;
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }
}
