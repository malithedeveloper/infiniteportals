package com.malidev.infiniteportals.mixin;

// Forge before 1.21 and NeoForge 20.2 have a Mixin that cannot inject into interfaces: see LevelMixin.
//? if (!forge || >=1.21) && (!neoforge || >=1.20.4) && >=1.17 {
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelReader.class)
interface LevelReaderMixin {
    /** Brightness by light level follows the dimension's own ambient light, which mobs read too. */
    //? if >=1.19 {
    @Inject(method = "getLightLevelDependentMagicValue", at = @At("HEAD"), cancellable = true)
    //?} else {
    /*@Inject(method = "getBrightness", at = @At("HEAD"), cancellable = true)
    *///?}
    private void infiniteportals$brightness(BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof Level)) return;
        InfiniteDimension dimension = GeneratedLevels.spec((Level) (Object) this);
        if (dimension != null) cir.setReturnValue(dimension.brightness()[((LevelReader) this).getMaxLocalRawBrightness(pos)]);
    }
}
//?}
