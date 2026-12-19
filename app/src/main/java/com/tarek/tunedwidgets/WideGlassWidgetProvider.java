package com.tarek.tunedwidgets;

public class WideGlassWidgetProvider extends TunedMusicWidgetProvider {
    @Override
    protected int getStyle() {
        return AppPrefs.STYLE_WIDE_GLASS;
    }
}
