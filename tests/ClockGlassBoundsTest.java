package com.tarek.tunedwidgets;

import java.util.Arrays;

public final class ClockGlassBoundsTest {
    private static void expect(int[] actual, int... expected) {
        if (!Arrays.equals(actual, expected)) {
            throw new AssertionError(Arrays.toString(actual) + " != " + Arrays.toString(expected));
        }
    }
    public static void main(String[] args) {
        expect(ClockGlassBounds.fitCenter(new int[]{100,200,500,400}, 640,240),100,225,500,375);
        expect(ClockGlassBounds.fitCenter(new int[]{100,200,500,400}, 480,480),200,200,400,400);
        expect(ClockGlassBounds.fitCenter(new int[]{100,200,500,400}, 400,200),100,200,500,400);
        if (ClockGlassBounds.fitCenter(null, 480, 480) != null ||
                ClockGlassBounds.fitCenter(new int[]{50,50,40,100},640,240) != null) {
            throw new AssertionError("Invalid bounds must use the fallback crop");
        }
        System.out.println("Clock fitCenter alignment: PASS");
    }
}
