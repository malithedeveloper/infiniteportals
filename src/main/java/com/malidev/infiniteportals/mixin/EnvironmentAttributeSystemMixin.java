package com.malidev.infiniteportals.mixin;

//? if >=1.21.11 {
/*import com.llamalad7.mixinextras.sugar.Local;
import com.malidev.infiniteportals.world.GeneratedAttributes;
//? if >=26.1 {
import net.minecraft.world.clock.ClockManager;
//?} else {
import java.util.function.LongSupplier;
//?}
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Generated dimensions: their own sun for the day timeline, and their own sky and fog. See GeneratedAttributes.
@Mixin(EnvironmentAttributeSystem.class)
abstract class EnvironmentAttributeSystemMixin {
    // 26.3 split the default layers into static ones and the dynamic ones with the timelines and weather.
    //? if >=26.3 {
    private static final String LAYERS = "addDynamicLayers";
    //?} else {
    private static final String LAYERS = "addDefaultLayers";
    //?}

    //? if >=26.1 {
    // From 26.1 the timelines read world clocks.
    @ModifyVariable(method = LAYERS, at = @At("STORE"))
    private static ClockManager infiniteportals$clocks(ClockManager clocks, @Local(argsOnly = true) Level level) {
        return GeneratedAttributes.clocks(clocks, level);
    }
    //?} else {
    @ModifyVariable(method = LAYERS, at = @At("STORE"))
    private static LongSupplier infiniteportals$dayTime(LongSupplier dayTime, @Local(argsOnly = true) Level level) {
        return GeneratedAttributes.dayTime(dayTime, level);
    }
    //?}

    @Inject(method = LAYERS, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;canHaveWeather()Z"))
    private static void infiniteportals$layers(EnvironmentAttributeSystem.Builder builder, Level level, CallbackInfo ci) {
        GeneratedAttributes.addLayers(builder, level);
    }
}
*///?}
