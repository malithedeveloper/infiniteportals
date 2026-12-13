package com.malidev.infiniteportals.mixin;

//? if >=1.21 {
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The game's search for an exit portal, or the building of one, reused for neither portals. */
@Mixin(NetherPortalBlock.class)
public interface NetherPortalBlockInvoker {
    @Invoker("getExitPortal")
    TeleportTransition infiniteportals$getExitPortal(ServerLevel level, Entity entity, BlockPos from, BlockPos to, boolean toNether, WorldBorder border);
}
//?}
