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

        if (limitReached && !alreadyShown) {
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
