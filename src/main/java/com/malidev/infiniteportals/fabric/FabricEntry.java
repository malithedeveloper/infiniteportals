package com.malidev.infiniteportals.fabric;

import com.malidev.infiniteportals.Content;
import com.malidev.infiniteportals.block.NeitherPortalBlockEntity;
import com.malidev.infiniteportals.command.WarpCommand;
import net.fabricmc.api.ModInitializer;
//? if >=1.19 {
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
//?} else {
/*import net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback;
*///?}
//? if >=26.1 {
/*import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
*///?} else if >=1.19.3 {
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
//?}
//? if >=1.19.3 {
import net.minecraft.world.item.CreativeModeTabs;
//?}
//? if >=1.17 {
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
//?}

public class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        //? if >=1.17 {
        Content.register(Content.DIRECT, block -> FabricBlockEntityTypeBuilder.create(NeitherPortalBlockEntity::new, block).build());
        //?} else {
        /*Content.register(Content.DIRECT, block -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(NeitherPortalBlockEntity::new, block).build(null));
        *///?}
        Content.setup();
        // Fabric API took the game's names for creative tabs with 26.1.
        //? if >=26.1 {
        /*CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(output -> Content.fillTab(CreativeModeTabs.BUILDING_BLOCKS, output::accept));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COLORED_BLOCKS).register(output -> Content.fillTab(CreativeModeTabs.COLORED_BLOCKS, output::accept));
        *///?} else if >=1.19.3 {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> Content.fillTab(CreativeModeTabs.BUILDING_BLOCKS, entries::accept));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COLORED_BLOCKS).register(entries -> Content.fillTab(CreativeModeTabs.COLORED_BLOCKS, entries::accept));
        //?}
        //? if >=1.19 {
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> WarpCommand.register(dispatcher));
        //?} else {
        /*CommandRegistrationCallback.EVENT.register((dispatcher, dedicated) -> WarpCommand.register(dispatcher));
        *///?}
    }
}
