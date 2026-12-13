package com.malidev.infiniteportals.world;

//? if >=1.21.6 {
/*import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
*///?}
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.gen.BlockStates;
import com.malidev.infiniteportals.core.gen.ChunkWriter;
import com.malidev.infiniteportals.core.gen.WorldWriter;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.DSL;
//? if >=1.16 {
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
//?} else {
/*import com.mojang.datafixers.Dynamic;
*///?}
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.SharedConstants;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
//? if >=1.21.2 {
import net.minecraft.world.entity.EntitySpawnReason;
//?}
import net.minecraft.world.entity.EntityType;
//? if >=1.17 {
import net.minecraft.world.level.LevelHeightAccessor;
//?}
//? if >=1.16 {
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
//?}
//? if >=1.15 {
import net.minecraft.world.level.biome.BiomeManager;
//?}
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
//? if >=1.18 {
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.ticks.ScheduledTick;
//?}

/**
 * Generates the chunks of a snapshot dimension, generated or hand-made, with core's port of the snapshot. A dimension
 * that uses the world's own generator gets that generator for its terrain and biomes in a world core cannot generate
 * (flat, debug, single biome, custom), as it did in the snapshot; core still decorates it.
 */
//? if >=1.16 {
public class GeneratedChunkGenerator extends ChunkGenerator {
//?} else {
/*// Before 1.16 a generator had settings of a type of its own; these are the defaults, and place structures as usual.
public class GeneratedChunkGenerator extends ChunkGenerator<net.minecraft.world.level.levelgen.ChunkGeneratorSettings> {
*///?}
    //? if >=1.16 {
    static final Codec<InfiniteDimension.WorldType> WORLD_TYPE = Codec.STRING.xmap(InfiniteDimension.WorldType::valueOf, Enum::name);
    //? if >=1.19.3 || <1.18 {
    public static final MapCodec<GeneratedChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource),
        Codec.INT.fieldOf("dimension").forGetter(g -> g.dimension.id()),
        Codec.LONG.fieldOf("seed").forGetter(g -> g.seed),
        WORLD_TYPE.fieldOf("world_type").forGetter(g -> g.type),
        Codec.BOOL.fieldOf("structures").forGetter(g -> g.structures)
    ).apply(i, (biomes, id, seed, type, structures) ->
        new GeneratedChunkGenerator(biomes, InfiniteDimension.of(id, seed, type, structures), seed, type, structures, null, null)));
    //?} else {
    /*// Before 1.19.3 a chunk generator held the structure sets it places.
    public static final MapCodec<GeneratedChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        net.minecraft.resources.RegistryOps.retrieveRegistry(Registries.STRUCTURE_SET).forGetter(g -> g.structureSets),
        BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource),
        Codec.INT.fieldOf("dimension").forGetter(g -> g.dimension.id()),
        Codec.LONG.fieldOf("seed").forGetter(g -> g.seed),
        WORLD_TYPE.fieldOf("world_type").forGetter(g -> g.type),
        Codec.BOOL.fieldOf("structures").forGetter(g -> g.structures)
    ).apply(i, (sets, biomes, id, seed, type, structures) ->
        new GeneratedChunkGenerator(sets, biomes, InfiniteDimension.of(id, seed, type, structures), seed, type, structures, null, null)));
    *///?}
    //?}
    /** The world version the snapshot saved; block states, block entities and entities are upgraded from there. */
    static final int SNAPSHOT_DATA_VERSION = 2522;
    private static volatile BlockState[] states = new BlockState[0];
    /** Core's number for each block that came out of {@link #state}, so core reads back the names it wrote. */
    private static final Map<BlockState, Integer> IDS = new ConcurrentHashMap<>();
    private final InfiniteDimension dimension;
    private final long seed;
    private final InfiniteDimension.WorldType type;
    private final boolean structures;
    /** The world's own generator and its random state, for a dimension that uses it in a world core cannot generate. */
    //? if >=1.16 {
    private final ChunkGenerator own;
    //?} else {
    /*private final ChunkGenerator<?> own;
    *///?}
    private final RandomState ownRandom;

    //? if >=1.19.3 {
    GeneratedChunkGenerator(BiomeSource biomes, InfiniteDimension dimension, long seed, InfiniteDimension.WorldType type, boolean structures,
                            ChunkGenerator own, RandomState ownRandom) {
        super(biomes);
    //?} else if >=1.18 {
    /*GeneratedChunkGenerator(net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.StructureSet> sets, BiomeSource biomes, InfiniteDimension dimension,
                            long seed, InfiniteDimension.WorldType type, boolean structures, ChunkGenerator own, RandomState ownRandom) {
        super(sets, java.util.Optional.empty(), biomes);
    *///?} else if >=1.16 {
    /*GeneratedChunkGenerator(BiomeSource biomes, InfiniteDimension dimension, long seed, InfiniteDimension.WorldType type, boolean structures,
                            ChunkGenerator own, RandomState ownRandom) {
        // Before 1.18 the biomes name the structures, and these settings place them.
        super(biomes, own != null ? own.getSettings() : new net.minecraft.world.level.levelgen.StructureSettings(true));
    *///?} else {
    /*// Before 1.16 a generator belongs to its level.
    GeneratedChunkGenerator(net.minecraft.world.level.LevelAccessor level, BiomeSource biomes, InfiniteDimension dimension, long seed, InfiniteDimension.WorldType type,
                            boolean structures, ChunkGenerator<?> own) {
        super(level, biomes, own != null ? own.getSettings() : new net.minecraft.world.level.levelgen.ChunkGeneratorSettings());
        Object ownRandom = null;
    *///?}
        this.dimension = dimension;
        this.seed = seed;
        this.type = type;
        this.structures = structures;
        this.own = own;
        this.ownRandom = ownRandom;
    }

    //? if >=1.20.5 {
    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }
    //?} else if >=1.16 {
    /*@Override
    protected com.mojang.serialization.Codec<? extends ChunkGenerator> codec() { return CODEC.codec(); }
    *///?}

    /** The game's block for a state number of core. Parsed once per number; chunks are made on several threads. */
    public static BlockState state(int id) {
        BlockState[] known = states;
        if (id < known.length && known[id] != null) return known[id];
        synchronized (GeneratedChunkGenerator.class) {
            known = states;
            if (id >= known.length) known = Arrays.copyOf(known, Math.max(id + 1, known.length * 2));
            if (known[id] == null) {
                BlockState state = upgrade(BlockStates.name(id));
                if (state != null) IDS.putIfAbsent(state, id);
                known[id] = state != null ? state : Blocks.STONE.defaultBlockState();
            }
            states = known;
            return known[id];
        }
    }

    /** Gives a state of a block the snapshot lacked its own name in core, for a game that has the block; returns the name. */
    static synchronized String remember(BlockState state) {
        String name = BlockStateParser.serialize(state);
        int id = BlockStates.id(name);
        if (id >= states.length) states = Arrays.copyOf(states, Math.max(id + 1, states.length * 2));
        states[id] = state;
        IDS.putIfAbsent(state, id);
        return name;
    }

    /** Core's number for a block of the game: the snapshot state that became it, else the block's own name. */
    static int id(BlockState state) {
        Integer id = IDS.get(state);
        return id != null ? id : BlockStates.id(BlockStateParser.serialize(state));
    }

    /** A block state as the snapshot wrote it, renamed the way the game upgrades old worlds; null for a block this version lacks. */
    private static BlockState upgrade(String name) {
        try {
            int bracket = name.indexOf('[');
            CompoundTag tag = new CompoundTag();
            String snapshotBlock = bracket < 0 ? name : name.substring(0, bracket);
            // The snapshot's blocks that the game never got are this mod's.
            if (snapshotBlock.equals("minecraft:ant") || snapshotBlock.equals("minecraft:book_box") || snapshotBlock.equals("minecraft:cursor"))
                snapshotBlock = "infiniteportals" + snapshotBlock.substring(9);
            tag.putString("Name", snapshotBlock);
            if (bracket >= 0) {
                CompoundTag properties = new CompoundTag();
                for (String pair : name.substring(bracket + 1, name.length() - 1).split(",")) {
                    int equals = pair.indexOf('=');
                    properties.putString(pair.substring(0, equals), pair.substring(equals + 1));
                }
                tag.put("Properties", properties);
            }
            CompoundTag fixed = (CompoundTag) upgrade(References.BLOCK_STATE, tag);
            // 26.3 names the block "id" and its properties "properties".
            //? if >=26.3 {
            /*ResourceLocation block = ResourceLocation.tryParse(fixed.getStringOr("id", ""));
            *///?} else if >=1.21.5 {
            /*ResourceLocation block = ResourceLocation.tryParse(fixed.getStringOr("Name", ""));
            *///?} else {
            ResourceLocation block = ResourceLocation.tryParse(fixed.getString("Name"));
            //?}
            //? if >=1.21.2 {
            return block != null && BuiltInRegistries.BLOCK.containsKey(block) ? NbtUtils.readBlockState(BuiltInRegistries.BLOCK, fixed) : null;
            //?} else if >=1.19.3 {
            /*return block != null && BuiltInRegistries.BLOCK.containsKey(block) ? NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), fixed) : null;
            *///?} else {
            /*return block != null && BuiltInRegistries.BLOCK.containsKey(block) ? NbtUtils.readBlockState(fixed) : null;
            *///?}
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static net.minecraft.nbt.Tag upgrade(DSL.TypeReference type, net.minecraft.nbt.Tag tag) {
        int now = dataVersion();
        //? if >=1.16 {
        return DataFixers.getDataFixer().update(type, new Dynamic<>(NbtOps.INSTANCE, tag), SNAPSHOT_DATA_VERSION, now).getValue();
        //?} else {
        /*return older(type, DataFixers.getDataFixer().update(type, new Dynamic<>(NbtOps.INSTANCE, tag), SNAPSHOT_DATA_VERSION, now).getValue());
        *///?}
    }

    //? if <1.16 {
    /*/^*
     * The snapshot is newer than 1.15, and no data fixer takes data back. What it wrote that 1.15 reads otherwise: a
     * wall had a low or tall side where 1.15 has a side or none, the nether woods did not exist yet, and a villager's
     * memories held places in a form 1.15 cannot read, so it forgets them.
     ^/
    private static net.minecraft.nbt.Tag older(DSL.TypeReference type, net.minecraft.nbt.Tag tag) {
        if (type == References.BLOCK_STATE) {
            // ponytail: crimson and warped wood become oak, as signs, planks and logs; other blocks 1.15 lacks stay stone.
            String name = ((CompoundTag) tag).getString("Name");
            ((CompoundTag) tag).putString("Name", name.replaceFirst("(crimson|warped)_", "oak_").replace("oak_stem", "oak_log").replace("oak_hyphae", "oak_wood"));
        }
        if (type == References.BLOCK_STATE && ((CompoundTag) tag).getString("Name").endsWith("_wall")) {
            CompoundTag properties = ((CompoundTag) tag).getCompound("Properties");
            for (String side : new String[] {"north", "east", "south", "west"}) {
                if (properties.contains(side)) properties.putString(side, Boolean.toString(!"none".equals(properties.getString(side))));
            }
        } else if (type == References.ENTITY_TREE) {
            forget((CompoundTag) tag);
        }
        return tag;
    }

    private static void forget(CompoundTag entity) {
        entity.remove("Brain");
        net.minecraft.nbt.ListTag passengers = entity.getList("Passengers", 10);
        for (int i = 0; i < passengers.size(); i++) forget(passengers.getCompound(i));
    }
    *///?}

    /** The data version of this game, what the data fixers upgrade to. */
    static int dataVersion() {
        //? if >=1.21.6 {
        /*return SharedConstants.getCurrentVersion().dataVersion().version();
        *///?} else if >=1.18 {
        return SharedConstants.getCurrentVersion().getDataVersion().getVersion();
        //?} else {
        /*return SharedConstants.getCurrentVersion().getWorldVersion();
        *///?}
    }

    /** SNBT core wrote in the snapshot's format, upgraded to this version. */
    private static CompoundTag upgrade(DSL.TypeReference type, String snbt) {
        // The snapshot's blocks and items that the game never got, as the templates' chests and item frames hold them, are this mod's.
        snbt = snbt.replaceAll("\"minecraft:(ant|book_box|cursor|footprint|fine_item)\"", "\"infiniteportals:$1\"");
        try {
            //? if >=1.21.5 {
            /*return (CompoundTag) upgrade(type, TagParser.parseCompoundFully(snbt));
            *///?} else {
            return (CompoundTag) upgrade(type, TagParser.parseTag(snbt));
            //?}
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException("core wrote SNBT the game cannot read: " + snbt, e);
        }
    }

    // Before 1.21 these steps also get the executor to run on. 26.4 samples the noise biomes first, then zooms them.
    //? if >=26.4 {
    /*@Override
    public CompletableFuture<ChunkAccess> createNoiseBiomes(RandomState random, Blender blender, net.minecraft.world.level.chunk.ProtoChunk chunk,
                                                            net.minecraft.world.level.chunk.PalettedContainerFactory containers) {
        return own != null ? own.createNoiseBiomes(ownRandom, blender, chunk, containers) : super.createNoiseBiomes(random, blender, chunk, containers);
    }

    // The game blends the grid cells around a block; a snapshot world may want that blend at height 0 for every
    // height, or no blend at all (see BiomeManagerMixin for the versions that zoom on each lookup).
    @Override
    public CompletableFuture<ChunkAccess> createBiomes(net.minecraft.world.level.biome.NoiseBiomeResolver biomes, RandomState random, ChunkAccess chunk) {
        com.malidev.infiniteportals.core.Special.Zoomer zoomer = dimension.zoomer();
        if (zoomer == com.malidev.infiniteportals.core.Special.Zoomer.FUZZY)
            return own != null ? own.createBiomes(biomes, ownRandom, chunk) : super.createBiomes(biomes, random, chunk);
        BiomeManager blend = new BiomeManager(biomes, BiomeManager.obfuscateSeed((own != null ? ownRandom : random).seed()));
        boolean nearest = zoomer == com.malidev.infiniteportals.core.Special.Zoomer.NEAREST;
        chunk.fillBiomes((x, y, z) -> nearest ? biomes.getNoiseBiome(x >> 2, y >> 2, z >> 2) : blend.getBiome(x, 0, z));
        return CompletableFuture.completedFuture(chunk);
    }
    *///?} else if >=1.21 {
    @Override
    public CompletableFuture<ChunkAccess> createBiomes(RandomState random, Blender blender, StructureManager structures, ChunkAccess chunk) {
        return own != null ? own.createBiomes(ownRandom, blender, structures, chunk) : super.createBiomes(random, blender, structures, chunk);
    }
    //?} else if >=1.19.3 {
    /*@Override
    public CompletableFuture<ChunkAccess> createBiomes(java.util.concurrent.Executor executor, RandomState random, Blender blender, StructureManager structures, ChunkAccess chunk) {
        return own != null ? own.createBiomes(executor, ownRandom, blender, structures, chunk) : super.createBiomes(executor, random, blender, structures, chunk);
    }
    *///?} else if >=1.19 {
    /*@Override
    public CompletableFuture<ChunkAccess> createBiomes(net.minecraft.core.Registry<net.minecraft.world.level.biome.Biome> biomes, java.util.concurrent.Executor executor,
                                                       RandomState random, Blender blender, StructureManager structures, ChunkAccess chunk) {
        return own != null ? own.createBiomes(biomes, executor, ownRandom, blender, structures, chunk) : super.createBiomes(biomes, executor, random, blender, structures, chunk);
    }
    *///?} else if >=1.18 {
    /*@Override
    public CompletableFuture<ChunkAccess> createBiomes(net.minecraft.core.Registry<net.minecraft.world.level.biome.Biome> biomes, java.util.concurrent.Executor executor,
                                                       Blender blender, StructureManager structures, ChunkAccess chunk) {
        return own != null ? own.createBiomes(biomes, executor, blender, structures, chunk) : super.createBiomes(biomes, executor, blender, structures, chunk);
    }

    // Before 1.19 a generator is made for one seed; this one already holds the dimension's.
    @Override
    public ChunkGenerator withSeed(long seed) { return this; }

    @Override
    public net.minecraft.world.level.biome.Climate.Sampler climateSampler() {
        return own != null ? own.climateSampler() : net.minecraft.world.level.biome.Climate.empty();
    }
    *///?} else if >=1.16 {
    /*@Override
    public void createBiomes(net.minecraft.core.Registry<net.minecraft.world.level.biome.Biome> biomes, ChunkAccess chunk) {
        if (own != null) own.createBiomes(biomes, chunk);
        else super.createBiomes(biomes, chunk);
    }

    // Before 1.19 a generator is made for one seed; this one already holds the dimension's.
    @Override
    public ChunkGenerator withSeed(long seed) { return this; }
    *///?} else {
    /*@Override
    public void createBiomes(ChunkAccess chunk) {
        if (own != null) own.createBiomes(chunk);
        else super.createBiomes(chunk);
    }
    *///?}

    // 26.3 builds terrain, surface and carvers in one step; 26.4 takes the biome manager out of it.
    //? if >=26.4 {
    /*@Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState random, StructureManager structures,
                                                       WorldGenRegion region, java.util.Set<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> possibleBiomes) {
        if (own != null) return own.buildTerrain(chunk, blender, ownRandom, structures, region, possibleBiomes);
    *///?} else if >=26.3 {
    /*@Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState random, StructureManager structures, BiomeManager biomes,
                                                       WorldGenRegion region, java.util.Set<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> possibleBiomes) {
        if (own != null) return own.buildTerrain(chunk, blender, ownRandom, structures, biomes, region, possibleBiomes);
    *///?} else if >=1.21 {
    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        if (own != null) return own.fillFromNoise(blender, ownRandom, structures, chunk);
    //?} else if >=1.19 {
    /*@Override
    public CompletableFuture<ChunkAccess> fillFromNoise(java.util.concurrent.Executor executor, Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        if (own != null) return own.fillFromNoise(executor, blender, ownRandom, structures, chunk);
    *///?} else if >=1.18 {
    /*@Override
    public CompletableFuture<ChunkAccess> fillFromNoise(java.util.concurrent.Executor executor, Blender blender, StructureManager structures, ChunkAccess chunk) {
        if (own != null) return own.fillFromNoise(executor, blender, structures, chunk);
    *///?} else if >=1.17 {
    /*@Override
    public CompletableFuture<ChunkAccess> fillFromNoise(java.util.concurrent.Executor executor, StructureManager structures, ChunkAccess chunk) {
        if (own != null) return own.fillFromNoise(executor, structures, chunk);
    *///?} else if >=1.16 {
    /*@Override
    public void fillFromNoise(net.minecraft.world.level.LevelAccessor level, StructureManager structures, ChunkAccess chunk) {
        if (own != null) {
            own.fillFromNoise(level, structures, chunk);
            return;
        }
    *///?} else {
    /*@Override
    public void fillFromNoise(net.minecraft.world.level.LevelAccessor level, ChunkAccess chunk) {
        if (own != null) {
            own.fillFromNoise(level, chunk);
            return;
        }
    *///?}
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int baseX = chunk.getPos().getMinBlockX(), baseZ = chunk.getPos().getMinBlockZ();
        // Core hands over local x and z; "& 15" also keeps world coordinates inside this chunk.
        //? if >=26.1 {
        /*dimension.fill(chunk.getPos().x(), chunk.getPos().z(), new ChunkWriter() {
        *///?} else {
        dimension.fill(chunk.getPos().x, chunk.getPos().z, new ChunkWriter() {
        //?}
            @Override
            public void set(int x, int y, int z, int state) {
                //? if >=1.21.5 {
                /*chunk.setBlockState(pos.set(baseX + x, y, baseZ + z), state(state), 0);
                *///?} else {
                chunk.setBlockState(pos.set(baseX + x, y, baseZ + z), state(state), false);
                //?}
            }

            @Override
            public void blockEntity(int x, int y, int z, String snbt) {
                CompoundTag tag = upgrade(References.BLOCK_ENTITY, snbt);
                tag.putInt("x", baseX + (x & 15));
                tag.putInt("y", y);
                tag.putInt("z", baseZ + (z & 15));
                chunk.setBlockEntityNbt(tag);
            }

            @Override
            public void blockTick(int x, int y, int z) {
                BlockPos at = new BlockPos(baseX + (x & 15), y, baseZ + (z & 15));
                //? if >=1.18 {
                chunk.getBlockTicks().schedule(new ScheduledTick<>(chunk.getBlockState(at).getBlock(), at, 0L, 0L));
                //?} else {
                /*chunk.getBlockTicks().scheduleTick(at, chunk.getBlockState(at).getBlock(), 0);
                *///?}
            }

            @Override
            public void fluidTick(int x, int y, int z) {
                BlockPos at = new BlockPos(baseX + (x & 15), y, baseZ + (z & 15));
                //? if >=1.18 {
                chunk.getFluidTicks().schedule(new ScheduledTick<>(chunk.getFluidState(at).getType(), at, 0L, 0L));
                //?} else {
                /*chunk.getLiquidTicks().scheduleTick(at, chunk.getFluidState(at).getType(), 0);
                *///?}
            }
        });
        //? if >=1.17 {
        return CompletableFuture.completedFuture(chunk);
        //?}
    }

    /**
     * The biomes' own features and structures where the snapshot ran them, then the snapshot's decoration. Snow and ice
     * follow this world's generated biomes (GeneratedBiomes).
     */
    @Override
    //? if >=1.18 {
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        int before = GeneratedBiomes.enter(dimension.id());
        try {
        if (dimension.vanillaDecoration()) super.applyBiomeDecoration(level, chunk, structures);
    //?} else {
    /*//? if >=1.16 {
    public void applyBiomeDecoration(WorldGenRegion level, StructureManager structures) {
    //?} else {
    public void applyBiomeDecoration(WorldGenRegion level) {
    //?}
        int before = GeneratedBiomes.enter(dimension.id());
        try {
        // Before 1.18 the region knows the chunk it decorates.
        //? if >=1.17 {
        ChunkAccess chunk = level.getChunk(level.getCenter().x, level.getCenter().z);
        //?} else {
        ChunkAccess chunk = level.getChunk(level.getCenterX(), level.getCenterZ());
        //?}
        //? if >=1.16 {
        if (dimension.vanillaDecoration()) super.applyBiomeDecoration(level, structures);
        //?} else {
        if (dimension.vanillaDecoration()) super.applyBiomeDecoration(level);
        //?}
    *///?}
        //? if >=26.1 {
        /*dimension.decorate(chunk.getPos().x(), chunk.getPos().z(), new Decoration(level));
        *///?} else {
        dimension.decorate(chunk.getPos().x, chunk.getPos().z, new Decoration(level));
        //?}
        } finally {
            GeneratedBiomes.enter(before);
        }
    }

    /** What core's decoration reads and writes: the region the game hands out, one chunk around the decorated one. */
    private static final class Decoration implements WorldWriter {
        private final WorldGenLevel level;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        Decoration(WorldGenLevel level) {
            this.level = level;
        }

        @Override
        public int get(int x, int y, int z) {
            return id(level.getBlockState(pos.set(x, y, z)));
        }

        @Override
        public void set(int x, int y, int z, int state) {
            level.setBlock(pos.set(x, y, z), state(state), 2);
        }

        // ponytail: scans down from the top every call, since the game only updates these heightmaps after decoration;
        // keep a per-column cache if decoration gets slow.
        @Override
        public int height(int x, int z, boolean noLeaves) {
            Heightmap.Types type = noLeaves ? Heightmap.Types.MOTION_BLOCKING_NO_LEAVES : Heightmap.Types.MOTION_BLOCKING;
            for (int y = 255; y >= 0; y--) if (type.isOpaque().test(level.getBlockState(pos.set(x, y, z)))) return y + 1;
            return 0;
        }

        @Override
        public void blockEntity(int x, int y, int z, String snbt) {
            BlockEntity entity = level.getBlockEntity(new BlockPos(x, y, z));
            //? if >=1.21.6 {
            /*if (entity != null) entity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), upgrade(References.BLOCK_ENTITY, snbt)));
            *///?} else if >=1.20.5 {
            if (entity != null) entity.loadWithComponents(upgrade(References.BLOCK_ENTITY, snbt), level.registryAccess());
            //?} else if >=1.17 {
            /*if (entity != null) entity.load(upgrade(References.BLOCK_ENTITY, snbt));
            *///?} else if >=1.16 {
            /*if (entity != null) entity.load(level.getBlockState(new BlockPos(x, y, z)), upgrade(References.BLOCK_ENTITY, snbt));
            *///?} else {
            /*if (entity != null) entity.load(upgrade(References.BLOCK_ENTITY, snbt));
            *///?}
        }

        /** Without a UUID in the data, the entity keeps the random one it was made with, as in the snapshot. */
        @Override
        public void entity(String snbt) {
            //? if >=26.2 {
            /*EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), upgrade(References.ENTITY_TREE, snbt)), level.getLevel(),
                new net.minecraft.world.entity.EntitySpawnRequest(EntitySpawnReason.STRUCTURE, false))
            *///?} else if >=1.21.6 {
            /*EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), upgrade(References.ENTITY_TREE, snbt)), level.getLevel(), EntitySpawnReason.STRUCTURE)
            *///?} else if >=1.21.2 {
            EntityType.create(upgrade(References.ENTITY_TREE, snbt), level.getLevel(), EntitySpawnReason.STRUCTURE)
            //?} else if >=1.16 {
            /*EntityType.create(upgrade(References.ENTITY_TREE, snbt), level.getLevel())
            *///?}
            //? if >=1.16 {
                .ifPresent(level::addFreshEntityWithPassengers);
            //?} else {
            /*// Before 1.16 the region adds one entity at a time; the game's loader hands over each rider too.
            EntityType.loadEntityRecursive(upgrade(References.ENTITY_TREE, snbt), level.getLevel(), entity -> level.addFreshEntity(entity) ? entity : null);
            *///?}
        }

        @Override
        public void blockTick(int x, int y, int z) {
            BlockPos at = new BlockPos(x, y, z);
            //? if >=1.18 {
            level.scheduleTick(at, level.getBlockState(at).getBlock(), 0);
            //?} else {
            /*level.getBlockTicks().scheduleTick(at, level.getBlockState(at).getBlock(), 0);
            *///?}
        }

        @Override
        public void fluidTick(int x, int y, int z) {
            BlockPos at = new BlockPos(x, y, z);
            //? if >=1.18 {
            level.scheduleTick(at, level.getFluidState(at).getType(), 0);
            //?} else {
            /*level.getLiquidTicks().scheduleTick(at, level.getFluidState(at).getType(), 0);
            *///?}
        }
    }

    // 26.4 asks for the first free height instead of the base height; both are the same number.
    @Override
    //? if >=26.4 {
    /*public int getFirstFreeHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        if (own != null) return own.getFirstFreeHeight(x, z, type, level, ownRandom);
    *///?} else if >=1.19 {
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        if (own != null) return own.getBaseHeight(x, z, type, level, ownRandom);
    //?} else if >=1.17 {
    /*public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level) {
        if (own != null) return own.getBaseHeight(x, z, type, level);
    *///?} else {
    /*public int getBaseHeight(int x, int z, Heightmap.Types type) {
        if (own != null) return own.getBaseHeight(x, z, type);
    *///?}
        return dimension.baseHeight(x, z, type == Heightmap.Types.OCEAN_FLOOR_WG || type == Heightmap.Types.OCEAN_FLOOR);
    }

    // ponytail: fills the whole chunk for one column; cache filled chunks if structure placement makes this hot.
    // Before 1.16 structures asked the height alone.
    //? if >=1.16 {
    @Override
    //? if >=1.19 {
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        if (own != null) return own.getBaseColumn(x, z, level, ownRandom);
    //?} else if >=1.17 {
    /*public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level) {
        if (own != null) return own.getBaseColumn(x, z, level);
    *///?} else {
    /*public net.minecraft.world.level.BlockGetter getBaseColumn(int x, int z) {
        if (own != null) return own.getBaseColumn(x, z);
    *///?}
        //? if >=1.17 {
        int minY = level.getMinY(), height = level.getHeight();
        //?} else {
        /*// Before 1.17 every world was 256 blocks high from 0.
        int minY = 0, height = 256;
        *///?}
        BlockState[] column = new BlockState[height];
        Arrays.fill(column, Blocks.AIR.defaultBlockState());
        int localX = x & 15, localZ = z & 15;
        dimension.fill(x >> 4, z >> 4, (cx, y, cz, state) -> {
            if (cx == localX && cz == localZ) column[y - minY] = state(state);
        });
        //? if >=26.4 {
        /*// 26.4 keeps a solid marker for what the ocean floor heightmap counts and the state of anything else.
        NoiseColumn noise = new NoiseColumn(minY, height);
        for (int i = 0; i < height; i++) {
            if (column[i].isAir()) continue;
            if (Heightmap.Types.OCEAN_FLOOR_WG.isOpaque().test(column[i])) noise.setSolid(minY + i);
            else noise.setFluid(minY + i, column[i]);
        }
        return noise;
        *///?} else if >=1.17 {
        return new NoiseColumn(minY, column);
        //?} else {
        /*return new NoiseColumn(column);
        *///?}
    }
    //?}

    //? if <26.3 {
    //? if >=1.21.2 {
    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk) {
        if (own != null) own.applyCarvers(region, seed, ownRandom, biomes, structures, chunk);
    }
    //?} else if >=1.19 {
    /*@Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk,
                             net.minecraft.world.level.levelgen.GenerationStep.Carving step) {
        if (own != null) own.applyCarvers(region, seed, ownRandom, biomes, structures, chunk, step);
    }
    *///?} else if >=1.18 {
    /*@Override
    public void applyCarvers(WorldGenRegion region, long seed, BiomeManager biomes, StructureManager structures, ChunkAccess chunk,
                             net.minecraft.world.level.levelgen.GenerationStep.Carving step) {
        if (own != null) own.applyCarvers(region, seed, biomes, structures, chunk, step);
    }
    *///?} else if >=1.16 {
    /*@Override
    public void applyCarvers(long seed, BiomeManager biomes, ChunkAccess chunk, net.minecraft.world.level.levelgen.GenerationStep.Carving step) {
        if (own != null) own.applyCarvers(seed, biomes, chunk, step);
    }
    *///?} else if >=1.15 {
    /*@Override
    public void applyCarvers(BiomeManager biomes, ChunkAccess chunk, net.minecraft.world.level.levelgen.GenerationStep.Carving step) {
        if (own != null) own.applyCarvers(biomes, chunk, step);
    }
    *///?} else {
    /*@Override
    public void applyCarvers(ChunkAccess chunk, net.minecraft.world.level.levelgen.GenerationStep.Carving step) {
        if (own != null) own.applyCarvers(chunk, step);
    }
    *///?}

    @Override
    //? if >=1.19 {
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {
        if (own != null) own.buildSurface(region, structures, ownRandom, chunk);
    //?} else if >=1.18 {
    /*public void buildSurface(WorldGenRegion region, StructureManager structures, ChunkAccess chunk) {
        if (own != null) own.buildSurface(region, structures, chunk);
    *///?} else if >=1.15 {
    /*public void buildSurfaceAndBedrock(WorldGenRegion region, ChunkAccess chunk) {
        if (own != null) own.buildSurfaceAndBedrock(region, chunk);
    *///?} else {
    /*public void buildSurfaceAndBedrock(ChunkAccess chunk) {
        if (own != null) own.buildSurfaceAndBedrock(chunk);
    *///?}
    }
    //?}

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {}

    //? if <1.16 {
    /*// Before 1.16 a generator also named the height to spawn at, the overworld's just above the sea.
    @Override
    public int getSpawnHeight() { return own != null ? own.getSpawnHeight() : getSeaLevel() + 1; }
    *///?}

    @Override
    public int getGenDepth() { return own != null ? own.getGenDepth() : dimension.genDepth(); }

    @Override
    public int getSeaLevel() { return own != null ? own.getSeaLevel() : dimension.seaLevel(); }

    //? if >=1.17 {
    @Override
    public int getMinY() { return 0; }
    //?}

    // Before 1.18 the debug screen asked nothing of the generator.
    //? if >=1.18 {
    @Override
    //? if >=26.4 {
    /*public void addDebugScreenInfo(java.util.function.BiConsumer<String, String> facts, RandomState random, BlockPos pos,
                                   net.minecraft.world.level.levelgen.densityfunction.SamplerContext context) {
        facts.accept("Snapshot dimension", String.valueOf(dimension.id()));
    }
    *///?} else {
    //? if >=26.3 {
    /*public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos, net.minecraft.world.level.levelgen.densityfunction.SamplerContext context) {
    *///?} else if >=1.19 {
    public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) {
    //?} else {
    /*public void addDebugScreenInfo(List<String> lines, BlockPos pos) {
    *///?}
        lines.add("Snapshot dimension " + dimension.id());
    }
    //?}
    //?}
}
