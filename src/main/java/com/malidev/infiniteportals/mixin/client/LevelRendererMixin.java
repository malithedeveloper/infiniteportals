package com.malidev.infiniteportals.mixin.client;

//? if >=1.21.6 && <1.21.11 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.malidev.infiniteportals.client.GeneratedEffects;
import com.malidev.infiniteportals.core.InfiniteDimension;
import java.util.Optional;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// From 1.21.6 the dimension type holds the cloud height. The snapshot drew clouds only in natural dimensions.
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @ModifyExpressionValue(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;cloudHeight()Ljava/util/Optional;"))
    private Optional<Integer> infiniteportals$clouds(Optional<Integer> height) {
        InfiniteDimension dimension = GeneratedEffects.current();
        if (dimension == null) return height;
        return dimension.isNatural() ? Optional.of((int) dimension.cloudHeight()) : Optional.empty();
    }
}
*///?}
