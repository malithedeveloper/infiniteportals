package com.malidev.infiniteportals.core.gen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Numbers for the block states core generates. A state is written the way the snapshot printed it, properties in
 * the block's own order: "minecraft:oak_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]". A game
 * version turns each number into one of its own blocks once and keeps the result; chunks are generated on several
 * threads, so the table is synchronized.
 */
public final class BlockStates {
    private static final Map<String, Integer> IDS = new HashMap<String, Integer>();
    private static final List<String> NAMES = new ArrayList<String>();
    public static final int AIR = id("minecraft:air");

    private BlockStates() {}

    public static synchronized int id(String state) {
        Integer id = IDS.get(state);
        if (id != null) return id;
        IDS.put(state, NAMES.size());
        NAMES.add(state);
        return NAMES.size() - 1;
    }

    public static synchronized String name(int id) { return NAMES.get(id); }

    /** How many numbers are handed out so far. */
    public static synchronized int count() { return NAMES.size(); }
}
