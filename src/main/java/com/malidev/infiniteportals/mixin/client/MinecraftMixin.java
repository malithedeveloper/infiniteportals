package com.malidev.infiniteportals.mixin.client;

import com.malidev.infiniteportals.client.ClientSelfTest;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    /** Runs the client self test when asked for (see ClientSelfTest); nothing otherwise. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void infiniteportals$selfTest(CallbackInfo ci) {
        if (ClientSelfTest.ON) ClientSelfTest.tick((Minecraft) (Object) this);
    }
}
