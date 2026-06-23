package com.elo.wifitest.read;

import java.util.ArrayList;
import java.util.List;

/** Immutable holder for the current link's IPv4 / gateway / DNS details. */
public final class IpInfo {

    private final String ipv4;
    private final String gateway;
    private final int prefixLength;
    private final List<String> dns;

    public IpInfo(String ipv4, String gateway, int prefixLength, List<String> dns) {
        this.ipv4 = ipv4;
        this.gateway = gateway;
        this.prefixLength = prefixLength;
        this.dns = dns != null ? dns : new ArrayList<>();
    }

    public String ipv4() {
        return ipv4;
    }

    public String gateway() {
        return gateway;
    }

    public int prefixLength() {
        return prefixLength;
    }

    public List<String> dns() {
        return dns;
    }

    public boolean hasIpv4() {
        return ipv4 != null && !ipv4.isEmpty();
    }

    @Override
    public String toString() {
        return "IpInfo{ipv4=" + ipv4 + ", gateway=" + gateway
                + ", prefix=" + prefixLength + ", dns=" + dns + "}";
    }
}
