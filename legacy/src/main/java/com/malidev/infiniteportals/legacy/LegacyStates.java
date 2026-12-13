package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.gen.BlockStates;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
//? if >=1.8
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

/** Core's block state numbers as blocks of the running game, and back. Chunks are made on one thread, but a client may ask too. */
final class LegacyStates {
    static final LegacyBlocks TABLE;

    static {
        try (InputStream in = LegacyStates.class.getResourceAsStream("/infiniteportals/legacy_blocks.txt")) {
            TABLE = new LegacyBlocks(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The keys to try for a state of the snapshot: this mod's block for it first, if it adds one. */
    private static List<Integer> keys(String state) {
        List<Integer> keys = TABLE.keys(state);
        int own = SnapshotBlocks.key(state);
        if (own >= 0) keys.add(0, own);
        return keys;
    }

    //? if >=1.8 {
    private static IBlockState[] states = new IBlockState[0];
    /** The snapshot state each block came from, so that core reads back what it wrote. */
    private static final Map<IBlockState, Integer> IDS = new ConcurrentHashMap<IBlockState, Integer>();

    private LegacyStates() {}

    /** The block for a state number of core: the first of its keys this version has. */
    static synchronized IBlockState state(int id) {
        if (id < states.length && states[id] != null) return states[id];
        if (id >= states.length) states = Arrays.copyOf(states, Math.max(id + 1, states.length * 2));
        IBlockState found = null;
        for (int key : keys(BlockStates.name(id))) {
            Block block = Block.getBlockById(key >> 4);
            if (key >> 4 != 0 && (block == null || block == Blocks.AIR)) continue;
            found = block.getStateFromMeta(key & 15);
            break;
        }
        IDS.putIfAbsent(found, id);
        return states[id] = found;
    }

    /** Core's number for a block of the game: the snapshot state that became it, else what the flattening made of it. */
    static int id(IBlockState state) {
        Integer id = IDS.get(state);
        if (id != null) return id;
        Block block = state.getBlock();
        String name = TABLE.state(Block.getIdFromBlock(block) << 4 | block.getMetaFromState(state));
        return BlockStates.id(name != null ? name : String.valueOf(Block.REGISTRY.getNameForObject(block)));
    }
    //?} else {
    /*// 1.7.10 has no block states: a block is its key, the number and metadata of the table, plus one in this cache.
    private static int[] keys = new int[0];
    private static final Map<Integer, Integer> IDS = new ConcurrentHashMap<Integer, Integer>();

    private LegacyStates() {}

    /^* The key for a state number of core: the first of its keys this version has. ^/
    static synchronized int state(int id) {
        if (id < keys.length && keys[id] != 0) return keys[id] - 1;
        if (id >= keys.length) keys = Arrays.copyOf(keys, Math.max(id + 1, keys.length * 2));
        int found = 0;
        for (int key : keys(BlockStates.name(id))) {
            if (key >> 4 != 0 && Block.getBlockById(key >> 4) == Blocks.air) continue;
            found = key;
            break;
        }
        IDS.putIfAbsent(found, id);
        keys[id] = found + 1;
        return found;
    }

    /^* Core's number for a block of the game and its metadata. ^/
    static int id(Block block, int meta) {
        int key = Block.getIdFromBlock(block) << 4 | meta;
        Integer id = IDS.get(key);
        if (id != null) return id;
        String name = TABLE.state(key);
        return BlockStates.id(name != null ? name : String.valueOf(Block.blockRegistry.getNameForObject(block)));
    }
    *///?}
}
