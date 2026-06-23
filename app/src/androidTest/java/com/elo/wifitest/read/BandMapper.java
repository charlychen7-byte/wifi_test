package com.elo.wifitest.read;

/**
 * Pure mapping from a WiFi center frequency (MHz) to a {@link WifiBand}.
 * No Android dependencies, so it is unit-testable on the JVM.
 */
public final class BandMapper {

    private BandMapper() {
    }

    /**
     * Classifies a center frequency in MHz.
     *
     * <ul>
     *   <li>2400–2500 MHz &rarr; 2.4 GHz</li>
     *   <li>4900–5895 MHz &rarr; 5 GHz</li>
     *   <li>5925–7125 MHz &rarr; 6 GHz (WiFi 6E / 7)</li>
     * </ul>
     */
    public static WifiBand fromFrequencyMhz(int freqMhz) {
        if (freqMhz >= 2400 && freqMhz <= 2500) {
            return WifiBand.BAND_2_4_GHZ;
        }
        if (freqMhz >= 5925 && freqMhz <= 7125) {
            return WifiBand.BAND_6_GHZ;
        }
        if (freqMhz >= 4900 && freqMhz < 5925) {
            return WifiBand.BAND_5_GHZ;
        }
        return WifiBand.UNKNOWN;
    }
}
