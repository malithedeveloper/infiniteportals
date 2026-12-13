package com.malidev.infiniteportals.block;

import com.malidev.infiniteportals.core.BookBox;
import com.malidev.infiniteportals.world.BookContents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.16 {
import net.minecraft.world.item.context.BlockPlaceContext;
//?} else {
/*import net.minecraft.world.item.BlockPlaceContext;
*///?}
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The snapshot's box of infinite books. Used, it gives the book its place holds: 16 pages of 128 letters drawn from
 * the place, titled with where it is. Of the 16 columns of a chunk along its face, the two at the chunk's edges hold none.
 */
public class BookBoxBlock extends Block {
    public static final Property<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public BookBoxBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    // From 1.20.5 a block's use without an item is its own method, called whatever the player holds. Before 1.15 a
    // use answered whether it did anything.
    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return giveBook(state, level, pos, hit.getDirection()) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }
    //?} else if >=1.15 {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return giveBook(state, level, pos, hit.getDirection()) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }
    *///?} else {
    /*@Override
    public boolean use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return giveBook(state, level, pos, hit.getDirection());
    }
    *///?}

    private static boolean giveBook(BlockState state, Level level, BlockPos pos, Direction face) {
        ItemStack book = book(state, pos);
        if (book == null) return false;
        Block.popResource(level, pos.relative(face), book);
        return true;
    }

    /** The book a box in this state holds here, or null. */
    public static ItemStack book(BlockState state, BlockPos pos) {
        BookBox box = BookBox.at(pos.getX(), pos.getY(), pos.getZ(), state.getValue(FACING).name());
        return box == null ? null : BookContents.written(new ItemStack(Items.WRITTEN_BOOK), box.title(), BookBox.AUTHOR, box.pages());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
}
