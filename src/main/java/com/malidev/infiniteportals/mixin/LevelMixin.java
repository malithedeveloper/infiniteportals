package com.malidev.infiniteportals.mixin;

//? if ((forge && <1.21) || (neoforge && <1.20.4) || <1.17) && >=1.16 {
/*import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

// The Mixin of Forge before 1.21 and of NeoForge 20.2 cannot inject into interfaces, and Java before 1.17 has no private interface methods
// for the handlers, so the level gets its own copies of the two methods
// LevelReaderMixin and LevelTimeAccessMixin change, with the same result. No level class overrides them. The mixin
// names the interfaces the level has anyway, so that the build renames the two methods with theirs for the released game.
@Mixin(Level.class)
abstract class LevelMixin implements net.minecraft.world.level.LevelAccessor {
    /^* Brightness by light level follows the dimension's own ambient light, which mobs read too. ^/
    //? if >=1.19 {
    public float getLightLevelDependentMagicValue(BlockPos pos) {
    //?} else {
    public float getBrightness(BlockPos pos) {
    //?}
        Level level = (Level) (Object) this;
        int light = level.getMaxLocalRawBrightness(pos);
        InfiniteDimension dimension = GeneratedLevels.spec(level);
        if (dimension != null) return dimension.brightness()[light];
        //? if >=1.19 {
        float f = light / 15.0F;
        return Mth.lerp(level.dimensionType().ambientLight(), f / (4.0F - 3.0F * f), 1.0F);
        //?} else {
        return level.dimensionType().brightness(light);
        //?}
    }

    /^* The sun of a snapshot dimension stands still or runs its own day length. ^/
    public float getTimeOfDay(float partialTick) {
        Level level = (Level) (Object) this;
        InfiniteDimension dimension = GeneratedLevels.spec(level);
        return dimension != null ? dimension.timeOfDay(level.dayTime(), partialTick) : level.dimensionType().timeOfDay(level.dayTime());
    }
}
*///?}
