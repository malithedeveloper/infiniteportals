package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.gen.ChunkWriter;
import java.util.BitSet;

/**
 * One chunk being generated, read and written the way the snapshot's ProtoChunk was: x and z wrap into the chunk, y
 * outside 0 to 255 reads void air and ignores writes, and a 16 block high section holding nothing but air kinds (air,
 * cave air, void air) reads as plain air.
 */
final class Chunk {
    private final Palette palette;
    private final int voidAir;
    private final short[] states = new short[65536];
    /** Blocks that are not an air kind, per section. */
    private final int[] solid = new int[16];
    /** Positions each carving step has carved, shared by all its carvers. */
    final BitSet airMask = new BitSet(65536), liquidMask = new BitSet(65536);
    /** Scheduled ticks, by the same index as the states. */
    final BitSet blockTicks = new BitSet(65536), fluidTicks = new BitSet(65536);

    Chunk(Palette palette, int voidAir) {
        this.palette = palette;
        this.voidAir = voidAir;
    }

    int get(int x, int y, int z) {
        if (y < 0 || y >= 256) return voidAir;
        if (solid[y >> 4] == 0) return 0;
        return states[y << 8 | (z & 15) << 4 | (x & 15)];
    }

    void set(int x, int y, int z, int state) {
        if (y < 0 || y >= 256) return;
        int i = y << 8 | (z & 15) << 4 | (x & 15);
        if (!palette.air[states[i]]) solid[y >> 4]--;
        if (!palette.air[state]) solid[y >> 4]++;
        states[i] = (short) state;
    }

    /** The highest block that is not an air kind, or -1. */
    int top(int x, int z) {
        for (int y = 255; y >= 0; y--) if (!palette.air[states[y << 8 | z << 4 | x]]) return y;
        return -1;
    }

    static int index(int x, int y, int z) {
        return y << 8 | (z & 15) << 4 | (x & 15);
    }

    void writeTo(ChunkWriter writer) {
        for (int y = 0; y < 256; y++) {
            if (solid[y >> 4] == 0) continue;
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    int state = states[y << 8 | z << 4 | x];
                    if (state != 0) writer.set(x, y, z, palette.global[state]);
                }
            }
        }
        for (int i = blockTicks.nextSetBit(0); i >= 0; i = blockTicks.nextSetBit(i + 1)) writer.blockTick(i & 15, i >> 8, i >> 4 & 15);
        for (int i = fluidTicks.nextSetBit(0); i >= 0; i = fluidTicks.nextSetBit(i + 1)) writer.fluidTick(i & 15, i >> 8, i >> 4 & 15);
    }
}
