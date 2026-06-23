package com.elo.wifitest.tests;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;
import static org.junit.Assume.assumeTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.elo.wifitest.core.BaseWifiTest;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Basic connectivity cases: scan, connect (Open/WPA2/WPA3), hidden SSID,
 * DHCP/static IP, disconnect, reconnect, switch, wrong password.
 *
 * <p>Each test enriches the report with its spec Case ID. Tests skip (via
 * {@code assume}) when their required network parameters are not supplied.
 */
@RunWith(AndroidJUnit4.class)
public class BasicConnectivityTest extends BaseWifiTest {

    @Test
    public void scanFindsConfiguredSsid() {
        reporter.describe("WIFI-BC-01", "Scan shows a configured SSID");
        String target = config.wpa2Ssid() != null ? config.wpa2Ssid() : config.openSsid();
        assumeNotNull("no wpa2_ssid/open_ssid provided", target);
        ui.setWifiEnabled(true);
        ui.openWifiSettings();
        boolean visible = reader.ssidVisibleInScan(target);
        snapshot();
        assertTrue("SSID not visible in scan results: " + target, visible);
    }

    @Test
    public void connectOpenNetwork() {
        reporter.describe("WIFI-BC-02", "Connect to an open network");
        String ssid = config.openSsid();
        assumeNotNull("no open_ssid provided", ssid);
        boolean ok = connectOpen(ssid);
        snapshot();
        assertTrue("did not connect to open network " + ssid, ok);
    }

    @Test
    public void connectWpa2Network() {
        reporter.describe("WIFI-BC-03", "Connect to a WPA2 network");
        String ssid = config.wpa2Ssid();
        String pwd = config.wpa2Pwd();
        assumeNotNull("no wpa2_ssid provided", ssid);
        assumeNotNull("no pwd provided", pwd);
        boolean ok = connectSecured(ssid, pwd);
        snapshot();
        assertTrue("did not connect to WPA2 network " + ssid, ok);
    }

    @Test
    public void connectWpa3Network() {
        reporter.describe("WIFI-BC-04", "Connect to a WPA3 network");
        String ssid = config.wpa3Ssid();
        String pwd = config.wpa3Pwd();
        assumeNotNull("no wpa3_ssid provided", ssid);
        assumeNotNull("no wpa3_pwd provided", pwd);
        boolean ok = connectSecured(ssid, pwd);
        snapshot();
        assertTrue("did not connect to WPA3 network " + ssid, ok);
    }

    @Test
    public void connectHiddenNetwork() {
        reporter.describe("WIFI-BC-06", "Connect to a hidden SSID");
        String ssid = config.hiddenSsid();
        assumeNotNull("no hidden_ssid provided", ssid);
        ui.forgetNetwork(ssid);
        boolean acted = ui.addHiddenNetwork(ssid, config.hiddenPwd(), config.hiddenSecurity());
        boolean connected = acted && reader.awaitConnected(ssid, config.connectTimeoutMs());
        snapshot();
        assertTrue("did not connect to hidden network " + ssid, connected);
    }

    @Test
    public void dhcpAssignsIpv4() {
        reporter.describe("WIFI-BC-07", "DHCP assigns an IPv4 address and gateway");
        String ssid = config.wpa2Ssid();
        String pwd = config.wpa2Pwd();
        assumeNotNull("no wpa2_ssid provided", ssid);
        assumeTrue("could not connect for DHCP check", connectSecured(ssid, pwd));
        boolean hasIp = reader.ipInfo().hasIpv4();
        snapshot();
        assertTrue("no IPv4 obtained via DHCP", hasIp);
    }

    @Test
    public void disconnectByTogglingWifi() {
        reporter.describe("WIFI-BC-09", "Disconnect by turning WiFi off");
        String ssid = config.wpa2Ssid();
        assumeNotNull("no wpa2_ssid provided", ssid);
        assumeTrue("could not connect first", connectSecured(ssid, config.wpa2Pwd()));
        ui.setWifiEnabled(false);
        boolean down = reader.awaitDisconnected(15_000);
        ui.setWifiEnabled(true); // restore
        snapshot();
        assertTrue("WiFi did not disconnect after toggle off", down);
    }

    @Test
    public void reconnectAfterToggle() {
        reporter.describe("WIFI-BC-10", "Auto-reconnect to saved network after WiFi toggle");
        String ssid = config.wpa2Ssid();
        assumeNotNull("no wpa2_ssid provided", ssid);
        assumeTrue("could not connect first", connectSecured(ssid, config.wpa2Pwd()));
        ui.setWifiEnabled(false);
        assumeTrue("did not disconnect", reader.awaitDisconnected(15_000));
        ui.setWifiEnabled(true);
        boolean back = reader.awaitConnected(ssid, config.reconnectTimeoutMs());
        snapshot();
        assertTrue("did not auto-reconnect to " + ssid, back);
    }

    @Test
    public void switchBetweenNetworks() {
        reporter.describe("WIFI-BC-13", "Switch between two saved networks");
        String a = config.wpa2Ssid();
        String b = config.secondSsid();
        assumeNotNull("no wpa2_ssid provided", a);
        assumeNotNull("no second_ssid provided", b);
        assumeTrue("could not connect to first", connectSecured(a, config.wpa2Pwd()));
        boolean switched = connectSecured(b, config.secondPwd());
        snapshot();
        assertTrue("did not connect to second network " + b, switched);
        assertNotEquals("still on the first network", a, reader.connectedSsid());
    }

    @Test
    public void wrongPasswordDoesNotConnect() {
        reporter.describe("WIFI-EX-01", "Wrong password is rejected (no connection)");
        String ssid = config.wpa2Ssid();
        assumeNotNull("no wpa2_ssid provided", ssid);
        ui.forgetNetwork(ssid);
        ui.setWifiEnabled(true);
        ui.connectSecured(ssid, config.wrongPwd());
        // Primary verdict: it must NOT connect within the timeout.
        boolean connected = reader.awaitConnected(ssid, config.connectTimeoutMs());
        // Corroborating evidence only.
        String uiHint = ui.readWrongPasswordState(ssid);
        if (uiHint != null) {
            reporter.mechanism("ui-subtext: " + uiHint);
        }
        ui.forgetNetwork(ssid); // cleanup
        snapshot();
        assertFalse("connected with a wrong password (unexpected)", connected);
    }
}
