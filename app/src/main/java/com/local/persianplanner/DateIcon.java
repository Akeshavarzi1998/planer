package com.local.persianplanner;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;

/** Today's day number drawn as a white-on-transparent icon (status bar and quick tile tint it). */
final class DateIcon {
    private DateIcon() {
    }

    static Bitmap bitmap(String text, int size) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.WHITE);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        float textSize = size * 0.92f;
        paint.setTextSize(textSize);
        Rect bounds = new Rect();
        paint.getTextBounds(text, 0, text.length(), bounds);
        float maxW = size * 0.96f, maxH = size * 0.84f;
        float scale = Math.min(maxW / Math.max(1, bounds.width()), maxH / Math.max(1, bounds.height()));
        paint.setTextSize(textSize * scale);
        paint.getTextBounds(text, 0, text.length(), bounds);
        float y = size / 2f - bounds.exactCenterY();
        canvas.drawText(text, size / 2f, y, paint);
        return bmp;
    }

    /** Day number on top and the month (name or number) in a smaller line under it. */
    static Bitmap bitmap(String day, String month, int size) {
        if (month == null || month.length() == 0) return bitmap(day, size);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.WHITE);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        Rect b = new Rect();
        // top line: the day, about 60% of the height
        fit(paint, day, size * 0.98f, size * 0.52f, b);
        float dayH = b.height();
        // bottom line: the month, about 30% of the height
        // every month name gets the same height (measured on a short name), long names only shrink to fit the width
        Paint mp = new Paint(paint);
        Rect mb = new Rect();
        fit(mp, "\u0622\u0630\u0631", size * 4f, size * 0.30f, mb);
        float ref = mp.getTextSize();
        mp.setTextSize(100f);
        float w = mp.measureText(month);
        mp.setTextSize(Math.min(ref, 100f * size / Math.max(1f, w)));
        mp.getTextBounds(month, 0, month.length(), mb);
        float gap = size * 0.06f, total = dayH + gap + mb.height();
        float top = (size - total) / 2f;
        paint.getTextBounds(day, 0, day.length(), b);
        canvas.drawText(day, size / 2f, top - b.top, paint);
        mp.getTextBounds(month, 0, month.length(), mb);
        canvas.drawText(month, size / 2f, top + dayH + gap - mb.top, mp);
        return bmp;
    }

    private static void fit(Paint paint, String text, float maxW, float maxH, Rect bounds) {
        paint.setTextSize(100f);
        paint.getTextBounds(text, 0, text.length(), bounds);
        float scale = Math.min(maxW / Math.max(1, bounds.width()), maxH / Math.max(1, bounds.height()));
        paint.setTextSize(100f * scale);
        paint.getTextBounds(text, 0, text.length(), bounds);
    }
}
