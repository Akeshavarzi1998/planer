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
        tile.setIcon(Icon.createWithBitmap(DateIcon.bitmap(T.n(this, today.day), 128)));
        tile.setLabel(T.n(this, today.day) + " " + T.month(this, today));
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(T.weekday(this, today));
        }
        tile.setContentDescription(T.weekday(this, today) + " " + T.longDate(this, today));
        tile.setState(Tile.STATE_ACTIVE);
        tile.updateTile();
    }

    @Override
    public void onClick() {
        TileSupport.openApp(this);
    }
}
