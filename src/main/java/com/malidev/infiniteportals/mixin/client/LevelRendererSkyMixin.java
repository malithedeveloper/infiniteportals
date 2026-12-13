package com.malidev.infiniteportals.mixin.client;

//? if <1.21.2 {
/*import com.malidev.infiniteportals.client.GeneratedEffects;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Unique;

// Before 1.21.2 the level renderer draws the sky. Dimensions of the snapshot have their own sun and moon sizes and tints.
@Mixin(LevelRenderer.class)
abstract class LevelRendererSkyMixin {
    //? if <1.16 {
    // Before 1.16 the game drew the end's sky by the dimension's type; the snapshot asked the dimension.
    @Redirect(method = "renderSky", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/level/dimension/Dimension;getType()Lnet/minecraft/world/level/dimension/DimensionType;"))
    private net.minecraft.world.level.dimension.DimensionType infiniteportals$endSky(net.minecraft.world.level.dimension.Dimension dimension) {
        InfiniteDimension spec = GeneratedEffects.current();
        return spec != null && spec.isEndSky() ? net.minecraft.world.level.dimension.DimensionType.THE_END : dimension.getType();
    }
    //?}

    @ModifyConstant(method = "renderSky", constant = @Constant(floatValue = 30.0F))
    private float infiniteportals$sun(float size) {
        InfiniteDimension spec = GeneratedEffects.current();
        return spec != null ? spec.sunSize() : size;
    }

    @ModifyConstant(method = "renderSky", constant = @Constant(floatValue = 20.0F))
    private float infiniteportals$moon(float size) {
        InfiniteDimension spec = GeneratedEffects.current();
        return spec != null ? spec.moonSize() : size;
    }

    //? if >=1.17 {
    // The sun and moon share the shader color set right before the sun. The sun's tint goes there, the moon's in
    // front of the moon's texture.
    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V", ordinal = 2))
    private void infiniteportals$sunTint(float red, float green, float blue, float alpha) {
        InfiniteDimension spec = GeneratedEffects.current();
        float[] tint = spec != null ? spec.sunTint() : new float[] {red, green, blue};
        RenderSystem.setShaderColor(tint[0], tint[1], tint[2], alpha);
    }

    @Inject(method = "renderSky", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V", ordinal = 1))
    private void infiniteportals$moonTint(CallbackInfo ci) {
        InfiniteDimension spec = GeneratedEffects.current();
        if (spec == null) return;
        float[] tint = spec.moonTint();
        RenderSystem.setShaderColor(tint[0], tint[1], tint[2], RenderSystem.getShaderColor()[3]);
    }
    //?} else {
    // Before 1.17 the sun's color is the first set in the method and the moon's texture the second bound. The moon
    // keeps the sun's alpha, which the rain sets.
    @Unique private float infiniteportals$alpha;

    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;color4f(FFFF)V", ordinal = 0))
    private void infiniteportals$sunTint(float red, float green, float blue, float alpha) {
        infiniteportals$alpha = alpha;
        InfiniteDimension spec = GeneratedEffects.current();
        float[] tint = spec != null ? spec.sunTint() : new float[] {red, green, blue};
        RenderSystem.color4f(tint[0], tint[1], tint[2], alpha);
    }

    @Inject(method = "renderSky", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/texture/TextureManager;bind(Lnet/minecraft/resources/ResourceLocation;)V", ordinal = 1))
    private void infiniteportals$moonTint(CallbackInfo ci) {
        InfiniteDimension spec = GeneratedEffects.current();
        if (spec == null) return;
        float[] tint = spec.moonTint();
        RenderSystem.color4f(tint[0], tint[1], tint[2], infiniteportals$alpha);
    }
    //?}
}
*///?}
