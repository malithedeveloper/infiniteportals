package com.malidev.infiniteportals.core.gen;

/**
 * The world around a chunk that is being decorated, in world coordinates. Core keeps y within 0 to 255 itself: it
 * reads void air outside and never writes there. Every chunk within 8 chunks of the decorated one has its terrain.
 */
public interface WorldWriter {
    /** The block state at a position, as a number from {@link BlockStates}. */
    int get(int x, int y, int z);

    /**
     * Sets a block state. A block that has a block entity gets a fresh one, which a following {@link #blockEntity}
     * may fill; a block entity of the block replaced goes away.
     */
    void set(int x, int y, int z, int state);

    /**
     * One above the highest block of a column that blocks motion or holds a fluid; with {@code noLeaves} leaves do
     * not count. The snapshot's MOTION_BLOCKING and MOTION_BLOCKING_NO_LEAVES heightmaps, kept up to date by
     * {@link #set}; 0 for a column with no such block.
     */
    int height(int x, int z, boolean noLeaves);

    /** Data for the block entity of the block at this position, as SNBT with sorted keys and x, y, z set. */
    default void blockEntity(int x, int y, int z, String snbt) {
    }

    /** An entity to add, as SNBT with sorted keys: its type in "id", its position in "Pos", no "UUID". */
    default void entity(String snbt) {
    }

    /** A block tick for the block at this position, with no delay, as a chunk that is still generating keeps it. */
    default void blockTick(int x, int y, int z) {
    }

    /** A fluid tick for the fluid at this position, with no delay, as a chunk that is still generating keeps it. */
    default void fluidTick(int x, int y, int z) {
    }
}
