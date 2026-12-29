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
    public static final String ENDPOINT = "https://script.google.com/macros/s/YOUR_DEPLOYMENT_ID/exec";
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
    
