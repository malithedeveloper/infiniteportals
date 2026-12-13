package com.malidev.infiniteportals.world;

import com.malidev.infiniteportals.core.SnapshotData;
import com.malidev.infiniteportals.core.gen.BlockStates;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The snapshot drew random blocks from lists it made of the game's blocks. A game newer than the snapshot has blocks
 * the snapshot never saw; they join the lists here by the snapshot's own rules, after the snapshot's blocks. Its newer
 * entity types join the list a generated biome's mobs come from the same way. Only the game's own count, so other mods
 * change no world.
 */
public final class NewerBlocks {
    private NewerBlocks() {}

    /** Call once at startup, before any dimension is made; versions older than the snapshot add nothing. */
    public static void add() {
        //? if >=1.16 {
        Set<Block> snapshot = new HashSet<Block>();
        for (String line : SnapshotData.terrainBlocks()) snapshot.add(GeneratedChunkGenerator.state(BlockStates.id(line.substring(0, line.indexOf(' ')))).getBlock());
        for (Block block : BuiltInRegistries.BLOCK) {
            String name = BuiltInRegistries.BLOCK.getKey(block).toString();
            if (!name.startsWith("minecraft:") || snapshot.contains(block)) continue;
            BlockState state = block.defaultBlockState();
            List<String> states = new ArrayList<String>();
            states.add(GeneratedChunkGenerator.remember(state));
            for (BlockState other : block.getStateDefinition().getPossibleStates()) if (other != state) states.add(GeneratedChunkGenerator.remember(other));
            boolean stable = !unstable(block) && !(block instanceof EntityBlock);
            boolean safe = stable && !PoiTypes.forState(state).isPresent();
            // 26.3 folds blocksMotion into isSolid; it only differed for cobwebs and bamboo saplings, both the snapshot's.
            //? if >=26.3 {
            /*boolean motion = state.isSolid();
            *///?} else if >=1.20 {
            boolean motion = state.blocksMotion();
            //?} else
            /*boolean motion = state.getMaterial().blocksMotion();*/
            SnapshotData.addBlock(name, states, state.isAir(), motion, BuiltInRegistries.FLUID.getKey(state.getFluidState().getType()).toString(), stable, safe,
                safe && !block.hasDynamicShape() && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        }
        Set<String> snapshotTypes = new HashSet<String>(SnapshotData.ENTITY_TYPES);
        for (net.minecraft.world.entity.EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            if (name.startsWith("minecraft:") && !snapshotTypes.contains(name)) SnapshotData.ENTITY_TYPES.add(name);
        }
        //?}
    }

    //? if >=1.16 {
    /** The snapshot's {@code Block.isUnstable}: these classes and their subclasses said yes. */
    private static boolean unstable(Block b) {
        return b instanceof AbstractBannerBlock || b instanceof BambooSaplingBlock || b instanceof BaseCoralPlantTypeBlock || b instanceof BaseCoralWallFanBlock
            || b instanceof BasePressurePlateBlock || b instanceof BaseRailBlock || b instanceof BellBlock || b instanceof BubbleColumnBlock || b instanceof CactusBlock
            || b instanceof CakeBlock || b instanceof ChorusFlowerBlock || b instanceof ChorusPlantBlock || b instanceof CocoaBlock || b instanceof DiodeBlock
            || b instanceof DoorBlock || b instanceof FaceAttachedHorizontalDirectionalBlock || b instanceof FallingBlock || b instanceof FireBlock || b instanceof KelpBlock
            || b instanceof LadderBlock || b instanceof MushroomBlock || b instanceof ScaffoldingBlock
            || b instanceof SignBlock || b instanceof SnowLayerBlock || b instanceof SugarCaneBlock || b instanceof TorchBlock || b instanceof VineBlock
            || b instanceof WoolCarpetBlock
            //? if >=26.3 {
            /*|| b instanceof RedstoneWireBlock
            *///?} else
            || b instanceof RedStoneWireBlock
            //? if >=1.17 {
            || b instanceof LanternBlock
            //?} else
            /*|| b instanceof Lantern*/
            //? if >=1.21.5 {
            /*|| b instanceof VegetationBlock*/
            //?} else
            || b instanceof BushBlock
            //? if >=1.19.3 {
            || b instanceof BambooStalkBlock;
            //?} else
            /*|| b instanceof BambooBlock;*/
    }
    //?}
}
