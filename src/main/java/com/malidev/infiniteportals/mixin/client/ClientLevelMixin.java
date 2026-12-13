package com.malidev.infiniteportals.mixin.client;

//? if >=26.1 {
/*import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.CardinalLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Unique private CardinalLighting infiniteportals$lighting;

    /^* Some dimensions of the snapshot shade the faces of blocks their own way; unshaded faces: see BlockModelLighterMixin. ^/
    @Inject(method = "cardinalLighting", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$shade(CallbackInfoReturnable<CardinalLighting> cir) {
        if (infiniteportals$lighting == null) {
            InfiniteDimension dimension = GeneratedLevels.spec((ClientLevel) (Object) this);
            if (dimension == null) return;
            infiniteportals$lighting = new CardinalLighting(dimension.blockShade(0, true), dimension.blockShade(1, true), dimension.blockShade(2, true),
                dimension.blockShade(3, true), dimension.blockShade(4, true), dimension.blockShade(5, true));
        }
        cir.setReturnValue(infiniteportals$lighting);
    }
}
*///?} else if >=1.16 {
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    /** Some dimensions of the snapshot shade the faces of blocks their own way. */
    @Inject(method = "getShade", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$shade(Direction direction, boolean shaded, CallbackInfoReturnable<Float> cir) {
        InfiniteDimension dimension = GeneratedLevels.spec((ClientLevel) (Object) this);
        if (dimension != null) cir.setReturnValue(dimension.blockShade(direction.get3DDataValue(), shaded));
    }
}
//?} else {
/*// ponytail: before 1.16 a model's face shading was baked into its vertex colors when it loaded, so dimensions keep
// the game's shading; a per-dimension shade would need the chunk mesh rebuilt with other baked models.
*///?}
