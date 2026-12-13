package com.malidev.infiniteportals.mixin;

//? if >=1.16 {
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BaseFireBlock.class)
abstract class BaseFireBlockMixin {
    /** Fire lights nether portals in generated dimensions too. */
    @Inject(method = "inPortalDimension", at = @At("HEAD"), cancellable = true)
    private static void infiniteportals$generated(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (GeneratedLevels.isGenerated(level)) cir.setReturnValue(true);
    }
}
//?} else {
/*import com.malidev.infiniteportals.world.SnapshotDimension;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.dimension.Dimension;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FireBlock.class)
abstract class BaseFireBlockMixin {
    /^* Fire lights nether portals in generated dimensions too: there the game's test of the dimension sees the overworld. ^/
    @Redirect(method = "onPlace", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/level/dimension/Dimension;getType()Lnet/minecraft/world/level/dimension/DimensionType;"))
    private DimensionType infiniteportals$generated(Dimension dimension) {
        return dimension instanceof SnapshotDimension ? DimensionType.OVERWORLD : dimension.getType();
    }
}
*///?}
