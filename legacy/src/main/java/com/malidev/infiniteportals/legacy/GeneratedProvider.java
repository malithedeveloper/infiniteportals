package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.InfiniteDimension;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
//? if >=1.9
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.gen.IChunkGenerator;

/** A dimension of the snapshot: what the game asks of a dimension, answered by core. */
public class GeneratedProvider extends WorldProvider {
    /** The fog colour of every biome before 1.16, which the snapshot's dimensions start from. */
    private static final double[] BIOME_FOG = {0xC0 / 255.0, 0xD8 / 255.0, 0xFF / 255.0};
    private InfiniteDimension dimension;

    InfiniteDimension dimension() {
        return dimension;
    }

    //? if >=1.11 {
    @Override
    protected void init() {
    //?} else if >=1.9 {
    /*@Override
    protected void createBiomeProvider() {
    *///?} else {
    /*@Override
    protected void registerWorldChunkManager() {
    *///?}
        World world = super.world;
        int number = -getDimension();
        dimension = world.isRemote ? InfiniteDimension.of(number)
            : InfiniteDimension.of(number, world.getSeed(), Dimensions.worldType(world), world.getWorldInfo().isMapFeaturesEnabled());
        //? if >=1.11 {
        hasSkyLight = dimension.hasSkyLight();
        nether = dimension.isUltraWarm();
        //?} else {
        /*hasNoSky = !dimension.hasSkyLight();
        *///?}
        //? if >=1.10 {
        doesWaterVaporize = dimension.isUltraWarm();
        //?} else {
        /*isHellWorld = dimension.isUltraWarm();
        *///?}
        //? if >=1.9 {
        biomeProvider = new GeneratedBiomes(dimension);
        //?} else
        /*worldChunkMgr = new GeneratedBiomes(dimension);*/
    }

    @Override
    public IChunkGenerator createChunkGenerator() {
        // A dimension of the world's own generator, in a world type core does not generate: the game's generator.
        World world = super.world;
        if (dimension.usesWorldGenerator() && Dimensions.worldType(world) == null) {
            return world.getWorldInfo().getTerrainType().getChunkGenerator(world, world.getWorldInfo().getGeneratorOptions());
        }
        return new GeneratedChunks(world, dimension);
    }

    //? if >=1.9 {
    @Override
    public DimensionType getDimensionType() {
        return Dimensions.type;
    }
    //?} else if >=1.8 {
    /*@Override
    public String getDimensionName() {
        return "_generated";
    }

    @Override
    public String getInternalNameSuffix() {
        return "_generated";
    }
    *///?} else {
    /*@Override
    public String getDimensionName() {
        return "_generated";
    }
    *///?}

    @Override
    public String getSaveFolder() {
        return "dimensions/_generated/" + -getDimension();
    }

    @Override
    protected void generateLightBrightnessTable() {
        System.arraycopy(dimension.brightness(), 0, lightBrightnessTable, 0, lightBrightnessTable.length);
    }

    @Override
    public float calculateCelestialAngle(long worldTime, float partialTicks) {
        return dimension.timeOfDay(worldTime, partialTicks);
    }

    @Override
    public Vec3d getFogColor(float celestialAngle, float partialTicks) {
        float brightness = Math.max(0.0F, Math.min(1.0F, MathHelper.cos(celestialAngle * ((float) Math.PI * 2.0F)) * 2.0F + 0.5F));
        double[] fog = dimension.fogColor(BIOME_FOG, brightness);
        return new Vec3d(fog[0], fog[1], fog[2]);
    }

    @Override
    public boolean doesXZShowFog(int x, int z) {
        return dimension.isFoggyAt(x, z);
    }

    @Override
    public float getCloudHeight() {
        return dimension.cloudHeight();
    }

    /** The snapshot's natural dimension: compasses and clocks work, and portals spawn zombie pigmen. */
    @Override
    public boolean isSurfaceWorld() {
        return dimension.isNatural();
    }

    /** Also whether beds work, as in the snapshot. */
    @Override
    public boolean canRespawnHere() {
        return dimension.mayRespawn();
    }
}
