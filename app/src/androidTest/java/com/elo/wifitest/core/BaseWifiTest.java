package com.elo.wifitest.core;

import static org.junit.Assume.assumeTrue;

import android.Manifest;
import android.content.Context;
import android.location.LocationManager;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.GrantPermissionRule;
import androidx.test.uiautomator.UiDevice;

import com.elo.wifitest.config.WifiTestConfig;
import com.elo.wifitest.read.IpInfo;
import com.elo.wifitest.read.WifiInfoReader;
import com.elo.wifitest.report.ReportModels;
import com.elo.wifitest.report.TestReporter;
import com.elo.wifitest.ui.WifiUiDriver;

import org.junit.Before;
import org.junit.Rule;
import org.junit.rules.RuleChain;
import org.junit.rules.TestRule;
import org.junit.rules.Timeout;

import java.io.File;
import java.util.concurrent.TimeUnit;

/**
 * Shared base for all WiFi instrumented tests. Provides config, the read/UI
 * helpers, permission grants, the report watcher and a per-test timeout, plus
 * common connect/forget helpers and an idempotent setup.
 */
public abstract class BaseWifiTest {

    protected Context ctx;
    protected UiDevice device;
    protected WifiTestConfig config;
    protected WifiInfoReader reader;
    protected WifiUiDriver ui;
    protected TestReporter reporter;

    /** Auto-grant the permissions needed to read scan results and SSID/BSSID. */
    @Rule
    public final GrantPermissionRule permissions = GrantPermissionRule.grant(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.NEARBY_WIFI_DEVICES);

    /** Per-test global timeout so a stuck dialog cannot hang the whole run. */
    @Rule
    public final Timeout globalTimeout = new Timeout(120, TimeUnit.SECONDS);

    /** Report watcher; constructed lazily so it can reach the device/report dir. */
    @Rule
    public final TestRule reporterRule = buildReporterRule();

    private TestRule buildReporterRule() {
        Context c = ApplicationProvider.getApplicationContext();
        UiDevice d = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        this.reporter = new TestReporter(reportDir(c), d);
        return RuleChain.outerRule(this.reporter);
    }

    @Before
    public void baseSetUp() {
        ctx = ApplicationProvider.getApplicationContext();
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        config = WifiTestConfig.fromInstrumentation();
        reader = new WifiInfoReader(ctx);
        ui = new WifiUiDriver(device, ctx);

        // Reading scan results / SSID requires location services to be ON.
        LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        assumeTrue("Location services must be ON to read WiFi scan/SSID data",
                lm != null && lm.isLocationEnabled());

        // Ensure WiFi is enabled before each test.
        if (!reader.isWifiEnabled()) {
            ui.setWifiEnabled(true);
        }
    }

    // --- helpers used by tests --------------------------------------------

    /** Forget-before-connect for idempotent state, then connect to a secured net. */
    protected boolean connectSecured(String ssid, String pwd) {
        ui.forgetNetwork(ssid);
        ui.setWifiEnabled(true);
        boolean acted = ui.connectSecured(ssid, pwd);
        return acted && reader.awaitConnected(ssid, config.connectTimeoutMs());
    }

    protected boolean connectOpen(String ssid) {
        ui.forgetNetwork(ssid);
        ui.setWifiEnabled(true);
        boolean acted = ui.connectOpen(ssid);
        return acted && reader.awaitConnected(ssid, config.connectTimeoutMs());
    }

    protected void forget(String ssid) {
        if (ssid != null) {
            ui.forgetNetwork(ssid);
        }
    }

    /** Builds a snapshot of the current WiFi state and attaches it to the report. */
    protected ReportModels.WifiSnapshot snapshot() {
        ReportModels.WifiSnapshot s = new ReportModels.WifiSnapshot();
        s.ssid = reader.connectedSsid();
        s.bssid = reader.bssid();
        s.rssiDbm = reader.rssiDbm();
        s.linkSpeedMbps = reader.linkSpeedMbps();
        s.frequencyMhz = reader.frequencyMhz();
        s.band = reader.band().label();
        s.wifiStandard = reader.wifiStandard();
        s.securityType = reader.securityType();
        s.mac = reader.macAddress();
        s.macRandomized = reader.isMacRandomized();
        IpInfo ip = reader.ipInfo();
        s.ipv4 = ip.ipv4();
        s.gateway = ip.gateway();
        s.dns = ip.dns();
        s.validatedInternet = reader.hasValidatedInternet();
        reporter.attachSnapshot(s);
        return s;
    }

    private static File reportDir(Context c) {
        File external = c.getExternalFilesDir(null);
        File dir = external != null ? external : c.getFilesDir();
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }
}
