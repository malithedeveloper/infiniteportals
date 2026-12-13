package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.Core;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.block.Block;
import net.minecraft.command.Commands;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.world.dimension.DimensionType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ModDimension;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStartingEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Minecraft 1.13.2 on Forge. That version flattened the blocks and rebuilt dimensions, world generation, commands and
 * networking, so it has this package of its own; its logic is the legacy package's.
 */
@Mod(Core.MOD_ID)
public final class FlattenedEntry {
    public FlattenedEntry() {
        IEventBus mod = FMLJavaModLoadingContext.get().getModEventBus();
        mod.addGenericListener(Block.class, FlattenedEntry::blocks);
        mod.addGenericListener(Item.class, SnapshotBlocks::items);
        mod.addGenericListener(TileEntityType.class, FlattenedEntry::blockEntities);
        mod.addGenericListener(ModDimension.class, FlattenedEntry::dimensions);
        Dimensions.init();
        MinecraftForge.EVENT_BUS.register(new Travel());
        MinecraftForge.EVENT_BUS.register(new SnapshotBlocks.Events());
        MinecraftForge.EVENT_BUS.addListener(FlattenedEntry::serverStarting);
        DistExecutor.runWhenOn(Dist.CLIENT, () -> FlattenedClient::init);
    }

    private static void blocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().register(NeitherPortal.BLOCK);
        SnapshotBlocks.blocks(event);
    }

    private static void blockEntities(RegistryEvent.Register<TileEntityType<?>> event) {
        event.getRegistry().register(NeitherPortalTile.TYPE);
    }

    private static void dimensions(RegistryEvent.Register<ModDimension> event) {
        event.getRegistry().register(Dimensions.MOD);
    }

    private static void serverStarting(FMLServerStartingEvent event) {
        // Forge 25 walks over its map of worlds while they tick, and a world loaded meanwhile breaks the walk. The game
        // loads the nether or the end as soon as an entity in a portal leaves for it, so those stay loaded.
        DimensionManager.keepLoaded(DimensionType.NETHER, true);
        DimensionManager.keepLoaded(DimensionType.THE_END, true);
        event.getCommandDispatcher().register(Commands.literal("warp").then(Commands.argument("text", StringArgumentType.greedyString())
            .executes(context -> Travel.warp(context.getSource(), StringArgumentType.getString(context, "text")))));
        if (SelfTest.ON) SelfTest.start(event.getServer());
    }
}
