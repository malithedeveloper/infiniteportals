package com.malidev.infiniteportals.world;

import com.malidev.infiniteportals.Content;
import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.gen.terrain.BiomeProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * The snapshot made a biome of its own from every number it drew that no biome had. A world has at most 12 of them,
 * so the game gets 12 biomes for them, copies of plains: a world's n-th generated biome is generated_n. What such a
 * biome is like then depends on the world, but the game asks a biome without naming the world. A thread of the game
 * works on one world at a time, so each says which here: the server's while it ticks a level or decorates a chunk,
 * the client's for the level it shows.
 */
public final class GeneratedBiomes {
    public static final int SLOTS = 12;
    private static final ThreadLocal<Integer> WORLD = new ThreadLocal<Integer>();
    private static volatile int clientWorld = -1;
    private static final Map<Integer, List<GeneratedDimension.BiomeRef>> GENERATED = new ConcurrentHashMap<Integer, List<GeneratedDimension.BiomeRef>>();
    private static final Map<GeneratedDimension.BiomeRef, BiomeProperties> PROPERTIES = new ConcurrentHashMap<GeneratedDimension.BiomeRef, BiomeProperties>();
    private static final Map<BiomeProperties, Object> SPAWNS = new ConcurrentHashMap<BiomeProperties, Object>();

    /** Mixed into the game's biomes: the slot of one of the 12, or -1. */
    public interface Slot {
        int infiniteportals$slot();

        void infiniteportals$setSlot(int slot);
    }

    private GeneratedBiomes() {}

    public static ResourceLocation id(int slot) {
        return Content.id("generated_" + slot);
    }

    /** The slot of a biome the snapshot generated, by its place among the dimension's generated biomes; -1 for another. */
    public static int slot(InfiniteDimension dimension, GeneratedDimension.BiomeRef biome) {
        return biome.name != null ? -1 : generated(dimension.id()).indexOf(biome);
    }

    // The list does not depend on the world seed, so a client finds the same one.
    private static List<GeneratedDimension.BiomeRef> generated(int dimension) {
        List<GeneratedDimension.BiomeRef> list = GENERATED.get(dimension);
        if (list == null) {
            list = new ArrayList<GeneratedDimension.BiomeRef>();
            for (GeneratedDimension.BiomeRef biome : InfiniteDimension.of(dimension).possibleBiomes()) if (biome.name == null && !list.contains(biome)) list.add(biome);
            GENERATED.put(dimension, list);
        }
        return list;
    }

    public static void tag(Object biome, int slot) {
        ((Slot) biome).infiniteportals$setSlot(slot);
    }

    /** This thread works on this level from now on, or on none for null; returns the snapshot number of the one before. */
    public static int enter(Level level) {
        return enter(number(level));
    }

    public static int enter(int world) {
        Integer before = WORLD.get();
        WORLD.set(world);
        return before == null ? -1 : before;
    }

    /** The level the client shows. Its chunks are drawn on threads of their own. */
    public static void client(Level level) {
        //? if >=1.16 {
        // The client has copies of the biomes of its own.
        for (int slot = 0; slot < SLOTS; slot++) {
            //? if >=1.21.2 {
            Biome biome = level.registryAccess().lookupOrThrow(Registries.BIOME).getValue(id(slot));
            //?} else
            /*Biome biome = level.registryAccess().registryOrThrow(Registries.BIOME).get(id(slot));*/
            if (biome != null) tag(biome, slot);
        }
        //?}
        clientWorld = number(level);
    }

    private static int number(Level level) {
        InfiniteDimension dimension = level == null ? null : GeneratedLevels.spec(level);
        return dimension == null ? -1 : dimension.id();
    }

    /** The snapshot's biome a slot stands for in the world this thread works on, or null to leave the plains copy as it is. */
    public static BiomeProperties properties(Object biome) {
        int slot = ((Slot) biome).infiniteportals$slot();
        if (slot < 0) return null;
        // ponytail: any thread outside the server's ticks and decoration counts as the client's. A server thread
        // elsewhere that asks in single player gets the shown level's; a thread-local of its own if that ever matters.
        Integer world = WORLD.get();
        if (world == null) world = clientWorld;
        if (world < 0) return null;
        List<GeneratedDimension.BiomeRef> list = generated(world);
        if (slot >= list.size()) return null;
        GeneratedDimension.BiomeRef ref = list.get(slot);
        BiomeProperties properties = PROPERTIES.get(ref);
        if (properties == null) PROPERTIES.put(ref, properties = BiomeProperties.of(ref));
        return properties;
    }

    /** The mobs of a biome the snapshot generated, by category; a type this version lacks is left out. */
    //? if >=1.16 {
    public static net.minecraft.world.level.biome.MobSpawnSettings spawns(BiomeProperties biome) {
        return (net.minecraft.world.level.biome.MobSpawnSettings) SPAWNS.computeIfAbsent(biome, b -> {
            net.minecraft.world.level.biome.MobSpawnSettings.Builder builder = new net.minecraft.world.level.biome.MobSpawnSettings.Builder();
            for (String spawn : b.spawns) {
                String[] p = spawn.split(" ");
                EntityType<?> type = entityType(p[0]);
                if (type == null) continue;
                int weight = Integer.parseInt(p[1]), min = Integer.parseInt(p[2]), max = Integer.parseInt(p[3]);
                //? if >=26.3 {
                /*builder.addSpawn(type, weight, min, max);
                *///?} else if >=1.21.5 {
                /*builder.addSpawn(type.getCategory(), weight, new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(type, min, max));
                *///?} else
                builder.addSpawn(type.getCategory(), new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(type, weight, min, max));
            }
            return builder.build();
        });
    }
    //?} else {
    /*@SuppressWarnings("unchecked")
    public static List<Biome.SpawnerData> spawns(BiomeProperties biome, MobCategory category) {
        Map<MobCategory, List<Biome.SpawnerData>> spawns = (Map<MobCategory, List<Biome.SpawnerData>>) SPAWNS.computeIfAbsent(biome, b -> {
            Map<MobCategory, List<Biome.SpawnerData>> map = new java.util.EnumMap<>(MobCategory.class);
            for (MobCategory c : MobCategory.values()) map.put(c, new ArrayList<>());
            for (String spawn : b.spawns) {
                String[] p = spawn.split(" ");
                // The snapshot's name for the zombie pigman.
                EntityType<?> type = entityType(p[0].equals("minecraft:zombified_piglin") ? "minecraft:zombie_pigman" : p[0]);
                if (type != null) map.get(type.getCategory()).add(new Biome.SpawnerData(type, Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])));
            }
            return map;
        });
        return spawns.get(category);
    }
    *///?}

    private static EntityType<?> entityType(String name) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(Content.parse(name)).orElse(null);
    }

    /** An RGB color the snapshot drew as any int, the way the game reads a biome's colors. */
    public static int rgb(int color) {
        return color & 0xFFFFFF;
    }

    //? if <1.19.3 {
    /*/^* A copy of plains for a slot: from 1.19.3 the build copies this version's plains data instead. ^/
    public static Biome plains(int slot) {
        //? if >=1.16 {
        Biome p = net.minecraft.data.BuiltinRegistries.BIOME.getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
        Biome biome = new Biome.BiomeBuilder().precipitation(p.getPrecipitation())
            //? if <1.19
            .biomeCategory(Biome.BiomeCategory.PLAINS)
            //? if <1.18
            .depth(p.getDepth()).scale(p.getScale())
            .temperature(p.getBaseTemperature()).downfall(p.getDownfall()).specialEffects(p.getSpecialEffects())
            .mobSpawnSettings(p.getMobSettings()).generationSettings(p.getGenerationSettings()).build();
        //?} else {
        /^Biome biome = com.malidev.infiniteportals.mixin.PlainsBiomeInvoker.infiniteportals$create();
        ^///?}
        tag(biome, slot);
        return biome;
    }
    *///?}
}
