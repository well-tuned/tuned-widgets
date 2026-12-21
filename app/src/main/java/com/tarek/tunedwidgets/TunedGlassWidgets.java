package com.tarek.tunedwidgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.text.format.DateFormat;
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

    static final int YEAR = 9;
    static final int MONTH_PROGRESS = 10;
    static final int WORLD = 11;
    static final int CALENDAR_SQUARE = 12;
    static final int CLOCK_GLASS_HORIZONTAL = 13;
    static final int CLOCK_GLASS_VERTICAL = 14;

    private TunedGlassWidgets() {
    }

    public static void refreshAllTimeAndCalendarWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        updateProvider(context, manager, YearWidgetProvider.class, YEAR);
        updateProvider(context, manager, MonthProgressWidgetProvider.class, MONTH_PROGRESS);
        updateProvider(context, manager, WorldWidgetProvider.class, WORLD);
        updateProvider(context, manager, DigitalClockWidgetProvider.class, AppPrefs.STYLE_DIGITAL_CLOCK);
        updateProvider(context, manager, AnalogClockWidgetProvider.class, AppPrefs.STYLE_ANALOG_CLOCK);
        updateProvider(context, manager, TimePillWidgetProvider.class, AppPrefs.STYLE_TIME_PILL);
        updateProvider(context, manager, GlassClockHorizontalWidgetProvider.class, CLOCK_GLASS_HORIZONTAL);
        updateProvider(context, manager, GlassClockVerticalWidgetProvider.class, CLOCK_GLASS_VERTICAL);
        updateProvider(context, manager, CalendarTodayWidgetProvider.class, AppPrefs.STYLE_CALENDAR_TODAY);
        updateProvider(context, manager, CalendarMonthWidgetProvider.class, AppPrefs.STYLE_CALENDAR_MONTH);
        updateProvider(context, manager, CalendarSquareWidgetProvider.class, CALENDAR_SQUARE);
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
            case WORLD:
            case YEAR:
            case MONTH_PROGRESS: {
                views = new RemoteViews(context.getPackageName(), style == WORLD ? R.layout.widget_world : R.layout.widget_progress);
                views.setImageViewBitmap(R.id.tuned_blurred_bg,
                        MediaState.buildWidgetGlassBackground(context, style, 320, 320, 68f));
                views.setTextViewText(R.id.detail_0, periodTitle(style, now));
                if (style != WORLD) {
                    int percent = progress(style, now);
                    views.setTextViewText(R.id.detail_1, percent + "%");
                    views.setProgressBar(R.id.period_bar, 100, percent, false);
                }
                views.setTextViewText(R.id.detail_2, subtitle(style, now));
                views.setOnClickPendingIntent(R.id.tuned_widget_root, createOpenIntent(context, providerClass,
                        style == WORLD ? ACTION_OPEN_CLOCK : ACTION_OPEN_CALENDAR, appWidgetId, 30 + style));
                break;
            }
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
            case CALENDAR_SQUARE: {
                views = new RemoteViews(context.getPackageName(), R.layout.widget_calendar_square);
                Bitmap bg = MediaState.buildWidgetGlassBackground(context, style, 320, 320, 68f);
                views.setImageViewBitmap(R.id.tuned_blurred_bg, bg);
                views.setTextViewText(R.id.cal_sq_month, getMonthUpper(now));
                views.setTextViewText(R.id.cal_sq_year, String.valueOf(now.get(Calendar.YEAR)));
                views.setImageViewBitmap(
                        R.id.cal_sq_grid_img,
                        ArtworkProcessor.createCalendarMonthGridBitmap(320, 260, accent, Calendar.SATURDAY, true)
                );
                views.setOnClickPendingIntent(
                        R.id.tuned_widget_root,
                        createOpenIntent(context, providerClass, ACTION_OPEN_CALENDAR, appWidgetId, 27)
                );
                break;
            }
            case CLOCK_GLASS_HORIZONTAL: {
                views = new RemoteViews(context.getPackageName(), R.layout.widget_glass_clock_horizontal);
                String[] lines = getClockLines(context, now, false);
                Bitmap digits = SwipeGlass.draws(style) ? null
                        : MediaState.buildGlassClockBitmap(context, style, 640, 240, lines);
                views.setImageViewBitmap(R.id.tuned_blurred_bg, null);
                views.setImageViewBitmap(R.id.clock_digits_img, digits);
                views.setInt(R.id.clock_digits_img, "setImageAlpha", Math.round(AppPrefs.getHClockOpacity(context) * 2.55f));
                views.setOnClickPendingIntent(
                        R.id.tuned_widget_root,
                        createOpenIntent(context, providerClass, ACTION_OPEN_CLOCK, appWidgetId, 28)
                );
                break;
            }
            case CLOCK_GLASS_VERTICAL: {
                views = new RemoteViews(context.getPackageName(), R.layout.widget_glass_clock_vertical);
                String[] lines = getClockLines(context, now, true);
                android.os.Bundle opts = manager.getAppWidgetOptions(appWidgetId);
                int wDp = opts != null ? Math.max(96, opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160)) : 160;
                int hDp = opts != null ? Math.max(96, opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 180)) : 180;
                int outW = 480;
                int outH = Math.max(320, Math.min(760, Math.round(outW * ((float) hDp / (float) wDp))));
                Bitmap digits = SwipeGlass.draws(style) ? null
                        : MediaState.buildGlassClockBitmap(context, style, outW, outH, lines);
                views.setImageViewBitmap(R.id.tuned_blurred_bg, null);
                views.setImageViewBitmap(R.id.clock_digits_img, digits);
                views.setInt(R.id.clock_digits_img, "setImageAlpha", Math.round(AppPrefs.getVClockOpacity(context) * 2.55f));
                views.setOnClickPendingIntent(
                        R.id.tuned_widget_root,
                        createOpenIntent(context, providerClass, ACTION_OPEN_CLOCK, appWidgetId, 29)
                );
                break;
            }
            default:
                return;
        }

        views.setContentDescription(R.id.tuned_blurred_bg, "Tuned Glass " + style);
        manager.updateAppWidget(appWidgetId, views);
        SwipeGlass.track(appWidgetId, style);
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

    public static String[] getClockLines(Context context, Calendar now, boolean vertical) {
        boolean is24Hour = DateFormat.is24HourFormat(context);
        int hour = is24Hour ? now.get(Calendar.HOUR_OF_DAY) : now.get(Calendar.HOUR);
        if (!is24Hour && hour == 0) {
            hour = 12;
        }
        int minute = now.get(Calendar.MINUTE);
        String hourStr = is24Hour
                ? String.format(Locale.US, "%02d", hour)
                : String.valueOf(hour);
        String minStr = String.format(Locale.US, "%02d", minute);
        if (vertical) {
            return new String[]{String.format(Locale.US, "%02d", hour), minStr};
        }
        return new String[]{hourStr + ":" + minStr};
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

    private static int period(int style) {
        return style == YEAR ? Calendar.DAY_OF_YEAR : Calendar.DAY_OF_MONTH;
    }

    private static int progress(int style, Calendar now) {
        int field = period(style);
        return 100 * (now.get(field) - 1) / now.getActualMaximum(field);
    }

    private static String periodTitle(int style, Calendar now) {
        if (style == WORLD) return "LONDON";
        return style == YEAR ? String.valueOf(now.get(Calendar.YEAR)) : getMonthUpper(now);
    }

    private static String subtitle(int style, Calendar now) {
        if (style == WORLD) return "NEW YORK";
        int field = period(style);
        return (now.getActualMaximum(field) - now.get(field) + 1) + " days left";
    }

    static void bindPreview(android.view.View root, int style, Calendar now) {
        ((android.widget.ImageView) root.findViewById(R.id.tuned_blurred_bg)).setImageBitmap(MediaState.squareGlassBgBitmap);
        ((android.widget.TextView) root.findViewById(R.id.detail_0)).setText(periodTitle(style, now));
        ((android.widget.TextView) root.findViewById(R.id.detail_2)).setText(subtitle(style, now));
        if (style != WORLD) {
            int percent = progress(style, now);
            ((android.widget.TextView) root.findViewById(R.id.detail_1)).setText(percent + "%");
            ((android.widget.ProgressBar) root.findViewById(R.id.period_bar)).setProgress(percent);
        }
    }
}
