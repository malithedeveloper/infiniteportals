package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.Core;
import com.malidev.infiniteportals.core.gen.BlockStates;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The block states one dimension's terrain can hold, numbered from 0 (air), with what generation asks of each. Every
 * state the snapshot's terrain places is a block's default state, so a state is known by its block too; the facts come
 * from terrain_blocks.txt, which tools/snapshot/OracleTerrain.java writes. Filled while a {@link Terrain} is built and
 * read only after that.
 */
final class Palette {
    static final int WATER = 1, LAVA = 2;
    /** State to: is air, has the water material, blocks motion, fluid name. */
    private static final Map<String, String[]> INFO = new HashMap<String, String[]>();
    private static final Map<String, String> DEFAULT_STATES = new HashMap<String, String>();

    static {
        for (String line : com.malidev.infiniteportals.core.SnapshotData.terrainBlocks()) {
            String[] parts = line.split(" ");
            INFO.put(parts[0], parts);
            DEFAULT_STATES.put(blockName(parts[0]), parts[0]);
        }
    }

    private final List<String> names = new ArrayList<String>();
    private final Map<String, Integer> ids = new HashMap<String, Integer>();
    int[] global, block, fluid;
    boolean[] air, waterMaterial, motion;

    Palette() { state("minecraft:air"); }

    int state(String state) {
        Integer id = ids.get(state);
        if (id != null) return id;
        if (!INFO.containsKey(state)) throw new IllegalArgumentException("not a default block state of the snapshot: " + state);
        ids.put(state, names.size());
        names.add(state);
        return names.size() - 1;
    }

    /** The default state of a block, by block name. */
    int block(String name) {
        String state = DEFAULT_STATES.get(name);
        if (state == null) throw new IllegalArgumentException(name);
        return state(state);
    }

    /** Which states of the palette belong to one of the given blocks. Call it once all states are in. */
    boolean[] blocks(String... blockNames) {
        Set<String> wanted = new HashSet<String>(Arrays.asList(blockNames));
        boolean[] set = new boolean[names.size()];
        for (int i = 0; i < set.length; i++) set[i] = wanted.contains(blockName(names.get(i)));
        return set;
    }

    private static String blockName(String state) {
        int bracket = state.indexOf('[');
        return bracket < 0 ? state : state.substring(0, bracket);
    }

    void freeze() {
        int n = names.size();
        global = new int[n];
        block = new int[n];
        fluid = new int[n];
        air = new boolean[n];
        waterMaterial = new boolean[n];
        motion = new boolean[n];
        Map<String, Integer> blocks = new HashMap<String, Integer>();
        for (int i = 0; i < n; i++) {
            String name = names.get(i);
            String[] info = INFO.get(name);
            global[i] = BlockStates.id(name);
            Integer first = blocks.get(blockName(name));
            if (first == null) blocks.put(blockName(name), first = i);
            block[i] = first;
            air[i] = Boolean.parseBoolean(info[1]);
            waterMaterial[i] = Boolean.parseBoolean(info[2]);
            motion[i] = Boolean.parseBoolean(info[3]);
            fluid[i] = info[4].equals("minecraft:water") ? WATER : info[4].equals("minecraft:lava") ? LAVA : 0;
            if (fluid[i] == 0 && !info[4].equals("minecraft:empty")) throw new IllegalStateException("unexpected fluid " + info[4]);
        }
    }

    int size() { return names.size(); }

    static List<String> lines(String name) {
        InputStream stream = Palette.class.getResourceAsStream("/" + Core.MOD_ID + "/" + name);
        if (stream == null) throw new IllegalStateException("missing " + name);
        List<String> lines = new ArrayList<String>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) if (!line.isEmpty()) lines.add(line);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return lines;
    }
}
