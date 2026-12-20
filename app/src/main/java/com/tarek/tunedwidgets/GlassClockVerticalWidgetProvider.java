package com.tarek.tunedwidgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

public class GlassClockVerticalWidgetProvider extends AppWidgetProvider {
    @Override
    public void onDeleted(Context context, int[] ids) {
        SwipeGlass.forget(ids);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, android.os.Bundle options) {
        TunedGlassWidgets.updateWidget(context, manager, id, TunedGlassWidgets.CLOCK_GLASS_VERTICAL, getClass());
    }

    @Override
    public void onEnabled(Context context) {
        ClockTickScheduler.scheduleNextTick(context);
    }

    @Override
    public void onDisabled(Context context) {
        ClockTickScheduler.scheduleNextTick(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            TunedGlassWidgets.updateWidget(context, appWidgetManager, id, TunedGlassWidgets.CLOCK_GLASS_VERTICAL, getClass());
        }
        ClockTickScheduler.scheduleNextTick(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        TunedGlassWidgets.handleAction(context, intent);
    }
}
