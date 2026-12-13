package com.malidev.infiniteportals.mixin;

import com.google.common.collect.ImmutableList;
import com.malidev.infiniteportals.SelfTest;
import com.malidev.infiniteportals.core.Portals;
import com.malidev.infiniteportals.world.GeneratedLevels;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
//? if >=1.16 {
import net.minecraft.world.level.storage.LevelStorageSource;
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Shadow @Final private Map<ResourceKey<Level>, ServerLevel> levels;
    @Shadow @Final private Executor executor;
    //? if >=1.16 {
    @Shadow @Final protected LevelStorageSource.LevelStorageAccess storageSource;
    //?}

    /** As in the snapshot, asking for a generated dimension makes its level. */
    @Inject(method = "getLevel", at = @At("RETURN"), cancellable = true)
    private void infiniteportals$create(ResourceKey<Level> key, CallbackInfoReturnable<ServerLevel> cir) {
        if (cir.getReturnValue() != null || levels.get(Level.OVERWORLD) == null) return;
        int id = GeneratedLevels.id(key);
        if (id >= 0 && Portals.isGenerated(id)) {
            //? if >=1.16 {
            cir.setReturnValue(GeneratedLevels.create((MinecraftServer) (Object) this, executor, storageSource, levels, key, id));
            //?} else {
            /*cir.setReturnValue(GeneratedLevels.create((MinecraftServer) (Object) this, executor, levels, key));
            *///?}
        }
    }

    /** Levels can now appear while the server walks through them, so it walks through a copy, as the snapshot did. */
    @Inject(method = "getAllLevels", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$copy(CallbackInfoReturnable<Iterable<ServerLevel>> cir) {
        cir.setReturnValue(ImmutableList.copyOf(levels.values()));
    }

    /** Runs the self test when asked for (see SelfTest); nothing otherwise. */
    @Inject(method = "tickServer", at = @At("TAIL"))
    private void infiniteportals$selfTest(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        if (SelfTest.ON) SelfTest.tick((MinecraftServer) (Object) this);
    }
}
