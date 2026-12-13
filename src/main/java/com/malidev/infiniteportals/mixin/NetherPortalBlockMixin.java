package com.malidev.infiniteportals.mixin;

import com.malidev.infiniteportals.block.NeitherPortalBlock;
import com.malidev.infiniteportals.core.Portals;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21 {
import net.minecraft.world.level.portal.TeleportTransition;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NetherPortalBlock.class)
abstract class NetherPortalBlockMixin {
    /** A book thrown into a nether or neither portal turns it into a neither portal; the book never travels. */
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$book(BlockState state, Level level, BlockPos pos, Entity entity,
                                      //? if >=1.21.5 {
                                      /*net.minecraft.world.entity.InsideBlockEffectApplier effects,
                                      *///?}
                                      //? if >=1.21.9 {
                                      /*boolean pastEdges,
                                      *///?}
                                      CallbackInfo ci) {
        if (NeitherPortalBlock.Hooks.throwIn(state, level, pos, entity)) ci.cancel();
    }

    /** A nether portal in a generated dimension leads back to the overworld. Before 1.21, see EntityMixin. */
    //? if >=1.21 {
    @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$home(ServerLevel level, Entity entity, BlockPos pos, CallbackInfoReturnable<TeleportTransition> cir) {
        if (GeneratedLevels.isGenerated(level)) cir.setReturnValue(GeneratedLevels.destination(level, entity, pos, Portals.OVERWORLD));
    }
    //?}
}
