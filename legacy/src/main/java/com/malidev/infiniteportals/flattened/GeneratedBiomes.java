package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.InfiniteDimension;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.provider.BiomeProvider;
import net.minecraft.world.gen.feature.structure.Structure;

/**
 * The snapshot's biomes as 1.13 keeps them: one per column of blocks, the biome at sea level. Biome numbers stayed the
 * same up to the snapshot, so a vanilla biome is found by its number; the few 1.13 lacks become their closest one,
 * and the snapshot's generated biomes show as plains as on newer versions.
 */
final class GeneratedBiomes extends BiomeProvider {
    private static final int SEA_LEVEL_QUART = 16;
    private final InfiniteDimension dimension;

    GeneratedBiomes(InfiniteDimension dimension) {
        this.dimension = dimension;
    }

    static Biome biome(GeneratedDimension.BiomeRef biome) {
        // ponytail: the snapshot's own three (between, shapes, busy) show as plains; register them if they matter here.
        return biome.name == null ? Biomes.PLAINS : Biome.getBiome(older(biome.id), Biomes.PLAINS);
    }

    /** Bamboo jungles became jungle and jungle hills, the nether's new biomes the nether. */
    static int older(int id) {
        if (id == 168 || id == 169) return id - 147;
        return id >= 170 && id <= 172 ? 8 : id;
    }

    private Biome at(int x, int z) {
        return biome(dimension.biome(x, 64, z));
    }

    private Biome quart(int x, int z) {
        return biome(dimension.noiseBiome(x, SEA_LEVEL_QUART, z));
    }

    @Override
    public Biome getBiome(BlockPos pos, Biome fallback) {
        return at(pos.getX(), pos.getZ());
    }

    /** The biomes of a grid of quarter coordinates, which the game uses to place structures. */
    @Override
    public Biome[] getBiomes(int x, int z, int width, int depth) {
        Biome[] biomes = new Biome[width * depth];
        for (int i = 0; i < depth; i++) for (int j = 0; j < width; j++) biomes[i * width + j] = quart(x + j, z + i);
        return biomes;
    }

    @Override
    public Biome[] getBiomes(int x, int z, int width, int depth, boolean cache) {
        Biome[] biomes = new Biome[width * depth];
        for (int i = 0; i < depth; i++) for (int j = 0; j < width; j++) biomes[i * width + j] = at(x + j, z + i);
        return biomes;
    }

    @Override
    public Set<Biome> getBiomesInSquare(int x, int z, int radius) {
        Set<Biome> biomes = new HashSet<Biome>();
        for (int i = (x - radius) >> 2; i <= (x + radius) >> 2; i++) for (int j = (z - radius) >> 2; j <= (z + radius) >> 2; j++) biomes.add(quart(i, j));
        return biomes;
    }

    /** The game's way: a random one of the grid cells in range whose biome is allowed. */
    @Override
    public BlockPos findBiomePosition(int x, int z, int range, List<Biome> allowed, Random random) {
        BlockPos found = null;
        int count = 0;
        for (int i = (x - range) >> 2; i <= (x + range) >> 2; i++) {
            for (int j = (z - range) >> 2; j <= (z + range) >> 2; j++) {
                if (!allowed.contains(quart(i, j))) continue;
                if (found == null || random.nextInt(count + 1) == 0) found = new BlockPos(i << 2, 0, j << 2);
                count++;
            }
        }
        return found;
    }

    @Override
    public boolean hasStructure(Structure<?> structure) {
        return hasStructureCache.computeIfAbsent(structure, wanted -> {
            for (GeneratedDimension.BiomeRef biome : dimension.possibleBiomes()) if (biome(biome).hasStructure(wanted)) return true;
            return false;
        });
    }

    @Override
    public Set<IBlockState> getSurfaceBlocks() {
        if (topBlocksCache.isEmpty()) {
            for (GeneratedDimension.BiomeRef biome : dimension.possibleBiomes()) topBlocksCache.add(biome(biome).getSurfaceBuilderConfig().getTopMaterial());
        }
        return topBlocksCache;
    }
}
