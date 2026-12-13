package com.malidev.infiniteportals.world;

//? if <1.16 {
/*import com.malidev.infiniteportals.core.InfiniteDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.Dimension;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.NormalDimension;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

/^*
 * The dimension of a generated level before 1.16, the class the snapshot itself had: what the game asks a dimension,
 * answered from core. The snapshot's own additions (sun, moon, tints, the end's sky) are read by the client mixins.
 ^/
public class SnapshotDimension extends Dimension {
    private final DimensionType type;
    private final int id;
    private final InfiniteDimension spec;

    public SnapshotDimension(Level level, DimensionType type, int id) {
        //? if >=1.15 {
        super(level, type, GeneratedLevels.spec(id).ambientLight());
        //?} else {
        super(level, type);
        //?}
        this.type = type;
        this.id = id;
        this.spec = GeneratedLevels.spec(id);
        ultraWarm = spec.isUltraWarm();
        hasCeiling = spec.hasCeiling();
        //? if <1.15 {
        updateLightRamp();
        //?}
    }

    //? if <1.15 {
    // Before 1.15 a dimension filled its brightness curve itself, first from the constructor of the game's class.
    @Override
    protected void updateLightRamp() {
        if (spec != null) System.arraycopy(spec.brightness(), 0, brightnessRamp, 0, brightnessRamp.length);
        else super.updateLightRamp();
    }
    //?}

    /^* Only the server makes chunks; it knows the world's seed and type. ^/
    @Override
    public ChunkGenerator<?> createRandomLevelGenerator() {
        LevelData data = level.getLevelData();
        InfiniteDimension.WorldType known = worldType(data.getGeneratorType()), worldType = known != null ? known : InfiniteDimension.WorldType.NORMAL;
        long seed = level.getSeed();
        boolean structures = data.isGenerateMapFeatures();
        InfiniteDimension dimension = InfiniteDimension.of(id, seed, worldType, structures);
        if (known == null && dimension.usesWorldGenerator()) {
            ChunkGenerator<?> own = new NormalDimension(level, type).createRandomLevelGenerator();
            return new GeneratedChunkGenerator(level, own.getBiomeSource(), dimension, seed, worldType, structures, own);
        }
        return new GeneratedChunkGenerator(level, new GeneratedBiomeSource(dimension), dimension, seed, worldType, structures, null);
    }

    /^* The world type core knows, or null for any other: flat, debug, buffet, customized or the 1.1 world. ^/
    private static InfiniteDimension.WorldType worldType(LevelType type) {
        if (type == LevelType.NORMAL) return InfiniteDimension.WorldType.NORMAL;
        if (type == LevelType.LARGE_BIOMES) return InfiniteDimension.WorldType.LARGE_BIOMES;
        if (type == LevelType.AMPLIFIED) return InfiniteDimension.WorldType.AMPLIFIED;
        return null;
    }

    // The snapshot's spawn search was the overworld's.
    @Override
    public BlockPos getSpawnPosInChunk(ChunkPos pos, boolean checkValid) {
        return new NormalDimension(level, type).getSpawnPosInChunk(pos, checkValid);
    }

    @Override
    public BlockPos getValidSpawnPosition(int x, int z, boolean checkValid) {
        return new NormalDimension(level, type).getValidSpawnPosition(x, z, checkValid);
    }

    @Override
    public float getTimeOfDay(long dayTime, float partialTick) {
        return spec.timeOfDay(dayTime, partialTick);
    }

    @Override
    public boolean isNaturalDimension() {
        return spec.isNatural();
    }

    // ponytail: the snapshot blended the fog colors of the biomes around the camera; before 1.16 biomes had none, so
    // every one gets the color all of the overworld's had, and the nether's biomes lose their red fog.
    @Override
    public Vec3 getFogColor(float timeOfDay, float partialTick) {
        float brightness = Mth.clamp(Mth.cos(timeOfDay * (float) (Math.PI * 2)) * 2.0F + 0.5F, 0.0F, 1.0F);
        double[] fog = spec.fogColor(new double[] {192 / 255.0, 216 / 255.0, 1.0}, brightness);
        return new Vec3(fog[0], fog[1], fog[2]);
    }

    @Override
    public boolean mayRespawn() {
        return spec.mayRespawn();
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return spec.isFoggyAt(x, z);
    }

    @Override
    public float getCloudHeight() {
        return spec.cloudHeight();
    }

    @Override
    public DimensionType getType() {
        return type;
    }
}
*///?}
