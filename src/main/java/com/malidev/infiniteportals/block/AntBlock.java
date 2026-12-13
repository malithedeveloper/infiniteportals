package com.malidev.infiniteportals.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * The snapshot's ant, Langton's: on white concrete it turns right, on black concrete left, flips the concrete under it
 * and steps forward, one step a tick. It has no item; the dimension of "G04" (see core's Specials) starts one.
 */
public class AntBlock extends Block {
    public static final Property<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public AntBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    //? if >=1.15 {
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    //?} else {
    /*public void tick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    *///?}
        Block below = level.getBlockState(pos.below()).getBlock();
        if (below == Blocks.WHITE_CONCRETE) move(state, level, pos, true);
        else if (below == Blocks.BLACK_CONCRETE) move(state, level, pos, false);
    }

    private static void move(BlockState state, Level level, BlockPos pos, boolean clockwise) {
        Direction facing = state.getValue(FACING);
        Direction turned = clockwise ? facing.getClockWise() : facing.getCounterClockWise();
        BlockPos next = pos.relative(turned);
        if (!level.isLoaded(next)) return;
        level.setBlock(pos.below(), (clockwise ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState(), 19);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(next, state.setValue(FACING, turned), 3);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        //? if >=1.18 {
        level.scheduleTick(pos, this, 1);
        //?} else {
        /*level.getBlockTicks().scheduleTick(pos, this, 1);
        *///?}
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}
