package com.elo.wifitest.report;

import android.os.Build;
import android.util.Log;

import androidx.test.uiautomator.UiDevice;

import com.elo.wifitest.core.ScreenshotUtil;

import org.junit.AssumptionViolatedException;
import org.junit.rules.TestWatcher;
import org.junit.runner.Description;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * JUnit {@link TestWatcher} that records each test into a shared
 * {@link ReportModels.RunReport} and flushes JSON + HTML after every test (so a
 * crash still leaves a partial report). Tests enrich the current case via
 * {@link #describe}, {@link #attachSnapshot} and {@link #mechanism}.
 *
 * <p>All tests share one process and one {@link Store} instance, so the report
 * aggregates the whole run.
 */
public final class TestReporter extends TestWatcher {

    private static final String TAG = "TestReporter";

    private final File reportDir;
    private final UiDevice device;

    private long startMs;
    private ReportModels.CaseResult current;

    public TestReporter(File reportDir, UiDevice device) {
        this.reportDir = reportDir;
        this.device = device;
    }

    // --- enrichment API used by tests -------------------------------------

    public void describe(String caseId, String title) {
        ensureCurrent();
        current.caseId = caseId;
        current.title = title;
    }

    public void attachSnapshot(ReportModels.WifiSnapshot snapshot) {
        ensureCurrent();
        current.snapshot = snapshot;
    }

    public void mechanism(String mechanism) {
        ensureCurrent();
        current.mechanism = mechanism;
    }

    private void ensureCurrent() {
        if (current == null) {
            current = new ReportModels.CaseResult();
        }
    }

    // --- TestWatcher callbacks --------------------------------------------

    @Override
    protected void starting(Description d) {
        startMs = System.currentTimeMillis();
        current = new ReportModels.CaseResult();
        current.testClass = d.getClassName();
        current.testMethod = d.getMethodName();
    }

    @Override
    protected void succeeded(Description d) {
        current.outcome = ReportModels.Outcome.PASS;
    }

    @Override
    protected void failed(Throwable e, Description d) {
        current.outcome = ReportModels.Outcome.FAIL;
        current.failureMessage = String.valueOf(e.getMessage());
        current.failureTrace = stackToString(e);
        if (device != null) {
            String base = safe(d.getClassName()) + "." + safe(d.getMethodName()) + "-FAIL";
            current.screenshotPath = ScreenshotUtil.grab(device, reportDir, base);
            ScreenshotUtil.dumpHierarchy(device, reportDir, base);
        }
    }

    @Override
    protected void skipped(AssumptionViolatedException e, Description d) {
        current.outcome = ReportModels.Outcome.SKIPPED;
        current.skipReason = String.valueOf(e.getMessage());
    }

    @Override
    protected void finished(Description d) {
        if (current == null) {
            return;
        }
        current.durationMs = System.currentTimeMillis() - startMs;
        if (current.title == null) {
            current.title = current.testMethod;
        }
        Store.add(current);
        Store.flush(reportDir);
        current = null;
    }

    private static String stackToString(Throwable e) {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }

    private static String safe(String s) {
        return s == null ? "null" : s.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    // --- shared accumulator -----------------------------------------------

    /** Process-wide accumulator. Thread-safe via synchronized methods. */
    public static final class Store {
        private static final ReportModels.RunReport REPORT = newReport();
        private static String jsonName;
        private static String htmlName;

        private Store() {
        }

        private static ReportModels.RunReport newReport() {
            ReportModels.RunReport r = new ReportModels.RunReport();
            r.device = Build.MANUFACTURER + " " + Build.MODEL;
            r.androidVersion = Build.VERSION.RELEASE;
            r.sdkInt = Build.VERSION.SDK_INT;
            r.startedAtEpochMs = System.currentTimeMillis();
            long ts = r.startedAtEpochMs;
            jsonName = "wifi_report_" + ts + ".json";
            htmlName = "wifi_report_" + ts + ".html";
            return r;
        }

        public static synchronized void add(ReportModels.CaseResult c) {
            REPORT.cases.add(c);
        }

        /** Writes the current report state to JSON + HTML (idempotent overwrite). */
        public static synchronized void flush(File dir) {
            REPORT.finishedAtEpochMs = System.currentTimeMillis();
            REPORT.recompute();
            JsonWriter.write(REPORT, dir, jsonName);
            HtmlRenderer.write(REPORT, dir, htmlName);
            Log.i(TAG, "report flushed: " + REPORT.passed + "P/" + REPORT.failed
                    + "F/" + REPORT.skipped + "S of " + REPORT.total);
        }
    }
}
