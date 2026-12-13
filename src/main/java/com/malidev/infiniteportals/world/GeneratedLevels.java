package com.malidev.infiniteportals.world;

//? if >=1.16 {
import com.google.common.collect.ImmutableList;
import com.malidev.infiniteportals.Content;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.Portals;
//? if >=1.21 {
import com.malidev.infiniteportals.mixin.NetherPortalBlockInvoker;
//?}
import java.util.Map;
import java.util.concurrent.Executor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
//? if <1.21.9 {
import net.minecraft.server.level.progress.ChunkProgressListener;
//?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
//? if >=1.21.5 {
/*import net.minecraft.world.level.TicketStorage;
*///?} else {
import net.minecraft.world.level.ForcedChunksSavedData;
//?}
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
//? if >=1.21 {
import net.minecraft.world.level.block.Portal;
//?}
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
//? if >=1.21 {
import net.minecraft.world.level.portal.TeleportTransition;
//?}
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;

/** The levels of generated dimensions: their names, how they are made, and how portals reach them. */
public final class GeneratedLevels {
    //? if <1.21.9 {
    private static final ChunkProgressListener NO_PROGRESS = new ChunkProgressListener() {
        @Override public void updateSpawnPos(ChunkPos pos) {}
        @Override public void onStatusChange(ChunkPos pos, ChunkStatus status) {}
        //? if >=1.17 {
        @Override public void start() {}
        //?}
        @Override public void stop() {}
    };
    //?}

    private GeneratedLevels() {}

    public static ResourceKey<Level> key(int id) {
        return ResourceKey.create(Registries.DIMENSION, Content.id(Portals.NAMESPACE, Integer.toString(id)));
    }

    /** The snapshot's number of a level (see {@link Portals}), or -1 for a level the snapshot did not have. */
    public static int id(ResourceKey<Level> key) {
        if (key == Level.NETHER) return Portals.NETHER;
        if (key == Level.OVERWORLD) return Portals.OVERWORLD;
        if (key == Level.END) return Portals.END;
        //? if >=1.21.11 {
        /*return Portals.parse(key.identifier().getNamespace(), key.identifier().getPath());
        *///?} else {
        return Portals.parse(key.location().getNamespace(), key.location().getPath());
        //?}
    }

    public static boolean isGenerated(Level level) {
        int id = id(level.dimension());
        return id >= 0 && Portals.isGenerated(id);
    }

    private static final Map<Integer, InfiniteDimension> SPECS = new java.util.concurrent.ConcurrentHashMap<Integer, InfiniteDimension>();

    /**
     * How a level of the snapshot behaves and looks, or null for any other level. Both sides ask for it often; nothing
     * it answers depends on the world seed, so one per number serves every world.
     */
    public static InfiniteDimension spec(Level level) {
        if (!isGenerated(level)) return null;
        int id = id(level.dimension());
        InfiniteDimension spec = SPECS.get(id);
        if (spec == null) SPECS.put(id, spec = InfiniteDimension.of(id));
        return spec;
    }

    /** The level a snapshot dimension number stands for, made first if it is a generated one. */
    public static ServerLevel level(MinecraftServer server, int id) {
        return server.getLevel(id == Portals.NETHER ? Level.NETHER : id == Portals.OVERWORLD ? Level.OVERWORLD : id == Portals.END ? Level.END : key(id));
    }

    /**
     * Makes the level of a generated dimension. The snapshot made one whenever a dimension was asked for; so does
     * this port, from MinecraftServerMixin, which also keeps the level in the server's list.
     */
    public static ServerLevel create(MinecraftServer server, Executor executor, LevelStorageSource.LevelStorageAccess storage,
                                     Map<ResourceKey<Level>, ServerLevel> levels, ResourceKey<Level> key, int id) {
        ServerLevel overworld = server.overworld();
        ChunkGenerator own = overworld.getChunkSource().getGenerator();
        InfiniteDimension.WorldType known = worldType(own, overworld.getSeed()), type = known != null ? known : InfiniteDimension.WorldType.NORMAL;
        //? if >=26.1 {
        /*boolean structures = server.getWorldGenSettings().options().generateStructures();
        *///?} else if >=1.19.3 {
        boolean structures = server.getWorldData().worldGenOptions().generateStructures();
        //?} else if >=1.19 {
        /*boolean structures = server.getWorldData().worldGenSettings().generateStructures();
        *///?} else {
        /*boolean structures = server.getWorldData().worldGenSettings().generateFeatures();
        *///?}
        long seed = overworld.getSeed();
        InfiniteDimension dimension = InfiniteDimension.of(id, seed, type, structures);
        //? if >=1.19.3 {
        ChunkGenerator generator = known == null && dimension.usesWorldGenerator()
            ? new GeneratedChunkGenerator(own.getBiomeSource(), dimension, seed, type, structures, own, overworld.getChunkSource().randomState())
            : new GeneratedChunkGenerator(new GeneratedBiomeSource(server.registryAccess().lookupOrThrow(Registries.BIOME), dimension, seed, type, structures),
                dimension, seed, type, structures, null, null);
        //?} else if >=1.18 {
        /*net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.StructureSet> sets = server.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        ChunkGenerator generator = known == null && dimension.usesWorldGenerator()
            //? if >=1.19 {
            ? new GeneratedChunkGenerator(sets, own.getBiomeSource(), dimension, seed, type, structures, own, overworld.getChunkSource().randomState())
            //?} else {
            // Before 1.19 the world's generator has no random state of its own.
            ? new GeneratedChunkGenerator(sets, own.getBiomeSource(), dimension, seed, type, structures, own, null)
            //?}
            : new GeneratedChunkGenerator(sets, new GeneratedBiomeSource(server.registryAccess().registryOrThrow(Registries.BIOME), dimension, seed, type, structures),
                dimension, seed, type, structures, null, null);
        *///?} else {
        /*ChunkGenerator generator = known == null && dimension.usesWorldGenerator()
            ? new GeneratedChunkGenerator(own.getBiomeSource(), dimension, seed, type, structures, own, null)
            : new GeneratedChunkGenerator(new GeneratedBiomeSource(server.registryAccess().registryOrThrow(Registries.BIOME), dimension, seed, type, structures),
                dimension, seed, type, structures, null, null);
        *///?}
        //? if >=1.18 {
        LevelStem stem = new LevelStem(type(server, dimension), generator);
        //?} else {
        /*// Before 1.18 a level stem names its type through a supplier.
        DimensionType dimensionType = type(server, dimension);
        LevelStem stem = new LevelStem(() -> dimensionType, generator);
        *///?}
        //? if >=26.4 {
        /*// 26.4 takes the debug flag and the biome zoom seed out of the level.
        ServerLevel level = new ServerLevel(server, executor, storage, new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()),
            key, stem, ImmutableList.of(), false);
        *///?} else if >=26.1 {
        /*// The random sequences belong to the server from 26.1.
        ServerLevel level = new ServerLevel(server, executor, storage, new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()),
            key, stem, false, BiomeManager.obfuscateSeed(overworld.getSeed()), ImmutableList.of(), false);
        *///?} else if >=1.21.9 {
        /*// Every dimension has a world border of its own from 1.21.9; a new level starts with the default one.
        ServerLevel level = new ServerLevel(server, executor, storage, new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()),
            key, stem, false, BiomeManager.obfuscateSeed(overworld.getSeed()), ImmutableList.of(), false, overworld.getRandomSequences());
        *///?} else {
        //? if >=1.20 {
        ServerLevel level = new ServerLevel(server, executor, storage, new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()),
            key, stem, NO_PROGRESS, false, BiomeManager.obfuscateSeed(overworld.getSeed()), ImmutableList.of(), false, overworld.getRandomSequences());
        //?} else if >=1.19 {
        /*// Random sequences came with 1.20.
        ServerLevel level = new ServerLevel(server, executor, storage, new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()),
            key, stem, NO_PROGRESS, false, BiomeManager.obfuscateSeed(overworld.getSeed()), ImmutableList.of(), false);
        *///?} else {
        /*// Before 1.19 a level takes the dimension type and the generator apart.
        ServerLevel level = new ServerLevel(server, executor, storage, new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()),
            key, stem.typeHolder(), NO_PROGRESS, stem.generator(), false, BiomeManager.obfuscateSeed(overworld.getSeed()), ImmutableList.of(), false);
        *///?}
        overworld.getWorldBorder().addListener(new BorderChangeListener.DelegateBorderChangeListener(level.getWorldBorder()));
        //?}
        levels.put(key, level);
        // Forge and NeoForge tick a cached array of the levels and tell mods about each level that loads. NeoForge
        // ticks the level map itself from 26.3.
        //? if neoforge && >=26.3 {
        /*net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.LevelEvent.Load(level));
        *///?} else if neoforge {
        /*server.markWorldsDirty();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.LevelEvent.Load(level));
        *///?} else if forge && >=1.21.6 {
        /*server.markWorldsDirty();
        net.minecraftforge.event.level.LevelEvent.Load.BUS.post(new net.minecraftforge.event.level.LevelEvent.Load(level));
        *///?} else if forge && >=1.19 {
        /*server.markWorldsDirty();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.level.LevelEvent.Load(level));
        *///?} else if forge {
        /*server.markWorldsDirty();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.world.WorldEvent.Load(level));
        *///?}
        // The server forces saved force-loaded chunks of the levels it starts with; this level starts later.
        //? if >=1.21.5 {
        /*TicketStorage tickets = level.getDataStorage().get(TicketStorage.TYPE);
        if (tickets != null) tickets.activateAllDeactivatedTickets();
        *///?} else {
        //? if >=1.20.2 {
        ForcedChunksSavedData forced = level.getDataStorage().get(ForcedChunksSavedData.factory(), "chunks");
        //?} else {
        /*// Before 1.17 the storage made the data itself.
        //? if >=1.17 {
        ForcedChunksSavedData forced = level.getDataStorage().get(ForcedChunksSavedData::load, "chunks");
        //?} else {
        ForcedChunksSavedData forced = level.getDataStorage().get(ForcedChunksSavedData::new, "chunks");
        //?}
        *///?}
        if (forced != null) for (long chunk : forced.getChunks()) level.getChunkSource().updateChunkForced(new ChunkPos(chunk), true);
        //?}
        return level;
    }

    /** The world type core knows the overworld's generator as, or null for any other: flat, debug, single biome or custom. */
    private static InfiniteDimension.WorldType worldType(ChunkGenerator generator, long seed) {
        //? if <1.18 {
        /*// Before 1.18 the overworld's biomes came from layers, which also made large biomes and the 1.1 world.
        if (!(generator instanceof NoiseBasedChunkGenerator) || !(generator.getBiomeSource() instanceof com.malidev.infiniteportals.mixin.OverworldBiomeSourceAccessor)) return null;
        com.malidev.infiniteportals.mixin.OverworldBiomeSourceAccessor layers = (com.malidev.infiniteportals.mixin.OverworldBiomeSourceAccessor) generator.getBiomeSource();
        NoiseBasedChunkGenerator noise = (NoiseBasedChunkGenerator) generator;
        if (layers.infiniteportals$legacy()) return null;
        if (noise.stable(seed, NoiseGeneratorSettings.AMPLIFIED)) return InfiniteDimension.WorldType.AMPLIFIED;
        if (!noise.stable(seed, NoiseGeneratorSettings.OVERWORLD)) return null;
        return layers.infiniteportals$largeBiomes() ? InfiniteDimension.WorldType.LARGE_BIOMES : InfiniteDimension.WorldType.NORMAL;
        *///?} else {
        if (!(generator instanceof NoiseBasedChunkGenerator) || !(generator.getBiomeSource() instanceof MultiNoiseBiomeSource)) return null;
        //? if >=1.19 {
        java.util.function.Predicate<ResourceKey<NoiseGeneratorSettings>> settings = ((NoiseBasedChunkGenerator) generator).generatorSettings()::is;
        //?} else {
        /*// Before 1.19 the generator only tells its settings together with its seed.
        java.util.function.Predicate<ResourceKey<NoiseGeneratorSettings>> settings = key -> ((NoiseBasedChunkGenerator) generator).stable(seed, key);
        *///?}
        if (settings.test(NoiseGeneratorSettings.OVERWORLD)) return InfiniteDimension.WorldType.NORMAL;
        if (settings.test(NoiseGeneratorSettings.LARGE_BIOMES)) return InfiniteDimension.WorldType.LARGE_BIOMES;
        if (settings.test(NoiseGeneratorSettings.AMPLIFIED)) return InfiniteDimension.WorldType.AMPLIFIED;
        return null;
        //?}
    }

    /**
     * One dimension type per combination of the snapshot's flags; the build writes them as data files. Whatever else
     * differs between dimensions is applied while playing. A bed works only where the snapshot let a player respawn.
     */
    private static Holder<DimensionType> type(MinecraftServer server, InfiniteDimension dimension) {
        int flags = (dimension.hasSkyLight() ? 1 : 0) | (dimension.hasCeiling() ? 2 : 0) | (dimension.isUltraWarm() ? 4 : 0) | (dimension.isNatural() ? 8 : 0)
            | (dimension.mayRespawn() ? 16 : 0);
        ResourceLocation name = Content.id("generated_" + flags);
        //? if >=1.19.3 {
        return server.registryAccess().lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(ResourceKey.create(Registries.DIMENSION_TYPE, name));
        //?} else {
        /*return server.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(ResourceKey.create(Registries.DIMENSION_TYPE, name));
        *///?}
    }

    /**
     * Where a portal in {@code from} sends an entity: {@code portal} is the number a neither portal stores, or
     * {@link Portals#OVERWORLD} for a nether portal inside a generated dimension. As in the snapshot, the exit is the
     * nearest portal within 128 blocks or a new one, and x and z only change between the overworld and the nether.
     */
    //? if >=1.21 {
    public static TeleportTransition destination(ServerLevel from, Entity entity, BlockPos pos, int portal) {
        int fromId = id(from.dimension()), to = Portals.target(fromId, portal);
        if (to < 0) return null;
        if (to == Portals.END) return ((Portal) Blocks.END_PORTAL).getPortalDestination(from, entity, pos);
        ServerLevel target = level(from.getServer(), to);
        if (target == null) return null;
        double scale = Portals.scale(fromId, to);
        WorldBorder border = target.getWorldBorder();
        BlockPos exit = border.clampToBounds(entity.getX() * scale, entity.getY(), entity.getZ() * scale);
        return ((NetherPortalBlockInvoker) Blocks.NETHER_PORTAL).infiniteportals$getExitPortal(target, entity, pos, exit, false, border);
    }
    //?} else {
    /*// Before 1.21 the entity finds its way: the level here, the exit in EntityMixin.
    public static ServerLevel target(ServerLevel from, int portal) {
        int to = Portals.target(id(from.dimension()), portal);
        return to < 0 ? null : level(from.getServer(), to);
    }
    *///?}
}
//?} else {
/*import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.Portals;
import com.malidev.infiniteportals.core.Special;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.DerivedServerLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ForcedChunksSavedData;
import net.minecraft.world.level.Level;
//? if >=1.15 {
import net.minecraft.world.level.biome.BiomeZoomer;
import net.minecraft.world.level.biome.FuzzyOffsetBiomeZoomer;
import net.minecraft.world.level.biome.FuzzyOffsetConstantColumnBiomeZoomer;
//?}
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;

/^*
 * The generated dimensions before 1.16, when a dimension was its type. As in the snapshot, the game makes the type of a
 * generated dimension the first time it meets its number (see DimensionTypeMixin), and its level the first time it is
 * asked for (see MinecraftServerMixin); the type makes the dimension of each level, see SnapshotDimension.
 ^/
public final class GeneratedLevels {
    private static final Map<Integer, Type> TYPES = new ConcurrentHashMap<Integer, Type>();
    private static final Map<Integer, InfiniteDimension> SPECS = new ConcurrentHashMap<Integer, InfiniteDimension>();
    private static final ChunkProgressListener NO_PROGRESS = new ChunkProgressListener() {
        @Override public void updateSpawnPos(ChunkPos pos) {}
        @Override public void onStatusChange(ChunkPos pos, ChunkStatus status) {}
        @Override public void stop() {}
    };
    //? if >=1.15 {
    /^* What the snapshot's third zoomer did: the biome of the grid cell, unblended. ^/
    private static final BiomeZoomer NEAREST = (seed, x, y, z, biomes) -> biomes.getNoiseBiome(x >> 2, y >> 2, z >> 2);
    //?}

    private GeneratedLevels() {}

    /^* The type of a generated dimension, named and numbered as in the snapshot. ^/
    public static final class Type extends DimensionType {
        public final int id;

        Type(int id, InfiniteDimension spec) {
            //? if >=1.15 {
            super(id, "_" + id, "DIM" + id, (level, type) -> new SnapshotDimension(level, type, id), spec.hasSkyLight(), zoomer(spec.zoomer()));
            //?} else {
            // Before 1.15 a type had no biome zoom: a column of blocks had one biome, see GeneratedBiomeSource.
            super(id, "_" + id, "DIM" + id, (level, type) -> new SnapshotDimension(level, type, id), spec.hasSkyLight());
            //?}
            this.id = id;
        }
    }

    //? if >=1.15 {
    private static BiomeZoomer zoomer(Special.Zoomer zoomer) {
        switch (zoomer) {
            case FUZZY: return FuzzyOffsetBiomeZoomer.INSTANCE;
            case COLUMN: return FuzzyOffsetConstantColumnBiomeZoomer.INSTANCE;
            default: return NEAREST;
        }
    }
    //?}

    /^* The type of a generated dimension's number. ^/
    public static DimensionType key(int id) {
        Type type = TYPES.get(id);
        if (type == null) {
            synchronized (TYPES) {
                type = TYPES.get(id);
                if (type == null) TYPES.put(id, type = new Type(id, InfiniteDimension.of(id)));
            }
        }
        return type;
    }

    /^* The snapshot's number of a dimension (see {@link Portals}), or -1 for one the snapshot did not have. ^/
    public static int id(DimensionType type) {
        if (type == DimensionType.NETHER) return Portals.NETHER;
        if (type == DimensionType.OVERWORLD) return Portals.OVERWORLD;
        if (type == DimensionType.THE_END) return Portals.END;
        return type instanceof Type ? ((Type) type).id : -1;
    }

    public static boolean isGenerated(Level level) {
        return level.getDimension().getType() instanceof Type;
    }

    /^* How a level of the snapshot behaves and looks, or null for any other level; see the other branch. ^/
    public static InfiniteDimension spec(Level level) {
        if (!isGenerated(level)) return null;
        return spec(id(level.getDimension().getType()));
    }

    static InfiniteDimension spec(int id) {
        InfiniteDimension spec = SPECS.get(id);
        if (spec == null) SPECS.put(id, spec = InfiniteDimension.of(id));
        return spec;
    }

    /^* The level a snapshot dimension number stands for, made first if it is a generated one. ^/
    public static ServerLevel level(MinecraftServer server, int id) {
        return server.getLevel(type(id));
    }

    static DimensionType type(int id) {
        return id == Portals.NETHER ? DimensionType.NETHER : id == Portals.OVERWORLD ? DimensionType.OVERWORLD : id == Portals.END ? DimensionType.THE_END : key(id);
    }

    /^* Makes the level of a generated dimension, as the game makes the nether's, keeps it and forces its saved chunks. ^/
    public static ServerLevel create(MinecraftServer server, Executor executor, Map<DimensionType, ServerLevel> levels, DimensionType type) {
        ServerLevel overworld = server.getLevel(DimensionType.OVERWORLD);
        ServerLevel level = new DerivedServerLevel(overworld, server, executor, overworld.getLevelStorage(), type, server.getProfiler(), NO_PROGRESS);
        levels.put(type, level);
        ForcedChunksSavedData forced = level.getDataStorage().get(ForcedChunksSavedData::new, "chunks");
        if (forced != null) for (long chunk : forced.getChunks()) level.getChunkSource().updateChunkForced(new ChunkPos(chunk), true);
        return level;
    }

    /^* The dimension a portal in {@code from} leads to, see the other branch; null for none. ^/
    public static DimensionType target(ServerLevel from, int portal) {
        int to = Portals.target(id(from.getDimension().getType()), portal);
        return to < 0 ? null : type(to);
    }
}
*///?}
