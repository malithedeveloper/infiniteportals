package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.DimHash;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
//? if >=1.8
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/** The snapshot's /warp TEXT: to the top of chunk 0, 0 of the dimension that text names. */
final class WarpCommand extends CommandBase {
    @Override
    public String getName() {
        return "warp";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/warp <text>";
    }

    //? if <1.8 {
    /*/^* 1.7.10's commands are compared as raw objects. ^/
    @Override
    public int compareTo(Object other) {
        return compareTo((net.minecraft.command.ICommand) other);
    }

    *///?}
    /** As the snapshot's, it needs no permission. */
    @Override
    //? if >=1.9 {
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
    //?} else
    /*public boolean canCommandSenderUseCommand(ICommandSender sender) {*/
        return true;
    }

    @Override
    //? if >=1.9 {
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
    //?} else {
    /*public void processCommand(ICommandSender sender, String[] args) throws CommandException {
        MinecraftServer server = MinecraftServer.getServer();
    *///?}
        if (args.length == 0) throw new WrongUsageException(getUsage(sender));
        //? if >=1.8 {
        Entity entity = sender.getCommandSenderEntity();
        //?} else
        /*Entity entity = sender instanceof Entity ? (Entity) sender : null;*/
        if (entity == null) throw new CommandException("commands.generic.player.unspecified");
        int dimension = DimHash.of(String.join(" ", args));
        WorldServer world = Dimensions.world(server, dimension);
        if (world == null) throw new CommandException("commands.generic.exception");
        // The highest block that stops movement or holds a fluid, as the snapshot's heightmap.
        int[] top = {0, 257, 0};
        for (int x = 0, best = 0; x < 15; x++) {
            for (int z = 0; z < 15; z++) {
                //? if >=1.8 {
                int y = world.getPrecipitationHeight(new BlockPos(x, 0, z)).getY();
                //?} else
                /*int y = world.getPrecipitationHeight(x, z);*/
                if (y > best) {
                    best = y;
                    top = new int[]{x, y, z};
                }
            }
        }
        final double x = top[0], y = top[1], z = top[2];
        if (entity.world == world) {
            if (entity instanceof EntityPlayerMP) ((EntityPlayerMP) entity).connection.setPlayerLocation(x, y, z, 0.0F, 0.0F);
            else entity.setLocationAndAngles(x, y, z, 0.0F, 0.0F);
        } else {
            Travel.move(entity, world.provider.getDimension(), new Travel.Spot(world, x, y, z));
        }
        entity.motionY = 0.0;
        entity.onGround = true;
    }
}
