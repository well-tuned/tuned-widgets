package com.tarek.tunedwidgets;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class SwipePageRegistryTest {
    private static void equal(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError(expected + " != " + actual);
    }
    public static void main(String[] args) {
        Map<Integer,Integer> pages = new HashMap<>();
        SwipePageRegistry.discover(pages, 1, 3, Set.of(0,13));
        SwipePageRegistry.discover(pages, 1, 3, Set.of()); // HyperOS transitional empty page
        equal(Map.of(0,1,13,1), pages);
        SwipePageRegistry.discover(pages, 2, 3, Set.of(17));
        SwipePageRegistry.discover(pages, 2, 3, Set.of());
        equal(Map.of(0,1,13,1,17,2), pages);
        SwipePageRegistry.discover(pages, 3, 3, Set.of(13)); // confirmed new page
        equal(Map.of(0,1,13,3,17,2), pages);
        SwipePageRegistry.discover(pages, 2, 2, Set.of(17)); // actual page count change
        equal(Map.of(0,1,17,2), pages);
        System.out.println("Swipe page discovery regression: PASS");
    }
}
