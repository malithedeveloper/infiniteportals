package com.malidev.infiniteportals.fabric;

import com.malidev.infiniteportals.Content;
import com.malidev.infiniteportals.block.NeitherPortalBlock;
import com.malidev.infiniteportals.client.GeneratedEffects;
import net.fabricmc.api.ClientModInitializer;

public class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        //? if >=26.1 {
        /*net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(com.malidev.infiniteportals.client.Tints.PORTAL), NeitherPortalBlock.BLOCK);
        *///?} else if >=1.21.6 {
        /*net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlock(NeitherPortalBlock.BLOCK, net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT);
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> NeitherPortalBlock.color(level, pos), NeitherPortalBlock.BLOCK);
        *///?} else if >=1.15 {
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(NeitherPortalBlock.BLOCK, net.minecraft.client.renderer.RenderType.translucent());
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> NeitherPortalBlock.color(level, pos), NeitherPortalBlock.BLOCK);
        //?} else {
        /*// Before 1.15 the block names its own layer; the nether portal's is translucent.
        net.fabricmc.fabric.api.client.render.ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> NeitherPortalBlock.color(level, pos), NeitherPortalBlock.BLOCK);
        *///?}
        //? if >=1.21.11 {
        /*// No dimension effects from 1.21.11: see GeneratedAttributes.
        *///?} else if >=1.21.9 {
        /*// Fabric API dropped its registry for these; the game's own map takes them as well.
        com.malidev.infiniteportals.mixin.client.DimensionSpecialEffectsAccessor.infiniteportals$effects().put(Content.id("generated"), new GeneratedEffects());
        *///?} else if >=1.17 {
        net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry.registerDimensionEffects(Content.id("generated"), new GeneratedEffects());
        //?} else if >=1.16 {
        /*// Fabric API for 1.16 has no registry for these yet; before 1.16 the dimension itself had them.
        com.malidev.infiniteportals.mixin.client.DimensionSpecialEffectsAccessor.infiniteportals$effects().put(Content.id("generated"), new GeneratedEffects());
        *///?}
    }
}
