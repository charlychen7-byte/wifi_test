package com.elo.wifitest.core;

import android.util.Log;

import androidx.test.uiautomator.UiDevice;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Captures screenshots and the window hierarchy on failure. Files are written
 * under a {@code screenshots/} subfolder of the report directory.
 */
public final class ScreenshotUtil {

    private static final String TAG = "ScreenshotUtil";

    private ScreenshotUtil() {
    }

    /**
     * Saves a PNG screenshot. Returns the absolute path, or null on failure.
     *
     * @param baseDir the report directory
     * @param name    a file-system-safe base name (no extension)
     */
    public static String grab(UiDevice device, File baseDir, String name) {
        File dir = new File(baseDir, "screenshots");
        if (!dir.exists() && !dir.mkdirs()) {
            Log.w(TAG, "could not create screenshot dir: " + dir);
        }
        File png = new File(dir, name + ".png");
        boolean ok = device.takeScreenshot(png);
        if (!ok) {
            Log.w(TAG, "takeScreenshot returned false for " + png);
            return null;
        }
        return png.getAbsolutePath();
    }

    /** Dumps the current window hierarchy XML next to the screenshot. */
    public static void dumpHierarchy(UiDevice device, File baseDir, String name) {
        File dir = new File(baseDir, "screenshots");
        if (!dir.exists() && !dir.mkdirs()) {
            return;
        }
        File xml = new File(dir, name + "-hierarchy.xml");
        try (OutputStream out = new FileOutputStream(xml)) {
            device.dumpWindowHierarchy(out);
        } catch (IOException e) {
            Log.w(TAG, "dumpWindowHierarchy failed", e);
        }
    }
}
