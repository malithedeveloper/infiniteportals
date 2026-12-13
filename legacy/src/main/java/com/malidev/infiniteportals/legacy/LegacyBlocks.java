package com.malidev.infiniteportals.legacy;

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

/**
 * The snapshot's block states as Minecraft 1.7.10 to 1.12.2 stored blocks: a number and a metadata value, together a
 * key (number times 16 plus metadata). The table is the game's own flattening read backwards (tools/snapshot/Legacy.java).
 * A state those versions cannot show becomes the closest block they have, by the renames below; the version running
 * may lack even that (concrete came in 1.12), so a state gives a list of keys to try, best first, ending in stone.
 */
final class LegacyBlocks {
    static final int STONE = 1 << 4;
    private static final String[] COLORS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan",
        "purple", "blue", "brown", "green", "red", "black"};
    private static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "crimson", "warped"};

    /** Every state of a block name, in key order, with its first key. */
    private final Map<String, Map<String, Integer>> byName = new HashMap<String, Map<String, Integer>>();
    /** The snapshot's state of every key the game's flattening knew. */
    private final Map<Integer, String> byKey = new HashMap<Integer, String>();

    LegacyBlocks(InputStream table) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(table, StandardCharsets.UTF_8));
        for (String line; (line = reader.readLine()) != null; ) {
            int colon = line.indexOf(':'), space = line.indexOf(' ');
            int key = Integer.parseInt(line.substring(0, colon)) << 4 | Integer.parseInt(line.substring(colon + 1, space));
            String state = line.substring(space + 1);
            byKey.put(key, state);
            Map<String, Integer> states = byName.get(name(state));
            if (states == null) byName.put(name(state), states = new LinkedHashMap<String, Integer>());
            if (!states.containsKey(state)) states.put(state, key);
        }
    }

    /** The snapshot's state of a key, or null for a block the flattening did not know. */
    String state(int key) {
        return byKey.get(key);
    }

    /** Keys to try for a snapshot state, best first; the last is stone. */
    List<Integer> keys(String state) {
        Map<String, String> wanted = properties(state);
        List<Integer> keys = new ArrayList<Integer>();
        for (String name : names(name(state))) {
            Map<String, Integer> states = byName.get(name);
            if (states == null) continue;
            int best = -1, score = -1;
            for (Map.Entry<String, Integer> candidate : states.entrySet()) {
                int matching = 0;
                for (Map.Entry<String, String> property : properties(candidate.getKey()).entrySet()) {
                    if (property.getValue().equals(wanted.get(property.getKey()))) matching++;
                }
                if (matching > score) {
                    best = candidate.getValue();
                    score = matching;
                }
            }
            if (!keys.contains(best)) keys.add(best);
        }
        if (!keys.contains(STONE)) keys.add(STONE);
        return keys;
    }

    /** The block name and the names of blocks to show in its place, best first. */
    static List<String> names(String name) {
        List<String> names = new ArrayList<String>();
        names.add(name);
        String path = name.substring(name.indexOf(':') + 1);
        if (path.equals("cave_air") || path.equals("void_air")) names.add("minecraft:air");
        if (path.equals("bubble_column")) names.add("minecraft:water");
        // As the 1.15 port does, the nether woods become oak.
        for (String wood : new String[]{"crimson_", "warped_"}) {
            if (!path.contains(wood)) continue;
            path = path.replace(wood, "oak_").replace("oak_stem", "oak_log").replace("oak_hyphae", "oak_wood");
            names.add("minecraft:" + path);
        }
        if (path.startsWith("stripped_")) names.add("minecraft:" + (path = path.substring("stripped_".length())));
        // Before 1.13 buttons, pressure plates, trapdoors and signs were oak only.
        for (String wood : WOODS) {
            for (String kind : new String[]{"_button", "_pressure_plate", "_trapdoor", "_sign", "_wall_sign"}) {
                if (path.equals(wood + kind)) names.add("minecraft:oak" + kind);
            }
        }
        for (String color : COLORS) {
            // Beds and banners kept their colour in the block entity, which a chunk does not get here.
            if (path.equals(color + "_bed")) names.add("minecraft:red_bed");
            if (path.equals(color + "_banner")) names.add("minecraft:white_banner");
            if (path.equals(color + "_wall_banner")) names.add("minecraft:white_wall_banner");
            // The blocks of 1.12 in the colours older versions had.
            if (path.equals(color + "_concrete") || path.equals(color + "_concrete_powder")) names.add("minecraft:" + color + "_wool");
            if (path.equals(color + "_glazed_terracotta")) names.add("minecraft:" + color + "_terracotta");
        }
        // Slabs, stairs and walls of stones that had none become the stone itself.
        for (String kind : new String[]{"_slab", "_stairs", "_wall"}) {
            if (!path.endsWith(kind)) continue;
            String base = path.substring(0, path.length() - kind.length());
            names.add("minecraft:" + base);
            names.add("minecraft:" + base + "s");
        }
        if (path.equals("red_sandstone") || path.startsWith("red_sandstone_") || path.endsWith("_red_sandstone")) names.add("minecraft:sandstone");
        return names;
    }

    private static String name(String state) {
        int bracket = state.indexOf('[');
        return bracket < 0 ? state : state.substring(0, bracket);
    }

    private static Map<String, String> properties(String state) {
        Map<String, String> properties = new HashMap<String, String>();
        int bracket = state.indexOf('[');
        if (bracket < 0) return properties;
        for (String pair : state.substring(bracket + 1, state.length() - 1).split(",")) {
            int equals = pair.indexOf('=');
            properties.put(pair.substring(0, equals), pair.substring(equals + 1));
        }
        return properties;
    }

    /** The checks the self test runs: a few states with a known answer. Returns null or what went wrong. */
    String check() {
        Object[][] cases = {
            {"minecraft:air", 0}, {"minecraft:oak_log[axis=x]", 17 << 4 | 4}, {"minecraft:cave_air", 0},
            {"minecraft:oak_slab[type=top,waterlogged=true]", 126 << 4 | 8}, {"minecraft:crimson_planks", 5 << 4},
            {"minecraft:blue_bed[facing=north,occupied=false,part=head]", 26 << 4 | 10}, {"minecraft:andesite_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]", 1 << 4 | 5},
            {"minecraft:no_such_block", STONE},
        };
        for (Object[] c : cases) {
            int key = keys((String) c[0]).get(0);
            if (key != (Integer) c[1]) return "legacy block of " + c[0] + ": " + (key >> 4) + ":" + (key & 15);
        }
        return null;
    }
}
