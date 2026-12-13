package com.malidev.infiniteportals.core.gen;

import com.malidev.infiniteportals.core.Core;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.malidev.infiniteportals.core.DimHash;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.Special;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Compares the 43 hand-made dimensions with what the snapshot made (tools/snapshot/OracleSpecial.java, command suite):
 * the contract values of each, and whole chunks after decoration in a given order, with block entities, entities and
 * scheduled ticks. The templates and glyphs come from the snapshot jar on the test class path, as a platform provides
 * them; placed entities lose their UUID on both sides, as the snapshot gave them random ones.
 */
class SpecialOracleTest {
    private static final long[] TIMES = {0L, 1L, 2999L, 6000L, 11999L, 12000L, 18000L, 23999L, 24000L, 24001L, 123456789L, -5000L, 9876543210123L};
    private static final float[] PARTIALS = {0.0F, 0.5F, 0.99F};
    private static final int[][] COLUMNS = {{0, 0}, {1, 1}, {-1, -1}, {-1, 1}, {1, -1}, {0, 5}, {5, 0}, {-5, 0}, {0, -5}, {37, -80},
        {-160, 230}, {49, 49}, {100, 0}, {75, 25}, {123456, -654321}, {-30000000, 29999999}};
    private static final Pattern POS = Pattern.compile("Pos:\\[(-?[0-9.E-]+)d,(-?[0-9.E-]+)d,(-?[0-9.E-]+)d\\]");
    private static JsonObject suite;

    @BeforeAll static void load() throws Exception {
        assertNotNull(Core.snapshotFile("data/minecraft/structures/llama.nbt"),
            "the snapshot's files are not on the test class path: run python3 tools/snapshot/snapshot.py fetch once");
        try (InputStreamReader reader = new InputStreamReader(new GZIPInputStream(SpecialOracleTest.class.getResourceAsStream("/oracle-special.json.gz")), StandardCharsets.UTF_8)) {
            suite = JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static InfiniteDimension.WorldType type(JsonObject o) {
        return InfiniteDimension.WorldType.valueOf(o.get("type").getAsString().toUpperCase(Locale.ROOT));
    }

    @Test void contract() {
        for (JsonElement element : suite.getAsJsonArray("contract")) {
            JsonObject c = element.getAsJsonObject();
            int id = c.get("id").getAsInt();
            long seed = c.get("seed").getAsLong();
            InfiniteDimension d = InfiniteDimension.of(id, seed, type(c), false);
            String where = c.get("class").getAsString() + " " + id + " seed " + seed + " " + c.get("type").getAsString();
            assertEquals(c.get("zoomer").getAsString(), zoomerClass(d.zoomer()), where);
            assertEquals(c.get("skyLight").getAsBoolean(), d.hasSkyLight(), where + " sky light");
            assertEquals(c.get("requirePortalGen").getAsBoolean(), d.requirePortalGen(), where + " portal generation");
            assertEquals(c.get("ceiling").getAsBoolean(), d.hasCeiling(), where + " ceiling");
            assertEquals(c.get("ultraWarm").getAsBoolean(), d.isUltraWarm(), where + " ultra warm");
            assertEquals(c.get("natural").getAsBoolean(), d.isNatural(), where + " natural");
            assertEquals(c.get("mayRespawn").getAsBoolean(), d.mayRespawn(), where + " respawn");
            assertEquals(c.get("endSky").getAsBoolean(), d.isEndSky(), where + " end sky");
            assertEquals(c.get("sunSize").getAsFloat(), d.sunSize(), where + " sun size");
            assertEquals(c.get("moonSize").getAsFloat(), d.moonSize(), where + " moon size");
            assertArrayEquals(floats(c.get("sunTint")), d.sunTint(), where + " sun tint");
            assertArrayEquals(floats(c.get("moonTint")), d.moonTint(), where + " moon tint");
            assertEquals(c.get("cloudHeight").getAsFloat(), d.cloudHeight(), where + " clouds");
            assertArrayEquals(floats(c.get("brightness")), d.brightness(), where + " brightness");

            float[] time = new float[TIMES.length * PARTIALS.length];
            int n = 0;
            for (long l : TIMES) for (float f : PARTIALS) time[n++] = d.timeOfDay(l, f);
            assertArrayEquals(floats(c.get("timeOfDay")), time, where + " time of day");

            double[] fog = new double[18];
            n = 0;
            for (double[] v : new double[][] {{0.7, 0.8, 1.0}, {0.1, 0.25, 0.3}}) {
                for (float f : new float[] {0.0F, 0.3F, 1.0F}) {
                    double[] r = d.fogColor(v, f);
                    System.arraycopy(r, 0, fog, n, 3);
                    n += 3;
                }
            }
            assertArrayEquals(doubles(c.get("fog")), fog, where + " fog");

            JsonArray foggy = c.getAsJsonArray("foggy");
            for (int i = 0; i < COLUMNS.length; i++) assertEquals(foggy.get(i).getAsBoolean(), d.isFoggyAt(COLUMNS[i][0], COLUMNS[i][1]), where + " foggy");

            float[] lightmap = new float[768];
            n = 0;
            for (int i = 0; i < 16; i++) {
                for (int j = 0; j < 16; j++) {
                    float[] rgb = {0.3F, 0.6F, 0.9F};
                    d.modifyLightmap(i, j, rgb);
                    System.arraycopy(rgb, 0, lightmap, n, 3);
                    n += 3;
                }
            }
            assertArrayEquals(floats(c.get("lightmap")), lightmap, where + " lightmap");

            float[] shade = new float[12];
            for (int face = 0; face < 6; face++) {
                shade[face * 2] = d.blockShade(face, false);
                shade[face * 2 + 1] = d.blockShade(face, true);
            }
            assertArrayEquals(floats(c.get("shade")), shade, where + " shade");

            for (JsonElement e : c.getAsJsonArray("blockTints")) {
                JsonArray a = e.getAsJsonArray();
                assertArrayEquals(floats(a.get(4)), d.blockTint(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()), where + " block tint " + a);
            }
            for (JsonElement e : c.getAsJsonArray("entityTints")) {
                JsonArray a = e.getAsJsonArray();
                int x = (int) Math.floor(a.get(1).getAsDouble()), y = (int) Math.floor(a.get(2).getAsDouble()), z = (int) Math.floor(a.get(3).getAsDouble());
                assertArrayEquals(floats(a.get(4)), d.entityTint(a.get(0).getAsInt(), x, y, z), where + " entity tint " + a);
            }

            assertEquals(c.get("seaLevel").getAsInt(), d.seaLevel(), where + " sea level");
            assertEquals(c.get("genDepth").getAsInt(), d.genDepth(), where + " generation depth");
            for (JsonElement e : c.getAsJsonArray("baseHeights")) {
                JsonArray a = e.getAsJsonArray();
                int x = a.get(0).getAsInt(), z = a.get(1).getAsInt();
                assertEquals(a.get(2).getAsInt(), d.baseHeight(x, z, false), where + " base height at " + x + "," + z);
                assertEquals(a.get(3).getAsInt(), d.baseHeight(x, z, true), where + " ocean floor at " + x + "," + z);
            }
            for (JsonElement e : c.getAsJsonArray("noiseBiomes")) {
                JsonArray a = e.getAsJsonArray();
                assertEquals(a.get(3).getAsInt(), d.noiseBiome(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()).id, where + " noise biome " + a);
            }
            for (JsonElement e : c.getAsJsonArray("biomes")) {
                JsonArray a = e.getAsJsonArray();
                assertEquals(a.get(3).getAsInt(), d.biome(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()).id, where + " biome " + a);
            }
        }
    }

    @Test void chunks() {
        List<String> failures = new ArrayList<String>();
        for (JsonElement element : suite.getAsJsonArray("jobs")) {
            JsonObject job = element.getAsJsonObject();
            int id = job.get("dimension").getAsInt();
            long seed = job.get("seed").getAsLong();
            if (Special.byId(id) == Special.LAST_PAGE) DimHash.of("");
            InfiniteDimension d = InfiniteDimension.of(id, seed, type(job), job.get("structures").getAsBoolean());
            String where = job.get("special").getAsString() + " seed " + seed + " " + job.get("type").getAsString()
                + (job.get("structures").getAsBoolean() ? "" : " no structures");
            World world = new World(d);
            String order = job.get("order").getAsString();
            if (!order.isEmpty()) {
                for (String pair : order.split(";")) {
                    String[] p = pair.split(",");
                    world.decorate(Integer.parseInt(p[0]), Integer.parseInt(p[1]));
                }
            }
            for (JsonElement c : job.getAsJsonArray("chunks")) compare(c.getAsJsonObject(), world, where, failures);
        }
        if (!failures.isEmpty()) fail(failures.size() + " chunks differ:\n" + String.join("\n", failures));
    }

    private static void compare(JsonObject c, World world, String where, List<String> failures) {
        int cx = c.get("x").getAsInt(), cz = c.get("z").getAsInt();
        where += " chunk " + cx + "," + cz;
        Column column = world.column(cx, cz);
        // The oracle lists columns one after the other, x then z, each from y 0 up.
        JsonArray palette = c.getAsJsonArray("palette"), runs = c.getAsJsonArray("runs");
        int i = 0, diffs = 0;
        String first = null;
        for (int r = 0; r < runs.size(); r += 2) {
            String state = palette.get(runs.get(r).getAsInt()).getAsString();
            for (int n = runs.get(r + 1).getAsInt(); n > 0; n--, i++) {
                String actual = BlockStates.name(column.states[i]);
                if (state.equals(actual)) continue;
                if (diffs++ == 0) first = "x " + i / 4096 + " z " + i / 256 % 16 + " y " + i % 256 + ": expected " + state + ", got " + actual;
            }
        }
        if (diffs > 0) failures.add(where + ": " + diffs + " blocks differ, first at " + first);
        List<String> expected = strings(c.getAsJsonArray("blockEntities")), actual = new ArrayList<String>(column.blockEntities.values());
        Collections.sort(expected);
        Collections.sort(actual);
        if (!expected.equals(actual)) failures.add(where + ": block entities differ\n  expected " + expected + "\n  got      " + actual);
        if (!strings(c.getAsJsonArray("entities")).equals(column.entities)) {
            failures.add(where + ": entities differ\n  expected " + strings(c.getAsJsonArray("entities")) + "\n  got      " + column.entities);
        }
        if (!c.getAsJsonArray("blockTicks").equals(ticks(column.blockTicks))) failures.add(where + ": block ticks differ, expected " + c.get("blockTicks") + ", got " + ticks(column.blockTicks));
        if (!c.getAsJsonArray("fluidTicks").equals(ticks(column.fluidTicks))) failures.add(where + ": fluid ticks differ, expected " + c.get("fluidTicks") + ", got " + ticks(column.fluidTicks));
    }

    /** Positions as the oracle sorts them: x, then y, then z. */
    private static JsonArray ticks(TreeSet<Integer> ticks) {
        JsonArray a = new JsonArray();
        for (int t : ticks) {
            JsonArray p = new JsonArray();
            p.add(t >> 16);
            p.add(t >> 4 & 4095);
            p.add(t & 15);
            a.add(p);
        }
        return a;
    }

    /** One chunk of the test world: states indexed x, then z, then y, as the oracle lists them. */
    private static final class Column {
        final int[] states = new int[65536];
        final TreeMap<Integer, String> blockEntities = new TreeMap<Integer, String>();
        final List<String> entities = new ArrayList<String>();
        final TreeSet<Integer> blockTicks = new TreeSet<Integer>(), fluidTicks = new TreeSet<Integer>();

        static int index(int x, int y, int z) {
            return ((x & 15) * 16 + (z & 15)) * 256 + y;
        }

        void set(int x, int y, int z, int state) {
            states[index(x, y, z)] = state;
            blockEntities.remove(index(x, y, z));
        }

        static int tick(int x, int y, int z) {
            return (x & 15) << 16 | y << 4 | z & 15;
        }
    }

    /** Chunks filled by the dimension when first touched, the way a region around a decorated chunk has its terrain. */
    private static final class World implements WorldWriter {
        private static final Map<Integer, boolean[]> FACTS = new HashMap<Integer, boolean[]>();
        private static final Map<String, boolean[]> DEFAULTS = defaults();
        final InfiniteDimension dimension;
        final Map<Long, Column> columns = new HashMap<Long, Column>();

        World(InfiniteDimension dimension) {
            this.dimension = dimension;
        }

        Column column(final int cx, final int cz) {
            long key = (long) cx << 32 | cz & 0xFFFFFFFFL;
            Column c = columns.get(key);
            if (c != null) return c;
            final Column column = new Column();
            columns.put(key, column);
            dimension.fill(cx, cz, new ChunkWriter() {
                public void set(int x, int y, int z, int state) { column.set(x, y, z, state); }

                public void blockEntity(int x, int y, int z, String snbt) { column.blockEntities.put(Column.index(x, y, z), snbt); }

                public void blockTick(int x, int y, int z) { column.blockTicks.add(Column.tick(x, y, z)); }

                public void fluidTick(int x, int y, int z) { column.fluidTicks.add(Column.tick(x, y, z)); }
            });
            return column;
        }

        void decorate(int cx, int cz) {
            column(cx, cz);
            dimension.decorate(cx, cz, this);
        }

        public int get(int x, int y, int z) {
            return column(x >> 4, z >> 4).states[Column.index(x, y, z)];
        }

        public void set(int x, int y, int z, int state) {
            column(x >> 4, z >> 4).set(x, y, z, state);
        }

        public int height(int x, int z, boolean noLeaves) {
            Column c = column(x >> 4, z >> 4);
            for (int y = 255; y >= 0; y--) {
                boolean[] f = facts(c.states[Column.index(x, y, z)]);
                if ((f[0] || f[1]) && !(noLeaves && f[2])) return y + 1;
            }
            return 0;
        }

        public void blockEntity(int x, int y, int z, String snbt) {
            column(x >> 4, z >> 4).blockEntities.put(Column.index(x, y, z), snbt);
        }

        public void entity(String snbt) {
            Matcher m = POS.matcher(snbt);
            if (!m.find()) throw new AssertionError("no position in " + snbt);
            column((int) Math.floor(Double.parseDouble(m.group(1)) / 16.0), (int) Math.floor(Double.parseDouble(m.group(3)) / 16.0)).entities.add(snbt);
        }

        public void blockTick(int x, int y, int z) {
            column(x >> 4, z >> 4).blockTicks.add(Column.tick(x, y, z));
        }

        public void fluidTick(int x, int y, int z) {
            column(x >> 4, z >> 4).fluidTicks.add(Column.tick(x, y, z));
        }

        /** Blocks motion, holds a fluid, is leaves: from the default state of the block, a waterlogged state holding water. */
        private static boolean[] facts(int state) {
            boolean[] f = FACTS.get(state);
            if (f != null) return f;
            String name = BlockStates.name(state);
            int bracket = name.indexOf('[');
            String block = bracket < 0 ? name : name.substring(0, bracket);
            boolean[] d = DEFAULTS.get(block);
            f = new boolean[] {d[0], d[1] || name.contains("waterlogged=true"), block.endsWith("_leaves")};
            FACTS.put(state, f);
            return f;
        }

        private static Map<String, boolean[]> defaults() {
            Map<String, boolean[]> map = new HashMap<String, boolean[]>();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(SpecialOracleTest.class.getResourceAsStream("/infiniteportals/terrain_blocks.txt"), StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null; ) {
                    if (line.isEmpty()) continue;
                    String[] p = line.split(" ");
                    int bracket = p[0].indexOf('[');
                    map.put(bracket < 0 ? p[0] : p[0].substring(0, bracket), new boolean[] {Boolean.parseBoolean(p[3]), !p[4].equals("minecraft:empty")});
                }
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            return map;
        }
    }

    private static String zoomerClass(Special.Zoomer zoomer) {
        return zoomer == Special.Zoomer.FUZZY ? "FuzzyOffsetBiomeZoomer" : zoomer == Special.Zoomer.COLUMN ? "FuzzyOffsetConstantColumnBiomeZoomer" : "NearestNeighborBiomeZoomer";
    }

    private static List<String> strings(JsonArray a) {
        List<String> list = new ArrayList<String>();
        for (JsonElement e : a) list.add(e.getAsString());
        return list;
    }

    private static float[] floats(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat();
        return f;
    }

    private static double[] doubles(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        double[] d = new double[a.size()];
        for (int i = 0; i < d.length; i++) d[i] = a.get(i).getAsDouble();
        return d;
    }
}
