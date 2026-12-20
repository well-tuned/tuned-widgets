package com.tarek.tunedwidgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Shared renderer & updater for all Liquid Glass Time and Calendar widgets.
 */
public final class TunedGlassWidgets {

    public static final String ACTION_OPEN_CLOCK = "com.tarek.tunedwidgets.ACTION_OPEN_CLOCK";
    public static final String ACTION_OPEN_CALENDAR = "com.tarek.tunedwidgets.ACTION_OPEN_CALENDAR";

    private TunedGlassWidgets() {
    }

    public static void refreshAllTimeAndCalendarWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        updateProvider(context, manager, DigitalClockWidgetProvider.class, AppPrefs.STYLE_DIGITAL_CLOCK);
        updateProvider(context, manager, AnalogClockWidgetProvider.class, AppPrefs.STYLE_ANALOG_CLOCK);
        updateProvider(context, manager, TimePillWidgetProvider.class, AppPrefs.STYLE_TIME_PILL);
        updateProvider(context, manager, CalendarTodayWidgetProvider.class, AppPrefs.STYLE_CALENDAR_TODAY);
        updateProvider(context, manager, CalendarMonthWidgetProvider.class, AppPrefs.STYLE_CALENDAR_MONTH);
        updateProvider(context, manager, CalendarWeekWidgetProvider.class, AppPrefs.STYLE_CALENDAR_WEEK);
    }

    private static void updateProvider(Context context, AppWidgetManager manager, Class<?> cls, int style) {
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, cls));
        if (ids == null || ids.length == 0) {
            return;
        }
        for (int id : ids) {
            updateWidget(context, manager, id, style, cls);
        }
    }

    public static void updateWidget(
            Context context,
            AppWidgetManager manager,
            int appWidgetId,
            int style,
            Class<?> providerClass
    ) {
        MediaState.ensureBitmaps(context);
        int accent = MediaState.accentColor;
        Calendar now = Calendar.getInstance();

        RemoteViews views;
        switch (style) {
            case AppPrefs.STYLE_DIGITAL_CLOCK: {
                views = new RemoteViews(context.getPackageName(), R.layout.widget_digital_clock);
                Bitmap bg = MediaState.buildWidgetGlassBackground(context, style, 640, 220, 48f);
                views.setImageViewBitmap(R.id.tuned_blurred_bg, bg);
                views.setTextColor(R.id.clock_time, accent);
                views.setTextViewText(R.id.clock_zone, getShortTimeZoneLabel());
                views.setOnClickPendingIntent(
                        R.id.tuned_widget_root,
                        createOpenIntent(context, providerClass, ACTION_OPEN_CLOCK, appWidgetId, 21)
                );
                break;
            }
            case AppPrefs.STYLE_ANALOG_CLOCK: {
                views = new RemoteViews(context.getPackageName(), R.layout.widget_analog_clock);
                Bitmap bg = MediaState.buildWidgetGlassBackground(context, style, 320, 320, 68f);
                views.setImageViewBitmap(R.id.tuned_blurred_bg, bg);
                views.setImageViewBitmap(R.id.analog_dial_face, MediaState.analogDialBitmap);
                views.setOnClickPendingIntent(
                        R.id.tuned_widget_root,
                        createOpenIntent(context, providerClass, ACTION_OPEN_CLOCK, appWidgetId, 22)
                );
                break;
            }
            case AppPrefs.STYLE_TIME_PILL: {
                views = new RemoteViews(context.getPackageName(), R.layout.widget_time_pill);
                Bitmap bg = MediaState.buildWidgetGlassBackground(context, style, 640, 150, 75f);
                views.setImageViewBitmap(R.id.tuned_blurred_bg, bg);
                views.setTextColor(R.id.clock_time, accent);
                views.setTextViewText(R.id.clock_zone, getShortTimeZoneLabel());
                views.setOnClickPendingIntent(
                        R.id.tuned_widget_root,
                        createOpenIntent(context, providerClass, ACTION_OPEN_CLOCK, appWidgetId, 23)
                );
                break;
            }
            case AppPrefs.STYLE_CALENDAR_TODAY: {
                views = new RemoteViews(context.getPackageName(), R.layout.widget_calendar_today);
                Bitmap bg = MediaState.buildWidgetGlassBackground(context, style, 320, 320, 68f);
                views.setImageViewBitmap(R.id.tuned_blurred_bg, bg);
                views.setTextViewText(R.id.cal_weekday, getWeekdayFullUpper(now));
                views.setTextViewText(R.id.cal_day_number, String.valueOf(now.get(Calendar.DAY_OF_MONTH)));
                views.setTextColor(R.id.cal_day_number, accent);
                views.setTextViewText(R.id.cal_month_year, getMonthYearLabel(now));
                views.setTextViewText(R.id.cal_meta, getWeekMetaLabel(now));
                views.setOnClickPendingIntent(
                        R.id.tuned_widget_root,
                        createOpenIntent(context, providerClass, ACTION_OPEN_CALENDAR, appWidgetId, 24)
                );
                break;
            }
            case AppPrefs.STYLE_CALENDAR_MONTH: {
                views = new RemoteViews(context.getPackageName(), R.layout.widget_calendar_month);
                Bitmap bg = MediaState.buildWidgetGlassBackground(context, style, 640, 260, 48f);
                views.setImageViewBitmap(R.id.tuned_blurred_bg, bg);
                views.setTextViewText(R.id.cal_month_title, getMonthUpper(now));
                views.setTextViewText(R.id.cal_day_number, String.valueOf(now.get(Calendar.DAY_OF_MONTH)));
                views.setTextColor(R.id.cal_day_number, accent);
                views.setTextViewText(R.id.cal_weekday, getWeekdayFull(now));
                views.setTextViewText(R.id.cal_meta, getYearAndWeekLabel(now));
                views.setImageViewBitmap(R.id.cal_month_grid_img, ArtworkProcessor.createCalendarMonthGridBitmap(460, 260, accent));
                views.setOnClickPendingIntent(
                        R.id.tuned_widget_root,
                        createOpenIntent(context, providerClass, ACTION_OPEN_CALENDAR, appWidgetId, 25)
                );
                break;
            }
            case AppPrefs.STYLE_CALENDAR_WEEK: {
                views = new RemoteViews(context.getPackageName(), R.layout.widget_calendar_week);
                Bitmap bg = MediaState.buildWidgetGlassBackground(context, style, 640, 150, 75f);
                views.setImageViewBitmap(R.id.tuned_blurred_bg, bg);
                views.setImageViewBitmap(R.id.cal_week_strip_img, ArtworkProcessor.createCalendarWeekStripBitmap(620, 140, accent));
                views.setOnClickPendingIntent(
                        R.id.tuned_widget_root,
                        createOpenIntent(context, providerClass, ACTION_OPEN_CALENDAR, appWidgetId, 26)
                );
                break;
            }
            default:
                return;
        }

        manager.updateAppWidget(appWidgetId, views);
    }

    public static void handleAction(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        String action = intent.getAction();
        if (ACTION_OPEN_CLOCK.equals(action)) {
            openClockApp(context);
        } else if (ACTION_OPEN_CALENDAR.equals(action)) {
            openCalendarApp(context);
        } else if (Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            MediaState.forceRebuild(context);
            refreshAllTimeAndCalendarWidgets(context);
            MainActivity.notifyStateChanged();
        }
    }

    public static void openClockApp(Context context) {
        try {
            Intent alarm = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
            alarm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(alarm);
        } catch (Exception ignored) {
        }
    }

    public static void openCalendarApp(Context context) {
        try {
            Intent cal = new Intent(Intent.ACTION_VIEW);
            cal.setData(CalendarContract.CONTENT_URI.buildUpon()
                    .appendPath("time")
                    .appendPath(String.valueOf(System.currentTimeMillis()))
                    .build());
            cal.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(cal);
        } catch (Exception ignored) {
        }
    }

    private static PendingIntent createOpenIntent(
            Context context,
            Class<?> providerClass,
            String action,
            int appWidgetId,
            int reqCode
    ) {
        Intent intent = new Intent(context, providerClass);
        intent.setAction(action);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        return PendingIntent.getBroadcast(
                context,
                appWidgetId * 100 + reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    public static String getShortTimeZoneLabel() {
        TimeZone tz = TimeZone.getDefault();
        int offsetMs = tz.getOffset(System.currentTimeMillis());
        int hours = offsetMs / 3600000;
        int mins = Math.abs((offsetMs / 60000) % 60);
        if (mins == 0) {
            return String.format(Locale.US, "GMT%+d", hours);
        }
        return String.format(Locale.US, "GMT%+d:%02d", hours, mins);
    }

    public static String getWeekdayFullUpper(Calendar cal) {
        String name = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.getDefault());
        return name == null ? "" : name.toUpperCase(Locale.getDefault());
    }

    public static String getWeekdayFull(Calendar cal) {
        String name = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.getDefault());
        return name == null ? "" : name;
    }

    public static String getMonthUpper(Calendar cal) {
        String name = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault());
        return name == null ? "" : name.toUpperCase(Locale.getDefault());
    }

    public static String getMonthYearLabel(Calendar cal) {
        String name = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault());
        return (name == null ? "" : name) + " " + cal.get(Calendar.YEAR);
    }

    public static String getWeekMetaLabel(Calendar cal) {
        return "WK " + cal.get(Calendar.WEEK_OF_YEAR);
    }

    public static String getYearAndWeekLabel(Calendar cal) {
        return cal.get(Calendar.YEAR) + " · Week " + cal.get(Calendar.WEEK_OF_YEAR);
    }
}
