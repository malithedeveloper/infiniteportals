package com.malidev.infiniteportals.mixin;

// Before 1.15 the exit portal search looked at blocks, which generates the chunks it reads in full anyway.
//? if >=1.15 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PoiManager.class)
abstract class PoiManagerMixin {
    /**
     * The snapshot's requirePortalGen: where a dimension asks for it, a portal search generates the chunks it looks at
     * in full, then registers the portals those chunks were generated with. The snapshot did that by running the chunk
     * tasks, where it queued such updates; this version queues them on the server, so the chunk's sections are read
     * the way a chunk loaded from disk is. The target is the lambda in ensureLoadedAndValid that loads each chunk, the
     * only call of this getChunk in the class; lambdas have a different name under every loader, hence the wildcard.
     */
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/LevelReader;getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;)Lnet/minecraft/world/level/chunk/ChunkAccess;"))
    private static ChunkAccess infiniteportals$generate(LevelReader level, int x, int z, ChunkStatus status, Operation<ChunkAccess> original) {
        InfiniteDimension dimension = level instanceof ServerLevel ? GeneratedLevels.spec((ServerLevel) level) : null;
        if (dimension == null || !dimension.requirePortalGen()) return original.call(level, x, z, status);
        original.call(level, x, z, ChunkStatus.FEATURES);
        ChunkAccess chunk = original.call(level, x, z, ChunkStatus.FULL);
        PoiManager poi = ((ServerLevel) level).getPoiManager();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            //? if >=1.20 {
            poi.checkConsistencyWithBlocks(SectionPos.of(chunk.getPos(), chunk.getSectionYFromSectionIndex(i)), sections[i]);
            //?} else if >=1.19.3 {
            /*// Before 1.20 the section knows its own height.
            poi.checkConsistencyWithBlocks(chunk.getPos(), sections[i]);
            *///?} else {
            /*// 1.19.2 checks sections against a copy of the state map taken before any type was registered, so its check
            // finds nothing; this adds what the check would.
            LevelChunkSection section = sections[i];
            SectionPos.of(chunk.getPos(), SectionPos.blockToSectionCoord(section.bottomBlockY())).blocksInside().forEach(pos ->
                net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15))
                    .ifPresent(type -> { if (!poi.getType(pos).isPresent()) poi.add(pos, type); }));
            *///?}
        }
        return chunk;
    }
}
//?}
