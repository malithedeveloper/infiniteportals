package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.noise.PerlinNoise;
import java.util.Arrays;
import java.util.Random;

/**
 * The snapshot's surface builders, which turn the top layers of a column into its biome's materials. The builders
 * that use noise seed it from the world seed; it is built once here instead of on first use.
 */
final class Surfaces {
    /** The surface builders, by their registry names. */
    enum Kind {
        DEFAULT, MOUNTAIN, SHATTERED_SAVANNA, GRAVELLY_MOUNTAIN, GIANT_TREE_TAIGA, SWAMP, BADLANDS, WOODED_BADLANDS,
        ERODED_BADLANDS, FROZEN_OCEAN, NETHER, NETHER_FOREST, SOUL_SAND_VALLEY, NOPE
    }

    private final Palette p;
    private final int air, caveAir, ice, packedIce, snowBlock, gravel, sand, redSand, sandstone, redSandstone, stone, dirt,
        grassBlock, podzol, coarseDirt, soulSand, soulSoil, terracotta, whiteTerracotta, orangeTerracotta;
    /** The 16 colored terracottas; set by {@link #freeze}. */
    private boolean[] coloredTerracotta;
    private final int[] clayBands = new int[64];
    private final PerlinSimplexNoise clayBandsOffsetNoise, pillarNoise, pillarRoofNoise, icebergNoise, icebergRoofNoise;
    private final PerlinNoise netherNoise, netherForestNoise, soulSandFloor, soulSoilFloor, soulSandCeiling, soulSoilCeiling, gravelNoise;

    /** Registers the states the builders place in {@code p}; {@link #freeze} finishes once the palette is complete. */
    Surfaces(Palette p, long seed) {
        this.p = p;
        air = p.block("minecraft:air");
        caveAir = p.block("minecraft:cave_air");
        ice = p.block("minecraft:ice");
        packedIce = p.block("minecraft:packed_ice");
        snowBlock = p.block("minecraft:snow_block");
        gravel = p.block("minecraft:gravel");
        sand = p.block("minecraft:sand");
        redSand = p.block("minecraft:red_sand");
        sandstone = p.block("minecraft:sandstone");
        redSandstone = p.block("minecraft:red_sandstone");
        stone = p.block("minecraft:stone");
        dirt = p.block("minecraft:dirt");
        grassBlock = p.block("minecraft:grass_block");
        podzol = p.block("minecraft:podzol");
        coarseDirt = p.block("minecraft:coarse_dirt");
        soulSand = p.block("minecraft:soul_sand");
        soulSoil = p.block("minecraft:soul_soil");
        terracotta = p.block("minecraft:terracotta");
        whiteTerracotta = p.block("minecraft:white_terracotta");
        orangeTerracotta = p.block("minecraft:orange_terracotta");
        int yellowTerracotta = p.block("minecraft:yellow_terracotta");
        int brownTerracotta = p.block("minecraft:brown_terracotta");
        int redTerracotta = p.block("minecraft:red_terracotta");
        int lightGrayTerracotta = p.block("minecraft:light_gray_terracotta");

        // BadlandsSurfaceBuilder.generateBands, then its pillar noises from a second random of the same seed.
        Arrays.fill(clayBands, terracotta);
        Random random = new Random(seed);
        clayBandsOffsetNoise = new PerlinSimplexNoise(random, 0, 0);
        for (int i = 0; i < 64; i++) {
            i += random.nextInt(5) + 1;
            if (i < 64) clayBands[i] = orangeTerracotta;
        }
        int j = random.nextInt(4) + 2;
        for (int k = 0; k < j; k++) {
            int m = random.nextInt(3) + 1;
            int n = random.nextInt(64);
            for (int o = 0; n + o < 64 && o < m; o++) clayBands[n + o] = yellowTerracotta;
        }
        int q = random.nextInt(4) + 2;
        for (int r = 0; r < q; r++) {
            int s = random.nextInt(3) + 2;
            int t = random.nextInt(64);
            for (int u = 0; t + u < 64 && u < s; u++) clayBands[t + u] = brownTerracotta;
        }
        int v = random.nextInt(4) + 2;
        for (int w = 0; w < v; w++) {
            int x = random.nextInt(3) + 1;
            int y = random.nextInt(64);
            for (int z = 0; y + z < 64 && z < x; z++) clayBands[y + z] = redTerracotta;
        }
        int aa = random.nextInt(3) + 3;
        int ab = 0;
        for (int ac = 0; ac < aa; ac++) {
            ab += random.nextInt(16) + 4;
            for (int ad = 0; ab + ad < 64 && ad < 1; ad++) {
                clayBands[ab + ad] = whiteTerracotta;
                if (ab + ad > 1 && random.nextBoolean()) clayBands[ab + ad - 1] = lightGrayTerracotta;
                if (ab + ad < 63 && random.nextBoolean()) clayBands[ab + ad + 1] = lightGrayTerracotta;
            }
        }
        random = new Random(seed);
        pillarNoise = new PerlinSimplexNoise(random, -3, 0);
        pillarRoofNoise = new PerlinSimplexNoise(random, 0, 0);

        random = new Random(seed);
        icebergNoise = new PerlinSimplexNoise(random, -3, 0);
        icebergRoofNoise = new PerlinSimplexNoise(random, 0, 0);

        netherNoise = new PerlinNoise(new Random(seed), -3, 0);
        netherForestNoise = new PerlinNoise(new Random(seed), 0, 0);
        soulSandFloor = new PerlinNoise(new Random(seed), -4, -4);
        soulSoilFloor = new PerlinNoise(new Random(seed + 1L), -4, -4);
        soulSandCeiling = new PerlinNoise(new Random(seed + 2L), -4, -4);
        soulSoilCeiling = new PerlinNoise(new Random(seed + 3L), -4, -4);
        gravelNoise = new PerlinNoise(new Random(seed + 4L), 0, 0);
    }

    /** Once the palette holds every state of the terrain. */
    void freeze() {
        String[] colors = {
            "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
            "blue", "brown", "green", "red", "black"};
        String[] names = new String[colors.length];
        for (int i = 0; i < colors.length; i++) names[i] = "minecraft:" + colors[i] + "_terracotta";
        coloredTerracotta = p.blocks(names);
    }

    /** {@code Biome.buildSurfaceAt}: column {@code i}, {@code j} (world), from height {@code k} down. */
    void build(Terrain.Biome biome, Random random, Chunk chunk, int i, int j, int k, double d, int defaultBlock, int defaultFluid, int l) {
        switch (biome.properties.surface) {
            case DEFAULT:
                applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, biome.top, biome.under, biome.underwater, l);
                break;
            case MOUNTAIN:
                if (d > 1.0) applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, stone, stone, gravel, l);
                else applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, grassBlock, dirt, gravel, l);
                break;
            case SHATTERED_SAVANNA:
                if (d > 1.75) applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, stone, stone, gravel, l);
                else if (d > -0.5) applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, coarseDirt, dirt, gravel, l);
                else applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, grassBlock, dirt, gravel, l);
                break;
            case GRAVELLY_MOUNTAIN:
                if (d < -1.0 || d > 2.0) applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, gravel, gravel, gravel, l);
                else if (d > 1.0) applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, stone, stone, gravel, l);
                else applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, grassBlock, dirt, gravel, l);
                break;
            case GIANT_TREE_TAIGA:
                if (d > 1.75) applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, coarseDirt, dirt, gravel, l);
                else if (d > -0.95) applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, podzol, dirt, gravel, l);
                else applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, grassBlock, dirt, gravel, l);
                break;
            case SWAMP:
                applySwamp(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, l);
                break;
            case BADLANDS:
                applyBadlands(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, l);
                break;
            case WOODED_BADLANDS:
                applyWoodedBadlands(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, l);
                break;
            case ERODED_BADLANDS:
                applyErodedBadlands(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, l);
                break;
            case FROZEN_OCEAN:
                applyFrozenOcean(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, l);
                break;
            case NETHER:
                applyNether(random, chunk, biome, i, j, d, defaultBlock, defaultFluid, l);
                break;
            case NETHER_FOREST:
                applyNetherForest(random, chunk, biome, i, j, d, defaultBlock, defaultFluid, l);
                break;
            case SOUL_SAND_VALLEY:
                applySoulSandValley(random, chunk, i, j, d, defaultBlock, defaultFluid, l);
                break;
            case NOPE:
                break;
        }
    }

    private boolean same(int a, int b) { return p.block[a] == p.block[b]; }

    private void applyDefault(Random random, Chunk chunk, Terrain.Biome biome, int i, int j, int k, double d, int defaultBlock, int defaultFluid,
                              int top, int under, int underwater, int l) {
        int topState = top;
        int underState = under;
        int m = -1;
        int n = (int) (d / 3.0 + 3.0 + random.nextDouble() * 0.25);
        int o = i & 15;
        int pz = j & 15;
        for (int q = k; q >= 0; q--) {
            int state = chunk.get(o, q, pz);
            if (p.air[state]) {
                m = -1;
            } else if (same(state, defaultBlock)) {
                if (m == -1) {
                    if (n <= 0) {
                        topState = air;
                        underState = defaultBlock;
                    } else if (q >= l - 4 && q <= l + 1) {
                        topState = top;
                        underState = under;
                    }
                    if (q < l && p.air[topState]) {
                        if (biome.properties.temperatureAt(i, q, j) < 0.15F) topState = ice;
                        else topState = defaultFluid;
                    }
                    m = n;
                    if (q >= l - 1) {
                        chunk.set(o, q, pz, topState);
                    } else if (q < l - 7 - n) {
                        topState = air;
                        underState = defaultBlock;
                        chunk.set(o, q, pz, underwater);
                    } else {
                        chunk.set(o, q, pz, underState);
                    }
                } else if (m > 0) {
                    m--;
                    chunk.set(o, q, pz, underState);
                    if (m == 0 && same(underState, sand) && n > 1) {
                        m = random.nextInt(4) + Math.max(0, q - 63);
                        underState = same(underState, redSand) ? redSandstone : sandstone;
                    }
                }
            }
        }
    }

    private void applySwamp(Random random, Chunk chunk, Terrain.Biome biome, int i, int j, int k, double d, int defaultBlock, int defaultFluid, int l) {
        double e = BiomeProperties.BIOME_INFO_NOISE.getValue(i * 0.25, j * 0.25, false);
        if (e > 0.0) {
            int n = i & 15;
            int o = j & 15;
            for (int q = k; q >= 0; q--) {
                int state = chunk.get(n, q, o);
                if (!p.air[state]) {
                    if (q == 62 && !same(state, defaultFluid)) chunk.set(n, q, o, defaultFluid);
                    break;
                }
            }
        }
        applyDefault(random, chunk, biome, i, j, k, d, defaultBlock, defaultFluid, biome.top, biome.under, biome.underwater, l);
    }

    private int band(int i, int j, int k) {
        int l = (int) Math.round(clayBandsOffsetNoise.getValue(i / 512.0, k / 512.0, false) * 2.0);
        return clayBands[(j + l + 64) % 64];
    }

    /** The orange terracotta the badlands builders put where the under material would be one of the 16 colors. */
    private void underOrOrange(Chunk chunk, int x, int y, int z, int under) {
        chunk.set(x, y, z, under);
        if (coloredTerracotta[under]) chunk.set(x, y, z, orangeTerracotta);
    }

    private void applyBadlands(Random random, Chunk chunk, Terrain.Biome biome, int i, int j, int k, double d, int defaultBlock, int defaultFluid, int l) {
        int n = i & 15;
        int o = j & 15;
        int underState = biome.under;
        int pp = (int) (d / 3.0 + 3.0 + random.nextDouble() * 0.25);
        boolean bl = Math.cos(d / 3.0 * 3.141592653589793) > 0.0;
        int q = -1;
        boolean bl2 = false;
        int r = 0;
        for (int s = k; s >= 0; s--) {
            if (r < 15) {
                int state = chunk.get(n, s, o);
                if (p.air[state]) {
                    q = -1;
                } else if (same(state, defaultBlock)) {
                    if (q == -1) {
                        bl2 = false;
                        if (pp <= 0) {
                            underState = defaultBlock;
                        } else if (s >= l - 4 && s <= l + 1) {
                            underState = biome.under;
                        }
                        q = pp + Math.max(0, s - l);
                        if (s >= l - 1) {
                            if (s <= l + 3 + pp) {
                                chunk.set(n, s, o, biome.top);
                                bl2 = true;
                            } else {
                                int band;
                                if (s < 64 || s > 127) band = orangeTerracotta;
                                else if (bl) band = terracotta;
                                else band = band(i, s, j);
                                chunk.set(n, s, o, band);
                            }
                        } else {
                            underOrOrange(chunk, n, s, o, underState);
                        }
                    } else if (q > 0) {
                        q--;
                        if (bl2) chunk.set(n, s, o, orangeTerracotta);
                        else chunk.set(n, s, o, band(i, s, j));
                    }
                    r++;
                }
            }
        }
    }

    private void applyWoodedBadlands(Random random, Chunk chunk, Terrain.Biome biome, int i, int j, int k, double d, int defaultBlock, int defaultFluid, int l) {
        int n = i & 15;
        int o = j & 15;
        int underState = biome.under;
        int pp = (int) (d / 3.0 + 3.0 + random.nextDouble() * 0.25);
        boolean bl = Math.cos(d / 3.0 * 3.141592653589793) > 0.0;
        int q = -1;
        boolean bl2 = false;
        int r = 0;
        for (int s = k; s >= 0; s--) {
            if (r < 15) {
                int state = chunk.get(n, s, o);
                if (p.air[state]) {
                    q = -1;
                } else if (same(state, defaultBlock)) {
                    if (q == -1) {
                        bl2 = false;
                        if (pp <= 0) {
                            underState = defaultBlock;
                        } else if (s >= l - 4 && s <= l + 1) {
                            underState = biome.under;
                        }
                        q = pp + Math.max(0, s - l);
                        if (s < l - 1) {
                            chunk.set(n, s, o, underState);
                            if (underState == whiteTerracotta) chunk.set(n, s, o, orangeTerracotta);
                        } else if (s > 86 + pp * 2) {
                            chunk.set(n, s, o, bl ? coarseDirt : grassBlock);
                        } else if (s <= l + 3 + pp) {
                            chunk.set(n, s, o, biome.top);
                            bl2 = true;
                        } else {
                            int band;
                            if (s < 64 || s > 127) band = orangeTerracotta;
                            else if (bl) band = terracotta;
                            else band = band(i, s, j);
                            chunk.set(n, s, o, band);
                        }
                    } else if (q > 0) {
                        q--;
                        if (bl2) chunk.set(n, s, o, orangeTerracotta);
                        else chunk.set(n, s, o, band(i, s, j));
                    }
                    r++;
                }
            }
        }
    }

    private void applyErodedBadlands(Random random, Chunk chunk, Terrain.Biome biome, int i, int j, int k, double d, int defaultBlock, int defaultFluid, int l) {
        double e = 0.0;
        double f = Math.min(Math.abs(d), pillarNoise.getValue(i * 0.25, j * 0.25, false) * 15.0);
        if (f > 0.0) {
            double h = Math.abs(pillarRoofNoise.getValue(i * 0.001953125, j * 0.001953125, false));
            e = f * f * 2.5;
            double n = Math.ceil(h * 50.0) + 14.0;
            if (e > n) e = n;
            e += 64.0;
        }
        int o = i & 15;
        int pz = j & 15;
        int underState = biome.under;
        int q = (int) (d / 3.0 + 3.0 + random.nextDouble() * 0.25);
        boolean bl = Math.cos(d / 3.0 * 3.141592653589793) > 0.0;
        int r = -1;
        boolean bl2 = false;
        for (int s = Math.max(k, (int) e + 1); s >= 0; s--) {
            if (p.air[chunk.get(o, s, pz)] && s < (int) e) chunk.set(o, s, pz, defaultBlock);
            int state = chunk.get(o, s, pz);
            if (p.air[state]) {
                r = -1;
            } else if (same(state, defaultBlock)) {
                if (r == -1) {
                    bl2 = false;
                    if (q <= 0) {
                        underState = defaultBlock;
                    } else if (s >= l - 4 && s <= l + 1) {
                        underState = biome.under;
                    }
                    r = q + Math.max(0, s - l);
                    if (s >= l - 1) {
                        if (s > l + 3 + q) {
                            int band;
                            if (s < 64 || s > 127) band = orangeTerracotta;
                            else if (bl) band = terracotta;
                            else band = band(i, s, j);
                            chunk.set(o, s, pz, band);
                        } else {
                            chunk.set(o, s, pz, biome.top);
                            bl2 = true;
                        }
                    } else {
                        underOrOrange(chunk, o, s, pz, underState);
                    }
                } else if (r > 0) {
                    r--;
                    if (bl2) chunk.set(o, s, pz, orangeTerracotta);
                    else chunk.set(o, s, pz, band(i, s, j));
                }
            }
        }
    }

    private void applyFrozenOcean(Random random, Chunk chunk, Terrain.Biome biome, int i, int j, int k, double d, int defaultBlock, int defaultFluid, int l) {
        double e = 0.0;
        double f = 0.0;
        float g = biome.properties.temperatureAt(i, 63, j);
        double h = Math.min(Math.abs(d), icebergNoise.getValue(i * 0.1, j * 0.1, false) * 15.0);
        if (h > 1.8) {
            double o = Math.abs(icebergRoofNoise.getValue(i * 0.09765625, j * 0.09765625, false));
            e = h * h * 1.2;
            double pp = Math.ceil(o * 40.0) + 14.0;
            if (e > pp) e = pp;
            if (g > 0.1F) e -= 2.0;
            if (e > 2.0) {
                f = l - e - 7.0;
                e += l;
            } else {
                e = 0.0;
            }
        }
        int q = i & 15;
        int r = j & 15;
        int underState = biome.under;
        int topState = biome.top;
        int s = (int) (d / 3.0 + 3.0 + random.nextDouble() * 0.25);
        int t = -1;
        int u = 0;
        int v = 2 + random.nextInt(4);
        int w = l + 18 + random.nextInt(10);
        for (int x = Math.max(k, (int) e + 1); x >= 0; x--) {
            if (p.air[chunk.get(q, x, r)] && x < (int) e && random.nextDouble() > 0.01) {
                chunk.set(q, x, r, packedIce);
            } else if (p.waterMaterial[chunk.get(q, x, r)] && x > (int) f && x < l && f != 0.0 && random.nextDouble() > 0.15) {
                chunk.set(q, x, r, packedIce);
            }
            int state = chunk.get(q, x, r);
            if (p.air[state]) {
                t = -1;
            } else if (same(state, defaultBlock)) {
                if (t == -1) {
                    if (s <= 0) {
                        topState = air;
                        underState = defaultBlock;
                    } else if (x >= l - 4 && x <= l + 1) {
                        topState = biome.top;
                        underState = biome.under;
                    }
                    if (x < l && p.air[topState]) {
                        if (biome.properties.temperatureAt(i, x, j) < 0.15F) topState = ice;
                        else topState = defaultFluid;
                    }
                    t = s;
                    if (x >= l - 1) {
                        chunk.set(q, x, r, topState);
                    } else if (x < l - 7 - s) {
                        topState = air;
                        underState = defaultBlock;
                        chunk.set(q, x, r, gravel);
                    } else {
                        chunk.set(q, x, r, underState);
                    }
                } else if (t > 0) {
                    t--;
                    chunk.set(q, x, r, underState);
                    if (t == 0 && same(underState, sand) && s > 1) {
                        t = random.nextInt(4) + Math.max(0, x - 63);
                        underState = same(underState, redSand) ? redSandstone : sandstone;
                    }
                }
            } else if (same(state, packedIce) && u <= v && x > w) {
                chunk.set(q, x, r, snowBlock);
                u++;
            }
        }
    }

    private void applyNether(Random random, Chunk chunk, Terrain.Biome biome, int i, int j, double d, int defaultBlock, int defaultFluid, int l) {
        int n = l + 1;
        int o = i & 15;
        int pz = j & 15;
        boolean bl = netherNoise.getValue(i * 0.03125, j * 0.03125, 0.0) * 75.0 + random.nextDouble() > 0.0;
        boolean bl2 = netherNoise.getValue(i * 0.03125, 109.0, j * 0.03125) * 75.0 + random.nextDouble() > 0.0;
        int q = (int) (d / 3.0 + 3.0 + random.nextDouble() * 0.25);
        int r = -1;
        int topState = biome.top;
        int underState = biome.under;
        for (int s = 127; s >= 0; s--) {
            int state = chunk.get(o, s, pz);
            if (p.air[state]) {
                r = -1;
            } else if (same(state, defaultBlock)) {
                if (r == -1) {
                    if (q <= 0) {
                        topState = caveAir;
                        underState = biome.under;
                    } else if (s >= n - 4 && s <= n + 1) {
                        topState = biome.top;
                        underState = biome.under;
                        if (bl2) {
                            topState = gravel;
                            underState = biome.under;
                        }
                        if (bl) {
                            topState = soulSand;
                            underState = soulSand;
                        }
                    }
                    if (s < n && p.air[topState]) topState = defaultFluid;
                    r = q;
                    if (s >= n - 1) chunk.set(o, s, pz, topState);
                    else chunk.set(o, s, pz, underState);
                } else if (r > 0) {
                    r--;
                    chunk.set(o, s, pz, underState);
                }
            }
        }
    }

    private void applyNetherForest(Random random, Chunk chunk, Terrain.Biome biome, int i, int j, double d, int defaultBlock, int defaultFluid, int l) {
        int n = l + 1;
        int o = i & 15;
        int pz = j & 15;
        double e = netherForestNoise.getValue(i * 0.1, l, j * 0.1);
        boolean bl = e > 0.15 + random.nextDouble() * 0.35;
        double f = netherForestNoise.getValue(i * 0.1, 109.0, j * 0.1);
        boolean bl2 = f > 0.25 + random.nextDouble() * 0.9;
        int q = (int) (d / 3.0 + 3.0 + random.nextDouble() * 0.25);
        int r = -1;
        int underState = biome.under;
        for (int s = 127; s >= 0; s--) {
            int topState = biome.top;
            int state = chunk.get(o, s, pz);
            if (p.air[state]) {
                r = -1;
            } else if (same(state, defaultBlock)) {
                if (r == -1) {
                    if (q <= 0) {
                        topState = caveAir;
                        underState = biome.under;
                    }
                    if (bl) topState = biome.under;
                    else if (bl2) topState = biome.underwater;
                    if (s < n && p.air[topState]) topState = defaultFluid;
                    r = q;
                    if (s >= n - 1) chunk.set(o, s, pz, topState);
                    else chunk.set(o, s, pz, underState);
                } else if (r > 0) {
                    r--;
                    chunk.set(o, s, pz, underState);
                }
            }
        }
    }

    private void applySoulSandValley(Random random, Chunk chunk, int i, int j, double d, int defaultBlock, int defaultFluid, int l) {
        int n = l + 1;
        int o = i & 15;
        int pz = j & 15;
        int q = (int) (d / 3.0 + 3.0 + random.nextDouble() * 0.25);
        int r = (int) (d / 3.0 + 3.0 + random.nextDouble() * 0.25);
        boolean bl = gravelNoise.getValue(i * 0.03125, 109.0, j * 0.03125) * 75.0 + random.nextDouble() > 0.0;
        double f = soulSoilFloor.getValue(i, l, j);
        double g = soulSandFloor.getValue(i, l, j);
        double h = soulSoilCeiling.getValue(i, l, j);
        double s = soulSandCeiling.getValue(i, l, j);
        int ceiling = h > s ? soulSoil : soulSand;
        int floor = f > g ? soulSoil : soulSand;
        int above = chunk.get(o, 128, pz);
        for (int t = 127; t >= 0; t--) {
            int state = chunk.get(o, t, pz);
            if (same(above, defaultBlock) && (p.air[state] || state == defaultFluid)) {
                for (int u = 0, y = t + 1; u < q; u++, y++) {
                    if (!same(chunk.get(o, y, pz), defaultBlock)) break;
                    chunk.set(o, y, pz, ceiling);
                }
            }
            if ((p.air[above] || above == defaultFluid) && same(state, defaultBlock)) {
                for (int v = 0, y = t; v < r && same(chunk.get(o, y, pz), defaultBlock); v++, y--) {
                    if (bl && t >= n - 4 && t <= n + 1) chunk.set(o, y, pz, gravel);
                    else chunk.set(o, y, pz, floor);
                }
            }
            above = state;
        }
    }
}
