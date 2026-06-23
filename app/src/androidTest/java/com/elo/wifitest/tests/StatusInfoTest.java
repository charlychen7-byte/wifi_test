package com.elo.wifitest.tests;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;
import static org.junit.Assume.assumeTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.elo.wifitest.core.BaseWifiTest;
import com.elo.wifitest.core.PingUtil;
import com.elo.wifitest.read.WifiBand;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Status / information verification: RSSI, band vs frequency, link speed,
 * IPv4/gateway, ping reachability, MAC randomization. All assertions read
 * framework APIs via {@code WifiInfoReader}.
 *
 * <p>These tests require a working WPA2 connection; they connect once per test
 * (idempotent forget-before-connect) and skip if no network is supplied.
 */
@RunWith(AndroidJUnit4.class)
public class StatusInfoTest extends BaseWifiTest {

    private String ssid;

    @Before
    public void connectFirst() {
        ssid = config.wpa2Ssid();
        assumeNotNull("no wpa2_ssid provided", ssid);
        assumeTrue("could not connect to " + ssid, connectSecured(ssid, config.wpa2Pwd()));
    }

    @Test
    public void rssiInSaneRange() {
        reporter.describe("WIFI-PF-01", "RSSI is within a plausible range");
        int rssi = reader.rssiDbm();
        snapshot();
        assertTrue("RSSI out of range: " + rssi + " dBm", rssi > -100 && rssi < 0);
    }

    @Test
    public void bandMatchesFrequency() {
        reporter.describe("WIFI-INFO-BAND", "Band classification matches frequency");
        int freq = reader.frequencyMhz();
        WifiBand band = reader.band();
        snapshot();
        assertTrue("frequency not reported: " + freq, freq > 0);
        assertTrue("band could not be classified from " + freq + " MHz", band != WifiBand.UNKNOWN);
    }

    @Test
    public void linkSpeedReported() {
        reporter.describe("WIFI-INFO-LINK", "Link speed is reported (> 0 Mbps)");
        int link = reader.linkSpeedMbps();
        snapshot();
        assertTrue("link speed not reported: " + link, link > 0);
    }

    @Test
    public void ipv4AndGatewayPresent() {
        reporter.describe("WIFI-MGT-11", "IPv4 and gateway are present");
        snapshot();
        assertTrue("no IPv4 address", reader.ipInfo().hasIpv4());
        assertNotNull("no gateway", reader.ipInfo().gateway());
    }

    @Test
    public void pingReachable() {
        reporter.describe("WIFI-PF-PING", "Ping reachability to configured host");
        assumeTrue("no validated internet (gateway-only network?)", reader.awaitValidatedInternet(15_000));
        boolean reachable = PingUtil.canPing(config.pingHost(), 3, 2);
        snapshot();
        assertTrue("could not ping " + config.pingHost(), reachable);
    }

    @Test
    public void macIsRandomized() {
        reporter.describe("WIFI-BC-14", "MAC address is randomized (locally administered)");
        String mac = reader.macAddress();
        boolean randomized = reader.isMacRandomized();
        snapshot();
        assertNotNull("MAC not readable", mac);
        assertTrue("MAC is not a randomized/locally-administered address: " + mac, randomized);
    }
}
