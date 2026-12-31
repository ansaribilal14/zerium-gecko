package com.zerium.gecko;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Self-hosted update check.
 *
 * Once a day on launch the app fetches a small static JSON manifest
 * (https://momoverse.cv/apps/zerium-gecko/latest.json) of the form
 * {"versionCode":N,"versionName":"x.y.z","apkUrl":"https://...","notes":"..."}.
 * If the manifest advertises a newer versionCode than the installed build, a
 * dismissible dialog offers to open the APK download URL. Dismissing the
 * dialog suppresses that version; a later version prompts again.
 *
 * Privacy: this is an update check only, not telemetry. The request carries
 * no identifiers, no query parameters, no cookies and no device or version
 * information (the User-Agent is the bare app name, replacing the platform
 * default that would include the device model). Nothing is reported back;
 * the only state kept is the last-check time and the dismissed version,
 * stored locally. Any failure (offline, 404, malformed manifest) is silent.
 */
public final class UpdateChecker {

    static final String MANIFEST_URL = "https://momoverse.cv/apps/zerium-gecko/latest.json";
    static final long CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L;
    private static final String PREFS = "zerium_update_check";
    private static final String KEY_LAST_CHECK = "last_check_ms";
    private static final String KEY_DISMISSED = "dismissed_version_code";
    private static final int MAX_MANIFEST_BYTES = 64 * 1024;

    private UpdateChecker() {}

    /** Parsed update manifest. */
    static final class Manifest {
        final int versionCode;
        final String versionName;
        final String apkUrl;
        final String notes;

        Manifest(int versionCode, String versionName, String apkUrl, String notes) {
            this.versionCode = versionCode;
            this.versionName = versionName;
            this.apkUrl = apkUrl;
            this.notes = notes;
        }
    }

    /** True when the daily check is due. */
    static boolean isDue(long lastCheckMs, long nowMs) {
        return lastCheckMs == 0L || nowMs < lastCheckMs
                || nowMs - lastCheckMs >= CHECK_INTERVAL_MS;
    }

    /** True when the manifest version should prompt on this install. */
    static boolean shouldPrompt(int remoteVersionCode, int currentVersionCode,
                                int dismissedVersionCode) {
        return remoteVersionCode > currentVersionCode
                && remoteVersionCode > dismissedVersionCode;
    }

    /**
     * Parses and validates a manifest body. Returns null for anything that is
     * not a well-formed manifest with an HTTPS APK URL.
     */
    static Manifest parse(String body) {
        try {
            JSONObject o = new JSONObject(body);
            int versionCode = o.getInt("versionCode");
            String apkUrl = o.getString("apkUrl").trim();
            if (versionCode <= 0 || !apkUrl.startsWith("https://")) return null;
            return new Manifest(versionCode,
                    o.optString("versionName", "").trim(),
                    apkUrl,
                    o.optString("notes", "").trim());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Runs the daily update check, if due. Call from the main activity's
     * onCreate; safe to call on every launch (the daily gate is internal).
     */
    public static void checkOnLaunch(Activity activity) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS, Activity.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        if (!isDue(sp.getLong(KEY_LAST_CHECK, 0L), now)) return;
        // Stamp the attempt up front so a failing check is retried tomorrow,
        // not on every launch.
        sp.edit().putLong(KEY_LAST_CHECK, now).apply();
        final int current = currentVersionCode(activity);
        if (current <= 0) return;
        final int dismissed = sp.getInt(KEY_DISMISSED, 0);
        new Thread(() -> {
            Manifest m = parse(fetchManifest());
            if (m == null || !shouldPrompt(m.versionCode, current, dismissed)) return;
            new Handler(Looper.getMainLooper()).post(() -> showDialog(activity, sp, m));
        }, "zerium-update-check").start();
    }

    private static int currentVersionCode(Activity activity) {
        try {
            PackageInfo pi = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0);
            long code = Build.VERSION.SDK_INT >= 28
                    ? pi.getLongVersionCode() : pi.versionCode;
            return (int) code;
        } catch (Exception e) {
            return -1;
        }
    }

    /** Fetches the manifest body, or null on any failure. Sends no identifiers. */
    private static String fetchManifest() {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(MANIFEST_URL).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setInstanceFollowRedirects(false);
            // Bare app name only: the platform default User-Agent would carry
            // the Android version and device model, which an update check
            // does not need.
            conn.setRequestProperty("User-Agent", "ZeriumG");
            conn.setRequestProperty("Accept", "application/json");
            if (conn.getResponseCode() != 200) return null;
            try (InputStream is = conn.getInputStream();
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = is.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    if (out.size() > MAX_MANIFEST_BYTES) return null;
                }
                return out.toString(StandardCharsets.UTF_8.name());
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static void showDialog(Activity activity, SharedPreferences sp, Manifest m) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        StringBuilder msg = new StringBuilder();
        msg.append("Zerium G");
        if (!m.versionName.isEmpty()) msg.append(' ').append(m.versionName);
        msg.append(" is available.");
        if (!m.notes.isEmpty()) msg.append("\n\n").append(m.notes);
        new AlertDialog.Builder(activity)
                .setTitle("Update available")
                .setMessage(msg.toString())
                .setPositiveButton("Download", (d, w) -> {
                    try {
                        activity.startActivity(
                                new Intent(Intent.ACTION_VIEW, Uri.parse(m.apkUrl)));
                    } catch (Exception ignored) {
                        // No handler for the URL: nothing sensible to do.
                    }
                })
                .setNegativeButton("Later", (d, w) -> dismiss(sp, m.versionCode))
                .setOnCancelListener(d -> dismiss(sp, m.versionCode))
                .show();
    }

    private static void dismiss(SharedPreferences sp, int versionCode) {
        sp.edit().putInt(KEY_DISMISSED, versionCode).apply();
    }
}
