package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.BookBox;
import com.malidev.infiniteportals.core.Core;
import com.malidev.infiniteportals.core.gen.BlockStates;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.block.Block;
//? if >=1.9
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
//? if >=1.8 {
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
//?}
//? if >=1.9 {
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.EnumHand;
//?}
//? if >=1.12 {
import net.minecraft.advancements.Advancement;
import net.minecraft.util.ResourceLocation;
//?} else
/*import net.minecraft.stats.Achievement;*/
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatBasic;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * The snapshot's other blocks and items: the ant, the cursor and the box of infinite books, the footprint and the fine
 * item, none with a recipe; and its count of changes of dimension, whose billionth gives "Almost there", from 1.12 an
 * advancement and before it an achievement. As in the newer versions (see the main build's Content). The ant and the box
 * keep their side in their metadata, by the game's order of the horizontal sides.
 */
public final class SnapshotBlocks {
    /** The horizontal sides in the game's order, as the snapshot's states name them. */
    private static final List<String> SIDES = Arrays.asList("SOUTH", "WEST", "NORTH", "EAST");
    //? if >=1.8
    static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    static final Block ANT = new Ant(), CURSOR = new Cursor();
    /** Null where Infinite Portals Addon leaves the box out. */
    static final Block BOOK_BOX = hasBookBox() ? new BookBoxBlock() : null;
    static final Item FOOTPRINT = item("footprint"), FINE_ITEM = item("fine_item");
    static StatBase changeDimension;
    //? if <1.12
    /*static Achievement almostThere;*/

    private SnapshotBlocks() {}

    /** Infinite Portals Addon makes this false. */
    public static boolean hasBookBox() {
        return true;
    }

    private static Block named(Block block, String name) {
        //? if >=1.9
        block.setRegistryName(Core.MOD_ID, name);
        return block.setTranslationKey(Core.MOD_ID + "." + name);
    }

    private static Item item(String name) {
        Item item = new Item().setTranslationKey(Core.MOD_ID + "." + name);
        //? if >=1.9 {
        item.setRegistryName(Core.MOD_ID, name);
        //?} else if <1.8 {
        /*item.setTextureName(Core.MOD_ID + ":" + name);
        *///?}
        return item;
    }

    //? if >=1.10 {
    static void blocks(net.minecraftforge.event.RegistryEvent.Register<Block> event) {
        event.getRegistry().register(ANT);
        event.getRegistry().register(CURSOR);
        if (BOOK_BOX != null) event.getRegistry().register(BOOK_BOX);
    }

    static void items(net.minecraftforge.event.RegistryEvent.Register<Item> event) {
        event.getRegistry().register(FOOTPRINT);
        event.getRegistry().register(FINE_ITEM);
        event.getRegistry().register(blockItem(CURSOR));
        if (BOOK_BOX != null) event.getRegistry().register(blockItem(BOOK_BOX));
    }
    //?} else if >=1.9 {
    /*static void register() {
        for (Block block : new Block[]{ANT, CURSOR, BOOK_BOX}) if (block != null) net.minecraftforge.fml.common.registry.GameRegistry.register(block);
        for (Item item : new Item[]{FOOTPRINT, FINE_ITEM, blockItem(CURSOR), BOOK_BOX != null ? blockItem(BOOK_BOX) : null})
            if (item != null) net.minecraftforge.fml.common.registry.GameRegistry.register(item);
    }
    *///?} else {
    /*static void register() {
        net.minecraftforge.fml.common.registry.GameRegistry.registerBlock(ANT, null, "ant");
        net.minecraftforge.fml.common.registry.GameRegistry.registerBlock(CURSOR, "cursor");
        if (BOOK_BOX != null) net.minecraftforge.fml.common.registry.GameRegistry.registerBlock(BOOK_BOX, "book_box");
        net.minecraftforge.fml.common.registry.GameRegistry.registerItem(FOOTPRINT, "footprint");
        net.minecraftforge.fml.common.registry.GameRegistry.registerItem(FINE_ITEM, "fine_item");
    }
    *///?}

    //? if >=1.9 {
    private static Item blockItem(Block block) {
        return new ItemBlock(block).setRegistryName(block.getRegistryName());
    }
    //?}

    /** The stat and the achievement, which register themselves. */
    static void stats() {
        String stat = "stat." + Core.MOD_ID + ".change_dimension";
        changeDimension = new StatBasic(stat, new TextComponentTranslation(stat)).registerStat();
        //? if <1.12
        /*almostThere = new Achievement("achievement." + Core.MOD_ID + ".almost_there", Core.MOD_ID + ".almost_there", -3, 9, Items.FLINT_AND_STEEL, null).setSpecial().registerStat();*/
    }

    /** The key, block number and metadata, of this mod's block for a state of the snapshot; -1 for the snapshot's own. */
    static int key(String state) {
        int bracket = state.indexOf('['), facing = state.indexOf("facing=");
        String name = bracket < 0 ? state : state.substring(0, bracket);
        Block block = name.equals("minecraft:ant") ? ANT : name.equals("minecraft:cursor") ? CURSOR : name.equals("minecraft:book_box") ? BOOK_BOX : null;
        if (block == null) return -1;
        int side = facing < 0 ? 0 : SIDES.indexOf(state.substring(facing + 7).replaceAll("[,\\]].*", "").toUpperCase(Locale.ROOT));
        return Block.getIdFromBlock(block) << 4 | Math.max(side, 0);
    }

    /** The block that stands for the snapshot's white or black concrete here: concrete from 1.12, wool before. */
    //? if >=1.8 {
    static IBlockState concrete(String color) {
    //?} else
    /*static int concrete(String color) {*/
        return LegacyStates.state(BlockStates.id("minecraft:" + color + "_concrete"));
    }

    /** Public because the event bus of Forge 1.7.10 calls its listeners from a class of its own. */
    public static final class Events {
        @SubscribeEvent
        public void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            if (!(event.player instanceof EntityPlayerMP)) return;
            EntityPlayerMP player = (EntityPlayerMP) event.player;
            player.addStat(changeDimension, 1);
            if (player.getStatFile().readStat(changeDimension) != 1_000_000_000) return;
            //? if >=1.12 {
            Advancement advancement = player.getServerWorld().getAdvancementManager().getAdvancement(new ResourceLocation(Core.MOD_ID, "adventure/almost_there"));
            if (advancement != null) player.getAdvancements().grantCriterion(advancement, "count");
            //?} else
            /*player.addStat(almostThere);*/
        }
    }

    /** A block that faces one of the four horizontal sides. */
    abstract static class Facing extends Block {
        Facing(Material material) {
            super(material);
            //? if >=1.8
            setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        }

        //? if >=1.9 {
        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, FACING);
        }
        //?} else if >=1.8 {
        /*@Override
        protected net.minecraft.block.state.BlockState createBlockState() {
            return new net.minecraft.block.state.BlockState(this, FACING);
        }
        *///?}

        //? if >=1.8 {
        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return ((EnumFacing) state.getValue(FACING)).getHorizontalIndex();
        }
        //?}
    }

    /** On white concrete the ant turns right, on black left; it turns the concrete over and steps on. */
    static final class Ant extends Facing {
        Ant() {
            super(Material.IRON);
            named(this, "ant");
            //? if >=1.9 {
            setSoundType(SoundType.PLANT);
            //?} else
            /*setStepSound(soundTypeGrass);*/
            setBlockUnbreakable();
            setResistance(6000000.0F);
        }

        //? if >=1.8 {
        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            IBlockState below = world.getBlockState(pos.down()), white = concrete("white"), black = concrete("black");
            if (below != white && below != black) return;
            int turned = getMetaFromState(state) + (below == white ? 1 : 3) & 3;
            BlockPos next = pos.offset(EnumFacing.byHorizontalIndex(turned));
            if (!world.isBlockLoaded(next)) return;
            world.setBlockState(pos.down(), below == white ? black : white, 19);
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
            world.setBlockState(next, getStateFromMeta(turned), 3);
        }

        @Override
        public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
            world.scheduleUpdate(pos, this, 1);
        }
        //?} else {
        /*@Override
        public void updateTick(World world, int x, int y, int z, Random random) {
            int below = Block.getIdFromBlock(world.getBlock(x, y - 1, z)) << 4 | world.getBlockMetadata(x, y - 1, z), white = concrete("white"), black = concrete("black");
            if (below != white && below != black) return;
            int turned = world.getBlockMetadata(x, y, z) + (below == white ? 1 : 3) & 3;
            int nextX = x + (turned == 1 ? -1 : turned == 3 ? 1 : 0), nextZ = z + (turned == 0 ? 1 : turned == 2 ? -1 : 0);
            if (!world.blockExists(nextX, y, nextZ)) return;
            int flipped = below == white ? black : white;
            world.setBlock(x, y - 1, z, Block.getBlockById(flipped >> 4), flipped & 15, 3);
            world.setBlock(x, y, z, Blocks.air, 0, 3);
            world.setBlock(nextX, y, nextZ, this, turned, 3);
        }

        @Override
        public void onBlockAdded(World world, int x, int y, int z) {
            world.scheduleBlockUpdate(x, y, z, this, 1);
        }

        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        private net.minecraft.util.IIcon front, back;

        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public void registerIcons(net.minecraft.client.renderer.texture.IIconRegister icons) {
            front = icons.registerIcon(Core.MOD_ID + ":ant_front");
            back = icons.registerIcon(Core.MOD_ID + ":ant_back");
            blockIcon = icons.registerIcon(Core.MOD_ID + ":ant_side");
        }

        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public net.minecraft.util.IIcon getIcon(int side, int meta) {
            return side == FACES[meta & 3] ? front : side == FACES[meta + 2 & 3] ? back : blockIcon;
        }
        *///?}
    }

    //? if <1.8 {
    /*/^* The number 1.7 gives each horizontal side, in the game's order. ^/
    private static final int[] FACES = {3, 4, 2, 5};
    *///?}

    static final class Cursor extends Block {
        Cursor() {
            super(Material.ROCK);
            named(this, "cursor");
            setHardness(1.8F);
            setHarvestLevel("pickaxe", 0);
            setCreativeTab(CreativeTabs.DECORATIONS);
        }

        //? if <1.8 {
        /*@Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public void registerIcons(net.minecraft.client.renderer.texture.IIconRegister icons) {
            blockIcon = icons.registerIcon(Core.MOD_ID + ":cursor");
        }
        *///?}
    }

    /** Gives the book that its place and side hold, on the side it was used from. */
    static final class BookBoxBlock extends Facing {
        BookBoxBlock() {
            super(Material.WOOD);
            named(this, "book_box");
            setHardness(1.5F);
            //? if >=1.9 {
            setSoundType(SoundType.WOOD);
            //?} else
            /*setStepSound(soundTypeWood);*/
            setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
        }

        /** The book of a box with this metadata at x y z, or null. */
        static ItemStack book(int meta, int x, int y, int z) {
            BookBox box = BookBox.at(x, y, z, SIDES.get(meta & 3));
            if (box == null) return null;
            NBTTagList pages = new NBTTagList();
            // From 1.8 a page is JSON text; these characters need no escaping in it.
            //? if >=1.8 {
            for (String page : box.pages()) pages.appendTag(new NBTTagString('"' + page + '"'));
            //?} else
            /*for (String page : box.pages()) pages.appendTag(new NBTTagString(page));*/
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            book.setTagInfo("pages", pages);
            book.setTagInfo("author", new NBTTagString(BookBox.AUTHOR));
            book.setTagInfo("title", new NBTTagString(box.title()));
            return book;
        }

        //? if >=1.11 {
        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side, float x, float y, float z) {
        //?} else if >=1.9 {
        /*@Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, ItemStack held, EnumFacing side, float x, float y, float z) {
        *///?} else if >=1.8 {
        /*@Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumFacing side, float x, float y, float z) {
        *///?}
        //? if >=1.8 {
            ItemStack book = book(getMetaFromState(state), pos.getX(), pos.getY(), pos.getZ());
            if (book == null) return false;
            spawnAsEntity(world, pos.offset(side), book);
            return true;
        }

        @Override
        public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
            world.setBlockState(pos, state.withProperty(FACING, placer.getHorizontalFacing().getOpposite()), 2);
        }
        //?} else {
        /*@Override
        public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
            ItemStack book = book(world.getBlockMetadata(x, y, z), x, y, z);
            if (book == null) return false;
            dropBlockAsItem(world, x + net.minecraft.util.Facing.offsetsXForSide[side], y + net.minecraft.util.Facing.offsetsYForSide[side],
                z + net.minecraft.util.Facing.offsetsZForSide[side], book);
            return true;
        }

        @Override
        public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
            world.setBlockMetadataWithNotify(x, y, z, net.minecraft.util.MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) + 2 & 3, 2);
        }

        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        private net.minecraft.util.IIcon[] fronts;

        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public void registerIcons(net.minecraft.client.renderer.texture.IIconRegister icons) {
            fronts = new net.minecraft.util.IIcon[4];
            for (int i = 0; i < 4; i++) fronts[i] = icons.registerIcon(Core.MOD_ID + ":book_box_" + "abcd".charAt(i));
            blockIcon = icons.registerIcon("planks_oak");
        }

        /^* In the inventory the box shows the second front, as the snapshot's item did. ^/
        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public net.minecraft.util.IIcon getIcon(int side, int meta) {
            return side == FACES[meta & 3] ? fronts[1] : blockIcon;
        }

        /^* ponytail: a hash of the place picks the front, not the snapshot's choice of model, which 1.7 cannot make. ^/
        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public net.minecraft.util.IIcon getIcon(net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
            return side == FACES[world.getBlockMetadata(x, y, z) & 3] ? fronts[(x * 31 + y) * 31 + z & 3] : blockIcon;
        }
        *///?}
    }
}
