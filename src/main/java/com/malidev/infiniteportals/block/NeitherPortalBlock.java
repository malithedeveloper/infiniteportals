package com.malidev.infiniteportals.block;

//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
//?}
import com.malidev.infiniteportals.core.DimHash;
import com.malidev.infiniteportals.core.PortalFrame;
import com.malidev.infiniteportals.world.GeneratedLevels;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
//? if >=1.21.2 {
import net.minecraft.world.level.ScheduledTickAccess;
//?}
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
//? if >=1.21 {
import net.minecraft.world.level.portal.TeleportTransition;
//?}

/**
 * The portal a book turns a nether portal into. It leads to the dimension its block entity names and is tinted and
 * sparkles in that number's color. Books thrown in work as in a nether portal (see NetherPortalBlockMixin).
 */
public class NeitherPortalBlock extends NetherPortalBlock implements EntityBlock {
    public static Block BLOCK;

    public NeitherPortalBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** The snapshot's properties: those of the nether portal without random ticks, so no zombified piglins appear. */
    public static BlockBehaviour.Properties portalProperties() {
        //? if >=1.21.9 {
        /*return BlockBehaviour.Properties.of().noCollision().strength(-1.0F).sound(SoundType.GLASS).lightLevel(state -> 11)
        *///?} else if >=1.20 {
        return BlockBehaviour.Properties.of().noCollission().strength(-1.0F).sound(SoundType.GLASS).lightLevel(state -> 11)
        //?} else if >=1.16 {
        /*// Before 1.20 the portal material carries the push reaction.
        return BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.PORTAL).noCollission().strength(-1.0F).sound(SoundType.GLASS).lightLevel(state -> 11)
        *///?} else {
        /*com.malidev.infiniteportals.mixin.BlockPropertiesInvoker properties = (com.malidev.infiniteportals.mixin.BlockPropertiesInvoker) (Object)
            BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.PORTAL).noCollission();
        properties.infiniteportals$strength(-1.0F);
        properties.infiniteportals$sound(SoundType.GLASS);
        properties.infiniteportals$lightLevel(11);
        return properties.infiniteportals$noDrops();
        *///?}
        //? if >=1.16 {
            //? if >=26.3 {
            /*.pushReaction(PushReaction.IMMOVEABLE).noLootTable();
            *///?} else if >=1.20 {
            .pushReaction(PushReaction.BLOCK).noLootTable();
            //?} else {
            /*.noLootTable();
            *///?}
        //?}
    }

    @Override
    //? if >=1.17 {
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new NeitherPortalBlockEntity(pos, state); }
    //?} else {
    /*public BlockEntity newBlockEntity(net.minecraft.world.level.BlockGetter level) { return new NeitherPortalBlockEntity(); }
    *///?}

    /**
     * The snapshot's book check, run before the game's own portal handling. A thrown written or writable book whose
     * text is not empty turns the touched portal into a neither portal to the dimension that text names, and is used
     * up. No book travels through. Returns whether the entity was such a book.
     */
    public static boolean throwIn(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof ItemEntity)) return false;
        List<String> pages = pages(((ItemEntity) entity).getItem());
        if (pages == null) return false;
        String text = DimHash.bookText(pages);
        if (!text.isEmpty() && !level.isClientSide()) {
            fill(level, pos, state, DimHash.of(text));
            entity.discard();
        }
        return true;
    }

    /** The pages as the snapshot read them: plain text of each, or null for anything but a book. */
    private static List<String> pages(ItemStack stack) {
        List<String> pages = new ArrayList<String>();
        //? if >=1.20.5 {
        if (stack.is(Items.WRITABLE_BOOK)) {
            WritableBookContent content = stack.get(DataComponents.WRITABLE_BOOK_CONTENT);
            if (content != null) for (Filterable<String> page : content.pages()) pages.add(page.raw());
            return pages;
        }
        if (!stack.is(Items.WRITTEN_BOOK)) return null;
        WrittenBookContent content = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (content == null) return Collections.singletonList(DimHash.INVALID_BOOK);
        for (Filterable<Component> page : content.pages()) pages.add(page.raw().getString());
        //?} else {
        /*// Before 1.20.5 the pages are in the tag, a written book's as JSON text, read as the snapshot read them.
        boolean written = stack.is(Items.WRITTEN_BOOK);
        if (!written && !stack.is(Items.WRITABLE_BOOK)) return null;
        net.minecraft.nbt.CompoundTag tag = stack.getTag();
        if (written && (tag == null || !net.minecraft.world.item.WrittenBookItem.makeSureTagIsValid(tag))) return Collections.singletonList(DimHash.INVALID_BOOK);
        if (tag == null) return pages;
        net.minecraft.nbt.ListTag list = tag.getList("pages", net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) pages.add(written ? page(list.getString(i)) : list.getString(i));
        *///?}
        return pages;
    }

    //? if <1.20.5 {
    /*private static String page(String json) {
        try {
            Component page = Component.Serializer.fromJson(json);
            if (page != null) return page.getString();
        } catch (Exception e) {
            // the snapshot showed text that is not JSON as it is
        }
        return json;
    }
    *///?}

    /** Replaces every block of the touched portal, in its plane, that is in exactly the touched state. */
    private static void fill(Level level, BlockPos start, BlockState touched, int dimension) {
        Direction.Axis axis = touched.getValue(AXIS);
        BlockState portal = BLOCK.defaultBlockState().setValue(AXIS, axis);
        Direction side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Set<BlockPos> seen = new HashSet<BlockPos>();
        Queue<BlockPos> queue = new ArrayDeque<BlockPos>();
        queue.add(start);
        for (BlockPos pos; (pos = queue.poll()) != null; ) {
            seen.add(pos);
            if (level.getBlockState(pos) != touched) continue;
            level.setBlock(pos, portal, 18);
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof NeitherPortalBlockEntity) ((NeitherPortalBlockEntity) entity).setDimension(dimension);
            for (BlockPos next : new BlockPos[]{pos.above(), pos.below(), pos.relative(side), pos.relative(side.getOpposite())}) {
                if (!seen.contains(next)) queue.add(next);
            }
        }
    }

    /**
     * What the mixins call. Mixin reads every class a mixin calls into while it patches a class, and on Forge 1.14.4
     * the event bus then loads that class's parent: a call straight into this block would load the patched
     * NetherPortalBlock in the middle of patching another class. The parent of this class is Object.
     */
    public static final class Hooks {
        public static boolean throwIn(BlockState state, Level level, BlockPos pos, Entity entity) {
            return NeitherPortalBlock.throwIn(state, level, pos, entity);
        }

        public static int dimension(Level level, BlockPos pos) {
            return NeitherPortalBlock.dimension(level, pos);
        }
        //? if <1.16 {

        /*public static boolean is(Block block) {
            return block == BLOCK;
        }

        /^* The block the game measures a portal with while it measures a neither portal, see PortalShapeMixin. ^/
        public static final ThreadLocal<Block> SHAPE = new ThreadLocal<Block>();

        /^* The game's measure of the portal at {@code pos}, taken with the neither portal's block where it is one, as in the snapshot. ^/
        public static net.minecraft.world.level.block.state.pattern.BlockPattern.BlockPatternMatch shape(net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
            if (level.getBlockState(pos).getBlock() == BLOCK) SHAPE.set(BLOCK);
            try {
                //? if >=1.15 {
                return NetherPortalBlock.getPortalShape(level, pos);
                //?} else {
                return ((NetherPortalBlock) Blocks.NETHER_PORTAL).getPortalShape(level, pos);
                //?}
            } finally {
                SHAPE.remove();
            }
        }
        *///?}
    }

    /** The tint of the portal's texture: the low three bytes of its number, white without a block entity. */
    public static int color(BlockGetter level, BlockPos pos) {
        BlockEntity portal = level != null && pos != null ? level.getBlockEntity(pos) : null;
        return portal instanceof NeitherPortalBlockEntity ? ((NeitherPortalBlockEntity) portal).dimension() & 0xFFFFFF : 0xFFFFFF;
    }

    /** The number this portal leads to, 0 if its block entity is missing. */
    public static int dimension(Level level, BlockPos pos) {
        BlockEntity portal = level.getBlockEntity(pos);
        return portal instanceof NeitherPortalBlockEntity ? ((NeitherPortalBlockEntity) portal).dimension() : 0;
    }

    /** Red, green and blue from the low three bytes; the red byte also makes the dust up to twice as big. */
    private static ParticleOptions dust(int dimension) {
        float scale = (float) (1.0 + (dimension >> 16 & 0xFF) / 255.0);
        //? if >=1.21.2 {
        return new DustParticleOptions(dimension & 0xFFFFFF, scale);
        //?} else if >=1.19.3 {
        /*return new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(dimension & 0xFFFFFF).toVector3f(), scale);
        *///?} else if >=1.17 {
        /*return new DustParticleOptions(new com.mojang.math.Vector3f(net.minecraft.world.phys.Vec3.fromRGB24(dimension & 0xFFFFFF)), scale);
        *///?} else {
        /*return new DustParticleOptions((dimension >> 16 & 0xFF) / 255.0F, (dimension >> 8 & 0xFF) / 255.0F, (dimension & 0xFF) / 255.0F, scale);
        *///?}
    }

    // Portals tell where they lead from 1.21; before, the entity asks (EntityMixin).
    //? if >=1.21 {
    @Override
    public TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        int dimension = dimension(level, pos);
        return dimension == 0 ? super.getPortalDestination(level, entity, pos) : GeneratedLevels.destination(level, entity, pos, dimension);
    }
    //?}

    /** The snapshot tested the frame with this portal's own block; the game's test only knows nether portal blocks. */
    @Override
    //? if >=1.21.2 {
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighbor, RandomSource random) {
    //?} else if >=1.20.5 {
    /*protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, net.minecraft.world.level.LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
    *///?} else {
    /*public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, net.minecraft.world.level.LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
    *///?}
        Direction.Axis axis = direction.getAxis();
        boolean sideways = state.getValue(AXIS) != axis && axis.isHorizontal();
        PortalFrame.World blocks = (x, y, z) -> {
            BlockState at = level.getBlockState(new BlockPos(x, y, z));
            if (at.is(this)) return PortalFrame.PORTAL;
            if (at.is(Blocks.OBSIDIAN)) return PortalFrame.OBSIDIAN;
            return at.isAir() || at.is(BlockTags.FIRE) ? PortalFrame.EMPTY : PortalFrame.OTHER;
        };
        boolean whole = PortalFrame.isComplete(blocks, pos.getX(), pos.getY(), pos.getZ(), state.getValue(AXIS) == Direction.Axis.X, level.getMinY());
        return !sideways && !neighbor.is(this) && !whole ? Blocks.AIR.defaultBlockState() : state;
    }

    /** The snapshot's portal sound and particles, with dust in the portal's color instead of portal particles. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.5F,
                random.nextFloat() * 0.4F + 0.8F, false);
        }
        for (int i = 0; i < 4; i++) {
            double x = (double) pos.getX() + random.nextFloat(), y = (double) pos.getY() + random.nextFloat(), z = (double) pos.getZ() + random.nextFloat();
            double dx = (random.nextFloat() - 0.5) * 0.5, dy = (random.nextFloat() - 0.5) * 0.5, dz = (random.nextFloat() - 0.5) * 0.5;
            int side = random.nextInt(2) * 2 - 1;
            if (!level.getBlockState(pos.west()).is(this) && !level.getBlockState(pos.east()).is(this)) {
                x = pos.getX() + 0.5 + 0.25 * side;
                dx = random.nextFloat() * 2.0F * side;
            } else {
                z = pos.getZ() + 0.5 + 0.25 * side;
                dz = random.nextFloat() * 2.0F * side;
            }
            BlockEntity portal = level.getBlockEntity(pos);
            level.addParticle(portal instanceof NeitherPortalBlockEntity ? dust(((NeitherPortalBlockEntity) portal).dimension()) : ParticleTypes.PORTAL,
                x, y, z, dx, dy, dz);
        }
    }
}
