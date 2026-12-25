package com.hatami.autocustomers;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int CONTACTS_PERMISSION = 41;
    private TextView status;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36, 48, 36, 36);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFFF7F8F7);

        TextView title = new TextView(this);
        title.setText("الحطامي - حفظ العملاء تلقائياً");
        title.setTextSize(23); title.setTextColor(0xFF173D30); title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView intro = new TextView(this);
        intro.setText("افتح محادثة واتساب غير محفوظ رقمها. إذا ظهر رقم الهاتف في شريط المحادثة، سيحفظه التطبيق باسم عميل رقم 1 ثم 2 وهكذا، دون تكرار.");
        intro.setTextSize(16); intro.setTextColor(0xFF333333); intro.setPadding(0, 28, 0, 24);
        root.addView(intro);

        status = new TextView(this);
        status.setTextSize(15); status.setTextColor(0xFF444444); status.setPadding(0, 8, 0, 20);
        root.addView(status);

        Button permissions = new Button(this); permissions.setText("السماح بالوصول لجهات الاتصال");
        permissions.setOnClickListener(v -> requestContacts()); root.addView(permissions, fullWidth());

        Button accessibility = new Button(this); accessibility.setText("تفعيل خدمة حفظ أرقام واتساب");
        accessibility.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(accessibility, fullWidth());

        Button help = new Button(this); help.setText("فتح واتساب");
        help.setOnClickListener(v -> {
            Intent i = getPackageManager().getLaunchIntentForPackage("com.whatsapp");
            if (i == null) i = getPackageManager().getLaunchIntentForPackage("com.whatsapp.w4b");
            if (i != null) startActivity(i);
        }); root.addView(help, fullWidth());
        setContentView(root);
        refreshStatus();
    }

    private LinearLayout.LayoutParams fullWidth() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private void requestContacts() {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS}, CONTACTS_PERMISSION);
        } else refreshStatus();
    }

    private void refreshStatus() {
        boolean granted = checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED &&
                          checkSelfPermission(Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED;
        status.setText("صلاحية جهات الاتصال: " + (granted ? "مفعّلة" : "تحتاج تفعيل") +
            "\nعدد الأرقام التي حفظها التطبيق: " + getSharedPreferences("customers", MODE_PRIVATE).getInt("count", 0) +
            "\nملاحظة: يجب تفعيل خدمة إمكانية الوصول يدوياً من إعدادات أندرويد.");
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results); refreshStatus();
    }
}
