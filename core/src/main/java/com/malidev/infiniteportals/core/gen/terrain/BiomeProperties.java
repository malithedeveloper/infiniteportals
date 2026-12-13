package com.malidev.infiniteportals.core.gen.terrain;

import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.SnapshotData;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * What terrain generation and a client's colors take from a biome of the snapshot. A vanilla biome has the values
 * tools/snapshot/OracleTerrain.java read from the game (biome_properties.txt); a generated biome draws them from its
 * number, as the snapshot's {@code BiomeGenerator.GeneratedBiome} did.
 */
public final class BiomeProperties {
    public enum Precipitation { NONE, RAIN, SNOW }

    public final float depth, scale, temperature, downfall;
    public final Precipitation precipitation;
    public final int fogColor, waterColor, waterFogColor;
    final Surfaces.Kind surface;
    /** Surface materials, as block state strings. */
    final String top, under, underwater;
    final Carvers.Configured[] airCarvers, liquidCarvers;
    /** The mobs a generated biome spawns, as {@code "type weight min max"}, by the snapshot's order; none for the game's own. */
    public final List<String> spawns;
    /** Frozen and deep frozen oceans: their temperature comes from noise of their own. */
    final boolean frozenOcean;

    static final PerlinSimplexNoise TEMPERATURE_NOISE = new PerlinSimplexNoise(new Random(1234L), 0, 0);
    static final PerlinSimplexNoise BIOME_INFO_NOISE = new PerlinSimplexNoise(new Random(2345L), 0, 0);
    private static final PerlinSimplexNoise FROZEN_TEMPERATURE_NOISE = new PerlinSimplexNoise(new Random(3456L), -2, 0);

    private static final List<String> SAFE_BLOCKS = com.malidev.infiniteportals.core.SnapshotData.SAFE_BLOCKS;
    private static final Map<String, String[]> REGISTRIES = new HashMap<String, String[]>();
    private static final Map<String, BiomeProperties> VANILLA = new HashMap<String, BiomeProperties>();

    static {
        for (String line : Palette.lines("terrain_registries.txt")) {
            String[] parts = line.split(" ");
            REGISTRIES.put(parts[0], Arrays.copyOfRange(parts, 1, parts.length));
        }
        for (String line : Palette.lines("biome_properties.txt")) {
            String[] parts = line.split(" ");
            Map<String, String> values = new HashMap<String, String>();
            for (int i = 1; i < parts.length; i++) {
                int eq = parts[i].indexOf('=');
                values.put(parts[i].substring(0, eq), parts[i].substring(eq + 1));
            }
            VANILLA.put(parts[0], new BiomeProperties(values));
        }
    }

    private BiomeProperties(Map<String, String> v) {
        depth = Float.parseFloat(v.get("depth"));
        scale = Float.parseFloat(v.get("scale"));
        temperature = Float.parseFloat(v.get("temperature"));
        downfall = Float.parseFloat(v.get("downfall"));
        precipitation = Precipitation.valueOf(v.get("precipitation"));
        fogColor = Integer.parseInt(v.get("fogColor"));
        waterColor = Integer.parseInt(v.get("waterColor"));
        waterFogColor = Integer.parseInt(v.get("waterFogColor"));
        surface = surface(v.get("surface"));
        top = v.get("top");
        under = v.get("under");
        underwater = v.get("underwater");
        airCarvers = carvers(v.get("air"));
        liquidCarvers = carvers(v.get("liquid"));
        frozenOcean = Boolean.parseBoolean(v.get("frozen_ocean"));
        spawns = java.util.Collections.emptyList();
    }

    /** {@code Biome.random} and the carvers {@code GeneratedBiome} adds right after, drawn in the snapshot's order. */
    private BiomeProperties(Random random) {
        String[] surfaces = REGISTRIES.get("surface_builders");
        surface = random.nextInt(5) != 0 ? Surfaces.Kind.DEFAULT : surface(surfaces[random.nextInt(surfaces.length)]);
        top = SAFE_BLOCKS.get(random.nextInt(SAFE_BLOCKS.size()));
        under = SAFE_BLOCKS.get(random.nextInt(SAFE_BLOCKS.size()));
        underwater = SAFE_BLOCKS.get(random.nextInt(SAFE_BLOCKS.size()));
        precipitation = Precipitation.values()[random.nextInt(3)];
        random.nextInt(17); // biome category
        depth = random.nextFloat() * 2.0F - 1.0F;
        scale = random.nextFloat();
        temperature = random.nextFloat() * 3.0F;
        downfall = random.nextFloat() * 2.0F;
        fogColor = random.nextInt();
        waterColor = random.nextInt();
        waterFogColor = random.nextInt();
        if (random.nextInt(5) == 0) {
            // Ambient particle: a particle type, its options, then probability and three speeds.
            String[] kinds = REGISTRIES.get("particle_kinds");
            String kind = kinds[random.nextInt(kinds.length)];
            if (kind.equals("dust")) for (int i = 0; i < 4; i++) random.nextFloat();
            else if (kind.equals("block")) random.nextInt(count("blocks"));
            else if (kind.equals("item")) random.nextInt(count("items"));
            random.nextFloat();
            random.nextDouble();
            random.nextDouble();
            random.nextDouble();
        }
        for (int i = 0; i < 2; i++) {
            if (random.nextInt(10) == 0) {
                // Additions sound: a sound event and its chance.
                random.nextInt(count("sound_events"));
                random.nextFloat();
            }
        }
        frozenOcean = false;

        // Util.randomObjectStream(random, 4, CARVER).distinct(): a repeated carver draws nothing more.
        String[] carvers = REGISTRIES.get("carvers");
        List<Carvers.Configured> air = new ArrayList<Carvers.Configured>(), liquid = new ArrayList<Carvers.Configured>();
        boolean[] seen = new boolean[carvers.length];
        for (int i = 0, n = random.nextInt(4); i < n; i++) {
            int carver = random.nextInt(carvers.length);
            if (seen[carver]) continue;
            seen[carver] = true;
            boolean isLiquid = random.nextInt(2) == 1;
            (isLiquid ? liquid : air).add(new Carvers.Configured(carverKind(carvers[carver]), random.nextFloat() / 2.0F));
        }
        airCarvers = air.toArray(new Carvers.Configured[0]);
        liquidCarvers = liquid.toArray(new Carvers.Configured[0]);
        // Util.randomObjectStream(random, 32, ENTITY_TYPE): a new type draws its group size, then its weight.
        List<String> types = SnapshotData.ENTITY_TYPES;
        List<String> mobs = new ArrayList<String>();
        boolean[] drawn = new boolean[types.size()];
        for (int i = 0, n = random.nextInt(32); i < n; i++) {
            int type = random.nextInt(types.size());
            if (drawn[type]) continue;
            drawn[type] = true;
            int min = random.nextInt(4), max = min + random.nextInt(4);
            mobs.add(types.get(type) + " " + (random.nextInt(20) + 1) + " " + min + " " + max);
        }
        spawns = mobs;
    }

    public static BiomeProperties of(GeneratedDimension.BiomeRef biome) {
        if (biome.name == null) return new BiomeProperties(new Random(biome.id));
        BiomeProperties properties = VANILLA.get(biome.name);
        if (properties == null) throw new IllegalArgumentException("no properties for " + biome.name);
        return properties;
    }

    /** The snapshot's {@code Biome.calculateSkyColor}: the sky's color, as RGB, from the biome's temperature. */
    public int skyColor() {
        float f = Math.max(-1.0F, Math.min(1.0F, temperature / 3.0F));
        return hsvToRgb(0.62222224F - f * 0.05F, 0.5F + f * 0.1F, 1.0F);
    }

    /** The game's {@code Mth.hsvToRgb}. */
    static int hsvToRgb(float hue, float saturation, float value) {
        int sector = (int) (hue * 6.0F) % 6;
        float f = hue * 6.0F - sector, p = value * (1.0F - saturation), q = value * (1.0F - f * saturation), t = value * (1.0F - (1.0F - f) * saturation);
        float[] rgb;
        switch (sector) {
            case 0: rgb = new float[]{value, t, p}; break;
            case 1: rgb = new float[]{q, value, p}; break;
            case 2: rgb = new float[]{p, value, t}; break;
            case 3: rgb = new float[]{p, q, value}; break;
            case 4: rgb = new float[]{t, p, value}; break;
            default: rgb = new float[]{value, p, q}; break;
        }
        int color = 0;
        for (float c : rgb) color = color << 8 | Math.max(0, Math.min(255, (int) (c * 255.0F)));
        return color;
    }

    /** The temperature at a block, which decides ice at the surface, snow and the color of rain. */
    public float temperatureAt(int x, int y, int z) {
        float f = temperature;
        if (frozenOcean) {
            double d = FROZEN_TEMPERATURE_NOISE.getValue(x * 0.05, z * 0.05, false) * 7.0;
            double e = BIOME_INFO_NOISE.getValue(x * 0.2, z * 0.2, false);
            double g = d + e;
            if (g < 0.3) {
                double h = BIOME_INFO_NOISE.getValue(x * 0.09, z * 0.09, false);
                if (h < 0.8) f = 0.2F;
            }
        }
        if (y > 64) {
            float i = (float) (TEMPERATURE_NOISE.getValue(x / 8.0F, z / 8.0F, false) * 4.0);
            return f - (i + y - 64.0F) * 0.05F / 30.0F;
        }
        return f;
    }

    private static int count(String registry) { return Integer.parseInt(REGISTRIES.get(registry)[0]); }

    private static Surfaces.Kind surface(String name) { return Surfaces.Kind.valueOf(path(name)); }

    private static Carvers.Kind carverKind(String name) { return Carvers.Kind.valueOf(path(name)); }

    private static String path(String name) { return name.substring(name.indexOf(':') + 1).toUpperCase(Locale.ROOT); }

    private static Carvers.Configured[] carvers(String list) {
        if (list.isEmpty()) return new Carvers.Configured[0];
        String[] entries = list.split(",");
        Carvers.Configured[] carvers = new Carvers.Configured[entries.length];
        for (int i = 0; i < entries.length; i++) {
            String[] parts = entries[i].split("@");
            carvers[i] = new Carvers.Configured(carverKind(parts[0]), Float.parseFloat(parts[1]));
        }
        return carvers;
    }
}
