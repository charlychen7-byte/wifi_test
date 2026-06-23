package com.elo.wifitest.report;

import java.util.ArrayList;
import java.util.List;

/**
 * Plain POJOs serialized to JSON by Gson and rendered to HTML by
 * {@link HtmlRenderer}. Field names become JSON keys.
 */
public final class ReportModels {

    private ReportModels() {
    }

    /** Outcome of a single test method. */
    public enum Outcome {
        PASS, FAIL, SKIPPED
    }

    /** A snapshot of the WiFi state captured at assertion time. */
    public static final class WifiSnapshot {
        public String ssid;
        public String bssid;
        public int rssiDbm;
        public int linkSpeedMbps;
        public int frequencyMhz;
        public String band;
        public int wifiStandard;
        public int securityType;
        public String mac;
        public boolean macRandomized;
        public String ipv4;
        public String gateway;
        public List<String> dns = new ArrayList<>();
        public boolean validatedInternet;
    }

    /** Result for one test case. */
    public static final class CaseResult {
        public String caseId;        // e.g. "WIFI-BC-03", cross-references the spec workbook
        public String testClass;
        public String testMethod;
        public String title;
        public Outcome outcome;
        public long durationMs;
        public String failureMessage;
        public String failureTrace;
        public String skipReason;
        public String mechanism;     // e.g. "UIAutomator" / "adb" for airplane-mode etc.
        public String screenshotPath;
        public WifiSnapshot snapshot;
    }

    /** Top-level report for one instrumentation run. */
    public static final class RunReport {
        public String device;
        public String androidVersion;
        public int sdkInt;
        public long startedAtEpochMs;
        public long finishedAtEpochMs;
        public int total;
        public int passed;
        public int failed;
        public int skipped;
        public List<CaseResult> cases = new ArrayList<>();

        public void recompute() {
            total = cases.size();
            passed = failed = skipped = 0;
            for (CaseResult c : cases) {
                if (c.outcome == Outcome.PASS) {
                    passed++;
                } else if (c.outcome == Outcome.FAIL) {
                    failed++;
                } else {
                    skipped++;
                }
            }
        }
    }
}
