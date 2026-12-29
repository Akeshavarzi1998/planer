package com.local.persianplanner;

import android.app.Activity;
import android.os.Bundle;

/**
 * Has no window. While the overdue section of the list widget is open, taps on its rows come here instead of to
 * WidgetActionReceiver, because "day and time" has to open the app and some phones do not let a receiver do that.
 */
public final class WidgetTapActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            WidgetActionReceiver.handle(this, getIntent());
        } finally {
            finish();
        }
    }
}
