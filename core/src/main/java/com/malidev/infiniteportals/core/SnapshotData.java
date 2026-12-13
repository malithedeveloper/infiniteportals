package com.malidev.infiniteportals.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lists the snapshot's generators pick from by index, in the snapshot's own order. They come from
 * tools/snapshot/Oracle.java; the order is that of the game's hash tables, not alphabetical and not registry order.
 * The snapshot made its block lists from the game's blocks; a newer game adds its own after them (see {@link #addBlock}).
 */
public final class SnapshotData {
    /** Every block, by name: what the snapshot's random block dimension picks from. */
    public static final List<String> RANDOM_BLOCKS = blocks(0, "random ");
    /** Blocks that neither break without support nor have a block entity, by name. */
    public static final List<String> STABLE_BLOCKS = blocks(1, "stable ");
    /** Stable blocks that are no point of interest, as block state strings: a generated biome's surface. */
    public static final List<String> SAFE_BLOCKS = new ArrayList<String>(lines("safe_blocks.txt"));
    /** Safe blocks with a full, fixed shape, as block state strings: what a generated dimension may be built of. */
    public static final List<String> GROUND_BLOCKS = new ArrayList<String>(lines("ground_blocks.txt"));
    /** Lines of terrain_blocks.txt and block_states.txt for the blocks {@link #addBlock} added. */
    static final List<String> NEWER_TERRAIN = new ArrayList<String>(), NEWER_STATES = new ArrayList<String>();
    /**
     * Entity types, by name, in the order of the snapshot's random cache: what a generated biome's spawns pick from.
     * A newer game adds its own after them, as with the blocks.
     */
    public static final List<String> ENTITY_TYPES = registry("entity_types ");
    /** Biomes {@code Biomes.getRandomVanillaBiome} picks from, including the three special biomes. */
    public static final List<String> VANILLA_BIOMES = lines("vanilla_biomes.txt");
    /** The snapshot's biome registry: number to name. Numbers not in it are generated biomes. */
    public static final Map<Integer, String> BIOME_IDS = biomeIds();

    private SnapshotData() {}

    /**
     * Adds a block a newer game has and the snapshot did not to each list the snapshot's own rules put it in, after the
     * snapshot's blocks. Call before any dimension is made: the lists are read without locks afterwards.
     *
     * @param states every state of the block, the default one first
     * @param air, motion, fluid what terrain generation needs to know of the default state
     */
    public static synchronized void addBlock(String name, List<String> states, boolean air, boolean motion, String fluid, boolean stable, boolean safe, boolean ground) {
        String state = states.get(0);
        RANDOM_BLOCKS.add(name);
        if (stable) STABLE_BLOCKS.add(name);
        if (safe) SAFE_BLOCKS.add(state);
        if (ground) GROUND_BLOCKS.add(state);
        NEWER_TERRAIN.add(state + " " + air + " false " + motion + " " + fluid);
        NEWER_STATES.addAll(states);
    }

    /** terrain_blocks.txt: per default block state, is air, has the water material, blocks motion, its fluid. */
    public static List<String> terrainBlocks() { return joined("terrain_blocks.txt", NEWER_TERRAIN); }

    /** block_states.txt: every block state, in the order the blocks list them. */
    public static List<String> blockStates() { return joined("block_states.txt", NEWER_STATES); }

    private static List<String> joined(String name, List<String> newer) {
        List<String> all = new ArrayList<String>(lines(name));
        all.addAll(newer);
        return all;
    }

    private static List<String> registry(String prefix) {
        for (String line : lines("terrain_registries.txt")) {
            if (line.startsWith(prefix)) return new ArrayList<String>(java.util.Arrays.asList(line.substring(prefix.length()).split(" ")));
        }
        throw new IllegalStateException("no " + prefix + "in terrain_registries.txt");
    }

    private static List<String> blocks(int line, String prefix) {
        return new ArrayList<String>(java.util.Arrays.asList(lines("special_blocks.txt").get(line).substring(prefix.length()).split(" ")));
    }

    /** The snapshot's number for a block state string such as {@code minecraft:grass_block[snowy=false]}, or -1. */
    public static int blockStateId(String state) {
        Integer id = Numbers.BLOCK_STATES.get(state);
        return id == null ? -1 : id;
    }

    /** The snapshot's number for an entity type such as {@code minecraft:pig}, or -1. */
    public static int entityTypeId(String type) {
        Integer id = Numbers.ENTITY_TYPES.get(type);
        return id == null ? -1 : id;
    }

    /** Loaded on first use: the block state table is large and only tinted dimensions read it. */
    private static final class Numbers {
        static final Map<String, Integer> BLOCK_STATES = index(lines("block_states.txt"));
        static final Map<String, Integer> ENTITY_TYPES = index(lines("entity_types.txt"));

        private static Map<String, Integer> index(List<String> names) {
            Map<String, Integer> index = new HashMap<String, Integer>(names.size() * 2);
            for (int i = 0; i < names.size(); i++) index.put(names.get(i), i);
            return index;
        }
    }

    private static List<String> lines(String name) {
        List<String> lines = new ArrayList<String>();
        InputStream stream = SnapshotData.class.getResourceAsStream("/" + Core.MOD_ID + "/" + name);
        if (stream == null) throw new IllegalStateException("missing " + name);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) if (!line.isEmpty()) lines.add(line);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return Collections.unmodifiableList(lines);
    }

    private static Map<Integer, String> biomeIds() {
        Map<Integer, String> ids = new HashMap<Integer, String>();
        for (String line : lines("biome_ids.txt")) {
            int space = line.indexOf(' ');
            ids.put(Integer.parseInt(line.substring(0, space)), line.substring(space + 1));
        }
        return Collections.unmodifiableMap(ids);
    }
}
