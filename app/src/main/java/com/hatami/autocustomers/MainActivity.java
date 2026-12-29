package com.hatami.autocustomers;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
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
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int CONTACTS_PERMISSION = 41;
    private static final String PREFS_NAME = "customers";
    private static final String KEY_PREFIX = "prefix";
    private static final String KEY_LIMIT_REACHED = "limit_reached";
    private static final String KEY_LIMIT_DIALOG_SHOWN = "limit_dialog_shown";
    private static final String DEFAULT_PREFIX = "عميل رقم ";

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
    private TextView infoBodyTv;
    private EditText prefixInput;
    private Switch serviceSwitch;
    private Button activateMainBtn;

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
            maybeShowLimitDialog();
        }, 1200);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        if (splashView == null || splashView.getVisibility() != View.VISIBLE) {
            maybeShowLimitDialog();
        }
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
        appTitle.setTextSize(19);

        TextView appSub = new TextView(this);
        appSub.setText("حفظ عملاء واتساب تلقائياً");
        appSub.setTextColor(0xFF94A3B8);
        appSub.setTextSize(12);

        titleBox.addView(appTitle);
        titleBox.addView(appSub);
        topBar.addView(titleBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView logoView = new ImageView(this);
        int logoRes = getResources().getIdentifier("hatami_logo", "drawable", getPackageName());
        if (logoRes != 0) {
            logoView.setImageResource(logoRes);
            logoView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            topBar.addView(logoView, new LinearLayout.LayoutParams(dp(42), dp(42)));
        }

        mainScreen.addView(topBar, fullWidth());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(24));

        // Warning / Status Banner
        warningBannerTv = new TextView(this);
        warningBannerTv.setTextColor(Color.WHITE);
        warningBannerTv.setTextSize(13);
        warningBannerTv.setPadding(dp(14), dp(12), dp(14), dp(12));
        warningBannerTv.setBackground(makeCardDrawable(0xFF3B1D24, 12));
        warningBannerTv.setOnClickListener(v -> {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            if (prefs.getBoolean(KEY_LIMIT_REACHED, false)) {
                showActivationDialog();
            }
        });
        content.addView(warningBannerTv, withBottomMargin(fullWidth(), 14));

        // Stats Card
        LinearLayout statsCard = new LinearLayout(this);
        statsCard.setOrientation(LinearLayout.VERTICAL);
        statsCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        statsCard.setBackground(makeCardDrawable(CARD_DARK, 16));

        TextView statsHeader = new TextView(this);
        statsHeader.setText("إحصائيات العملاء");
        statsHeader.setTextColor(0xFFCBD5E1);
        statsHeader.setTextSize(14);
        statsCard.addView(statsHeader);

        totalCustomersTv = new TextView(this);
        totalCustomersTv.setText("0");
        totalCustomersTv.setTextColor(0xFF34D399);
        totalCustomersTv.setTextSize(34);
        totalCustomersTv.setPadding(0, dp(6), 0, dp(4));
        statsCard.addView(totalCustomersTv);

        lastCustomerTv = new TextView(this);
        lastCustomerTv.setText("آخر عميل محفوظ: لا يوجد بعد");
        lastCustomerTv.setTextColor(0xFF94A3B8);
        lastCustomerTv.setTextSize(13);
        statsCard.addView(lastCustomerTv);

        content.addView(statsCard, withBottomMargin(fullWidth(), 14));

        // Naming Prefix Card
        LinearLayout prefixCard = new LinearLayout(this);
        prefixCard.setOrientation(LinearLayout.VERTICAL);
        prefixCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        prefixCard.setBackground(makeCardDrawable(CARD_DARK, 16));

        TextView prefixTitle = new TextView(this);
        prefixTitle.setText("تسمية الأرقام المحفوظة");
        prefixTitle.setTextColor(Color.WHITE);
        prefixTitle.setTextSize(14);
        prefixCard.addView(prefixTitle, withBottomMargin(fullWidth(), 8));

        prefixInput = new EditText(this);
        prefixInput.setHint("مثال: زبون رقم أو عميل الحطامي");
        prefixInput.setHintTextColor(0xFF64748B);
        prefixInput.setTextColor(Color.WHITE);
        prefixInput.setTextSize(14);
        prefixInput.setSingleLine(true);
        prefixInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        prefixInput.setBackground(makeCardDrawable(0xFF0E1722, 10));
        prefixCard.addView(prefixInput, withBottomMargin(fullWidth(), 10));

        Button savePrefixBtn = createActionButton("حفظ التسمية", TEAL_START, TEAL_END);
        savePrefixBtn.setOnClickListener(v -> savePrefix());
        prefixCard.addView(savePrefixBtn, fullWidth());

        content.addView(prefixCard, withBottomMargin(fullWidth(), 14));

        // Service Switch Card
        LinearLayout switchCard = new LinearLayout(this);
        switchCard.setOrientation(LinearLayout.HORIZONTAL);
        switchCard.setGravity(Gravity.CENTER_VERTICAL);
        switchCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        switchCard.setBackground(makeCardDrawable(CARD_DARK, 16));

        LinearLayout switchTexts = new LinearLayout(this);
        switchTexts.setOrientation(LinearLayout.VERTICAL);

        TextView switchTitle = new TextView(this);
        switchTitle.setText("خدمة حفظ الأرقام");
        switchTitle.setTextColor(Color.WHITE);
        switchTitle.setTextSize(15);

        connectionStatusTv = new TextView(this);
        connectionStatusTv.setTextColor(0xFF94A3B8);
        connectionStatusTv.setTextSize(12);

        switchTexts.addView(switchTitle);
        switchTexts.addView(connectionStatusTv);
        switchCard.addView(switchTexts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        serviceSwitch = new Switch(this);
        serviceSwitch.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        switchCard.addView(serviceSwitch);

        content.addView(switchCard, withBottomMargin(fullWidth(), 16));

        // Action Buttons
        activateMainBtn = createActionButton("تفعيل الاشتراك", 0xFFB45309, 0xFFD97706);
        activateMainBtn.setOnClickListener(v -> showActivationDialog());
        content.addView(activateMainBtn, withBottomMargin(fullWidth(), 10));

        Button permBtn = createActionButton("السماح بالوصول لجهات الاتصال", TEAL_START, TEAL_END);
        permBtn.setOnClickListener(v -> requestContacts());
        content.addView(permBtn, withBottomMargin(fullWidth(), 10));

        Button accBtn = createActionButton("تفعيل خدمة إمكانية الوصول", 0xFF1E3A8A, 0xFF1D4ED8);
        accBtn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        content.addView(accBtn, withBottomMargin(fullWidth(), 10));

        Button waBtn = createActionButton("فتح واتساب", ACCENT_GREEN, 0xFF15803D);
        waBtn.setOnClickListener(v -> openWhatsApp());
        content.addView(waBtn, withBottomMargin(fullWidth(), 14));

        // Instructions Card
        LinearLayout infoCard = new LinearLayout(this);
        infoCard.setOrientation(LinearLayout.VERTICAL);
        infoCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        infoCard.setBackground(makeCardDrawable(CARD_DARK, 16));

        TextView infoTitle = new TextView(this);
        infoTitle.setText("طريقة العمل");
        infoTitle.setTextColor(Color.WHITE);
        infoTitle.setTextSize(14);
        infoCard.addView(infoTitle);

        infoBodyTv = new TextView(this);
        infoBodyTv.setTextColor(0xFF94A3B8);
        infoBodyTv.setTextSize(13);
        infoBodyTv.setPadding(0, dp(6), 0, 0);
        infoCard.addView(infoBodyTv);

        content.addView(infoCard, fullWidth());

        scroll.addView(content);
        mainScreen.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
    }

    private void buildDrawerOverlay() {
        drawerOverlay = new FrameLayout(this);
        drawerOverlay.setBackgroundColor(0x99000000);
        drawerOverlay.setVisibility(View.GONE);
        drawerOverlay.setOnClickListener(v -> closeDrawer());

        drawerPanel = new LinearLayout(this);
        drawerPanel.setOrientation(LinearLayout.VERTICAL);
        drawerPanel.setBackgroundColor(CARD_DARK);
        drawerPanel.setPadding(dp(20), dp(28), dp(20), dp(20));
        drawerPanel.setOnClickListener(v -> {});

        TextView dTitle = new TextView(this);
        dTitle.setText("الحطامي للهواتف الذكية");
        dTitle.setTextColor(Color.WHITE);
        dTitle.setTextSize(20);
        drawerPanel.addView(dTitle);

        drawerTotalTv = new TextView(this);
        drawerTotalTv.setTextColor(0xFF34D399);
        drawerTotalTv.setTextSize(13);
        drawerTotalTv.setPadding(0, dp(6), 0, dp(18));
        drawerPanel.addView(drawerTotalTv);

        Button dLicense = createActionButton("تفعيل الاشتراك", 0xFFB45309, 0xFFD97706);
        dLicense.setOnClickListener(v -> {
            closeDrawer();
            showActivationDialog();
        });
        drawerPanel.addView(dLicense, withBottomMargin(fullWidth(), 10));

        Button dContacts = createActionButton("صلاحيات جهات الاتصال", TEAL_START, TEAL_END);
        dContacts.setOnClickListener(v -> {
            closeDrawer();
            requestContacts();
        });
        drawerPanel.addView(dContacts, withBottomMargin(fullWidth(), 10));

        Button dAcc = createActionButton("إعدادات إمكانية الوصول", 0xFF1E3A8A, 0xFF1D4ED8);
        dAcc.setOnClickListener(v -> {
            closeDrawer();
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        });
        drawerPanel.addView(dAcc, withBottomMargin(fullWidth(), 10));

        Button dWa = createActionButton("فتح واتساب", ACCENT_GREEN, 0xFF15803D);
        dWa.setOnClickListener(v -> {
            closeDrawer();
            openWhatsApp();
        });
        drawerPanel.addView(dWa, fullWidth());

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(270), ViewGroup.LayoutParams.MATCH_PARENT);
        params.gravity = Gravity.END;
        drawerOverlay.addView(drawerPanel, params);
    }

    private void showActivationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("تفعيل الاشتراك");

        final EditText input = new EditText(this);
        input.setHint("أدخل كود التفعيل");
        String savedCode = LicenseManager.getSavedCode(this);
        if (savedCode != null && !savedCode.isEmpty()) {
