package com.tarek.tunedwidgets;

import java.util.Map;
import java.util.Set;

/** Page assignments survive transiently empty launcher accessibility snapshots. */
final class SwipePageRegistry {
    private SwipePageRegistry() {}

    static void discover(Map<Integer, Integer> pages, int page, int count, Set<Integer> visible) {
        if (page < 1 || page > count) return;
        pages.entrySet().removeIf(entry -> entry.getValue() > count);
        for (int style : visible) pages.put(style, page);
    }
}
