package com.malidev.infiniteportals.mixin.client;

import com.malidev.infiniteportals.core.gen.terrain.BiomeProperties;
import com.malidev.infiniteportals.world.GeneratedBiomes;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The colors of a biome the snapshot generated: the fog, water and water fog colors it drew, the sky its temperature
 * gives, and grass and leaves from its temperature and downfall, as the snapshot's Biome had them.
 */
@Mixin(Biome.class)
abstract class BiomeColorsMixin {
    //? if >=1.15 {
    @Inject(method = "getGrassColor(DD)I", at = @At("HEAD"), cancellable = true)
    //?} else
    /*@Inject(method = "getGrassColor(Lnet/minecraft/core/BlockPos;)I", at = @At("HEAD"), cancellable = true)*/
    private void infiniteportals$grass(CallbackInfoReturnable<Integer> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(GrassColor.get(clamp(biome.temperature), clamp(biome.downfall)));
    }

    //? if >=1.15 {
    @Inject(method = "getFoliageColor()I", at = @At("HEAD"), cancellable = true)
    //?} else
    /*@Inject(method = "getFoliageColor(Lnet/minecraft/core/BlockPos;)I", at = @At("HEAD"), cancellable = true)*/
    private void infiniteportals$foliage(CallbackInfoReturnable<Integer> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(FoliageColor.get(clamp(biome.temperature), clamp(biome.downfall)));
    }

    @Inject(method = "getWaterColor", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$water(CallbackInfoReturnable<Integer> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(GeneratedBiomes.rgb(biome.waterColor));
    }

    // From 1.21.11 the sky, fog and water fog colors are environment attributes: see BiomeMixin.
    //? if <1.21.11 {
    //? if >=1.15 {
    @Inject(method = "getSkyColor()I", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$sky(CallbackInfoReturnable<Integer> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(biome.skyColor());
    }
    //?}

    //? if >=1.16 {
    @Inject(method = "getFogColor", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$fog(CallbackInfoReturnable<Integer> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(GeneratedBiomes.rgb(biome.fogColor));
    }
    //?}

    @Inject(method = "getWaterFogColor", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$waterFog(CallbackInfoReturnable<Integer> cir) {
        BiomeProperties biome = GeneratedBiomes.properties(this);
        if (biome != null) cir.setReturnValue(GeneratedBiomes.rgb(biome.waterFogColor));
    }
    //?}

    private static double clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
