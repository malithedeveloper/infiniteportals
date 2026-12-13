package com.malidev.infiniteportals.core.special;

import com.malidev.infiniteportals.core.Core;
import com.malidev.infiniteportals.core.gen.BlockStates;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Block states of the snapshot written as it names them: block name, then every property sorted by name. */
final class States {
    private static final Map<String, String> DEFAULTS = new HashMap<String, String>();
    /** Per block, its states in the order the snapshot's state definition lists them. */
    private static final Map<String, List<String>> POSSIBLE = new HashMap<String, List<String>>();

    static {
        for (String line : com.malidev.infiniteportals.core.SnapshotData.terrainBlocks()) {
            String state = line.substring(0, line.indexOf(' '));
            DEFAULTS.put(block(state), state);
        }
        for (String state : com.malidev.infiniteportals.core.SnapshotData.blockStates()) {
            List<String> list = POSSIBLE.get(block(state));
            if (list == null) POSSIBLE.put(block(state), list = new ArrayList<String>());
            list.add(state);
        }
    }

    static final int AIR = BlockStates.AIR, VOID_AIR = of("minecraft:void_air"), CAVE_AIR = of("minecraft:cave_air");

    private States() {}

    static String block(String state) {
        int bracket = state.indexOf('[');
        return bracket < 0 ? state : state.substring(0, bracket);
    }

    /** The number of a block's default state with some properties changed, given as name and value pairs. */
    static int of(String block, String... properties) {
        return BlockStates.id(name(block, properties));
    }

    static String name(String block, String... properties) {
        String state = DEFAULTS.get(block);
        if (state == null) throw new IllegalArgumentException("not a block of the snapshot: " + block);
        if (properties.length == 0) return state;
        Map<String, String> values = properties(state);
        for (int i = 0; i < properties.length; i += 2) {
            if (!values.containsKey(properties[i])) throw new IllegalArgumentException(block + " has no " + properties[i]);
            values.put(properties[i], properties[i + 1]);
        }
        return name(block, values);
    }

    /** A block's default state with the given values set, skipping properties or values the block does not have. */
    static String lenient(String block, Map<String, String> given) {
        String state = DEFAULTS.get(block);
        if (state == null) return "minecraft:air";
        Map<String, String> values = properties(state);
        List<String> possible = POSSIBLE.get(block);
        for (Map.Entry<String, String> e : given.entrySet()) {
            if (!values.containsKey(e.getKey())) continue;
            String old = values.put(e.getKey(), e.getValue());
            if (!possible.contains(name(block, values))) values.put(e.getKey(), old);
        }
        return name(block, values);
    }

    static String name(String block, Map<String, String> values) {
        if (values.isEmpty()) return block;
        StringBuilder b = new StringBuilder(block).append('[');
        boolean first = true;
        for (Map.Entry<String, String> e : values.entrySet()) {
            if (!first) b.append(',');
            first = false;
            b.append(e.getKey()).append('=').append(e.getValue());
        }
        return b.append(']').toString();
    }

    /** The properties of a state, in the order the state names them. */
    static Map<String, String> properties(String state) {
        Map<String, String> values = new LinkedHashMap<String, String>();
        int bracket = state.indexOf('[');
        if (bracket < 0) return values;
        for (String pair : state.substring(bracket + 1, state.length() - 1).split(",")) {
            int eq = pair.indexOf('=');
            values.put(pair.substring(0, eq), pair.substring(eq + 1));
        }
        return values;
    }

    /** The value of one property of a state, or null. */
    static String get(String state, String property) {
        return properties(state).get(property);
    }

    /** Every state of a block as numbers, in the snapshot's order. */
    static int[] possible(String block) {
        List<String> list = POSSIBLE.get(block);
        int[] ids = new int[list.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = BlockStates.id(list.get(i));
        return ids;
    }

    static List<String> lines(String name) {
        InputStream stream = States.class.getResourceAsStream("/" + Core.MOD_ID + "/" + name);
        if (stream == null) throw new IllegalStateException("missing resource " + name);
        List<String> lines = new ArrayList<String>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) if (!line.isEmpty()) lines.add(line);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return lines;
    }
}
