package com.malidev.infiniteportals.world;

//? if >=1.16 {
import com.malidev.infiniteportals.Content;
import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
//? if >=1.18 {
import net.minecraft.resources.RegistryOps;
//?}
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
//? if >=1.18 {
import net.minecraft.world.level.biome.Climate;
//?}

/** Places the biomes of a snapshot dimension the way the snapshot did, with core's port of its biome sources. */
public class GeneratedBiomeSource extends BiomeSource {
    public static final MapCodec<GeneratedBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        //? if >=1.19.3 {
        RegistryOps.retrieveGetter(Registries.BIOME),
        //?} else if >=1.18 {
        /*RegistryOps.retrieveRegistry(Registries.BIOME).forGetter(s -> s.registry),
        *///?} else {
        /*net.minecraft.resources.RegistryLookupCodec.create(Registries.BIOME).forGetter(s -> s.registry),
        *///?}
        Codec.INT.fieldOf("dimension").forGetter(s -> s.dimension.id()),
        Codec.LONG.fieldOf("seed").forGetter(s -> s.seed),
        GeneratedChunkGenerator.WORLD_TYPE.fieldOf("world_type").forGetter(s -> s.type),
        Codec.BOOL.fieldOf("structures").forGetter(s -> s.structures)
    ).apply(i, (registry, id, seed, type, structures) -> new GeneratedBiomeSource(registry, InfiniteDimension.of(id, seed, type, structures), seed, type, structures)));
    private final HolderGetter<Biome> registry;
    private final InfiniteDimension dimension;
    private final long seed;
    private final InfiniteDimension.WorldType type;
    private final boolean structures;
    private final Map<GeneratedDimension.BiomeRef, Holder<Biome>> holders = new ConcurrentHashMap<>();

    GeneratedBiomeSource(HolderGetter<Biome> registry, InfiniteDimension dimension, long seed, InfiniteDimension.WorldType type, boolean structures) {
        //? if <1.19.4 {
        /*// Before 1.19.4 a biome source gets its possible biomes when it is made.
        //? if >=1.18 {
        super(dimension.possibleBiomes().stream().map(biome -> find(registry, dimension, biome)).distinct());
        //?} else {
        super(dimension.possibleBiomes().stream().map(biome -> find(registry, dimension, biome)).distinct().collect(java.util.stream.Collectors.toList()));
        //?}
        *///?}
        this.registry = registry;
        this.dimension = dimension;
        this.seed = seed;
        this.type = type;
        this.structures = structures;
    }

    //? if <1.19 {
    /*// Before 1.19 a biome source is made for one seed; this one already holds the dimension's.
    @Override
    public BiomeSource withSeed(long seed) { return this; }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }
    //?} else {
    /*@Override
    protected com.mojang.serialization.Codec<? extends BiomeSource> codec() {
        return CODEC.codec();
    }
    *///?}

    //? if >=1.19.4 {
    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return dimension.possibleBiomes().stream().map(this::holder).distinct();
    }
    //?}

    //? if >=26.3 {
    /*@Override
    //? if >=26.4 {
    public net.minecraft.world.level.biome.NoiseBiomeResolver createResolver(Climate.Sampler sampler) {
    //?} else {
    /^public net.minecraft.world.level.biome.BiomeResolver createResolver(Climate.Sampler sampler) {
    ^///?}
        return (x, y, z) -> holder(dimension.noiseBiome(x, y, z));
    }
    *///?} else if >=1.18 {
    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return holder(dimension.noiseBiome(x, y, z));
    }
    //?} else {
    /*@Override
    public Biome getNoiseBiome(int x, int y, int z) {
        return holder(dimension.noiseBiome(x, y, z));
    }
    *///?}

    private Holder<Biome> holder(GeneratedDimension.BiomeRef biome) {
        return holders.computeIfAbsent(biome, b -> find(registry, dimension, b));
    }

    // A biome the snapshot generated takes its slot (see GeneratedBiomes); the slot's biome learns which it is.
    private static Holder<Biome> find(HolderGetter<Biome> registry, InfiniteDimension dimension, GeneratedDimension.BiomeRef biome) {
        int slot = GeneratedBiomes.slot(dimension, biome);
        if (slot >= 0) {
            ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, GeneratedBiomes.id(slot));
            //? if >=1.19.3 {
            Holder<Biome> found = registry.getOrThrow(key);
            //?} else
            /*Holder<Biome> found = registry.getHolderOrThrow(key);*/
            //? if >=1.18 {
            GeneratedBiomes.tag(found.value(), slot);
            //?} else
            /*GeneratedBiomes.tag(found, slot);*/
            return found;
        }
        //? if >=1.19.3 {
        if (biome.name != null) {
            Optional<Holder.Reference<Biome>> found = registry.get(ResourceKey.create(Registries.BIOME, Content.parse(modern(biome.name))));
            if (found.isPresent()) return found.get();
        }
        return registry.getOrThrow(Biomes.PLAINS);
        //?} else {
        /*if (biome.name != null) {
            //? if >=1.17 {
            Optional<Holder<Biome>> found = registry.getHolder(ResourceKey.create(Registries.BIOME, Content.parse(modern(biome.name))));
            //?} else {
            // Before 1.17 the lookup by key was the client's alone.
            Optional<Holder<Biome>> found = registry.getOptional(Content.parse(modern(biome.name)));
            //?}
            if (found.isPresent()) return found.get();
        }
        return registry.getHolderOrThrow(Biomes.PLAINS);
        *///?}
    }

    /** Biomes renamed or merged since the snapshot, the way the game upgrades old worlds. */
    private static String modern(String name) {
        Dynamic<Tag> old = new Dynamic<>(NbtOps.INSTANCE, StringTag.valueOf(name));
        return DataFixers.getDataFixer().update(References.BIOME, old, GeneratedChunkGenerator.SNAPSHOT_DATA_VERSION,
            GeneratedChunkGenerator.dataVersion()).asString(name);
    }
}
//?} else {
/*import com.malidev.infiniteportals.Content;
import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.InfiniteDimension;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
//? if <1.15 {
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.StructureFeature;
//?}
import net.minecraft.core.Registry;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;

/^* Places the biomes of a snapshot dimension the way the snapshot did; before 1.16 a biome source needs no codec. ^/
public class GeneratedBiomeSource extends BiomeSource {
    private final InfiniteDimension dimension;
    private final Map<GeneratedDimension.BiomeRef, Biome> biomes = new ConcurrentHashMap<GeneratedDimension.BiomeRef, Biome>();

    //? if >=1.15 {
    GeneratedBiomeSource(InfiniteDimension dimension) {
        super(dimension.possibleBiomes().stream().map(biome -> find(dimension, biome)).collect(Collectors.toSet()));
        this.dimension = dimension;
    }

    @Override
    public Biome getNoiseBiome(int x, int y, int z) {
        return biomes.computeIfAbsent(dimension.noiseBiome(x, y, z), biome -> find(dimension, biome));
    }
    //?} else {
    // Before 1.15 a column of blocks had one biome and the source answered every question itself. The column takes the
    // snapshot's biome at height 64, through the dimension's own zoom.
    private final Set<Biome> possible;

    GeneratedBiomeSource(InfiniteDimension dimension) {
        this.dimension = dimension;
        possible = dimension.possibleBiomes().stream().map(biome -> find(dimension, biome)).collect(Collectors.toSet());
    }

    @Override
    public Biome getBiome(int x, int z) {
        return biomes.computeIfAbsent(dimension.biome(x, 64, z), biome -> find(dimension, biome));
    }

    @Override
    public Biome[] getBiomeBlock(int x, int z, int width, int depth, boolean cache) {
        Biome[] found = new Biome[width * depth];
        for (int i = 0; i < depth; i++) for (int j = 0; j < width; j++) found[i * width + j] = getBiome(x + j, z + i);
        return found;
    }

    @Override
    public Set<Biome> getBiomesWithin(int x, int z, int radius) {
        Set<Biome> found = new HashSet<Biome>();
        for (int i = (x - radius) >> 2; i <= (x + radius) >> 2; i++) for (int j = (z - radius) >> 2; j <= (z + radius) >> 2; j++) found.add(getBiome(i << 2, j << 2));
        return found;
    }

    /^* The game's way: a random one of the grid cells in range whose biome is allowed. ^/
    @Override
    public BlockPos findBiome(int x, int z, int radius, List<Biome> allowed, Random random) {
        BlockPos found = null;
        int count = 0;
        for (int i = (x - radius) >> 2; i <= (x + radius) >> 2; i++) {
            for (int j = (z - radius) >> 2; j <= (z + radius) >> 2; j++) {
                if (!allowed.contains(getBiome(i << 2, j << 2))) continue;
                if (found == null || random.nextInt(count + 1) == 0) found = new BlockPos(i << 2, 0, j << 2);
                count++;
            }
        }
        return found;
    }

    @Override
    public boolean canGenerateStructure(StructureFeature<?> structure) {
        return supportedStructures.computeIfAbsent(structure, feature -> possible.stream().anyMatch(biome -> biome.isValidStart(feature)));
    }

    @Override
    public Set<BlockState> getSurfaceBlocks() {
        if (surfaceBlocks.isEmpty()) for (Biome biome : possible) surfaceBlocks.add(biome.getSurfaceBuilderConfig().getTopMaterial());
        return surfaceBlocks;
    }
    //?}

    /^* A biome the snapshot generated takes its slot: see GeneratedBiomes. ^/
    private static Biome find(InfiniteDimension dimension, GeneratedDimension.BiomeRef biome) {
        int slot = GeneratedBiomes.slot(dimension, biome);
        Biome found = slot >= 0 ? Registry.BIOME.get(GeneratedBiomes.id(slot)) : biome.name != null ? Registry.BIOME.get(Content.parse(older(biome.name))) : null;
        return found != null ? found : Biomes.PLAINS;
    }

    /^* The snapshot's nether biomes were all the one nether biome before 1.16. ^/
    private static String older(String name) {
        switch (name) {
            case "minecraft:nether_wastes": case "minecraft:soul_sand_valley": case "minecraft:crimson_forest": case "minecraft:warped_forest":
                return "minecraft:nether";
            default: return name;
        }
    }
}
*///?}
