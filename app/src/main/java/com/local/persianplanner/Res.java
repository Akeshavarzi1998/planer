package com.local.persianplanner;

import android.content.Context;

/** Resource ids looked up by name: this project is built without a generated R class. */
final class Res {
    private Res() {
    }

    static int id(Context context, String name) {
        return context.getResources().getIdentifier(name, "id", context.getPackageName());
    }

    static int layout(Context context, String name) {
        return context.getResources().getIdentifier(name, "layout", context.getPackageName());
    }

    static int drawable(Context context, String name) {
        return context.getResources().getIdentifier(name, "drawable", context.getPackageName());
    }

    static int color(Context context, String name, int fallback) {
        int id = context.getResources().getIdentifier(name, "color", context.getPackageName());
        if (id == 0) {
            return fallback;
        }
        try {
            return context.getResources().getColor(id, null);
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
