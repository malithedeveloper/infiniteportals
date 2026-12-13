package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.Special;
import com.malidev.infiniteportals.core.gen.ChunkWriter;
import com.malidev.infiniteportals.core.noise.ImprovedNoise;
import com.malidev.infiniteportals.core.noise.Maths;
import com.malidev.infiniteportals.core.noise.PerlinNoise;
import java.util.Random;

/**
 * The terrain of a generated dimension as the snapshot's NoiseBasedChunkGenerator made it: noise (OverworldLevelSource,
 * NetherLevelSource or TheEndLevelSource for the three terrain kinds), surface, bedrock, then the air and liquid
 * carvers. Structures, features and mob spawns are not part of it.
 *
 * <p>The noise and the surface are seeded from the world seed: a generated dimension's level shares the overworld's
 * seed. The dimension itself decides the kind, the blocks and the biomes. Several threads may fill chunks of one
 * {@code Terrain} at once.
 */
public final class Terrain {
    private static final float[] BIOME_WEIGHTS = new float[25];

    static {
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) BIOME_WEIGHTS[i + 2 + (j + 2) * 5] = 10.0F / (float) Math.sqrt(i * i + j * j + 0.2F);
        }
    }

    /** A biome of this dimension with its surface materials as palette numbers. */
    static final class Biome {
        final GeneratedDimension.BiomeRef ref;
        final BiomeProperties properties;
        final int top, under, underwater;

        Biome(GeneratedDimension.BiomeRef ref, Palette palette) {
            this.ref = ref;
            properties = BiomeProperties.of(ref);
            top = palette.state(properties.top);
            under = palette.state(properties.under);
            underwater = palette.state(properties.underwater);
        }
    }

    private final GeneratedDimension.Terrain.Kind kind;
    private final long seed;
    private final boolean amplified;
    final Palette palette;
    final Carvers.Blocks carverBlocks;
    private final Surfaces surfaces;
    private final BiomeSource source;
    /** The dimension's biomes in its order, then minecraft:the_end; for the overworld, vanilla biomes by number. */
    private final Biome[] biomes;
    private final int defaultBlock, defaultFluid, air, bedrock, voidAir;
    private final int chunkWidth, chunkHeight, chunkCountX, chunkCountY, chunkCountZ, seaLevel;
    private final PerlinNoise minLimitNoise, maxLimitNoise, mainNoise, depthNoise, netherSurfaceNoise;
    private final PerlinSimplexNoise surfaceNoise;
    private final double[] netherYOffsets;

    public Terrain(GeneratedDimension dimension, long worldSeed) { this(dimension, worldSeed, false); }

    /** {@code amplified}: the world is of the amplified type, which steepens the {@code SURFACE} kind. */
    public Terrain(GeneratedDimension dimension, long worldSeed, boolean amplified) {
        this(dimension.terrain.kind, worldSeed, amplified, dimension.terrain.defaultBlock, dimension.terrain.defaultFluid, refs(dimension),
            new BiomeSource(dimension, worldSeed));
    }

    private static GeneratedDimension.BiomeRef[] refs(GeneratedDimension dimension) {
        GeneratedDimension.BiomeRef[] refs = new GeneratedDimension.BiomeRef[dimension.biomes.size() + 1];
        int b = 0;
        for (GeneratedDimension.BiomeRef ref : dimension.biomes.keySet()) refs[b++] = ref;
        refs[b] = GeneratedDimension.BiomeRef.vanilla("minecraft:the_end");
        return refs;
    }

    /**
     * The snapshot's OverworldLevelSource with its default settings and vanilla biomes: the layered biome source of
     * a normal or large biomes world, or one fixed biome when {@code fixedBiome} is a biome name.
     */
    public static Terrain overworld(long worldSeed, boolean largeBiomes, boolean amplified, Special.Zoomer zoomer, String fixedBiome) {
        GeneratedDimension.BiomeRef[] refs = new GeneratedDimension.BiomeRef[256];
        for (String line : Layers.names()) {
            String[] p = line.split(" ");
            refs[Integer.parseInt(p[0])] = GeneratedDimension.BiomeRef.vanilla(p[1]);
        }
        Layers layers = fixedBiome == null ? new Layers(worldSeed, largeBiomes) : null;
        int fixed = fixedBiome == null ? -1 : Layers.id(fixedBiome.substring(fixedBiome.indexOf(':') + 1));
        return new Terrain(GeneratedDimension.Terrain.Kind.SURFACE, worldSeed, amplified, "minecraft:stone", "minecraft:water[level=0]", refs,
            new BiomeSource(layers, fixed, zoomer, worldSeed));
    }

    private Terrain(GeneratedDimension.Terrain.Kind kind, long worldSeed, boolean amplified, String block, String fluid,
                    GeneratedDimension.BiomeRef[] refs, BiomeSource source) {
        this.kind = kind;
        seed = worldSeed;
        this.amplified = amplified;
        palette = new Palette();
        air = 0;
        voidAir = palette.block("minecraft:void_air");
        bedrock = palette.block("minecraft:bedrock");
        defaultBlock = palette.state(block);
        defaultFluid = palette.state(fluid);
        surfaces = new Surfaces(palette, worldSeed);
        carverBlocks = new Carvers.Blocks(palette);
        biomes = new Biome[refs.length];
        for (int b = 0; b < refs.length; b++) if (refs[b] != null) biomes[b] = new Biome(refs[b], palette);
        palette.freeze();
        surfaces.freeze();
        carverBlocks.freeze(palette);
        this.source = source;

        int height;
        switch (kind) {
            case SURFACE:
                chunkWidth = 4;
                chunkHeight = 8;
                height = 256;
                seaLevel = 63;
                break;
            case CAVES:
                chunkWidth = 4;
                chunkHeight = 8;
                height = 128;
                seaLevel = 32;
                break;
            default:
                chunkWidth = 8;
                chunkHeight = 4;
                height = 128;
                seaLevel = 0;
                break;
        }
        chunkCountX = 16 / chunkWidth;
        chunkCountY = height / chunkHeight;
        chunkCountZ = 16 / chunkWidth;
        Random random = new Random(worldSeed);
        minLimitNoise = new PerlinNoise(random, -15, 0);
        maxLimitNoise = new PerlinNoise(random, -15, 0);
        mainNoise = new PerlinNoise(random, -7, 0);
        if (kind == GeneratedDimension.Terrain.Kind.CAVES) {
            surfaceNoise = null;
            netherSurfaceNoise = new PerlinNoise(random, -3, 0);
        } else {
            surfaceNoise = new PerlinSimplexNoise(random, -3, 0);
            netherSurfaceNoise = null;
        }
        if (kind == GeneratedDimension.Terrain.Kind.SURFACE) {
            Maths.skip(random, 2620);
            depthNoise = new PerlinNoise(random, -15, 0);
        } else {
            depthNoise = null;
        }
        netherYOffsets = kind == GeneratedDimension.Terrain.Kind.CAVES ? netherYOffsets(chunkCountY + 1) : null;
    }

    /** Writes every block of the chunk that is not plain air. */
    public void fill(int chunkX, int chunkZ, ChunkWriter writer) {
        Chunk chunk = new Chunk(palette, voidAir);
        BiomeSource.Cache cache = source.new Cache(chunkX, chunkZ);
        fillFromNoise(chunk, chunkX, chunkZ, cache);
        buildSurfaceAndBedrock(chunk, chunkX, chunkZ, cache);
        applyCarvers(chunk, chunkX, chunkZ, cache, false);
        applyCarvers(chunk, chunkX, chunkZ, cache, true);
        chunk.writeTo(writer);
    }

    /**
     * The chunk's heights once its terrain is done, as the snapshot froze them before decoration: per column (x, then
     * z times 16) one above the highest block that is not air (WORLD_SURFACE_WG), then 256 more for the highest block
     * that blocks motion (OCEAN_FLOOR_WG); 0 for an empty column.
     */
    public int[] heights(int chunkX, int chunkZ) {
        Chunk chunk = new Chunk(palette, voidAir);
        BiomeSource.Cache cache = source.new Cache(chunkX, chunkZ);
        fillFromNoise(chunk, chunkX, chunkZ, cache);
        buildSurfaceAndBedrock(chunk, chunkX, chunkZ, cache);
        applyCarvers(chunk, chunkX, chunkZ, cache, false);
        applyCarvers(chunk, chunkX, chunkZ, cache, true);
        int[] heights = new int[512];
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                heights[z * 16 + x] = chunk.top(x, z) + 1;
                for (int y = 255; y >= 0; y--) {
                    if (palette.motion[chunk.get(x, y, z)]) {
                        heights[256 + z * 16 + x] = y + 1;
                        break;
                    }
                }
            }
        }
        return heights;
    }

    /** The biome of the 4 by 4 by 4 biome grid at quarter coordinates (block coordinates divided by 4). */
    public GeneratedDimension.BiomeRef noiseBiome(int quartX, int quartY, int quartZ) {
        return biomes[source.noise(quartX, quartZ)].ref;
    }

    /** Every biome {@link #noiseBiome} can answer. */
    public java.util.List<GeneratedDimension.BiomeRef> possibleBiomes() {
        java.util.List<GeneratedDimension.BiomeRef> refs = new java.util.ArrayList<GeneratedDimension.BiomeRef>();
        if (source.fixed >= 0) refs.add(biomes[source.fixed].ref);
        else for (Biome biome : biomes) if (biome != null) refs.add(biome.ref);
        return refs;
    }

    /** The biome at a block, through the dimension's zoomer. */
    public GeneratedDimension.BiomeRef biome(int x, int y, int z) {
        return biomeAt(x, y, z, source.new Cache(x >> 4, z >> 4)).ref;
    }

    /** The level the snapshot fills with the default fluid: fixed per terrain kind, not the drawn setting. */
    public int seaLevel() {
        return seaLevel;
    }

    /**
     * The snapshot's {@code getBaseHeight}: one above the highest block the noise alone puts in the column, counting
     * any block that is not air, or with {@code oceanFloor} only blocks that block motion. Cave terrain answers 64.
     */
    public int baseHeight(int x, int z, boolean oceanFloor) {
        if (kind == GeneratedDimension.Terrain.Kind.CAVES) return 64;
        int k = Math.floorDiv(x, chunkWidth);
        int l = Math.floorDiv(z, chunkWidth);
        int m = Math.floorMod(x, chunkWidth);
        int n = Math.floorMod(z, chunkWidth);
        double d = (double) m / chunkWidth;
        double e = (double) n / chunkWidth;
        BiomeSource.Cache cache = source.new Cache(x >> 4, z >> 4);
        double[][] ds = {column(k, l, cache), column(k, l + 1, cache), column(k + 1, l, cache), column(k + 1, l + 1, cache)};
        for (int o = chunkCountY - 1; o >= 0; o--) {
            double f = ds[0][o], g = ds[1][o], h = ds[2][o], p = ds[3][o];
            double q = ds[0][o + 1], r = ds[1][o + 1], s = ds[2][o + 1], t = ds[3][o + 1];
            for (int u = chunkHeight - 1; u >= 0; u--) {
                double v = (double) u / chunkHeight;
                double w = Maths.lerp3(v, d, e, f, q, h, s, g, r, p, t);
                int y = o * chunkHeight + u;
                int state = baseState(w, y);
                if (oceanFloor ? palette.motion[state] : !palette.air[state]) return y + 1;
            }
        }
        return 0;
    }

    Biome biomeAt(int x, int y, int z, BiomeSource.Cache cache) {
        return biomes[source.zoomed(x, y, z, cache)];
    }

    private int baseState(double d, int y) {
        if (d > 0.0) return defaultBlock;
        return y < seaLevel ? defaultFluid : air;
    }

    private double[] column(int x, int z, BiomeSource.Cache cache) {
        double[] ds = new double[chunkCountY + 1];
        fillNoiseColumn(ds, x, z, cache);
        return ds;
    }

    private void fillNoiseColumn(double[] ds, int i, int j, BiomeSource.Cache cache) {
        double d, e, f, g, h, m, n, o;
        int k, l;
        int noiseSizeY = chunkCountY + 1;
        switch (kind) {
            case SURFACE: {
                d = 684.4119873046875;
                e = 684.4119873046875;
                f = 8.555149841308594;
                g = 4.277574920654297;
                k = 3;
                l = -10;
                double[] depthAndScale = depthAndScale(i, j, cache);
                h = depthAndScale[0];
                m = depthAndScale[1];
                n = noiseSizeY - 4;
                o = 0.0;
                break;
            }
            case CAVES:
                d = 684.412;
                e = 2053.236;
                f = 8.555150000000001;
                g = 34.2206;
                k = 3;
                l = -10;
                h = 0.0;
                m = 0.0;
                n = noiseSizeY - 4;
                o = 0.0;
                break;
            default:
                d = 1368.824;
                e = 684.412;
                f = 17.110300000000002;
                g = 4.277575000000001;
                k = 64;
                l = -3000;
                // MultiNoiseBiomeSource.getHeightValue is 0.
                h = 0.0F;
                m = 0.0;
                n = (int) (double) (noiseSizeY - 4) / 2;
                o = 8.0;
                break;
        }
        for (int p = 0; p < noiseSizeY; p++) {
            double q = sampleAndClampNoise(i, p, j, d, e, f, g);
            q -= yOffset(h, m, p);
            if (p > n) q = Mth.clampedLerp(q, l, (p - n) / k);
            else if (p < o) q = Mth.clampedLerp(q, -30.0, (o - p) / (o - 1.0));
            ds[p] = q;
        }
    }

    private double yOffset(double d, double e, int i) {
        switch (kind) {
            case SURFACE: {
                double g = (i - (8.5 + d * 8.5 / 8.0 * 4.0)) * 12.0 * 128.0 / 256.0 / e;
                if (g < 0.0) g *= 4.0;
                return g;
            }
            case CAVES:
                return netherYOffsets[i];
            default:
                return 8.0 - d;
        }
    }

    private static double[] netherYOffsets(int noiseSizeY) {
        double[] ds = new double[noiseSizeY];
        for (int i = 0; i < noiseSizeY; i++) {
            ds[i] = Math.cos(i * 3.141592653589793 * 6.0 / noiseSizeY) * 2.0;
            double d = i;
            if (i > noiseSizeY / 2) d = noiseSizeY - 1 - i;
            if (d < 4.0) {
                d = 4.0 - d;
                ds[i] -= d * d * d * 10.0;
            }
        }
        return ds;
    }

    private double sampleAndClampNoise(int i, int j, int k, double d, double e, double f, double g) {
        double h = 0.0;
        double l = 0.0;
        double m = 0.0;
        double n = 1.0;
        for (int o = 0; o < 16; o++) {
            double p = PerlinNoise.wrap(i * d * n);
            double q = PerlinNoise.wrap(j * e * n);
            double r = PerlinNoise.wrap(k * d * n);
            double s = e * n;
            ImprovedNoise noise = minLimitNoise.octave(o);
            if (noise != null) h += noise.noise(p, q, r, s, j * s) / n;
            noise = maxLimitNoise.octave(o);
            if (noise != null) l += noise.noise(p, q, r, s, j * s) / n;
            if (o < 8) {
                noise = mainNoise.octave(o);
                if (noise != null) {
                    m += noise.noise(PerlinNoise.wrap(i * f * n), PerlinNoise.wrap(j * g * n), PerlinNoise.wrap(k * f * n), g * n, j * g * n) / n;
                }
            }
            n /= 2.0;
        }
        return Mth.clampedLerp(h / 512.0, l / 512.0, (m / 10.0 + 1.0) / 2.0);
    }

    /** OverworldLevelSource.getDepthAndScale: the biomes around a noise column, weighted. */
    private double[] depthAndScale(int i, int j, BiomeSource.Cache cache) {
        float f = 0.0F;
        float g = 0.0F;
        float h = 0.0F;
        float m = biomes[cache.noise(i, j)].properties.depth;
        for (int n = -2; n <= 2; n++) {
            for (int o = -2; o <= 2; o++) {
                BiomeProperties biome = biomes[cache.noise(i + n, j + o)].properties;
                float p = biome.depth;
                float q = biome.scale;
                if (amplified && p > 0.0F) {
                    p = 1.0F + p * 2.0F;
                    q = 1.0F + q * 4.0F;
                }
                float r = BIOME_WEIGHTS[n + 2 + (o + 2) * 5] / (p + 2.0F);
                if (biome.depth > m) r /= 2.0F;
                f += q * r;
                g += p * r;
                h += r;
            }
        }
        f /= h;
        g /= h;
        f = f * 0.9F + 0.1F;
        g = (g * 4.0F - 1.0F) / 8.0F;
        return new double[] {g + rdepth(i, j), f};
    }

    private double rdepth(int i, int j) {
        double d = depthNoise.getValue(i * 200, 10.0, j * 200, 1.0, 0.0, true) * 65535.0 / 8000.0;
        if (d < 0.0) d = -d * 0.3;
        d = d * 3.0 - 2.0;
        if (d < 0.0) {
            d /= 28.0;
        } else {
            if (d > 1.0) d = 1.0;
            d /= 40.0;
        }
        return d;
    }

    private void fillFromNoise(Chunk chunk, int i, int j, BiomeSource.Cache cache) {
        int k = i << 4;
        int l = j << 4;
        double[][][] ds = new double[2][chunkCountZ + 1][];
        for (int p = 0; p < chunkCountZ + 1; p++) {
            ds[0][p] = new double[chunkCountY + 1];
            fillNoiseColumn(ds[0][p], i * chunkCountX, j * chunkCountZ + p, cache);
            ds[1][p] = new double[chunkCountY + 1];
        }
        for (int q = 0; q < chunkCountX; q++) {
            for (int r = 0; r < chunkCountZ + 1; r++) fillNoiseColumn(ds[1][r], i * chunkCountX + q + 1, j * chunkCountZ + r, cache);
            for (int s = 0; s < chunkCountZ; s++) {
                for (int t = chunkCountY - 1; t >= 0; t--) {
                    double d = ds[0][s][t];
                    double e = ds[0][s + 1][t];
                    double f = ds[1][s][t];
                    double g = ds[1][s + 1][t];
                    double h = ds[0][s][t + 1];
                    double u = ds[0][s + 1][t + 1];
                    double v = ds[1][s][t + 1];
                    double w = ds[1][s + 1][t + 1];
                    for (int x = chunkHeight - 1; x >= 0; x--) {
                        int y = t * chunkHeight + x;
                        double ab = (double) x / chunkHeight;
                        double ac = Maths.lerp(ab, d, h);
                        double ad = Maths.lerp(ab, f, v);
                        double ae = Maths.lerp(ab, e, u);
                        double af = Maths.lerp(ab, g, w);
                        for (int ag = 0; ag < chunkWidth; ag++) {
                            int ai = k + q * chunkWidth + ag & 15;
                            double aj = (double) ag / chunkWidth;
                            double ak = Maths.lerp(aj, ac, ad);
                            double al = Maths.lerp(aj, ae, af);
                            for (int am = 0; am < chunkWidth; am++) {
                                int ao = l + s * chunkWidth + am & 15;
                                double ap = (double) am / chunkWidth;
                                double aq = Maths.lerp(ap, ak, al);
                                double ar = Maths.clamp(aq / 200.0, -1.0, 1.0);
                                ar = ar / 2.0 - ar * ar * ar / 24.0;
                                int state = baseState(ar, y);
                                if (state != air) chunk.set(ai, y, ao, state);
                            }
                        }
                    }
                }
            }
            double[][] es = ds[0];
            ds[0] = ds[1];
            ds[1] = es;
        }
    }

    private void buildSurfaceAndBedrock(Chunk chunk, int chunkX, int chunkZ, BiomeSource.Cache cache) {
        Random random = new Random(chunkX * 341873128712L + chunkZ * 132897987541L);
        int k = chunkX << 4;
        int l = chunkZ << 4;
        for (int m = 0; m < 16; m++) {
            for (int n = 0; n < 16; n++) {
                int o = k + m;
                int p = l + n;
                int q = chunk.top(m, n) + 1;
                double e = netherSurfaceNoise != null
                    ? netherSurfaceNoise.getValue(o * 0.0625, p * 0.0625, 0.0, 0.0625, m * 0.0625, false) * 15.0
                    : surfaceNoise.getValue(o * 0.0625, p * 0.0625, true) * 0.55 * 15.0;
                Biome biome = biomeAt(k + m, q, l + n, cache);
                surfaces.build(biome, random, chunk, o, p, q, e, defaultBlock, defaultFluid, seaLevel);
            }
        }
        int floor = kind == GeneratedDimension.Terrain.Kind.FLOATING_ISLANDS ? 256 : 0;
        int roof = kind == GeneratedDimension.Terrain.Kind.CAVES ? 127 : 0;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                if (roof > 0) {
                    for (int m = roof; m >= roof - 4; m--) if (m >= roof - random.nextInt(5)) chunk.set(x, m, z, bedrock);
                }
                if (floor < 256) {
                    for (int n = floor + 4; n >= floor; n--) if (n <= floor + random.nextInt(5)) chunk.set(x, n, z, bedrock);
                }
            }
        }
    }

    private void applyCarvers(Chunk chunk, int chunkX, int chunkZ, BiomeSource.Cache cache, boolean liquid) {
        Random random = new Random();
        BiomeProperties biome = biomeAt(chunkX << 4, 0, chunkZ << 4, cache).properties;
        Carvers.Configured[] list = liquid ? biome.liquidCarvers : biome.airCarvers;
        if (list.length == 0) return;
        Carvers carvers = new Carvers(this, chunk, liquid ? chunk.liquidMask : chunk.airMask, cache, seaLevel, chunkX, chunkZ);
        for (int l = chunkX - 8; l <= chunkX + 8; l++) {
            for (int m = chunkZ - 8; m <= chunkZ + 8; m++) {
                for (int n = 0; n < list.length; n++) {
                    // WorldgenRandom.setLargeFeatureSeed
                    long featureSeed = seed + n;
                    random.setSeed(featureSeed);
                    long a = random.nextLong();
                    long b = random.nextLong();
                    random.setSeed(l * a ^ m * b ^ featureSeed);
                    if (random.nextFloat() <= list[n].probability) carvers.carve(list[n].kind, random, l, m);
                }
            }
        }
    }
}
