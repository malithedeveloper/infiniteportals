package com.malidev.infiniteportals.mixin.client;

//? if >=26.1 {
/*import com.malidev.infiniteportals.client.Tints;
import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^* Block faces in the world take the dimension's extra tint on top of their biome color. ^/
@Mixin(ModelBlockRenderer.class)
abstract class ModelBlockRendererMixin {
    @Shadow @Final private QuadInstance quadInstance;

    @Inject(method = "putQuadWithTint", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/block/BlockQuadOutput;put(FFFLnet/minecraft/client/resources/model/geometry/BakedQuad;Lcom/mojang/blaze3d/vertex/QuadInstance;)V"))
    private void infiniteportals$tint(BlockQuadOutput output, float x, float y, float z, BlockAndTintGetter level, BlockState state, BlockPos pos,
                                      BakedQuad quad, CallbackInfo ci) {
        float[] tint = Tints.block(state, pos);
        //? if >=26.4 {
        /^if (tint != null) quadInstance.setColor(ARGB.multiply(quadInstance.getColor(), ARGB.colorFromFloat(1.0F, tint[0], tint[1], tint[2])));
        ^///?} else {
        if (tint != null) quadInstance.multiplyColor(ARGB.colorFromFloat(1.0F, tint[0], tint[1], tint[2]));
        //?}
    }
}
*///?} else {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.malidev.infiniteportals.client.Tints;
//? if >=1.15 {
import com.mojang.blaze3d.vertex.PoseStack;
//?}
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Block faces in the world take the dimension's extra tint on top of their biome color. */
@Mixin(ModelBlockRenderer.class)
abstract class ModelBlockRendererMixin {
    //? if >=1.21.11 {
    /*// 1.21.11 dropped the last argument, whether the quad's own alpha counts.
    @WrapOperation(method = "putQuadData", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBulkData(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;[FFFFF[II)V"))
    private void infiniteportals$tint(VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, float[] brightness, float red, float green, float blue,
                                      float alpha, int[] lights, int overlay, Operation<Void> original, @Local(argsOnly = true) BlockState state,
                                      @Local(argsOnly = true) BlockPos pos) {
        float[] tint = Tints.block(state, pos);
        if (tint != null) {
            red *= tint[0];
            green *= tint[1];
            blue *= tint[2];
        }
        original.call(consumer, pose, quad, brightness, red, green, blue, alpha, lights, overlay);
    }
    *///?} else if >=1.20.5 {
    @WrapOperation(method = "putQuadData", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBulkData(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;[FFFFF[IIZ)V"))
    private void infiniteportals$tint(VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, float[] brightness, float red, float green, float blue,
                                      float alpha, int[] lights, int overlay, boolean readAlpha, Operation<Void> original, @Local(argsOnly = true) BlockState state,
                                      @Local(argsOnly = true) BlockPos pos) {
        float[] tint = Tints.block(state, pos);
        if (tint != null) {
            red *= tint[0];
            green *= tint[1];
            blue *= tint[2];
        }
        original.call(consumer, pose, quad, brightness, red, green, blue, alpha, lights, overlay, readAlpha);
    }
    //?} else if >=1.15 {
    /*// Before 1.20.5 the quad has no alpha factor.
    @WrapOperation(method = "putQuadData", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBulkData(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;[FFFF[IIZ)V"))
    private void infiniteportals$tint(VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, float[] brightness, float red, float green, float blue,
                                      int[] lights, int overlay, boolean readAlpha, Operation<Void> original, @Local(argsOnly = true) BlockState state,
                                      @Local(argsOnly = true) BlockPos pos) {
        float[] tint = Tints.block(state, pos);
        if (tint != null) {
            red *= tint[0];
            green *= tint[1];
            blue *= tint[2];
        }
        original.call(consumer, pose, quad, brightness, red, green, blue, lights, overlay, readAlpha);
    }
    *///?} else {
    /*// Before 1.15 a face's color was set corner by corner: always when smooth lit, else only on faces with a biome color.
    @WrapOperation(method = {"renderModelFaceAO", "renderModelFaceFlat"}, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferBuilder;faceTint(FFFI)V"))
    private void infiniteportals$tint(VertexConsumer buffer, float red, float green, float blue, int corner, Operation<Void> original,
                                      @Local(argsOnly = true) BlockState state, @Local(argsOnly = true) BlockPos pos) {
        float[] tint = Tints.block(state, pos);
        if (tint != null) {
            red *= tint[0];
            green *= tint[1];
            blue *= tint[2];
        }
        original.call(buffer, red, green, blue, corner);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "renderModelFaceFlat", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/vertex/BufferBuilder;putBulkData([I)V", shift = At.Shift.AFTER))
    private void infiniteportals$untinted(net.minecraft.world.level.BlockAndTintGetter level, BlockState state, BlockPos pos, int light, boolean checkSides, VertexConsumer buffer,
                                          java.util.List<BakedQuad> quads, java.util.BitSet shape, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci,
                                          @Local BakedQuad quad) {
        if (quad.isTinted()) return;
        float[] tint = Tints.block(state, pos);
        if (tint != null) for (int corner = 4; corner > 0; corner--) buffer.faceTint(tint[0], tint[1], tint[2], corner);
    }
    *///?}
}
//?}
