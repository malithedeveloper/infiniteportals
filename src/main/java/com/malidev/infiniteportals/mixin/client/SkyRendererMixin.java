package com.malidev.infiniteportals.mixin.client;

// The sky has a renderer of its own from 1.21.2; before, see LevelRendererSkyMixin.
//? if >=1.21.2 {
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.client.GeneratedEffects;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Dimensions of the snapshot have their own sun and moon sizes and tints. */
@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
    private static InfiniteDimension infiniteportals$spec() {
        return GeneratedEffects.current();
    }

    @ModifyConstant(method = "renderSun", constant = @Constant(floatValue = 30.0F))
    private float infiniteportals$sun(float size) {
        InfiniteDimension spec = infiniteportals$spec();
        return spec != null ? spec.sunSize() : size;
    }

    //? if <1.21.9 {
    @ModifyConstant(method = "renderSun", constant = @Constant(floatValue = -30.0F))
    private float infiniteportals$sunOtherSide(float size) {
        InfiniteDimension spec = infiniteportals$spec();
        return spec != null ? -spec.sunSize() : size;
    }
    //?}

    @ModifyConstant(method = "renderMoon", constant = @Constant(floatValue = 20.0F))
    private float infiniteportals$moon(float size) {
        InfiniteDimension spec = infiniteportals$spec();
        return spec != null ? spec.moonSize() : size;
    }

    //? if >=1.21.11 {
    /*// The dimension type names the sky from 1.21.11. The snapshot drew the end's sky, or the normal sky in a natural
    // dimension, or none, where the fog color shows through.
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/dimension/DimensionType;skybox()Lnet/minecraft/world/level/dimension/DimensionType$Skybox;"))
    private net.minecraft.world.level.dimension.DimensionType.Skybox infiniteportals$skybox(net.minecraft.world.level.dimension.DimensionType.Skybox skybox) {
        InfiniteDimension spec = infiniteportals$spec();
        if (spec == null) return skybox;
        if (spec.isEndSky()) return net.minecraft.world.level.dimension.DimensionType.Skybox.END;
        return spec.isNatural() ? net.minecraft.world.level.dimension.DimensionType.Skybox.OVERWORLD : net.minecraft.world.level.dimension.DimensionType.Skybox.NONE;
    }
    *///?}

    //? if >=1.21.9 {
    /*// From 1.21.9 the sun and moon are scaled unit quads, and their color is a shader uniform.
    //? if >=26.3 {
    private static final String WRITE_TRANSFORM = "Lnet/minecraft/client/renderer/DynamicGpuData;writeTransform(Lorg/joml/Matrix4f;Lorg/joml/Vector4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;";
    //?} else if >=26.2 {
    private static final String WRITE_TRANSFORM = "Lnet/minecraft/client/renderer/DynamicUniforms;writeTransform(Lorg/joml/Matrix4f;Lorg/joml/Vector4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;";
    //?} else if >=1.21.11 {
    private static final String WRITE_TRANSFORM = "Lnet/minecraft/client/renderer/DynamicUniforms;writeTransform(Lorg/joml/Matrix4fc;Lorg/joml/Vector4fc;Lorg/joml/Vector3fc;Lorg/joml/Matrix4fc;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;";
    //?} else {
    private static final String WRITE_TRANSFORM = "Lnet/minecraft/client/renderer/DynamicUniforms;writeTransform(Lorg/joml/Matrix4fc;Lorg/joml/Vector4fc;Lorg/joml/Vector3fc;Lorg/joml/Matrix4fc;F)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;";
    //?}

    @ModifyArg(method = "renderSun", at = @At(value = "INVOKE", target = WRITE_TRANSFORM), index = 1)
    private org.joml.Vector4fc infiniteportals$sunTint(org.joml.Vector4fc color) {
        InfiniteDimension spec = infiniteportals$spec();
        return spec != null ? new org.joml.Vector4f(spec.sunTint()[0], spec.sunTint()[1], spec.sunTint()[2], color.w()) : color;
    }

    @ModifyArg(method = "renderMoon", at = @At(value = "INVOKE", target = WRITE_TRANSFORM), index = 1)
    private org.joml.Vector4fc infiniteportals$moonTint(org.joml.Vector4fc color) {
        InfiniteDimension spec = infiniteportals$spec();
        return spec != null ? new org.joml.Vector4f(spec.moonTint()[0], spec.moonTint()[1], spec.moonTint()[2], color.w()) : color;
    }
    *///?} else {
    @ModifyConstant(method = "renderMoon", constant = @Constant(floatValue = -20.0F))
    private float infiniteportals$moonOtherSide(float size) {
        InfiniteDimension spec = infiniteportals$spec();
        return spec != null ? -spec.moonSize() : size;
    }

    //? if >=1.21.4 {
    @Redirect(method = "renderSun", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;white(F)I"))
    private int infiniteportals$sunTint(float alpha) {
        InfiniteDimension spec = infiniteportals$spec();
        return spec != null ? ARGB.colorFromFloat(alpha, spec.sunTint()[0], spec.sunTint()[1], spec.sunTint()[2]) : ARGB.white(alpha);
    }

    @Redirect(method = "renderMoon", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;white(F)I"))
    private int infiniteportals$moonTint(float alpha) {
        InfiniteDimension spec = infiniteportals$spec();
        return spec != null ? ARGB.colorFromFloat(alpha, spec.moonTint()[0], spec.moonTint()[1], spec.moonTint()[2]) : ARGB.white(alpha);
    }
    //?} else {
    /*// Before 1.21.4 the color is the shader color, set first to the sun's or moon's and then back to white.
    @Redirect(method = "renderSun", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V", ordinal = 0))
    private void infiniteportals$sunTint(float red, float green, float blue, float alpha) {
        InfiniteDimension spec = infiniteportals$spec();
        float[] tint = spec != null ? spec.sunTint() : new float[] {red, green, blue};
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(tint[0], tint[1], tint[2], alpha);
    }

    @Redirect(method = "renderMoon", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V", ordinal = 0))
    private void infiniteportals$moonTint(float red, float green, float blue, float alpha) {
        InfiniteDimension spec = infiniteportals$spec();
        float[] tint = spec != null ? spec.moonTint() : new float[] {red, green, blue};
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(tint[0], tint[1], tint[2], alpha);
    }
    *///?}
    //?}
}
//?}
