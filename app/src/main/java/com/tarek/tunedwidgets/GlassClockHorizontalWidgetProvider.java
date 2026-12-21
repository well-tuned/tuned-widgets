package com.tarek.tunedwidgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

public class GlassClockHorizontalWidgetProvider extends AppWidgetProvider {
    @Override
    public void onEnabled(Context context) {
        ClockTickScheduler.scheduleNextTick(context);
    }

    @Override
    public void onDisabled(Context context) {
        ClockTickScheduler.scheduleNextTick(context);
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        SwipeGlass.forget(appWidgetIds);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            TunedGlassWidgets.updateWidget(context, appWidgetManager, id, TunedGlassWidgets.CLOCK_GLASS_HORIZONTAL, getClass());
        }
        ClockTickScheduler.scheduleNextTick(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent != null && ClockTickScheduler.ACTION_GLASS_CLOCK_TICK.equals(intent.getAction())) {
            if (!SwipeGlass.draws(TunedGlassWidgets.CLOCK_GLASS_VERTICAL) && !SwipeGlass.draws(TunedGlassWidgets.CLOCK_GLASS_HORIZONTAL)) {
                TunedGlassWidgets.refreshAllTimeAndCalendarWidgets(context);
            }
            ClockTickScheduler.scheduleNextTick(context);
            return;
        }
        TunedGlassWidgets.handleAction(context, intent);
    }
}
