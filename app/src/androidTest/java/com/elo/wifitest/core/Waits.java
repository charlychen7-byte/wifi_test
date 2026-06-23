package com.elo.wifitest.core;

import androidx.test.uiautomator.By;
import androidx.test.uiautomator.BySelector;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import java.util.List;

/**
 * UIAutomator wait helpers. Always use explicit waits for synchronization;
 * never {@code Thread.sleep}. Selector lookups walk ordered fallback chains so
 * a single ROM/locale variation does not break a step.
 */
public final class Waits {

    private Waits() {
    }

    /**
     * Returns the first object matching any selector in the chain within the
     * timeout, or null if none appear.
     */
    public static UiObject2 firstThatExists(UiDevice device, List<BySelector> selectors, long timeoutMs) {
        long per = Math.max(500, timeoutMs / Math.max(1, selectors.size()));
        for (BySelector sel : selectors) {
            UiObject2 obj = device.wait(Until.findObject(sel), per);
            if (obj != null) {
                return obj;
            }
        }
        return null;
    }

    /** True if any selector in the chain becomes present within the timeout. */
    public static boolean anyExists(UiDevice device, List<BySelector> selectors, long timeoutMs) {
        return firstThatExists(device, selectors, timeoutMs) != null;
    }

    /** Waits for the given app package to be in the foreground. */
    public static boolean waitForPackage(UiDevice device, String pkg, long timeoutMs) {
        return device.wait(Until.hasObject(By.pkg(pkg).depth(0)), timeoutMs);
    }
}
