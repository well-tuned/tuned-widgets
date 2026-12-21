package com.tarek.tunedwidgets;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import java.io.ByteArrayOutputStream;
import java.util.Calendar;

/** Shape protocol: an analytic round rect, or an alpha mask in local widget coordinates. */
final class GlassShape {
    private GlassShape() {}

    static int mask(Intent scene, int style, Bitmap bitmap) {
        int key = -(style + 1);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, bytes);
        scene.putExtra("mask" + key, bytes.toByteArray());
        return key;
    }

    static int encode(Context context, Intent scene, int style, int[] bounds) {
        boolean vertical = style == TunedGlassWidgets.CLOCK_GLASS_VERTICAL;
        if (vertical || style == TunedGlassWidgets.CLOCK_GLASS_HORIZONTAL) {
            int w = bounds[2] - bounds[0], h = bounds[3] - bounds[1];
            float scale = Math.min(1f, 720f / Math.max(w, h));
            String[] lines = TunedGlassWidgets.getClockLines(context, Calendar.getInstance(), vertical);
            Bitmap digits = ArtworkProcessor.clockGlyphs(Math.max(1, Math.round(w * scale)),
                    Math.max(1, Math.round(h * scale)), lines,
                    vertical ? AppPrefs.getVClockFont(context) : AppPrefs.VCLOCK_FONT_SANS_BLACK,
                    vertical ? AppPrefs.getVClockStyle(context) : AppPrefs.VCLOCK_STYLE_GLASS,
                    vertical ? AppPrefs.getVClockSize(context) : AppPrefs.getHClockSize(context),
                    vertical ? AppPrefs.getVClockGap(context) : AppPrefs.getHClockSpacing(context)).mask;
            int key = mask(scene, style, digits);
            digits.recycle();
            return key;
        }
        return style == AppPrefs.STYLE_MINIMAL_PILL || style == AppPrefs.STYLE_TIME_PILL
                || style == AppPrefs.STYLE_CALENDAR_WEEK || style == TunedMusicWidgetProvider.STYLE_VINYL_COMPACT ? 50 : 21;
    }
}
