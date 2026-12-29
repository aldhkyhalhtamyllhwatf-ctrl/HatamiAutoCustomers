package com.hatami.autocustomers;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int CONTACTS_PERMISSION = 41;
    private static final String PREFS_NAME = "customers";
    private static final String KEY_PREFIX = "prefix";
    private static final String KEY_LIMIT_REACHED = "limit_reached";
    private static final String KEY_LIMIT_DIALOG_SHOWN = "limit_dialog_shown";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_GMAIL_EMAIL = "gmail_email";
    private static final String KEY_AUTO_SYNC = "auto_sync";
    private static final String KEY_AUTO_EXPORT = "auto_export";
    private static final String DEFAULT_PREFIX = "عميل رقم ";

    private static final String SUPPORT_PHONE = "967782136866";

    private static final int ACCENT_GREEN = 0xFF16A34A;
    private static final int TEAL_START = 0xFF0EA5A4;
    private static final int TEAL_END = 0xFF108981;
    private static final int GOLD_ACCENT = 0xFFEAB308;

    private static class ThemePalette {
        final boolean dark;
        final int bg;
        final int cardStart;
        final int cardEnd;
        final int border;
        final int textPrimary;
        final int textMuted;
        final int inputBg;

        ThemePalette(boolean dark) {
            this.dark = dark;
            if (dark) {
                bg = 0xFF09111A;
                cardStart = 0xFF132234;
                cardEnd = 0xFF0E1A28;
                border = 0xFF22364D;
                textPrimary = Color.WHITE;
                textMuted = 0xFF94A3B8;
                inputBg = 0xFF0A1420;
            } else {
                bg = 0xFFF1F5F9;
                cardStart = 0xFFFFFFFF;
                cardEnd = 0xFFF8FAFC;
                border = 0xFFCBD5E1;
                textPrimary = 0xFF0F172A;
                textMuted = 0xFF475569;
                inputBg = 0xFFE2E8F0;
            }
        }
    }

    private ThemePalette palette;

    private FrameLayout rootContainer;
    private View splashView;
    private LinearLayout mainScreen;
    private FrameLayout drawerOverlay;
    private LinearLayout drawerPanel;

    private TextView heroStatusDotTv;
    private TextView heroStatusTextTv;
    private TextView drawerTotalTv;
    private TextView statTotalTv;
    private TextView statLastPhoneTv;
    private TextView planBadgeTv;
    private TextView connectionStatusTv;
    private TextView warningBannerTv;
    private EditText gmailInput;
    private Switch darkModeSwitch;
    private Switch autoSyncSwitch;
    private Switch autoExportSwitch;

    private View subscriptionCardView;
    private TextView tvPlanTitle;
    private TextView tvPlanSubtitle;
    private View layoutUsageBox;
    private TextView tvUsageSummary;
    private ProgressBar progressFreeQuota;
    private Button btnDirectActivate;
    private ImageButton btnSupportCall;
    private ImageButton btnSupportWhatsApp;
    private TextView tvSupportPhone;

    private boolean pendingExportAfterPermission = false;
    private String currentLastPhone = "لا يوجد";

    private static class CustomerRecord {
        final String name;
        final String phone;

        CustomerRecord(String name, String phone) {
            this.name = name;
            this.phone = phone;
        }
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        palette = new ThemePalette(isDarkMode());

        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        getWindow().setStatusBarColor(palette.bg);

        rootContainer = new FrameLayout(this);
        rootContainer.setBackgroundColor(palette.bg);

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
                splashView.animate()
                        .alpha(0f)
                        .setDuration(280)
                        .withEndAction(() -> splashView.setVisibility(View.GONE))
                        .start();
            }
            maybeShowLimitDialog();
        }, 1000);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        if (splashView == null || splashView.getVisibility() != View.VISIBLE) {
            maybeShowLimitDialog();
        }
    }

    private AlertDialog.Builder darkDialogBuilder() {
        return new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK);
    }

    private void styleDarkDialog(AlertDialog dialog) {
        if (dialog.getWindow() != null) {
            GradientDrawable bg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xFF152538, 0xFF0E1926}
            );
            bg.setCornerRadius(dp(20));
            bg.setStroke(dp(1), 0xFF2B435E);
            dialog.getWindow().setBackgroundDrawable(bg);
        }
    }

    private boolean isDarkMode() {
        return getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getBoolean(KEY_DARK_MODE, true);
    }

    private void buildMainScreen() {
        mainScreen = new LinearLayout(this);
        mainScreen.setOrientation(LinearLayout.VERTICAL);
        mainScreen.setBackgroundColor(palette.bg);

        // شريط علوي أنيق
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(12), dp(12), dp(12), dp(12));
        topBar.setBackgroundColor(palette.cardStart);

        ImageButton themeBtn = new ImageButton(this);
        themeBtn.setImageResource(android.R.drawable.ic_menu_day);
        themeBtn.setBackground(makeCardDrawable(palette.inputBg, 10));
        themeBtn.setColorFilter(palette.dark ? GOLD_ACCENT : palette.textPrimary);
        themeBtn.setOnClickListener(v -> toggleDarkMode());
        topBar.addView(themeBtn, new LinearLayout.LayoutParams(dp(40), dp(40)));

        ImageButton keyBtn = new ImageButton(this);
        keyBtn.setImageResource(android.R.drawable.ic_lock_idle_lock);
        keyBtn.setBackground(makeCardDrawable(0xFF113227, 10));
        keyBtn.setColorFilter(0xFF34D399);
        keyBtn.setOnClickListener(v -> showActivationDialog());
        LinearLayout.LayoutParams keyLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        keyLp.setMarginStart(dp(6));
        topBar.addView(keyBtn, keyLp);

        TextView screenTitle = new TextView(this);
        screenTitle.setText("الحطامي للهواتف الذكية");
        screenTitle.setTextColor(palette.textPrimary);
        screenTitle.setTypeface(Typeface.DEFAULT_BOLD);
        screenTitle.setTextSize(17);
        screenTitle.setGravity(Gravity.CENTER);
        topBar.addView(screenTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button menuBtn = new Button(this);
        menuBtn.setText("☰");
        menuBtn.setTextSize(18);
        menuBtn.setTextColor(palette.textPrimary);
        menuBtn.setBackground(makeCardDrawable(palette.inputBg, 10));
        menuBtn.setOnClickListener(v -> openDrawer());
        topBar.addView(menuBtn, new LinearLayout.LayoutParams(dp(44), dp(40)));

        mainScreen.addView(topBar, fullWidth());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(14), dp(14), dp(26));

        // بطاقة البطل (Hero Card)
        LinearLayout heroCard = new LinearLayout(this);
        heroCard.setOrientation(LinearLayout.HORIZONTAL);
        heroCard.setGravity(Gravity.CENTER_VERTICAL);
        heroCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable heroBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF0F2B36, 0xFF132234, 0xFF0E3A2F}
        );
        heroBg.setCornerRadius(dp(20));
        heroBg.setStroke(dp(1), 0xFF28535E);
        heroCard.setBackground(heroBg);

        FrameLayout logoFrame = new FrameLayout(this);
        logoFrame.setBackground(makeCircleDrawable(0xFF163242, 0xFF34D399, 2));
        logoFrame.setPadding(dp(4), dp(4), dp(4), dp(4));

        ImageView logo = new ImageView(this);
        int logoRes = getResources().getIdentifier("hatami_logo", "drawable", getPackageName());
        if (logoRes != 0) {
            logo.setImageResource(logoRes);
            logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
            logoFrame.addView(logo, fullMatch());
        }
        heroCard.addView(logoFrame, new LinearLayout.LayoutParams(dp(62), dp(62)));

        LinearLayout heroTexts = new LinearLayout(this);
        heroTexts.setOrientation(LinearLayout.VERTICAL);
        heroTexts.setPadding(dp(14), 0, 0, 0);

        TextView heroTitle = new TextView(this);
        heroTitle.setText("الحطامي للهواتف الذكية");
        heroTitle.setTextColor(Color.WHITE);
        heroTitle.setTypeface(Typeface.DEFAULT_BOLD);
        heroTitle.setTextSize(17);
        heroTexts.addView(heroTitle);

        TextView heroSub = new TextView(this);
        heroSub.setText("نظام حفظ عملاء واتساب وتصدير CSV");
        heroSub.setTextColor(0xFFCBD5E1);
        heroSub.setTextSize(12);
        heroSub.setPadding(0, dp(2), 0, dp(6));
        heroTexts.addView(heroSub);

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(10), dp(4), dp(10), dp(4));
        pill.setBackground(makeCardDrawable(0xFF0B1C24, 20));

        heroStatusDotTv = new TextView(this);
        heroStatusDotTv.setText("● ");
        heroStatusDotTv.setTextSize(11);
        pill.addView(heroStatusDotTv);

        heroStatusTextTv = new TextView(this);
        heroStatusTextTv.setText("بانتظار التفعيل");
        heroStatusTextTv.setTextColor(Color.WHITE);
        heroStatusTextTv.setTextSize(11);
        pill.addView(heroStatusTextTv);

        heroTexts.addView(pill, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        heroCard.addView(heroTexts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        content.addView(heroCard, withBottomMargin(fullWidth(), 12));

        // بطاقتا إحصاء سريعة
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout totalCard = makeSectionCard();
        TextView totalLbl = new TextView(this);
        totalLbl.setText("إجمالي العملاء");
        totalLbl.setTextColor(palette.textMuted);
        totalLbl.setTextSize(12);
        totalCard.addView(totalLbl);

        statTotalTv = new TextView(this);
        statTotalTv.setText("0");
        statTotalTv.setTextColor(0xFF34D399);
        statTotalTv.setTypeface(Typeface.DEFAULT_BOLD);
        statTotalTv.setTextSize(24);
        statTotalTv.setPadding(0, dp(4), 0, 0);
        totalCard.addView(statTotalTv);

        LinearLayout.LayoutParams statLeft = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        statLeft.setMarginEnd(dp(6));
        statsRow.addView(totalCard, statLeft);

        LinearLayout lastCard = makeSectionCard();
        lastCard.setOnClickListener(v -> {
            if (currentLastPhone != null && !currentLastPhone.equals("لا يوجد")) {
                ClipboardManager cb = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cb != null) {
                    cb.setPrimaryClip(ClipData.newPlainText("last_phone", currentLastPhone));
                    Toast.makeText(this, "تم نسخ آخر رقم محفوظ", Toast.LENGTH_SHORT).show();
                }
            }
        });

        TextView lastLbl = new TextView(this);
        lastLbl.setText("آخر عميل مضاف (نسخ)");
        lastLbl.setTextColor(palette.textMuted);
        lastLbl.setTextSize(12);
        lastCard.addView(lastLbl);

        statLastPhoneTv = new TextView(this);
        statLastPhoneTv.setText("لا يوجد");
        statLastPhoneTv.setTextColor(palette.textPrimary);
        statLastPhoneTv.setTypeface(Typeface.DEFAULT_BOLD);
        statLastPhoneTv.setTextSize(14);
        statLastPhoneTv.setMaxLines(2);
        statLastPhoneTv.setPadding(0, dp(6), 0, 0);
        lastCard.addView(statLastPhoneTv);

        LinearLayout.LayoutParams statRight = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        statRight.setMarginStart(dp(6));
        statsRow.addView(lastCard, statRight);

        content.addView(statsRow, withBottomMargin(fullWidth(), 10));

        // شريط إجراءات سريعة
        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);

        Button qCustomers = createActionButton("العملاء", 0xFF1E3A5F, 0xFF1D4ED8);
        qCustomers.setOnClickListener(v -> showSavedCustomersDialog());
        LinearLayout.LayoutParams q1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        q1.setMarginEnd(dp(5));
        quickRow.addView(qCustomers, q1);

        Button qExport = createActionButton("تصدير CSV", ACCENT_GREEN, 0xFF15803D);
        qExport.setOnClickListener(v -> exportCustomersCsv());
        LinearLayout.LayoutParams q2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        q2.setMarginStart(dp(3));
        q2.setMarginEnd(dp(3));
        quickRow.addView(qExport, q2);

        Button qActivate = createActionButton("التفعيل", TEAL_START, TEAL_END);
        qActivate.setOnClickListener(v -> showActivationDialog());
        LinearLayout.LayoutParams q3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        q3.setMarginStart(dp(5));
        quickRow.addView(qActivate, q3);

        content.addView(quickRow, withBottomMargin(fullWidth(), 12));

        // شارة حالة الاشتراك
        planBadgeTv = new TextView(this);
        planBadgeTv.setTextSize(12);
        planBadgeTv.setTypeface(Typeface.DEFAULT_BOLD);
        planBadgeTv.setPadding(dp(14), dp(6), dp(14), dp(6));
        planBadgeTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        badgeLp.bottomMargin = dp(6);
        content.addView(planBadgeTv, badgeLp);

        // بطاقة الاشتراك المضمّنة
        attachSubscriptionCard(content);

        // بطاقة حالة الاتصال
        LinearLayout statusCard = makeSectionCard();
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);

        connectionStatusTv = new TextView(this);
        connectionStatusTv.setTextColor(0xFF34D399);
        connectionStatusTv.setTextSize(14);
        statusRow.addView(connectionStatusTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageButton refreshBtn = new ImageButton(this);
        refreshBtn.setImageResource(android.R.drawable.ic_popup_sync);
        refreshBtn.setBackgroundColor(Color.TRANSPARENT);
        refreshBtn.setColorFilter(palette.textMuted);
        refreshBtn.setOnClickListener(v -> {
            refreshStatus();
            Toast.makeText(this, "تم تحديث الحالة", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams refreshLp = new LinearLayout.LayoutParams(dp(36), dp(36));
        refreshLp.setMarginStart(dp(8));
        statusRow.addView(refreshBtn, refreshLp);
        statusCard.addView(statusRow);

        warningBannerTv = new TextView(this);
        warningBannerTv.setTextColor(palette.textMuted);
        warningBannerTv.setTextSize(12);
        warningBannerTv.setPadding(0, dp(6), 0, 0);
        statusCard.addView(warningBannerTv);

        content.addView(statusCard, withBottomMargin(fullWidth(), 12));

        // إعدادات المظهر
        LinearLayout themeCard = makeSectionCard();
        themeCard.addView(makeSectionTitle("إعدادات المظهر"));

        LinearLayout darkRow = new LinearLayout(this);
        darkRow.setOrientation(LinearLayout.HORIZONTAL);
        darkRow.setGravity(Gravity.CENTER_VERTICAL);
        darkRow.setPadding(0, dp(8), 0, 0);

        TextView darkLabel = new TextView(this);
        darkLabel.setText("تشغيل المظهر الداكن (Dark Mode)");
        darkLabel.setTextColor(palette.textMuted);
        darkLabel.setTextSize(14);
        darkRow.addView(darkLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        darkModeSwitch = new Switch(this);
        darkModeSwitch.setChecked(palette.dark);
        darkModeSwitch.setOnCheckedChangeListener((btn, checked) -> {
            if (checked != isDarkMode()) {
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putBoolean(KEY_DARK_MODE, checked).apply();
                recreate();
            }
        });
        darkRow.addView(darkModeSwitch);
        themeCard.addView(darkRow);
        content.addView(themeCard, withBottomMargin(fullWidth(), 12));

        // مزامنة حساب Gmail / Google
        LinearLayout gmailCard = makeSectionCard();
        gmailCard.addView(makeSectionTitle("مزامنة حساب Gmail / Google"));

        TextView gmailHint = new TextView(this);
        gmailHint.setText("عنوان حساب Gmail للعملاء (حفظ محلي - الربط السحابي المباشر يتطلب إعداد API):");
        gmailHint.setTextColor(palette.textMuted);
        gmailHint.setTextSize(12);
        gmailCard.addView(gmailHint, withBottomMargin(fullWidth(), 8));

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        gmailInput = new EditText(this);
        gmailInput.setHint("example@gmail.com");
        gmailInput.setHintTextColor(0xFF64748B);
        gmailInput.setTextColor(palette.textPrimary);
        gmailInput.setText(prefs.getString(KEY_GMAIL_EMAIL, ""));
        gmailInput.setTextSize(14);
        gmailInput.setSingleLine(true);
        gmailInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        gmailInput.setBackground(makeCardDrawable(palette.inputBg, 10));
        gmailCard.addView(gmailInput, withBottomMargin(fullWidth(), 10));

        autoSyncSwitch = addSwitchRow(
                gmailCard,
                "المزامنة والتصدير التلقائي",
                "حفظ التفضيل محلياً وإتاحة تصدير التقرير",
                prefs.getBoolean(KEY_AUTO_SYNC, false),
                (buttonView, checked) -> prefs.edit().putBoolean(KEY_AUTO_SYNC, checked).apply()
        );

        autoExportSwitch = addSwitchRow(
                gmailCard,
                "التصدير التلقائي لقاعدة البيانات (CSV)",
                "تجهيز ملف تقرير للعملاء عند الطلب",
                prefs.getBoolean(KEY_AUTO_EXPORT, false),
                (buttonView, checked) -> prefs.edit().putBoolean(KEY_AUTO_EXPORT, checked).apply()
        );

        LinearLayout actionsRow = new LinearLayout(this);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setPadding(0, dp(12), 0, 0);

        Button saveGmailBtn = createActionButton("حفظ البريد", TEAL_START, TEAL_END);
        saveGmailBtn.setOnClickListener(v -> {
            prefs.edit().putString(KEY_GMAIL_EMAIL, gmailInput.getText().toString().trim()).apply();
            Toast.makeText(this, "تم حفظ البريد محلياً", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams leftP = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        leftP.setMarginEnd(dp(6));
        actionsRow.addView(saveGmailBtn, leftP);

        Button exportCsvBtn = createActionButton("تصدير CSV", ACCENT_GREEN, 0xFF15803D);
        exportCsvBtn.setOnClickListener(v -> exportCustomersCsv());
        LinearLayout.LayoutParams rightP = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rightP.setMarginStart(dp(6));
        actionsRow.addView(exportCsvBtn, rightP);

        gmailCard.addView(actionsRow);
        content.addView(gmailCard, withBottomMargin(fullWidth(), 12));

        // مطور النظام
        LinearLayout devCard = makeSectionCard();
        devCard.addView(makeSectionTitle("مطور النظام"));

        TextView devBody = new TextView(this);
        devBody.setText("الحطامي للهواتف الذكية - نظام حفظ عملاء واتساب وتصدير التقارير (Native Android).");
        devBody.setTextColor(palette.textMuted);
        devBody.setTextSize(13);
        devBody.setPadding(0, dp(6), 0, dp(10));
        devCard.addView(devBody);

        Button contactDevBtn = createActionButton("تواصل مع الدعم (واتساب)", 0xFF14532D, 0xFF166534);
        contactDevBtn.setOnClickListener(v -> openSupportWhatsApp("مرحباً، أحتاج مساعدة بخصوص تطبيق الحطامي للهواتف الذكية."));
        devCard.addView(contactDevBtn, fullWidth());
        content.addView(devCard, withBottomMargin(fullWidth(), 12));

        // التفاصيل القانونية وحالة الإصدار
        LinearLayout legalCard = makeSectionCard();
        legalCard.addView(makeSectionTitle("التفاصيل القانونية وحالة الإصدار"));
        legalCard.addView(makeInfoRow("إصدار التطبيق", "1.0.0 (الحطامي للهواتف الذكية)", palette.textPrimary));
        legalCard.addView(makeInfoRow("تسمية العملاء", prefs.getString(KEY_PREFIX, DEFAULT_PREFIX).trim(), palette.textPrimary));
        legalCard.addView(makeInfoRow("سياسة الخصوصية", "محلية 100% على الجهاز", 0xFF34D399));
        content.addView(legalCard, fullWidth());

        scroll.addView(content);
        mainScreen.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
    }

    private void attachSubscriptionCard(LinearLayout content) {
        int layoutRes = getResources().getIdentifier("card_subscription_status", "layout", getPackageName());
        if (layoutRes == 0) return;

        subscriptionCardView = getLayoutInflater().inflate(layoutRes, content, false);
        subscriptionCardView.setBackground(makeCardDrawable(0xFF122126, 18));

        tvPlanTitle = subscriptionCardView.findViewById(R.id.tvPlanTitle);
        tvPlanSubtitle = subscriptionCardView.findViewById(R.id.tvPlanSubtitle);
        layoutUsageBox = subscriptionCardView.findViewById(R.id.layoutUsageBox);
        tvUsageSummary = subscriptionCardView.findViewById(R.id.tvUsageSummary);
        progressFreeQuota = subscriptionCardView.findViewById(R.id.progressFreeQuota);
        btnDirectActivate = subscriptionCardView.findViewById(R.id.btnDirectActivate);
        btnSupportCall = subscriptionCardView.findViewById(R.id.btnSupportCall);
        btnSupportWhatsApp = subscriptionCardView.findViewById(R.id.btnSupportWhatsApp);
        tvSupportPhone = subscriptionCardView.findViewById(R.id.tvSupportPhone);

        if (btnDirectActivate != null) {
            btnDirectActivate.setOnClickListener(v -> showActivationDialog());
        }
        if (tvSupportPhone != null && !SUPPORT_PHONE.isEmpty()) {
            tvSupportPhone.setText(SUPPORT_PHONE);
        }
        if (btnSupportCall != null) {
            btnSupportCall.setOnClickListener(v ->
                    startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + SUPPORT_PHONE))));
        }
        if (btnSupportWhatsApp != null) {
            btnSupportWhatsApp.setOnClickListener(v ->
                    openSupportWhatsApp("مرحباً، أرغب في الحصول على كود اشتراك لتطبيق الحطامي للهواتف الذكية."));
        }

        content.addView(subscriptionCardView, withBottomMargin(fullWidth(), 12));
    }

    private void updateSubscriptionCard(int count) {
        if (subscriptionCardView == null) return;

        int maxFree = LicenseManager.FREE_LIMIT;
        int clamped = Math.max(0, Math.min(count, maxFree));
        int remaining = Math.max(0, maxFree - clamped);
        boolean canSaveMore = LicenseManager.canSaveMore(this, count);
        String savedCode = LicenseManager.getSavedCode(this);
        boolean hasCode = savedCode != null && !savedCode.trim().isEmpty();

        GradientDrawable cardBg = makeCardDrawable(0xFF122126, 18);

        if (canSaveMore && hasCode) {
            cardBg.setStroke(dp(1), 0xFF1F6E4A);
            subscriptionCardView.setBackground(cardBg);
            if (planBadgeTv != null) {
                planBadgeTv.setText("● اشتراك مفعّل");
                planBadgeTv.setTextColor(0xFF34D399);
                planBadgeTv.setBackground(makeCardDrawable(0xFF113227, 20));
            }
            if (tvPlanTitle != null) tvPlanTitle.setText("اشتراك مفعّل");
            if (tvPlanSubtitle != null) tvPlanSubtitle.setText("الحفظ التلقائي مفتوح حسب صلاحية الكود المفعّل");
            if (layoutUsageBox != null) layoutUsageBox.setVisibility(View.VISIBLE);
            if (progressFreeQuota != null) {
                progressFreeQuota.setMax(Math.max(maxFree, count));
                progressFreeQuota.setProgress(count);
            }
            if (tvUsageSummary != null) {
                tvUsageSummary.setText("\nإجمالي المحفوظ: " + count);
            }
            if (btnDirectActivate != null) btnDirectActivate.setText("إدارة / تجديد كود الاشتراك");
        } else {
            if (progressFreeQuota != null) {
                progressFreeQuota.setMax(maxFree);
                progressFreeQuota.setProgress(clamped);
            }
            if (tvUsageSummary != null) {
                tvUsageSummary.setText("\n" + clamped + " / " + maxFree + " (متبقي " + remaining + ")");
            }
            if (layoutUsageBox != null) layoutUsageBox.setVisibility(View.VISIBLE);

            if (canSaveMore) {
                cardBg.setStroke(dp(1), 0xFF6B5320);
                subscriptionCardView.setBackground(cardBg);
                if (planBadgeTv != null) {
                    planBadgeTv.setText("● حساب مجاني");
                    planBadgeTv.setTextColor(0xFFFBBF24);
                    planBadgeTv.setBackground(makeCardDrawable(0xFF332811, 20));
                }
                if (tvPlanTitle != null) tvPlanTitle.setText("حساب مجاني محدود (غير مشترك)");
                if (tvPlanSubtitle != null) tvPlanSubtitle.setText("الحد الأقصى المجاني " + maxFree + " جهة اتصال (باقات التفعيل: شهر أو 4 أشهر أو 12 شهراً)");
                if (btnDirectActivate != null) btnDirectActivate.setText("مباشرة التفعيل والاشتراك");
            } else {
                cardBg.setStroke(dp(1), 0xFF7F1D1D);
                subscriptionCardView.setBackground(cardBg);
                if (planBadgeTv != null) {
                    planBadgeTv.setText("● انتهى الحد المجاني");
                    planBadgeTv.setTextColor(0xFFF87171);
                    planBadgeTv.setBackground(makeCardDrawable(0xFF3A1616, 20));
                }
                if (tvPlanTitle != null) tvPlanTitle.setText("انتهى الحد المجاني");
                if (tvPlanSubtitle != null) tvPlanSubtitle.setText("أدخل كود التفعيل لمتابعة حفظ العملاء (شهر / 4 أشهر / 12 شهراً)");
                if (btnDirectActivate != null) btnDirectActivate.setText("تفعيل الاشتراك الآن");
            }
        }
    }

    private void buildDrawerOverlay() {
        drawerOverlay = new FrameLayout(this);
        drawerOverlay.setBackgroundColor(0x99000000);
        drawerOverlay.setAlpha(0f);
        drawerOverlay.setVisibility(View.GONE);
        drawerOverlay.setOnClickListener(v -> closeDrawer());

        drawerPanel = new LinearLayout(this);
        drawerPanel.setOrientation(LinearLayout.VERTICAL);
        drawerPanel.setBackgroundColor(0xFF0B1420);
        drawerPanel.setOnClickListener(v -> {});

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(18), dp(26), dp(18), dp(20));
        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{TEAL_START, TEAL_END, ACCENT_GREEN}
        );
        header.setBackground(headerBg);

        ImageView logo = new ImageView(this);
        int logoRes = getResources().getIdentifier("hatami_logo", "drawable", getPackageName());
        if (logoRes != 0) {
            logo.setImageResource(logoRes);
            logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
            header.addView(logo, new LinearLayout.LayoutParams(dp(64), dp(64)));
        }

        TextView dTitle = new TextView(this);
        dTitle.setText("الحطامي للهواتف الذكية");
        dTitle.setTextColor(Color.WHITE);
        dTitle.setTypeface(Typeface.DEFAULT_BOLD);
        dTitle.setTextSize(18);
        dTitle.setPadding(0, dp(10), 0, dp(2));
        header.addView(dTitle);

        TextView dSub = new TextView(this);
        dSub.setText("حفظ الأرقام تلقائياً وتصدير التقارير");
        dSub.setTextColor(0xFFE2E8F0);
        dSub.setTextSize(12);
        header.addView(dSub);

        drawerPanel.addView(header, fullWidth());

        ScrollView navScroll = new ScrollView(this);
        LinearLayout navList = new LinearLayout(this);
        navList.setOrientation(LinearLayout.VERTICAL);
        navList.setPadding(dp(12), dp(12), dp(12), dp(12));

        navList.addView(makeDrawerItem("الرئيسية / التسمية", v -> {
            closeDrawer();
            showPrefixDialog();
        }));
        navList.addView(makeDrawerItem("العملاء المحفوظون", v -> {
            closeDrawer();
            showSavedCustomersDialog();
        }));
        navList.addView(makeDrawerItem("السجل والتدقيق", v -> {
            closeDrawer();
            showAuditDialog();
        }));
        navList.addView(makeDrawerItem("تصدير التقارير (CSV)", v -> {
            closeDrawer();
            exportCustomersCsv();
        }));
        navList.addView(makeDrawerItem("إدارة الصلاحيات", v -> {
            closeDrawer();
            showPermissionsDialog();
        }));
        navList.addView(makeDrawerItem("الإعدادات", v -> closeDrawer()));
        navList.addView(makeDrawerItem("تفعيل الاشتراك (" + LicenseManager.FREE_LIMIT + " مجاني)", v -> {
            closeDrawer();
            showActivationDialog();
        }));

        navScroll.addView(navList);
        drawerPanel.addView(navScroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(dp(12), dp(12), dp(12), dp(18));
        footer.setBackgroundColor(0xFF122030);

        drawerTotalTv = new TextView(this);
        drawerTotalTv.setTextColor(0xFF34D399);
        drawerTotalTv.setTextSize(13);
        footer.addView(drawerTotalTv);

        TextView verTv = new TextView(this);
        verTv.setText("الإصدار v1.0.0");
        verTv.setTextColor(0xFF94A3B8);
        verTv.setTextSize(12);
        footer.addView(verTv);

        drawerPanel.addView(footer, fullWidth());

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(280), ViewGroup.LayoutParams.MATCH_PARENT);
        params.gravity = Gravity.END;
        drawerOverlay.addView(drawerPanel, params);
    }

    private Button makeDrawerItem(String label, View.OnClickListener listener) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(14);
        btn.setPadding(dp(14), dp(12), dp(14), dp(12));
        btn.setBackground(makeCardDrawable(0xFF142436, 12));
        btn.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = fullWidth();
        lp.bottomMargin = dp(8);
        btn.setLayoutParams(lp);
        return btn;
    }

    private void showPrefixDialog() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        final EditText input = new EditText(this);
        input.setText(prefs.getString(KEY_PREFIX, DEFAULT_PREFIX).trim());
        input.setHint("مثال: عميل رقم");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(0xFF64748B);
        input.setBackground(makeCardDrawable(0xFF0A1420, 10));
        input.setPadding(dp(12), dp(10), dp(12), dp(10));

        AlertDialog dialog = darkDialogBuilder()
                .setTitle("تسمية الأرقام المحفوظة")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    String raw = input.getText().toString().trim();
                    String finalPrefix = raw.isEmpty() ? DEFAULT_PREFIX : (raw.endsWith(" ") ? raw : raw + " ");
                    prefs.edit().putString(KEY_PREFIX, finalPrefix).apply();
                    refreshStatus();
                    Toast.makeText(this, "تم حفظ التسمية: " + finalPrefix + "1", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("إلغاء", null)
                .create();
        styleDarkDialog(dialog);
        dialog.show();
    }

    private void showPermissionsDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(12), dp(16), dp(8));

        boolean contactsOk = hasContactsPermission();
        boolean accOk = isAccessibilityServiceEnabled();

        AlertDialog[] holder = new AlertDialog[1];

        container.addView(makePermissionCard(
                "السماح بالوصول لجهات الاتصال",
                contactsOk ? "مفعّلة — مطلوبة للحفظ وتصدير CSV" : "غير مفعّلة — اضغط لمنح الصلاحية",
                contactsOk,
                v -> {
                    if (holder[0] != null) holder[0].dismiss();
                    requestContacts(false);
                }
        ), withBottomMargin(fullWidth(), 10));

        container.addView(makePermissionCard(
                "تفعيل خدمة إمكانية الوصول",
                accOk ? "نشطة — ترصد محادثات واتساب تلقائياً" : "غير مفعّلة — افتح إعدادات أندرويد",
                accOk,
                v -> {
                    if (holder[0] != null) holder[0].dismiss();
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                }
        ), withBottomMargin(fullWidth(), 10));

        container.addView(makePermissionCard(
                "فتح واتساب",
                "تشغيل واتساب أو واتساب للأعمال",
                true,
                v -> {
                    if (holder[0] != null) holder[0].dismiss();
                    openWhatsApp();
                }
        ), fullWidth());

        AlertDialog dialog = darkDialogBuilder()
                .setTitle("إدارة الصلاحيات")
                .setView(container)
                .setNegativeButton("إغلاق", null)
                .create();
        holder[0] = dialog;
        styleDarkDialog(dialog);
        dialog.show();
    }

    private LinearLayout makePermissionCard(String title, String subtitle, boolean active, View.OnClickListener onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable bg = makeCardDrawable(0xFF172638, 12);
        bg.setStroke(dp(1), active ? 0xFF1F4E3D : 0xFF2B3F59);
        row.setBackground(bg);
        row.setOnClickListener(onClick);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(14);
        texts.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText(subtitle);
        tvSub.setTextColor(active ? 0xFF34D399 : 0xFF94A3B8);
        tvSub.setTextSize(12);
        tvSub.setPadding(0, dp(3), 0, 0);
        texts.addView(tvSub);

        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView badge = new TextView(this);
        badge.setText(active ? "✓" : "فتح");
        badge.setTextColor(active ? 0xFF34D399 : 0xFF38BDF8);
        badge.setTextSize(13);
        row.addView(badge);

        return row;
    }

    private void showAuditDialog() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int count = prefs.getInt("count", 0);
        String lastPhone = prefs.getString("last_phone", "لا يوجد");
        String prefix = prefs.getString(KEY_PREFIX, DEFAULT_PREFIX).trim();
        boolean acc = isAccessibilityServiceEnabled();
        boolean contacts = hasContactsPermission();
        String code = LicenseManager.getSavedCode(this);

        String report = "إجمالي العملاء: " + count +
                "\nآخر رقم محفوظ: " + lastPhone +
                "\nالتسمية الحالية: " + prefix +
                "\nصلاحية جهات الاتصال: " + (contacts ? "مفعّلة" : "غير مفعّلة") +
                "\nإمكانية الوصول: " + (acc ? "مفعّلة" : "غير مفعّلة") +
                "\nحالة الاشتراك: " + (code != null && !code.trim().isEmpty() ? "مفعّل" : "مجاني محدود");

        AlertDialog dialog = darkDialogBuilder()
                .setTitle("السجل والتدقيق")
                .setMessage(report)
                .setPositiveButton("تصدير CSV", (d, w) -> exportCustomersCsv())
                .setNegativeButton("إغلاق", null)
                .create();
        styleDarkDialog(dialog);
        dialog.show();
    }

    private void showSavedCustomersDialog() {
        if (!hasContactsPermission()) {
            Toast.makeText(this, "يرجى منح صلاحية جهات الاتصال أولاً", Toast.LENGTH_SHORT).show();
            requestContacts(false);
            return;
        }
        List<CustomerRecord> list = queryCustomerContacts();
        if (list.isEmpty()) {
            AlertDialog dialog = darkDialogBuilder()
                    .setTitle("العملاء المحفوظون")
                    .setMessage("لم يتم العثور على جهات اتصال مطابقة للتسمية الحالية.")
                    .setPositiveButton("حسناً", null)
                    .create();
            styleDarkDialog(dialog);
            dialog.show();
            return;
        }

        StringBuilder sb = new StringBuilder();
        int limit = Math.min(list.size(), 50);
        for (int i = 0; i < limit; i++) {
            CustomerRecord r = list.get(i);
            sb.append(i + 1).append(". ").append(r.name).append(" — ").append(r.phone).append("\n");
        }
        if (list.size() > 50) {
            sb.append("\n... والباقي في ملف CSV (الإجمالي: ").append(list.size()).append(")");
        }

        AlertDialog dialog = darkDialogBuilder()
                .setTitle("العملاء المحفوظون (" + list.size() + ")")
                .setMessage(sb.toString())
                .setPositiveButton("تصدير CSV", (d, w) -> exportCustomersCsv())
                .setNegativeButton("إغلاق", null)
                .create();
        styleDarkDialog(dialog);
        dialog.show();
    }

    private void exportCustomersCsv() {
        if (!hasContactsPermission()) {
            pendingExportAfterPermission = true;
            requestContacts(true);
            return;
        }

        List<CustomerRecord> records = queryCustomerContacts();
        StringBuilder csv = new StringBuilder();
        csv.append("\uFEFF");
        csv.append("الرقم التسلسلي,الاسم,رقم الهاتف\n");
        for (int i = 0; i < records.size(); i++) {
            CustomerRecord r = records.get(i);
            csv.append(i + 1).append(",")
                    .append(escapeCsv(r.name)).append(",")
                    .append(escapeCsv(r.phone)).append("\n");
        }

        String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
        String fileName = "hatami_customers_" + stamp + ".csv";
        byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);

        Uri savedUri = saveCsvToDownloads(fileName, bytes);
        if (savedUri == null) {
            Toast.makeText(this, "تعذر حفظ ملف التقرير CSV", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog dialog = darkDialogBuilder()
                .setTitle("تم تصدير التقرير (CSV)")
                .setMessage("عدد العملاء في التقرير: " + records.size() + "\nاسم الملف: " + fileName)
                .setPositiveButton("مشاركة الملف", (d, w) -> {
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("text/csv");
                    share.putExtra(Intent.EXTRA_STREAM, savedUri);
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(share, "مشاركة تقرير العملاء"));
                })
                .setNegativeButton("إغلاق", null)
                .create();
        styleDarkDialog(dialog);
        dialog.show();
    }

    private Uri saveCsvToDownloads(String fileName, byte[] bytes) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentResolver resolver = getContentResolver();
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) return null;
                try (OutputStream os = resolver.openOutputStream(uri)) {
                    if (os == null) return null;
                    os.write(bytes);
                }
                return uri;
            } else {
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (!dir.exists() && !dir.mkdirs()) return null;
                File file = new File(dir, fileName);
                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(bytes);
                }
                return Uri.fromFile(file);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private List<CustomerRecord> queryCustomerContacts() {
        List<CustomerRecord> results = new ArrayList<>();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String prefix = prefs.getString(KEY_PREFIX, DEFAULT_PREFIX).trim();

        ContentResolver resolver = getContentResolver();
        Cursor cursor = null;
        try {
            cursor = resolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER
                    },
                    null,
                    null,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            );
            if (cursor != null) {
                int nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
                int numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);
                while (cursor.moveToNext()) {
                    String name = nameIdx >= 0 ? cursor.getString(nameIdx) : "";
                    String phone = numIdx >= 0 ? cursor.getString(numIdx) : "";
                    if (name == null) name = "";
                    if (phone == null) phone = "";
                    if (prefix.isEmpty() || name.startsWith(prefix)) {
                        results.add(new CustomerRecord(name.trim(), phone.trim()));
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        return results;
    }

    private String escapeCsv(String value) {
        String safe = value == null ? "" : value.replace("\"", "\"\"");
        return "\"" + safe + "\"";
    }

    private void showActivationDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(12), dp(16), dp(8));

        final EditText input = new EditText(this);
        input.setHint("أدخل كود الاشتراك");
        input.setSingleLine(true);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(0xFF64748B);
        input.setBackground(makeCardDrawable(0xFF0A1420, 12));
        input.setPadding(dp(12), dp(11), dp(12), dp(11));
        box.addView(input, withBottomMargin(fullWidth(), 10));

        Button reviewBtn = createActionButton("طلب مراجعة وتفعيل الاشتراك", 0xFF0F766E, TEAL_START);
        box.addView(reviewBtn, withBottomMargin(fullWidth(), 12));

        String savedCode = LicenseManager.getSavedCode(this);
        String licenseState = (savedCode != null && !savedCode.trim().isEmpty()) ? "مفعّل" : "غير مسجّل";

        String androidId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
        if (androidId == null || androidId.trim().isEmpty()) androidId = "غير متوفر";
        String deviceInfo = Build.MANUFACTURER + " " + Build.MODEL;

        LinearLayout diagRow = new LinearLayout(this);
        diagRow.setOrientation(LinearLayout.HORIZONTAL);
        diagRow.setGravity(Gravity.CENTER_VERTICAL);
        diagRow.setPadding(dp(12), dp(10), dp(12), dp(10));
        diagRow.setBackground(makeCardDrawable(0xFF0A1420, 12));

        TextView diagTv = new TextView(this);
        diagTv.setText(
                "بيانات التعريف ومنع التكرار:\n" +
                "• معرّف الجهاز: " + androidId + "\n" +
                "• الجهاز: " + deviceInfo + "\n" +
                "• حالة الاشتراك: " + licenseState
        );
        diagTv.setTextSize(12);
        diagTv.setTextColor(0xFF94A3B8);
        diagRow.addView(diagTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final String finalDeviceId = androidId;
        Button copyBtn = createActionButton("نسخ", 0xFF1E3A5F, 0xFF2563EB);
        copyBtn.setOnClickListener(v -> {
            ClipboardManager cb = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cb != null) {
                cb.setPrimaryClip(ClipData.newPlainText("device_id", finalDeviceId));
                Toast.makeText(this, "تم نسخ معرّف الجهاز", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        copyLp.setMarginStart(dp(8));
        diagRow.addView(copyBtn, copyLp);

        box.addView(diagRow, fullWidth());

        AlertDialog dialog = darkDialogBuilder()
                .setTitle("تفعيل اشتراك التطبيق")
                .setView(box)
                .setPositiveButton("تفعيل والدخول للتطبيق", null)
                .setNegativeButton("إغلاق", null)
                .create();
        styleDarkDialog(dialog);

        reviewBtn.setOnClickListener(v -> {
            String enteredCode = input.getText().toString().trim();
            String msg = "مرحباً، أطلب مراجعة وتفعيل اشتراك تطبيق الحطامي للهواتف الذكية." +
                    (enteredCode.isEmpty() ? "" : "\nالكود: " + enteredCode) +
                    "\nمعرّف الجهاز: " + finalDeviceId +
                    "\nالجهاز: " + deviceInfo;
            openSupportWhatsApp(msg);
        });

        dialog.setOnShowListener(d -> {
            Button pos = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            pos.setOnClickListener(v -> {
                String code = input.getText().toString().trim();
                if (code.isEmpty()) {
                    Toast.makeText(this, "يرجى إدخال كود التفعيل", Toast.LENGTH_SHORT).show();
                    return;
                }
                Toast.makeText(this, "جاري التحقق...", Toast.LENGTH_SHORT).show();
                LicenseManager.activateCode(this, code, (ok, message, expiresAt) -> runOnUiThread(() -> {
                    if (ok) {
                        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                                .putBoolean(KEY_LIMIT_REACHED, false)
                                .putBoolean(KEY_LIMIT_DIALOG_SHOWN, false)
                                .apply();
                        dialog.dismiss();
                    }
                    refreshStatus();
                    String info = message + (expiresAt != null && !expiresAt.isEmpty() ? "\nينتهي: " + expiresAt : "");
                    AlertDialog resDialog = darkDialogBuilder()
                            .setTitle(ok ? "تم التفعيل" : "تنبيه")
                            .setMessage(info)
                            .setPositiveButton("حسناً", null)
                            .create();
                    styleDarkDialog(resDialog);
                    resDialog.show();
                }));
            });
        });

        dialog.show();
    }

    private void maybeShowLimitDialog() {
        if (isFinishing() || isDestroyed()) return;
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int count = prefs.getInt("count", 0);
        boolean limitReached = prefs.getBoolean(KEY_LIMIT_REACHED, false) || count >= LicenseManager.FREE_LIMIT;
        boolean alreadyShown = prefs.getBoolean(KEY_LIMIT_DIALOG_SHOWN, false);

        if (limitReached && !alreadyShown && !LicenseManager.canSaveMore(this, count)) {
            prefs.edit().putBoolean(KEY_LIMIT_DIALOG_SHOWN, true).apply();
            AlertDialog dialog = darkDialogBuilder()
                    .setTitle("انتهى الحد المجاني")
                    .setMessage("تم حفظ " + count + " عملاء مجاناً، وتوقف الحفظ التلقائي. أدخل كود التفعيل لمتابعة الحفظ.")
                    .setPositiveButton("تفعيل الاشتراك", (d, w) -> showActivationDialog())
                    .setNegativeButton("لاحقاً", null)
                    .create();
            styleDarkDialog(dialog);
            dialog.show();
        }
    }

    private void buildSplashView() {
        splashView = new LinearLayout(this);
        ((LinearLayout) splashView).setOrientation(LinearLayout.VERTICAL);
        ((LinearLayout) splashView).setGravity(Gravity.CENTER);
        splashView.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0B1926, 0xFF09111A}
        ));

        ImageView logo = new ImageView(this);
        int logoRes = getResources().getIdentifier("hatami_logo", "drawable", getPackageName());
        if (logoRes != 0) {
            logo.setImageResource(logoRes);
            ((LinearLayout) splashView).addView(logo, new LinearLayout.LayoutParams(dp(112), dp(112)));
        }

        TextView sTitle = new TextView(this);
        sTitle.setText("الحطامي للهواتف الذكية");
        sTitle.setTextColor(Color.WHITE);
        sTitle.setTypeface(Typeface.DEFAULT_BOLD);
        sTitle.setTextSize(24);
        sTitle.setPadding(0, dp(14), 0, 0);
        ((LinearLayout) splashView).addView(sTitle);
    }

    private void toggleDarkMode() {
        boolean next = !isDarkMode();
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putBoolean(KEY_DARK_MODE, next).apply();
        recreate();
    }

    private void openDrawer() {
        drawerOverlay.setVisibility(View.VISIBLE);
        drawerOverlay.animate().alpha(1f).setDuration(200).start();
        drawerPanel.setTranslationX(dp(280));
        drawerPanel.animate().translationX(0f).setDuration(240).start();
    }

    private void closeDrawer() {
        drawerPanel.animate().translationX(dp(280)).setDuration(200).start();
        drawerOverlay.animate()
                .alpha(0f)
                .setDuration(200)
                .withEndAction(() -> drawerOverlay.setVisibility(View.GONE))
                .start();
    }

    private void openWhatsApp() {
        Intent i = getPackageManager().getLaunchIntentForPackage("com.whatsapp");
        if (i == null) i = getPackageManager().getLaunchIntentForPackage("com.whatsapp.w4b");
        if (i != null) {
            startActivity(i);
        } else {
            Toast.makeText(this, "واتساب غير مثبت على الجهاز", Toast.LENGTH_SHORT).show();
        }
    }

    private void openSupportWhatsApp(String text) {
        String digits = SUPPORT_PHONE.replaceAll("[^0-9]", "");
        String url = "https://wa.me/" + digits + "?text=" + Uri.encode(text);
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    private boolean hasContactsPermission() {
        return checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED &&
                checkSelfPermission(Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestContacts(boolean forExport) {
        pendingExportAfterPermission = forExport;
        if (!hasContactsPermission()) {
            requestPermissions(
                    new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS},
                    CONTACTS_PERMISSION
            );
        } else if (forExport) {
            exportCustomersCsv();
        } else {
            refreshStatus();
        }
    }

    private void refreshStatus() {
        boolean contactsGranted = hasContactsPermission();
        boolean accessibilityEnabled = isAccessibilityServiceEnabled();

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int count = prefs.getInt("count", 0);
        String lastPhone = prefs.getString("last_phone", "لا يوجد");
        currentLastPhone = (lastPhone == null || lastPhone.trim().isEmpty()) ? "لا يوجد" : lastPhone.trim();
        boolean limitReached = prefs.getBoolean(KEY_LIMIT_REACHED, false) || count >= LicenseManager.FREE_LIMIT;

        if (heroStatusDotTv != null && heroStatusTextTv != null) {
            if (accessibilityEnabled) {
                heroStatusDotTv.setTextColor(0xFF34D399);
                heroStatusTextTv.setText("رصد نشط بالخلفية");
            } else {
                heroStatusDotTv.setTextColor(0xFFFBBF24);
                heroStatusTextTv.setText("الخدمة متوقفة");
            }
        }

        if (drawerTotalTv != null) {
            drawerTotalTv.setText("إجمالي العملاء: " + count);
        }
        if (statTotalTv != null) {
            statTotalTv.setText(String.valueOf(count));
        }
        if (statLastPhoneTv != null) {
            statLastPhoneTv.setText(currentLastPhone);
        }
        updateSubscriptionCard(count);

        if (connectionStatusTv != null) {
            connectionStatusTv.setText(accessibilityEnabled ? "حالة الاتصال: متصل (الخدمة نشطة)" : "حالة الاتصال: غير متصل");
        }

        if (warningBannerTv != null) {
            if (limitReached && !LicenseManager.canSaveMore(this, count)) {
                warningBannerTv.setText("انتهى الحد المجاني (" + LicenseManager.FREE_LIMIT + " عميل). اضغط على المفتاح أو التفعيل لإدخال الكود.");
            } else if (!contactsGranted && !accessibilityEnabled) {
                warningBannerTv.setText("يلزم تفعيل صلاحية جهات الاتصال وخدمة إمكانية الوصول لبدء الحفظ التلقائي.");
            } else if (!contactsGranted) {
                warningBannerTv.setText("صلاحية جهات الاتصال مطلوبة لقراءة وتصدير العملاء.");
            } else if (!accessibilityEnabled) {
                warningBannerTv.setText("فعّل خدمة إمكانية الوصول من إعدادات أندرويد.");
            } else {
                warningBannerTv.setText("جاهز: خدمة حفظ العملاء وتصدير CSV تعمل محلياً.");
            }
        }
    }

    private boolean isAccessibilityServiceEnabled() {
        String enabled = Settings.Secure.getString(
                getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (enabled == null || enabled.isEmpty()) return false;
        return enabled.toLowerCase().contains(getPackageName().toLowerCase());
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        refreshStatus();
        if (requestCode == CONTACTS_PERMISSION && pendingExportAfterPermission && hasContactsPermission()) {
            pendingExportAfterPermission = false;
            exportCustomersCsv();
        } else {
            pendingExportAfterPermission = false;
        }
    }

    private LinearLayout makeSectionCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{palette.cardStart, palette.cardEnd}
        );
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), palette.border);
        card.setBackground(bg);
        return card;
    }

    private TextView makeSectionTitle(String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(palette.textPrimary);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextSize(15);
        return tv;
    }

    private Switch addSwitchRow(LinearLayout parent, String title, String sub, boolean initial,
                                android.widget.CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(4));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(palette.textPrimary);
        t.setTextSize(13);
        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextColor(palette.textMuted);
        s.setTextSize(11);
        texts.addView(t);
        texts.addView(s);

        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener(listener);
        row.addView(sw);

        parent.addView(row);
        return sw;
    }

    private LinearLayout makeInfoRow(String label, String value, int valueColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(8), 0, 0);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(palette.textMuted);
        l.setTextSize(13);
        row.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(valueColor);
        v.setTextSize(13);
        row.addView(v);
        return row;
    }

    private Button createActionButton(String text, int startColor, int endColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextSize(13);
        btn.setPadding(dp(12), dp(11), dp(12), dp(11));
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{startColor, endColor}
        );
        gd.setCornerRadius(dp(12));
        btn.setBackground(gd);
        return btn;
    }

    private GradientDrawable makeCardDrawable(int color, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(dp(radiusDp));
        return gd;
    }

    private GradientDrawable makeCircleDrawable(int fillColor, int strokeColor, int strokeDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(fillColor);
        gd.setStroke(dp(strokeDp), strokeColor);
        return gd;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams fullWidth() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    private FrameLayout.LayoutParams fullMatch() {
        return new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
    }

    private LinearLayout.LayoutParams withBottomMargin(LinearLayout.LayoutParams params, int bottomDp) {
        params.bottomMargin = dp(bottomDp);
        return params;
    }
}
