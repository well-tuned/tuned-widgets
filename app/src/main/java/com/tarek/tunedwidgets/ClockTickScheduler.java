package com.tarek.tunedwidgets;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/**
 * Lightweight, permission-free minute ticker for Liquid Glass clocks and period progress widgets.
 * Uses setAndAllowWhileIdle(RTC) so no exact-alarm permission is required.
 */
public final class ClockTickScheduler {

    public static final String ACTION_GLASS_CLOCK_TICK = "com.tarek.tunedwidgets.ACTION_GLASS_CLOCK_TICK";
    private static final int REQUEST_CODE = 7713;

    private ClockTickScheduler() {
    }

    public static boolean hasActiveClockWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return false;
        }
        int[] h = manager.getAppWidgetIds(new ComponentName(context, GlassClockHorizontalWidgetProvider.class));
        int[] v = manager.getAppWidgetIds(new ComponentName(context, GlassClockVerticalWidgetProvider.class));
        int[] day = manager.getAppWidgetIds(new ComponentName(context, DayProgressWidgetProvider.class));
        int[] week = manager.getAppWidgetIds(new ComponentName(context, WeekProgressWidgetProvider.class));
        return h.length > 0 || v.length > 0 || day.length > 0 || week.length > 0;
    }

    public static void scheduleNextTick(Context context) {
        if (!hasActiveClockWidgets(context)) {
            cancel(context);
            return;
        }
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long nextMinute = ((now / 60000L) + 1L) * 60000L + 150L;
        PendingIntent pi = buildPendingIntent(context);
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pi);
        } catch (Exception ignored) {
            am.set(AlarmManager.RTC, nextMinute, pi);
        }
    }

    public static void cancel(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        am.cancel(buildPendingIntent(context));
    }

    private static PendingIntent buildPendingIntent(Context context) {
        Intent intent = new Intent(context, GlassClockHorizontalWidgetProvider.class);
        intent.setAction(ACTION_GLASS_CLOCK_TICK);
        return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
