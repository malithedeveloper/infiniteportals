package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.Core;
import com.malidev.infiniteportals.core.DimHash;
import com.malidev.infiniteportals.core.PortalFrame;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.Particles;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemWrittenBook;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.particles.IParticleData;
import net.minecraft.particles.RedstoneParticleData;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.IWorld;
import net.minecraft.world.World;

/** The snapshot's neither portal: a nether portal that leads to the dimension its block entity names. */
public class NeitherPortal extends BlockPortal {
    static final NeitherPortal BLOCK = new NeitherPortal();

    /** The nether portal's properties without random ticks, so no zombie pigmen appear, as in the snapshot. */
    private NeitherPortal() {
        super(Block.Properties.create(Material.PORTAL).doesNotBlockMovement().hardnessAndResistance(-1.0F).sound(SoundType.GLASS).lightValue(11));
        setRegistryName(Core.MOD_ID, "neither_portal");
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(IBlockState state, IBlockReader world) {
        return new NeitherPortalTile();
    }

    /** The number this portal leads to, 0 if its block entity is missing. */
    static int dimension(IBlockReader world, BlockPos pos) {
        TileEntity portal = world.getTileEntity(pos);
        return portal instanceof NeitherPortalTile ? ((NeitherPortalTile) portal).dimension() : 0;
    }

    /** The tint of the portal's texture: the low three bytes of its number, white without a block entity. */
    static int color(IBlockReader world, BlockPos pos) {
        TileEntity portal = world != null && pos != null ? world.getTileEntity(pos) : null;
        return portal instanceof NeitherPortalTile ? ((NeitherPortalTile) portal).dimension() & 0xFFFFFF : 0xFFFFFF;
    }

    /**
     * The snapshot's book check, run before the game's own portal handling. A thrown written or writable book whose
     * text is not empty turns the touched portal into a neither portal to the dimension that text names, and is used
     * up. No book travels through. Returns whether the entity was such a book.
     */
    static boolean throwIn(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (!(entity instanceof EntityItem)) return false;
        List<String> pages = pages(((EntityItem) entity).getItem());
        if (pages == null) return false;
        String text = DimHash.bookText(pages);
        if (!text.isEmpty() && !world.isRemote) {
            fill(world, pos, state, DimHash.of(text));
            entity.remove();
        }
        return true;
    }

    /**
     * A book about to go through a nether portal: the game gives no hook where it touches one, so the check runs here,
     * on the portal block it is in. Returns whether the entity was a book.
     */
    static boolean beforeTravel(Entity entity) {
        if (!(entity instanceof EntityItem) || pages(((EntityItem) entity).getItem()) == null) return false;
        BlockPos min = new BlockPos(entity.getBoundingBox().minX, entity.getBoundingBox().minY, entity.getBoundingBox().minZ);
        BlockPos max = new BlockPos(entity.getBoundingBox().maxX, entity.getBoundingBox().maxY, entity.getBoundingBox().maxZ);
        for (BlockPos pos : BlockPos.getAllInBox(min, max)) {
            IBlockState state = entity.world.getBlockState(pos);
            if (state.getBlock() == Blocks.NETHER_PORTAL) return throwIn(entity.world, pos, state, entity);
        }
        return true;
    }

    /** The pages as the snapshot read them: plain text of each, or null for anything but a book. */
    private static List<String> pages(ItemStack stack) {
        boolean written = stack.getItem() == Items.WRITTEN_BOOK;
        if (!written && stack.getItem() != Items.WRITABLE_BOOK) return null;
        NBTTagCompound tag = stack.getTag();
        if (written && (tag == null || !ItemWrittenBook.validBookTagContents(tag))) return Collections.singletonList(DimHash.INVALID_BOOK);
        List<String> pages = new ArrayList<String>();
        if (tag == null) return pages;
        NBTTagList list = tag.getList("pages", 8);
        for (int i = 0; i < list.size(); i++) pages.add(written ? page(list.getString(i)) : list.getString(i));
        return pages;
    }

    /** A written page is JSON text; the snapshot showed text that is not JSON as it is. */
    private static String page(String json) {
        try {
            ITextComponent page = ITextComponent.Serializer.fromJson(json);
            if (page != null) return page.getString();
        } catch (Exception e) {
            // shown as it is
        }
        return json;
    }

    /** Replaces every block of the touched portal, in its plane, that is in exactly the touched state. */
    static void fill(World world, BlockPos start, IBlockState touched, int dimension) {
        EnumFacing.Axis axis = touched.get(AXIS);
        IBlockState portal = BLOCK.getDefaultState().with(AXIS, axis);
        EnumFacing side = axis == EnumFacing.Axis.X ? EnumFacing.EAST : EnumFacing.SOUTH;
        Set<BlockPos> seen = new HashSet<BlockPos>();
        Queue<BlockPos> queue = new ArrayDeque<BlockPos>();
        queue.add(start);
        for (BlockPos pos; (pos = queue.poll()) != null; ) {
            seen.add(pos);
            if (world.getBlockState(pos) != touched) continue;
            world.setBlockState(pos, portal, 18);
            TileEntity entity = world.getTileEntity(pos);
            if (entity instanceof NeitherPortalTile) ((NeitherPortalTile) entity).setDimension(dimension);
            for (BlockPos next : new BlockPos[]{pos.up(), pos.down(), pos.offset(side), pos.offset(side.getOpposite())}) {
                if (!seen.contains(next)) queue.add(next);
            }
        }
    }

    @Override
    public void onEntityCollision(IBlockState state, World world, BlockPos pos, Entity entity) {
        if (throwIn(world, pos, state, entity)) return;
        if (!world.isRemote) Travel.enter(entity, dimension(world, pos));
        super.onEntityCollision(state, world, pos, entity);
    }

    /**
     * The snapshot tested the frame with this portal's own block; the game's test only knows nether portal blocks. As
     * there, a change beside the portal's face or in the portal itself breaks nothing.
     */
    @Override
    public IBlockState updatePostPlacement(IBlockState state, EnumFacing direction, IBlockState neighbor, IWorld world, BlockPos pos, BlockPos neighborPos) {
        EnumFacing.Axis axis = direction.getAxis();
        boolean sideways = state.get(AXIS) != axis && axis.isHorizontal();
        PortalFrame.World blocks = (x, y, z) -> {
            IBlockState at = world.getBlockState(new BlockPos(x, y, z));
            if (at.getBlock() == this) return PortalFrame.PORTAL;
            if (at.getBlock() == Blocks.OBSIDIAN) return PortalFrame.OBSIDIAN;
            return at.isAir() || at.getBlock() == Blocks.FIRE ? PortalFrame.EMPTY : PortalFrame.OTHER;
        };
        boolean whole = PortalFrame.isComplete(blocks, pos.getX(), pos.getY(), pos.getZ(), state.get(AXIS) == EnumFacing.Axis.X, 0);
        return !sideways && neighbor.getBlock() != this && !whole ? Blocks.AIR.getDefaultState() : state;
    }

    /** The snapshot's portal sound and particles, with dust in the portal's colour instead of portal particles. */
    @Override
    public void animateTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(100) == 0) {
            world.playSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BLOCK_PORTAL_AMBIENT, SoundCategory.BLOCKS, 0.5F,
                random.nextFloat() * 0.4F + 0.8F, false);
        }
        TileEntity portal = world.getTileEntity(pos);
        IParticleData particle = portal instanceof NeitherPortalTile ? dust(((NeitherPortalTile) portal).dimension()) : Particles.PORTAL;
        for (int i = 0; i < 4; i++) {
            double x = pos.getX() + random.nextFloat(), y = pos.getY() + random.nextFloat(), z = pos.getZ() + random.nextFloat();
            double dx = (random.nextFloat() - 0.5) * 0.5, dy = (random.nextFloat() - 0.5) * 0.5, dz = (random.nextFloat() - 0.5) * 0.5;
            int side = random.nextInt(2) * 2 - 1;
            if (world.getBlockState(pos.west()).getBlock() != this && world.getBlockState(pos.east()).getBlock() != this) {
                x = pos.getX() + 0.5 + 0.25 * side;
                dx = random.nextFloat() * 2.0F * side;
            } else {
                z = pos.getZ() + 0.5 + 0.25 * side;
                dz = random.nextFloat() * 2.0F * side;
            }
            world.addParticle(particle, x, y, z, dx, dy, dz);
        }
    }

    /** Red, green and blue from the low three bytes; the red byte also makes the dust up to twice as big. */
    private static IParticleData dust(int dimension) {
        float scale = (float) (1.0 + (dimension >> 16 & 0xFF) / 255.0);
        return new RedstoneParticleData((dimension >> 16 & 0xFF) / 255.0F, (dimension >> 8 & 0xFF) / 255.0F, (dimension & 0xFF) / 255.0F, scale);
    }
}
