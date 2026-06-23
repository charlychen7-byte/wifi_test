package com.elo.wifitest.report;

import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

/** Serializes a {@link ReportModels.RunReport} to a pretty-printed JSON file. */
public final class JsonWriter {

    private static final String TAG = "JsonWriter";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private JsonWriter() {
    }

    /** Writes the report and returns the file, or null on failure. */
    public static File write(ReportModels.RunReport report, File dir, String fileName) {
        if (!dir.exists() && !dir.mkdirs()) {
            Log.w(TAG, "could not create report dir: " + dir);
        }
        File out = new File(dir, fileName);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(out), StandardCharsets.UTF_8)) {
            GSON.toJson(report, w);
            Log.i(TAG, "wrote JSON report: " + out.getAbsolutePath());
            return out;
        } catch (IOException e) {
            Log.e(TAG, "failed to write JSON report", e);
            return null;
        }
    }
}
