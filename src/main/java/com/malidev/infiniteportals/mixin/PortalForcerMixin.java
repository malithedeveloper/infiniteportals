package com.malidev.infiniteportals.mixin;

//? if <1.16 {
/*import com.malidev.infiniteportals.block.NeitherPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.PortalForcer;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/^*
 * Before 1.16 the exit portal search measured the portal it found as a nether portal. A neither portal counts as one
 * in the search (see Content.setup); as in the snapshot, it is measured with its own block. The call sits in a
 * lambda, named differently under every loader, hence the wildcard.
 ^/
@Mixin(PortalForcer.class)
abstract class PortalForcerMixin {
    //? if >=1.15 {
    @Redirect(method = "*", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/NetherPortalBlock;getPortalShape(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/pattern/BlockPattern$BlockPatternMatch;"))
    private BlockPattern.BlockPatternMatch infiniteportals$shape(LevelAccessor level, BlockPos pos) {
        return NeitherPortalBlock.Hooks.shape(level, pos);
    }
    //?} else {
    // Before 1.15 the search looked at the blocks themselves; a neither portal counts as a nether portal there too.
    @Redirect(method = "findPortal", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;"))
    private net.minecraft.world.level.block.Block infiniteportals$portal(net.minecraft.world.level.block.state.BlockState state) {
        net.minecraft.world.level.block.Block block = state.getBlock();
        return NeitherPortalBlock.Hooks.is(block) ? net.minecraft.world.level.block.Blocks.NETHER_PORTAL : block;
    }

    @Redirect(method = "findPortal", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/NetherPortalBlock;getPortalShape(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/pattern/BlockPattern$BlockPatternMatch;"))
    private BlockPattern.BlockPatternMatch infiniteportals$shape(net.minecraft.world.level.block.NetherPortalBlock portal, LevelAccessor level, BlockPos pos) {
        return NeitherPortalBlock.Hooks.shape(level, pos);
    }
    //?}
}
*///?}
