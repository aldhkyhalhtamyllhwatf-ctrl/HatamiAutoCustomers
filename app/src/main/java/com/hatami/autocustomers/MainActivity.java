package com.hatami.autocustomers;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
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

public class MainActivity extends Activity {
    private static final int CONTACTS_PERMISSION = 41;
    private static final String PREFS_NAME = "customers";
    private static final String KEY_PREFIX = "prefix";
    private static final String KEY_LIMIT_REACHED = "limit_reached";
    private static final String KEY_LIMIT_DIALOG_SHOWN = "limit_dialog_shown";
    private static final String DEFAULT_PREFIX = "عميل رقم ";

    // ضع رقم الحطامي للهواتف الذكية بصيغة دولية هنا (مثال: 9677xxxxxxxx)
    private static final String SUPPORT_PHONE = "";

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

    // عناصر بطاقة الاشتراك المضمّنة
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

        // تضمين بطاقة الاشتراك مباشرة تحت الإحصائيات
        attachSubscriptionCard(content);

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

    private void attachSubscriptionCard(LinearLayout content) {
        int layoutRes = getResources().getIdentifier("card_subscription_status", "layout", getPackageName());
        if (layoutRes == 0) return;

        subscriptionCardView = getLayoutInflater().inflate(layoutRes, content, false);
        subscriptionCardView.setBackground(makeCardDrawable(0xFF122126, 16));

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
            btnSupportCall.setOnClickListener(v -> {
                if (SUPPORT_PHONE.isEmpty()) {
                    Toast.makeText(this, "أضف رقم دعم الحطامي في SUPPORT_PHONE", Toast.LENGTH_SHORT).show();
                    return;
                }
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + SUPPORT_PHONE)));
            });
        }

        if (btnSupportWhatsApp != null) {
            btnSupportWhatsApp.setOnClickListener(v -> {
                if (SUPPORT_PHONE.isEmpty()) {
                    Toast.makeText(this, "أضف رقم دعم الحطامي في SUPPORT_PHONE", Toast.LENGTH_SHORT).show();
                    return;
                }
                String digits = SUPPORT_PHONE.replaceAll("[^0-9]", "");
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + digits)));
            });
        }

        content.addView(subscriptionCardView, withBottomMargin(fullWidth(), 14));
    }

    private void updateSubscriptionCard(int count) {
        if (subscriptionCardView == null) return;

        int maxFree = LicenseManager.FREE_LIMIT;
        int clamped = Math.max(0, Math.min(count, maxFree));
        int remaining = Math.max(0, maxFree - clamped);
        boolean canSaveMore = LicenseManager.canSaveMore(this, count);
        String savedCode = LicenseManager.getSavedCode(this);
        boolean hasCode = savedCode != null && !savedCode.trim().isEmpty();

        if (progressFreeQuota != null) {
            progressFreeQuota.setMax(maxFree);
            progressFreeQuota.setProgress(clamped);
        }
        if (tvUsageSummary != null) {
            tvUsageSummary.setText(clamped + " / " + maxFree + " (متبقي " + remaining + ")");
        }

        if (canSaveMore && hasCode) {
            if (tvPlanTitle != null) tvPlanTitle.setText("اشتراك مفعّل");
            if (tvPlanSubtitle != null) tvPlanSubtitle.setText("الحفظ التلقائي مفتوح حسب صلاحية الكود المفعّل");
            if (layoutUsageBox != null) layoutUsageBox.setVisibility(View.GONE);
            if (btnDirectActivate != null) btnDirectActivate.setText("إدارة / تجديد كود الاشتراك");
        } else if (canSaveMore) {
            if (tvPlanTitle != null) tvPlanTitle.setText("حساب مجاني محدود (غير مشترك)");
            if (tvPlanSubtitle != null) tvPlanSubtitle.setText("الحد الأقصى المجاني " + maxFree + " جهة اتصال (باقات التفعيل: شهر أو 4 أشهر أو 12 شهراً)");
            if (layoutUsageBox != null) layoutUsageBox.setVisibility(View.VISIBLE);
            if (btnDirectActivate != null) btnDirectActivate.setText("مباشرة التفعيل والاشتراك");
        } else {
            if (tvPlanTitle != null) tvPlanTitle.setText("انتهى الحد المجاني");
            if (tvPlanSubtitle != null) tvPlanSubtitle.setText("أدخل كود التفعيل لمتابعة حفظ العملاء (شهر / 4 أشهر / 12 شهراً)");
            if (layoutUsageBox != null) layoutUsageBox.setVisibility(View.VISIBLE);
            if (btnDirectActivate != null) btnDirectActivate.setText("تفعيل الاشتراك الآن");
        }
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
            input.setText(savedCode);
        }
        builder.setView(input);

        builder.setPositiveButton("تفعيل", (dialog, which) -> {
            String code = input.getText().toString().trim();
            if (code.isEmpty()) {
                Toast.makeText(this, "يرجى إدخال كود التفعيل", Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, "جاري التحقق...", Toast.LENGTH_SHORT).show();
            LicenseManager.activateCode(this, code, (ok, message, expiresAt) -> runOnUiThread(() -> {
                if (ok) {
                    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                    prefs.edit()
                        .putBoolean(KEY_LIMIT_REACHED, false)
                        .putBoolean(KEY_LIMIT_DIALOG_SHOWN, false)
                        .apply();
                }
                refreshStatus();
                String info = message + (expiresAt != null && !expiresAt.isEmpty() ? "\nينتهي: " + expiresAt : "");
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(ok ? "تم التفعيل" : "تنبيه")
                        .setMessage(info)
                        .setPositiveButton("حسناً", null)
                        .show();
            }));
        });

        builder.setNegativeButton("إلغاء", null);
        builder.show();
    }

    private void maybeShowLimitDialog() {
        if (isFinishing() || isDestroyed()) return;
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int count = prefs.getInt("count", 0);
        boolean limitReached = prefs.getBoolean(KEY_LIMIT_REACHED, false) || count >= LicenseManager.FREE_LIMIT;
        boolean alreadyShown = prefs.getBoolean(KEY_LIMIT_DIALOG_SHOWN, false);

        if (limitReached && !alreadyShown && !LicenseManager.canSaveMore(this, count)) {
            prefs.edit().putBoolean(KEY_LIMIT_DIALOG_SHOWN, true).apply();
            new AlertDialog.Builder(this)
                    .setTitle("انتهى الحد المجاني")
                    .setMessage("تم حفظ " + count + " عملاء مجاناً، وتوقف الحفظ التلقائي. أدخل كود التفعيل لمتابعة الحفظ.")
                    .setPositiveButton("تفعيل الاشتراك", (d, w) -> showActivationDialog())
                    .setNegativeButton("لاحقاً", null)
                    .show();
        }
    }

    private void buildSplashView() {
        splashView = new LinearLayout(this);
        ((LinearLayout) splashView).setOrientation(LinearLayout.VERTICAL);
        ((LinearLayout) splashView).setGravity(Gravity.CENTER);
        splashView.setBackgroundColor(BG_DARK);

        ImageView logo = new ImageView(this);
        int logoRes = getResources().getIdentifier("hatami_logo", "drawable", getPackageName());
        if (logoRes != 0) {
            logo.setImageResource(logoRes);
            ((LinearLayout) splashView).addView(logo, new LinearLayout.LayoutParams(dp(110), dp(110)));
        }

        TextView sTitle = new TextView(this);
        sTitle.setText("الحطامي للهواتف الذكية");
        sTitle.setTextColor(Color.WHITE);
        sTitle.setTextSize(24);
        sTitle.setPadding(0, dp(14), 0, 0);
        ((LinearLayout) splashView).addView(sTitle);
    }

    private void savePrefix() {
        String raw = prefixInput.getText().toString().trim();
        String finalPrefix = raw.isEmpty() ? DEFAULT_PREFIX : (raw.endsWith(" ") ? raw : raw + " ");

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(KEY_PREFIX, finalPrefix).apply();

        prefixInput.setText(finalPrefix.trim());
        updateInfoText(finalPrefix);
        Toast.makeText(this, "تم حفظ التسمية: " + finalPrefix + "1", Toast.LENGTH_SHORT).show();
    }

    private void updateInfoText(String prefix) {
        String cleanPrefix = prefix.trim();
        infoBodyTv.setText(
            "افتح محادثة واتساب غير محفوظ رقمها. إذا ظهر رقم الهاتف في شريط المحادثة، سيحفظه التطبيق باسم "
            + cleanPrefix + " 1 ثم " + cleanPrefix + " 2 وهكذا دون تكرار."
        );
    }

    private void openDrawer() {
        drawerOverlay.setVisibility(View.VISIBLE);
    }

    private void closeDrawer() {
        drawerOverlay.setVisibility(View.GONE);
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

    private void requestContacts() {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS},
                CONTACTS_PERMISSION
            );
        } else {
            refreshStatus();
        }
    }

    private void refreshStatus() {
        boolean contactsGranted =
            checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED;

        boolean accessibilityEnabled = isAccessibilityServiceEnabled();

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int count = prefs.getInt("count", 0);
        boolean limitReached = prefs.getBoolean(KEY_LIMIT_REACHED, false) || count >= LicenseManager.FREE_LIMIT;
        String lastPhone = prefs.getString("last_phone", "");
        String prefix = prefs.getString(KEY_PREFIX, DEFAULT_PREFIX);

        if (prefixInput != null && prefixInput.getText().toString().isEmpty()) {
            prefixInput.setText(prefix.trim());
        }
        if (infoBodyTv != null) {
            updateInfoText(prefix);
        }

        totalCustomersTv.setText(String.valueOf(count));
        drawerTotalTv.setText("إجمالي العملاء المحفوظين: " + count);
        lastCustomerTv.setText(
            lastPhone == null || lastPhone.isEmpty()
                ? "آخر عميل محفوظ: لا يوجد بعد"
                : "آخر عميل محفوظ: " + lastPhone
        );

        updateSubscriptionCard(count);

        serviceSwitch.setChecked(accessibilityEnabled);
        connectionStatusTv.setText(accessibilityEnabled ? "الخدمة مفعّلة في النظام" : "الخدمة غير مفعّلة");

        if (limitReached && !LicenseManager.canSaveMore(this, count)) {
            warningBannerTv.setText("انتهى الحد المجاني (" + LicenseManager.FREE_LIMIT + " عميل). اضغط هنا أو على «تفعيل الاشتراك» لإدخال الكود.");
            warningBannerTv.setBackground(makeCardDrawable(0xFF5C1D24, 12));
        } else if (!contactsGranted && !accessibilityEnabled) {
            warningBannerTv.setText("تنبيه: يلزم تفعيل صلاحية جهات الاتصال وخدمة إمكانية الوصول لبدء الحفظ التلقائي.");
            warningBannerTv.setBackground(makeCardDrawable(0xFF3B1D24, 12));
        } else if (!contactsGranted) {
            warningBannerTv.setText("تنبيه: صلاحية جهات الاتصال تحتاج إلى تفعيل.");
            warningBannerTv.setBackground(makeCardDrawable(0xFF3B2F1D, 12));
        } else if (!accessibilityEnabled) {
            warningBannerTv.setText("تنبيه: فعّل خدمة إمكانية الوصول من إعدادات أندرويد.");
            warningBannerTv.setBackground(makeCardDrawable(0xFF3B2F1D, 12));
        } else {
            warningBannerTv.setText("جاهز: خدمة حفظ العملاء نشطة وتعمل في الخلفية.");
            warningBannerTv.setBackground(makeCardDrawable(0xFF143326, 12));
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
    }

    private Button createActionButton(String text, int startColor, int endColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(14);
        btn.setPadding(dp(16), dp(13), dp(16), dp(13));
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
