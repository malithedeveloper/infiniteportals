package com.malidev.infiniteportals.mixin;

import com.malidev.infiniteportals.world.GeneratedBiomes;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While a level ticks, its biomes the snapshot generated are its own: weather, snow and ice. See GeneratedBiomes. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Unique private int infiniteportals$before = -1;

    @Inject(method = "tick", at = @At("HEAD"))
    private void infiniteportals$enter(BooleanSupplier time, CallbackInfo ci) {
        infiniteportals$before = GeneratedBiomes.enter((ServerLevel) (Object) this);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void infiniteportals$exit(BooleanSupplier time, CallbackInfo ci) {
        GeneratedBiomes.enter(infiniteportals$before);
    }
}
