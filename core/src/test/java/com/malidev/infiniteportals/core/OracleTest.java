package com.malidev.infiniteportals.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Compares the port with what the snapshot itself produced (tools/snapshot/Oracle.java), value for value. */
class OracleTest {
    @Test void hashes() {
        assertEquals(726931095, DimHash.of("ant"));
        assertEquals(94341406, DimHash.of("chess"));
        assertEquals(987239304, DimHash.of("hello world"));
        assertEquals("a\n\nb", DimHash.bookText(Arrays.asList("a", "", "b")));
        assertEquals(1852123009, DimHash.of(DimHash.INVALID_BOOK));
    }

    @Test void generatedDimensions() throws Exception {
        JsonArray all = JsonParser.parseReader(new InputStreamReader(OracleTest.class.getResourceAsStream("/oracle-dimensions.json"), StandardCharsets.UTF_8)).getAsJsonArray();
        for (JsonElement element : all) {
            JsonObject o = element.getAsJsonObject();
            int id = o.get("id").getAsInt();
            String where = "dimension " + id;
            Special special = Special.byId(id);
            if (!o.get("class").getAsString().endsWith("GeneratedDimension")) {
                assertNotNull(special, where);
                assertEquals(o.get("zoomer").getAsString(), zoomerClass(special.zoomer), where);
                continue;
            }
            assertNull(special, where);
            GeneratedDimension d = GeneratedDimension.of(id);
            assertEquals(o.get("zoomer").getAsString(), zoomerClass(d.zoomer), where);
            assertEquals(o.get("skylight").getAsBoolean(), d.skylight, where);
            assertArrayEquals(floats(o.get("brightness")), d.brightness(), where);
            assertEquals(o.get("ultraWarm").getAsBoolean(), d.ultraWarm, where);
            assertEquals(o.get("hasCeiling").getAsBoolean(), d.hasCeiling, where);
            assertEquals(o.get("fixedTime").getAsBoolean(), d.fixedTime, where);
            assertEquals(o.get("fixedTimeValue").getAsFloat(), d.fixedTimeValue, where);
            assertEquals(o.get("ticksPerDay").getAsDouble(), d.ticksPerDay, where);
            assertEquals(o.get("naturalDimension").getAsBoolean(), d.natural, where);
            assertEquals(o.get("endSky").getAsBoolean(), d.endSky, where);
            assertEquals(o.get("foggy").getAsBoolean(), d.foggy, where);
            assertEquals(o.get("sunSize").getAsFloat(), d.sunSize, where);
            assertEquals(o.get("moonSize").getAsFloat(), d.moonSize, where);
            assertEquals(o.get("cloudHeight").getAsInt(), d.cloudHeight, where);
            assertArrayEquals(doubles(o.get("fogA")), d.fogA, where);
            assertArrayEquals(doubles(o.get("fogB")), d.fogB, where);
            assertArrayEquals(floats(o.get("sunTint")), d.sunTint, where);
            assertArrayEquals(floats(o.get("moonTint")), d.moonTint, where);
            assertArrayEquals(o.has("customShade") ? floats(o.get("customShade")) : null, d.shade, where);
            assertTables(o.get("lightmapNoise"), d.lightmapNoise, where + " lightmap");
            assertTables(o.get("tintVariants"), d.tintVariants, where + " tints");

            JsonObject g = o.getAsJsonObject("generator");
            assertEquals(g.get("type").getAsString(), d.terrain.kind.name().toLowerCase(java.util.Locale.ROOT), where);
            assertEquals(g.get("seed").getAsInt(), d.terrain.seed, where);
            assertEquals(g.get("defaultBlock").getAsString(), d.terrain.defaultBlock, where);
            assertEquals(g.get("defaultFluid").getAsString(), d.terrain.defaultFluid, where);
            if (g.has("seaLevel")) {
                assertEquals(g.get("seaLevel").getAsInt(), d.terrain.seaLevel, where);
                assertEquals(g.get("biomeSize").getAsInt(), d.terrain.biomeSize, where);
                assertEquals(g.get("riverSize").getAsInt(), d.terrain.riverSize, where);
            }

            Map<Integer, JsonObject> expected = new HashMap<Integer, JsonObject>();
            for (JsonElement b : o.getAsJsonArray("biomes")) expected.put(b.getAsJsonObject().get("id").getAsInt(), b.getAsJsonObject());
            assertEquals(expected.size(), d.biomes.size(), where + " biome count");
            for (Map.Entry<GeneratedDimension.BiomeRef, List<GeneratedDimension.Climate>> e : d.biomes.entrySet()) {
                JsonObject b = expected.get(e.getKey().id);
                assertNotNull(b, where + " biome " + e.getKey());
                String name = b.get("name").getAsString();
                assertEquals(name.startsWith("_generated:") ? null : name, e.getKey().name, where);
                JsonArray climates = b.getAsJsonArray("climate");
                assertEquals(climates.size(), e.getValue().size(), where);
                for (int i = 0; i < climates.size(); i++) {
                    GeneratedDimension.Climate c = e.getValue().get(i);
                    assertArrayEquals(floats(climates.get(i)), new float[]{c.temperature, c.humidity, c.altitude, c.weirdness, c.weight}, where);
                }
            }
        }
    }

    private static String zoomerClass(Special.Zoomer zoomer) {
        return zoomer == Special.Zoomer.FUZZY ? "FuzzyOffsetBiomeZoomer" : zoomer == Special.Zoomer.COLUMN ? "FuzzyOffsetConstantColumnBiomeZoomer" : "NearestNeighborBiomeZoomer";
    }

    /** The oracle leaves out fields that are null. */
    private static void assertTables(JsonElement expected, float[][] actual, String where) {
        if (expected == null) {
            assertNull(actual, where);
            return;
        }
        JsonArray rows = expected.getAsJsonArray();
        assertEquals(rows.size(), actual.length, where);
        for (int i = 0; i < rows.size(); i++) assertArrayEquals(floats(rows.get(i)), actual[i], where + " row " + i);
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

    /** The tables are the oracle's own output; this checks the lookups, with the snapshot's unusual block order. */
    @Test void snapshotNumbers() {
        assertEquals(0, SnapshotData.blockStateId("minecraft:air"));
        assertEquals(1, SnapshotData.blockStateId("minecraft:soul_fire_torch"));
        assertEquals(15896, SnapshotData.blockStateId("minecraft:wet_sponge"));
        assertEquals(-1, SnapshotData.blockStateId("minecraft:copper_block"));
        assertEquals(0, SnapshotData.entityTypeId("minecraft:area_effect_cloud"));
        assertEquals(105, SnapshotData.entityTypeId("minecraft:fishing_bobber"));
        assertEquals(-1, SnapshotData.entityTypeId("minecraft:allay"));
    }
}
