package com.malidev.infiniteportals.mixin;

//? if <1.16 {
/*import com.malidev.infiniteportals.block.NeitherPortalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/^* Before 1.16 the game measured a portal by its blocks; for a neither portal, as in the snapshot, by the neither portal's. ^/
@Mixin(targets = "net.minecraft.world.level.block.NetherPortalBlock$PortalShape")
abstract class PortalShapeMixin {
    @Redirect(method = {"isEmpty", "calculatePortalHeight"}, at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
        target = "Lnet/minecraft/world/level/block/Blocks;NETHER_PORTAL:Lnet/minecraft/world/level/block/Block;"))
    private Block infiniteportals$block() {
        Block block = NeitherPortalBlock.Hooks.SHAPE.get();
        return block != null ? block : Blocks.NETHER_PORTAL;
    }
}
*///?}
