package com.malidev.infiniteportals.mixin.client;

//? if >=1.21.2 {
import com.llamalad7.mixinextras.sugar.Local;
import com.malidev.infiniteportals.client.EntityTint;
import com.malidev.infiniteportals.client.Tints;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The model of a living entity takes the dimension's extra tint; its layers (armor, saddles) do not, as in the snapshot. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void infiniteportals$remember(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        ((EntityTint) state).infiniteportals$setTint(Tints.entity(entity.getType(), entity.blockPosition()));
    }

    //? if >=26.1 {
    /*@com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getModelTint(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)I"))
    *///?} else if >=1.21.9 {
    /*// Entities are submitted, not drawn, from 1.21.9; the model's color still starts from getModelTint.
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getModelTint(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)I"))
    *///?} else {
    @ModifyArg(method = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"), index = 4)
    //?}
    private int infiniteportals$tint(int color, @Local(argsOnly = true) LivingEntityRenderState state) {
        return ARGB.multiply(color, ((EntityTint) state).infiniteportals$tint());
    }
}
//?} else {
/*import com.llamalad7.mixinextras.sugar.Local;
import com.malidev.infiniteportals.client.Tints;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// The model of a living entity takes the dimension's extra tint; its layers (armor, saddles) do not, as in the snapshot.
// Before 1.21.2 the renderer draws straight from the entity.
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    //? if >=1.21 {
    @ModifyArg(method = RENDER, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"), index = 4)
    private int infiniteportals$tint(int color, @Local(argsOnly = true) LivingEntity entity) {
        return ARGB.multiply(color, Tints.entity(entity.getType(), entity.blockPosition()));
    }
    //?} else if >=1.15 {
    // Before 1.21 the model takes red, green, blue and alpha as floats.
    private static final String RENDER_TO_BUFFER = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V";

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 4)
    private float infiniteportals$red(float red, @Local(argsOnly = true) LivingEntity entity) {
        return red * infiniteportals$factor(entity, 0);
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 5)
    private float infiniteportals$green(float green, @Local(argsOnly = true) LivingEntity entity) {
        return green * infiniteportals$factor(entity, 1);
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 6)
    private float infiniteportals$blue(float blue, @Local(argsOnly = true) LivingEntity entity) {
        return blue * infiniteportals$factor(entity, 2);
    }

    // ponytail: looks the tint up once per channel; one lookup per entity if this ever shows in a profile.
    private static float infiniteportals$factor(LivingEntity entity, int channel) {
        float[] tint = Tints.entityFactors(entity.getType(), entity.blockPosition());
        return tint == null ? 1.0F : tint[channel];
    }
    //?} else {
    // Before 1.15 the model drew with the GL color: the tint is set around it and taken off for the layers. Invisible
    // entities keep their see-through color.
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "renderModel", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/model/EntityModel;render(Lnet/minecraft/world/entity/Entity;FFFFFF)V"))
    private void infiniteportals$tint(net.minecraft.client.model.EntityModel<?> model, net.minecraft.world.entity.Entity entity, float limbSwing, float limbSwingAmount,
                                      float age, float headYaw, float headPitch, float scale, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        float[] tint = entity.isInvisible() ? null : Tints.entityFactors(entity.getType(), entity.blockPosition());
        if (tint != null) com.mojang.blaze3d.platform.GlStateManager.color4f(tint[0], tint[1], tint[2], 1.0F);
        original.call(model, entity, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale);
        if (tint != null) com.mojang.blaze3d.platform.GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
    //?}
}
*///?}
