package com.hatami.autocustomers;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int CONTACTS_PERMISSION = 41;

    private static final int BG_DARK = 0xFF0E1722;
    private static final int CARD_DARK = 0xFF162232;
    private static final int ACCENT_GREEN = 0xFF16A34A;
    private static final int TEAL_START = 0xFF0EA5A4;
    private static final int TEAL_END = 0xFF108981;

    private FrameLayout rootContainer;
    private View splashView;
    private LinearLayout mainScreen;
    private FrameLayout drawerOverlay;
    private LinearLayout drawerPanel;

    private TextView totalCustomersTv;
    private TextView lastCustomerTv;
    private TextView drawerTotalTv;
    private TextView connectionStatusTv;
    private TextView warningBannerTv;
    private Switch serviceSwitch;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        getWindow().setStatusBarColor(BG_DARK);

        rootContainer = new FrameLayout(this);
        rootContainer.setBackgroundColor(BG_DARK);

        buildMainScreen();
        buildDrawerOverlay();
        buildSplashView();

        rootContainer.addView(mainScreen, fullMatch());
        rootContainer.addView(drawerOverlay, fullMatch());
        rootContainer.addView(splashView, fullMatch());

        setContentView(rootContainer);
        refreshStatus();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (splashView != null) {
                splashView.setVisibility(View.GONE);
            }
        }, 1200);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void buildMainScreen() {
        mainScreen = new LinearLayout(this);
        mainScreen.setOrientation(LinearLayout.VERTICAL);
        mainScreen.setBackgroundColor(BG_DARK);

        // Top Bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(16), dp(14), dp(16), dp(14));
        topBar.setBackgroundColor(CARD_DARK);

        Button menuBtn = new Button(this);
        menuBtn.setText("☰");
        menuBtn.setTextSize(18);
        menuBtn.setTextColor(Color.WHITE);
        menuBtn.setBackground(makeCardDrawable(0xFF1E2D40, 10));
        menuBtn.setOnClickListener(v -> openDrawer());
        topBar.addView(menuBtn, new LinearLayout.LayoutParams(dp(46), dp(42)));

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.setPadding(dp(12), 0, dp(12), 0);

        TextView appTitle = new TextView(this);
        appTitle.setText("الحطامي للهواتف الذكية");
        appTitle.setTextColor(Color.WHITE);
