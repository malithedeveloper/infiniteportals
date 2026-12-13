package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.Core;
import net.minecraft.block.Block;
//? if >=1.10
import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;
//? if >=1.10
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Name and version come from mcmod.info, so they are written down once. */
@Mod(modid = Core.MOD_ID, useMetadata = true)
public final class LegacyEntry {
    @Mod.Instance
    static LegacyEntry instance;

    // Forge 1.10.2 and 1.11.2 fire the registry events before preInit, so the listeners are in place from the start.
    public LegacyEntry() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        //? if <1.9 {
        /*GameRegistry.registerBlock(NeitherPortal.BLOCK, null, "neither_portal");
        GameRegistry.registerTileEntity(NeitherPortalTile.class, Core.MOD_ID + ":neither_portal");
        *///?} else if <1.10 {
        /*GameRegistry.register(NeitherPortal.BLOCK);
        GameRegistry.registerTileEntity(NeitherPortalTile.class, Core.MOD_ID + ":neither_portal");
        *///?}
        //? if <1.10
        /*SnapshotBlocks.register();*/
        SnapshotBlocks.stats();
        if (event.getSide().isClient()) LegacyClient.preInit();
        Dimensions.init();
        MinecraftForge.EVENT_BUS.register(new Travel());
        MinecraftForge.EVENT_BUS.register(new SnapshotBlocks.Events());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (event.getSide().isClient()) LegacyClient.init();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        Dimensions.registerSaved();
        event.registerServerCommand(new WarpCommand());
        if (SelfTest.ON) SelfTest.start(event.getServer());
    }

    //? if >=1.10 {
    @SubscribeEvent
    public void blocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().register(NeitherPortal.BLOCK);
        GameRegistry.registerTileEntity(NeitherPortalTile.class, Core.MOD_ID + ":neither_portal");
        SnapshotBlocks.blocks(event);
    }

    @SubscribeEvent
    public void items(RegistryEvent.Register<Item> event) {
        SnapshotBlocks.items(event);
    }
    //?}

    @SubscribeEvent
    public void connected(FMLNetworkEvent.ServerConnectionFromClientEvent event) {
        Dimensions.sendAll(event.getManager());
    }
}
