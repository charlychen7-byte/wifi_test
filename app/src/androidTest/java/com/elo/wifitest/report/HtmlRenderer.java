package com.elo.wifitest.report;

import android.text.TextUtils;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

/** Renders a {@link ReportModels.RunReport} as a single self-contained HTML file. */
public final class HtmlRenderer {

    private static final String TAG = "HtmlRenderer";

    private HtmlRenderer() {
    }

    public static File write(ReportModels.RunReport r, File dir, String fileName) {
        if (!dir.exists() && !dir.mkdirs()) {
            Log.w(TAG, "could not create report dir: " + dir);
        }
        File out = new File(dir, fileName);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(out), StandardCharsets.UTF_8)) {
            w.write(render(r));
            Log.i(TAG, "wrote HTML report: " + out.getAbsolutePath());
            return out;
        } catch (IOException e) {
            Log.e(TAG, "failed to write HTML report", e);
            return null;
        }
    }

    private static String render(ReportModels.RunReport r) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\">");
        sb.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">");
        sb.append("<title>WiFi Automation Test Report</title><style>");
        sb.append("body{font-family:-apple-system,Segoe UI,Roboto,Arial,sans-serif;margin:24px;color:#1a1a1a;background:#fafafa}");
        sb.append("h1{font-size:20px}.meta{color:#555;font-size:13px;margin-bottom:16px}");
        sb.append(".summary{display:flex;gap:12px;margin:16px 0}");
        sb.append(".chip{padding:8px 14px;border-radius:8px;font-weight:600;font-size:14px}");
        sb.append(".pass{background:#e6f4ea;color:#137333}.fail{background:#fce8e6;color:#c5221f}.skip{background:#fef7e0;color:#b06000}");
        sb.append("table{border-collapse:collapse;width:100%;background:#fff;font-size:13px}");
        sb.append("th,td{border:1px solid #e0e0e0;padding:8px 10px;text-align:left;vertical-align:top}");
        sb.append("th{background:#f1f3f4}tr.r-PASS td.status{color:#137333;font-weight:600}");
        sb.append("tr.r-FAIL td.status{color:#c5221f;font-weight:600}tr.r-SKIPPED td.status{color:#b06000;font-weight:600}");
        sb.append("pre{white-space:pre-wrap;margin:4px 0;font-size:12px;color:#777}");
        sb.append(".small{color:#777;font-size:12px}");
        sb.append("</style></head><body>");

        sb.append("<h1>WiFi Automation Test Report</h1>");
        sb.append("<div class=\"meta\">Device: ").append(esc(r.device))
                .append(" &middot; Android ").append(esc(r.androidVersion))
                .append(" (API ").append(r.sdkInt).append(")")
                .append(" &middot; Started ").append(fmt(r.startedAtEpochMs))
                .append(" &middot; Finished ").append(fmt(r.finishedAtEpochMs))
                .append("</div>");

        sb.append("<div class=\"summary\">");
        sb.append("<span class=\"chip\">Total ").append(r.total).append("</span>");
        sb.append("<span class=\"chip pass\">Pass ").append(r.passed).append("</span>");
        sb.append("<span class=\"chip fail\">Fail ").append(r.failed).append("</span>");
        sb.append("<span class=\"chip skip\">Skip ").append(r.skipped).append("</span>");
        sb.append("</div>");

        sb.append("<table><thead><tr>");
        sb.append("<th>Case ID</th><th>Title</th><th>Status</th><th>Duration</th><th>Details</th><th>WiFi state</th>");
        sb.append("</tr></thead><tbody>");

        for (ReportModels.CaseResult c : r.cases) {
            sb.append("<tr class=\"r-").append(c.outcome).append("\">");
            sb.append("<td>").append(esc(c.caseId)).append("</td>");
            sb.append("<td>").append(esc(c.title))
                    .append("<div class=\"small\">").append(esc(c.testClass)).append('#').append(esc(c.testMethod)).append("</div></td>");
            sb.append("<td class=\"status\">").append(c.outcome).append("</td>");
            sb.append("<td>").append(c.durationMs).append(" ms</td>");

            sb.append("<td>");
            if (!TextUtils.isEmpty(c.mechanism)) {
                sb.append("<div class=\"small\">mechanism: ").append(esc(c.mechanism)).append("</div>");
            }
            if (!TextUtils.isEmpty(c.skipReason)) {
                sb.append("<div class=\"small\">skipped: ").append(esc(c.skipReason)).append("</div>");
            }
            if (!TextUtils.isEmpty(c.failureMessage)) {
                sb.append("<pre>").append(esc(c.failureMessage)).append("</pre>");
            }
            if (!TextUtils.isEmpty(c.screenshotPath)) {
                String rel = "screenshots/" + new File(c.screenshotPath).getName();
                sb.append("<div><a href=\"").append(esc(rel)).append("\">screenshot</a></div>");
            }
            sb.append("</td>");

            sb.append("<td class=\"small\">").append(renderSnapshot(c.snapshot)).append("</td>");
            sb.append("</tr>");
        }

        sb.append("</tbody></table></body></html>");
        return sb.toString();
    }

    private static String renderSnapshot(ReportModels.WifiSnapshot s) {
        if (s == null) {
            return "&ndash;";
        }
        StringBuilder b = new StringBuilder();
        if (s.ssid != null) {
            b.append("SSID ").append(esc(s.ssid)).append("<br>");
        }
        b.append("RSSI ").append(s.rssiDbm).append(" dBm<br>");
        b.append("Band ").append(esc(s.band)).append(" (").append(s.frequencyMhz).append(" MHz)<br>");
        b.append("Link ").append(s.linkSpeedMbps).append(" Mbps<br>");
        if (s.ipv4 != null) {
            b.append("IP ").append(esc(s.ipv4)).append(" gw ").append(esc(s.gateway)).append("<br>");
        }
        if (s.mac != null) {
            b.append("MAC ").append(esc(s.mac)).append(s.macRandomized ? " (rand)" : "").append("<br>");
        }
        b.append("Internet ").append(s.validatedInternet ? "validated" : "not validated");
        return b.toString();
    }

    private static String fmt(long epochMs) {
        if (epochMs <= 0) {
            return "&ndash;";
        }
        // Render as ISO-ish UTC without pulling in extra formatters at test time.
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
                .format(new java.util.Date(epochMs));
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
