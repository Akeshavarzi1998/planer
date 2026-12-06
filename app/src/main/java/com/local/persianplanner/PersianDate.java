package com.local.persianplanner;

import java.util.Calendar;

/** Gregorian to Jalali (Persian) date, after the jalaali-js algorithm. */
final class PersianDate {
    static final String[] MONTHS = {"فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"};
    /** Indexed from Saturday (0) to Friday (6). */
    static final String[] DAYS = {"شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"};
    static final String[] DAYS_SHORT = {"ش", "ی", "د", "س", "چ", "پ", "ج"};
    static final String[] G_MONTHS = {"ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
            "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"};
    private static final int[] BREAKS = {-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635,
            2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178};

    final int year;
    final int month;
    final int day;
    /** 0 = Saturday … 6 = Friday. */
    final int weekday;
    final int gYear;
    final int gMonth;
    final int gDay;

    private PersianDate(int year, int month, int day, int weekday, int gYear, int gMonth, int gDay) {
        this.year = year;
        this.month = month;
        this.day = day;
        this.weekday = weekday;
        this.gYear = gYear;
        this.gMonth = gMonth;
        this.gDay = gDay;
    }

    static PersianDate today() {
        return of(Calendar.getInstance());
    }

    static PersianDate of(Calendar cal) {
        int gy = cal.get(Calendar.YEAR), gm = cal.get(Calendar.MONTH) + 1, gd = cal.get(Calendar.DAY_OF_MONTH);
        int[] j = toJalali(gy, gm, gd);
        int weekday = cal.get(Calendar.DAY_OF_WEEK) % 7; // SATURDAY(7) -> 0, SUNDAY(1) -> 1 … FRIDAY(6) -> 6
        return new PersianDate(j[0], j[1], j[2], weekday, gy, gm, gd);
    }

    String monthName() {
        return MONTHS[month - 1];
    }

    String weekdayName() {
        return DAYS[weekday];
    }

    String dayText() {
        return fa(String.valueOf(day));
    }

    /** e.g. «۱۴ آذر ۱۴۰۵». */
    String longText() {
        return fa(day + " " + monthName() + " " + year);
    }

    /** e.g. «5 دسامبر 2026» in Persian digits. */
    String gregorianText() {
        return fa(gDay + " " + G_MONTHS[gMonth - 1] + " " + gYear);
    }

    static String fa(String value) {
        return PlannerWidgetProvider.persianDigits(value);
    }

    static int[] toJalali(int gy, int gm, int gd) {
        return d2j(g2d(gy, gm, gd), gy);
    }

    private static int g2d(int gy, int gm, int gd) {
        int d = ((gy + (gm - 8) / 6 + 100100) * 1461) / 4 + (153 * ((gm + 9) % 12) + 2) / 5 + gd - 34840408;
        return d - (((gy + 100100 + (gm - 8) / 6) / 100) * 3) / 4 + 752;
    }

    private static int[] d2j(int jdn, int gy) {
        int jy = gy - 621;
        int[] cal = jalCal(jy);
        int jdn1f = g2d(gy, 3, cal[1]);
        int k = jdn - jdn1f;
        if (k >= 0) {
            if (k <= 185) {
                return new int[]{jy, 1 + k / 31, k % 31 + 1};
            }
            k -= 186;
        } else {
            jy -= 1;
            k += 179;
            if (cal[0] == 1) {
                k += 1;
            }
        }
        return new int[]{jy, 7 + k / 30, k % 30 + 1};
    }

    /** {leap, march day of Farvardin 1st} for a Jalali year. */
    private static int[] jalCal(int jy) {
        int gy = jy + 621;
        int leapJ = -14;
        int jp = BREAKS[0];
        int jump = 0;
        for (int i = 1; i < BREAKS.length; i++) {
            int jm = BREAKS[i];
            jump = jm - jp;
            if (jy < jm) {
                break;
            }
            leapJ = leapJ + jump / 33 * 8 + (jump % 33) / 4;
            jp = jm;
        }
        int n = jy - jp;
        leapJ = leapJ + n / 33 * 8 + ((n % 33) + 3) / 4;
        if (jump % 33 == 4 && jump - n == 4) {
            leapJ += 1;
        }
        int leapG = gy / 4 - ((gy / 100 + 1) * 3) / 4 - 150;
        int march = 20 + leapJ - leapG;
        if (jump - n < 6) {
            n = n - jump + (jump + 4) / 33 * 33;
        }
        int leap = (((n + 1) % 33) - 1) % 4;
        if (leap == -1) {
            leap = 4;
        }
        return new int[]{leap, march};
    }
}
