package com.malidev.infiniteportals.mixin;

//? if <1.16 {
/*import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/^* Before 1.16 most of the block property setters were protected; the portal's properties need them. ^/
@Mixin(Block.Properties.class)
public interface BlockPropertiesInvoker {
    @Invoker("strength")
    Block.Properties infiniteportals$strength(float strength);

    @Invoker("sound")
    Block.Properties infiniteportals$sound(SoundType sound);

    @Invoker("lightLevel")
    Block.Properties infiniteportals$lightLevel(int light);

    @Invoker("noDrops")
    Block.Properties infiniteportals$noDrops();
}
*///?}
