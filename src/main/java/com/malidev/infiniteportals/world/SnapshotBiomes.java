package com.malidev.infiniteportals.world;

//? if <1.16 {
/*import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeDefaultFeatures;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.MineshaftFeature;
//? if >=1.15 {
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.MineshaftConfiguration;
//?} else {
import net.minecraft.world.level.levelgen.feature.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.MineshaftConfiguration;
//?}
import net.minecraft.world.level.levelgen.surfacebuilders.SurfaceBuilder;

/^*
 * The three biomes the snapshot added, for games before 1.16, which made biomes in code; the build writes them as data
 * files for the games after. As there, core places the ship, the shapes and the busy dimension's ores itself.
 ^/
public final class SnapshotBiomes {
    private SnapshotBiomes() {}

    public static Biome between() {
        return new Biome(empty().waterColor(4159204).waterFogColor(329011)) {};
    }

    public static Biome shapes() {
        return new Biome(empty().waterColor(52713007).waterFogColor(1876255554)) {};
    }

    public static Biome busy() {
        Biome biome = new Biome(new Biome.BiomeBuilder().surfaceBuilder(SurfaceBuilder.DEFAULT, SurfaceBuilder.CONFIG_GRASS).precipitation(Biome.Precipitation.SNOW)
            .biomeCategory(Biome.BiomeCategory.TAIGA).depth(0.3F).scale(0.4F).temperature(-0.5F).downfall(0.4F).waterColor(4020182).waterFogColor(329011)
            .parent("snowy_taiga")) {};
        //? if >=1.15 {
        biome.addStructureStart(Feature.MINESHAFT.configured(new MineshaftConfiguration(0.004, MineshaftFeature.Type.NORMAL)));
        biome.addStructureStart(Feature.STRONGHOLD.configured(FeatureConfiguration.NONE));
        //?} else {
        biome.addStructureStart(Feature.MINESHAFT, new MineshaftConfiguration(0.004, MineshaftFeature.Type.NORMAL));
        biome.addStructureStart(Feature.STRONGHOLD, FeatureConfiguration.NONE);
        //?}
        BiomeDefaultFeatures.addDefaultCarvers(biome);
        BiomeDefaultFeatures.addStructureFeaturePlacement(biome);
        BiomeDefaultFeatures.addDefaultLakes(biome);
        BiomeDefaultFeatures.addDefaultMonsterRoom(biome);
        BiomeDefaultFeatures.addFerns(biome);
        BiomeDefaultFeatures.addDefaultUndergroundVariety(biome);
        BiomeDefaultFeatures.addDefaultSoftDisks(biome);
        BiomeDefaultFeatures.addTaigaTrees(biome);
        BiomeDefaultFeatures.addDefaultFlowers(biome);
        BiomeDefaultFeatures.addTaigaGrass(biome);
        BiomeDefaultFeatures.addDefaultMushrooms(biome);
        BiomeDefaultFeatures.addDefaultExtraVegetation(biome);
        BiomeDefaultFeatures.addDefaultSprings(biome);
        BiomeDefaultFeatures.addBerryBushes(biome);
        BiomeDefaultFeatures.addSurfaceFreezing(biome);
        return biome;
    }

    private static Biome.BiomeBuilder empty() {
        return new Biome.BiomeBuilder().surfaceBuilder(SurfaceBuilder.NOPE, SurfaceBuilder.CONFIG_STONE).precipitation(Biome.Precipitation.NONE)
            .biomeCategory(Biome.BiomeCategory.NONE).depth(0.1F).scale(0.2F).temperature(0.5F).downfall(0.5F).parent(null);
    }
}
*///?}
