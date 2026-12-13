package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.noise.ImprovedNoise;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The snapshot's layered overworld biome source (Layers.getDefaultLayer with default settings): a chain of layers
 * that each turn the grid of the layer before into a finer or changed one. Every layer is a pure function of its
 * position; the caches only remember answers. Each thread builds its own chain, so no layer is shared.
 */
final class Layers {
    private static final int CACHE = 1024;
    private static final Map<String, Integer> IDS = new HashMap<String, Integer>();
    private static final int[] CATEGORY = new int[256], TEMPERATURE = new int[256], MUTATED = new int[256];
    private static final boolean[] REGISTERED = new boolean[256], SNOW = new boolean[256], IS_MUTATED = new boolean[256];
    private static final int CATEGORY_NONE, CATEGORY_JUNGLE, TEMPERATURE_MEDIUM;

    static {
        Map<String, Integer> categories = new HashMap<String, Integer>(), temperatures = new HashMap<String, Integer>();
        for (String line : Palette.lines("layer_biomes.txt")) {
            String[] p = line.split(" ");
            int id = Integer.parseInt(p[0]);
            IDS.put(p[1], id);
            REGISTERED[id] = true;
            CATEGORY[id] = index(categories, p[2]);
            SNOW[id] = p[3].equals("snow");
            TEMPERATURE[id] = index(temperatures, p[4]);
            IS_MUTATED[id] = Boolean.parseBoolean(p[5]);
            MUTATED[id] = Integer.parseInt(p[6]);
        }
        CATEGORY_NONE = index(categories, "none");
        CATEGORY_JUNGLE = index(categories, "jungle");
        TEMPERATURE_MEDIUM = index(temperatures, "medium");
    }

    private static int index(Map<String, Integer> map, String key) {
        Integer i = map.get(key);
        if (i == null) map.put(key, i = map.size());
        return i;
    }

    static int id(String name) {
        Integer id = IDS.get("minecraft:" + name);
        if (id == null) throw new IllegalArgumentException(name);
        return id;
    }

    /** The registered biome numbers, in the order the snapshot lists them. */
    static List<String> names() {
        return Palette.lines("layer_biomes.txt");
    }

    private static final int OCEAN = id("ocean"), WARM_OCEAN = id("warm_ocean"), LUKEWARM_OCEAN = id("lukewarm_ocean"),
        COLD_OCEAN = id("cold_ocean"), FROZEN_OCEAN = id("frozen_ocean"), DEEP_OCEAN = id("deep_ocean"),
        DEEP_WARM_OCEAN = id("deep_warm_ocean"), DEEP_LUKEWARM_OCEAN = id("deep_lukewarm_ocean"),
        DEEP_COLD_OCEAN = id("deep_cold_ocean"), DEEP_FROZEN_OCEAN = id("deep_frozen_ocean");
    private static final int PLAINS = id("plains"), DESERT = id("desert"), MOUNTAINS = id("mountains"), FOREST = id("forest"),
        TAIGA = id("taiga"), SWAMP = id("swamp"), RIVER = id("river"), FROZEN_RIVER = id("frozen_river"),
        SNOWY_TUNDRA = id("snowy_tundra"), SNOWY_MOUNTAINS = id("snowy_mountains"), MUSHROOM_FIELDS = id("mushroom_fields"),
        MUSHROOM_FIELD_SHORE = id("mushroom_field_shore"), BEACH = id("beach"), DESERT_HILLS = id("desert_hills"),
        WOODED_HILLS = id("wooded_hills"), TAIGA_HILLS = id("taiga_hills"), MOUNTAIN_EDGE = id("mountain_edge"),
        JUNGLE = id("jungle"), JUNGLE_HILLS = id("jungle_hills"), JUNGLE_EDGE = id("jungle_edge"), STONE_SHORE = id("stone_shore"),
        SNOWY_BEACH = id("snowy_beach"), BIRCH_FOREST = id("birch_forest"), BIRCH_FOREST_HILLS = id("birch_forest_hills"),
        DARK_FOREST = id("dark_forest"), SNOWY_TAIGA = id("snowy_taiga"), SNOWY_TAIGA_HILLS = id("snowy_taiga_hills"),
        GIANT_TREE_TAIGA = id("giant_tree_taiga"), GIANT_TREE_TAIGA_HILLS = id("giant_tree_taiga_hills"),
        WOODED_MOUNTAINS = id("wooded_mountains"), SAVANNA = id("savanna"), SAVANNA_PLATEAU = id("savanna_plateau"),
        BADLANDS = id("badlands"), WOODED_BADLANDS_PLATEAU = id("wooded_badlands_plateau"), BADLANDS_PLATEAU = id("badlands_plateau"),
        SUNFLOWER_PLAINS = id("sunflower_plains"), BAMBOO_JUNGLE = id("bamboo_jungle"), BAMBOO_JUNGLE_HILLS = id("bamboo_jungle_hills"),
        ERODED_BADLANDS = id("eroded_badlands"), MODIFIED_WOODED_BADLANDS_PLATEAU = id("modified_wooded_badlands_plateau"),
        MODIFIED_BADLANDS_PLATEAU = id("modified_badlands_plateau");
    private static final int[] WARM = {DESERT, DESERT, DESERT, SAVANNA, SAVANNA, PLAINS};
    private static final int[] MEDIUM = {FOREST, DARK_FOREST, MOUNTAINS, PLAINS, BIRCH_FOREST, SWAMP};
    private static final int[] COLD = {FOREST, MOUNTAINS, TAIGA, PLAINS};
    private static final int[] ICE = {SNOWY_TUNDRA, SNOWY_TUNDRA, SNOWY_TUNDRA, SNOWY_TAIGA};

    private final long worldSeed;
    private final int biomeSize;
    private final ImprovedNoise biomeNoise;
    private final ThreadLocal<Area> chains = new ThreadLocal<Area>();

    /** {@code largeBiomes}: the world is of the large biomes type, which zooms biomes two more times. */
    Layers(long worldSeed, boolean largeBiomes) {
        this.worldSeed = worldSeed;
        biomeSize = largeBiomes ? 6 : 4;
        biomeNoise = new ImprovedNoise(new Random(worldSeed));
    }

    /** The biome number of a 4 by 4 column. */
    int get(int x, int z) {
        Area chain = chains.get();
        if (chain == null) chains.set(chain = build());
        return chain.get(x, z);
    }

    private static boolean shallow(int i) {
        return i == WARM_OCEAN || i == LUKEWARM_OCEAN || i == OCEAN || i == COLD_OCEAN || i == FROZEN_OCEAN;
    }

    private static boolean ocean(int i) {
        return shallow(i) || i == DEEP_WARM_OCEAN || i == DEEP_LUKEWARM_OCEAN || i == DEEP_OCEAN || i == DEEP_COLD_OCEAN || i == DEEP_FROZEN_OCEAN;
    }

    private static boolean known(int i) {
        return i >= 0 && i < 256 && REGISTERED[i];
    }

    private static boolean same(int i, int j) {
        if (i == j) return true;
        if (!known(i) || !known(j)) return false;
        if (i == WOODED_BADLANDS_PLATEAU || i == BADLANDS_PLATEAU) return j == WOODED_BADLANDS_PLATEAU || j == BADLANDS_PLATEAU;
        return CATEGORY[i] != CATEGORY_NONE && CATEGORY[j] != CATEGORY_NONE && CATEGORY[i] == CATEGORY[j];
    }

    /** Biome.getMutatedVariant, or -1. */
    private static int mutated(int i) {
        return known(i) ? MUTATED[i] : -1;
    }

    private Area build() {
        Area a = new Layer(1L, (c, x, z) -> x == 0 && z == 0 ? 1 : c.next(10) == 0 ? 1 : OCEAN);
        a = zoom(2000L, a, true);
        a = addIsland(1L, a);
        a = zoom(2001L, a, false);
        a = addIsland(2L, a);
        a = addIsland(50L, a);
        a = addIsland(70L, a);
        a = castle(2L, a, (c, n, e, s, w, m) -> shallow(m) && shallow(n) && shallow(e) && shallow(w) && shallow(s) && c.next(2) == 0 ? 1 : m);
        Area ocean = new Layer(2L, (c, x, z) -> {
            double d = biomeNoise.noise(x / 8.0, z / 8.0, 0.0, 0.0, 0.0);
            if (d > 0.4) return WARM_OCEAN;
            if (d > 0.2) return LUKEWARM_OCEAN;
            if (d < -0.4) return FROZEN_OCEAN;
            return d < -0.2 ? COLD_OCEAN : OCEAN;
        });
        for (int k = 0; k < 6; k++) ocean = zoom(2001L + k, ocean, false);
        a = point(2L, a, (c, i) -> {
            if (shallow(i)) return i;
            int r = c.next(6);
            return r == 0 ? 4 : r == 1 ? 3 : 1;
        });
        a = addIsland(3L, a);
        a = castle(2L, a, (c, n, e, s, w, m) -> m != 1 || n != 3 && e != 3 && w != 3 && s != 3 && n != 4 && e != 4 && w != 4 && s != 4 ? m : 2);
        a = castle(2L, a, (c, n, e, s, w, m) -> m != 4 || n != 1 && e != 1 && w != 1 && s != 1 && n != 2 && e != 2 && w != 2 && s != 2 ? m : 3);
        a = point(3L, a, (c, i) -> {
            if (!shallow(i) && c.next(13) == 0) i |= 1 + c.next(15) << 8 & 3840;
            return i;
        });
        a = zoom(2002L, a, false);
        a = zoom(2003L, a, false);
        a = addIsland(4L, a);
        a = bishop(5L, a, (c, i, j, k, l, m) -> shallow(m) && shallow(l) && shallow(i) && shallow(k) && shallow(j) && c.next(100) == 0 ? MUSHROOM_FIELDS : m);
        a = castle(4L, a, (c, n, e, s, w, m) -> {
            if (!shallow(m)) return m;
            int count = (shallow(n) ? 1 : 0) + (shallow(e) ? 1 : 0) + (shallow(w) ? 1 : 0) + (shallow(s) ? 1 : 0);
            if (count <= 3) return m;
            if (m == WARM_OCEAN) return DEEP_WARM_OCEAN;
            if (m == LUKEWARM_OCEAN) return DEEP_LUKEWARM_OCEAN;
            if (m == OCEAN) return DEEP_OCEAN;
            if (m == COLD_OCEAN) return DEEP_COLD_OCEAN;
            if (m == FROZEN_OCEAN) return DEEP_FROZEN_OCEAN;
            return DEEP_OCEAN;
        });
        Area river = point(100L, a, (c, i) -> shallow(i) ? i : c.next(299999) + 2);
        Area biome = point(200L, a, Layers::initBiome);
        biome = point(1001L, biome, (c, i) -> c.next(10) == 0 && i == JUNGLE ? BAMBOO_JUNGLE : i);
        biome = zoom(1000L, biome, false);
        biome = zoom(1001L, biome, false);
        biome = castle(1000L, biome, Layers::edge);
        Area hills = zoom(1001L, zoom(1000L, river, false), false);
        biome = hills(biome, hills);
        river = zoom(1001L, zoom(1000L, river, false), false);
        for (int k = 0; k < 4; k++) river = zoom(1000L + k, river, false);
        river = castle(1L, river, (c, n, e, s, w, m) -> {
            int f = riverFilter(m);
            return f == riverFilter(w) && f == riverFilter(n) && f == riverFilter(e) && f == riverFilter(s) ? -1 : RIVER;
        });
        river = castle(1000L, river, Layers::smooth);
        biome = point(1001L, biome, (c, i) -> c.next(57) == 0 && i == PLAINS ? SUNFLOWER_PLAINS : i);
        for (int k = 0; k < biomeSize; k++) {
            biome = zoom(1000L + k, biome, false);
            if (k == 0) biome = addIsland(3L, biome);
            if (k == 1 || biomeSize == 1) biome = castle(1000L, biome, Layers::shore);
        }
        biome = castle(1000L, biome, Layers::smooth);
        Area land = biome, rivers = river, oceans = ocean;
        Area mixed = new Layer(100L, (c, x, z) -> {
            int k = land.get(x, z), l = rivers.get(x, z);
            if (ocean(k)) return k;
            if (l != RIVER) return k;
            if (k == SNOWY_TUNDRA) return FROZEN_RIVER;
            return k != MUSHROOM_FIELDS && k != MUSHROOM_FIELD_SHORE ? l & 0xFF : MUSHROOM_FIELD_SHORE;
        });
        return new Layer(100L, (c, x, z) -> {
            int k = mixed.get(x, z), l = oceans.get(x, z);
            if (!ocean(k)) return k;
            for (int o = -8; o <= 8; o += 4) {
                for (int p = -8; p <= 8; p += 4) {
                    if (!ocean(mixed.get(x + o, z + p))) {
                        if (l == WARM_OCEAN) return LUKEWARM_OCEAN;
                        if (l == FROZEN_OCEAN) return COLD_OCEAN;
                    }
                }
            }
            if (k == DEEP_OCEAN) {
                if (l == LUKEWARM_OCEAN) return DEEP_LUKEWARM_OCEAN;
                if (l == OCEAN) return DEEP_OCEAN;
                if (l == COLD_OCEAN) return DEEP_COLD_OCEAN;
                if (l == FROZEN_OCEAN) return DEEP_FROZEN_OCEAN;
            }
            return l;
        });
    }

    private static int riverFilter(int i) {
        return i >= 2 ? 2 + (i & 1) : i;
    }

    private static int initBiome(Context c, int i) {
        int j = (i & 3840) >> 8;
        i &= -3841;
        if (ocean(i) || i == MUSHROOM_FIELDS) return i;
        switch (i) {
            case 1:
                if (j > 0) return c.next(3) == 0 ? BADLANDS_PLATEAU : WOODED_BADLANDS_PLATEAU;
                return WARM[c.next(WARM.length)];
            case 2:
                if (j > 0) return JUNGLE;
                return MEDIUM[c.next(MEDIUM.length)];
            case 3:
                if (j > 0) return GIANT_TREE_TAIGA;
                return COLD[c.next(COLD.length)];
            case 4:
                return ICE[c.next(ICE.length)];
            default:
                return MUSHROOM_FIELDS;
        }
    }

    private static int edge(Context c, int i, int j, int k, int l, int m) {
        int[] out = new int[1];
        if (checkEdge(out, i, j, k, l, m, MOUNTAINS, MOUNTAIN_EDGE)
            || checkEdgeStrict(out, i, j, k, l, m, WOODED_BADLANDS_PLATEAU, BADLANDS)
            || checkEdgeStrict(out, i, j, k, l, m, BADLANDS_PLATEAU, BADLANDS)
            || checkEdgeStrict(out, i, j, k, l, m, GIANT_TREE_TAIGA, TAIGA)) {
            return out[0];
        }
        if (m == DESERT && (i == SNOWY_TUNDRA || j == SNOWY_TUNDRA || l == SNOWY_TUNDRA || k == SNOWY_TUNDRA)) return WOODED_MOUNTAINS;
        if (m == SWAMP) {
            if (i == DESERT || j == DESERT || l == DESERT || k == DESERT || i == SNOWY_TAIGA || j == SNOWY_TAIGA || l == SNOWY_TAIGA
                || k == SNOWY_TAIGA || i == SNOWY_TUNDRA || j == SNOWY_TUNDRA || l == SNOWY_TUNDRA || k == SNOWY_TUNDRA) {
                return PLAINS;
            }
            if (i == JUNGLE || k == JUNGLE || j == JUNGLE || l == JUNGLE || i == BAMBOO_JUNGLE || k == BAMBOO_JUNGLE || j == BAMBOO_JUNGLE || l == BAMBOO_JUNGLE) {
                return JUNGLE_EDGE;
            }
        }
        return m;
    }

    private static boolean checkEdge(int[] out, int i, int j, int k, int l, int m, int n, int o) {
        if (!same(m, n)) return false;
        out[0] = validEdge(i, n) && validEdge(j, n) && validEdge(l, n) && validEdge(k, n) ? m : o;
        return true;
    }

    private static boolean checkEdgeStrict(int[] out, int i, int j, int k, int l, int m, int n, int o) {
        if (m != n) return false;
        out[0] = same(i, n) && same(j, n) && same(l, n) && same(k, n) ? m : o;
        return true;
    }

    private static boolean validEdge(int i, int j) {
        if (same(i, j)) return true;
        if (!known(i) || !known(j)) return false;
        return TEMPERATURE[i] == TEMPERATURE[j] || TEMPERATURE[i] == TEMPERATURE_MEDIUM || TEMPERATURE[j] == TEMPERATURE_MEDIUM;
    }

    private static int smooth(Context c, int i, int j, int k, int l, int m) {
        boolean bl = j == l, bl2 = i == k;
        if (bl == bl2) return bl ? (c.next(2) == 0 ? l : i) : m;
        return bl ? l : i;
    }

    private static int shore(Context c, int i, int j, int k, int l, int m) {
        if (m == MUSHROOM_FIELDS) {
            if (shallow(i) || shallow(j) || shallow(k) || shallow(l)) return MUSHROOM_FIELD_SHORE;
        } else if (known(m) && CATEGORY[m] == CATEGORY_JUNGLE) {
            if (!jungleCompatible(i) || !jungleCompatible(j) || !jungleCompatible(k) || !jungleCompatible(l)) return JUNGLE_EDGE;
            if (ocean(i) || ocean(j) || ocean(k) || ocean(l)) return BEACH;
        } else if (m != MOUNTAINS && m != WOODED_MOUNTAINS && m != MOUNTAIN_EDGE) {
            if (known(m) && SNOW[m]) {
                if (!ocean(m) && (ocean(i) || ocean(j) || ocean(k) || ocean(l))) return SNOWY_BEACH;
            } else if (m != BADLANDS && m != WOODED_BADLANDS_PLATEAU) {
                if (!ocean(m) && m != RIVER && m != SWAMP && (ocean(i) || ocean(j) || ocean(k) || ocean(l))) return BEACH;
            } else if (!ocean(i) && !ocean(j) && !ocean(k) && !ocean(l) && (!mesa(i) || !mesa(j) || !mesa(k) || !mesa(l))) {
                return DESERT;
            }
        } else if (!ocean(m) && (ocean(i) || ocean(j) || ocean(k) || ocean(l))) {
            return STONE_SHORE;
        }
        return m;
    }

    private static boolean jungleCompatible(int i) {
        if (known(i) && CATEGORY[i] == CATEGORY_JUNGLE) return true;
        return i == JUNGLE_EDGE || i == JUNGLE || i == JUNGLE_HILLS || i == FOREST || i == TAIGA || ocean(i);
    }

    private static boolean mesa(int i) {
        return i == BADLANDS || i == WOODED_BADLANDS_PLATEAU || i == BADLANDS_PLATEAU || i == ERODED_BADLANDS
            || i == MODIFIED_WOODED_BADLANDS_PLATEAU || i == MODIFIED_BADLANDS_PLATEAU;
    }

    private Area hills(Area biome, Area hills) {
        return new Layer(1000L, (c, x, z) -> {
            int k = biome.get(x, z);
            int l = hills.get(x, z);
            int m = (l - 2) % 29;
            if (!shallow(k) && l >= 2 && m == 1 && (!known(k) || !IS_MUTATED[k])) {
                int v = mutated(k);
                return v < 0 ? k : v;
            }
            if (c.next(3) == 0 || m == 0) {
                int n = k;
                if (k == DESERT) n = DESERT_HILLS;
                else if (k == FOREST) n = WOODED_HILLS;
                else if (k == BIRCH_FOREST) n = BIRCH_FOREST_HILLS;
                else if (k == DARK_FOREST) n = PLAINS;
                else if (k == TAIGA) n = TAIGA_HILLS;
                else if (k == GIANT_TREE_TAIGA) n = GIANT_TREE_TAIGA_HILLS;
                else if (k == SNOWY_TAIGA) n = SNOWY_TAIGA_HILLS;
                else if (k == PLAINS) n = c.next(3) == 0 ? WOODED_HILLS : FOREST;
                else if (k == SNOWY_TUNDRA) n = SNOWY_MOUNTAINS;
                else if (k == JUNGLE) n = JUNGLE_HILLS;
                else if (k == BAMBOO_JUNGLE) n = BAMBOO_JUNGLE_HILLS;
                else if (k == OCEAN) n = DEEP_OCEAN;
                else if (k == LUKEWARM_OCEAN) n = DEEP_LUKEWARM_OCEAN;
                else if (k == COLD_OCEAN) n = DEEP_COLD_OCEAN;
                else if (k == FROZEN_OCEAN) n = DEEP_FROZEN_OCEAN;
                else if (k == MOUNTAINS) n = WOODED_MOUNTAINS;
                else if (k == SAVANNA) n = SAVANNA_PLATEAU;
                else if (same(k, WOODED_BADLANDS_PLATEAU)) n = BADLANDS;
                else if ((k == DEEP_OCEAN || k == DEEP_LUKEWARM_OCEAN || k == DEEP_COLD_OCEAN || k == DEEP_FROZEN_OCEAN) && c.next(3) == 0) {
                    n = c.next(2) == 0 ? PLAINS : FOREST;
                }
                if (m == 0 && n != k) {
                    int v = mutated(n);
                    n = v < 0 ? k : v;
                }
                if (n != k) {
                    int o = 0;
                    if (same(biome.get(x, z - 1), k)) o++;
                    if (same(biome.get(x + 1, z), k)) o++;
                    if (same(biome.get(x - 1, z), k)) o++;
                    if (same(biome.get(x, z + 1), k)) o++;
                    if (o >= 3) return n;
                }
            }
            return k;
        });
    }

    private Area addIsland(long salt, Area parent) {
        return bishop(salt, parent, (c, i, j, k, l, m) -> {
            if (!shallow(m) || shallow(l) && shallow(k) && shallow(i) && shallow(j)) {
                if (!shallow(m) && (shallow(l) || shallow(i) || shallow(k) || shallow(j)) && c.next(5) == 0) {
                    if (shallow(l)) return m == 4 ? 4 : l;
                    if (shallow(i)) return m == 4 ? 4 : i;
                    if (shallow(k)) return m == 4 ? 4 : k;
                    if (shallow(j)) return m == 4 ? 4 : j;
                }
                return m;
            }
            int n = 1, o = 1;
            if (!shallow(l) && c.next(n++) == 0) o = l;
            if (!shallow(k) && c.next(n++) == 0) o = k;
            if (!shallow(i) && c.next(n++) == 0) o = i;
            if (!shallow(j) && c.next(n++) == 0) o = j;
            if (c.next(3) == 0) return o;
            return o == 4 ? 4 : m;
        });
    }

    private Area zoom(long salt, Area parent, boolean fuzzy) {
        Context c = new Context(worldSeed, salt);
        return new Area() {
            int compute(int x, int z) {
                int k = parent.get(x >> 1, z >> 1);
                c.init(x >> 1 << 1, z >> 1 << 1);
                int l = x & 1, m = z & 1;
                if (l == 0 && m == 0) return k;
                int n = parent.get(x >> 1, z + 1 >> 1);
                int o = c.random(k, n);
                if (l == 0 && m == 1) return o;
                int p = parent.get(x + 1 >> 1, z >> 1);
                int q = c.random(k, p);
                if (l == 1 && m == 0) return q;
                int r = parent.get(x + 1 >> 1, z + 1 >> 1);
                return fuzzy ? c.random(k, p, n, r) : mode(c, k, p, n, r);
            }
        };
    }

    private static int mode(Context c, int i, int j, int k, int l) {
        if (j == k && k == l) return j;
        if (i == j && i == k) return i;
        if (i == j && i == l) return i;
        if (i == k && i == l) return i;
        if (i == j && k != l) return i;
        if (i == k && j != l) return i;
        if (i == l && j != k) return i;
        if (j == k && i != l) return j;
        if (j == l && i != k) return j;
        return k == l && i != j ? k : c.random(i, j, k, l);
    }

    /** A layer that reads its parent at the same position. */
    private Area point(long salt, Area parent, PointRule rule) {
        return new Layer(salt, (c, x, z) -> rule.apply(c, parent.get(x, z)));
    }

    /** A layer that reads its parent at the position and its four sides: north, east, south, west, centre. */
    private Area castle(long salt, Area parent, CrossRule rule) {
        return new Layer(salt, (c, x, z) -> rule.apply(c, parent.get(x, z - 1), parent.get(x + 1, z), parent.get(x, z + 1), parent.get(x - 1, z), parent.get(x, z)));
    }

    /** A layer that reads its parent at the position and its four corners. */
    private Area bishop(long salt, Area parent, CrossRule rule) {
        return new Layer(salt, (c, x, z) -> rule.apply(c, parent.get(x - 1, z + 1), parent.get(x + 1, z + 1), parent.get(x + 1, z - 1), parent.get(x - 1, z - 1), parent.get(x, z)));
    }

    private interface PixelRule { int apply(Context c, int x, int z); }

    private interface PointRule { int apply(Context c, int i); }

    private interface CrossRule { int apply(Context c, int i, int j, int k, int l, int m); }

    /** A grid with a cache of the answers it gave. */
    private abstract static class Area {
        private final long[] keys = new long[CACHE];
        private final int[] values = new int[CACHE];
        private final boolean[] filled = new boolean[CACHE];

        final int get(int x, int z) {
            long key = x & 0xFFFFFFFFL | (long) z << 32;
            long h = key * 0x9E3779B97F4A7C15L;
            int slot = (int) (h ^ h >>> 32) & CACHE - 1;
            if (filled[slot] && keys[slot] == key) return values[slot];
            int value = compute(x, z);
            keys[slot] = key;
            values[slot] = value;
            filled[slot] = true;
            return value;
        }

        abstract int compute(int x, int z);
    }

    /** A layer whose random starts from its position for every answer. */
    private final class Layer extends Area {
        private final Context context;
        private final PixelRule rule;

        Layer(long salt, PixelRule rule) {
            context = new Context(worldSeed, salt);
            this.rule = rule;
        }

        int compute(int x, int z) {
            context.init(x, z);
            return rule.apply(context, x, z);
        }
    }

    /** The snapshot's LazyAreaContext: a seed mixed from the world seed and a salt, and a random per position. */
    private static final class Context {
        private final long seed;
        private long rval;

        Context(long worldSeed, long salt) {
            long n = lcg(salt, salt);
            n = lcg(n, salt);
            n = lcg(n, salt);
            long o = lcg(worldSeed, n);
            o = lcg(o, n);
            seed = lcg(o, n);
        }

        void init(long x, long z) {
            long n = lcg(seed, x);
            n = lcg(n, z);
            n = lcg(n, x);
            rval = lcg(n, z);
        }

        int next(int bound) {
            int i = (int) Math.floorMod(rval >> 24, (long) bound);
            rval = lcg(rval, seed);
            return i;
        }

        int random(int a, int b) {
            return next(2) == 0 ? a : b;
        }

        int random(int a, int b, int c, int d) {
            int i = next(4);
            return i == 0 ? a : i == 1 ? b : i == 2 ? c : d;
        }

        private static long lcg(long l, long m) {
            return l * (l * 6364136223846793005L + 1442695040888963407L) + m;
        }
    }
}
