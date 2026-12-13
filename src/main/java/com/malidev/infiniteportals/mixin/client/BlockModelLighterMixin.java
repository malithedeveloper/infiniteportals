package com.malidev.infiniteportals.mixin.client;

//? if >=26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.malidev.infiniteportals.client.GeneratedEffects;
import com.malidev.infiniteportals.core.InfiniteDimension;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.core.Direction;
import net.minecraft.world.level.CardinalLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^*
 * The snapshot left faces that ignore shading at 1. 26.3 models write those as shaded like the top face, which
 * generated dimensions with a shade of their own change, so they get the snapshot's value back.
 ^/
@Mixin(BlockModelLighter.class)
abstract class BlockModelLighterMixin {
    @WrapOperation(method = "getDirectionalBrightness", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/CardinalLighting;byFace(Lnet/minecraft/core/Direction;)F", ordinal = 0))
    private static float infiniteportals$unshaded(CardinalLighting lighting, Direction face, Operation<Float> original) {
        InfiniteDimension dimension = GeneratedEffects.current();
        return dimension != null && face == Direction.UP ? dimension.blockShade(1, false) : original.call(lighting, face);
    }
}
*///?} else if >=26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.malidev.infiniteportals.client.GeneratedEffects;
import com.malidev.infiniteportals.core.InfiniteDimension;
import net.minecraft.client.renderer.block.BlockModelLighter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^*
 * From 26.1 faces that ignore shading take the top face's shade, where the snapshot left them at 1. Generated
 * dimensions with a shade of their own change the top face too, so their unshaded faces get the snapshot's value back.
 ^/
@Mixin(BlockModelLighter.class)
abstract class BlockModelLighterMixin {
    @ModifyExpressionValue(method = {"prepareQuadAmbientOcclusion", "prepareQuadFlat"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/CardinalLighting;up()F"))
    private float infiniteportals$unshaded(float shade) {
        InfiniteDimension dimension = GeneratedEffects.current();
        return dimension != null ? dimension.blockShade(1, false) : shade;
    }
}
*///?}
