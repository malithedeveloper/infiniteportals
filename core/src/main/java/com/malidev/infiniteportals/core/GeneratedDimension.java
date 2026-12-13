package com.malidev.infiniteportals.core;

import com.malidev.infiniteportals.core.noise.Maths;
import com.malidev.infiniteportals.core.noise.PerlinNoise;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Everything a dimension without a hand-made generator draws from its number. The draws happen in the snapshot's
 * order, one after the other from the same generator, so changing the order of any line changes every value after it.
 */
public final class GeneratedDimension extends InfiniteDimension {
    /** Shade of each block face before a dimension changes it, in the order down, up, north, south, west, east. */
    private static final float[] DEFAULT_SHADE = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F};

    public final int id;
    public final Special.Zoomer zoomer;
    public final boolean skylight;
    /** How bright darkness is: 0 is the overworld's light curve, 1 is full light everywhere. */
    public final float ambientLight;
    public final boolean ultraWarm, hasCeiling, fixedTime, natural, endSky, foggy;
    /** The time of day, from 0 to 1, a fixed-time dimension stays at. */
    public final float fixedTimeValue;
    public final double ticksPerDay;
    /** Fog color is the biome's fog color times (brightness * fogA + fogB), per channel. */
    public final double[] fogA, fogB;
    public final float sunSize, moonSize;
    public final float[] sunTint, moonTint;
    public final int cloudHeight;
    /** Seed of the four noises that place the biomes. */
    public final long biomeSeed;
    /** The biomes and the climates each one wants, in the order they were drawn. */
    public final Map<BiomeRef, List<Climate>> biomes;
    /** Six face shades replacing the default ones, or null. */
    public final float[] shade;
    /** 256 color offsets (16 sky light levels by 16 block light levels, sky major) added to the light colors, or null. */
    public final float[][] lightmapNoise;
    /** Colors that tint blocks and creatures, picked by their number, or null. */
    public final float[][] tintVariants;
    public final Terrain terrain;

    private final long worldSeed;
    private final boolean amplified;
    private volatile com.malidev.infiniteportals.core.gen.terrain.Terrain generator;

    private GeneratedDimension(int id, long worldSeed, boolean amplified) {
        this.id = id;
        this.worldSeed = worldSeed;
        this.amplified = amplified;
        Random type = new Random(id);
        zoomer = Special.Zoomer.values()[type.nextInt(3)];
        skylight = type.nextBoolean();
        Random r = new Random(type.nextInt());
        ambientLight = r.nextFloat();
        ultraWarm = r.nextInt(5) == 0;
        hasCeiling = r.nextBoolean();
        fixedTime = r.nextBoolean();
        fixedTimeValue = r.nextFloat();
        natural = r.nextBoolean();
        endSky = r.nextInt(8) == 0;
        ticksPerDay = Math.max(100.0, r.nextGaussian() * 3.0 * 24000.0);
        fogA = new double[]{r.nextDouble(), r.nextDouble(), r.nextDouble()};
        fogB = new double[]{r.nextDouble(), r.nextDouble(), r.nextDouble()};
        foggy = r.nextBoolean();
        sunSize = (float) Math.max(5.0, 30.0 * (1.0 + 4.0 * r.nextGaussian()));
        moonSize = (float) Math.max(5.0, 20.0 * (1.0 + 4.0 * r.nextGaussian()));
        sunTint = tint(r);
        moonTint = tint(r);
        cloudHeight = r.nextInt(255);
        biomeSeed = r.nextInt();
        Map<BiomeRef, List<Climate>> biomes = new LinkedHashMap<BiomeRef, List<Climate>>();
        for (int i = 2, end = r.nextInt(15); i < end; i++) {
            BiomeRef biome = BiomeRef.byId(Math.abs(r.nextInt()));
            if (biomes.put(biome, Climate.list(r)) != null) throw new IllegalStateException("Duplicate key " + biome);
        }
        while (r.nextBoolean()) {
            biomes.put(BiomeRef.vanilla(SnapshotData.VANILLA_BIOMES.get(r.nextInt(SnapshotData.VANILLA_BIOMES.size()))), Climate.list(r));
        }
        this.biomes = Collections.unmodifiableMap(biomes);
        if (r.nextInt(7) == 0) {
            shade = new float[6];
            for (int i = 0; i < 6; i++) shade[i] = (float) Maths.clamp(DEFAULT_SHADE[i] + r.nextGaussian(), 0.0, 1.0);
        } else shade = null;
        lightmapNoise = r.nextInt(4) == 0 ? lightmapNoise(r) : null;
        if (r.nextInt(3) == 0) {
            tintVariants = new float[r.nextInt(6) + 2][];
            for (int i = 0; i < tintVariants.length; i++) tintVariants[i] = new float[]{r.nextFloat(), r.nextFloat(), r.nextFloat()};
        } else tintVariants = null;
        int terrainSeed = r.nextInt();
        terrain = new Terrain(Terrain.Kind.values()[r.nextInt(3)], terrainSeed);
    }

    /** The dimension with this number. Numbers of {@link Special} dimensions have their own generators instead. */
    public static GeneratedDimension of(int id) { return new GeneratedDimension(id, 0L, false); }

    /** The dimension with this number in a world with this seed, of the amplified type or not. */
    static GeneratedDimension of(int id, long worldSeed, boolean amplified) { return new GeneratedDimension(id, worldSeed, amplified); }

    private static float[] tint(Random r) {
        return r.nextBoolean() ? new float[]{r.nextFloat(), r.nextFloat(), r.nextFloat()} : new float[]{1.0F, 1.0F, 1.0F};
    }

    private static float[][] lightmapNoise(Random r) {
        PerlinNoise red = new PerlinNoise(r, -3, 0), green = new PerlinNoise(r, -2, 4), blue = new PerlinNoise(r, -5, 0);
        float[][] noise = new float[256][];
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                noise[i * 16 + j] = new float[]{(float) red.getValue(i, j, 0.0), (float) green.getValue(i, j, 0.0), (float) blue.getValue(i, j, 0.0)};
            }
        }
        return noise;
    }

    @Override public int id() { return id; }

    @Override public Special.Zoomer zoomer() { return zoomer; }

    @Override public boolean hasSkyLight() { return skylight; }

    @Override public boolean hasCeiling() { return hasCeiling; }

    @Override public boolean isUltraWarm() { return ultraWarm; }

    @Override public boolean isNatural() { return natural; }

    @Override public boolean mayRespawn() { return false; }

    @Override public float ambientLight() { return ambientLight; }

    @Override public float timeOfDay(long dayTime, float partialTick) { return timeOfDay(dayTime); }

    @Override
    public double[] fogColor(double[] fog, float brightness) {
        return new double[] {fog[0] * (brightness * fogA[0] + fogB[0]), fog[1] * (brightness * fogA[1] + fogB[1]), fog[2] * (brightness * fogA[2] + fogB[2])};
    }

    @Override public boolean isFoggyAt(int x, int z) { return foggy; }

    @Override public boolean isEndSky() { return endSky; }

    @Override public float sunSize() { return sunSize; }

    @Override public float moonSize() { return moonSize; }

    @Override public float[] sunTint() { return sunTint; }

    @Override public float[] moonTint() { return moonTint; }

    @Override public float cloudHeight() { return cloudHeight; }

    @Override
    public void modifyLightmap(int blockLight, int skyLight, float[] rgb) {
        if (lightmapNoise == null) return;
        float[] n = lightmapNoise[skyLight * 16 + blockLight];
        for (int i = 0; i < 3; i++) {
            float v = rgb[i] + n[i];
            rgb[i] = v < 0.0F ? 0.0F : v > 1.0F ? 1.0F : v;
        }
    }

    @Override public float blockShade(int face, boolean shaded) { return shade(face, shaded); }

    @Override public float[] blockTint(int state, int x, int y, int z) { return tintVariants == null ? NO_CHANGE : tintVariants[state % tintVariants.length]; }

    @Override public float[] entityTint(int type, int x, int y, int z) { return tintVariants == null ? NO_CHANGE : tintVariants[type % tintVariants.length]; }

    /** The snapshot decorated these with their biomes' features and structures, which core does not port. */
    @Override public boolean vanillaDecoration() { return true; }

    @Override public void fill(int chunkX, int chunkZ, com.malidev.infiniteportals.core.gen.ChunkWriter writer) { generator().fill(chunkX, chunkZ, writer); }

    @Override public BiomeRef noiseBiome(int quartX, int quartY, int quartZ) { return generator().noiseBiome(quartX, quartY, quartZ); }

    @Override public BiomeRef biome(int x, int y, int z) { return generator().biome(x, y, z); }

    @Override public java.util.Collection<BiomeRef> possibleBiomes() { return generator().possibleBiomes(); }

    @Override public int baseHeight(int x, int z, boolean oceanFloor) { return generator().baseHeight(x, z, oceanFloor); }

    @Override public int seaLevel() { return generator().seaLevel(); }

    private com.malidev.infiniteportals.core.gen.terrain.Terrain generator() {
        com.malidev.infiniteportals.core.gen.terrain.Terrain g = generator;
        if (g == null) generator = g = new com.malidev.infiniteportals.core.gen.terrain.Terrain(this, worldSeed, amplified);
        return g;
    }

    /** Where the sun is, from 0 to 1, at a given game time. */
    public float timeOfDay(long gameTime) {
        if (fixedTime) return fixedTimeValue;
        double day = Maths.frac(gameTime / ticksPerDay - 0.25);
        double curve = 0.5 - Math.cos(day * Math.PI) / 2.0;
        return (float) (day * 2.0 + curve) / 3.0F;
    }

    /** Shade of a block face; {@code face} counts down, up, north, south, west, east. Unshaded faces stay at 1. */
    public float shade(int face, boolean shaded) {
        if (!shaded) return 1.0F;
        return shade != null ? shade[face] : DEFAULT_SHADE[face];
    }

    /** A biome of the snapshot: a vanilla one by name, or a generated one by number. */
    public static final class BiomeRef {
        public final int id;
        /** The vanilla name, or null for a generated biome. */
        public final String name;

        private BiomeRef(int id, String name) {
            this.id = id;
            this.name = name;
        }

        /** What the snapshot's biome registry returns for a number: the registered biome, else a generated one. */
        public static BiomeRef byId(int id) { return new BiomeRef(id, SnapshotData.BIOME_IDS.get(id)); }

        public static BiomeRef vanilla(String name) {
            for (Map.Entry<Integer, String> e : SnapshotData.BIOME_IDS.entrySet()) if (e.getValue().equals(name)) return new BiomeRef(e.getKey(), name);
            throw new IllegalArgumentException(name);
        }

        @Override public boolean equals(Object o) { return o instanceof BiomeRef && ((BiomeRef) o).id == id; }

        @Override public int hashCode() { return id; }

        @Override public String toString() { return name != null ? name : "_generated:" + id; }
    }

    /** A climate a biome wants to be placed in. The biome closest to the local climate wins. */
    public static final class Climate {
        public final float temperature, humidity, altitude, weirdness, weight;

        Climate(float temperature, float humidity, float altitude, float weirdness, float weight) {
            this.temperature = temperature;
            this.humidity = humidity;
            this.altitude = altitude;
            this.weirdness = weirdness;
            this.weight = weight;
        }

        static Climate random(Random r) {
            return new Climate(r.nextFloat() * 2.0F - 1.0F, r.nextFloat() * 2.0F - 1.0F, r.nextFloat() * 2.0F - 1.0F, r.nextFloat() * 2.0F - 1.0F, r.nextFloat() / 2.0F + 0.5F);
        }

        static List<Climate> list(Random r) {
            List<Climate> list = new ArrayList<Climate>();
            do list.add(random(r)); while (r.nextBoolean());
            return Collections.unmodifiableList(list);
        }
    }

    /** The terrain generator of a dimension and what it is built of. */
    public static final class Terrain {
        /** Overworld-like hills, nether-like caves, or end-like floating islands. */
        public enum Kind { SURFACE, CAVES, FLOATING_ISLANDS }

        public final Kind kind;
        public final int seed;
        /** Block states the terrain is made of and filled with, as block state strings. */
        public final String defaultBlock, defaultFluid;
        /** Only for {@link Kind#SURFACE}; the others keep the snapshot's defaults (63, 4, 4). */
        public final int seaLevel, biomeSize, riverSize;

        Terrain(Kind kind, int seed) {
            this.kind = kind;
            this.seed = seed;
            Random r = new Random(seed);
            if (kind == Kind.SURFACE) {
                seaLevel = r.nextInt(128);
                biomeSize = r.nextInt(8) + 1;
                riverSize = r.nextInt(8) + 1;
            } else {
                seaLevel = 63;
                biomeSize = 4;
                riverSize = 4;
            }
            defaultBlock = ground(r);
            defaultFluid = r.nextInt(5) != 2 ? (r.nextBoolean() ? "minecraft:water[level=0]" : "minecraft:lava[level=0]") : ground(r);
        }

        private static String ground(Random r) { return SnapshotData.GROUND_BLOCKS.get(r.nextInt(SnapshotData.GROUND_BLOCKS.size())); }
    }
}
