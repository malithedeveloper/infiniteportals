package com.malidev.infiniteportals.mixin;

//? if <1.16 {
/*import net.minecraft.world.level.biome.PlainsBiome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/^* Before 1.16 plains is a class of its own; its copies for the snapshot's generated biomes: see GeneratedBiomes. ^/
@Mixin(PlainsBiome.class)
public interface PlainsBiomeInvoker {
    @Invoker("<init>")
    static PlainsBiome infiniteportals$create() {
        throw new AssertionError();
    }
}
*///?}
