package com.malidev.infiniteportals.core.noise;

import java.util.Random;

/** The rounding and blending helpers of Minecraft 1.16, written so their results match to the last bit. */
public final class Maths {
    private Maths() {}

    public static int floor(double d) {
        int i = (int) d;
        return d < i ? i - 1 : i;
    }

    public static long lfloor(double d) {
        long l = (long) d;
        return d < l ? l - 1L : l;
    }

    public static double frac(double d) { return d - lfloor(d); }

    public static double clamp(double d, double min, double max) { return d < min ? min : d > max ? max : d; }

    public static float lerp(float delta, float start, float end) { return start + delta * (end - start); }

    public static double lerp(double delta, double start, double end) { return start + delta * (end - start); }

    public static double lerp2(double dx, double dy, double x0y0, double x1y0, double x0y1, double x1y1) {
        return lerp(dy, lerp(dx, x0y0, x1y0), lerp(dx, x0y1, x1y1));
    }

    public static double lerp3(double dx, double dy, double dz, double a, double b, double c, double d, double e, double f, double g, double h) {
        return lerp(dz, lerp2(dx, dy, a, b, c, d), lerp2(dx, dy, e, f, g, h));
    }

    public static double smoothstep(double d) { return d * d * d * (d * (d * 6.0 - 15.0) + 10.0); }

    /** Advances a generator by {@code count} draws, as the game's world generation random did to skip an octave. */
    public static void skip(Random random, int count) {
        for (int i = 0; i < count; i++) random.nextBoolean();
    }
}
