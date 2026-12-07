package com.local.persianplanner;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import org.json.JSONArray;
import org.json.JSONObject;

public final class PlannerWidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext());
    }

    private static final class Factory implements RemoteViewsFactory {
        private final Context context;
        private JSONArray items = new JSONArray();

        Factory(Context context) {
            this.context = context;
        }

        @Override
        public void onCreate() {
        }

        @Override
        public void onDataSetChanged() {
            items = WidgetStore.todayItems(context);
        }

        @Override
        public void onDestroy() {
        }

        @Override
        public int getCount() {
            return items.length();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            RemoteViews row = new FontViews(context, "widget_item");
            JSONObject item = items.optJSONObject(position);
            if (item == null) {
                return FontViews.done(row);
            }
            boolean done = item.optBoolean("done");
            String text = item.optString("text");
            SpannableString label = new SpannableString(text);
            if (done) {
                label.setSpan(new StrikethroughSpan(), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (item.optInt("priority") == 3) {
                label.setSpan(new StyleSpan(Typeface.BOLD), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            row.setTextViewText(Res.id(context, "item_text"), label);
            boolean dark = SysConfig.dark(context);
            row.setTextColor(Res.id(context, "item_text"), done ? (dark ? 0xFF7D857F : 0xFF8A8F86) : (dark ? 0xFFECEFE8 : 0xFF20302A));
            row.setTextColor(Res.id(context, "item_time"), dark ? 0xFFB5C46A : 0xFF6B7A2E);

            String time = item.optString("time");
            String end = item.optString("end");
            if (time.length() > 0 && end.length() > 0) {
                time = time + " الی " + end;
            }
            row.setTextViewText(Res.id(context, "item_time"), time);

            // the task's checklist under its title (Settings can turn this off)
            JSONArray sub = item.optJSONArray("sub");
            StringBuilder lines = new StringBuilder();
            if (sub != null && SysConfig.get(context).optBoolean("widgetSubs", true)) {
                for (int i = 0; i < sub.length(); i++) {
                    JSONObject s = sub.optJSONObject(i);
                    if (s == null || s.optString("t").trim().length() == 0) {
                        continue;
                    }
                    if (lines.length() > 0) {
                        lines.append('\n');
                    }
                    lines.append(s.optBoolean("d") ? "✓ " : "○ ").append(s.optString("t").trim());
                }
            }
            row.setTextViewText(Res.id(context, "item_sub"), lines.toString());
            row.setTextColor(Res.id(context, "item_sub"), dark ? 0xFFAEB5AF : 0xFF5F6B63);
            row.setViewVisibility(Res.id(context, "item_sub"), lines.length() > 0 ? android.view.View.VISIBLE : android.view.View.GONE);
            row.setViewVisibility(Res.id(context, "item_time"), time.length() > 0 ? android.view.View.VISIBLE : android.view.View.GONE);

            row.setTextViewText(Res.id(context, "item_check"), done ? "✓" : "");
            row.setInt(Res.id(context, "item_check"), "setBackgroundResource",
                    done ? Res.drawable(context, "widget_check_on") : Res.drawable(context, "widget_check_off"));

            int color = 0xFF0E7C66;
            try {
                color = Color.parseColor(item.optString("color", "#0E7C66"));
            } catch (IllegalArgumentException ignored) {
                // keep the default
            }
            row.setInt(Res.id(context, "item_color"), "setBackgroundColor", color);

            Intent fill = new Intent();
            fill.putExtra(WidgetActionReceiver.EXTRA_REF, item.optString("ref"));
            fill.putExtra(WidgetActionReceiver.EXTRA_DONE, !done);
            row.setOnClickFillInIntent(Res.id(context, "item_root"), fill);
            return FontViews.done(row);
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int position) {
            JSONObject item = items.optJSONObject(position);
            return item == null ? position : item.optString("ref").hashCode();
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }
    }
}
