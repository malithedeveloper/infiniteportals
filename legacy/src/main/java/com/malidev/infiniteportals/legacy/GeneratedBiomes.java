package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.InfiniteDimension;
import java.util.List;
import java.util.Random;
//? if >=1.9
import net.minecraft.init.Biomes;
//? if >=1.8
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;

/**
 * The snapshot's biomes as these versions keep them: one per column of blocks, the biome at sea level. Biome numbers
 * stayed the same from 1.7 to the snapshot, so a vanilla biome is found by its number; the biomes these versions do
 * not have become their closest older one, and the snapshot's generated biomes show as plains as on newer versions.
 */
final class GeneratedBiomes extends BiomeProvider {
    private static final int SEA_LEVEL_QUART = 16;
    private final InfiniteDimension dimension;

    GeneratedBiomes(InfiniteDimension dimension) {
        this.dimension = dimension;
    }

    static Biome biome(GeneratedDimension.BiomeRef biome) {
        //? if >=1.9 {
        Biome plains = Biomes.PLAINS;
        //?} else
        /*Biome plains = Biome.plains;*/
        if (biome.name == null) return plains;
        Biome found = Biome.getBiome(older(biome.id));
        return found != null ? found : plains;
    }

    /** The number of the biome of these versions closest to a biome they lack. */
    static int older(int id) {
        if (id >= 40 && id <= 43) return 9; // the end's islands: the end
        if (id >= 44 && id <= 46) return 0; // warm and cold oceans: ocean
        if (id >= 47 && id <= 50) return 24; // their deep ones: deep ocean
        if (id == 168 || id == 169) return id - 147; // bamboo jungles: jungle and jungle hills
        if (id >= 170 && id <= 172) return 8; // the nether's new biomes: hell
        // ponytail: the snapshot's own three (between, shapes, busy) show as plains; register them if they matter here.
        return id;
    }

    private Biome at(int x, int z) {
        return biome(dimension.biome(x, 64, z));
    }

    private Biome quart(int x, int z) {
        return biome(dimension.noiseBiome(x, SEA_LEVEL_QUART, z));
    }

    @Override
    //? if >=1.9 {
    public Biome getBiome(BlockPos pos, Biome fallback) {
        return at(pos.getX(), pos.getZ());
    //?} else if >=1.8 {
    /*public Biome getBiomeGenerator(BlockPos pos, Biome fallback) {
        return at(pos.getX(), pos.getZ());
    *///?} else {
    /*public Biome getBiomeGenAt(int x, int z) {
        return at(x, z);
    *///?}
    }

    /** The biomes of a grid of quarter coordinates, which the game uses to place structures. */
    @Override
    public Biome[] getBiomesForGeneration(Biome[] biomes, int x, int z, int width, int depth) {
        if (biomes == null || biomes.length < width * depth) biomes = new Biome[width * depth];
        for (int i = 0; i < depth; i++) for (int j = 0; j < width; j++) biomes[i * width + j] = quart(x + j, z + i);
        return biomes;
    }

    @Override
    //? if >=1.9 {
    public Biome[] getBiomes(Biome[] biomes, int x, int z, int width, int depth, boolean cache) {
    //?} else
    /*public Biome[] getBiomeGenAt(Biome[] biomes, int x, int z, int width, int depth, boolean cache) {*/
        if (biomes == null || biomes.length < width * depth) biomes = new Biome[width * depth];
        for (int i = 0; i < depth; i++) for (int j = 0; j < width; j++) biomes[i * width + j] = at(x + j, z + i);
        return biomes;
    }

    @Override
    //? if >=1.8 {
    public boolean areBiomesViable(int x, int z, int radius, List<Biome> allowed) {
    //?} else
    /*public boolean areBiomesViable(int x, int z, int radius, List allowed) {*/
        for (int i = (x - radius) >> 2; i <= (x + radius) >> 2; i++) {
            for (int j = (z - radius) >> 2; j <= (z + radius) >> 2; j++) if (!allowed.contains(quart(i, j))) return false;
        }
        return true;
    }

    /** The game's way: a random one of the grid cells in range whose biome is allowed. */
    @Override
    //? if >=1.8 {
    public BlockPos findBiomePosition(int x, int z, int range, List<Biome> allowed, Random random) {
        BlockPos found = null;
    //?} else {
    /*public net.minecraft.world.ChunkPosition findBiomePosition(int x, int z, int range, List allowed, Random random) {
        net.minecraft.world.ChunkPosition found = null;
    *///?}
        int count = 0;
        for (int i = (x - range) >> 2; i <= (x + range) >> 2; i++) {
            for (int j = (z - range) >> 2; j <= (z + range) >> 2; j++) {
                if (!allowed.contains(quart(i, j))) continue;
                //? if >=1.8 {
                if (found == null || random.nextInt(count + 1) == 0) found = new BlockPos(i << 2, 0, j << 2);
                //?} else
                /*if (found == null || random.nextInt(count + 1) == 0) found = new net.minecraft.world.ChunkPosition(i << 2, 0, j << 2);*/
                count++;
            }
        }
        return found;
    }
}
