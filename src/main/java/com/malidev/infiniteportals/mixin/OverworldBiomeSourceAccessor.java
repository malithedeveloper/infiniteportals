package com.malidev.infiniteportals.mixin;

//? if <1.18 && >=1.16 {
/*import net.minecraft.world.level.biome.OverworldBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/^* Before 1.18 large biomes and the 1.1 world were settings of the overworld's biome layers. ^/
@Mixin(OverworldBiomeSource.class)
public interface OverworldBiomeSourceAccessor {
    @Accessor("largeBiomes")
    boolean infiniteportals$largeBiomes();

    @Accessor("legacyBiomeInitLayer")
    boolean infiniteportals$legacy();
}
*///?}
