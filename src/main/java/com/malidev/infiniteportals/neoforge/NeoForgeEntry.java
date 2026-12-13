/*!stonecutter-disabled
package com.malidev.infiniteportals.neoforge;

import com.malidev.infiniteportals.Content;
import com.malidev.infiniteportals.block.NeitherPortalBlock;
import com.malidev.infiniteportals.block.NeitherPortalBlockEntity;
import com.malidev.infiniteportals.client.GeneratedEffects;
import com.malidev.infiniteportals.command.WarpCommand;
import com.malidev.infiniteportals.core.Core;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Core.MOD_ID)
public final class NeoForgeEntry {
    public NeoForgeEntry(IEventBus bus, Dist dist) {
        // The event only registers the entries of the registry it is filling at the time.
        bus.addListener(RegisterEvent.class, event -> Content.register(event::register,
            //? if >=1.21.2 {
            block -> new BlockEntityType<>(NeitherPortalBlockEntity::new, block)));
            //?} else {
            /^block -> BlockEntityType.Builder.of(NeitherPortalBlockEntity::new, block).build(null)));
            ^///?}
        bus.addListener(BuildCreativeModeTabContentsEvent.class, event -> Content.fillTab(event.getTabKey(), event::accept));
        bus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(Content::setup));
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> WarpCommand.register(event.getDispatcher()));
        if (dist.isClient()) Client.register(bus);
    }

    /^* Kept apart so a dedicated server never loads a client class. ^/
    private static final class Client {
        static void register(IEventBus bus) {
            //? if >=26.1 {
            /^// The layer a block draws in follows its texture's transparency from 26.1.
            bus.addListener(RegisterColorHandlersEvent.BlockTintSources.class, event ->
                event.register(java.util.List.of(com.malidev.infiniteportals.client.Tints.PORTAL), NeitherPortalBlock.BLOCK));
            ^///?} else if >=1.21.6 {
            /^bus.addListener(FMLClientSetupEvent.class, event -> net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(NeitherPortalBlock.BLOCK, net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT));
            bus.addListener(RegisterColorHandlersEvent.Block.class, event ->
                event.register((state, level, pos, tint) -> NeitherPortalBlock.color(level, pos), NeitherPortalBlock.BLOCK));
            ^///?} else {
            bus.addListener(FMLClientSetupEvent.class, event -> net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(NeitherPortalBlock.BLOCK, net.minecraft.client.renderer.RenderType.translucent()));
            bus.addListener(RegisterColorHandlersEvent.Block.class, event ->
                event.register((state, level, pos, tint) -> NeitherPortalBlock.color(level, pos), NeitherPortalBlock.BLOCK));
            //?}
            // No dimension effects from 1.21.11: see GeneratedAttributes.
            //? if <1.21.11 {
            bus.addListener(net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent.class, event -> event.register(Content.id("generated"), new GeneratedEffects()));
            //?}
        }
    }
}
*/