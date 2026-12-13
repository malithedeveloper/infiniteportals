package com.malidev.infiniteportals.core.special;

import com.malidev.infiniteportals.core.gen.terrain.Mth;
import com.malidev.infiniteportals.core.noise.Maths;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * The twelve ores the snapshot added to its busy biome: blocks of coal, iron and the like, pistons, dispensers. They
 * are features 8 to 19 of the biome's underground ores step, each OreFeature at 20 heights from 0 to 127. Chunks
 * of the busy biome get them in every dimension with the overworld generator.
 */
final class BusyOres {
    private static final int STEP = 4, FIRST = 8;
    private static final int[] STATES = {
        States.of("minecraft:coal_block"), States.of("minecraft:iron_block"), States.of("minecraft:gold_block"),
        States.of("minecraft:redstone_block"), States.of("minecraft:diamond_block"), States.of("minecraft:lapis_block"),
        States.of("minecraft:piston"), States.of("minecraft:sticky_piston"), States.of("minecraft:dispenser"),
        States.of("minecraft:dropper"), States.of("minecraft:observer"), States.of("minecraft:hopper")};
    private static final int[] SIZES = {17, 9, 9, 8, 8, 7, 17, 9, 9, 8, 8, 7};
    private static final int STONE = States.of("minecraft:stone"), GRANITE = States.of("minecraft:granite"),
        DIORITE = States.of("minecraft:diorite"), ANDESITE = States.of("minecraft:andesite");

    private BusyOres() {}

    static void place(SpecialDimension.Overworld dimension, int chunkX, int chunkZ, Region region) {
        int x0 = chunkX * 16, z0 = chunkZ * 16;
        if (!"minecraft:busy".equals(dimension.biome(x0 + 8, 8, z0 + 8).name)) return;
        long decoration = Region.decorationSeed(dimension.seed, x0, z0);
        Map<Long, int[]> heights = new HashMap<Long, int[]>();
        for (int n = 0; n < STATES.length; n++) {
            Random random = Region.featureRandom(decoration, FIRST + n, STEP);
            for (int c = 0; c < 20; c++) {
                int x = random.nextInt(16) + x0;
                int z = random.nextInt(16) + z0;
                int y = random.nextInt(128);
                place(dimension, region, heights, random, x, y, z, STATES[n], SIZES[n]);
            }
        }
    }

    /** OreFeature.place: only where some column of the vein's box reaches up to its bottom before decoration. */
    private static void place(SpecialDimension.Overworld dimension, Region region, Map<Long, int[]> heights, Random random, int x, int y, int z, int state, int size) {
        float f = random.nextFloat() * 3.1415927F;
        float g = size / 8.0F;
        int i = ceil((size / 16.0F * 2.0F + 1.0F) / 2.0F);
        double d = x + Mth.sin(f) * g;
        double e = x - Mth.sin(f) * g;
        double h = z + Mth.cos(f) * g;
        double j = z - Mth.cos(f) * g;
        double l = y + random.nextInt(3) - 2;
        double m = y + random.nextInt(3) - 2;
        int n = x - ceil(g) - i;
        int o = y - 2 - i;
        int p = z - ceil(g) - i;
        int q = 2 * (ceil(g) + i);
        int r = 2 * (2 + i);
        for (int s = n; s <= n + q; s++) {
            for (int t = p; t <= p + q; t++) {
                if (o <= oceanFloor(dimension, heights, s, t)) {
                    doPlace(region, random, state, size, d, e, h, j, l, m, n, o, p, q, r);
                    return;
                }
            }
        }
    }

    private static int oceanFloor(SpecialDimension.Overworld dimension, Map<Long, int[]> heights, int x, int z) {
        long key = (long) (x >> 4) << 32 | (z >> 4) & 0xFFFFFFFFL;
        int[] h = heights.get(key);
        if (h == null) heights.put(key, h = dimension.terrain().heights(x >> 4, z >> 4));
        return h[256 + (z & 15) * 16 + (x & 15)];
    }

    private static void doPlace(Region region, Random random, int state, int size, double d, double e, double f, double g, double h, double i,
                                int j, int k, int l, int m, int n) {
        BitSet bitSet = new BitSet(m * n * m);
        double[] ds = new double[size * 4];
        for (int p = 0; p < size; p++) {
            float q = (float) p / size;
            double r = Maths.lerp(q, d, e);
            double s = Maths.lerp(q, h, i);
            double t = Maths.lerp(q, f, g);
            double u = random.nextDouble() * size / 16.0;
            double v = ((Mth.sin(3.1415927F * q) + 1.0F) * u + 1.0) / 2.0;
            ds[p * 4] = r;
            ds[p * 4 + 1] = s;
            ds[p * 4 + 2] = t;
            ds[p * 4 + 3] = v;
        }
        for (int w = 0; w < size - 1; w++) {
            if (ds[w * 4 + 3] <= 0.0) continue;
            for (int x = w + 1; x < size; x++) {
                if (ds[x * 4 + 3] <= 0.0) continue;
                double y = ds[w * 4] - ds[x * 4];
                double z = ds[w * 4 + 1] - ds[x * 4 + 1];
                double aa = ds[w * 4 + 2] - ds[x * 4 + 2];
                double ab = ds[w * 4 + 3] - ds[x * 4 + 3];
                if (ab * ab > y * y + z * z + aa * aa) {
                    if (ab > 0.0) ds[x * 4 + 3] = -1.0;
                    else ds[w * 4 + 3] = -1.0;
                }
            }
        }
        for (int ac = 0; ac < size; ac++) {
            double ad = ds[ac * 4 + 3];
            if (ad < 0.0) continue;
            double ae = ds[ac * 4], af = ds[ac * 4 + 1], ag = ds[ac * 4 + 2];
            int ah = Math.max(Maths.floor(ae - ad), j);
            int ai = Math.max(Maths.floor(af - ad), k);
            int aj = Math.max(Maths.floor(ag - ad), l);
            int ak = Math.max(Maths.floor(ae + ad), ah);
            int al = Math.max(Maths.floor(af + ad), ai);
            int am = Math.max(Maths.floor(ag + ad), aj);
            for (int an = ah; an <= ak; an++) {
                double ao = (an + 0.5 - ae) / ad;
                if (ao * ao >= 1.0) continue;
                for (int ap = ai; ap <= al; ap++) {
                    double aq = (ap + 0.5 - af) / ad;
                    if (ao * ao + aq * aq >= 1.0) continue;
                    for (int ar = aj; ar <= am; ar++) {
                        double as = (ar + 0.5 - ag) / ad;
                        if (ao * ao + aq * aq + as * as >= 1.0) continue;
                        int at = an - j + (ap - k) * m + (ar - l) * m * n;
                        if (bitSet.get(at)) continue;
                        bitSet.set(at);
                        int old = region.get(an, ap, ar);
                        if (old == STONE || old == GRANITE || old == DIORITE || old == ANDESITE) region.set(an, ap, ar, state);
                    }
                }
            }
        }
    }

    /** Mth.ceil for a float. */
    static int ceil(float f) {
        int i = (int) f;
        return f > i ? i + 1 : i;
    }
}
