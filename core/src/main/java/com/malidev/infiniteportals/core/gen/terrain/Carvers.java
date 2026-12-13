package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.noise.Maths;
import java.util.BitSet;
import java.util.Random;

/**
 * The snapshot's five world carvers. One instance carves one chunk for one carving step, so the state a carver kept
 * in its own fields in the snapshot (the canyon's width table) stays with that chunk.
 */
final class Carvers {
    enum Kind { CAVE, NETHER_CAVE, CANYON, UNDERWATER_CANYON, UNDERWATER_CAVE }

    /** A carver of a biome with its chance to start in a chunk. */
    static final class Configured {
        final Kind kind;
        final float probability;

        Configured(Kind kind, float probability) {
            this.kind = kind;
            this.probability = probability;
        }
    }

    /** The states carvers place or look for, and the blocks each kind may carve away. */
    static final class Blocks {
        final int caveAir, lava, water, obsidian, magmaBlock, grassBlock, mycelium, dirt, sand, gravel;
        boolean[] carvable, netherCarvable, canyonUnderwaterCarvable, caveUnderwaterCarvable;

        Blocks(Palette p) {
            caveAir = p.block("minecraft:cave_air");
            lava = p.block("minecraft:lava");
            water = p.block("minecraft:water");
            obsidian = p.block("minecraft:obsidian");
            magmaBlock = p.block("minecraft:magma_block");
            grassBlock = p.block("minecraft:grass_block");
            mycelium = p.block("minecraft:mycelium");
            dirt = p.block("minecraft:dirt");
            sand = p.block("minecraft:sand");
            gravel = p.block("minecraft:gravel");
        }

        /** Once the palette holds every state of the terrain. */
        void freeze(Palette p) {
            String[] common = {
                "minecraft:stone", "minecraft:granite", "minecraft:diorite", "minecraft:andesite", "minecraft:dirt",
                "minecraft:coarse_dirt", "minecraft:podzol", "minecraft:grass_block"};
            String[] terracotta = {
                "minecraft:terracotta", "minecraft:white_terracotta", "minecraft:orange_terracotta", "minecraft:magenta_terracotta",
                "minecraft:light_blue_terracotta", "minecraft:yellow_terracotta", "minecraft:lime_terracotta",
                "minecraft:pink_terracotta", "minecraft:gray_terracotta", "minecraft:light_gray_terracotta",
                "minecraft:cyan_terracotta", "minecraft:purple_terracotta", "minecraft:blue_terracotta",
                "minecraft:brown_terracotta", "minecraft:green_terracotta", "minecraft:red_terracotta",
                "minecraft:black_terracotta", "minecraft:sandstone", "minecraft:red_sandstone", "minecraft:mycelium",
                "minecraft:snow"};
            carvable = p.blocks(join(common, terracotta, new String[] {"minecraft:packed_ice"}));
            netherCarvable = p.blocks(join(common, new String[] {
                "minecraft:netherrack", "minecraft:soul_sand", "minecraft:soul_soil", "minecraft:crimson_nylium",
                "minecraft:warped_nylium", "minecraft:nether_wart_block", "minecraft:warped_wart_block"}));
            String[] underwater = {
                "minecraft:sand", "minecraft:gravel", "minecraft:water", "minecraft:lava", "minecraft:obsidian",
                "minecraft:air", "minecraft:cave_air"};
            canyonUnderwaterCarvable = p.blocks(join(common, terracotta, underwater));
            caveUnderwaterCarvable = p.blocks(join(common, terracotta, underwater, new String[] {"minecraft:packed_ice"}));
        }

        private static String[] join(String[]... lists) {
            int n = 0;
            for (String[] list : lists) n += list.length;
            String[] all = new String[n];
            int i = 0;
            for (String[] list : lists) for (String s : list) all[i++] = s;
            return all;
        }
    }

    private final Terrain terrain;
    private final Palette p;
    private final Blocks b;
    private final Chunk chunk;
    private final BitSet mask;
    private final BiomeSource.Cache biomes;
    private final int seaLevel, chunkX, chunkZ;
    private Kind kind;
    private boolean[] carvable;
    private int genHeight;
    private final float[] rs = new float[1024];

    Carvers(Terrain terrain, Chunk chunk, BitSet mask, BiomeSource.Cache biomes, int seaLevel, int chunkX, int chunkZ) {
        this.terrain = terrain;
        this.p = terrain.palette;
        this.b = terrain.carverBlocks;
        this.chunk = chunk;
        this.mask = mask;
        this.biomes = biomes;
        this.seaLevel = seaLevel;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
    }

    /** {@code WorldCarver.carve} for a carver that starts in chunk {@code j}, {@code k}. */
    void carve(Kind kind, Random random, int j, int k) {
        this.kind = kind;
        switch (kind) {
            case CAVE:
            case CANYON:
                carvable = b.carvable;
                break;
            case NETHER_CAVE:
                carvable = b.netherCarvable;
                break;
            case UNDERWATER_CANYON:
                carvable = b.canyonUnderwaterCarvable;
                break;
            case UNDERWATER_CAVE:
                carvable = b.caveUnderwaterCarvable;
                break;
        }
        genHeight = kind == Kind.NETHER_CAVE ? 128 : 256;
        if (kind == Kind.CANYON || kind == Kind.UNDERWATER_CANYON) carveCanyon(random, j, k);
        else carveCave(random, j, k);
    }

    private void carveCave(Random random, int j, int k) {
        int n = (4 * 2 - 1) * 16;
        int o = random.nextInt(random.nextInt(random.nextInt(kind == Kind.NETHER_CAVE ? 10 : 15) + 1) + 1);
        for (int pp = 0; pp < o; pp++) {
            double d = j * 16 + random.nextInt(16);
            double e = kind == Kind.NETHER_CAVE ? random.nextInt(genHeight) : random.nextInt(random.nextInt(120) + 8);
            double f = k * 16 + random.nextInt(16);
            int q = 1;
            if (random.nextInt(4) == 0) {
                float h = 1.0F + random.nextFloat() * 6.0F;
                double m = 1.5 + Mth.sin(1.5707964F) * h;
                carveSphere(random.nextLong(), d + 1.0, e, f, m, m * 0.5);
                q += random.nextInt(4);
            }
            for (int r = 0; r < q; r++) {
                float s = random.nextFloat() * 6.2831855F;
                float t = (random.nextFloat() - 0.5F) / 4.0F;
                float u = thickness(random);
                int v = n - random.nextInt(n / 4);
                genTunnel(random.nextLong(), d, e, f, u, s, t, 0, v, kind == Kind.NETHER_CAVE ? 5.0 : 1.0);
            }
        }
    }

    private float thickness(Random random) {
        if (kind == Kind.NETHER_CAVE) return (random.nextFloat() * 2.0F + random.nextFloat()) * 2.0F;
        float f = random.nextFloat() * 2.0F + random.nextFloat();
        if (random.nextInt(10) == 0) f *= random.nextFloat() * random.nextFloat() * 3.0F + 1.0F;
        return f;
    }

    private void genTunnel(long l, double d, double e, double f, float g, float h, float m, int n, int o, double pScale) {
        Random random = new Random(l);
        int q = random.nextInt(o / 2) + o / 4;
        boolean bl = random.nextInt(6) == 0;
        float r = 0.0F;
        float s = 0.0F;
        for (int t = n; t < o; t++) {
            double u = 1.5 + Mth.sin(3.1415927F * t / o) * g;
            double v = u * pScale;
            float w = Mth.cos(m);
            d += Mth.cos(h) * w;
            e += Mth.sin(m);
            f += Mth.sin(h) * w;
            m *= bl ? 0.92F : 0.7F;
            m += s * 0.1F;
            h += r * 0.1F;
            s *= 0.9F;
            r *= 0.75F;
            s += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
            r += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
            if (t == q && g > 1.0F) {
                genTunnel(random.nextLong(), d, e, f, random.nextFloat() * 0.5F + 0.5F, h - 1.5707964F, m / 3.0F, t, o, 1.0);
                genTunnel(random.nextLong(), d, e, f, random.nextFloat() * 0.5F + 0.5F, h + 1.5707964F, m / 3.0F, t, o, 1.0);
                return;
            }
            if (random.nextInt(4) != 0) {
                if (!canReach(d, f, t, o, g)) return;
                carveSphere(l, d, e, f, u, v);
            }
        }
    }

    private void carveCanyon(Random random, int j, int k) {
        int n = (4 * 2 - 1) * 16;
        double d = j * 16 + random.nextInt(16);
        double e = random.nextInt(random.nextInt(40) + 8) + 20;
        double f = k * 16 + random.nextInt(16);
        float g = random.nextFloat() * 6.2831855F;
        float h = (random.nextFloat() - 0.5F) * 2.0F / 8.0F;
        float pp = (random.nextFloat() * 2.0F + random.nextFloat()) * 2.0F;
        int q = n - random.nextInt(n / 4);
        genCanyon(random.nextLong(), d, e, f, pp, g, h, 0, q, 3.0);
    }

    private void genCanyon(long l, double d, double e, double f, float g, float h, float m, int n, int o, double pScale) {
        Random random = new Random(l);
        float q = 1.0F;
        for (int r = 0; r < 256; r++) {
            if (r == 0 || random.nextInt(3) == 0) q = 1.0F + random.nextFloat() * random.nextFloat();
            rs[r] = q * q;
        }
        float s = 0.0F;
        float t = 0.0F;
        for (int u = n; u < o; u++) {
            double v = 1.5 + Mth.sin(u * 3.1415927F / o) * g;
            double w = v * pScale;
            v *= random.nextFloat() * 0.25 + 0.75;
            w *= random.nextFloat() * 0.25 + 0.75;
            float x = Mth.cos(m);
            float y = Mth.sin(m);
            d += Mth.cos(h) * x;
            e += y;
            f += Mth.sin(h) * x;
            m *= 0.7F;
            m += t * 0.05F;
            h += s * 0.05F;
            t *= 0.8F;
            s *= 0.5F;
            t += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
            s += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
            if (random.nextInt(4) != 0) {
                if (!canReach(d, f, u, o, g)) return;
                carveSphere(l, d, e, f, v, w);
            }
        }
    }

    private boolean canReach(double d, double e, int k, int l, float f) {
        double g = chunkX * 16 + 8;
        double h = chunkZ * 16 + 8;
        double m = d - g;
        double n = e - h;
        double o = l - k;
        double pp = f + 2.0F + 16.0F;
        return m * m + n * n - o * o <= pp * pp;
    }

    private boolean skip(double d, double e, double f, int i) {
        if (kind == Kind.CANYON || kind == Kind.UNDERWATER_CANYON) return (d * d + f * f) * rs[i - 1] + e * e / 6.0 >= 1.0;
        return e <= -0.7 || d * d + e * e + f * f >= 1.0;
    }

    private void carveSphere(long l, double d, double e, double f, double g, double h) {
        Random random = new Random(l + chunkX + chunkZ);
        double m = chunkX * 16 + 8;
        double n = chunkZ * 16 + 8;
        if (d < m - 16.0 - g * 2.0 || f < n - 16.0 - g * 2.0 || d > m + 16.0 + g * 2.0 || f > n + 16.0 + g * 2.0) return;
        int o = Math.max(Maths.floor(d - g) - chunkX * 16 - 1, 0);
        int pp = Math.min(Maths.floor(d + g) - chunkX * 16 + 1, 16);
        int q = Math.max(Maths.floor(e - h) - 1, 1);
        int r = Math.min(Maths.floor(e + h) + 1, genHeight - 8);
        int s = Math.max(Maths.floor(f - g) - chunkZ * 16 - 1, 0);
        int t = Math.min(Maths.floor(f + g) - chunkZ * 16 + 1, 16);
        if (hasWater(o, pp, q, r, s, t)) return;
        for (int u = o; u < pp; u++) {
            int v = u + chunkX * 16;
            double w = (v + 0.5 - d) / g;
            for (int x = s; x < t; x++) {
                int y = x + chunkZ * 16;
                double z = (y + 0.5 - f) / g;
                if (!(w * w + z * z >= 1.0)) {
                    boolean[] grass = {false};
                    for (int aa = r; aa > q; aa--) {
                        double ab = (aa - 0.5 - e) / h;
                        if (!skip(w, ab, z, aa)) carveBlock(random, v, y, u, aa, x, grass);
                    }
                }
            }
        }
    }

    private boolean hasWater(int k, int l, int m, int n, int o, int pp) {
        if (kind == Kind.UNDERWATER_CANYON || kind == Kind.UNDERWATER_CAVE) return false;
        for (int q = k; q < l; q++) {
            for (int r = o; r < pp; r++) {
                for (int s = m - 1; s <= n + 1; s++) {
                    int fluid = p.fluid[chunk.get(q + chunkX * 16, s, r + chunkZ * 16)];
                    if (fluid == Palette.WATER || kind == Kind.NETHER_CAVE && fluid == Palette.LAVA) return true;
                    if (s != n + 1 && !(q == k || q == l - 1 || r == o || r == pp - 1)) s = n;
                }
            }
        }
        return false;
    }

    /** World {@code l}, {@code o}, {@code m}; {@code n} and {@code pz} are x and z within the chunk. */
    private void carveBlock(Random random, int l, int m, int n, int o, int pz, boolean[] grass) {
        if (kind == Kind.UNDERWATER_CANYON || kind == Kind.UNDERWATER_CAVE) {
            carveUnderwater(random, l, m, n, o, pz);
            return;
        }
        int q = n | pz << 4 | o << 8;
        if (mask.get(q)) return;
        mask.set(q);
        int state = chunk.get(l, o, m);
        if (kind == Kind.NETHER_CAVE) {
            if (carvable[state]) chunk.set(l, o, m, o <= 31 ? b.lava : b.caveAir);
            return;
        }
        int above = chunk.get(l, o + 1, m);
        if (p.block[state] == p.block[b.grassBlock] || p.block[state] == p.block[b.mycelium]) grass[0] = true;
        boolean sandOrGravel = p.block[state] == p.block[b.sand] || p.block[state] == p.block[b.gravel];
        if (!carvable[state] && !(sandOrGravel && p.fluid[above] != Palette.WATER)) return;
        if (o < 11) {
            chunk.set(l, o, m, b.lava);
        } else {
            chunk.set(l, o, m, b.caveAir);
            if (grass[0] && p.block[chunk.get(l, o - 1, m)] == p.block[b.dirt]) {
                chunk.set(l, o - 1, m, terrain.biomeAt(l, o, m, biomes).top);
            }
        }
    }

    /**
     * {@code UnderwaterCaveWorldCarver.carveBlock}. Its water goes where its position last pointed: the carved block
     * when the first side looked at leaves the chunk, else the last side it read, which is how the snapshot did it.
     */
    private void carveUnderwater(Random random, int l, int m, int n, int o, int pz) {
        if (o >= seaLevel) return;
        int q = n | pz << 4 | o << 8;
        if (mask.get(q)) return;
        mask.set(q);
        if (!carvable[chunk.get(l, o, m)]) return;
        if (o == 10) {
            float f = random.nextFloat();
            chunk.set(l, o, m, f < 0.25 ? b.magmaBlock : b.obsidian);
            if (f < 0.25) chunk.blockTicks.set(Chunk.index(l, o, m));
            return;
        }
        if (o < 10) {
            chunk.set(l, o, m, b.lava);
            return;
        }
        int x = l, z = m;
        for (int side = 0; side < 4; side++) {
            // Direction.Plane.HORIZONTAL: north, east, south, west.
            int r = l + (side == 1 ? 1 : side == 3 ? -1 : 0);
            int s = m + (side == 0 ? -1 : side == 2 ? 1 : 0);
            if (r >> 4 != chunkX || s >> 4 != chunkZ) {
                chunk.set(x, o, z, b.water);
                chunk.fluidTicks.set(Chunk.index(x, o, z));
                return;
            }
            x = r;
            z = s;
            if (p.air[chunk.get(r, o, s)]) {
                chunk.set(x, o, z, b.water);
                chunk.fluidTicks.set(Chunk.index(x, o, z));
                return;
            }
        }
        chunk.set(l, o, m, b.water);
    }
}
