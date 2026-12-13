package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.noise.Maths;

/** The snapshot's table sine and cosine, which carvers steer with, and its clamped interpolation. */
public final class Mth {
    private static final float[] SIN = new float[65536];

    static {
        for (int i = 0; i < SIN.length; i++) SIN[i] = (float) Math.sin(i * 3.141592653589793 * 2.0 / 65536.0);
    }

    private Mth() {}

    public static float sin(float f) { return SIN[(int) (f * 10430.378F) & 65535]; }

    public static float cos(float f) { return SIN[(int) (f * 10430.378F + 16384.0F) & 65535]; }

    static double clampedLerp(double start, double end, double delta) {
        if (delta < 0.0) return start;
        return delta > 1.0 ? end : Maths.lerp(delta, start, end);
    }
}
