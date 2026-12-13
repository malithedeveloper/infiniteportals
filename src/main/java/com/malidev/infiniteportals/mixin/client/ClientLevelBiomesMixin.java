package com.malidev.infiniteportals.mixin.client;

import com.malidev.infiniteportals.world.GeneratedBiomes;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The level the client shows decides what its biomes the snapshot generated are like. See GeneratedBiomes. */
@Mixin(ClientLevel.class)
abstract class ClientLevelBiomesMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void infiniteportals$biomes(CallbackInfo ci) {
        GeneratedBiomes.client((ClientLevel) (Object) this);
    }
}
