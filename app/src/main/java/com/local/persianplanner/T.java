package com.local.persianplanner;

import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/**
 * 3.5: texts shown outside the app's page (widgets, notifications, tiles) in the language chosen in the app.
 * The code is written in Persian; {@link TrTable} (generated from i18n/native.tsv) holds the other languages.
 */
final class T {
    private static Map<String, String[]> table;

    private T() {
    }

    /** fa, en, ru or ar: the page writes its language into the settings each time it opens. */
    static String lang(Context context) {
        String l = SysConfig.get(context).optString("lang", "fa");
        return "en".equals(l) || "ru".equals(l) || "ar".equals(l) ? l : "fa";
    }

    static boolean rtl(Context context) {
        String l = lang(context);
        return "fa".equals(l) || "ar".equals(l);
    }

    private static synchronized Map<String, String[]> table() {
        if (table == null) {
            table = new HashMap<String, String[]>();
            for (String[] row : TrTable.ROWS) {
                table.put(row[0], row);
            }
        }
        return table;
    }

    /** The text in the app's language, {0} {1} … filled in, digits in that language's form. */
    static String t(Context context, String fa, Object... args) {
        return in(lang(context), fa, args);
    }

    static String in(String lang, String fa, Object... args) {
        String out = fa;
        int col = "en".equals(lang) ? 1 : "ru".equals(lang) ? 2 : "ar".equals(lang) ? 3 : 0;
        if (col > 0) {
            String[] row = table().get(fa);
            if (row != null && row[col].length() > 0) {
                out = row[col];
            }
        }
        for (int i = 0; i < args.length; i++) {
            out = out.replace("{" + i + "}", args[i] instanceof Number ? digits(lang, String.valueOf(args[i])) : String.valueOf(args[i]));
        }
        return plural(lang, out, args);
    }

    /** "[0|task|tasks]" in a translation: the word that goes with number {0} (Russian and Arabic have three forms). */
    static String plural(String lang, String s, Object[] args) {
        for (int a = s.indexOf('['); a >= 0; a = s.indexOf('[', a + 1)) {
            int b = s.indexOf(']', a);
            if (b < 0 || a + 2 >= s.length() || s.charAt(a + 2) != '|' || s.charAt(a + 1) < '0' || s.charAt(a + 1) > '9') {
                continue;
            }
            int i = s.charAt(a + 1) - '0', n = 0;
            if (i < args.length) {
                try {
                    n = Integer.parseInt(digits("en", String.valueOf(args[i])));
                } catch (NumberFormatException ignored) {
                }
            }
            String[] forms = s.substring(a + 3, b).split("\\|");
            int f = form(lang, n);
            s = s.substring(0, a) + forms[Math.min(f, forms.length - 1)] + s.substring(b + 1);
        }
        return s;
    }

    private static int form(String lang, int n) {
        if ("ru".equals(lang)) {
            int d = n % 10, h = n % 100;
            return d == 1 && h != 11 ? 0 : d >= 2 && d <= 4 && (h < 12 || h > 14) ? 1 : 2;
        }
        if ("ar".equals(lang)) {
            int h = n % 100;
            return n == 1 ? 0 : h >= 3 && h <= 10 || n == 2 ? 1 : 2;
        }
        return n == 1 ? 0 : 1;
    }

    static String n(Context context, Object value) {
        return digits(lang(context), String.valueOf(value));
    }

    static String digits(String lang, String value) {
        char zero = "fa".equals(lang) ? '\u06F0' : "ar".equals(lang) ? '\u0660' : '0';
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            int d = c >= '0' && c <= '9' ? c - '0' : c >= '\u06F0' && c <= '\u06F9' ? c - '\u06F0' : c >= '\u0660' && c <= '\u0669' ? c - '\u0660' : -1;
            out.append(d < 0 ? c : (char) (zero + d));
        }
        return out.toString();
    }

    /** e.g. ۸:۰۵ from minutes after midnight. */
    static String clock(Context context, int minutes) {
        int m = ((minutes % 1440) + 1440) % 1440;
        return n(context, (m / 60) + ":" + (m % 60 < 10 ? "0" : "") + (m % 60));
    }

    /** «۹:۰۰ الی ۱۰:۰۰»; a line of digits only has no direction of its own, so English and Russian fix it. */
    static String range(Context context, String from, String to) {
        String s = t(context, "{0} الی {1}", from, to);
        return rtl(context) ? s : "\u202A" + s + "\u202C";
    }

    static String weekday(Context context, PersianDate d) {
        return t(context, PersianDate.DAYS[d.weekday]);
    }

    static String month(Context context, PersianDate d) {
        return t(context, PersianDate.MONTHS[d.month - 1]);
    }

    /** «۱۴ آذر ۱۴۰۵», "14 Azar 1405". */
    static String longDate(Context context, PersianDate d) {
        return n(context, d.day) + " " + month(context, d) + " " + n(context, d.year);
    }

    static String gregorian(Context context, PersianDate d) {
        return n(context, d.gDay) + " " + t(context, PersianDate.G_MONTHS[d.gMonth - 1]) + " " + n(context, d.gYear);
    }

    /** «شنبه ۱۴ آذر» for an ISO date. */
    static String dayTitle(Context context, String iso) {
        Calendar c = calendar(iso);
        if (c == null) {
            return "";
        }
        PersianDate d = PersianDate.of(c);
        return weekday(context, d) + " " + n(context, d.day) + " " + month(context, d);
    }

    static Calendar calendar(String iso) {
        try {
            String[] p = iso.split("-");
            Calendar c = Calendar.getInstance();
            c.clear();
            c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 12, 0, 0);
            return c;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Whole days from iso to today (positive = in the past). */
    static int daysAgo(String iso) {
        Calendar c = calendar(iso), now = calendar(WidgetStore.todayIso());
        return c == null || now == null ? 0 : (int) Math.round((now.getTimeInMillis() - c.getTimeInMillis()) / 86400000d);
    }

    /** The widget layouts are written right to left; English and Russian turn them round. */
    static void direction(Context context, RemoteViews views, String rootId) {
        views.setInt(Res.id(context, rootId), "setLayoutDirection",
                rtl(context) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
    }
}
