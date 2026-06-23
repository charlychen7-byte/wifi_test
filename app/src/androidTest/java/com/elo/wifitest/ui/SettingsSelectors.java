package com.elo.wifitest.ui;

import androidx.test.uiautomator.By;
import androidx.test.uiautomator.BySelector;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The single place where every UIAutomator selector for the system Settings
 * WiFi screens lives. Each accessor returns an ORDERED fallback chain
 * (resource-id &rarr; text &rarr; textContains &rarr; class) so a ROM/locale
 * variation degrades gracefully instead of breaking a step.
 *
 * <p>During bring-up on each target device, capture the real ids/strings on that device's
 * ROM with {@code adb shell uiautomator dump} and add them to the front of the
 * relevant chains. Strings here cover EN + zh-CN.
 */
public final class SettingsSelectors {

    public static final String SETTINGS_PKG = "com.android.settings";

    private SettingsSelectors() {
    }

    private static Pattern ci(String... alternatives) {
        // Case-insensitive whole-string match across the given alternatives.
        StringBuilder sb = new StringBuilder("(?i)(");
        for (int i = 0; i < alternatives.length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(Pattern.quote(alternatives[i]));
        }
        sb.append(")");
        return Pattern.compile(sb.toString());
    }

    /** WiFi master on/off switch at the top of the WiFi screen. */
    public static List<BySelector> wifiMasterSwitch() {
        return Arrays.asList(
                By.res(SETTINGS_PKG, "switch_widget"),
                By.res(SETTINGS_PKG, "switch_bar"),
                By.res("android", "switch_widget"),
                By.clazz("android.widget.Switch"));
    }

    /** A network row identified by its SSID text. */
    public static List<BySelector> networkEntry(String ssid) {
        return Arrays.asList(
                By.text(ssid),
                By.textContains(ssid),
                By.desc(ssid));
    }

    /** The password input field in the connect dialog. */
    public static List<BySelector> passwordField() {
        return Arrays.asList(
                By.res(SETTINGS_PKG, "password").clazz("android.widget.EditText"),
                By.clazz("android.widget.EditText").pkg(SETTINGS_PKG),
                By.clazz("android.widget.EditText"));
    }

    /** The "Connect" button in the connect dialog. */
    public static List<BySelector> connectButton() {
        return Arrays.asList(
                By.res("android", "button1"),
                By.text(ci("Connect", "连接", "連接")),
                By.clazz("android.widget.Button").text(ci("Connect", "连接", "連接")));
    }

    /** The "Forget" action in the network detail screen/dialog. */
    public static List<BySelector> forgetButton() {
        return Arrays.asList(
                By.res(SETTINGS_PKG, "forget_button"),
                By.text(ci("Forget", "忘记", "忘記", "Forget network")),
                By.desc(ci("Forget", "忘记", "忘記")));
    }

    /** "Add network" entry (bottom of the WiFi list) for hidden SSIDs. */
    public static List<BySelector> addNetworkEntry() {
        return Arrays.asList(
                By.res(SETTINGS_PKG, "add_wifi_network"),
                By.text(ci("Add network", "添加网络", "新增網路")),
                By.textContains("network"));
    }

    /** SSID input field when adding a network manually. */
    public static List<BySelector> ssidInputField() {
        return Arrays.asList(
                By.res(SETTINGS_PKG, "ssid").clazz("android.widget.EditText"),
                By.clazz("android.widget.EditText").pkg(SETTINGS_PKG));
    }

    /** Security spinner when adding a hidden network. */
    public static List<BySelector> securitySpinner() {
        return Arrays.asList(
                By.res(SETTINGS_PKG, "security"),
                By.text(ci("Security", "安全性")),
                By.clazz("android.widget.Spinner"));
    }

    /** A spinner/menu option by its visible label (e.g. a security type). */
    public static List<BySelector> optionByText(String... labels) {
        return Arrays.asList(
                By.text(ci(labels)),
                By.textContains(labels[0]));
    }

    /** "Advanced options" expander in the connect dialog (for static IP). */
    public static List<BySelector> advancedOptions() {
        return Arrays.asList(
                By.res(SETTINGS_PKG, "wifi_advanced_togglebox"),
                By.text(ci("Advanced options", "高级选项", "進階選項")),
                By.textContains("Advanced"));
    }

    /** IP-settings spinner (DHCP / Static) inside advanced options. */
    public static List<BySelector> ipSettingsSpinner() {
        return Arrays.asList(
                By.res(SETTINGS_PKG, "ip_settings"),
                By.text(ci("IP settings", "IP 设置", "IP 設定")));
    }

    /** Subtext shown on a row when authentication fails (best-effort, ROM-specific). */
    public static List<BySelector> authFailureSubtext() {
        return Arrays.asList(
                By.textContains("Authentication"),
                By.textContains("authentication"),
                By.textContains("password"),
                By.textContains("Couldn't connect"),
                By.textContains("密码"),
                By.textContains("验证"),
                By.textContains("驗證"));
    }
}
