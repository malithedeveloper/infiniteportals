package com.malidev.infiniteportals.mixin;

import com.malidev.infiniteportals.Content;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The snapshot counted a player's change of dimension right before the game's own advancement triggers for it. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Inject(method = "triggerDimensionChangeTriggers", at = @At("HEAD"))
    private void infiniteportals$countChange(ServerLevel origin, CallbackInfo ci) {
        Content.changedDimension((ServerPlayer) (Object) this, origin.getServer());
    }
}
