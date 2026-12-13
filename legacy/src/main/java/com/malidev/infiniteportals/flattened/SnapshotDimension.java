package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.InfiniteDimension;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.dimension.OverworldDimension;
import net.minecraft.world.gen.IChunkGenerator;

/** A dimension of the snapshot: what the game asks of a dimension, answered by core. */
final class SnapshotDimension extends Dimension {
    /** The fog colour of every biome before 1.16, which the snapshot's dimensions start from. */
    private static final double[] BIOME_FOG = {0xC0 / 255.0, 0xD8 / 255.0, 0xFF / 255.0};
    private final DimensionType type;
    private InfiniteDimension spec;
    /** The overworld's spawn search and choice of generator, run on this dimension's world. */
    private OverworldDimension overworld;

    SnapshotDimension(DimensionType type) {
        this.type = type;
    }

    InfiniteDimension spec() {
        return spec;
    }

    @Override
    protected void init() {
        int number = Dimensions.number(type);
        spec = world.isRemote ? InfiniteDimension.of(number)
            : InfiniteDimension.of(number, world.getSeed(), Dimensions.worldType(world), world.getWorldInfo().isMapFeaturesEnabled());
        hasSkyLight = spec.hasSkyLight();
        nether = spec.isUltraWarm();
        doesWaterVaporize = spec.isUltraWarm();
        overworld = new OverworldDimension(type);
        overworld.setWorld(world);
    }

    @Override
    public IChunkGenerator<?> createChunkGenerator() {
        // A dimension of the world's own generator, in a world type core does not generate: the game's generator.
        if (spec.usesWorldGenerator() && Dimensions.worldType(world) == null) return overworld.createChunkGenerator();
        return new GeneratedChunks(world, new GeneratedBiomes(spec), spec);
    }

    @Override
    public BlockPos findSpawn(ChunkPos chunk, boolean checkValid) {
        return overworld.findSpawn(chunk, checkValid);
    }

    @Override
    public BlockPos findSpawn(int x, int z, boolean checkValid) {
        return overworld.findSpawn(x, z, checkValid);
    }

    @Override
    public DimensionType getType() {
        return type;
    }

    @Override
    protected void generateLightBrightnessTable() {
        System.arraycopy(spec.brightness(), 0, lightBrightnessTable, 0, lightBrightnessTable.length);
    }

    @Override
    public float calculateCelestialAngle(long worldTime, float partialTicks) {
        return spec.timeOfDay(worldTime, partialTicks);
    }

    @Override
    public Vec3d getFogColor(float celestialAngle, float partialTicks) {
        float brightness = Math.max(0.0F, Math.min(1.0F, MathHelper.cos(celestialAngle * ((float) Math.PI * 2.0F)) * 2.0F + 0.5F));
        double[] fog = spec.fogColor(BIOME_FOG, brightness);
        return new Vec3d(fog[0], fog[1], fog[2]);
    }

    @Override
    public boolean doesXZShowFog(int x, int z) {
        return spec.isFoggyAt(x, z);
    }

    @Override
    public float getCloudHeight() {
        return spec.cloudHeight();
    }

    /** The snapshot's natural dimension: compasses and clocks work, and portals spawn zombie pigmen. */
    @Override
    public boolean isSurfaceWorld() {
        return spec.isNatural();
    }

    /** Also whether beds work, as in the snapshot. */
    @Override
    public boolean canRespawnHere() {
        return spec.mayRespawn();
    }
}
