package com.malidev.infiniteportals.core.gen;

/** Where core puts the blocks it generates for one chunk: x and z local, 0 to 15; y from 0 to 255 as in the snapshot. */
public interface ChunkWriter {
    /** {@code state} is a number from {@link BlockStates}. Blocks never written stay air. */
    void set(int x, int y, int z, int state);

    /** Data for the block entity of the block at this position, as SNBT with sorted keys; x, y and z are in world coordinates. */
    default void blockEntity(int x, int y, int z, String snbt) {
    }

    /** A block tick for the block at this position. A chunk that is still generating keeps no delay: it runs as soon as the chunk is loaded. */
    default void blockTick(int x, int y, int z) {
    }

    /** A fluid tick for the fluid at this position, with no delay like {@link #blockTick}. */
    default void fluidTick(int x, int y, int z) {
    }
}
