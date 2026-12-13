package com.malidev.infiniteportals.mixin.client;

//? if fabric && >=26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.malidev.infiniteportals.client.GeneratedEffects;
import com.malidev.infiniteportals.core.InfiniteDimension;
import net.minecraft.core.Direction;
import net.minecraft.world.level.CardinalLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^* Fabric API's renderer draws terrain; 26.3 marks unshaded faces with a shade direction: see BlockModelLighterMixin. ^/
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.aocalc.AoCalculator", remap = false)
abstract class IndigoAoCalculatorMixin {
    // ponytail: an unshaded quad that faces up keeps the top face's shade here, since this face data is shared with
    // shaded top faces; vanilla's unshaded models face sideways.
    @WrapOperation(method = "computeFace(Lnet/fabricmc/fabric/impl/client/indigo/renderer/aocalc/AoFaceData;Lnet/minecraft/core/Direction;ZLnet/minecraft/core/Direction;)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/CardinalLighting;byFace(Lnet/minecraft/core/Direction;)F"))
    private float infiniteportals$unshaded(CardinalLighting lighting, Direction face, Operation<Float> original,
                                           @Local(argsOnly = true, ordinal = 0) Direction lightFace) {
        InfiniteDimension dimension = GeneratedEffects.current();
        return dimension != null && face == Direction.UP && lightFace != Direction.UP ? dimension.blockShade(1, false) : original.call(lighting, face);
    }
}
*///?} else if fabric && >=26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.malidev.infiniteportals.client.GeneratedEffects;
import com.malidev.infiniteportals.core.InfiniteDimension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^* Fabric API's renderer draws terrain from 26.1 and gives unshaded faces the top face's shade too: see BlockModelLighterMixin. ^/
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.aocalc.AoCalculator", remap = false)
abstract class IndigoAoCalculatorMixin {
    @ModifyExpressionValue(method = "computeFace(Lnet/fabricmc/fabric/impl/client/indigo/renderer/aocalc/AoFaceData;Lnet/minecraft/core/Direction;ZZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/CardinalLighting;up()F"))
    private float infiniteportals$unshaded(float shade) {
        InfiniteDimension dimension = GeneratedEffects.current();
        return dimension != null ? dimension.blockShade(1, false) : shade;
    }
}
*///?}
