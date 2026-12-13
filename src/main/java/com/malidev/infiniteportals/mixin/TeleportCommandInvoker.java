package com.malidev.infiniteportals.mixin;

// Before 1.21.2 the teleport takes a type that is private to the command; WarpCommand does its steps itself.
//? if >=1.21.2 {
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.LookAt;
import net.minecraft.server.commands.TeleportCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** /warp moves the player the way /tp does, as the snapshot's command did. */
@Mixin(TeleportCommand.class)
public interface TeleportCommandInvoker {
    @Invoker("performTeleport")
    static void infiniteportals$performTeleport(CommandSourceStack source, Entity entity, ServerLevel level, double x, double y, double z,
                                                Set<Relative> relative, float yRot, float xRot, LookAt lookAt) throws CommandSyntaxException {
        throw new AssertionError();
    }
}
//?}
