package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.noise.Maths;
import java.util.Random;

/** Octaves of {@link SimplexNoise}, built and summed as the snapshot did. */
public final class PerlinSimplexNoise {
    private final SimplexNoise[] levels;
    private final double inputFactor, valueFactor;

    /** All octaves from {@code first} to {@code last}; octaves above 0 come from a second random seeded by 3D noise. */
    public PerlinSimplexNoise(Random random, int first, int last) {
        int low = -first, high = last, count = low + high + 1;
        if (count < 1) throw new IllegalArgumentException("Total number of octaves needs to be >= 1");
        SimplexNoise zero = new SimplexNoise(random);
        levels = new SimplexNoise[count];
        if (high >= 0 && high < count && first <= 0 && last >= 0) levels[high] = zero;
        for (int m = high + 1; m < count; m++) {
            if (m >= 0 && high - m >= first && high - m <= last) levels[m] = new SimplexNoise(random);
            else Maths.skip(random, 262);
        }
        if (high > 0) {
            Random fine = new Random((long) (zero.getValue(zero.xo, zero.yo, zero.zo) * 9.223372036854776E18));
            for (int o = high - 1; o >= 0; o--) {
                if (o < count && high - o >= first && high - o <= last) levels[o] = new SimplexNoise(fine);
                else Maths.skip(fine, 262);
            }
        }
        inputFactor = Math.pow(2.0, high);
        valueFactor = 1.0 / (Math.pow(2.0, count) - 1.0);
    }

    public double getValue(double x, double z, boolean offset) {
        double sum = 0.0, input = inputFactor, value = valueFactor;
        for (SimplexNoise level : levels) {
            if (level != null) sum += level.getValue(x * input + (offset ? level.xo : 0.0), z * input + (offset ? level.yo : 0.0)) * value;
            input /= 2.0;
            value *= 2.0;
        }
        return sum;
    }
}
