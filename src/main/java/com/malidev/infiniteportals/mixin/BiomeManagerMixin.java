package com.malidev.infiniteportals.mixin;

//? if >=1.16 && <26.4 {
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.Special;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The snapshot gave each world one of three rules for the biome at a block: the game's blend of the nearest grid
 * cells, that blend taken at height 0 for every height, or the grid cell's own biome. From 1.16 the game always blends,
 * so the levels of the snapshot's worlds get their own rule back here. 26.4 zooms while generating: see
 * GeneratedChunkGenerator.
 */
@Mixin(BiomeManager.class)
abstract class BiomeManagerMixin {
    //? if >=26.3 {
    /*@Shadow @Final private net.minecraft.world.level.biome.BiomeResolver noiseBiomeSource;
    *///?} else
    @Shadow @Final private BiomeManager.NoiseBiomeSource noiseBiomeSource;
    /** Found on first use, once the level that made this manager knows its dimension. */
    @Unique private Special.Zoomer infiniteportals$zoomer;

    @Unique
    private Special.Zoomer infiniteportals$zoomer() {
        if (infiniteportals$zoomer == null) {
            Object source = noiseBiomeSource;
            Level level = source instanceof Level ? (Level) source : source instanceof WorldGenRegion ? ((WorldGenRegion) source).getLevel() : null;
            InfiniteDimension dimension = level != null ? GeneratedLevels.spec(level) : null;
            infiniteportals$zoomer = dimension != null ? dimension.zoomer() : Special.Zoomer.FUZZY;
        }
        return infiniteportals$zoomer;
    }

    // The return type is Biome before 1.18.2, a holder of one after; the callback does not need to know.
    //? if >=26.3 {
    /*@Inject(method = "getBiome(III)Lnet/minecraft/core/Holder;", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$rule(int x, int y, int z, CallbackInfoReturnable<Object> cir) {
    *///?} else {
    @Inject(method = "getBiome", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$rule(BlockPos pos, CallbackInfoReturnable<Object> cir) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
    //?}
        Special.Zoomer zoomer = infiniteportals$zoomer();
        if (zoomer == Special.Zoomer.NEAREST) cir.setReturnValue(noiseBiomeSource.getNoiseBiome(x >> 2, y >> 2, z >> 2));
        else if (zoomer == Special.Zoomer.COLUMN && y != 0) cir.setReturnValue(((BiomeManager) (Object) this).getBiome(new BlockPos(x, 0, z)));
    }
}
//?}
