package com.malidev.infiniteportals.command;

import com.malidev.infiniteportals.core.DimHash;
//? if >=1.21.2 {
import com.malidev.infiniteportals.mixin.TeleportCommandInvoker;
//?}
import com.malidev.infiniteportals.world.GeneratedLevels;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collections;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The snapshot's /warp TEXT: straight to the dimension the text names, on the highest block of chunk 0 0. Like the
 * snapshot's, it needs no permission and only looks at x and z from 0 to 14.
 */
public final class WarpCommand {
    private WarpCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("warp").then(Commands.argument("target", StringArgumentType.greedyString())
            .executes(context -> warp(context.getSource(), StringArgumentType.getString(context, "target")))));
    }

    private static int warp(CommandSourceStack source, String text) throws CommandSyntaxException {
        ServerLevel level = GeneratedLevels.level(source.getServer(), DimHash.of(text));
        LevelChunk chunk = level.getChunk(0, 0);
        BlockPos top = null;
        for (int x = 0; x < 15; x++) {
            for (int z = 0; z < 15; z++) {
                int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                if (y > 0 && (top == null || y > top.getY())) top = new BlockPos(x, y, z);
            }
        }
        if (top == null) top = new BlockPos(0, 256, 0);
        //? if >=1.21.2 {
        TeleportCommandInvoker.infiniteportals$performTeleport(source, source.getEntityOrException(), level, top.getX(), top.getY() + 1, top.getZ(),
            Collections.emptySet(), 0.0F, 0.0F, null);
        //?} else {
        /*// The steps of the game's teleport. Chunk 0, 0 is always inside the world, so its bounds check is left out.
        net.minecraft.world.entity.Entity entity = source.getEntityOrException();
        //? if >=1.19.4 {
        if (!entity.teleportTo(level, top.getX(), top.getY() + 1, top.getZ(), Collections.emptySet(), 0.0F, 0.0F)) return 0;
        //?} else {
        // Before 1.19.4 the command itself moved an entity to another level.
        double x = top.getX(), y = top.getY() + 1, z = top.getZ();
        if (entity instanceof net.minecraft.server.level.ServerPlayer) {
            net.minecraft.server.level.ServerPlayer player = (net.minecraft.server.level.ServerPlayer) entity;
            level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.POST_TELEPORT, new net.minecraft.world.level.ChunkPos(top), 1, entity.getId());
            entity.stopRiding();
            //? if >=1.15 {
            if (player.isSleeping()) player.stopSleepInBed(true, true);
            //?} else {
            if (player.isSleeping()) player.stopSleepInBed(true, true, false);
            //?}
            if (level == entity.level) player.connection.teleport(x, y, z, 0.0F, 0.0F, Collections.emptySet());
            else player.teleportTo(level, x, y, z, 0.0F, 0.0F);
            entity.setYHeadRot(0.0F);
        } else if (level == entity.level) {
            entity.moveTo(x, y, z, 0.0F, 0.0F);
            entity.setYHeadRot(0.0F);
        } else {
            entity.unRide();
            net.minecraft.world.entity.Entity old = entity;
            entity = old.getType().create(level);
            if (entity == null) return 0;
            entity.restoreFrom(old);
            entity.moveTo(x, y, z, 0.0F, 0.0F);
            entity.setYHeadRot(0.0F);
            //? if >=1.17 {
            old.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.CHANGED_DIMENSION);
            level.addDuringTeleport(entity);
            //?} else {
            level.addFromAnotherDimension(entity);
            old.removed = true;
            //?}
        }
        //?}
        if (!(entity instanceof net.minecraft.world.entity.LivingEntity) || !((net.minecraft.world.entity.LivingEntity) entity).isFallFlying()) {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(1.0, 0.0, 1.0));
            //? if >=1.16 {
            entity.setOnGround(true);
            //?} else {
            entity.onGround = true;
            //?}
        }
        if (entity instanceof net.minecraft.world.entity.PathfinderMob) ((net.minecraft.world.entity.PathfinderMob) entity).getNavigation().stop();
        *///?}
        return 0;
    }
}
