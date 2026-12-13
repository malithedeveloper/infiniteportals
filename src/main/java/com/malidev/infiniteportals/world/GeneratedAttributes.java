package com.malidev.infiniteportals.world;

//? if >=1.21.11 {
/*import com.malidev.infiniteportals.core.InfiniteDimension;
//? if >=26.3 {
import net.minecraft.world.clock.ClockInstance;
import net.minecraft.world.clock.ClockManager;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
//?} else if >=26.1 {
import net.minecraft.world.clock.ClockManager;
//?} else {
import java.util.function.LongSupplier;
//?}
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

// From 1.21.11 the game reads sky, fog, clouds and the sun's course from environment attributes instead of asking the
// dimension. Generated dimensions get theirs here, as layers on top of their dimension type's, biomes' and the day
// timeline's: see EnvironmentAttributeSystemMixin.
public final class GeneratedAttributes {
    private GeneratedAttributes() {}

    // The day timeline runs on a clock that puts the overworld's sun where the dimension's own time puts its sun, so
    // every attribute the timeline drives (sun, moon, stars, sky light, night colors) follows the snapshot's sun.
    //? if >=26.3 {
    public static ClockManager clocks(ClockManager clocks, Level level) {
        InfiniteDimension dimension = GeneratedLevels.spec(level);
        if (dimension == null) return clocks;
        return clock -> {
            ClockInstance real = clocks.getInstance(clock);
            return new ClockInstance() {
                @Override public long totalTicks() { return dimension.overworldDayTime(real.totalTicks()); }
                @Override public float partialTick() { return real.partialTick(); }
                @Override public float rate() { return real.rate(); }
                @Override public boolean isPaused() { return real.isPaused(); }
            };
        };
    }
    //?} else if >=26.1 {
    public static ClockManager clocks(ClockManager clocks, Level level) {
        InfiniteDimension dimension = GeneratedLevels.spec(level);
        return dimension == null ? clocks : clock -> dimension.overworldDayTime(clocks.getTotalTicks(clock));
    }
    //?} else {
    public static LongSupplier dayTime(LongSupplier dayTime, Level level) {
        return () -> {
            long time = dayTime.getAsLong();
            InfiniteDimension dimension = GeneratedLevels.spec(level);
            return dimension == null ? time : dimension.overworldDayTime(time);
        };
    }
    //?}

    // The level's day time, which every dimension of the snapshot shared with the overworld.
    public static long time(Level level) {
        //? if >=26.1 {
        return level.getDefaultClockTime();
        //?} else {
        return level.getDayTime();
        //?}
    }

    // Added after the day timeline and before the weather, as the snapshot changed the fog before rain darkened it.
    public static void addLayers(EnvironmentAttributeSystem.Builder builder, Level level) {
        InfiniteDimension dimension = GeneratedLevels.spec(level);
        if (dimension == null) return;
        // The snapshot's sky and fog follow the sun's height by its own curves, where the timeline has straight lines.
        //? if >=26.3 {
        // 26.3 keeps colors as floats, as the snapshot computed them.
        builder.addPositionalLayer(EnvironmentAttributes.SKY_COLOR, (color, pos, interpolator) ->
            ARGB.scaleRGB(biomeValue(EnvironmentAttributes.SKY_COLOR, level, pos, interpolator), brightness(dimension, level)));
        builder.addPositionalLayer(EnvironmentAttributes.FOG_COLOR, (color, pos, interpolator) -> {
            Vector3fc biome = biomeValue(EnvironmentAttributes.FOG_COLOR, level, pos, interpolator);
            double[] fog = dimension.fogColor(new double[] {biome.x(), biome.y(), biome.z()}, brightness(dimension, level));
            return new Vector3f((float) Math.clamp(fog[0], 0.0, 1.0), (float) Math.clamp(fog[1], 0.0, 1.0), (float) Math.clamp(fog[2], 0.0, 1.0));
        });
        builder.addTimeBasedLayer(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, (color, tick) -> {
            float cos = Mth.cos(dimension.timeOfDay(time(level), 0.0F) * ((float) Math.PI * 2.0F));
            if (cos < -0.4F || cos > 0.4F) return new Vector4f(0.0F); // the no-argument one has alpha 1
            float h = cos / 0.4F * 0.5F + 0.5F;
            return new Vector4f(h * 0.3F + 0.7F, h * h * 0.7F + 0.2F, 0.2F, Mth.square(1.0F - (1.0F - Mth.sin(h * (float) Math.PI)) * 0.99F));
        });
        //?} else {
        builder.addPositionalLayer(EnvironmentAttributes.SKY_COLOR, (color, pos, interpolator) -> {
            int biome = biomeValue(EnvironmentAttributes.SKY_COLOR, level, pos, interpolator);
            return ARGB.scaleRGB(biome, brightness(dimension, level));
        });
        builder.addPositionalLayer(EnvironmentAttributes.FOG_COLOR, (color, pos, interpolator) -> {
            int biome = biomeValue(EnvironmentAttributes.FOG_COLOR, level, pos, interpolator);
            double[] fog = dimension.fogColor(new double[] {ARGB.redFloat(biome), ARGB.greenFloat(biome), ARGB.blueFloat(biome)}, brightness(dimension, level));
            return ARGB.colorFromFloat(1.0F, (float) Math.clamp(fog[0], 0.0, 1.0), (float) Math.clamp(fog[1], 0.0, 1.0), (float) Math.clamp(fog[2], 0.0, 1.0));
        });
        builder.addTimeBasedLayer(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, (color, tick) -> {
            float cos = Mth.cos(dimension.timeOfDay(time(level), 0.0F) * ((float) Math.PI * 2.0F));
            if (cos < -0.4F || cos > 0.4F) return 0;
            float h = cos / 0.4F * 0.5F + 0.5F;
            return ARGB.colorFromFloat(Mth.square(1.0F - (1.0F - Mth.sin(h * (float) Math.PI)) * 0.99F), h * 0.3F + 0.7F, h * h * 0.7F + 0.2F, 0.2F);
        });
        //?}
        // Thick fog where the snapshot had it, as close as the modern nether's.
        builder.addPositionalLayer(EnvironmentAttributes.FOG_START_DISTANCE, (start, pos, interpolator) ->
            dimension.isFoggyAt(Mth.floor(pos.x), Mth.floor(pos.z)) ? 10.0F : start);
        builder.addPositionalLayer(EnvironmentAttributes.FOG_END_DISTANCE, (end, pos, interpolator) ->
            dimension.isFoggyAt(Mth.floor(pos.x), Mth.floor(pos.z)) ? 96.0F : end);
        // Natural dimensions have clouds (their type gives them a color), at the dimension's own height.
        if (dimension.isNatural()) builder.addConstantLayer(EnvironmentAttributes.CLOUD_HEIGHT, height -> dimension.cloudHeight() + 0.33F);
    }

    private static float brightness(InfiniteDimension dimension, Level level) {
        return Math.clamp(Mth.cos(dimension.timeOfDay(time(level), 0.0F) * ((float) Math.PI * 2.0F)) * 2.0F + 0.5F, 0.0F, 1.0F);
    }

    // The value the dimension type and the biomes around give, before the timeline changes it.
    private static <V> V biomeValue(EnvironmentAttribute<V> attribute, Level level, Vec3 pos, SpatialAttributeInterpolator interpolator) {
        V base = level.dimensionType().attributes().applyModifier(attribute, attribute.defaultValue());
        return interpolator != null ? interpolator.applyAttributeLayer(attribute, base)
            //? if >=26.4 {
            : level.getBiome(Mth.floor(pos.x), Mth.floor(pos.y), Mth.floor(pos.z)).value().getAttributes().applyModifier(attribute, base);
            //?} else {
            /^: level.getBiomeManager().getNoiseBiomeAtPosition(pos.x, pos.y, pos.z).value().getAttributes().applyModifier(attribute, base);
            ^///?}
    }
}
*///?}
