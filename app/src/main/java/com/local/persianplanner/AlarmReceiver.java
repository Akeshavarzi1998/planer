package com.local.persianplanner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int id = intent.getIntExtra("id", 0);
        if (id == 0) {
            return;
        }

        NotificationStore.Record record = new NotificationStore.Record(
                id,
                intent.getStringExtra("title") == null ? T.t(context, "برنامه‌ریز") : intent.getStringExtra("title"),
                intent.getStringExtra("body") == null ? "" : intent.getStringExtra("body"),
                intent.getStringExtra("channelId") == null
                        ? NotificationPublisher.DEFAULT_CHANNEL_ID
                        : intent.getStringExtra("channelId"),
                intent.getStringExtra("sound") == null
                        ? "default"
                        : intent.getStringExtra("sound"),
                System.currentTimeMillis(),
                intent.getStringExtra("extra")
        );

        NotificationPublisher.publish(context, record);
        NotificationStore.remove(context, id);
    }
}
