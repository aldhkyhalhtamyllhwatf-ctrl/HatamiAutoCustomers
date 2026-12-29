package com.hatami.autocustomers;

import android.accessibilityservice.AccessibilityService;
import android.content.ContentProviderOperation;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Rect;
import android.net.Uri;
import android.provider.ContactsContract;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class WhatsAppAccessibilityService extends AccessibilityService {
    private static final Set<String> WHATSAPP_PACKAGES = new HashSet<>();
    private static final Pattern PHONE = Pattern.compile("(?<![\\p{L}\\d])(?:\\+|00)?[\\d٠-٩۰-۹][\\d٠-٩۰-۹\\s().-]{6,20}[\\d٠-٩۰-۹](?![\\p{L}\\d])");
    static { WHATSAPP_PACKAGES.add("com.whatsapp"); WHATSAPP_PACKAGES.add("com.whatsapp.w4b"); }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();
        if (!WHATSAPP_PACKAGES.contains(pkg)) return;
        if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(android.Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        try {
            Rect bounds = new Rect(); root.getBoundsInScreen(bounds);
            int headerLimit = bounds.top + Math.max(180, (bounds.bottom - bounds.top) / 4);
            StringBuilder visibleHeader = new StringBuilder();
            collectHeaderText(root, visibleHeader, headerLimit, 0);
            Matcher m = PHONE.matcher(visibleHeader.toString());
            while (m.find()) {
                String normalized = normalize(m.group());
                if (isPlausible(normalized)) { saveIfNew(normalized); break; }
            }
        } catch (Exception ignored) {
        } finally { root.recycle(); }
    }

    private void collectHeaderText(AccessibilityNodeInfo node, StringBuilder out, int headerLimit, int depth) {
        if (node == null || depth > 18) return;
        Rect r = new Rect(); node.getBoundsInScreen(r);
        if (r.top <= headerLimit && r.bottom >= 0) {
            CharSequence t = node.getText();
            if (t != null) out.append(' ').append(t);
            CharSequence d = node.getContentDescription();
            if (d != null) out.append(' ').append(d);
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) { collectHeaderText(child, out, headerLimit, depth + 1); child.recycle(); }
            }
        }
    }

    private String normalize(String raw) {
        String s = raw.replace('٠','0').replace('١','1').replace('٢','2').replace('٣','3').replace('٤','4')
            .replace('٥','5').replace('٦','6').replace('٧','7').replace('٨','8').replace('٩','9')
            .replace('۰','0').replace('۱','1').replace('۲','2').replace('۳','3').replace('۴','4')
            .replace('۵','5').replace('۶','6').replace('۷','7').replace('۸','8').replace('۹','9');
        boolean plus = s.trim().startsWith("+");
        String digits = s.replaceAll("\\D", "");
        if (digits.startsWith("00")) digits = digits.substring(2);
        return (plus ? "+" : "") + digits;
    }

    private boolean isPlausible(String n) {
        String d = n.replace("+", "");
        return d.length() >= 8 && d.length() <= 15;
    }

    private void saveIfNew(String number) {
        SharedPreferences prefs = getSharedPreferences("customers", MODE_PRIVATE);
        String key = "n_" + number.replaceAll("\\D", "");
        if (prefs.getBoolean(key, false) || existsInContacts(number)) return;

        int currentCount = prefs.getInt("count", 0);
        if (!LicenseManager.canSaveMore(this, currentCount)) {
            prefs.edit().putBoolean("limit_reached", true).apply();
            return;
        }

        int next = currentCount + 1;
        String prefix = prefs.getString("prefix", "عميل");
        if (prefix == null || prefix.trim().isEmpty()) {
            prefix = "عميل";
        } else {
            prefix = prefix.trim();
        }
        String name = prefix + " " + next;
        try {
            ArrayList<ContentProviderOperation> ops = new ArrayList<>();
            ops.add(ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null).build());
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name).build());
            ops.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, number)
                .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE).build());
            getContentResolver().applyBatch(ContactsContract.AUTHORITY, ops);
            prefs.edit()
                .putBoolean(key, true)
                .putInt("count", next)
                .putBoolean("limit_reached", false)
                .putString("last_phone", number)
                .putString("last_name", name)
                .apply();
        } catch (Exception ignored) { }
    }

    private boolean existsInContacts(String number) {
        Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number));
        try (Cursor c = getContentResolver().query(uri, new String[]{ContactsContract.PhoneLookup._ID}, null, null, null)) {
            return c != null && c.moveToFirst();
        } catch (Exception e) { return false; }
    }

    @Override public void onInterrupt() { }
}
