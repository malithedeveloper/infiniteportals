import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.math.Vector3f;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.dimension.Dimension;
import net.minecraft.world.level.dimension.DimensionGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.DecoratedFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureManager;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

/**
 * Runs the snapshot's 43 hand-made dimensions and prints what they produce, as JSON. A chunk goes through the
 * snapshot's own chunk statuses in a level that has nothing but a seed and its settings; decoration runs in a region
 * of 17 by 17 chunks, like the FEATURES status. Vanilla biome features are swapped for features that do nothing, so
 * only what a dimension adds itself is left.
 *
 *   contract                                   dimension type facts, client look, heights and biomes of every special
 *   chunks ID SEED TYPE STRUCTURES ORDER OUT   decorates the chunks in ORDER (cx,cz;cx,cz...) and prints the chunks in OUT
 *   measure                                    what neighbour shape updates change in each template special
 *   resources DIR                              writes the lists the port keeps as resources
 *   suite FILE                                 what core's SpecialOracleTest compares, as gzipped JSON
 */
@SuppressWarnings("unchecked")
public class OracleSpecial {
    static sun.misc.Unsafe unsafe;
    static StructureManager templates;

    /** Every special in the order of the snapshot's CUSTOMS table. */
    static final int[] IDS = {741472677, 236157810, 1896587401, 726931095, 233542201, 669175628, 1929426645, 378547252,
        94341406, 1174283440, 1210674279, 344885676, 31674686, 2114493792, 1143264807, 1049823113, 1011847535,
        1902968744, 264458659, 1201319931, 1113696725, 1384344230, 214387762, 1098962767, 927632079, 307219718,
        545072168, 1834117187, 661885389, 1036032341, 484336196, 1059552697, 907661935, 1141490659, 1028465021,
        2003598857, 985130845, 107712651, 251137100, 1537997313, 1916276638, 894945615, 1791460938};
    static final String[] CUSTOM_ORES = {"coal_block", "iron_block", "gold_block", "redstone_block", "diamond_block",
        "lapis_block", "piston", "sticky_piston", "dispenser", "dropper", "observer", "hopper"};

    public static void main(String[] args) throws Exception {
        // The bootstrap sends System.out through the logger; the JSON goes to the real stream.
        java.io.PrintStream stdout = System.out;
        SharedConstants.IS_RUNNING_IN_IDE = false;
        Bootstrap.bootStrap();
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (sun.misc.Unsafe) f.get(null);
        loadTags();
        muteVanillaFeatures();
        templates = templateManager(false);
        JsonElement out;
        switch (args[0]) {
            case "contract": out = contract(); break;
            case "chunks": out = chunks(args[1], Long.parseLong(args[2]), args[3], Boolean.parseBoolean(args[4]), args[5], args[6]); break;
            case "measure": out = measure(); break;
            case "resources": out = resources(args[1]); break;
            case "suite": out = suite(args[1]); break;
            default: throw new IllegalArgumentException(args[0]);
        }
        stdout.println(new GsonBuilder().serializeSpecialFloatingPointValues().create().toJson(out));
        System.exit(0);
    }

    /** A server has its tags loaded before it generates anything; shape updates ask about walls, fences, logs. */
    static void loadTags() throws Exception {
        net.minecraft.server.packs.resources.SimpleReloadableResourceManager resources =
            new net.minecraft.server.packs.resources.SimpleReloadableResourceManager(net.minecraft.server.packs.PackType.SERVER_DATA, Thread.currentThread());
        resources.add(new net.minecraft.server.packs.VanillaPack("minecraft"));
        java.util.concurrent.Executor now = Runnable::run;
        net.minecraft.tags.TagCollection<Block> blocks = new net.minecraft.tags.TagCollection<>(Registry.BLOCK::getOptional, "tags/blocks", true, "block");
        blocks.load(blocks.prepare(resources, now).join());
        net.minecraft.tags.BlockTags.reset(blocks);
        net.minecraft.tags.TagCollection<net.minecraft.world.item.Item> items = new net.minecraft.tags.TagCollection<>(Registry.ITEM::getOptional, "tags/items", true, "item");
        items.load(items.prepare(resources, now).join());
        net.minecraft.tags.ItemTags.reset(items);
        net.minecraft.tags.TagCollection<net.minecraft.world.level.material.Fluid> fluids = new net.minecraft.tags.TagCollection<>(Registry.FLUID::getOptional, "tags/fluids", true, "fluid");
        fluids.load(fluids.prepare(resources, now).join());
        net.minecraft.tags.FluidTags.reset(fluids);
        net.minecraft.tags.TagCollection<EntityType<?>> entities = new net.minecraft.tags.TagCollection<>(Registry.ENTITY_TYPE::getOptional, "tags/entity_types", true, "entity_type");
        entities.load(entities.prepare(resources, now).join());
        net.minecraft.tags.EntityTypeTags.reset(entities);
    }

    /**
     * Swaps every vanilla biome feature for one that does nothing, keeping list positions so feature seeds stay the
     * same. The busy biome keeps the snapshot's own twelve ores; the between and shapes biomes keep everything.
     */
    static void muteVanillaFeatures() throws Exception {
        java.util.Set<Block> ores = new java.util.HashSet<>();
        for (String s : CUSTOM_ORES) ores.add(Registry.BLOCK.get(new ResourceLocation(s)));
        ConfiguredFeature<?, ?> none = Feature.NO_OP.configured(FeatureConfiguration.NONE);
        for (Biome biome : Registry.BIOME) {
            if (biome == Biomes.BETWEEN || biome == Biomes.SHAPES) continue;
            Map<GenerationStep.Decoration, List<ConfiguredFeature<?, ?>>> features =
                (Map<GenerationStep.Decoration, List<ConfiguredFeature<?, ?>>>) get(biome, Biome.class, "features");
            for (List<ConfiguredFeature<?, ?>> list : features.values()) {
                for (int i = 0; i < list.size(); i++) {
                    if (biome == Biomes.BUSY && list.get(i).config instanceof DecoratedFeatureConfiguration) {
                        FeatureConfiguration inner = ((DecoratedFeatureConfiguration) list.get(i).config).feature.config;
                        if (inner instanceof OreConfiguration && ores.contains(((OreConfiguration) inner).state.getBlock())) continue;
                    }
                    list.set(i, none);
                }
            }
        }
    }

    /** Templates read from the jar on demand, as the snapshot's structure manager loads them from its resources. */
    static StructureManager templateManager(boolean knownShape) throws Exception {
        JarTemplates manager = (JarTemplates) unsafe.allocateInstance(JarTemplates.class);
        set(manager, StructureManager.class, "structureRepository", new HashMap<>());
        set(manager, StructureManager.class, "fixerUpper", net.minecraft.util.datafix.DataFixers.getDataFixer());
        manager.knownShape = knownShape;
        return manager;
    }

    static class JarTemplates extends StructureManager {
        boolean knownShape;

        JarTemplates() {
            super(null, null, null);
        }

        @Override
        public StructureTemplate get(ResourceLocation location) {
            try {
                Map<ResourceLocation, StructureTemplate> repository = (Map<ResourceLocation, StructureTemplate>) OracleSpecial.get(this, StructureManager.class, "structureRepository");
                StructureTemplate template = repository.get(location);
                if (template != null) return template;
                CompoundTag tag;
                try (java.io.InputStream in = OracleSpecial.class.getResourceAsStream("/data/" + location.getNamespace() + "/structures/" + location.getPath() + ".nbt")) {
                    if (in == null) return null;
                    tag = NbtIo.readCompressed(in);
                }
                template = readStructure(tag);
                if (knownShape) {
                    StructureTemplate known = new KnownShapeTemplate();
                    known.load(template.save(new CompoundTag()));
                    template = known;
                }
                repository.put(location, template);
                return template;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    /** A template that skips the neighbour shape updates, to measure what they change. */
    static class KnownShapeTemplate extends StructureTemplate {
        @Override
        public boolean placeInWorld(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos pivot, StructurePlaceSettings settings, int flags) {
            return super.placeInWorld(level, pos, pivot, settings.setKnownShape(true), flags);
        }
    }

    /** A server level with only what world generation asks of it. */
    static class FakeLevel extends ServerLevel {
        ServerChunkCache cache;

        FakeLevel() {
            super(null, null, null, null, null, null);
        }

        @Override
        public void onBlockStateChange(BlockPos pos, BlockState from, BlockState to) {
        }

        @Override
        public ServerChunkCache getChunkSource() {
            return cache;
        }

        // An item frame plays a sound when it loads its item; a level without a server has nobody to play it to.
        @Override
        public void playSound(net.minecraft.world.entity.player.Player player, double x, double y, double z, net.minecraft.sounds.SoundEvent sound,
            net.minecraft.sounds.SoundSource source, float volume, float pitch) {
        }

        @Override
        public void playSound(net.minecraft.world.entity.player.Player player, net.minecraft.world.entity.Entity entity, net.minecraft.sounds.SoundEvent sound,
            net.minecraft.sounds.SoundSource source, float volume, float pitch) {
        }
    }

    /** Chunks of one dimension, generated on demand through the snapshot's chunk statuses. */
    static class World {
        final long seed;
        final boolean structures;
        final DimensionType type;
        final FakeLevel level;
        final Dimension dimension;
        final ChunkGenerator<?> generator;
        final BiomeManager biomes;
        final StructureManager manager;
        final Map<Long, ProtoChunk> chunks = new HashMap<>();

        World(int id, long seed, LevelType levelType, boolean structures, StructureManager manager) throws Exception {
            this.seed = seed;
            this.structures = structures;
            this.manager = manager;
            type = DimensionGenerator.perform(id);
            LevelData data = (LevelData) unsafe.allocateInstance(LevelData.class);
            set(data, LevelData.class, "seed", seed);
            set(data, LevelData.class, "generatorProvider", levelType.getDefaultProvider());
            set(data, LevelData.class, "generateMapFeatures", structures);
            level = (FakeLevel) unsafe.allocateInstance(FakeLevel.class);
            set(level, Level.class, "levelData", data);
            set(level, Level.class, "random", new Random(0));
            dimension = type.create(level);
            set(level, Level.class, "dimension", dimension);
            generator = dimension.createRandomLevelGenerator();
            ServerChunkCache cache = (ServerChunkCache) unsafe.allocateInstance(ServerChunkCache.class);
            set(cache, ServerChunkCache.class, "generator", generator);
            // Nothing has been lit while a chunk generates: the light engine knows no column, so sky light reads 15.
            LevelLightEngine light = new LevelLightEngine(new net.minecraft.world.level.chunk.LightChunkGetter() {
                public net.minecraft.world.level.BlockGetter getChunkForLighting(int x, int z) { return null; }
                public net.minecraft.world.level.BlockGetter getLevel() { return null; }
            }, true, true);
            ThreadedLevelLightEngine threaded = (ThreadedLevelLightEngine) unsafe.allocateInstance(ThreadedLevelLightEngine.class);
            set(threaded, LevelLightEngine.class, "blockEngine", get(light, LevelLightEngine.class, "blockEngine"));
            set(threaded, LevelLightEngine.class, "skyEngine", get(light, LevelLightEngine.class, "skyEngine"));
            set(cache, ServerChunkCache.class, "lightEngine", threaded);
            level.cache = cache;
            biomes = new BiomeManager(generator.getBiomeSource(), LevelData.obfuscateSeed(seed), type.getBiomeZoomer());
        }

        ProtoChunk chunk(int x, int z, ChunkStatus target) throws Exception {
            long key = ChunkPos.asLong(x, z);
            ProtoChunk c = chunks.get(key);
            if (c == null) {
                c = new ProtoChunk(new ChunkPos(x, z), UpgradeData.EMPTY);
                chunks.put(key, c);
            }
            while (!c.getStatus().isOrAfter(target)) step(c);
            return c;
        }

        void step(ProtoChunk c) throws Exception {
            ChunkStatus s = c.getStatus();
            ChunkPos p = c.getPos();
            if (s == ChunkStatus.EMPTY) {
                if (structures) generator.createStructures(biomes, c, generator, manager);
                c.setStatus(ChunkStatus.STRUCTURE_STARTS);
            } else if (s == ChunkStatus.STRUCTURE_STARTS) {
                if (structures) generator.createReferences(new WorldGenRegion(level, square(p.x, p.z, 8, ChunkStatus.STRUCTURE_STARTS)), c);
                c.setStatus(ChunkStatus.STRUCTURE_REFERENCES);
            } else if (s == ChunkStatus.STRUCTURE_REFERENCES) {
                generator.createBiomes(c);
                c.setStatus(ChunkStatus.BIOMES);
            } else if (s == ChunkStatus.BIOMES) {
                List<ChunkAccess> list = structures ? square(p.x, p.z, 8, ChunkStatus.STRUCTURE_STARTS) : java.util.Collections.singletonList(c);
                generator.fillFromNoise(new WorldGenRegion(level, list), c);
                c.setStatus(ChunkStatus.NOISE);
            } else if (s == ChunkStatus.NOISE) {
                generator.buildSurfaceAndBedrock(new WorldGenRegion(level, java.util.Collections.singletonList(c)), c);
                c.setStatus(ChunkStatus.SURFACE);
            } else if (s == ChunkStatus.SURFACE) {
                generator.applyCarvers(biomes, c, GenerationStep.Carving.AIR);
                c.setStatus(ChunkStatus.CARVERS);
            } else if (s == ChunkStatus.CARVERS) {
                generator.applyCarvers(biomes, c, GenerationStep.Carving.LIQUID);
                c.setStatus(ChunkStatus.LIQUID_CARVERS);
            } else throw new IllegalStateException(s.toString());
        }

        /** Chunks around (x, z) in the order a region keeps them. */
        List<ChunkAccess> square(int x, int z, int radius, ChunkStatus status) throws Exception {
            List<ChunkAccess> list = new ArrayList<>();
            for (int dz = -radius; dz <= radius; dz++) for (int dx = -radius; dx <= radius; dx++) list.add(chunk(x + dx, z + dz, status));
            return list;
        }

        /**
         * The FEATURES status for one chunk. The chunk keeps its LIQUID_CARVERS status so later writes from
         * neighbours do not ask the light engine; both statuses keep the same heightmaps.
         */
        void decorate(int x, int z) throws Exception {
            ProtoChunk c = chunk(x, z, ChunkStatus.LIQUID_CARVERS);
            List<ChunkAccess> list = square(x, z, 8, ChunkStatus.LIQUID_CARVERS);
            Heightmap.primeHeightmaps(c, EnumSet.of(Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE));
            generator.applyBiomeDecoration(new WorldGenRegion(level, list));
        }
    }

    static LevelType levelType(String name) {
        switch (name) {
            case "normal": return LevelType.NORMAL;
            case "large_biomes": return LevelType.LARGE_BIOMES;
            case "amplified": return LevelType.AMPLIFIED;
            default: throw new IllegalArgumentException(name);
        }
    }

    static int[][] pairs(String text) {
        if (text.isEmpty()) return new int[0][];
        String[] parts = text.split(";");
        int[][] out = new int[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            String[] p = parts[i].split(",");
            out[i] = new int[] {Integer.parseInt(p[0]), Integer.parseInt(p[1])};
        }
        return out;
    }

    /** Decorates the chunks in ORDER, then prints every chunk in OUT. */
    static JsonObject chunks(String dim, long seed, String levelType, boolean structures, String order, String out) throws Exception {
        World world = new World(Integer.parseInt(dim), seed, levelType(levelType), structures, templates);
        for (int[] p : pairs(order)) world.decorate(p[0], p[1]);
        JsonObject o = new JsonObject();
        o.addProperty("dimension", Integer.parseInt(dim));
        o.addProperty("seed", seed);
        o.addProperty("type", levelType);
        o.addProperty("structures", structures);
        o.addProperty("order", order);
        JsonArray chunks = new JsonArray();
        for (int[] p : pairs(out)) chunks.add(chunk(world.chunk(p[0], p[1], ChunkStatus.LIQUID_CARVERS)));
        o.add("chunks", chunks);
        return o;
    }

    /** Blocks as runs over a palette (x, then z, then y upwards), block entities, entities and scheduled ticks. */
    static JsonObject chunk(ProtoChunk chunk) throws Exception {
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
        o.addProperty("x", chunk.getPos().x);
        o.addProperty("z", chunk.getPos().z);
        JsonArray p = new JsonArray();
        for (String s : palette) p.add(s);
        o.add("palette", p);
        o.add("runs", runs);
        // Block entities as the full chunk made from this one gets them: each at its own position, then the data of
        // ones not made yet. The placeholder for a block entity not made yet is left out: the game makes a fresh one.
        // Saving the chunk first could lose one: G29 keys two signs by one mutable position, and a save reads both
        // keys after it moved, so only the full chunk path keeps both.
        TreeMap<Long, String> blockEntities = new TreeMap<>();
        for (net.minecraft.world.level.block.entity.BlockEntity be : chunk.getBlockEntities().values()) {
            blockEntities.put(be.getBlockPos().asLong(), snbt(be.save(new CompoundTag())));
        }
        for (Map.Entry<BlockPos, CompoundTag> e : chunk.getBlockEntityNbts().entrySet()) {
            if (!"DUMMY".equals(e.getValue().getString("id"))) blockEntities.putIfAbsent(e.getKey().asLong(), snbt(e.getValue()));
        }
        o.add("blockEntities", strings(blockEntities.values()));
        List<String> entities = new ArrayList<>();
        // A placed entity gets a random UUID, different on every run.
        for (CompoundTag tag : chunk.getEntities()) {
            CompoundTag copy = tag.copy();
            copy.remove("UUID");
            entities.add(snbt(copy));
        }
        o.add("entities", strings(entities));
        o.add("blockTicks", ticks(chunk, (net.minecraft.world.level.chunk.ProtoTickList<?>) chunk.getBlockTicks()));
        o.add("fluidTicks", ticks(chunk, (net.minecraft.world.level.chunk.ProtoTickList<?>) chunk.getLiquidTicks()));
        return o;
    }

    static JsonArray strings(java.util.Collection<String> values) {
        JsonArray a = new JsonArray();
        for (String s : values) a.add(s);
        return a;
    }

    /** Scheduled tick positions in chunk coordinates, sorted; a proto chunk keeps no delay and no duplicates. */
    static JsonArray ticks(ProtoChunk chunk, net.minecraft.world.level.chunk.ProtoTickList<?> list) throws Exception {
        it.unimi.dsi.fastutil.shorts.ShortList[] sections = (it.unimi.dsi.fastutil.shorts.ShortList[]) get(list, net.minecraft.world.level.chunk.ProtoTickList.class, "toBeTicked");
        java.util.TreeSet<Long> sorted = new java.util.TreeSet<>();
        for (int i = 0; i < sections.length; i++) {
            if (sections[i] == null) continue;
            for (short s : sections[i]) {
                BlockPos at = ProtoChunk.unpackOffsetCoordinates(s, i, chunk.getPos());
                sorted.add(((long) (at.getX() & 15) << 16) | ((long) at.getY() << 4) | (at.getZ() & 15));
            }
        }
        JsonArray a = new JsonArray();
        for (long v : sorted) {
            JsonArray t = new JsonArray();
            t.add((int) (v >> 16) & 15);
            t.add((int) (v >> 4) & 4095);
            t.add((int) v & 15);
            a.add(t);
        }
        return a;
    }

    /** What the neighbour shape updates of templates change: the same chunks with and without them. */
    static JsonArray measure() throws Exception {
        String[][] jobs = {
            {"31674686", "0,0;0,1;1,0", "0,0;0,1;1,0;1,1"},
            {"1011847535", "-1,-1", "-1,-1;-1,-2;-2,-1;-2,-2;0,-1;-1,0;0,0;0,-2;-2,0"},
            {"1902968744", "0,0;1,0;0,1", "0,0;1,0;0,1;-1,0;0,-1"},
            {"264458659", "0,0;1,0;0,1;1,1", "0,0;1,0;0,1;1,1"},
            {"1201319931", "0,0", "0,0;0,1;1,0;1,1"},
            {"1113696725", "0,0;1,0;0,1", "0,0;1,0;0,1;-1,0;0,-1;1,1"},
            {"214387762", "0,0", "0,0;1,0;0,1;1,1;2,0"},
            {"1098962767", "0,0", "0,0;1,0;0,1;1,1"},
            {"1896587401", "0,0;0,1;1,1", "0,0;0,1;1,1;1,0"}};
        StructureManager known = templateManager(true);
        JsonArray out = new JsonArray();
        for (String[] job : jobs) {
            World a = new World(Integer.parseInt(job[0]), 1L, LevelType.NORMAL, true, templates);
            World b = new World(Integer.parseInt(job[0]), 1L, LevelType.NORMAL, true, known);
            for (int[] p : pairs(job[1])) { a.decorate(p[0], p[1]); b.decorate(p[0], p[1]); }
            Map<String, Integer> changes = new TreeMap<>();
            for (int[] p : pairs(job[2])) {
                ProtoChunk ca = a.chunk(p[0], p[1], ChunkStatus.LIQUID_CARVERS), cb = b.chunk(p[0], p[1], ChunkStatus.LIQUID_CARVERS);
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 256; y++) {
                    BlockState sa = ca.getBlockState(pos.set(x, y, z)), sb = cb.getBlockState(pos);
                    if (sa != sb) changes.merge(state(sb) + " -> " + state(sa), 1, Integer::sum);
                }
                JsonObject ja = chunk(ca), jb = chunk(cb);
                for (String k : new String[] {"blockEntities", "entities", "blockTicks", "fluidTicks"}) {
                    if (!ja.get(k).equals(jb.get(k))) changes.merge(k + " differ: " + ja.get(k).getAsJsonArray().size() + " vs " + jb.get(k).getAsJsonArray().size(), 1, Integer::sum);
                }
            }
            JsonObject o = new JsonObject();
            o.addProperty("dimension", job[0]);
            JsonObject c = new JsonObject();
            for (Map.Entry<String, Integer> e : changes.entrySet()) c.addProperty(e.getKey(), e.getValue());
            o.add("changes", c);
            out.add(o);
        }
        return out;
    }

    static final long[] TIMES = {0L, 1L, 2999L, 6000L, 11999L, 12000L, 18000L, 23999L, 24000L, 24001L, 123456789L, -5000L, 9876543210123L};
    static final float[] PARTIALS = {0.0F, 0.5F, 0.99F};
    static final int[][] COLUMNS = {{0, 0}, {1, 1}, {-1, -1}, {-1, 1}, {1, -1}, {0, 5}, {5, 0}, {-5, 0}, {0, -5}, {37, -80},
        {-160, 230}, {49, 49}, {100, 0}, {75, 25}, {123456, -654321}, {-30000000, 29999999}};
    static final String[] ENTITIES = {"minecraft:pig", "minecraft:zombie", "minecraft:armor_stand", "minecraft:villager", "minecraft:bat"};

    /** Dimension type facts, client look, heights and biomes of every special and of two generated dimensions. */
    static JsonArray contract() throws Exception {
        JsonArray out = new JsonArray();
        int[] extra = {1, 1823388424};
        for (int n = 0; n < IDS.length + extra.length; n++) {
            int id = n < IDS.length ? IDS[n] : extra[n - IDS.length];
            for (String levelType : new String[] {"normal", "large_biomes", "amplified"}) {
                for (long seed : new long[] {1L, -4242424242L}) {
                    World w = new World(id, seed, levelType(levelType), false, templates);
                    if (!levelType.equals("normal") && !(w.generator instanceof net.minecraft.world.level.levelgen.OverworldLevelSource)) continue;
                    out.add(contract(id, seed, levelType, w));
                }
            }
        }
        return out;
    }

    static JsonObject contract(int id, long seed, String levelType, World w) throws Exception {
        Dimension d = w.dimension;
        DimensionType t = w.type;
        JsonObject c = new JsonObject();
        c.addProperty("id", id);
        c.addProperty("seed", seed);
        c.addProperty("type", levelType);
        c.addProperty("class", d.getClass().getSimpleName());
        c.addProperty("generator", w.generator.getClass().getSimpleName());
        c.addProperty("skyLight", t.hasSkyLight());
        c.addProperty("requirePortalGen", t.requirePortalGen());
        c.addProperty("zoomer", t.getBiomeZoomer().getClass().getSimpleName());
        c.addProperty("ceiling", d.isHasCeiling());
        c.addProperty("ultraWarm", d.isUltraWarm());
        c.addProperty("natural", d.isNaturalDimension());
        c.addProperty("mayRespawn", d.mayRespawn());
        c.addProperty("endSky", d.isEndSky());
        c.addProperty("sunSize", d.getSunSize());
        c.addProperty("moonSize", d.getMoonSize());
        c.add("sunTint", vector(d.getSunTint()));
        c.add("moonTint", vector(d.getMoonTint()));
        c.addProperty("cloudHeight", d.getCloudHeight());
        JsonArray ramp = new JsonArray();
        for (int i = 0; i < 16; i++) ramp.add(d.getBrightness(i));
        c.add("brightness", ramp);
        JsonArray time = new JsonArray();
        for (long l : TIMES) for (float f : PARTIALS) time.add(d.getTimeOfDay(l, f));
        c.add("timeOfDay", time);
        JsonArray fog = new JsonArray();
        for (Vec3 v : new Vec3[] {new Vec3(0.7, 0.8, 1.0), new Vec3(0.1, 0.25, 0.3)}) {
            for (float f : new float[] {0.0F, 0.3F, 1.0F}) {
                Vec3 r = d.getBrightnessDependentFogColor(v, f);
                fog.add(r.x);
                fog.add(r.y);
                fog.add(r.z);
            }
        }
        c.add("fog", fog);
        JsonArray foggy = new JsonArray();
        for (int[] p : COLUMNS) foggy.add(d.isFoggyAt(p[0], p[1]));
        c.add("foggy", foggy);
        JsonArray lightmap = new JsonArray();
        for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) {
            Vector3f v = new Vector3f(0.3F, 0.6F, 0.9F);
            d.modifyLightmapColor(i, j, v);
            lightmap.add(v.x());
            lightmap.add(v.y());
            lightmap.add(v.z());
        }
        c.add("lightmap", lightmap);
        JsonArray shade = new JsonArray();
        for (Direction dir : Direction.values()) for (boolean shaded : new boolean[] {false, true}) shade.add(d.getBlockShade(dir, shaded));
        c.add("shade", shade);
        Random random = new Random(id);
        JsonArray tints = new JsonArray();
        for (int i = 0; i < 48; i++) {
            int state = i < 3 ? new int[] {0, 1, Block.BLOCK_STATE_REGISTRY.size() - 1}[i] : random.nextInt(Block.BLOCK_STATE_REGISTRY.size());
            int[] p = i < COLUMNS.length ? COLUMNS[i] : new int[] {random.nextInt(401) - 200, random.nextInt(401) - 200};
            int y = random.nextInt(300) - 20;
            JsonArray e = new JsonArray();
            e.add(state);
            e.add(p[0]);
            e.add(y);
            e.add(p[1]);
            e.add(vector(d.getExtraTint(Block.BLOCK_STATE_REGISTRY.byId(state), new BlockPos(p[0], y, p[1]))));
            tints.add(e);
        }
        c.add("blockTints", tints);
        JsonArray entityTints = new JsonArray();
        for (int i = 0; i < 24; i++) {
            String name = ENTITIES[i % ENTITIES.length];
            EntityType<?> type = Registry.ENTITY_TYPE.get(new ResourceLocation(name));
            LivingEntity entity = (LivingEntity) type.create(w.level);
            double x = i < COLUMNS.length ? COLUMNS[i][0] + 0.25 : random.nextDouble() * 400 - 200;
            double z = i < COLUMNS.length ? COLUMNS[i][1] - 0.75 : random.nextDouble() * 400 - 200;
            double y = random.nextDouble() * 200;
            entity.setPos(x, y, z);
            JsonArray e = new JsonArray();
            e.add(Registry.ENTITY_TYPE.getId(type));
            e.add(x);
            e.add(y);
            e.add(z);
            e.add(vector(d.getEntityExtraTint(entity)));
            entityTints.add(e);
        }
        c.add("entityTints", entityTints);
        ChunkGenerator<?> g = w.generator;
        c.addProperty("seaLevel", g.getSeaLevel());
        c.addProperty("genDepth", g.getGenDepth());
        JsonArray heights = new JsonArray();
        for (int i = 0; i < 12; i++) {
            int x = i < 4 ? COLUMNS[i][0] : random.nextInt(4001) - 2000, z = i < 4 ? COLUMNS[i][1] : random.nextInt(4001) - 2000;
            JsonArray h = new JsonArray();
            h.add(x);
            h.add(z);
            h.add(g.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG));
            h.add(g.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG));
            heights.add(h);
        }
        c.add("baseHeights", heights);
        JsonArray noise = new JsonArray();
        for (int i = 0; i < 64; i++) {
            int qx = random.nextInt(4001) - 2000, qy = random.nextInt(64), qz = random.nextInt(4001) - 2000;
            JsonArray e = new JsonArray();
            e.add(qx);
            e.add(qy);
            e.add(qz);
            e.add(Registry.BIOME.getId(g.getBiomeSource().getNoiseBiome(qx, qy, qz)));
            noise.add(e);
        }
        c.add("noiseBiomes", noise);
        JsonArray zoomed = new JsonArray();
        for (int i = 0; i < 64; i++) {
            int x = random.nextInt(16001) - 8000, y = random.nextInt(256), z = random.nextInt(16001) - 8000;
            JsonArray e = new JsonArray();
            e.add(x);
            e.add(y);
            e.add(z);
            e.add(Registry.BIOME.getId(w.biomes.getBiome(new BlockPos(x, y, z))));
            zoomed.add(e);
        }
        c.add("biomes", zoomed);
        return c;
    }

    static JsonArray vector(Vector3f v) {
        JsonArray a = new JsonArray();
        a.add(v.x());
        a.add(v.y());
        a.add(v.z());
        return a;
    }

    /**
     * Writes the lists the port keeps as resources: biome facts the layered biome source asks for, the block lists
     * two dimensions draw from, and per block state the shape facts neighbour shape updates ask for.
     */
    static JsonObject resources(String dir) throws Exception {
        java.nio.file.Path folder = java.nio.file.Paths.get(dir);
        List<String> biomes = new ArrayList<>();
        for (Biome biome : Registry.BIOME) {
            Biome mutated = Biome.getMutatedVariant(biome);
            biomes.add(Registry.BIOME.getId(biome) + " " + Registry.BIOME.getKey(biome) + " " + biome.getBiomeCategory().name().toLowerCase(java.util.Locale.ROOT)
                + " " + biome.getPrecipitation().name().toLowerCase(java.util.Locale.ROOT) + " " + biome.getTemperatureCategory().name().toLowerCase(java.util.Locale.ROOT)
                + " " + biome.isMutated() + " " + (mutated == null ? -1 : Registry.BIOME.getId(mutated)));
        }
        write(folder.resolve("layer_biomes.txt"), biomes);

        List<String> blocks = new ArrayList<>();
        StringBuilder line = new StringBuilder("random");
        for (Object block : randomCache(Registry.BLOCK)) line.append(' ').append(Registry.BLOCK.getKey((Block) block));
        blocks.add(line.toString());
        line = new StringBuilder("stable");
        for (Block block : Registry.BLOCK) if (!block.isUnstable() && !block.isEntityBlock()) line.append(' ').append(Registry.BLOCK.getKey(block));
        blocks.add(line.toString());
        write(folder.resolve("special_blocks.txt"), blocks);

        net.minecraft.world.phys.shapes.VoxelShape[] tests = new net.minecraft.world.phys.shapes.VoxelShape[5];
        String[] names = {"POST_TEST", "NORTH_TEST", "EAST_TEST", "SOUTH_TEST", "WEST_TEST"};
        for (int i = 0; i < 5; i++) tests[i] = (net.minecraft.world.phys.shapes.VoxelShape) get(null, net.minecraft.world.level.block.WallBlock.class, names[i]);
        List<String> facts = new ArrayList<>();
        java.lang.reflect.Method exception = Block.class.getDeclaredMethod("isExceptionForConnection", Block.class);
        exception.setAccessible(true);
        for (Block block : Registry.BLOCK) {
            StringBuilder b = new StringBuilder(Registry.BLOCK.getKey(block).toString());
            int last = -1, count = 0;
            List<Integer> masks = new ArrayList<>();
            for (BlockState s : block.getStateDefinition().getPossibleStates()) {
                int mask = 0;
                for (Direction d : Direction.values()) if (s.isFaceSturdy(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO, d)) mask |= 1 << d.ordinal();
                net.minecraft.world.phys.shapes.VoxelShape face = s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).getFaceShape(Direction.DOWN);
                for (int i = 0; i < 5; i++) {
                    if (!net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(tests[i], face, net.minecraft.world.phys.shapes.BooleanOp.ONLY_FIRST)) mask |= 1 << 6 + i;
                }
                if (s.getFluidState().isSource()) mask |= 1 << 11;
                masks.add(mask);
            }
            for (int i = 0; i <= masks.size(); i++) {
                int m = i < masks.size() ? masks.get(i) : -2;
                if (m == last) { count++; continue; }
                if (count > 0) b.append(' ').append(last).append(count > 1 ? "*" + count : "");
                last = m;
                count = 1;
            }
            List<String> kinds = new ArrayList<>();
            if (block instanceof net.minecraft.world.level.block.LeavesBlock) kinds.add("leaves");
            if (block instanceof net.minecraft.world.level.block.StairBlock) kinds.add("stairs");
            if (block instanceof net.minecraft.world.level.block.WallBlock) kinds.add("wall");
            if (block instanceof net.minecraft.world.level.block.IronBarsBlock) kinds.add("bars");
            if (block instanceof net.minecraft.world.level.block.FenceGateBlock) kinds.add("gate");
            if (block instanceof net.minecraft.world.level.block.LiquidBlock) kinds.add("liquid");
            if (net.minecraft.tags.BlockTags.LOGS.contains(block)) kinds.add("log");
            if (net.minecraft.tags.BlockTags.WALLS.contains(block)) kinds.add("walls");
            if (net.minecraft.tags.BlockTags.WALL_POST_OVERRIDE.contains(block)) kinds.add("post_override");
            if ((Boolean) exception.invoke(null, block)) kinds.add("no_connect");
            if (!kinds.isEmpty()) b.append(" :").append(String.join(",", kinds));
            facts.add(b.toString());
        }
        write(folder.resolve("shape_facts.txt"), facts);

        JsonObject o = new JsonObject();
        o.addProperty("written", folder.toAbsolutePath().toString());
        JsonArray ores = new JsonArray();
        List<ConfiguredFeature<?, ?>> list = Biomes.BUSY.getFeaturesForStep(GenerationStep.Decoration.UNDERGROUND_ORES);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).config instanceof DecoratedFeatureConfiguration) {
                DecoratedFeatureConfiguration c = (DecoratedFeatureConfiguration) list.get(i).config;
                if (c.feature.config instanceof OreConfiguration) {
                    OreConfiguration ore = (OreConfiguration) c.feature.config;
                    ores.add(i + " " + state(ore.state) + " " + ore.size + " " + ore.target.getName());
                }
            }
        }
        o.add("busyOres", ores);
        return o;
    }

    static void write(java.nio.file.Path file, List<String> lines) throws Exception {
        java.nio.file.Files.write(file, (String.join("\n", lines) + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /** Names of the specials in the order of {@link #IDS}, as core's Special enum calls them. */
    static String name(int index) {
        if (index == IDS.length - 1) return "LAST_PAGE";
        if (index >= 13 && index <= 15) return new String[] {"G14_RED", "G14_GREEN", "G14_BLUE"}[index - 13];
        int n = index < 13 ? index + 1 : index - 1;
        return (n < 10 ? "G0" : "G") + n;
    }

    static int id(String name) {
        for (int i = 0; i < IDS.length; i++) if (name(i).equals(name)) return IDS[i];
        throw new IllegalArgumentException(name);
    }

    /**
     * The suite's chunk jobs: special, seed, world type, structures, chunks decorated in this order, chunks printed.
     * Specials that place templates run with structures on: the snapshot loads their templates while it looks for
     * structure starts, so with structures off it fails to decorate at all.
     */
    static final String[][] JOBS = {
        {"G01", "1", "normal", "false", "", "0,0;-3,-2"},
        {"G02", "1", "normal", "false", "", "0,0;-1,-1;5,-3"},
        {"G03", "1", "normal", "true", "0,0;1,0;0,1;1,1;0,2;1,2", "0,0;1,0;0,1;1,1;0,2;1,2"},
        {"G03", "-4242424242", "normal", "true", "-2,-1;-1,-1;-2,-2;-1,-2", "-2,-1;-1,-1"},
        {"G03", "1", "normal", "false", "0,1;1,1", "0,1;1,1"},
        {"G04", "1", "normal", "false", "", "0,0;-1,0"},
        {"G05", "1", "normal", "false", "", "0,0;1,2;-1,0;7,3"},
        {"G06", "1", "normal", "false", "-1,-1;0,-1;1,-1;-1,0;0,0;1,0;-1,1;0,1;1,1", "0,0"},
        {"G06", "-4242424242", "normal", "false", "-6,-6;-5,-6;-4,-6;-6,-5;-5,-5;-4,-5;-6,-4;-5,-4;-4,-4", "-5,-5"},
        {"G07", "1", "normal", "false", "", "0,0;1,0;0,1;6,2;-1,0"},
        {"G08", "1", "normal", "false", "", "0,0;-1,-1"},
        {"G09", "-4242424242", "large_biomes", "false", "", "3,-7"},
        {"G10", "1", "amplified", "false", "", "-2,5"},
        {"G11", "1", "normal", "false", "", "10,10"},
        {"G12", "1", "normal", "false", "", "0,0;-1,-1;7,2"},
        {"G12", "-4242424242", "normal", "false", "", "3,-3"},
        {"G13", "1", "normal", "true", "0,-1;0,0;-1,-1;-1,0", "0,0;-1,0"},
        {"G14_RED", "1", "normal", "false", "", "4,4"},
        {"G14_GREEN", "-4242424242", "large_biomes", "false", "", "-9,1"},
        {"G14_BLUE", "1", "amplified", "false", "", "0,-6"},
        {"G15", "1", "normal", "true", "-1,-1", "-1,-1;0,-1;-1,-2;0,-2;-1,0;0,0"},
        {"G16", "1", "normal", "true", "0,0;1,0;0,1;-1,-1", "0,0;-1,-1"},
        {"G17", "1", "normal", "true", "0,0;1,0;0,1;-1,-1;-1,0;0,-1", "0,0;-1,-1"},
        {"G18", "1", "normal", "true", "0,0;-32,-32;32,0", "0,0;-32,-32"},
        {"G19", "1", "normal", "true", "0,0;1,0;0,1;1,1;-1,0", "0,0;1,0;0,1;1,1"},
        {"G19", "-4242424242", "normal", "true", "-3,-3;-2,-3", "-3,-3;-2,-3"},
        {"G20", "1", "normal", "false", "", "0,0;-2,3"},
        {"G21", "1", "normal", "true", "0,0", "0,0;1,0"},
        {"G22", "1", "normal", "true", "0,0", "0,0"},
        {"G23", "1", "normal", "false", "", "0,0;-1,-1"},
        {"G23", "-4242424242", "normal", "false", "", "2,-5"},
        {"G24", "1", "normal", "false", "", "0,0;-1,-1;6,1"},
        {"G25", "1", "normal", "false", "0,-1;0,0;-1,0", "0,0;0,-1"},
        {"G26", "1", "normal", "false", "", "0,0;-1,-1"},
        {"G26", "-4242424242", "normal", "false", "", "4,-2"},
        {"G27", "1", "normal", "false", "", "0,0;-1,-1"},
        {"G28", "1", "normal", "false", "31415,92653", "31415,92653"},
        {"G29", "1", "normal", "false", "", "0,0;-1,2"},
        {"G30", "1", "normal", "false", "0,0;-3,2", "0,0;-3,2"},
        {"G31", "1", "normal", "false", "", "0,0;-1,0;-1,-1;0,-1;5,5"},
        {"G32", "1", "normal", "false", "", "0,0;-1,-1"},
        {"G33", "1", "normal", "false", "-1,-1;0,-1;1,-1;-1,0;0,0;1,0;-1,1;0,1;1,1", "0,0"},
        {"G34", "1", "normal", "false", "", "0,0;1,0;35,0;-1,0;3,1"},
        {"G35", "1", "normal", "false", "0,2;2,0;0,0;-4,-2;-2,-4", "0,2;2,0;0,0;-4,-2;-2,-4"},
        {"G36", "1", "normal", "false", "", "0,0;1,0"},
        {"G37", "1", "normal", "false", "G37", "G37"},
        {"G38", "1", "normal", "false", "19,-16;20,-16;19,-15;20,-15", "20,-15"},
        {"G39", "1", "normal", "false", "0,0;-2,1", "0,0;-2,1"},
        {"G40", "-4242424242", "normal", "false", "-1,-1;0,-1;1,-1;-1,0;0,0;1,0;-1,1;0,1;1,1", "0,0"},
        {"LAST_PAGE", "1", "normal", "false", "", "0,0;1,0;19,0;-1,0"},
        {"G20", "-4242424242", "normal", "false", "", "-3,-5"},
        {"G24", "-4242424242", "normal", "false", "", "-6,-2"},
        {"G25", "-4242424242", "normal", "false", "0,-6;0,-5;-1,-5", "0,-5;0,-6"},
        {"G30", "-4242424242", "normal", "false", "-5,-3;-4,-3", "-5,-3;-4,-3"},
        {"G33", "-4242424242", "normal", "false", "-5,-5;-4,-5;-3,-5;-5,-4;-4,-4;-3,-4;-5,-3;-4,-3;-3,-3", "-4,-4"},
        {"G35", "-4242424242", "normal", "false", "-2,-2;-4,-2;-2,-4", "-2,-2;-4,-2"},
        {"G37", "-4242424242", "normal", "false", "G37", "G37"},
        {"G38", "-4242424242", "normal", "false", "-20,15;-19,15", "-19,15"},
        {"G39", "-4242424242", "normal", "false", "-3,-3;-2,-3", "-3,-3;-2,-3"},
        {"G40", "1", "normal", "false", "-4,1;-3,1;-2,1;-4,2;-3,2;-2,2;-4,3;-3,3;-2,3", "-3,2"},
    };

    /** Writes what SpecialOracleTest compares to FILE as gzipped JSON, and prints how much of it there is. */
    static JsonObject suite(String file) throws Exception {
        JsonObject suite = new JsonObject();
        suite.add("contract", contract());
        JsonArray jobs = new JsonArray();
        for (String[] job : JOBS) {
            long seed = Long.parseLong(job[1]);
            boolean structures = Boolean.parseBoolean(job[3]);
            String order = job[4], out = job[5];
            if (order.equals("G37")) order = out = obsidianChunks();
            World world = new World(id(job[0]), seed, levelType(job[2]), structures, templates);
            if (job[0].equals("G12")) {
                // The snapshot drew G12's two noises from an unseeded random; core seeds them with the world seed.
                net.minecraft.world.level.levelgen.WorldgenRandom random = new net.minecraft.world.level.levelgen.WorldgenRandom(seed);
                set(world.generator, world.generator.getClass(), "face", new net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise(random, java.util.stream.IntStream.rangeClosed(-5, 0)));
                set(world.generator, world.generator.getClass(), "background", new net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise(random, java.util.stream.IntStream.rangeClosed(-5, 0)));
            }
            for (int[] p : pairs(order)) world.decorate(p[0], p[1]);
            JsonObject j = new JsonObject();
            j.addProperty("special", job[0]);
            j.addProperty("dimension", id(job[0]));
            j.addProperty("seed", seed);
            j.addProperty("type", job[2]);
            j.addProperty("structures", structures);
            j.addProperty("order", order);
            JsonArray chunks = new JsonArray();
            for (int[] p : pairs(out)) chunks.add(chunk(world.chunk(p[0], p[1], ChunkStatus.LIQUID_CARVERS)));
            j.add("chunks", chunks);
            jobs.add(j);
        }
        suite.add("jobs", jobs);
        try (java.io.Writer w = new java.io.OutputStreamWriter(new java.util.zip.GZIPOutputStream(new java.io.FileOutputStream(file)), java.nio.charset.StandardCharsets.UTF_8)) {
            new GsonBuilder().create().toJson(suite, w);
        }
        JsonObject summary = new JsonObject();
        summary.addProperty("contract", suite.getAsJsonArray("contract").size());
        summary.addProperty("jobs", jobs.size());
        return summary;
    }

    /** A 3 by 3 block of G37 chunks, around the first chunk near the origin that has an obsidian pillar. */
    static String obsidianChunks() {
        for (int r = 0; ; r++) {
            for (int i = -r; i <= r; i++) {
                for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r || i < 2 || j > -2) continue;
                    if (new Random(i * 341873128712L + j * 132897987541L).nextInt(10) != 0) continue;
                    StringBuilder b = new StringBuilder();
                    for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) b.append(b.length() > 0 ? ";" : "").append(i + dx).append(',').append(j + dz);
                    return b.toString();
                }
            }
        }
    }

    /** NBT as SNBT with sorted keys, the form core writes. */
    static String snbt(Tag tag) {
        StringBuilder b = new StringBuilder();
        snbt(tag, b);
        return b.toString();
    }

    static void snbt(Tag tag, StringBuilder b) {
        if (tag instanceof CompoundTag) {
            CompoundTag c = (CompoundTag) tag;
            b.append('{');
            boolean first = true;
            for (String key : new java.util.TreeSet<>(c.getAllKeys())) {
                if (!first) b.append(',');
                first = false;
                b.append(key.matches("[A-Za-z0-9._+-]+") ? key : quote(key)).append(':');
                snbt(c.get(key), b);
            }
            b.append('}');
        } else if (tag instanceof ListTag) {
            b.append('[');
            ListTag l = (ListTag) tag;
            for (int i = 0; i < l.size(); i++) {
                if (i > 0) b.append(',');
                snbt(l.get(i), b);
            }
            b.append(']');
        } else if (tag instanceof ByteArrayTag) {
            b.append("[B;");
            byte[] a = ((ByteArrayTag) tag).getAsByteArray();
            for (int i = 0; i < a.length; i++) b.append(i > 0 ? "," : "").append(a[i]).append('b');
            b.append(']');
        } else if (tag instanceof IntArrayTag) {
            b.append("[I;");
            int[] a = ((IntArrayTag) tag).getAsIntArray();
            for (int i = 0; i < a.length; i++) b.append(i > 0 ? "," : "").append(a[i]);
            b.append(']');
        } else if (tag instanceof LongArrayTag) {
            b.append("[L;");
            long[] a = ((LongArrayTag) tag).getAsLongArray();
            for (int i = 0; i < a.length; i++) b.append(i > 0 ? "," : "").append(a[i]).append('L');
            b.append(']');
        } else if (tag instanceof StringTag) {
            b.append(quote(tag.getAsString()));
        } else {
            NumericTag n = (NumericTag) tag;
            switch (tag.getId()) {
                case 1: b.append(n.getAsByte()).append('b'); break;
                case 2: b.append(n.getAsShort()).append('s'); break;
                case 3: b.append(n.getAsInt()); break;
                case 4: b.append(n.getAsLong()).append('L'); break;
                case 5: b.append(n.getAsFloat()).append('f'); break;
                case 6: b.append(n.getAsDouble()).append('d'); break;
                default: throw new IllegalArgumentException(tag.toString());
            }
        }
    }

    static String quote(String s) {
        return '"' + s.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }

    static Object[] randomCache(Registry<?> registry) throws Exception {
        registry.getRandom(new Random(0));
        return (Object[]) get(registry, MappedRegistry.class, "randomCache");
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
