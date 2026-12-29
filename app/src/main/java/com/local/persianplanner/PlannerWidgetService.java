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
            JSONArray raw = SysConfig.bool(context, "widgetDays") ? WidgetStore.viewItems(context) : WidgetStore.todayItems(context);
            items = arrange(context, raw, !SysConfig.bool(context, "widgetDays") || WidgetStore.viewOffset(context) == 0);
        }

        /**
         * 3.5: rows in the order the user chose: overdue tasks on top (today only), then the day's tasks, in groups
         * or not, with the ticked ones last, left out, or in their place.
         */
        static JSONArray arrange(Context context, JSONArray raw, boolean today) {
            JSONArray out = new JSONArray(), open = new JSONArray(), done = new JSONArray();
            String pos = SysConfig.get(context).optString("widgetDonePos", "last");
            for (int i = 0; i < raw.length(); i++) {
                JSONObject item = raw.optJSONObject(i);
                if (item != null) {
                    (item.optBoolean("done") && !"stay".equals(pos) ? done : open).put(item);
                }
            }
            try {
                if (today && SysConfig.bool(context, "widgetOverdue")) {
                    JSONArray late = WidgetStore.overdue(context);
                    if (late.length() > 0) {
                        boolean unfolded = WidgetActionReceiver.lateOpen(context);
                        out.put(new JSONObject().put("hdr", T.t(context, "عقب‌افتاده ({0})", late.length())).put("fold", unfolded ? 2 : 1));
                        // newest first: what was left yesterday matters more than two weeks ago
                        for (int i = late.length() - 1; unfolded && i >= 0 && i >= late.length() - 15; i--) {
                            out.put(new JSONObject(late.optJSONObject(i).toString()).put("late", true));
                        }
                    }
                }
                JSONArray body = SysConfig.bool(context, "widgetGroups") ? grouped(context, open) : open;
                for (int i = 0; i < body.length(); i++) {
                    out.put(body.opt(i));
                }
                if ("last".equals(pos) && done.length() > 0) {
                    if (SysConfig.bool(context, "widgetGroups")) {
                        out.put(new JSONObject().put("hdr", T.t(context, "انجام‌شده ({0})", done.length())));
                    }
                    for (int i = 0; i < done.length(); i++) {
                        out.put(done.opt(i));
                    }
                }
            } catch (org.json.JSONException e) {
                return raw;
            }
            return out;
        }

        /** 3.3.4: timed tasks under «کار با زمان مشخص», the rest under «کار بدون زمان مشخص»; order kept inside each group. */
        private static JSONArray grouped(Context context, JSONArray raw) {
            JSONArray timed = new JSONArray(), untimed = new JSONArray(), out = new JSONArray();
            for (int i = 0; i < raw.length(); i++) {
                JSONObject item = raw.optJSONObject(i);
                if (item == null) {
                    continue;
                }
                (WidgetStore.minutes(item) >= 0 ? timed : untimed).put(item);
            }
            try {
                if (timed.length() > 0) {
                    out.put(new JSONObject().put("hdr", T.t(context, "کار با زمان مشخص")));
                    for (int i = 0; i < timed.length(); i++) out.put(timed.opt(i));
                }
                if (untimed.length() > 0) {
                    out.put(new JSONObject().put("hdr", T.t(context, "کار بدون زمان مشخص")));
                    for (int i = 0; i < untimed.length(); i++) out.put(untimed.opt(i));
                }
            } catch (org.json.JSONException e) {
                return raw;
            }
            return out;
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
            if (item.has("hdr")) {
                boolean fold = item.has("fold"), night = SysConfig.dark(context);
                RemoteViews head = new FontViews(context, fold ? "widget_fold" : "widget_section");
                head.setTextViewText(Res.id(context, "section_text"), item.optString("hdr"));
                head.setTextColor(Res.id(context, "section_text"), fold ? (night ? 0xFFF0A35E : 0xFFB4541A) : night ? 0xFFB5C46A : 0xFF6B7A2E);
                T.direction(context, head, "section_root");
                if (fold) {
                    boolean open = item.optInt("fold") == 2;
                    head.setImageViewResource(Res.id(context, "section_arrow"), Res.drawable(context, open ? "wq_fold_up" : "wq_fold_down"));
                    head.setContentDescription(Res.id(context, "section_arrow"), T.t(context, open ? "بستن" : "باز کردن"));
                }
                Intent tap = new Intent();
                tap.putExtra(WidgetActionReceiver.EXTRA_ACT, fold ? "fold" : "none");
                head.setOnClickFillInIntent(Res.id(context, "section_root"), tap);
                return FontViews.done(head);
            }
            if (item.optBoolean("late")) {
                return late(item);
            }
            T.direction(context, row, "item_root");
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
                time = T.range(context, time, end);
            }
            if (item.optBoolean("busy")) {
                time = "▶ " + T.t(context, "در حال انجام") + (time.length() > 0 ? "\n" + time : "");
            }
            row.setTextViewText(Res.id(context, "item_time"), time);

            // the task's checklist under its title, one row per item; a tap ticks just that item (3.3.3).
            // Settings can turn this off.
            JSONArray sub = item.optJSONArray("sub");
            boolean showSubs = sub != null && SysConfig.get(context).optBoolean("widgetSubs", true);
            String ref = item.optString("ref");
            int shown = 0;
            for (int i = 0; i < 6; i++) {
                int sid = Res.id(context, "item_s" + i);
                int simg = Res.id(context, "item_s" + i + "_img");
                JSONObject s = showSubs && sub != null && i < sub.length() ? sub.optJSONObject(i) : null;
                String t = s == null ? "" : s.optString("t").trim();
                if (t.length() == 0) {
                    row.setViewVisibility(sid, android.view.View.GONE);
                    if (simg != 0) row.setViewVisibility(simg, android.view.View.GONE);
                    continue;
                }
                boolean d = s.optBoolean("d");
                String line = (d ? "✓  " : "○  ") + t;
                SpannableString sl = new SpannableString(line);
                if (d) {
                    sl.setSpan(new StrikethroughSpan(), 3, line.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                row.setTextViewText(sid, sl);
                row.setTextColor(sid, d ? (dark ? 0xFF7D857F : 0xFF8A8F86) : (dark ? 0xFFC9D0CA : 0xFF3F4B44));
                row.setViewVisibility(sid, android.view.View.VISIBLE);
                String id = s.optString("i");
                if (id.length() > 0 && ref.length() > 0) {
                    Intent subFill = new Intent();
                    subFill.putExtra(WidgetActionReceiver.EXTRA_REF, "c|" + ref + "#" + id);
                    subFill.putExtra(WidgetActionReceiver.EXTRA_DONE, !d);
                    row.setOnClickFillInIntent(sid, subFill);
                    if (simg != 0) row.setOnClickFillInIntent(simg, subFill);
                }
                shown++;
            }
            row.setViewVisibility(Res.id(context, "item_sub"), android.view.View.GONE);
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

        /** An overdue task: its title on the full width, and under it "done", "to today" and "day and time". */
        private RemoteViews late(JSONObject item) {
            RemoteViews row = new FontViews(context, "widget_overdue");
            boolean dark = SysConfig.dark(context);
            T.direction(context, row, "od_root");
            row.setTextViewText(Res.id(context, "od_text"), item.optString("text"));
            row.setTextColor(Res.id(context, "od_text"), dark ? 0xFFECEFE8 : 0xFF20302A);
            int ago = T.daysAgo(item.optString("iso"));
            String when = ago == 1 ? T.t(context, "دیروز") : T.t(context, "{0} روز پیش", ago);
            String time = item.optString("time");
            row.setTextViewText(Res.id(context, "od_when"), when + (time.length() > 0 ? " – " + time : ""));
            row.setTextColor(Res.id(context, "od_when"), dark ? 0xFFF0A35E : 0xFFB4541A);
            String ref = item.optString("ref");
            button(row, "od_done", "✓ " + T.t(context, "انجام شد"), ref, null, dark);
            button(row, "od_move", T.t(context, "به امروز"), ref, "move", dark);
            button(row, "od_pick", T.t(context, "روز و ساعت"), ref, "when", dark);
            Intent none = new Intent();   // a tap beside the buttons changes nothing
            none.putExtra(WidgetActionReceiver.EXTRA_ACT, "none");
            row.setOnClickFillInIntent(Res.id(context, "od_root"), none);
            return FontViews.done(row);
        }

        private void button(RemoteViews row, String name, String label, String ref, String act, boolean dark) {
            row.setTextViewText(Res.id(context, name), label);
            row.setTextColor(Res.id(context, name), dark ? 0xFFC9D88A : 0xFF56641F);
            Intent tap = new Intent();
            tap.putExtra(WidgetActionReceiver.EXTRA_REF, ref);
            if (act == null) {
                tap.putExtra(WidgetActionReceiver.EXTRA_DONE, true);
            } else {
                tap.putExtra(WidgetActionReceiver.EXTRA_ACT, act);
            }
            row.setOnClickFillInIntent(Res.id(context, name + "_box"), tap);
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 5;
        }

        @Override
        public long getItemId(int position) {
            JSONObject item = items.optJSONObject(position);
            return item == null ? position : item.has("hdr") ? ("hdr|" + item.optString("hdr")).hashCode() : item.optBoolean("late") ? ("late|" + item.optString("ref")).hashCode() : item.optString("ref").hashCode();
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }
    }
}
