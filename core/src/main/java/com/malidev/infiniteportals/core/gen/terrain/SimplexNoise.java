package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.noise.Maths;
import java.util.Random;

/** Two dimensional simplex noise as the snapshot seeded and sampled it. */
final class SimplexNoise {
    private static final int[][] GRADIENT = {
        {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
        {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}, {1, 1, 0}, {0, -1, 1}, {-1, 1, 0}, {0, -1, -1}};
    private static final double SQRT_3 = Math.sqrt(3.0);
    private static final double F2 = 0.5 * (SQRT_3 - 1.0);
    private static final double G2 = (3.0 - SQRT_3) / 6.0;
    private final int[] p = new int[512];
    final double xo, yo, zo;

    SimplexNoise(Random random) {
        xo = random.nextDouble() * 256.0;
        yo = random.nextDouble() * 256.0;
        zo = random.nextDouble() * 256.0;
        for (int i = 0; i < 256; i++) p[i] = i;
        for (int j = 0; j < 256; j++) {
            int k = random.nextInt(256 - j);
            int l = p[j];
            p[j] = p[k + j];
            p[k + j] = l;
        }
    }

    private int p(int i) { return p[i & 0xFF]; }

    private static double corner(int i, double x, double y, double z, double g) {
        double h = g - x * x - y * y - z * z;
        if (h < 0.0) return 0.0;
        h *= h;
        int[] d = GRADIENT[i];
        return h * h * (d[0] * x + d[1] * y + d[2] * z);
    }

    double getValue(double d, double e) {
        double f = (d + e) * F2;
        int i = Maths.floor(d + f);
        int j = Maths.floor(e + f);
        double g = (i + j) * G2;
        double h = i - g;
        double k = j - g;
        double l = d - h;
        double m = e - k;
        int n, o;
        if (l > m) {
            n = 1;
            o = 0;
        } else {
            n = 0;
            o = 1;
        }
        double r = l - n + G2;
        double s = m - o + G2;
        double t = l - 1.0 + 2.0 * G2;
        double u = m - 1.0 + 2.0 * G2;
        int v = i & 0xFF;
        int w = j & 0xFF;
        int x = p(v + p(w)) % 12;
        int y = p(v + n + p(w + o)) % 12;
        int z = p(v + 1 + p(w + 1)) % 12;
        return 70.0 * (corner(x, l, m, 0.0, 0.5) + corner(y, r, s, 0.0, 0.5) + corner(z, t, u, 0.0, 0.5));
    }

    double getValue(double d, double e, double f) {
        double h = (d + e + f) * 0.3333333333333333;
        int i = Maths.floor(d + h);
        int j = Maths.floor(e + h);
        int k = Maths.floor(f + h);
        double m = (i + j + k) * 0.16666666666666666;
        double q = d - (i - m);
        double r = e - (j - m);
        double s = f - (k - m);
        int t, u, v, w, x, y;
        if (q >= r) {
            if (r >= s) {
                t = 1; u = 0; v = 0; w = 1; x = 1; y = 0;
            } else if (q >= s) {
                t = 1; u = 0; v = 0; w = 1; x = 0; y = 1;
            } else {
                t = 0; u = 0; v = 1; w = 1; x = 0; y = 1;
            }
        } else if (r < s) {
            t = 0; u = 0; v = 1; w = 0; x = 1; y = 1;
        } else if (q < s) {
            t = 0; u = 1; v = 0; w = 0; x = 1; y = 1;
        } else {
            t = 0; u = 1; v = 0; w = 1; x = 1; y = 0;
        }
        int bm = i & 0xFF, bn = j & 0xFF, bo = k & 0xFF;
        int bp = p(bm + p(bn + p(bo))) % 12;
        int bq = p(bm + t + p(bn + u + p(bo + v))) % 12;
        int br = p(bm + w + p(bn + x + p(bo + y))) % 12;
        int bs = p(bm + 1 + p(bn + 1 + p(bo + 1))) % 12;
        return 32.0 * (corner(bp, q, r, s, 0.6)
            + corner(bq, q - t + 0.16666666666666666, r - u + 0.16666666666666666, s - v + 0.16666666666666666, 0.6)
            + corner(br, q - w + 0.3333333333333333, r - x + 0.3333333333333333, s - y + 0.3333333333333333, 0.6)
            + corner(bs, q - 1.0 + 0.5, r - 1.0 + 0.5, s - 1.0 + 0.5, 0.6));
    }
}
