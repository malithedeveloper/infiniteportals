package com.malidev.infiniteportals.core.special;

import java.util.Random;

/** The snapshot's ShapeFeature: every block around a centre closer than a radius drawn between two bounds. */
final class Shapes {
    static final int EUCLIDIAN = 0, TAXICAB = 1, CHESSBOARD = 2;

    private Shapes() {}

    /** {@code material} holds one state, or the rainbow the snapshot picked from by |x + y + z|. */
    static void place(Region region, Random random, int x, int y, int z, int metric, float min, float max, int[] material) {
        float f = min + random.nextFloat() * (max - min);
        int i = BusyOres.ceil(f);
        for (int c = z - i; c <= z + i; c++) {
            for (int b = y - i; b <= y + i; b++) {
                for (int a = x - i; a <= x + i; a++) {
                    if (distance(metric, a - x, b - y, c - z) < f) region.set(a, b, c, material[Math.abs(a + b + c) % material.length]);
                }
            }
        }
    }

    /** From the centre to a block, as the snapshot measured it: the euclidian metric goes to the block's middle. */
    private static float distance(int metric, int dx, int dy, int dz) {
        switch (metric) {
            case EUCLIDIAN: {
                double h = dx + 0.5, i = dy + 0.5, j = dz + 0.5;
                return (float) Math.sqrt(h * h + i * i + j * j);
            }
            case TAXICAB: return (int) ((float) Math.abs(dx) + (float) Math.abs(dy) + (float) Math.abs(dz));
            default: return Math.max((float) Math.abs(dx), Math.max((float) Math.abs(dy), (float) Math.abs(dz)));
        }
    }
}
