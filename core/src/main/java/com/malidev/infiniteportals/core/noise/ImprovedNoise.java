package com.malidev.infiniteportals.core.noise;

import java.util.Random;

/** One octave of gradient noise, seeded and sampled as Minecraft 1.16 did, so the numbers match it exactly. */
public final class ImprovedNoise {
    private static final int[][] GRADIENT = {
        {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
        {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}, {1, 1, 0}, {0, -1, 1}, {-1, 1, 0}, {0, -1, -1}};
    private final byte[] permutation = new byte[256];
    public final double xo, yo, zo;

    public ImprovedNoise(Random random) {
        xo = random.nextDouble() * 256.0;
        yo = random.nextDouble() * 256.0;
        zo = random.nextDouble() * 256.0;
        for (int i = 0; i < 256; i++) permutation[i] = (byte) i;
        for (int i = 0; i < 256; i++) {
            int j = i + random.nextInt(256 - i);
            byte swap = permutation[i];
            permutation[i] = permutation[j];
            permutation[j] = swap;
        }
    }

    public double noise(double x, double y, double z, double yScale, double yMax) {
        double fx = x + xo, fy = y + yo, fz = z + zo;
        int ix = Maths.floor(fx), iy = Maths.floor(fy), iz = Maths.floor(fz);
        double dx = fx - ix, dy = fy - iy, dz = fz - iz;
        double yOffset = yScale != 0.0 ? Maths.floor(Math.min(yMax, dy) / yScale) * yScale : 0.0;
        return sample(ix, iy, iz, dx, dy - yOffset, dz, Maths.smoothstep(dx), Maths.smoothstep(dy), Maths.smoothstep(dz));
    }

    private int p(int i) { return permutation[i & 0xFF] & 0xFF; }

    private static double grad(int hash, double x, double y, double z) {
        int[] g = GRADIENT[hash & 15];
        return g[0] * x + g[1] * y + g[2] * z;
    }

    private double sample(int x, int y, int z, double dx, double dy, double dz, double sx, double sy, double sz) {
        int a = p(x) + y, aa = p(a) + z, ab = p(a + 1) + z;
        int b = p(x + 1) + y, ba = p(b) + z, bb = p(b + 1) + z;
        return Maths.lerp3(sx, sy, sz,
            grad(p(aa), dx, dy, dz), grad(p(ba), dx - 1.0, dy, dz),
            grad(p(ab), dx, dy - 1.0, dz), grad(p(bb), dx - 1.0, dy - 1.0, dz),
            grad(p(aa + 1), dx, dy, dz - 1.0), grad(p(ba + 1), dx - 1.0, dy, dz - 1.0),
            grad(p(ab + 1), dx, dy - 1.0, dz - 1.0), grad(p(bb + 1), dx - 1.0, dy - 1.0, dz - 1.0));
    }
}
