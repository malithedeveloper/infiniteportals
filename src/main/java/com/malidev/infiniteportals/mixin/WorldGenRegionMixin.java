package com.malidev.infiniteportals.mixin;

//? if >=26.2 {
/*import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.server.level.WorldGenRegion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^*
 * 26.2 logs an error for every block read during decoration more than a chunk from the decorated one. The snapshot
 * decorated within 8 chunks, and its templates read past their edges: command.com, 32 blocks wide at chunk 0, reads
 * the blocks beside its far edge in chunk 2. The read itself is unchanged; generated levels only skip the message.
 ^/
@Mixin(WorldGenRegion.class)
abstract class WorldGenRegionMixin {
    @Inject(method = "warnIfReadOutsideWriteZone", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$snapshotReach(int chunkX, int chunkZ, CallbackInfo ci) {
        if (GeneratedLevels.spec(((WorldGenRegion) (Object) this).getLevel()) != null) ci.cancel();
    }
}
*///?}
