package com.malidev.infiniteportals.core.special;

import com.malidev.infiniteportals.core.gen.WorldWriter;
import java.util.Random;

/** The world around a chunk being decorated, as the snapshot's WorldGenRegion showed it: void air below 0 and above 255. */
final class Region {
    private final WorldWriter world;

    Region(WorldWriter world) {
        this.world = world;
    }

    int get(int x, int y, int z) {
        return y < 0 || y >= 256 ? States.VOID_AIR : world.get(x, y, z);
    }

    void set(int x, int y, int z, int state) {
        if (y >= 0 && y < 256) world.set(x, y, z, state);
    }

    /** One above the highest block that blocks motion or holds a fluid, the snapshot's getHeight. */
    int height(int x, int z, boolean noLeaves) {
        return world.height(x, z, noLeaves);
    }

    boolean isAir(int x, int y, int z) {
        int state = get(x, y, z);
        return state == States.AIR || state == States.CAVE_AIR || state == States.VOID_AIR;
    }

    void blockEntity(int x, int y, int z, String snbt) {
        if (y >= 0 && y < 256) world.blockEntity(x, y, z, snbt);
    }

    void entity(String snbt) {
        world.entity(snbt);
    }

    void blockTick(int x, int y, int z) {
        if (y >= 0 && y < 256) world.blockTick(x, y, z);
    }

    void fluidTick(int x, int y, int z) {
        if (y >= 0 && y < 256) world.fluidTick(x, y, z);
    }

    /** WorldgenRandom.setBaseChunkSeed. */
    static Random chunkRandom(int x, int z) {
        return new Random(x * 341873128712L + z * 132897987541L);
    }

    /** WorldgenRandom.setDecorationSeed: the seed the snapshot decorated a chunk from. */
    static long decorationSeed(long worldSeed, int blockX, int blockZ) {
        Random random = new Random(worldSeed);
        long a = random.nextLong() | 1L;
        long b = random.nextLong() | 1L;
        return blockX * a + blockZ * b ^ worldSeed;
    }

    /** WorldgenRandom.setFeatureSeed: the random of one feature of one decoration step. */
    static Random featureRandom(long decorationSeed, int index, int step) {
        return new Random(decorationSeed + index + 10000 * step);
    }
}
