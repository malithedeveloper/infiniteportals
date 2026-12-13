import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.dimension.Dimension;
import net.minecraft.world.level.dimension.DimensionGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.OverworldGeneratorSettings;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.feature.configurations.ProbabilityFeatureConfiguration;
import net.minecraft.world.level.levelgen.surfacebuilders.ConfiguredSurfaceBuilder;
import net.minecraft.world.level.levelgen.surfacebuilders.SurfaceBuilderBaseConfiguration;
import net.minecraft.world.level.storage.LevelData;

/**
 * Runs the snapshot's terrain generation for generated dimensions and prints what it produced, as JSON. Structures
 * and features are left out, like in the port: a chunk is noise, surface, bedrock and both carving steps.
 *
 *   resources DIR                        writes the lists and vanilla biome properties the port keeps as resources
 *   biome ID|NAME...                     properties and some temperatures of biomes by registry number or name
 *   biomes DIM SEED QX QZ N X,Y,Z...     noise biomes of an N by N quart grid, then zoomed biomes at blocks
 *   chunks STAGE DIM:SEED:CX:CZ[:amplified]...  blocks of chunks after the noise, surface, air or liquid (carving) stage
 *   height DIM SEED X Z...               base heights: first non-air, first motion blocking
 *   suite FILE                           what core's TerrainOracleTest compares, written to FILE as gzipped JSON
 */
@SuppressWarnings("unchecked")
public class OracleTerrain {
    static sun.misc.Unsafe unsafe;

    public static void main(String[] args) throws Exception {
        // The bootstrap sends System.out through the logger; the JSON goes to the real stream.
        java.io.PrintStream stdout = System.out;
        SharedConstants.IS_RUNNING_IN_IDE = false;
        Bootstrap.bootStrap();
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (sun.misc.Unsafe) f.get(null);
        // A server has its tags loaded before it generates anything; carvers ask whether a fluid is water.
        net.minecraft.tags.TagCollection<net.minecraft.world.level.material.Fluid> fluids =
            new net.minecraft.tags.TagCollection<>(Registry.FLUID::getOptional, "tags/fluids", true, "fluid");
        Map<net.minecraft.resources.ResourceLocation, net.minecraft.tags.Tag.Builder<net.minecraft.world.level.material.Fluid>> tags = new HashMap<>();
        tags.put(new net.minecraft.resources.ResourceLocation("water"), net.minecraft.tags.Tag.Builder.<net.minecraft.world.level.material.Fluid>tag()
            .add(net.minecraft.world.level.material.Fluids.WATER).add(net.minecraft.world.level.material.Fluids.FLOWING_WATER));
        tags.put(new net.minecraft.resources.ResourceLocation("lava"), net.minecraft.tags.Tag.Builder.<net.minecraft.world.level.material.Fluid>tag()
            .add(net.minecraft.world.level.material.Fluids.LAVA).add(net.minecraft.world.level.material.Fluids.FLOWING_LAVA));
        fluids.load(tags);
        net.minecraft.tags.FluidTags.reset(fluids);
        JsonElement out;
        switch (args[0]) {
            case "resources": out = resources(args[1]); break;
            case "biome": {
                JsonArray a = new JsonArray();
                for (int i = 1; i < args.length; i++) a.add(biome(args[i]));
                out = a;
                break;
            }
            case "biomes": out = biomes(args); break;
            case "chunks": out = chunks(args); break;
            case "height": out = height(args); break;
            case "suite": out = suite(args[1]); break;
            default: throw new IllegalArgumentException(args[0]);
        }
        stdout.println(new GsonBuilder().serializeSpecialFloatingPointValues().create().toJson(out));
        System.exit(0);
    }

    /** Writes the lists and vanilla biome properties the port keeps as resources, one text file each. */
    static JsonObject resources(String dir) throws Exception {
        java.nio.file.Path folder = java.nio.file.Paths.get(dir);
        List<String> safe = new ArrayList<>();
        for (BlockState s : OverworldGeneratorSettings.SAFE_BLOCKS) safe.add(state(s));
        write(folder.resolve("safe_blocks.txt"), safe);

        // Registries a random draw picks from, in the order of their random caches.
        List<String> registries = new ArrayList<>();
        registries.add("surface_builders " + String.join(" ", names(Registry.SURFACE_BUILDER)));
        registries.add("carvers " + String.join(" ", names(Registry.CARVER)));
        List<String> kinds = new ArrayList<>();
        for (Object type : randomCache(Registry.PARTICLE_TYPE)) {
            Object provider = get(type, ParticleType.class, "randomOptionProvider");
            String kind = provider == DustParticleOptions.RANDOM_PROVIDER ? "dust"
                : provider == BlockParticleOption.RANDOM_PROVIDER ? "block"
                : provider == ItemParticleOption.RANDOM_PROVIDER ? "item"
                : ((ParticleType<?>) type).getRandom(new Random(1)) == type ? "simple" : null;
            if (kind == null) throw new IllegalStateException("unknown particle options " + Registry.PARTICLE_TYPE.getKey((ParticleType<?>) type));
            kinds.add(kind);
        }
        registries.add("particle_kinds " + String.join(" ", kinds));
        registries.add("blocks " + randomCache(Registry.BLOCK).length);
        registries.add("items " + randomCache(Registry.ITEM).length);
        registries.add("sound_events " + randomCache(Registry.SOUND_EVENT).length);
        // What a generated biome's spawns pick from.
        registries.add("entity_types " + String.join(" ", names(Registry.ENTITY_TYPE)));
        write(folder.resolve("terrain_registries.txt"), registries);

        // What the generators ask of a block: every state they place is a block's default state.
        List<String> states = new ArrayList<>();
        for (net.minecraft.world.level.block.Block block : Registry.BLOCK) {
            BlockState s = block.defaultBlockState();
            states.add(state(s) + " " + s.isAir() + " " + (s.getMaterial() == net.minecraft.world.level.material.Material.WATER)
                + " " + s.getMaterial().blocksMotion() + " " + Registry.FLUID.getKey(s.getFluidState().getType()));
        }
        write(folder.resolve("terrain_blocks.txt"), states);

        List<String> biomes = new ArrayList<>();
        for (Biome biome : (List<Biome>) get(null, Biomes.class, "VANILLA_BIOMES")) {
            JsonObject b = biome(biome);
            StringBuilder line = new StringBuilder(Registry.BIOME.getKey(biome).toString());
            for (Map.Entry<String, JsonElement> e : b.entrySet()) {
                line.append(' ').append(e.getKey()).append('=');
                if (e.getValue().isJsonArray()) {
                    List<String> carvers = new ArrayList<>();
                    for (JsonElement c : e.getValue().getAsJsonArray()) carvers.add(c.getAsString().replace(' ', '@'));
                    line.append(String.join(",", carvers));
                } else line.append(e.getValue().getAsString());
            }
            // These two biome classes compute their temperature from noise of their own.
            String cls = biome.getClass().getSimpleName();
            line.append(" frozen_ocean=").append(cls.equals("FrozenOceanBiome") || cls.equals("DeepFrozenOceanBiome"));
            biomes.add(line.toString());
        }
        write(folder.resolve("biome_properties.txt"), biomes);
        JsonObject o = new JsonObject();
        o.addProperty("written", folder.toAbsolutePath().toString());
        return o;
    }

    static void write(java.nio.file.Path file, List<String> lines) throws Exception {
        java.nio.file.Files.write(file, (String.join("\n", lines) + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /** Blocks whose temperature {@link #biome(String)} reports, in its order. */
    static final int[][] TEMPERATURE_POSITIONS = {{0, 0, 0}, {7, 63, -3}, {100, 64, -50}, {-1000, 65, 3000}, {5, 90, 5}, {-77, 140, 12345}, {31, 255, -31}};

    /** A biome by registry number (a generated one if nothing is registered there) or by name, with its temperatures. */
    static JsonObject biome(String key) throws Exception {
        Biome biome = key.contains(":") ? Registry.BIOME.get(new net.minecraft.resources.ResourceLocation(key)) : Registry.BIOME.byId(Integer.parseInt(key));
        JsonObject b = biome(biome);
        b.addProperty("key", key);
        JsonArray temperatures = new JsonArray();
        for (int[] pos : TEMPERATURE_POSITIONS) {
            temperatures.add(biome.getTemperature(new BlockPos(pos[0], pos[1], pos[2])));
        }
        b.add("temperatures", temperatures);
        return b;
    }

    static JsonObject biome(Biome biome) throws Exception {
        JsonObject b = new JsonObject();
        b.addProperty("id", Registry.BIOME.getId(biome));
        b.addProperty("depth", biome.getDepth());
        b.addProperty("scale", biome.getScale());
        b.addProperty("temperature", biome.getTemperature());
        b.addProperty("downfall", biome.getDownfall());
        b.addProperty("precipitation", biome.getPrecipitation().name());
        b.addProperty("fogColor", biome.getFogColor());
        b.addProperty("waterColor", biome.getWaterColor());
        b.addProperty("waterFogColor", biome.getWaterFogColor());
        ConfiguredSurfaceBuilder<?> surface = biome.getSurfaceBuilder();
        b.addProperty("surface", Registry.SURFACE_BUILDER.getKey(surface.surfaceBuilder).toString());
        SurfaceBuilderBaseConfiguration config = (SurfaceBuilderBaseConfiguration) surface.config;
        b.addProperty("top", state(config.getTopMaterial()));
        b.addProperty("under", state(config.getUnderMaterial()));
        b.addProperty("underwater", state(config.getUnderwaterMaterial()));
        for (GenerationStep.Carving carving : GenerationStep.Carving.values()) {
            JsonArray carvers = new JsonArray();
            for (ConfiguredWorldCarver<?> carver : biome.getCarvers(carving)) {
                carvers.add(Registry.CARVER.getKey(carver.worldCarver) + " " + ((ProbabilityFeatureConfiguration) carver.config).probability);
            }
            b.add(carving.name().toLowerCase(java.util.Locale.ROOT), carvers);
        }
        JsonArray spawns = new JsonArray();
        for (net.minecraft.world.entity.MobCategory category : net.minecraft.world.entity.MobCategory.values()) {
            for (Biome.SpawnerData data : biome.getMobs(category)) {
                spawns.add(Registry.ENTITY_TYPE.getKey(data.type) + " " + get(data, net.minecraft.util.WeighedRandom.WeighedRandomItem.class, "weight") + " " + data.minCount + " " + data.maxCount);
            }
        }
        b.add("spawns", spawns);
        return b;
    }

    /** A generated dimension's generator in a level that has nothing but a seed. */
    static ChunkGenerator<?> generator(DimensionType type, long seed) throws Exception { return generator(type, seed, false); }

    static ChunkGenerator<?> generator(DimensionType type, long seed, boolean amplified) throws Exception {
        LevelData data = (LevelData) unsafe.allocateInstance(LevelData.class);
        set(data, LevelData.class, "seed", seed);
        set(data, LevelData.class, "generatorProvider", (amplified ? LevelType.AMPLIFIED : LevelType.NORMAL).getDefaultProvider());
        Level level = (Level) unsafe.allocateInstance(ServerLevel.class);
        set(level, Level.class, "levelData", data);
        Dimension dimension = type.create(level);
        return dimension.createRandomLevelGenerator();
    }

    static BiomeManager biomeManager(DimensionType type, ChunkGenerator<?> generator, long seed) {
        return new BiomeManager(generator.getBiomeSource(), LevelData.obfuscateSeed(seed), type.getBiomeZoomer());
    }

    static JsonObject biomes(String[] args) throws Exception {
        DimensionType type = DimensionGenerator.perform(Integer.parseInt(args[1]));
        long seed = Long.parseLong(args[2]);
        ChunkGenerator<?> generator = generator(type, seed);
        int qx = Integer.parseInt(args[3]), qz = Integer.parseInt(args[4]), n = Integer.parseInt(args[5]);
        JsonObject o = new JsonObject();
        JsonArray noise = new JsonArray();
        for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) noise.add(Registry.BIOME.getId(generator.getBiomeSource().getNoiseBiome(qx + x, 0, qz + z)));
        o.add("noise", noise);
        BiomeManager manager = biomeManager(type, generator, seed);
        JsonArray zoomed = new JsonArray();
        for (int i = 6; i < args.length; i++) {
            String[] p = args[i].split(",");
            zoomed.add(Registry.BIOME.getId(manager.getBiome(new BlockPos(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])))));
        }
        o.add("zoomed", zoomed);
        return o;
    }

    /** Chunks of any dimensions and seeds, each job written DIM:SEED:CX:CZ, or DIM:SEED:CX:CZ:amplified in an amplified world. */
    static JsonArray chunks(String[] args) throws Exception {
        String stage = args[1];
        Map<String, Object[]> generators = new HashMap<>();
        JsonArray out = new JsonArray();
        for (int a = 2; a < args.length; a++) {
            String[] job = args[a].split(":");
            int dim = Integer.parseInt(job[0]);
            long seed = Long.parseLong(job[1]);
            boolean amplified = job.length > 4 && job[4].equals("amplified");
            String key = job[0] + ":" + job[1] + ":" + amplified;
            Object[] g = generators.get(key);
            if (g == null) {
                DimensionType type = DimensionGenerator.perform(dim);
                ChunkGenerator<?> generator = generator(type, seed, amplified);
                g = new Object[] {generator, biomeManager(type, generator, seed)};
                generators.put(key, g);
            }
            JsonObject o = chunk((ChunkGenerator<?>) g[0], (BiomeManager) g[1], Integer.parseInt(job[2]), Integer.parseInt(job[3]), stage);
            o.addProperty("dimension", dim);
            o.addProperty("seed", seed);
            if (amplified) o.addProperty("amplified", true);
            out.add(o);
        }
        return out;
    }

    static JsonObject chunk(ChunkGenerator<?> generator, BiomeManager biomes, int cx, int cz, String stage) throws Exception {
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY);
        generator.createBiomes(chunk);
        // Without structures the level is only asked for structure references, and there are none.
        generator.fillFromNoise(null, chunk);
        if (!stage.equals("noise")) {
            // Surface building asks the region for nothing but biomes.
            WorldGenRegion region = (WorldGenRegion) unsafe.allocateInstance(WorldGenRegion.class);
            set(region, WorldGenRegion.class, "biomeManager", biomes);
            generator.buildSurfaceAndBedrock(region, chunk);
        }
        if (stage.equals("air") || stage.equals("liquid")) generator.applyCarvers(biomes, chunk, GenerationStep.Carving.AIR);
        if (stage.equals("liquid")) generator.applyCarvers(biomes, chunk, GenerationStep.Carving.LIQUID);

        // Columns one after the other, each from y 0 up, as runs of equal states.
        List<String> palette = new ArrayList<>();
        Map<BlockState, Integer> index = new HashMap<>();
        JsonArray runs = new JsonArray();
        int last = -1, count = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = 0; y < 256; y++) {
                    BlockState s = chunk.getBlockState(pos.set(x, y, z));
                    Integer i = index.get(s);
                    if (i == null) {
                        i = palette.size();
                        index.put(s, i);
                        palette.add(state(s));
                    }
                    if (i == last) count++;
                    else {
                        if (count > 0) { runs.add(last); runs.add(count); }
                        last = i;
                        count = 1;
                    }
                }
            }
        }
        runs.add(last);
        runs.add(count);
        JsonObject o = new JsonObject();
        o.addProperty("x", cx);
        o.addProperty("z", cz);
        o.addProperty("stage", stage);
        JsonArray p = new JsonArray();
        for (String s : palette) p.add(s);
        o.add("palette", p);
        o.add("runs", runs);
        return o;
    }

    /** Chunks the test compares: together they reach every surface builder, carver, terrain kind and zoomer. */
    static final String[] SUITE_CHUNKS = {
        "886522075:-4242424242:-103:-220", "206394937:12345:62:-85", "868850776:-4242424242:-14:-181",
        "1570800247:12345:120:97", "1183059909:12345:113:-25", "520669395:12345:-113:-143",
        "1690782764:12345:101:-37", "868850776:12345:79:115", "1158776406:12345:91:88",
        "410413136:-4242424242:-81:178", "1738259296:-4242424242:84:-289", "1773057487:12345:26:-225",
        "1114662012:12345:-229:47", "987239304:12345:163:273", "987239304:12345:176:162",
        "1547030569:12345:-270:-229", "1547030569:12345:-232:-283", "914874226:-4242424242:92:-181",
        "914874226:-4242424242:104:130", "1174530896:12345:-163:208", "1663902793:12345:151:50",
        "1426003831:-4242424242:-106:-112", "1236409107:12345:251:78", "1955984633:12345:-278:132",
        "1826704942:12345:-232:68", "1334094124:-4242424242:276:181", "1735607366:12345:181:53",
        "1823388424:12345:64:-69", "1:0:-3:5", "886522075:-9223372036854775808:7:-9",
        "1823388424:9223372036854775807:1874999:-1875000", "365900288:3:50:52:amplified",
        "954849827:3:51:-16:amplified", "1570800247:3:34:-14:amplified"};
    /** Dimensions whose noise and zoomed biomes the test compares, two for each zoomer. */
    static final String[] SUITE_BIOMES = {"1823388424:-77", "431231207:1", "203657995:-77", "60:1", "2004002816:1", "1690510614:-77"};
    /** Dimensions whose base heights the test compares. */
    static final String[] SUITE_HEIGHTS = {"1823388424:-77", "60:1", "1690510614:-77", "203657995:-77", "257153408:5", "365900288:3:amplified"};

    /** Writes everything core's TerrainOracleTest compares, as gzipped JSON. */
    static JsonObject suite(String file) throws Exception {
        JsonObject o = new JsonObject();
        String[] chunkArgs = new String[SUITE_CHUNKS.length + 2];
        chunkArgs[1] = "liquid";
        System.arraycopy(SUITE_CHUNKS, 0, chunkArgs, 2, SUITE_CHUNKS.length);
        o.add("chunks", chunks(chunkArgs));

        // Every vanilla biome, then the generated biomes of the dimensions above.
        JsonArray properties = new JsonArray();
        for (Biome biome : (List<Biome>) get(null, Biomes.class, "VANILLA_BIOMES")) properties.add(biome(Registry.BIOME.getKey(biome).toString()));
        java.util.Set<Integer> dims = new java.util.TreeSet<>();
        for (String job : SUITE_CHUNKS) dims.add(Integer.parseInt(job.split(":")[0]));
        for (int dim : dims) {
            ChunkGenerator<?> generator = generator(DimensionGenerator.perform(dim), 0L);
            // The source keeps them in a hash set of identity hashes; sorted, the file comes out the same every time.
            java.util.Set<Integer> generated = new java.util.TreeSet<>();
            for (Biome biome : (java.util.Set<Biome>) get(generator.getBiomeSource(), net.minecraft.world.level.biome.BiomeSource.class, "possibleBiomes")) {
                if (Registry.BIOME.getKey(biome).getNamespace().equals("_generated")) generated.add(Registry.BIOME.getId(biome));
            }
            for (int id : generated) {
                JsonObject b = biome(Integer.toString(id));
                b.addProperty("dimension", dim);
                properties.add(b);
            }
        }
        o.add("biomeProperties", properties);
        JsonArray positions = new JsonArray();
        for (int[] pos : TEMPERATURE_POSITIONS) {
            JsonArray p = new JsonArray();
            for (int c : pos) p.add(c);
            positions.add(p);
        }
        o.add("temperaturePositions", positions);

        JsonArray biomes = new JsonArray();
        for (String job : SUITE_BIOMES) {
            String[] parts = job.split(":");
            int dim = Integer.parseInt(parts[0]);
            long seed = Long.parseLong(parts[1]);
            DimensionType type = DimensionGenerator.perform(dim);
            ChunkGenerator<?> generator = generator(type, seed);
            BiomeManager manager = biomeManager(type, generator, seed);
            Random random = new Random(dim);
            JsonObject b = new JsonObject();
            b.addProperty("dimension", dim);
            b.addProperty("seed", seed);
            // Noise biomes at quarter positions, then zoomed ones: scattered blocks and a 32 by 32 patch.
            JsonArray noise = new JsonArray();
            for (int i = 0; i < 200; i++) {
                int qx = random.nextInt(4001) - 2000, qz = random.nextInt(4001) - 2000;
                JsonArray e = new JsonArray();
                e.add(qx);
                e.add(qz);
                e.add(Registry.BIOME.getId(generator.getBiomeSource().getNoiseBiome(qx, 0, qz)));
                noise.add(e);
            }
            b.add("noise", noise);
            JsonArray zoomed = new JsonArray();
            int px = random.nextInt(2001) - 1000, pz = random.nextInt(2001) - 1000;
            for (int i = 0; i < 200 + 32 * 32; i++) {
                int x, y, z;
                if (i < 200) {
                    x = random.nextInt(16001) - 8000;
                    y = random.nextInt(321) - 20;
                    z = random.nextInt(16001) - 8000;
                } else {
                    x = px + (i - 200) / 32;
                    y = random.nextInt(256);
                    z = pz + (i - 200) % 32;
                }
                JsonArray e = new JsonArray();
                e.add(x);
                e.add(y);
                e.add(z);
                e.add(Registry.BIOME.getId(manager.getBiome(new BlockPos(x, y, z))));
                zoomed.add(e);
            }
            b.add("zoomed", zoomed);
            biomes.add(b);
        }
        o.add("biomes", biomes);

        JsonArray heights = new JsonArray();
        for (String job : SUITE_HEIGHTS) {
            String[] parts = job.split(":");
            int dim = Integer.parseInt(parts[0]);
            long seed = Long.parseLong(parts[1]);
            boolean amplified = parts.length > 2;
            ChunkGenerator<?> generator = generator(DimensionGenerator.perform(dim), seed, amplified);
            Random random = new Random(dim);
            JsonObject h = new JsonObject();
            h.addProperty("dimension", dim);
            h.addProperty("seed", seed);
            if (amplified) h.addProperty("amplified", true);
            JsonArray columns = new JsonArray();
            for (int i = 0; i < 64; i++) {
                int x = random.nextInt(20001) - 10000, z = random.nextInt(20001) - 10000;
                JsonArray c = new JsonArray();
                c.add(x);
                c.add(z);
                c.add(generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG));
                c.add(generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG));
                columns.add(c);
            }
            h.add("columns", columns);
            heights.add(h);
        }
        o.add("heights", heights);

        try (java.io.Writer w = new java.io.OutputStreamWriter(new java.util.zip.GZIPOutputStream(new java.io.FileOutputStream(file)), java.nio.charset.StandardCharsets.UTF_8)) {
            new GsonBuilder().serializeSpecialFloatingPointValues().create().toJson(o, w);
        }
        JsonObject written = new JsonObject();
        written.addProperty("written", file);
        return written;
    }

    static JsonArray height(String[] args) throws Exception {
        DimensionType type = DimensionGenerator.perform(Integer.parseInt(args[1]));
        ChunkGenerator<?> generator = generator(type, Long.parseLong(args[2]));
        JsonArray a = new JsonArray();
        for (int i = 3; i + 1 < args.length; i += 2) {
            int x = Integer.parseInt(args[i]), z = Integer.parseInt(args[i + 1]);
            JsonArray h = new JsonArray();
            h.add(x);
            h.add(z);
            h.add(generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG));
            h.add(generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG));
            a.add(h);
        }
        return a;
    }

    static Object[] randomCache(Registry<?> registry) throws Exception {
        registry.getRandom(new Random(0));
        return (Object[]) get(registry, MappedRegistry.class, "randomCache");
    }

    static List<String> names(Registry<?> registry) throws Exception {
        List<String> a = new ArrayList<>();
        for (Object o : randomCache(registry)) a.add(((Registry<Object>) registry).getKey(o).toString());
        return a;
    }

    static Object get(Object target, Class<?> owner, String name) throws Exception {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    static void set(Object target, Class<?> owner, String name, Object value) throws Exception {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    static String state(BlockState state) {
        return net.minecraft.commands.arguments.blocks.BlockStateParser.serialize(state);
    }
}
