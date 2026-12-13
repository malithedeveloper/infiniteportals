package com.malidev.infiniteportals.core.gen.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.malidev.infiniteportals.core.GeneratedDimension;
import org.junit.jupiter.api.Test;

class BiomePropertiesTest {
    /** The game stores the sky color the same formula gave its biomes: plains, at 0.8, has 7907327. */
    @Test void skyColor() {
        assertEquals(7907327, BiomeProperties.of(GeneratedDimension.BiomeRef.vanilla("minecraft:plains")).skyColor());
        assertEquals(8364543, BiomeProperties.of(GeneratedDimension.BiomeRef.vanilla("minecraft:snowy_tundra")).skyColor());
    }

    /** What the snapshot gave (tools/snapshot/OracleTerrain.java, command biome), listed there by mob category. */
    @Test void spawns() {
        BiomeProperties biome = BiomeProperties.of(GeneratedDimension.BiomeRef.byId(987654321));
        assertEquals(0.029139876F, biome.temperature);
        java.util.List<String> spawns = new java.util.ArrayList<>(biome.spawns);
        java.util.Collections.sort(spawns);
        assertEquals(java.util.Arrays.asList("minecraft:area_effect_cloud 5 3 6", "minecraft:bat 17 1 3", "minecraft:bee 9 0 1",
            "minecraft:creeper 10 1 2", "minecraft:elder_guardian 2 0 0", "minecraft:enderman 16 3 5", "minecraft:eye_of_ender 5 0 0",
            "minecraft:ghast 18 0 3", "minecraft:husk 11 3 4", "minecraft:iron_golem 17 0 2", "minecraft:item 5 1 2", "minecraft:llama 1 2 5",
            "minecraft:magma_cube 13 3 4", "minecraft:phantom 2 0 0", "minecraft:pufferfish 3 2 5", "minecraft:silverfish 1 3 5",
            "minecraft:skeleton 16 1 2", "minecraft:snowball 3 1 2", "minecraft:squid 3 0 3", "minecraft:stray 13 2 5",
            "minecraft:strider 3 1 2", "minecraft:vex 6 3 4", "minecraft:vindicator 19 2 3", "minecraft:zombie_horse 10 0 2"), spawns);
    }
}
