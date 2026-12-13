package com.malidev.infiniteportals.mixin;

import com.malidev.infiniteportals.core.gen.terrain.BiomeProperties;
import com.malidev.infiniteportals.world.GeneratedBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.21.11 {
/*import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;
*///?}

/**
 * The biomes the snapshot generated take their climate and mobs from the world's own biome: the temperature, which
 * decides snow and ice, the downfall, whether it rains at all, and what spawns (see GeneratedBiomes). Their colors: see
 * client.BiomeColorsMixin.
 */
@Mixin(Biome.class)
abstract class BiomeMixin implements GeneratedBiomes.Slot {
    @Unique private int infiniteportals$slot = -1;

    @Override
    public int infiniteportals$slot() {
        return infiniteportals$slot;
    }

    @Override
    public void infiniteportals$setSlot(int slot) {
        infiniteportals$slot = slot;
    }

    //? if >=1.21.2 {
    @Inject(method = "getTemperature(Lnet/minecraft/core/BlockPos;I)F", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$temperature(BlockPos pos, int seaLevel, CallbackInfoReturnable<Float> cir) {
    //?} else {
    /*@Inject(method = "getTemperature(Lnet/minecraft/core/BlockPos;)F", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$temperature(BlockPos pos, CallbackInfoReturnable<Float> cir) {
    *///?}
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(biome.temperatureAt(pos.getX(), pos.getY(), pos.getZ()));
    }

    //? if >=1.16 {
    @Inject(method = "getBaseTemperature", at = @At("HEAD"), cancellable = true)
    //?} else
    /*@Inject(method = "getTemperature()F", at = @At("HEAD"), cancellable = true)*/
    private void infiniteportals$baseTemperature(CallbackInfoReturnable<Float> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(biome.temperature);
    }

    // The snapshot's mobs, while the server spawns them as it ticks the level; from 26.3 an attribute, below.
    //? if >=1.16 && <26.3 {
    @Inject(method = "getMobSettings", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$spawns(CallbackInfoReturnable<net.minecraft.world.level.biome.MobSpawnSettings> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(GeneratedBiomes.spawns(biome));
    }
    //?} else if <1.16 {
    /*@Inject(method = "getMobs", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$spawns(net.minecraft.world.entity.MobCategory category, CallbackInfoReturnable<java.util.List<Biome.SpawnerData>> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(GeneratedBiomes.spawns(biome, category));
    }
    *///?}

    //? if >=1.19.4 {
    @Inject(method = "hasPrecipitation", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$precipitation(CallbackInfoReturnable<Boolean> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(biome.precipitation != BiomeProperties.Precipitation.NONE);
    }
    //?} else {
    /*@Inject(method = "getPrecipitation", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$precipitation(CallbackInfoReturnable<Biome.Precipitation> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(Biome.Precipitation.valueOf(biome.precipitation.name()));
    }

    // Later versions read the downfall only for colors: see client.BiomeColorsMixin.
    @Inject(method = "getDownfall", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$downfall(CallbackInfoReturnable<Float> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(biome.downfall);
    }
    *///?}

    //? if >=1.21.11 {
    /*// From 1.21.11 a biome's sky, fog and water fog colors are environment attributes, and from 26.3 its mobs.
    @Unique private static final java.util.Map<BiomeProperties, EnvironmentAttributeMap> infiniteportals$attributes = new java.util.concurrent.ConcurrentHashMap<>();

    @Inject(method = "getAttributes", at = @At("RETURN"), cancellable = true)
    private void infiniteportals$attributes(CallbackInfoReturnable<EnvironmentAttributeMap> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome == null) return;
        EnvironmentAttributeMap plains = cir.getReturnValue();
        cir.setReturnValue(infiniteportals$attributes.computeIfAbsent(biome, b -> {
            EnvironmentAttributeMap.Builder map = EnvironmentAttributeMap.builder().putAll(plains)
                .set(EnvironmentAttributes.SKY_COLOR, infiniteportals$color(b.skyColor(), EnvironmentAttributes.SKY_COLOR.defaultValue()))
                .set(EnvironmentAttributes.FOG_COLOR, infiniteportals$color(GeneratedBiomes.rgb(b.fogColor), EnvironmentAttributes.FOG_COLOR.defaultValue()))
                .set(EnvironmentAttributes.WATER_FOG_COLOR, infiniteportals$color(GeneratedBiomes.rgb(b.waterFogColor), EnvironmentAttributes.WATER_FOG_COLOR.defaultValue()));
            //? if >=26.3 {
            map.set(EnvironmentAttributes.NATURAL_MOB_SPAWNS, GeneratedBiomes.spawns(b));
            //?}
            return map.build();
        }));
    }

    //? if >=26.3 {
    @Unique
    private static org.joml.Vector3fc infiniteportals$color(int rgb, org.joml.Vector3fc unused) {
        return new org.joml.Vector3f((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F);
    }
    //?} else {
    /^// The attribute's own default tells whether its colors carry an alpha.
    @Unique
    private static Integer infiniteportals$color(int rgb, Integer fallback) {
        return fallback & 0xFF000000 | rgb;
    }
    ^///?}
    *///?}
}
