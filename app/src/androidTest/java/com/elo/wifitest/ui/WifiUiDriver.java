package com.elo.wifitest.ui;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.util.Log;

import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.UiObjectNotFoundException;
import androidx.test.uiautomator.UiScrollable;
import androidx.test.uiautomator.UiSelector;

import com.elo.wifitest.core.Waits;

/**
 * The ONLY component that mutates WiFi state. It drives the system Settings UI
 * via UIAutomator. It never decides PASS/FAIL — callers assert via
 * {@code WifiInfoReader}. UI text returned here is evidence only.
 */
public final class WifiUiDriver {

    private static final String TAG = "WifiUiDriver";
    private static final long UI_TIMEOUT = 8_000L;

    private final UiDevice device;
    private final Context ctx;

    public WifiUiDriver(UiDevice device, Context ctx) {
        this.device = device;
        this.ctx = ctx.getApplicationContext();
    }

    /** Opens the system WiFi settings screen and waits for Settings to appear. */
    public void openWifiSettings() {
        Intent intent = new Intent(Settings.ACTION_WIFI_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        ctx.startActivity(intent);
        Waits.waitForPackage(device, SettingsSelectors.SETTINGS_PKG, UI_TIMEOUT);
        device.waitForIdle(UI_TIMEOUT);
    }

    /** Ensures the WiFi master switch matches {@code enabled}; idempotent. */
    public void setWifiEnabled(boolean enabled) {
        openWifiSettings();
        UiObject2 sw = Waits.firstThatExists(device, SettingsSelectors.wifiMasterSwitch(), UI_TIMEOUT);
        if (sw == null) {
            Log.w(TAG, "WiFi master switch not found");
            return;
        }
        if (sw.isCheckable() && sw.isChecked() != enabled) {
            sw.click();
            device.waitForIdle(UI_TIMEOUT);
        }
    }

    /** Scrolls the network list until the SSID row is visible, then taps it. */
    public boolean tapNetwork(String ssid) {
        if (!scrollToNetwork(ssid)) {
            Log.w(TAG, "network not found in list: " + ssid);
            return false;
        }
        UiObject2 row = Waits.firstThatExists(device, SettingsSelectors.networkEntry(ssid), UI_TIMEOUT);
        if (row == null) {
            return false;
        }
        row.click();
        device.waitForIdle(UI_TIMEOUT);
        return true;
    }

    private boolean scrollToNetwork(String ssid) {
        try {
            UiScrollable list = new UiScrollable(new UiSelector().scrollable(true));
            if (!list.exists()) {
                // Short list: no scroll container; rely on direct lookup.
                return Waits.anyExists(device, SettingsSelectors.networkEntry(ssid), UI_TIMEOUT);
            }
            list.setMaxSearchSwipes(12);
            return list.scrollTextIntoView(ssid)
                    || Waits.anyExists(device, SettingsSelectors.networkEntry(ssid), 2_000L);
        } catch (UiObjectNotFoundException e) {
            return Waits.anyExists(device, SettingsSelectors.networkEntry(ssid), 2_000L);
        }
    }

    /** Connects to an open (passwordless) network. */
    public boolean connectOpen(String ssid) {
        if (!tapNetwork(ssid)) {
            return false;
        }
        // Some ROMs connect on tap; others show a dialog with a Connect button.
        UiObject2 connect = Waits.firstThatExists(device, SettingsSelectors.connectButton(), 3_000L);
        if (connect != null) {
            connect.click();
            device.waitForIdle(UI_TIMEOUT);
        }
        return true;
    }

    /** Connects to a secured network by entering the password and tapping Connect. */
    public boolean connectSecured(String ssid, String password) {
        if (!tapNetwork(ssid)) {
            return false;
        }
        return enterPasswordAndConnect(password);
    }

    /** Fills the password field and taps Connect. Assumes the dialog is open. */
    public boolean enterPasswordAndConnect(String password) {
        UiObject2 field = Waits.firstThatExists(device, SettingsSelectors.passwordField(), UI_TIMEOUT);
        if (field == null) {
            Log.w(TAG, "password field not found");
            return false;
        }
        field.setText(password);
        device.waitForIdle(2_000L);
        // The IME may cover the Connect button; collapse it.
        device.pressBack();
        device.waitForIdle(1_000L);

        UiObject2 connect = Waits.firstThatExists(device, SettingsSelectors.connectButton(), UI_TIMEOUT);
        if (connect == null) {
            Log.w(TAG, "Connect button not found");
            return false;
        }
        connect.click();
        device.waitForIdle(UI_TIMEOUT);
        return true;
    }

    /**
     * Adds a hidden network manually via "Add network".
     *
     * @param security one of "OPEN", "WPA2", "WPA3"
     */
    public boolean addHiddenNetwork(String ssid, String password, String security) {
        openWifiSettings();
        UiObject2 add = Waits.firstThatExists(device, SettingsSelectors.addNetworkEntry(), UI_TIMEOUT);
        if (add == null) {
            // Try scrolling to the bottom where "Add network" usually lives.
            try {
                new UiScrollable(new UiSelector().scrollable(true)).scrollToEnd(8);
            } catch (UiObjectNotFoundException ignored) {
                // no scroll container
            }
            add = Waits.firstThatExists(device, SettingsSelectors.addNetworkEntry(), UI_TIMEOUT);
        }
        if (add == null) {
            Log.w(TAG, "Add network entry not found");
            return false;
        }
        add.click();
        device.waitForIdle(UI_TIMEOUT);

        UiObject2 ssidField = Waits.firstThatExists(device, SettingsSelectors.ssidInputField(), UI_TIMEOUT);
        if (ssidField == null) {
            return false;
        }
        ssidField.setText(ssid);
        device.waitForIdle(1_000L);

        if (!"OPEN".equalsIgnoreCase(security)) {
            selectSecurity(security);
            UiObject2 pwd = Waits.firstThatExists(device, SettingsSelectors.passwordField(), UI_TIMEOUT);
            if (pwd != null) {
                pwd.setText(password);
                device.waitForIdle(1_000L);
            }
        }
        device.pressBack(); // collapse IME
        device.waitForIdle(1_000L);

        UiObject2 save = Waits.firstThatExists(device, SettingsSelectors.connectButton(), UI_TIMEOUT);
        if (save == null) {
            return false;
        }
        save.click();
        device.waitForIdle(UI_TIMEOUT);
        return true;
    }

    private void selectSecurity(String security) {
        UiObject2 spinner = Waits.firstThatExists(device, SettingsSelectors.securitySpinner(), 4_000L);
        if (spinner == null) {
            return;
        }
        spinner.click();
        device.waitForIdle(2_000L);
        String[] labels = security.toUpperCase().startsWith("WPA3")
                ? new String[]{"WPA3-Personal", "WPA3", "SAE"}
                : new String[]{"WPA2-Personal", "WPA/WPA2-Personal", "WPA2", "PSK"};
        UiObject2 option = Waits.firstThatExists(device, SettingsSelectors.optionByText(labels), 4_000L);
        if (option != null) {
            option.click();
            device.waitForIdle(2_000L);
        }
    }

    /** Opens a saved/connected network's detail screen by tapping its row. */
    public boolean openSavedNetworkDetail(String ssid) {
        openWifiSettings();
        return tapNetwork(ssid);
    }

    /** Forgets a network if present. Returns true if a Forget action was tapped. */
    public boolean forgetNetwork(String ssid) {
        if (!openSavedNetworkDetail(ssid)) {
            return false;
        }
        UiObject2 forget = Waits.firstThatExists(device, SettingsSelectors.forgetButton(), UI_TIMEOUT);
        if (forget == null) {
            Log.w(TAG, "Forget button not found for " + ssid);
            device.pressBack();
            return false;
        }
        forget.click();
        device.waitForIdle(UI_TIMEOUT);
        return true;
    }

    /**
     * Best-effort read of the on-screen authentication-failure indication.
     * This is corroborating evidence only; the real verdict is the API-level
     * "did not connect" check in the test.
     */
    public String readWrongPasswordState(String ssid) {
        UiObject2 subtext = Waits.firstThatExists(device, SettingsSelectors.authFailureSubtext(), 6_000L);
        return subtext != null ? subtext.getText() : null;
    }

    public void back() {
        device.pressBack();
        device.waitForIdle(2_000L);
    }
}
