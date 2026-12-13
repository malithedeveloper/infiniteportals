package com.malidev.infiniteportals.core.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.gen.terrain.BiomeProperties;
import com.malidev.infiniteportals.core.gen.terrain.Terrain;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Compares core's terrain with what the snapshot generated (tools/snapshot/OracleTerrain.java, command suite): whole
 * chunks reaching every surface builder, carver, terrain kind and zoomer, biomes, base heights and biome properties.
 */
class TerrainOracleTest {
    private static JsonObject suite;

    @BeforeAll static void load() throws Exception {
        try (InputStreamReader reader = new InputStreamReader(new GZIPInputStream(TerrainOracleTest.class.getResourceAsStream("/oracle-terrain.json.gz")), StandardCharsets.UTF_8)) {
            suite = JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    /** Chunks filled on several threads at once, dimensions shared between them, as the game does. */
    @Test void chunks() {
        final ConcurrentHashMap<String, Terrain> terrains = new ConcurrentHashMap<String, Terrain>();
        List<JsonObject> chunks = new ArrayList<JsonObject>();
        for (JsonElement e : suite.getAsJsonArray("chunks")) chunks.add(e.getAsJsonObject());
        chunks.parallelStream().forEach(c -> {
            int dimension = c.get("dimension").getAsInt();
            long seed = c.get("seed").getAsLong();
            boolean amplified = c.has("amplified");
            Terrain terrain = terrains.computeIfAbsent(dimension + ":" + seed + ":" + amplified, k -> new Terrain(GeneratedDimension.of(dimension), seed, amplified));
            int cx = c.get("x").getAsInt(), cz = c.get("z").getAsInt();
            String where = "dimension " + dimension + " seed " + seed + (amplified ? " amplified" : "") + " chunk " + cx + "," + cz;

            // The oracle lists columns one after the other, x then z, each from y 0 up.
            JsonArray palette = c.getAsJsonArray("palette"), runs = c.getAsJsonArray("runs");
            String[] expected = new String[65536];
            int i = 0;
            for (int r = 0; r < runs.size(); r += 2) {
                String state = palette.get(runs.get(r).getAsInt()).getAsString();
                for (int n = runs.get(r + 1).getAsInt(); n > 0; n--) expected[i++] = state;
            }
            assertEquals(65536, i, where);
            final String[] actual = new String[65536];
            Arrays.fill(actual, "minecraft:air");
            terrain.fill(cx, cz, (x, y, z, state) -> actual[(x * 16 + z) * 256 + y] = BlockStates.name(state));
            int diffs = 0;
            String first = null;
            for (int k = 0; k < 65536; k++) {
                if (expected[k].equals(actual[k])) continue;
                if (diffs++ == 0) first = "x " + k / 4096 + " z " + k / 256 % 16 + " y " + k % 256 + ": expected " + expected[k] + ", got " + actual[k];
            }
            if (diffs > 0) fail(where + ": " + diffs + " blocks differ, first at " + first);
        });
    }

    @Test void biomes() {
        for (JsonElement element : suite.getAsJsonArray("biomes")) {
            JsonObject o = element.getAsJsonObject();
            int dimension = o.get("dimension").getAsInt();
            Terrain terrain = new Terrain(GeneratedDimension.of(dimension), o.get("seed").getAsLong());
            for (JsonElement e : o.getAsJsonArray("noise")) {
                JsonArray a = e.getAsJsonArray();
                int qx = a.get(0).getAsInt(), qz = a.get(1).getAsInt();
                assertEquals(a.get(2).getAsInt(), terrain.noiseBiome(qx, 0, qz).id, "dimension " + dimension + " noise biome at " + qx + "," + qz);
            }
            for (JsonElement e : o.getAsJsonArray("zoomed")) {
                JsonArray a = e.getAsJsonArray();
                int x = a.get(0).getAsInt(), y = a.get(1).getAsInt(), z = a.get(2).getAsInt();
                assertEquals(a.get(3).getAsInt(), terrain.biome(x, y, z).id, "dimension " + dimension + " biome at " + x + "," + y + "," + z);
            }
        }
    }

    @Test void heights() {
        for (JsonElement element : suite.getAsJsonArray("heights")) {
            JsonObject o = element.getAsJsonObject();
            int dimension = o.get("dimension").getAsInt();
            Terrain terrain = new Terrain(GeneratedDimension.of(dimension), o.get("seed").getAsLong(), o.has("amplified"));
            for (JsonElement e : o.getAsJsonArray("columns")) {
                JsonArray a = e.getAsJsonArray();
                int x = a.get(0).getAsInt(), z = a.get(1).getAsInt();
                String where = "dimension " + dimension + " column " + x + "," + z;
                assertEquals(a.get(2).getAsInt(), terrain.baseHeight(x, z, false), where);
                assertEquals(a.get(3).getAsInt(), terrain.baseHeight(x, z, true), where + " ocean floor");
            }
        }
    }

    /** Vanilla biomes, then the generated biomes of the dimensions the chunks come from. */
    @Test void biomeProperties() {
        JsonArray positions = suite.getAsJsonArray("temperaturePositions");
        for (JsonElement element : suite.getAsJsonArray("biomeProperties")) {
            JsonObject o = element.getAsJsonObject();
            int id = o.get("id").getAsInt();
            GeneratedDimension.BiomeRef ref = null;
            if (o.has("dimension")) {
                for (GeneratedDimension.BiomeRef r : GeneratedDimension.of(o.get("dimension").getAsInt()).biomes.keySet()) if (r.id == id) ref = r;
            } else {
                ref = GeneratedDimension.BiomeRef.vanilla(o.get("key").getAsString());
            }
            String where = "biome " + o.get("key").getAsString();
            if (ref == null) fail(where + " is not in its dimension");
            assertEquals(id, ref.id, where);
            BiomeProperties p = BiomeProperties.of(ref);
            assertEquals(o.get("depth").getAsFloat(), p.depth, where + " depth");
            assertEquals(o.get("scale").getAsFloat(), p.scale, where + " scale");
            assertEquals(o.get("temperature").getAsFloat(), p.temperature, where + " temperature");
            assertEquals(o.get("downfall").getAsFloat(), p.downfall, where + " downfall");
            assertEquals(o.get("precipitation").getAsString(), p.precipitation.name(), where + " precipitation");
            assertEquals(o.get("fogColor").getAsInt(), p.fogColor, where + " fog color");
            assertEquals(o.get("waterColor").getAsInt(), p.waterColor, where + " water color");
            assertEquals(o.get("waterFogColor").getAsInt(), p.waterFogColor, where + " water fog color");
            JsonArray temperatures = o.getAsJsonArray("temperatures");
            for (int i = 0; i < positions.size(); i++) {
                JsonArray pos = positions.get(i).getAsJsonArray();
                int x = pos.get(0).getAsInt(), y = pos.get(1).getAsInt(), z = pos.get(2).getAsInt();
                assertEquals(temperatures.get(i).getAsFloat(), p.temperatureAt(x, y, z), where + " temperature at " + x + "," + y + "," + z);
            }
        }
    }
}
