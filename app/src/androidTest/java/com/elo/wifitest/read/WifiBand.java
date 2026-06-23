package com.elo.wifitest.read;

/** WiFi frequency band classification. */
public enum WifiBand {
    BAND_2_4_GHZ("2.4GHz"),
    BAND_5_GHZ("5GHz"),
    BAND_6_GHZ("6GHz"),
    UNKNOWN("unknown");

    private final String label;

    WifiBand(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
