package com.local.persianplanner;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.util.HashMap;
import java.util.Map;

/**
 * RemoteViews that remembers the text, colour and visibility given to each TextView. When the user picks
 * one of the app's own fonts for widgets (Settings), {@link #done} draws each text with that font into the
 * TextView's ImageView twin (id "<name>_img") and shows the twin instead, because a home-screen widget
 * cannot use a custom font in a TextView. With the phone's font only the text size is applied.
 */
final class FontViews extends RemoteViews {
    private static final Map<String, Typeface> FACES = new HashMap<>();

    private final Context context;
    private final String layout;
    private final Map<Integer, String[]> spec = new HashMap<>();
    private final Map<Integer, CharSequence> texts = new HashMap<>();
    private final Map<Integer, Integer> colors = new HashMap<>();
    private final Map<Integer, Integer> visible = new HashMap<>();
    private float ownScale;

    /** 3.5: text size of the user's own widget, instead of the size chosen for all widgets. */
    void scale(float value) {
        ownScale = value;
    }

    FontViews(Context context, String layout) {
        super(context.getPackageName(), Res.layout(context, layout));
        this.context = context.getApplicationContext();
        this.layout = layout;
        for (String row : WidgetTextSpec.ROWS) {
            String[] f = row.split("\\|", 8);
            if (f.length == 8 && f[0].equals(layout)) {
                int id = Res.id(context, f[1]);
                if (id != 0) {
                    spec.put(id, f);
                }
            }
        }
    }

    @Override
    public void setTextViewText(int viewId, CharSequence text) {
        super.setTextViewText(viewId, text);
        texts.put(viewId, text);
    }

    @Override
    public void setTextColor(int viewId, int color) {
        super.setTextColor(viewId, color);
        colors.put(viewId, color);
    }

    @Override
    public void setViewVisibility(int viewId, int visibility) {
        super.setViewVisibility(viewId, visibility);
        visible.put(viewId, visibility);
    }

    static RemoteViews done(RemoteViews views) {
        if (views instanceof FontViews) {
            ((FontViews) views).apply();
        }
        return views;
    }

    private void apply() {
        String font = SysConfig.get(context).optString("widgetFont", "system");
        float scale = (float) SysConfig.get(context).optDouble("widgetTextScale", 1.0);
        if (ownScale > 0f) {
            scale = ownScale;
        }
        if (scale < 0.7f || scale > 1.6f) {
            scale = 1f;
        }
        boolean drawn = !"system".equals(font);
        for (Map.Entry<Integer, String[]> e : spec.entrySet()) {
            int id = e.getKey();
            String[] f = e.getValue();
            float sp = parse(f[2], 14f) * scale;
            int img = Res.id(context, f[1] + "_img");
            if (!drawn || img == 0) {
                if (scale != 1f) {
                    super.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sp);
                }
                continue;
            }
            Integer vis = visible.get(id);
            if (vis != null && vis != View.VISIBLE) {
                super.setViewVisibility(img, View.GONE);
                continue;
            }
            CharSequence text = texts.containsKey(id) ? texts.get(id) : f[7];
            if (text == null || text.length() == 0) {
                super.setViewVisibility(id, View.GONE);
                super.setViewVisibility(img, View.GONE);
                continue;
            }
            int color = colors.containsKey(id) ? colors.get(id) : parseColor(f[4]);
            Bitmap bmp = draw(text, font, "1".equals(f[3]), sp, color, f[5], (int) parse(f[6], 1f));
            if (bmp == null) {
                continue;
            }
            super.setImageViewBitmap(img, bmp);
            super.setViewVisibility(id, View.GONE);
            super.setViewVisibility(img, View.VISIBLE);
            try {
                super.setContentDescription(img, text);
            } catch (Throwable ignored) {
                // older phones
            }
        }
    }

    private Bitmap draw(CharSequence text, String font, boolean bold, float sp, int color, String gravity, int lines) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        paint.setTypeface(face(font, bold));
        paint.setColor(color);
        paint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, dm));
        CharSequence s = text; // keeps spans such as the strike-through of a done task
        int width = (int) Math.ceil(Layout.getDesiredWidth(s, paint)) + 2;
        Layout.Alignment align = "c".equals(gravity) ? Layout.Alignment.ALIGN_CENTER
                : "e".equals(gravity) ? Layout.Alignment.ALIGN_OPPOSITE : Layout.Alignment.ALIGN_NORMAL;
        if (lines > 1) {
            // a two-line text wraps at about the width the widget gives it
            int max = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 230, dm);
            width = Math.min(width, max);
        }
        width = Math.max(1, Math.min(width, 4000));
        StaticLayout sl;
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            sl = StaticLayout.Builder.obtain(s, 0, s.length(), paint, width)
                    .setAlignment(align)
                    .setIncludePad(false)
                    .setMaxLines(Math.max(1, lines))
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .setTextDirection(android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL)
                    .build();
        } else {
            sl = new StaticLayout(lines > 1 ? s : TextUtils.ellipsize(s, paint, width, TextUtils.TruncateAt.END),
                    paint, width, align, 1f, 0f, false);
        }
        int h = Math.max(1, Math.min(sl.getHeight(), 1200));
        Bitmap bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888);
        bmp.eraseColor(Color.TRANSPARENT);
        sl.draw(new Canvas(bmp));
        return bmp;
    }

    private Typeface face(String font, boolean bold) {
        String file = "wfonts/" + font + (bold ? "_bold" : "") + ".ttf";
        synchronized (FACES) {
            Typeface t = FACES.get(file);
            if (t == null) {
                try {
                    t = Typeface.createFromAsset(context.getAssets(), file);
                } catch (Throwable e) {
                    t = bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
                }
                FACES.put(file, t);
            }
            return t;
        }
    }

    private static float parse(String v, float def) {
        try {
            return Float.parseFloat(v);
        } catch (Exception e) {
            return def;
        }
    }

    private static int parseColor(String v) {
        try {
            return Color.parseColor(v);
        } catch (Exception e) {
            return 0xFF20302A;
        }
    }
}
