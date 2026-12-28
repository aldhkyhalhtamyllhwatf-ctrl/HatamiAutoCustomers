package com.hatami.autocustomers;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int CONTACTS_PERMISSION = 41;
    private static final String SUPPORT_PHONE = "782136866";

    private static final int BG_DARK = 0xFF0E1722;
    private static final int CARD_DARK = 0xFF16222E;
    private static final int ACCENT_GREEN = 0xFF16A34A;
    private static final int TEAL_START = 0xFF0EA5A4;
    private static final int TEAL_END = 0xFF10B981;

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

    private void buildSplashView() {
        LinearLayout splash = new LinearLayout(this);
        splash.setOrientation(LinearLayout.VERTICAL);
        splash.setGravity(Gravity.CENTER);
        splash.setBackgroundColor(BG_DARK);
        splash.setPadding(48, 48, 48, 48);

        splash.addView(createLogoView(190));

        TextView title = new TextView(this);
        title.setText("حفظ الأرقام تلقائياً | الحطامي");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 28, 0, 10);
        splash.addView(title);

        TextView sub = new TextView(this);
        sub.setText("الحطامي للهواتف الذكية - جملة وتجزئة");
        sub.setTextColor(0xFFEAB308);
        sub.setTextSize(14);
        sub.setGravity(Gravity.CENTER);
        splash.addView(sub);

        ProgressBar spinner = new ProgressBar(this);
        LinearLayout.LayoutParams spParams = new LinearLayout.LayoutParams(96, 96);
        spParams.topMargin = 48;
        splash.addView(spinner, spParams);

        TextView loading = new TextView(this);
        loading.setText("جاري تهيئة التطبيق والتحقق من الخدمة...");
        loading.setTextColor(0xFF94A3B8);
        loading.setTextSize(13);
        loading.setPadding(0, 24, 0, 0);
        splash.addView(loading);

        splashView = splash;
    }

    private void buildMainScreen() {
        mainScreen = new LinearLayout(this);
        mainScreen.setOrientation(LinearLayout.VERTICAL);
        mainScreen.setBackgroundColor(BG_DARK);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(24, 28, 24, 20);
        topBar.setBackgroundColor(0xFF121D2B);

        Button menuBtn = new Button(this);
        menuBtn.setText("☰");
        menuBtn.setTextColor(Color.WHITE);
        menuBtn.setTextSize(20);
        menuBtn.setBackgroundColor(Color.TRANSPARENT);
        menuBtn.setOnClickListener(v -> openDrawer(true));
        topBar.addView(menuBtn, new LinearLayout.LayoutParams(120, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText("لوحة التحكم");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER);
        topBar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button refreshBtn = new Button(this);
        refreshBtn.setText("↻");
        refreshBtn.setTextColor(0xFF10B981);
        refreshBtn.setTextSize(20);
        refreshBtn.setBackgroundColor(Color.TRANSPARENT);
        refreshBtn.setOnClickListener(v -> {
            refreshStatus();
            Toast.makeText(this, "تم تحديث الحالة", Toast.LENGTH_SHORT).show();
        });
        topBar.addView(refreshBtn, new LinearLayout.LayoutParams(120, ViewGroup.LayoutParams.WRAP_CONTENT));

        mainScreen.addView(topBar);

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(24, 24, 24, 36);
        scroll.addView(content);

        // بطاقة التعريف والوصول السريع لواتساب
        LinearLayout planCard = createDarkCard(0xFF112A2A, 0xFF134E4A);
        TextView planTitle = new TextView(this);
        planTitle.setText("الحطامي للهواتف الذكية");
        planTitle.setTextColor(Color.WHITE);
        planTitle.setTextSize(18);
        planCard.addView(planTitle);

        TextView planDesc = new TextView(this);
        planDesc.setText("افتح محادثة واتساب غير محفوظ رقمها. إذا ظهر رقم الهاتف في شريط المحادثة، سيحفظه التطبيق باسم عميل رقم 1 ثم 2 وهكذا دون تكرار.");
        planDesc.setTextColor(0xFF99F6E4);
        planDesc.setTextSize(13);
        planDesc.setPadding(0, 8, 0, 18);
        planCard.addView(planDesc);

        Button openWaBtn = createSolidButton("فتح واتساب / واتساب الأعمال", ACCENT_GREEN);
        openWaBtn.setOnClickListener(v -> openWhatsApp());
        planCard.addView(openWaBtn);

        content.addView(planCard, marginBottom(16));

        // بطاقة حالة الاتصال
        LinearLayout connCard = createDarkCard(0xFF11262B, 0xFF14532D);
        connectionStatusTv = new TextView(this);
        connectionStatusTv.setText("حالة الاتصال: جاري الفحص...");
        connectionStatusTv.setTextColor(0xFF4ADE80);
        connectionStatusTv.setTextSize(15);
        connCard.addView(connectionStatusTv);
        content.addView(connCard, marginBottom(16));

        // بطاقة حالة الخدمة
        LinearLayout serviceCard = createDarkCard(CARD_DARK, 0xFF243447);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView sTitle = new TextView(this);
        sTitle.setText("حالة الخدمة");
        sTitle.setTextColor(Color.WHITE);
        sTitle.setTextSize(16);
        labels.addView(sTitle);

        TextView sSub = new TextView(this);
        sSub.setText("رصد محادثات واتساب وحفظ العملاء");
        sSub.setTextColor(0xFF34D399);
        sSub.setTextSize(13);
        labels.addView(sSub);

        row.addView(labels, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        serviceSwitch = new Switch(this);
        serviceSwitch.setOnCheckedChangeListener((btn, isChecked) -> {
            if (isChecked && !isPackageAccessibilityEnabled()) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            }
        });
        row.addView(serviceSwitch);
        serviceCard.addView(row);

        warningBannerTv = new TextView(this);
        warningBannerTv.setText("⚠ يرجى منح صلاحية جهات الاتصال وتفعيل خدمة إمكانية الوصول يدوياً من إعدادات أندرويد.");
        warningBannerTv.setTextColor(0xFFFCA5A5);
        warningBannerTv.set
