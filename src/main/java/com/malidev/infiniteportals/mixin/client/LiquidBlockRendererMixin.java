package com.malidev.infiniteportals.mixin.client;

//? if >=26.1 {
/*import com.malidev.infiniteportals.client.Tints;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/^*
 * Fluids take water's extra tint, lava too. The snapshot multiplied all three channels by the tint's red part; that
 * is kept, since the port follows the snapshot's result.
 ^/
@Mixin(FluidRenderer.class)
abstract class LiquidBlockRendererMixin {
    @ModifyVariable(method = "tesselate", at = @At("STORE"), ordinal = 0)
    private int infiniteportals$tint(int color, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) BlockPos pos) {
        float[] tint = Tints.block(Blocks.WATER.defaultBlockState(), pos);
        return tint == null ? color : ARGB.scaleRGB(color, tint[0]);
    }
}
*///?} else {
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.malidev.infiniteportals.client.Tints;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fluids take water's extra tint, lava too. The snapshot multiplied all three channels by the tint's red part; that
 * is kept, since the port follows the snapshot's result.
 */
@Mixin(LiquidBlockRenderer.class)
abstract class LiquidBlockRendererMixin {
    // The first call after the colour is split into its channels.
    //? if >=1.18 {
    @Inject(method = "tesselate", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockAndTintGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;", ordinal = 0))
    //?} else {
    /*@Inject(method = "tesselate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/LiquidBlockRenderer;isNeighborSameFluid(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/material/FluidState;)Z", ordinal = 0))
    *///?}
    // Before 1.19 the method returns whether it drew anything.
    //? if >=1.19 {
    private void infiniteportals$tint(BlockAndTintGetter level, BlockPos pos, VertexConsumer consumer, BlockState state, FluidState fluid, CallbackInfo ci,
    //?} else if >=1.18 {
    /*private void infiniteportals$tint(BlockAndTintGetter level, BlockPos pos, VertexConsumer consumer, BlockState state, FluidState fluid,
                                      org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci,
    *///?} else {
    /*private void infiniteportals$tint(BlockAndTintGetter level, BlockPos pos, VertexConsumer consumer, FluidState fluid,
                                      org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci,
    *///?}
                                      @Local(ordinal = 0) LocalFloatRef red, @Local(ordinal = 1) LocalFloatRef green, @Local(ordinal = 2) LocalFloatRef blue) {
        float[] tint = Tints.block(Blocks.WATER.defaultBlockState(), pos);
        if (tint == null) return;
        red.set(red.get() * tint[0]);
        green.set(green.get() * tint[0]);
        blue.set(blue.get() * tint[0]);
    }
}
//?}
