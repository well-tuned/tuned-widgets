package com.tarek.tunedwidgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

public class CalendarSquareWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            TunedGlassWidgets.updateWidget(context, appWidgetManager, id, TunedGlassWidgets.CALENDAR_SQUARE, getClass());
        }
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        SwipeGlass.forget(appWidgetIds);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        TunedGlassWidgets.handleAction(context, intent);
    }
}
