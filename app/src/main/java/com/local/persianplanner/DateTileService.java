package com.local.persianplanner;

import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Quick-settings tile whose icon is today's Persian day number; tapping it opens the planner. */
public final class DateTileService extends TileService {
    @Override
    public void onStartListening() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        PersianDate today = PersianDate.today();
        tile.setIcon(Icon.createWithBitmap(DateIcon.bitmap(today.dayText(), 128)));
        tile.setLabel(PersianDate.fa(today.day + " " + today.monthName()));
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(today.weekdayName());
        }
        tile.setContentDescription(today.weekdayName() + " " + today.longText());
        tile.setState(Tile.STATE_ACTIVE);
        tile.updateTile();
    }

    @Override
    public void onClick() {
        TileSupport.openApp(this);
    }
}
