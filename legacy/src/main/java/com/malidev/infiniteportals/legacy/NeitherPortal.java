package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.Core;
import com.malidev.infiniteportals.core.PortalFrame;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPortal;
//? if >=1.9
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
//? if >=1.8
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
//? if >=1.9
import net.minecraft.init.SoundEvents;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
//? if >=1.8
import net.minecraft.util.EnumParticleTypes;
//? if >=1.9
import net.minecraft.util.SoundCategory;
//? if >=1.8
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** The snapshot's neither portal: a nether portal that leads to the dimension its block entity names. */
public class NeitherPortal extends BlockPortal {
    static final NeitherPortal BLOCK = new NeitherPortal();

    private NeitherPortal() {
        //? if >=1.9 {
        setRegistryName(Core.MOD_ID, "neither_portal");
        setSoundType(SoundType.GLASS);
        //?} else
        /*setStepSound(soundTypeGlass);*/
        setTranslationKey(Core.MOD_ID + ".neither_portal");
        setHardness(-1.0F);
        setLightLevel(0.75F);
    }

    //? if <1.8 {
    /*/^* Before 1.8 a portal registers the texture it was made with, the nether portal's; this one has its own. ^/
    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public void registerIcons(net.minecraft.client.renderer.texture.IIconRegister icons) {
        blockIcon = icons.registerIcon(Core.MOD_ID + ":neither_portal");
    }
    *///?}

    //? if >=1.8 {
    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new NeitherPortalTile();
    }
    //?} else {
    /*@Override
    public boolean hasTileEntity(int meta) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return new NeitherPortalTile();
    }
    *///?}

    /** The number this portal leads to, 0 if its block entity is missing. */
    //? if >=1.8 {
    static int dimension(IBlockAccess world, BlockPos pos) {
        TileEntity portal = world.getTileEntity(pos);
    //?} else {
    /*static int dimension(IBlockAccess world, int x, int y, int z) {
        TileEntity portal = world.getTileEntity(x, y, z);
    *///?}
        return portal instanceof NeitherPortalTile ? ((NeitherPortalTile) portal).dimension() : 0;
    }

    /** The tint of the portal's texture: the low three bytes of its number, white without a block entity. */
    //? if >=1.8 {
    static int color(IBlockAccess world, BlockPos pos) {
        TileEntity portal = world != null && pos != null ? world.getTileEntity(pos) : null;
    //?} else {
    /*static int color(IBlockAccess world, int x, int y, int z) {
        TileEntity portal = world != null ? world.getTileEntity(x, y, z) : null;
    *///?}
        return portal instanceof NeitherPortalTile ? ((NeitherPortalTile) portal).dimension() & 0xFFFFFF : 0xFFFFFF;
    }

    /** Replaces every block of the touched portal, in its plane, that is in exactly the touched state. */
    //? if >=1.8 {
    static void fill(World world, BlockPos start, IBlockState touched, int dimension) {
        EnumFacing.Axis axis = touched.getValue(AXIS);
        IBlockState portal = BLOCK.getDefaultState().withProperty(AXIS, axis);
        EnumFacing side = axis == EnumFacing.Axis.X ? EnumFacing.EAST : EnumFacing.SOUTH;
        Set<BlockPos> seen = new HashSet<BlockPos>();
        Queue<BlockPos> queue = new ArrayDeque<BlockPos>();
        queue.add(start);
        for (BlockPos pos; (pos = queue.poll()) != null; ) {
            seen.add(pos);
            if (world.getBlockState(pos) != touched) continue;
            world.setBlockState(pos, portal, 2);
            TileEntity entity = world.getTileEntity(pos);
            if (entity instanceof NeitherPortalTile) ((NeitherPortalTile) entity).setDimension(dimension);
            for (BlockPos next : new BlockPos[]{pos.up(), pos.down(), pos.offset(side), pos.offset(side.getOpposite())}) {
                if (!seen.contains(next)) queue.add(next);
            }
        }
    }
    //?} else {
    /*static void fill(World world, int x, int y, int z, int dimension) {
        Block touched = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        // The axis is in the metadata, as 1.8 kept it: 2 along z, else along x.
        int dx = (meta & 3) == 2 ? 0 : 1, dz = 1 - dx;
        Set<java.util.List<Integer>> seen = new HashSet<java.util.List<Integer>>();
        Queue<int[]> queue = new ArrayDeque<int[]>();
        queue.add(new int[]{x, y, z});
        for (int[] at; (at = queue.poll()) != null; ) {
            if (!seen.add(java.util.Arrays.asList(at[0], at[1], at[2]))) continue;
            if (world.getBlock(at[0], at[1], at[2]) != touched || world.getBlockMetadata(at[0], at[1], at[2]) != meta) continue;
            world.setBlock(at[0], at[1], at[2], BLOCK, dx == 1 ? 1 : 2, 2);
            TileEntity entity = world.getTileEntity(at[0], at[1], at[2]);
            if (entity instanceof NeitherPortalTile) ((NeitherPortalTile) entity).setDimension(dimension);
            queue.add(new int[]{at[0], at[1] + 1, at[2]});
            queue.add(new int[]{at[0], at[1] - 1, at[2]});
            queue.add(new int[]{at[0] + dx, at[1], at[2] + dz});
            queue.add(new int[]{at[0] - dx, at[1], at[2] - dz});
        }
    }
    *///?}

    @Override
    //? if >=1.8 {
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (Books.throwIn(world, pos, state, entity)) return;
        if (!world.isRemote) Travel.enter(entity, dimension(world, pos));
        super.onEntityCollision(world, pos, state, entity);
    }
    //?} else {
    /*public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (Books.throwIn(world, x, y, z, entity)) return;
        if (!world.isRemote) Travel.enter(entity, dimension(world, x, y, z));
        super.onEntityCollidedWithBlock(world, x, y, z, entity);
    }
    *///?}

    /**
     * The snapshot tested the frame with this portal's own block; the game's test only knows nether portal blocks. As
     * there, a change beside the portal's face or in the portal itself breaks nothing; before 1.11 the game tells no
     * place, so as the game's own portal it tests the frame on every change.
     */
    @Override
    //? if >=1.11 {
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        EnumFacing.Axis axis = EnumFacing.getFacingFromVector(from.getX() - pos.getX(), from.getY() - pos.getY(), from.getZ() - pos.getZ()).getAxis();
        if (axis != state.getValue(AXIS) && axis.isHorizontal() || world.getBlockState(from).getBlock() == this) return;
    //?} else if >=1.9 {
    /*public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block) {
    *///?} else if >=1.8 {
    /*public void onNeighborBlockChange(World world, BlockPos pos, IBlockState state, Block block) {
    *///?}
    //? if >=1.8 {
        PortalFrame.World blocks = (x, y, z) -> {
            Block at = world.getBlockState(new BlockPos(x, y, z)).getBlock();
            if (at == this) return PortalFrame.PORTAL;
            if (at == Blocks.OBSIDIAN) return PortalFrame.OBSIDIAN;
            return at.getDefaultState().getMaterial() == Material.AIR || at == Blocks.FIRE ? PortalFrame.EMPTY : PortalFrame.OTHER;
        };
        if (!PortalFrame.isComplete(blocks, pos.getX(), pos.getY(), pos.getZ(), state.getValue(AXIS) == EnumFacing.Axis.X, 0)) {
            world.setBlockState(pos, Blocks.AIR.getDefaultState());
        }
    }
    //?} else {
    /*public void onNeighborBlockChange(World world, int x, int y, int z, Block block) {
        PortalFrame.World blocks = (i, j, k) -> {
            Block at = world.getBlock(i, j, k);
            if (at == this) return PortalFrame.PORTAL;
            if (at == Blocks.obsidian) return PortalFrame.OBSIDIAN;
            return at.getMaterial() == Material.air || at == Blocks.fire ? PortalFrame.EMPTY : PortalFrame.OTHER;
        };
        if (!PortalFrame.isComplete(blocks, x, y, z, (world.getBlockMetadata(x, y, z) & 3) != 2, 0)) world.setBlockToAir(x, y, z);
    }
    *///?}

    //? if <1.8 {
    /*/^* Before 1.9 a block gives its own tint. ^/
    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        return color(world, x, y, z);
    }

    *///?} else if <1.9 {
    /*/^* Before 1.9 a block gives its own tint. ^/
    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public int colorMultiplier(IBlockAccess world, BlockPos pos, int pass) {
        return color(world, pos);
    }

    *///?}
    /** The snapshot's portal sound and particles, with dust in the portal's colour instead of portal particles. */
    @Override
    //? if >=1.9 {
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(100) == 0) {
            world.playSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BLOCK_PORTAL_AMBIENT, SoundCategory.BLOCKS, 0.5F,
                random.nextFloat() * 0.4F + 0.8F, false);
        }
    //?} else if >=1.8 {
    /*public void randomDisplayTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (random.nextInt(100) == 0) world.playSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "portal.portal", 0.5F, random.nextFloat() * 0.4F + 0.8F, false);
    *///?}
    //? if >=1.8 {
        int color = color(world, pos);
        for (int i = 0; i < 4; i++) {
            double x = pos.getX() + random.nextFloat(), y = pos.getY() + random.nextFloat(), z = pos.getZ() + random.nextFloat();
            int side = random.nextInt(2) * 2 - 1;
            if (world.getBlockState(pos.west()).getBlock() != this && world.getBlockState(pos.east()).getBlock() != this) x = pos.getX() + 0.5 + 0.25 * side;
            else z = pos.getZ() + 0.5 + 0.25 * side;
            // Before 1.13 dust has no size and its speed is its colour; the snapshot's dust moves, this one floats.
            world.spawnParticle(EnumParticleTypes.REDSTONE, x, y, z, Math.max((color >> 16 & 0xFF) / 255.0, 1.0E-3), (color >> 8 & 0xFF) / 255.0,
                (color & 0xFF) / 255.0);
        }
    }
    //?} else {
    /*public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (random.nextInt(100) == 0) world.playSound(x + 0.5, y + 0.5, z + 0.5, "portal.portal", 0.5F, random.nextFloat() * 0.4F + 0.8F, false);
        int color = color(world, x, y, z);
        for (int i = 0; i < 4; i++) {
            double px = x + random.nextFloat(), py = y + random.nextFloat(), pz = z + random.nextFloat();
            int side = random.nextInt(2) * 2 - 1;
            if (world.getBlock(x - 1, y, z) != this && world.getBlock(x + 1, y, z) != this) px = x + 0.5 + 0.25 * side;
            else pz = z + 0.5 + 0.25 * side;
            world.spawnParticle("reddust", px, py, pz, Math.max((color >> 16 & 0xFF) / 255.0, 1.0E-3), (color >> 8 & 0xFF) / 255.0, (color & 0xFF) / 255.0);
        }
    }
    *///?}
}
