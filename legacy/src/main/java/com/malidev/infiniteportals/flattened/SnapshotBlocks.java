package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.BookBox;
import com.malidev.infiniteportals.core.Core;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.advancements.Advancement;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.stats.IStatFormater;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.IRegistry;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * The snapshot's other blocks and items: the ant, the cursor and the box of infinite books, the footprint and the fine
 * item, none with a recipe; and its count of changes of dimension, whose billionth gave the advancement "Almost there".
 * The same as in the newer versions (see the main build's Content, AntBlock and BookBoxBlock).
 */
public final class SnapshotBlocks {
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final Block ANT = new Ant(), CURSOR = named(new Block(Block.Properties.create(Material.ROCK, EnumDyeColor.GREEN).hardnessAndResistance(1.8F)), "cursor");
    static Block bookBox;
    static final ResourceLocation CHANGE_DIMENSION = new ResourceLocation(Core.MOD_ID, "change_dimension");
    private static final ResourceLocation ALMOST_THERE = new ResourceLocation("minecraft", "adventure/almost_there");

    private SnapshotBlocks() {}

    private static <T extends net.minecraftforge.registries.IForgeRegistryEntry<T>> T named(T entry, String name) {
        return entry.setRegistryName(new ResourceLocation(Core.MOD_ID, name));
    }

    static void blocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(ANT, CURSOR);
        bookBox(event);
        // The game has no Forge registry for its custom stats; they go straight into its own, as it fills its own.
        IRegistry.CUSTOM_STAT.put(CHANGE_DIMENSION, CHANGE_DIMENSION);
        StatList.CUSTOM.get(CHANGE_DIMENSION, IStatFormater.DEFAULT);
    }

    /** Kept apart so that Infinite Portals Addon can leave the book box out. */
    public static void bookBox(RegistryEvent.Register<Block> event) {
        event.getRegistry().register(bookBox = named(new BookBoxBlock(), "book_box"));
    }

    static void items(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(named(new ItemBlock(CURSOR, new Item.Properties().group(ItemGroup.DECORATIONS)), "cursor"),
            named(new Item(new Item.Properties()), "footprint"), named(new Item(new Item.Properties()), "fine_item"));
        if (bookBox != null) event.getRegistry().register(named(new ItemBlock(bookBox, new Item.Properties().group(ItemGroup.BUILDING_BLOCKS)), "book_box"));
    }

    /** Public because the event bus calls it from a class of its own. */
    public static final class Events {
        @SubscribeEvent
        public void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            if (!(event.getPlayer() instanceof EntityPlayerMP)) return;
            EntityPlayerMP player = (EntityPlayerMP) event.getPlayer();
            Stat<ResourceLocation> stat = StatList.CUSTOM.get(CHANGE_DIMENSION);
            player.addStat(stat, 1);
            if (player.getStats().getValue(stat) != 1_000_000_000) return;
            Advancement advancement = player.server.getAdvancementManager().getAdvancement(ALMOST_THERE);
            if (advancement != null) player.getAdvancements().grantCriterion(advancement, "count");
        }
    }

    static final class Ant extends Block {
        Ant() {
            super(Block.Properties.create(Material.IRON, MaterialColor.IRON).sound(SoundType.WET_GRASS).hardnessAndResistance(-1.0F, 3600000.0F));
            setRegistryName(Core.MOD_ID, "ant");
            setDefaultState(stateContainer.getBaseState().with(FACING, EnumFacing.NORTH));
        }

        @Override
        public void tick(IBlockState state, World world, BlockPos pos, Random random) {
            Block below = world.getBlockState(pos.down()).getBlock();
            if (below == Blocks.WHITE_CONCRETE) move(state, world, pos, true);
            else if (below == Blocks.BLACK_CONCRETE) move(state, world, pos, false);
        }

        private static void move(IBlockState state, World world, BlockPos pos, boolean clockwise) {
            EnumFacing facing = state.get(FACING), turned = clockwise ? facing.rotateY() : facing.rotateYCCW();
            BlockPos next = pos.offset(turned);
            if (!world.isBlockLoaded(next)) return;
            world.setBlockState(pos.down(), (clockwise ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE).getDefaultState(), 19);
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
            world.setBlockState(next, state.with(FACING, turned), 3);
        }

        @Override
        public void onBlockAdded(IBlockState state, World world, BlockPos pos, IBlockState old) {
            world.getPendingBlockTicks().scheduleTick(pos, this, 1);
        }

        @Override
        protected void fillStateContainer(StateContainer.Builder<Block, IBlockState> builder) {
            builder.add(FACING);
        }
    }

    static final class BookBoxBlock extends Block {
        BookBoxBlock() {
            super(Block.Properties.create(Material.WOOD).hardnessAndResistance(1.5F).sound(SoundType.WOOD));
        }

        @Override
        public boolean onBlockActivated(IBlockState state, World world, BlockPos pos, EntityPlayer player, EnumHand hand, EnumFacing side, float x, float y, float z) {
            ItemStack book = book(state, pos);
            if (book == null) return false;
            spawnAsEntity(world, pos.offset(side), book);
            return true;
        }

        /** The book a box in this state holds here, or null. */
        static ItemStack book(IBlockState state, BlockPos pos) {
            BookBox box = BookBox.at(pos.getX(), pos.getY(), pos.getZ(), state.get(FACING).name());
            if (box == null) return null;
            NBTTagList pages = new NBTTagList();
            for (String page : box.pages()) pages.add(new NBTTagString(ITextComponent.Serializer.toJson(new TextComponentString(page))));
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            book.getOrCreateTag().put("pages", pages);
            book.getTag().putString("author", BookBox.AUTHOR);
            book.getTag().putString("title", box.title());
            return book;
        }

        @Override
        protected void fillStateContainer(StateContainer.Builder<Block, IBlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public IBlockState getStateForPlacement(BlockItemUseContext context) {
            return getDefaultState().with(FACING, context.getPlacementHorizontalFacing().getOpposite());
        }
    }
}
