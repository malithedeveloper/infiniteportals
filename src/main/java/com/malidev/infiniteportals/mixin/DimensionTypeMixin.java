package com.malidev.infiniteportals.mixin;

//? if <1.16 {
/*import com.malidev.infiniteportals.core.Portals;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * Before 1.16 the game knew a dimension by its type's number and name. As in the snapshot, the type of a generated
 * dimension exists as soon as its number or name comes up, on the server and on clients; the types stay out of the
 * registry, which would make room for every number up to the highest.
 ^/
@Mixin(DimensionType.class)
abstract class DimensionTypeMixin {
    @Inject(method = "getById", at = @At("RETURN"), cancellable = true)
    private static void infiniteportals$byId(int id, CallbackInfoReturnable<DimensionType> cir) {
        // The game counts from -1: the number it hands out is one less than the snapshot's.
        if (cir.getReturnValue() == null && id >= 0 && Portals.isGenerated(id + 1)) cir.setReturnValue(GeneratedLevels.key(id + 1));
    }

    @Inject(method = "getByName", at = @At("RETURN"), cancellable = true)
    private static void infiniteportals$byName(ResourceLocation name, CallbackInfoReturnable<DimensionType> cir) {
        if (cir.getReturnValue() == null) infiniteportals$named(name, cir);
    }

    @Inject(method = "of", at = @At("RETURN"), cancellable = true)
    private static void infiniteportals$read(com.mojang.datafixers.Dynamic<?> data, CallbackInfoReturnable<DimensionType> cir) {
        if (cir.getReturnValue() == null) infiniteportals$named(new ResourceLocation(data.asString("")), cir);
    }

    private static void infiniteportals$named(ResourceLocation name, CallbackInfoReturnable<DimensionType> cir) {
        int id = Portals.parse(name.getNamespace(), name.getPath());
        if (id >= 0 && Portals.isGenerated(id)) cir.setReturnValue(GeneratedLevels.key(id));
    }

    @Inject(method = "getName", at = @At("HEAD"), cancellable = true)
    private static void infiniteportals$name(DimensionType type, CallbackInfoReturnable<ResourceLocation> cir) {
        int id = GeneratedLevels.id(type);
        if (id >= 0 && Portals.isGenerated(id)) cir.setReturnValue(new ResourceLocation(Portals.NAMESPACE, Integer.toString(id)));
    }

    @Inject(method = "serialize", at = @At("HEAD"), cancellable = true)
    private <T> void infiniteportals$write(com.mojang.datafixers.types.DynamicOps<T> ops, CallbackInfoReturnable<T> cir) {
        int id = GeneratedLevels.id((DimensionType) (Object) this);
        if (id >= 0 && Portals.isGenerated(id)) cir.setReturnValue(ops.createString(Portals.NAMESPACE + ":" + id));
    }
}
*///?}
