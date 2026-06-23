package com.elo.wifitest.config;

import android.os.Bundle;

import androidx.test.platform.app.InstrumentationRegistry;

/**
 * Typed view over the Instrumentation arguments passed via
 * {@code adb shell am instrument -e key value ...}.
 *
 * <p>Optional network parameters are nullable; tests that need a missing
 * parameter should {@code assumeTrue(...)}-skip rather than fail. Only
 * {@link #wrongPwd}, {@link #pingHost} and the timeouts have defaults.
 */
public final class WifiTestConfig {

    private final Bundle args;

    private WifiTestConfig(Bundle args) {
        this.args = args;
    }

    /** Builds the config from the live Instrumentation arguments. */
    public static WifiTestConfig fromInstrumentation() {
        return new WifiTestConfig(InstrumentationRegistry.getArguments());
    }

    /** Builds the config from an explicit bundle (useful for unit tests). */
    public static WifiTestConfig from(Bundle args) {
        return new WifiTestConfig(args != null ? args : new Bundle());
    }

    // --- raw accessors -----------------------------------------------------

    private String str(String key) {
        String v = args.getString(key);
        if (v == null) {
            return null;
        }
        v = v.trim();
        return v.isEmpty() ? null : v;
    }

    private String str(String key, String def) {
        String v = str(key);
        return v != null ? v : def;
    }

    private long longArg(String key, long def) {
        String v = str(key);
        if (v == null) {
            return def;
        }
        try {
            return Long.parseLong(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private Integer intArg(String key) {
        String v = str(key);
        if (v == null) {
            return null;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // --- networks ----------------------------------------------------------

    /** Open (no-password) network SSID. Key: {@code open_ssid}. */
    public String openSsid() {
        return str("open_ssid");
    }

    /** WPA2-PSK SSID. Key: {@code wpa2_ssid}. */
    public String wpa2Ssid() {
        return str("wpa2_ssid");
    }

    /** Shared password used for WPA2 (and the default for hidden). Key: {@code pwd}. */
    public String wpa2Pwd() {
        return str("pwd");
    }

    /** WPA3-SAE SSID. Key: {@code wpa3_ssid}. */
    public String wpa3Ssid() {
        return str("wpa3_ssid");
    }

    /** WPA3 password. Key: {@code wpa3_pwd}. */
    public String wpa3Pwd() {
        return str("wpa3_pwd");
    }

    /** Hidden-broadcast SSID. Key: {@code hidden_ssid}. */
    public String hiddenSsid() {
        return str("hidden_ssid");
    }

    /** Hidden network password. Key: {@code hidden_pwd}. */
    public String hiddenPwd() {
        return str("hidden_pwd");
    }

    /** Hidden network security ("OPEN", "WPA2", "WPA3"). Key: {@code hidden_security}. */
    public String hiddenSecurity() {
        return str("hidden_security", "WPA2");
    }

    /** Second WPA2 SSID used by the switch-network test. Key: {@code second_ssid}. */
    public String secondSsid() {
        return str("second_ssid");
    }

    /** Second WPA2 password. Key: {@code second_pwd}. */
    public String secondPwd() {
        return str("second_pwd");
    }

    // --- static IP ---------------------------------------------------------

    /** Static IPv4 address for the static-IP test. Key: {@code static_ip}. */
    public String staticIp() {
        return str("static_ip");
    }

    /** Static IP gateway. Key: {@code static_gateway}. */
    public String staticGateway() {
        return str("static_gateway");
    }

    /** Static IP DNS server. Key: {@code static_dns}. */
    public String staticDns() {
        return str("static_dns");
    }

    /** Static IP network prefix length (e.g. 24). Key: {@code static_prefix}. */
    public Integer staticPrefix() {
        return intArg("static_prefix");
    }

    // --- misc / defaults ---------------------------------------------------

    /** A deliberately wrong password for the wrong-password test. Key: {@code wrong_pwd}. */
    public String wrongPwd() {
        return str("wrong_pwd", "definitely-wrong-0000");
    }

    /** Host to ping for reachability checks. Key: {@code ping_host}. Default 8.8.8.8. */
    public String pingHost() {
        return str("ping_host", "8.8.8.8");
    }

    /** Per-connect timeout in ms. Key: {@code connect_timeout_ms}. Default 30000. */
    public long connectTimeoutMs() {
        return longArg("connect_timeout_ms", 30_000L);
    }

    /** Reconnect-after-event timeout in ms. Key: {@code reconnect_timeout_ms}. Default 30000. */
    public long reconnectTimeoutMs() {
        return longArg("reconnect_timeout_ms", 30_000L);
    }

    /**
     * Optional override for the report output directory. Key: {@code report_dir}.
     * When null the reporter uses the app external files dir.
     */
    public String reportDir() {
        return str("report_dir");
    }
}
