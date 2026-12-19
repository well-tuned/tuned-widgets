package com.tarek.tunedwidgets;

public class MinimalPillWidgetProvider extends TunedMusicWidgetProvider {
    @Override
    protected int getStyle() {
        return AppPrefs.STYLE_MINIMAL_PILL;
    }
}
