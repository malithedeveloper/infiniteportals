package com.malidev.infiniteportals.core.noise;

import java.util.Random;
import java.util.SortedSet;
import java.util.TreeSet;

/** Octaves of {@link ImprovedNoise}, built and summed as Minecraft 1.16 did. Octave numbers run from coarse (negative) to fine. */
public final class PerlinNoise {
    private final ImprovedNoise[] levels;
    private final double inputFactor, valueFactor;

    /** All octaves from {@code first} to {@code last}, both included. */
    public PerlinNoise(Random random, int first, int last) {
        this(random, range(first, last));
    }

    public PerlinNoise(Random random, SortedSet<Integer> octaves) {
        int low = -octaves.first(), high = octaves.last(), count = low + high + 1;
        if (count < 1) throw new IllegalArgumentException("Total number of octaves needs to be >= 1");
        ImprovedNoise zero = new ImprovedNoise(random);
        levels = new ImprovedNoise[count];
        if (high >= 0 && high < count && octaves.contains(0)) levels[high] = zero;
        for (int m = high + 1; m < count; m++) {
            if (m >= 0 && octaves.contains(high - m)) levels[m] = new ImprovedNoise(random);
            else Maths.skip(random, 262);
        }
        if (high > 0) {
            Random fine = new Random((long) (zero.noise(0.0, 0.0, 0.0, 0.0, 0.0) * 9.223372036854776E18));
            for (int o = high - 1; o >= 0; o--) {
                if (o < count && octaves.contains(high - o)) levels[o] = new ImprovedNoise(fine);
                else Maths.skip(fine, 262);
            }
        }
        inputFactor = Math.pow(2.0, high);
        valueFactor = 1.0 / (Math.pow(2.0, count) - 1.0);
    }

    private static SortedSet<Integer> range(int first, int last) {
        SortedSet<Integer> set = new TreeSet<Integer>();
        for (int i = first; i <= last; i++) set.add(i);
        return set;
    }

    public double getValue(double x, double y, double z) { return getValue(x, y, z, 0.0, 0.0, false); }

    /** The sum with y stepped by {@code yScale} up to {@code yMax}, or with y left at each octave's own origin. */
    public double getValue(double x, double y, double z, double yScale, double yMax, boolean fixedY) {
        double sum = 0.0, input = inputFactor, value = valueFactor;
        for (ImprovedNoise level : levels) {
            if (level != null) sum += level.noise(wrap(x * input), fixedY ? -level.yo : wrap(y * input), wrap(z * input), yScale * input, yMax * input) * value;
            input /= 2.0;
            value *= 2.0;
        }
        return sum;
    }

    /** One octave, 0 being the finest; null where the octave was left out. */
    public ImprovedNoise octave(int index) { return levels[index]; }

    public static double wrap(double d) { return d - Maths.lfloor(d / 3.3554432E7 + 0.5) * 3.3554432E7; }
}
