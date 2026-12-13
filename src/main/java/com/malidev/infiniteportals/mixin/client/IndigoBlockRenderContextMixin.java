package com.malidev.infiniteportals.mixin.client;

//? if fabric && >=26.1 {
/*import com.malidev.infiniteportals.client.Tints;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^*
 * From 26.1 Fabric API's renderer draws all terrain in place of the game's block renderer. Same tint, applied where
 * it applies the biome color.
 ^/
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl", remap = false)
abstract class IndigoBlockRenderContextMixin {
    @Shadow private BlockState blockState;
    @Shadow private BlockPos pos;

    @Inject(method = "tintQuad", at = @At("TAIL"))
    private void infiniteportals$tint(MutableQuadView quad, CallbackInfo ci) {
        float[] tint = Tints.block(blockState, pos);
        if (tint != null) quad.multiplyColor(ARGB.colorFromFloat(1.0F, tint[0], tint[1], tint[2]));
    }
}
*///?} else if fabric {
import com.malidev.infiniteportals.client.Tints;
import net.fabricmc.fabric.impl.client.indigo.renderer.mesh.MutableQuadViewImpl;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.BlockRenderInfo;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric API's renderer draws every block of a chunk itself by default, so the vanilla hook in
 * {@link ModelBlockRendererMixin} never runs there. Same tint, applied where it applies the biome color.
 */
//? if >=1.21.5 {
/*@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.render.AbstractTerrainRenderContext", remap = false)
*///?} else if >=1.19.4 {
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.render.AbstractBlockRenderContext", remap = false)
//?} else {
/*@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.render.AbstractQuadRenderer", remap = false)
*///?}
abstract class IndigoBlockRenderContextMixin {
    @Shadow @Final protected BlockRenderInfo blockInfo;

    //? if >=1.21.4 {
    @Inject(method = "tintQuad", at = @At("TAIL"))
    private void infiniteportals$tint(MutableQuadViewImpl quad, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "colorizeQuad", at = @At("TAIL"))
    private void infiniteportals$tint(MutableQuadViewImpl quad, int colorIndex, CallbackInfo ci) {
    *///?}
        float[] tint = Tints.block(blockInfo.blockState, blockInfo.blockPos);
        if (tint == null) return;
        int factor = Tints.opaque(tint);
        //? if >=1.19.4 {
        for (int i = 0; i < 4; i++) quad.color(i, ARGB.multiply(factor, quad.color(i)));
        //?} else {
        /*for (int i = 0; i < 4; i++) quad.spriteColor(i, 0, ARGB.multiply(factor, quad.spriteColor(i, 0)));
        *///?}
    }
}
//?}
