package com.malidev.infiniteportals.mixin.client;

//? if >=26.1 {
/*import com.malidev.infiniteportals.client.GeneratedEffects;
import com.malidev.infiniteportals.client.LightmapChange;
import com.malidev.infiniteportals.core.InfiniteDimension;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^*
 * From 26.1 the game's lightmap has its own formula and colours, so generated dimensions get the snapshot's whole
 * lightmap instead, drawn over the game's after each update.
 ^/
@Mixin(Lightmap.class)
abstract class LightTextureMixin {
    //? if >=26.3 {
    @Shadow @Final private com.mojang.renderpearl.api.textures.GpuTexture texture;
    //?} else {
    @Shadow @Final private com.mojang.blaze3d.textures.GpuTexture texture;
    //?}

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V"))
    private void infiniteportals$snapshot(LightmapRenderState state, CallbackInfo ci) {
        InfiniteDimension dimension = GeneratedEffects.current();
        if (dimension == null) return;
        // The game's block factor is its flicker plus 1.4; the snapshot's was the flicker plus 1.5.
        byte[] pixels = dimension.lightmap(state.skyFactor, new float[] {state.skyLightColor.x(), state.skyLightColor.y(), state.skyLightColor.z()},
            state.blockFactor + 0.1F, state.nightVisionEffectIntensity, state.bossOverlayWorldDarkening, state.darknessEffectScale, state.brightness);
        //? if >=26.3 {
        // 26.3 may draw with Vulkan, so the pixels go through the game's own texture upload.
        java.nio.ByteBuffer buffer = org.lwjgl.system.MemoryUtil.memAlloc(pixels.length);
        try {
            buffer.put(pixels).flip();
            com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, buffer, 0, 0, 0, 0, 16, 16);
        } finally {
            org.lwjgl.system.MemoryUtil.memFree(buffer);
        }
        //?} else {
        LightmapChange.replace(((com.mojang.blaze3d.opengl.GlTexture) texture).glId(), pixels);
        //?}
    }
}
*///?} else {
import com.malidev.infiniteportals.client.GeneratedEffects;
import com.malidev.infiniteportals.client.LightmapChange;
import com.malidev.infiniteportals.core.InfiniteDimension;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
abstract class LightTextureMixin {
    //? if >=1.21.5 {
    /*@Shadow @Final private com.mojang.blaze3d.textures.GpuTexture texture;
    *///?} else if >=1.21.2 {
    @Shadow @Final private com.mojang.blaze3d.pipeline.TextureTarget target;
    //?} else {
    /*@Shadow @Final private net.minecraft.client.renderer.texture.DynamicTexture lightTexture;
    *///?}

    /** The lightmap shader gets the dimension's own ambient light; its brightness curve is the snapshot's. */
    //? if >=1.19 {
    //? if >=1.21.2 {
    @Redirect(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;ambientLight()F"))
    private float infiniteportals$ambient(DimensionType type) {
    //?} else {
    /*// Before 1.21.2 the lightmap is made on the CPU, and its brightness curve reads the ambient light.
    @Redirect(method = "getBrightness", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;ambientLight()F"))
    private static float infiniteportals$ambient(DimensionType type) {
    *///?}
        InfiniteDimension dimension = GeneratedEffects.current();
        return dimension != null ? dimension.ambientLight() : type.ambientLight();
    }
    //?} else if >=1.16 {
    /*// Before 1.19 the curve is the dimension type's own table; before 1.16 the dimension's, see SnapshotDimension.
    @Redirect(method = "getBrightness", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;brightness(I)F"))
    private float infiniteportals$brightness(DimensionType type, int light) {
        InfiniteDimension dimension = GeneratedEffects.current();
        return dimension != null ? dimension.brightness()[light] : type.brightness(light);
    }
    *///?}

    /** After the shader drew the lightmap. */
    @Inject(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V"))
    private void infiniteportals$change(float partialTick, CallbackInfo ci) {
        if (!GeneratedEffects.changesLightmap()) return;
        //? if >=1.21.5 {
        /*LightmapChange.apply(GeneratedEffects.current(), ((com.mojang.blaze3d.opengl.GlTexture) texture).glId());
        *///?} else if >=1.21.2 {
        LightmapChange.apply(GeneratedEffects.current(), target.getColorTextureId());
        //?} else {
        /*LightmapChange.apply(GeneratedEffects.current(), lightTexture.getId());
        *///?}
    }
}
//?}
