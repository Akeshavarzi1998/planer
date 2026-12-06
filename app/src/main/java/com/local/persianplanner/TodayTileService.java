package com.local.persianplanner;

import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import org.json.JSONArray;

/** Quick-settings tile: how many of today's tasks are still open; tapping it opens the planner. */
public final class TodayTileService extends TileService {
    @Override
    public void onStartListening() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        tile.setIcon(Icon.createWithResource(this, Res.drawable(this, "ic_tile_tasks")));
        tile.setLabel("کارهای امروز");
        String sub;
        if (WidgetStore.hidden(this)) {
            sub = "رمز فعال است";
        } else if (WidgetStore.today(this) == null) {
            sub = "برنامه را باز کنید";
        } else {
            JSONArray items = WidgetStore.todayItems(this);
            int left = items.length() - WidgetStore.doneCount(items);
            sub = items.length() == 0 ? "کاری ثبت نشده" : left == 0 ? "همه انجام شد ✓" : PersianDate.fa(left + " کار مانده");
        }
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(sub);
        } else {
            tile.setLabel(sub);
        }
        tile.setState(Tile.STATE_ACTIVE);
        tile.updateTile();
    }

    @Override
    public void onClick() {
        TileSupport.openApp(this);
    }
}
