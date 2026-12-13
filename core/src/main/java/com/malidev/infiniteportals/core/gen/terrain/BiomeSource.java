package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.Special;
import com.malidev.infiniteportals.core.noise.PerlinNoise;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The snapshot's MultiNoiseBiomeSource for a generated dimension, and the zoomer that turns its 4 by 4 by 4 grid into
 * a biome per block. Biomes are numbered in the dimension's own order; one more number stands for minecraft:the_end,
 * the fallback of a dimension without biomes.
 */
final class BiomeSource {
    private final PerlinNoise temperature, humidity, altitude, weirdness;
    /** For the overworld: the layered biome source, or with none a fixed biome number. */
    private final Layers layers;
    final int fixed;
    /** Per biome, its climates one after the other: temperature, humidity, altitude, weirdness, weight. */
    private final float[][] climates;
    private final Special.Zoomer zoomer;
    private final long zoomSeed;

    BiomeSource(GeneratedDimension dimension, long worldSeed) {
        long seed = dimension.biomeSeed;
        temperature = new PerlinNoise(new Random(seed), -8, -1);
        humidity = new PerlinNoise(new Random(seed + 1L), -8, -1);
        altitude = new PerlinNoise(new Random(seed + 2L), -9, -1);
        weirdness = new PerlinNoise(new Random(seed + 3L), -8, -1);
        climates = new float[dimension.biomes.size()][];
        int i = 0;
        for (Map.Entry<GeneratedDimension.BiomeRef, List<GeneratedDimension.Climate>> e : dimension.biomes.entrySet()) {
            float[] c = new float[e.getValue().size() * 5];
            int j = 0;
            for (GeneratedDimension.Climate climate : e.getValue()) {
                c[j++] = climate.temperature;
                c[j++] = climate.humidity;
                c[j++] = climate.altitude;
                c[j++] = climate.weirdness;
                c[j++] = climate.weight;
            }
            climates[i++] = c;
        }
        zoomer = dimension.zoomer;
        zoomSeed = obfuscateSeed(worldSeed);
        layers = null;
        fixed = -1;
    }

    /** Vanilla biome numbers from the layered source, or always {@code fixed} when {@code layers} is null. */
    BiomeSource(Layers layers, int fixed, Special.Zoomer zoomer, long worldSeed) {
        temperature = humidity = altitude = weirdness = null;
        climates = null;
        this.layers = layers;
        this.fixed = fixed;
        this.zoomer = zoomer;
        zoomSeed = obfuscateSeed(worldSeed);
    }

    /**
     * The biome of a 4 by 4 column (y plays no part). Ties go to the biome listed first; the snapshot kept its biomes
     * in a hash map of identity hashes, so its own choice on an exact tie changed from run to run.
     */
    int noise(int x, int z) {
        if (climates == null) return layers != null ? layers.get(x, z) : fixed;
        double f = x * 1.0181268882175227;
        double g = z * 1.0181268882175227;
        double h = x * 1.0;
        double l = z * 1.0;
        float t = (float) ((temperature.getValue(f, 0.0, g) + temperature.getValue(h, 0.0, l)) * 0.5);
        float u = (float) ((humidity.getValue(f, 0.0, g) + humidity.getValue(h, 0.0, l)) * 0.5);
        float a = (float) ((altitude.getValue(f, 0.0, g) + altitude.getValue(h, 0.0, l)) * 0.5);
        float w = (float) ((weirdness.getValue(f, 0.0, g) + weirdness.getValue(h, 0.0, l)) * 0.5);
        int best = climates.length;
        float bestFitness = 0.0F;
        for (int i = 0; i < climates.length; i++) {
            float fitness = Float.POSITIVE_INFINITY;
            float[] c = climates[i];
            for (int j = 0; j < c.length; j += 5) {
                float v = (c[j] - t) * (c[j] - t) + (c[j + 1] - u) * (c[j + 1] - u) + (c[j + 2] - a) * (c[j + 2] - a)
                    + (c[j + 3] - w) * (c[j + 3] - w) - (c[j + 4] - 1.0F) * (c[j + 4] - 1.0F);
                if (j == 0 || Float.compare(v, fitness) < 0) fitness = v;
            }
            if (i == 0 || Float.compare(fitness, bestFitness) < 0) {
                best = i;
                bestFitness = fitness;
            }
        }
        return best;
    }

    /** The biome at a block, through the dimension's zoomer. */
    int zoomed(int x, int y, int z, Cache cache) {
        if (zoomer == Special.Zoomer.NEAREST) return cache.noise(x >> 2, z >> 2);
        if (zoomer == Special.Zoomer.COLUMN) y = 0;
        int m = x - 2, n = y - 2, o = z - 2;
        int p = m >> 2, q = n >> 2, r = o >> 2;
        double d = (m & 3) / 4.0, e = (n & 3) / 4.0, f = (o & 3) / 4.0;
        int best = 0;
        double bestDistance = 0.0;
        for (int s = 0; s < 8; s++) {
            boolean bl = (s & 4) == 0, bl2 = (s & 2) == 0, bl3 = (s & 1) == 0;
            double distance = fiddledDistance(bl ? p : p + 1, bl2 ? q : q + 1, bl3 ? r : r + 1, bl ? d : d - 1.0, bl2 ? e : e - 1.0, bl3 ? f : f - 1.0);
            if (s == 0 || bestDistance > distance) {
                best = s;
                bestDistance = distance;
            }
        }
        return cache.noise((best & 4) == 0 ? p : p + 1, (best & 1) == 0 ? r : r + 1);
    }

    private double fiddledDistance(int i, int j, int k, double d, double e, double f) {
        long m = lcg(zoomSeed, i);
        m = lcg(m, j);
        m = lcg(m, k);
        m = lcg(m, i);
        m = lcg(m, j);
        m = lcg(m, k);
        double g = fiddle(m);
        m = lcg(m, zoomSeed);
        double h = fiddle(m);
        m = lcg(m, zoomSeed);
        double n = fiddle(m);
        return sqr(f + n) + sqr(e + h) + sqr(d + g);
    }

    private static long lcg(long l, long m) {
        l *= l * 6364136223846793005L + 1442695040888963407L;
        return l + m;
    }

    private static double fiddle(long l) {
        double d = (int) Math.floorMod(l >> 24, 1024L) / 1024.0;
        return (d - 0.5) * 0.9;
    }

    private static double sqr(double d) { return d * d; }

    /** {@code LevelData.obfuscateSeed}: the first 8 bytes of the SHA-256 of the seed, both little endian. */
    static long obfuscateSeed(long seed) {
        byte[] in = new byte[8];
        for (int i = 0; i < 8; i++) in[i] = (byte) (seed >>> 8 * i);
        byte[] hash;
        try {
            hash = MessageDigest.getInstance("SHA-256").digest(in);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        long result = 0L;
        for (int i = 7; i >= 0; i--) result = result << 8 | hash[i] & 0xFFL;
        return result;
    }

    /** Noise biomes one chunk asks for again and again, kept for the quarter columns around it. */
    final class Cache {
        private final int x0, z0;
        private final int[] biomes = new int[9 * 9];

        Cache(int chunkX, int chunkZ) {
            x0 = chunkX * 4 - 2;
            z0 = chunkZ * 4 - 2;
            Arrays.fill(biomes, -1);
        }

        int noise(int x, int z) {
            int i = x - x0, j = z - z0;
            if (i < 0 || i >= 9 || j < 0 || j >= 9) return BiomeSource.this.noise(x, z);
            int k = i * 9 + j;
            if (biomes[k] < 0) biomes[k] = BiomeSource.this.noise(x, z);
            return biomes[k];
        }
    }
}
