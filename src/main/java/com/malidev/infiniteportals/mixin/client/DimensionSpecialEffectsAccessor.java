package com.malidev.infiniteportals.mixin.client;

//? if ((fabric && >=1.21.9 && <1.21.11) || (forge && <1.19) || <1.17) && >=1.16 {
/*import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(DimensionSpecialEffects.class)
public interface DimensionSpecialEffectsAccessor {
    @Accessor("EFFECTS")
    static Object2ObjectMap<ResourceLocation, DimensionSpecialEffects> infiniteportals$effects() {
        throw new AssertionError();
    }
}
*///?}
