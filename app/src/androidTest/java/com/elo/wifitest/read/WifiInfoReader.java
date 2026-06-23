package com.elo.wifitest.read;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Read-only view over WiFi/connectivity state. This is the source of truth for
 * all PASS/FAIL assertions; the UIAutomator layer only performs actions.
 *
 * <p>Reading SSID/BSSID and scan results requires {@code ACCESS_FINE_LOCATION}
 * AND location services to be enabled; otherwise the framework returns redacted
 * placeholders ({@code <unknown ssid>} / {@code 02:00:00:00:00:00}).
 */
public final class WifiInfoReader {

    private static final String TAG = "WifiInfoReader";
    public static final String UNKNOWN_SSID = WifiManager.UNKNOWN_SSID; // "<unknown ssid>"
    public static final String REDACTED_BSSID = "02:00:00:00:00:00";

    private final Context ctx;
    private final WifiManager wifi;
    private final ConnectivityManager cm;

    public WifiInfoReader(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        this.wifi = (WifiManager) this.ctx.getSystemService(Context.WIFI_SERVICE);
        this.cm = (ConnectivityManager) this.ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
    }

    public boolean isWifiEnabled() {
        return wifi.isWifiEnabled();
    }

    @SuppressWarnings("deprecation")
    private WifiInfo connectionInfo() {
        return wifi.getConnectionInfo();
    }

    /** Connected SSID with surrounding quotes stripped, or null if redacted/disconnected. */
    public String connectedSsid() {
        WifiInfo info = connectionInfo();
        if (info == null) {
            return null;
        }
        String ssid = info.getSSID();
        if (ssid == null || ssid.isEmpty() || UNKNOWN_SSID.equals(ssid)) {
            return null;
        }
        if (ssid.startsWith("\"") && ssid.endsWith("\"") && ssid.length() >= 2) {
            ssid = ssid.substring(1, ssid.length() - 1);
        }
        return ssid.isEmpty() ? null : ssid;
    }

    public String bssid() {
        WifiInfo info = connectionInfo();
        return info != null ? info.getBSSID() : null;
    }

    public int rssiDbm() {
        WifiInfo info = connectionInfo();
        return info != null ? info.getRssi() : Integer.MIN_VALUE;
    }

    public int linkSpeedMbps() {
        WifiInfo info = connectionInfo();
        return info != null ? info.getLinkSpeed() : -1;
    }

    public int frequencyMhz() {
        WifiInfo info = connectionInfo();
        return info != null ? info.getFrequency() : -1;
    }

    public WifiBand band() {
        return BandMapper.fromFrequencyMhz(frequencyMhz());
    }

    /** WifiInfo.getWifiStandard() (API 30+). See {@link android.net.wifi.ScanResult} constants. */
    public int wifiStandard() {
        WifiInfo info = connectionInfo();
        return info != null ? info.getWifiStandard() : ScanResult.WIFI_STANDARD_UNKNOWN;
    }

    /** Current security type (API 31+), or -1 when unavailable. */
    public int securityType() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return -1;
        }
        WifiInfo info = connectionInfo();
        return info != null ? info.getCurrentSecurityType() : -1;
    }

    /** The observed (per-network randomized) MAC for third-party apps. */
    public String macAddress() {
        WifiInfo info = connectionInfo();
        return info != null ? info.getMacAddress() : null;
    }

    /**
     * True when the observed MAC is a locally-administered address (the reliable
     * signal of MAC randomization). Returns false for the redacted placeholder
     * {@code 02:00:00:00:00:00}, which indicates missing permission rather than
     * randomization.
     */
    public boolean isMacRandomized() {
        String mac = macAddress();
        if (mac == null || REDACTED_BSSID.equals(mac)) {
            return false;
        }
        String[] octets = mac.split(":");
        if (octets.length != 6) {
            return false;
        }
        try {
            int first = Integer.parseInt(octets[0], 16);
            // bit 1 (0x02) of the first octet set => locally administered.
            return (first & 0x02) != 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private Network activeWifiNetwork() {
        Network active = cm.getActiveNetwork();
        if (active == null) {
            return null;
        }
        NetworkCapabilities caps = cm.getNetworkCapabilities(active);
        if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return active;
        }
        return null;
    }

    /** Resolves IPv4 / gateway / DNS from the active WiFi network's LinkProperties. */
    public IpInfo ipInfo() {
        Network net = activeWifiNetwork();
        if (net == null) {
            return new IpInfo(null, null, 0, Collections.emptyList());
        }
        LinkProperties lp = cm.getLinkProperties(net);
        if (lp == null) {
            return new IpInfo(null, null, 0, Collections.emptyList());
        }

        String ipv4 = null;
        int prefix = 0;
        for (LinkAddress la : lp.getLinkAddresses()) {
            InetAddress addr = la.getAddress();
            if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                ipv4 = addr.getHostAddress();
                prefix = la.getPrefixLength();
                break;
            }
        }

        String gateway = null;
        for (RouteInfo route : lp.getRoutes()) {
            if (route.isDefaultRoute() && route.getGateway() instanceof Inet4Address) {
                gateway = route.getGateway().getHostAddress();
                break;
            }
        }

        List<String> dns = new ArrayList<>();
        for (InetAddress d : lp.getDnsServers()) {
            dns.add(d.getHostAddress());
        }
        return new IpInfo(ipv4, gateway, prefix, dns);
    }

    /** True when the active WiFi network has validated internet connectivity. */
    public boolean hasValidatedInternet() {
        Network net = activeWifiNetwork();
        if (net == null) {
            return false;
        }
        NetworkCapabilities caps = cm.getNetworkCapabilities(net);
        return caps != null
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    /** Latest cached scan results. Prefer this over spamming {@link WifiManager#startScan()}. */
    @SuppressWarnings("deprecation")
    public List<ScanResult> scanResults() {
        try {
            List<ScanResult> r = wifi.getScanResults();
            return r != null ? r : Collections.emptyList();
        } catch (SecurityException e) {
            Log.w(TAG, "scanResults() denied (missing location permission?)", e);
            return Collections.emptyList();
        }
    }

    public boolean ssidVisibleInScan(String ssid) {
        for (ScanResult r : scanResults()) {
            if (ssid.equals(r.SSID)) {
                return true;
            }
        }
        return false;
    }

    // --- polling helpers ---------------------------------------------------

    public boolean awaitConnected(String ssid, long timeoutMs) {
        return poll(timeoutMs, () -> isWifiEnabled() && ssid.equals(connectedSsid()));
    }

    public boolean awaitConnectedAnySsid(long timeoutMs) {
        return poll(timeoutMs, () -> connectedSsid() != null);
    }

    public boolean awaitDisconnected(long timeoutMs) {
        return poll(timeoutMs, () -> connectedSsid() == null);
    }

    public boolean awaitValidatedInternet(long timeoutMs) {
        return poll(timeoutMs, this::hasValidatedInternet);
    }

    private interface Condition {
        boolean check();
    }

    private boolean poll(long timeoutMs, Condition condition) {
        long deadline = SystemClock.uptimeMillis() + timeoutMs;
        do {
            if (condition.check()) {
                return true;
            }
            SystemClock.sleep(250);
        } while (SystemClock.uptimeMillis() < deadline);
        return condition.check();
    }
}
