package com.elo.wifitest.tests;

import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;
import static org.junit.Assume.assumeTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.elo.wifitest.core.BaseWifiTest;
import com.elo.wifitest.ui.SystemUiActions;

import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.MethodSorters;

import java.io.IOException;

/**
 * Exception / screen-off / reboot reconnect cases.
 *
 * <p>Methods are name-ordered so the prepare/verify reboot pair runs in a
 * sensible sequence when the whole class is executed. The reboot case truly
 * spans a device restart, so the runbook invokes {@code step1_*} and
 * {@code step2_*} separately around {@code adb reboot}.
 */
@RunWith(AndroidJUnit4.class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class ExceptionReconnectTest extends BaseWifiTest {

    @Test
    public void a_airplaneModeDropsAndRecovers() throws IOException {
        reporter.describe("WIFI-EX-06", "Airplane mode drops WiFi, off restores it");
        String ssid = config.wpa2Ssid();
        assumeNotNull("no wpa2_ssid provided", ssid);
        assumeTrue("could not connect first", connectSecured(ssid, config.wpa2Pwd()));

        String mech = SystemUiActions.setAirplaneMode(device, true);
        reporter.mechanism(mech);
        boolean dropped = reader.awaitDisconnected(15_000);

        SystemUiActions.setAirplaneMode(device, false);
        ui.setWifiEnabled(true); // some ROMs leave WiFi off after airplane mode
        boolean recovered = reader.awaitConnected(ssid, config.reconnectTimeoutMs());

        snapshot();
        assertTrue("WiFi did not drop on airplane mode", dropped);
        assertTrue("WiFi did not recover after airplane mode off", recovered);
    }

    @Test
    public void b_reconnectAfterScreenOffWake() {
        reporter.describe("WIFI-EX-05", "Reconnect after screen off then wake");
        String ssid = config.wpa2Ssid();
        assumeNotNull("no wpa2_ssid provided", ssid);
        assumeTrue("could not connect first", connectSecured(ssid, config.wpa2Pwd()));

        SystemUiActions.screenOff(device);
        // Hold in doze briefly, then wake.
        device.waitForIdle(3_000);
        SystemUiActions.screenOnAndUnlock(device);

        boolean back = reader.awaitConnected(ssid, config.reconnectTimeoutMs());
        snapshot();
        assertTrue("did not reconnect after screen wake", back);
    }

    /**
     * Phase 1 of the reboot case: connect and confirm the network is saved.
     * Run this, then {@code adb reboot}, then {@link #step2_verifyAutoConnectAfterReboot}.
     */
    @Test
    public void step1_prepareSavedNetwork() {
        reporter.describe("WIFI-EX-07a", "Prepare saved network before reboot");
        reporter.mechanism("requires external reboot mechanism");
        String ssid = config.wpa2Ssid();
        assumeNotNull("no wpa2_ssid provided", ssid);
        boolean ok = connectSecured(ssid, config.wpa2Pwd());
        snapshot();
        assertTrue("could not connect/save network before reboot", ok);
    }

    /**
     * Phase 2 of the reboot case: after a reboot, the saved network must
     * auto-connect without any UI interaction.
     */
    @Test
    public void step2_verifyAutoConnectAfterReboot() {
        reporter.describe("WIFI-EX-07b", "Auto-connect to saved network after reboot");
        reporter.mechanism("requires external reboot mechanism");
        String ssid = config.wpa2Ssid();
        assumeNotNull("no wpa2_ssid provided", ssid);
        // No UI actions: rely purely on the device auto-connecting post-boot.
        boolean connected = reader.awaitConnected(ssid, Math.max(60_000, config.reconnectTimeoutMs()));
        snapshot();
        assertTrue("did not auto-connect to " + ssid + " after reboot", connected);
    }
}
