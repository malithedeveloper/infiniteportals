/*!stonecutter-disabled
package com.malidev.infiniteportals.forge;

import com.malidev.infiniteportals.Content;
import com.malidev.infiniteportals.block.NeitherPortalBlock;
import com.malidev.infiniteportals.block.NeitherPortalBlockEntity;
import com.malidev.infiniteportals.client.GeneratedEffects;
import com.malidev.infiniteportals.command.WarpCommand;
import com.malidev.infiniteportals.core.Core;
import net.minecraft.world.level.block.entity.BlockEntityType;
//? if >=1.19 {
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
//?} else {
/^import net.minecraftforge.client.event.ColorHandlerEvent;
^///?}
//? if >=1.16 {
import net.minecraftforge.event.RegisterCommandsEvent;
//?}
//? if >=1.20 {
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
//?}
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
//? if >=1.19 {
import net.minecraftforge.registries.RegisterEvent;
//?} else {
/^import net.minecraftforge.event.RegistryEvent;
^///?}
//? if >=1.21.6 {
/^import net.minecraftforge.eventbus.api.bus.BusGroup;
^///?} else {
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
//?}

@Mod(Core.MOD_ID)
public final class ForgeEntry {
    //? if <1.20.3 {
    /^// Forge before 1.20.4 calls a constructor without arguments. Forge 47.4 (Minecraft 1.20.1) takes the one below
    // when there is one; NeoForge for 1.20.1 does not.
    public ForgeEntry() {
        this(FMLJavaModLoadingContext.get());
    }
    ^///?}

    public ForgeEntry(FMLJavaModLoadingContext context) {
        //? if <1.15 {
        /^// Forge 28 has no Mixin; MixinBootstrap brings it. Without it none of the mod's changes to the game would apply.
        try {
            Class.forName("org.spongepowered.asm.mixin.Mixins");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Infinite Portals Port needs MixinBootstrap on Forge for Minecraft 1.14.4: https://modrinth.com/mod/mixinbootstrap", e);
        }
        ^///?}
        // Forge 56 (Minecraft 1.21.6) gave every event a bus of its own.
        //? if >=1.21.6 {
        /^BusGroup bus = context.getModBusGroup();
        RegisterEvent.getBus(bus).addListener(ForgeEntry::register);
        // Forge 60 (Minecraft 1.21.10) moved the creative tab event to the game's bus.
        //? if >=1.21.10 {
        BuildCreativeModeTabContentsEvent.BUS.addListener(event -> Content.fillTab(event.getTabKey(), event::accept));
        //?} else {
        BuildCreativeModeTabContentsEvent.getBus(bus).addListener(event -> Content.fillTab(event.getTabKey(), event::accept));
        //?}
        FMLCommonSetupEvent.getBus(bus).addListener(event -> event.enqueueWork(Content::setup));
        RegisterCommandsEvent.BUS.addListener(event -> WarpCommand.register(event.getDispatcher()));
        ^///?} else {
        IEventBus bus = context.getModEventBus();
        //? if >=1.19 {
        bus.addListener(ForgeEntry::register);
        //?} else {
        /^// Forge 40 fires one event for each of its registries.
        bus.addGenericListener(net.minecraft.world.level.block.Block.class, (RegistryEvent.Register<net.minecraft.world.level.block.Block> event) -> register(event));
        bus.addGenericListener(BlockEntityType.class, (RegistryEvent.Register<BlockEntityType<?>> event) -> register(event));
        bus.addGenericListener(net.minecraft.world.item.Item.class, (RegistryEvent.Register<net.minecraft.world.item.Item> event) -> register(event));
        // Biomes were registered like blocks: the snapshot's three before 1.16, and the slots of its generated ones.
        bus.addGenericListener(net.minecraft.world.level.biome.Biome.class, (RegistryEvent.Register<net.minecraft.world.level.biome.Biome> event) -> register(event));
        ^///?}
        // From 1.19.3 the creative tabs are filled through an event.
        //? if >=1.20 {
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> Content.fillTab(event.getTabKey(), event::accept));
        //?} else if >=1.19.3 {
        /^bus.addListener((net.minecraftforge.event.CreativeModeTabEvent.BuildContents event) -> Content.fillTab(event.getTab(), event::accept));
        ^///?}
        //? if >=1.16 {
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(Content::setup));
        //?} else {
        /^bus.addListener((FMLCommonSetupEvent event) -> net.minecraftforge.fml.DeferredWorkQueue.runLater(Content::setup));
        ^///?}
        //? if >=1.16 {
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> WarpCommand.register(event.getDispatcher()));
        //?} else {
        /^// Before 1.16 commands were registered as the server started.
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.fml.event.server.FMLServerStartingEvent event) -> WarpCommand.register(event.getCommandDispatcher()));
        ^///?}
        //?}
        if (FMLEnvironment.dist.isClient()) Client.register(bus);
    }

    //? if >=1.19 {
    /^* The event only registers the entries of the registry it is filling at the time. ^/
    private static void register(RegisterEvent event) {
        //? if >=1.21.2 {
        Content.register(event::register, block -> new BlockEntityType<>(NeitherPortalBlockEntity::new, java.util.Set.of(block)));
        //?} else {
        /^Content.register(event::register, block -> BlockEntityType.Builder.of(NeitherPortalBlockEntity::new, block).build(null));
        ^///?}
    }
    //?} else {
    /^// Each event registers the entries of its own registry. Forge 40 leaves the game's other registries to mods,
    // which fill them while the blocks register.
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(RegistryEvent.Register<?> event) {
        boolean blocks = event.getRegistry() == net.minecraftforge.registries.ForgeRegistries.BLOCKS;
        Content.register(new Content.Registrar() {
            @Override
            //? if >=1.16 {
            public <T> void register(net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> registry, net.minecraft.resources.ResourceLocation id,
                                     java.util.function.Supplier<T> value) {
                net.minecraft.resources.ResourceLocation name = registry.location();
            //?} else {
            /^public <T> void register(net.minecraft.core.Registry<T> registry, net.minecraft.resources.ResourceLocation id, java.util.function.Supplier<T> value) {
                net.minecraft.resources.ResourceLocation name = net.minecraft.core.Registry.REGISTRY.getKey((net.minecraft.core.WritableRegistry) registry);
            ^///?}
                if (name.equals(event.getRegistry().getRegistryName()))
                    ((net.minecraftforge.registries.IForgeRegistry) event.getRegistry()).register((net.minecraftforge.registries.IForgeRegistryEntry) ((net.minecraftforge.registries.IForgeRegistryEntry) value.get()).setRegistryName(id));
                else if (blocks && net.minecraftforge.registries.RegistryManager.ACTIVE.getRegistry(name) == null)
                    net.minecraft.core.Registry.register((net.minecraft.core.Registry) net.minecraft.core.Registry.REGISTRY.get(name), id, value.get());
            }
        }, block -> BlockEntityType.Builder.of(NeitherPortalBlockEntity::new, block).build(null));
    }
    ^///?}

    /^* Kept apart so a dedicated server never loads a client class. ^/
    private static final class Client {
        //? if >=1.21.6 {
        /^static void register(BusGroup bus) {
            // The layer a block draws in follows its texture's transparency from 26.1.
            //? if <26.1 {
            FMLClientSetupEvent.getBus(bus).addListener(event ->
                net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(NeitherPortalBlock.BLOCK, net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT));
            //?}
            //? if >=26.1 {
            RegisterColorHandlersEvent.Block.BUS.addListener(Client::colors);
            //?} else {
            RegisterColorHandlersEvent.Block.getBus(bus).addListener(Client::colors);
            //?}
            //? if <1.21.11 {
            net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent.getBus(bus).addListener(Client::effects);
            //?}
        }
        ^///?} else {
        static void register(IEventBus bus) {
            // Before 1.15 the block names its own layer; the nether portal's is translucent.
            //? if >=1.15 {
            bus.addListener((FMLClientSetupEvent event) ->
                net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(NeitherPortalBlock.BLOCK, net.minecraft.client.renderer.RenderType.translucent()));
            //?}
            bus.addListener(Client::colors);
            //? if >=1.19 {
            bus.addListener(Client::effects);
            //?} else if >=1.16 {
            /^// Forge 40 has no event for these; the game's own map takes them. Before 1.16 the dimension had them.
            com.malidev.infiniteportals.mixin.client.DimensionSpecialEffectsAccessor.infiniteportals$effects().put(Content.id("generated"), new GeneratedEffects());
            ^///?}
        }
        //?}

        //? if >=1.19 {
        private static void colors(RegisterColorHandlersEvent.Block event) {
        //?} else {
        /^private static void colors(ColorHandlerEvent.Block event) {
        ^///?}
            //? if >=26.1 {
            /^event.register(java.util.List.of(com.malidev.infiniteportals.client.Tints.PORTAL), NeitherPortalBlock.BLOCK);
            ^///?} else if >=1.19 {
            event.register((state, level, pos, tint) -> NeitherPortalBlock.color(level, pos), NeitherPortalBlock.BLOCK);
            //?} else {
            /^event.getBlockColors().register((state, level, pos, tint) -> NeitherPortalBlock.color(level, pos), NeitherPortalBlock.BLOCK);
            ^///?}
        }

        // No dimension effects from 1.21.11: see GeneratedAttributes.
        //? if >=1.19 && <1.21.11 {
        private static void effects(net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent event) {
            event.register(Content.id("generated"), new GeneratedEffects());
        }
        //?}
    }
}
*/