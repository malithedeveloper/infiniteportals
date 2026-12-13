package com.malidev.infiniteportals.core.special;

import com.malidev.infiniteportals.core.GeneratedDimension.BiomeRef;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.Special;
import com.malidev.infiniteportals.core.gen.ChunkWriter;
import com.malidev.infiniteportals.core.gen.WorldWriter;
import com.malidev.infiniteportals.core.gen.terrain.Terrain;
import com.malidev.infiniteportals.core.noise.Maths;

/**
 * A hand-made dimension: what the snapshot's SpecialDimensionBase gave each of them, a fixed biome or the layered
 * biomes of a normal world, and the client look most of them share.
 */
abstract class SpecialDimension extends InfiniteDimension {
    final Special special;
    final long seed;
    final WorldType worldType;
    final boolean structures;
    private final float ambient, time;
    private final BiomeRef biome;
    private final int baseHeight;
    /** The layered biomes of a normal world, for a dimension without a fixed biome. */
    private volatile Terrain biomes;

    /** {@code biome} null means the layered biomes of a normal world. */
    SpecialDimension(Special special, long seed, WorldType worldType, boolean structures, float ambient, float time, String biome, int baseHeight) {
        this.special = special;
        this.seed = seed;
        this.worldType = worldType;
        this.structures = structures;
        this.ambient = ambient;
        this.time = time;
        this.biome = biome == null ? null : BiomeRef.vanilla(biome);
        this.baseHeight = baseHeight;
    }

    @Override public int id() { return special.id; }

    @Override public Special.Zoomer zoomer() { return special.zoomer; }

    @Override public boolean isNatural() { return false; }

    @Override public boolean mayRespawn() { return false; }

    @Override public float ambientLight() { return ambient; }

    @Override public float timeOfDay(long dayTime, float partialTick) { return time; }

    @Override public double[] fogColor(double[] biomeFog, float brightness) { return biomeFog.clone(); }

    @Override public boolean isFoggyAt(int x, int z) { return false; }

    @Override public void fill(int chunkX, int chunkZ, ChunkWriter writer) {}

    @Override public BiomeRef noiseBiome(int quartX, int quartY, int quartZ) {
        return biome != null ? biome : layered().noiseBiome(quartX, quartY, quartZ);
    }

    @Override public BiomeRef biome(int x, int y, int z) {
        return biome != null ? biome : layered().biome(x, y, z);
    }

    @Override public java.util.Collection<BiomeRef> possibleBiomes() {
        return biome != null ? java.util.Collections.singletonList(biome) : layered().possibleBiomes();
    }

    @Override public int baseHeight(int x, int z, boolean oceanFloor) { return baseHeight; }

    private Terrain layered() {
        Terrain t = biomes;
        if (t == null) biomes = t = Terrain.overworld(seed, false, false, special.zoomer, null);
        return t;
    }

    /** NormalDimension.getTimeOfDayI: where the sun is for a day of {@code dayLength} ticks. */
    static float dayTime(long dayTime, double dayLength) {
        double e = Maths.frac(dayTime / dayLength - 0.25);
        double f = 0.5 - Math.cos(e * Math.PI) / 2.0;
        return (float) (e * 2.0 + f) / 3.0F;
    }

    /** NormalDimension's fog: darker with the brightness, a little bluer. */
    static double[] normalFog(double[] fog, float f) {
        return new double[] {fog[0] * (f * 0.94F + 0.06F), fog[1] * (f * 0.94F + 0.06F), fog[2] * (f * 0.91F + 0.09F)};
    }

    static float[] rgb(float r, float g, float b) {
        return new float[] {r, g, b};
    }

    /**
     * A dimension on the snapshot's NormalDimension: the overworld generator, natural, with a day. Its terrain is core's
     * port of OverworldLevelSource; the biomes' own features and structures are the platform's, then {@link #extra}.
     */
    abstract static class Overworld extends SpecialDimension {
        private final boolean worldGenerator;
        private final String fixedBiome;
        private volatile Terrain terrain;

        /**
         * {@code worldGenerator}: the dimension uses the world's own generator, so large biomes follow the world type.
         * {@code fixedBiome}: one biome everywhere, else the layered biomes.
         */
        Overworld(Special special, long seed, WorldType worldType, boolean structures, boolean worldGenerator, String fixedBiome) {
            super(special, seed, worldType, structures, 0.0F, 0.0F, "minecraft:the_void", 0);
            this.worldGenerator = worldGenerator;
            this.fixedBiome = fixedBiome;
        }

        Terrain terrain() {
            Terrain t = terrain;
            if (t == null) {
                terrain = t = Terrain.overworld(seed, worldGenerator && worldType == WorldType.LARGE_BIOMES, worldType == WorldType.AMPLIFIED,
                    special.zoomer, fixedBiome);
            }
            return t;
        }

        @Override public boolean isNatural() { return true; }

        @Override public boolean mayRespawn() { return true; }

        @Override public float timeOfDay(long dayTime, float partialTick) { return dayTime(dayTime, 24000.0); }

        @Override public double[] fogColor(double[] biomeFog, float brightness) { return normalFog(biomeFog, brightness); }

        @Override public boolean vanillaDecoration() { return true; }

        @Override public boolean usesWorldGenerator() { return worldGenerator; }

        @Override public void fill(int chunkX, int chunkZ, ChunkWriter writer) { terrain().fill(chunkX, chunkZ, writer); }

        @Override public BiomeRef noiseBiome(int quartX, int quartY, int quartZ) { return terrain().noiseBiome(quartX, quartY, quartZ); }

        @Override public BiomeRef biome(int x, int y, int z) { return terrain().biome(x, y, z); }

        @Override public java.util.Collection<BiomeRef> possibleBiomes() { return terrain().possibleBiomes(); }

        @Override public int baseHeight(int x, int z, boolean oceanFloor) { return terrain().baseHeight(x, z, oceanFloor); }

        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            Region region = new Region(world);
            BusyOres.place(this, chunkX, chunkZ, region);
            extra(chunkX, chunkZ, region);
        }

        /** What the dimension adds after the biomes' features. */
        void extra(int chunkX, int chunkZ, Region region) {}
    }
}
