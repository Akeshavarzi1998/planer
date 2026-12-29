package com.local.persianplanner;

import android.content.Context;
import android.os.Build;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Hijri date and the day's holidays and occasions for the notification (data: assets/occasions.json). */
final class Occasions {
    static final String[] HIJRI_MONTHS = {"محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی",
            "رجب", "شعبان", "رمضان", "شوال", "ذی‌القعده", "ذی‌الحجه"};
    private static JSONObject data;

    private Occasions() {
    }

    private static synchronized JSONObject data(Context context) {
        if (data == null) {
            try {
                InputStream in = context.getAssets().open("occasions.json");
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
                in.close();
                data = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
            } catch (Exception e) {
                data = new JSONObject();
            }
        }
        return data;
    }

    private static java.util.Map<String, Integer> fix;

    /** Iran's official lunar months sometimes start a day after Umm al-Qura; learnt from the official 1405 holidays. */
    private static synchronized java.util.Map<String, Integer> fix(Context context) {
        if (fix != null) {
            return fix;
        }
        fix = new java.util.HashMap<String, Integer>();
        JSONObject d = data(context), hl = d.optJSONObject("hl"), h1405 = d.optJSONObject("h1405");
        if (hl == null || h1405 == null) {
            return fix;
        }
        java.util.Map<String, int[]> byName = new java.util.HashMap<String, int[]>();
        java.util.Iterator<String> it = hl.keys();
        while (it.hasNext()) {
            String k = it.next();
            String[] p = k.split("-");
            byName.put(hl.optString(k), new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1])});
        }
        it = h1405.keys();
        while (it.hasNext()) {
            String iso = it.next();
            int[] md = byName.get(h1405.optString(iso));
            if (md == null) {
                continue;
            }
            String[] p = iso.split("-");
            Calendar c = Calendar.getInstance();
            c.clear();
            c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 12, 0, 0);
            int[] u = uq(c, 0);
            if (u != null && u[1] == md[0]) {
                fix.put(u[0] + "-" + u[1], md[1] - u[2]);
            }
        }
        return fix;
    }

    static int[] hijri(Context context, Calendar day, int adjust) {
        int[] h = uq(day, adjust);
        if (h == null) {
            return null;
        }
        Integer f = fix(context).get(h[0] + "-" + h[1]);
        if (f != null && f != 0) {
            int[] g = uq(day, adjust + f);
            if (g != null) {
                h = g;
            }
        }
        return h;
    }

    /** {year, month, day} of the Hijri (Umm al-Qura) date, moved by the user's ±1 day; null before Android 7. */
    private static int[] uq(Calendar day, int adjust) {
        if (Build.VERSION.SDK_INT < 24) {
            return null;
        }
        try {
            android.icu.util.IslamicCalendar ic = new android.icu.util.IslamicCalendar(
                    android.icu.util.TimeZone.getTimeZone("UTC"), android.icu.util.ULocale.ENGLISH);
            ic.setCalculationType(android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
            Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US);
            utc.clear();
            utc.set(day.get(Calendar.YEAR), day.get(Calendar.MONTH), day.get(Calendar.DAY_OF_MONTH), 12, 0, 0);
            utc.add(Calendar.DAY_OF_MONTH, adjust);
            ic.setTimeInMillis(utc.getTimeInMillis());
            return new int[]{ic.get(android.icu.util.Calendar.YEAR), ic.get(android.icu.util.Calendar.MONTH) + 1,
                    ic.get(android.icu.util.Calendar.DAY_OF_MONTH)};
        } catch (Throwable e) {
            return null;
        }
    }

    /** e.g. «۶ دسامبر ۲۰۲۶ – ۲۶ جمادی‌الثانی ۱۴۴۸». */
    static String otherCalendars(Context context, PersianDate today, JSONObject cfg) {
        StringBuilder sb = new StringBuilder(T.gregorian(context, today));
        int[] h = hijri(context, Calendar.getInstance(), cfg.optInt("hijriAdj", 0));
        if (h != null) {
            sb.append(" – ").append(T.n(context, h[2]) + " " + T.t(context, HIJRI_MONTHS[h[1] - 1]) + " " + T.n(context, h[0]));
        }
        return sb.toString();
    }

    /** Holidays first, then the occasions the user keeps on in Settings. */
    static List<String> today(Context context, PersianDate today, JSONObject cfg) {
        List<String> out = new ArrayList<String>();
        JSONObject d = data(context);
        String iso = String.format(Locale.US, "%04d-%02d-%02d", today.gYear, today.gMonth, today.gDay);
        String jKey = today.month + "-" + today.day;
        String gKey = today.gMonth + "-" + today.gDay;
        int[] h = hijri(context, Calendar.getInstance(), cfg.optInt("hijriAdj", 0));
        String hKey = h == null ? "" : h[1] + "-" + h[2];
        add(out, d.optJSONObject("hs"), jKey);
        JSONObject h1405 = d.optJSONObject("h1405");
        if (iso.compareTo("2027-03-20") <= 0) {
            add(out, h1405, iso);
        } else {
            add(out, d.optJSONObject("hl"), hKey);
        }
        if (cfg.optBoolean("occIr", true)) {
            add(out, d.optJSONObject("ir"), jKey);
        }
        if (cfg.optBoolean("occRel", true)) {
            add(out, d.optJSONObject("rel"), hKey);
        }
        if (cfg.optBoolean("occW", true)) {
            add(out, d.optJSONObject("w"), gKey);
        }
        return out;
    }

    private static void add(List<String> out, JSONObject map, String key) {
        if (map == null || key.length() == 0) {
            return;
        }
        String n = map.optString(key, "");
        if (n.length() == 0) {
            return;
        }
        for (String o : out) {
            if (o.equals(n) || o.contains(n) || n.contains(o)) {
                return;
            }
        }
        out.add(n);
    }
}
