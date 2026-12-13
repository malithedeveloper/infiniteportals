package com.malidev.infiniteportals.mixin;

//? if <1.21.11 && (!forge || >=1.21) && (!neoforge || >=1.20.4) && >=1.17 {
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelTimeAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelTimeAccess.class)
interface LevelTimeAccessMixin {
    /** The sun of a snapshot dimension stands still or runs its own day length. */
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$time(float partialTick, CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof Level)) return;
        InfiniteDimension dimension = GeneratedLevels.spec((Level) (Object) this);
        if (dimension != null) cir.setReturnValue(dimension.timeOfDay(((LevelTimeAccess) this).dayTime(), partialTick));
    }
}
//?}
