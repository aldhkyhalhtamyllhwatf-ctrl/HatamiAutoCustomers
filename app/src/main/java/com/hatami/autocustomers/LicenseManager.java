package com.hatami.autocustomers;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class LicenseManager {
    // استبدل YOUR_DEPLOYMENT_ID برابط النشر النهائي لـ Google Apps Script المنتهي بـ /exec
    public static final String ENDPOINT = "https://script.google.com/macros/s/YOUR_DEPLOYMENT_ID/exec";
    public static final int FREE_LIMIT = 100;
    private static final String PREFS = "hatami_license_prefs";

    public interface Callback {
        void onResult(boolean ok, String message, String expiresAt);
    }

    public static String getDeviceId(Context ctx) {
        String id = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
        return id != null ? id : "unknown_device";
    }

    public static boolean isLocallyActive(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return sp.getBoolean("active", false);
    }

    public static String getSavedCode(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return sp.getString("code", "");
    }

    public static String getSavedExpiresAt(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return sp.getString("expires_at", "");
    }

    public static boolean canSaveMore(Context ctx, int currentSavedCount) {
        if (isLocallyActive(ctx)) {
            return true;
        }
        return currentSavedCount < FREE_LIMIT;
    }

    public static int getRemainingFree(Context ctx, int currentSavedCount) {
        if (isLocallyActive(ctx)) {
            return -1; // غير محدود
        }
        int remaining = FREE_LIMIT - currentSavedCount;
        return Math.max(0, remaining);
    }

    public static void clearLicense(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().clear().apply();
    }

    public static void activateCode(final Context ctx, final String code, final Callback cb) {
        new Thread(() -> {
            try {
                String deviceId = getDeviceId(ctx);
                JSONObject payload = new JSONObject();
                payload.put("action", "activate");
                payload.put("code", code.trim());
                payload.put("device_id", deviceId);

                URL url = new URL(ENDPOINT);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                }

                int status = conn.getResponseCode();
                InputStream is = (status >= 200 && status < 300) ? conn.getInputStream() : conn.getErrorStream();
                StringBuilder sb = new StringBuilder();
                if (is != null) {
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            sb.append(line);
                        }
                    }
                }
                conn.disconnect();

                JSONObject res = new JSONObject(sb.toString());
                boolean ok = res.optBoolean("ok", false);
                String msg = res.optString("message", ok ? "تم التفعيل بنجاح" : "كود غير صالح");
                String expiresAt = res.optString("expires_at", "");

                SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                sp.edit()
                        .putBoolean("active", ok)
                        .putString("code", code.trim())
                        .putString("expires_at", expiresAt)
                        .apply();

                if (cb != null) {
                    cb.onResult(ok, msg, expiresAt);
                }
            } catch (Exception e) {
                if (cb != null) {
                    cb.onResult(false, "تعذر الاتصال بالسيرفر: " + e.getMessage(), "");
                }
            }
        }).start();
    }
}
