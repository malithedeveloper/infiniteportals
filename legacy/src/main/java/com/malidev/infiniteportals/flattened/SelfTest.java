package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.DimHash;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.Special;
import com.malidev.infiniteportals.core.gen.BlockStates;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.BlockWall;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.gen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Run with -Dinfiniteportals.selftest=true on a dedicated server: checks the port in a running game, writes PASS or
 * FAIL and the failures to selftest-result.txt and stops the server.
 */
public final class SelfTest {
    static final boolean ON = Boolean.getBoolean("infiniteportals.selftest");
    private static final int HELLO = DimHash.of("hello world");
    private static final int TIMEOUT = 600;
    private final List<String> failures = new ArrayList<String>();
    private final List<Wait> waits = new ArrayList<Wait>();
    private final MinecraftServer server;
    private int tick;

    private interface Wait {
        /** Null once satisfied, else what is still missing. */
        String missing();
    }

    private SelfTest(MinecraftServer server) {
        this.server = server;
    }

    static void start(MinecraftServer server) {
        MinecraftForge.EVENT_BUS.register(new SelfTest(server));
    }

    private void check(boolean condition, String message) {
        if (!condition) failures.add(message);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || tick < 0) return;
        if (++tick == 1) {
            try {
                setup();
            } catch (Throwable error) {
                failures.add("setup threw " + error);
                error.printStackTrace();
            }
            return;
        }
        // A check counts once it has held: entities that went through a portal may unload with their chunk later.
        List<String> missing = new ArrayList<String>();
        for (Iterator<Wait> it = waits.iterator(); it.hasNext(); ) {
            String what = it.next().missing();
            if (what == null) it.remove();
            else missing.add(what);
        }
        if (missing.isEmpty() || tick > TIMEOUT) {
            failures.addAll(missing);
            tick = -1;
            String result = failures.isEmpty() ? "PASS" : "FAIL\n" + String.join("\n", failures);
            System.out.println("infiniteportals self test: " + result);
            try {
                Files.write(Paths.get("selftest-result.txt"), (result + "\n").getBytes(StandardCharsets.UTF_8));
            } catch (IOException error) {
                error.printStackTrace();
            }
            server.initiateShutdown();
        }
    }

    private void setup() {
        int log = BlockStates.id("minecraft:oak_log[axis=x]");
        check(States.id(States.state(log)) == log, "oak log does not come back as itself");
        check(state("minecraft:crimson_planks") == Blocks.OAK_PLANKS.getDefaultState(), "crimson planks are not oak planks");
        check(state("minecraft:spruce_wall_sign[facing=east,waterlogged=false]").getBlock() == Blocks.WALL_SIGN, "spruce wall sign is not a wall sign");
        check(state("minecraft:andesite_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]") == Blocks.ANDESITE.getDefaultState(),
            "andesite stairs are not andesite");
        check(state("minecraft:cobblestone_wall[east=low,north=none,south=tall,up=true,waterlogged=false,west=none]").get(BlockWall.EAST),
            "a low wall side is not a side");
        check(state("minecraft:no_such_block") == Blocks.STONE.getDefaultState(), "an unknown block is not stone");
        snapshotBlocks();
        generated();
        for (Special special : Special.values()) {
            WorldServer world = Dimensions.world(server, special.id);
            if (world == null) failures.add(special + ": no world");
            else world.getChunk(0, 0);
        }
        portals();
        warp();
    }

    private static IBlockState state(String name) {
        return States.state(BlockStates.id(name));
    }

    /** The world of "hello world": its dimension, its folder, and the bulk of chunk 0 0 as core's terrain. */
    private void generated() {
        WorldServer world = Dimensions.world(server, HELLO);
        if (world == null || !(world.dimension instanceof SnapshotDimension)) {
            failures.add("no generated world for hello world");
            return;
        }
        InfiniteDimension spec = Dimensions.spec(world);
        check(world.dimension.doesWaterVaporize() == spec.isUltraWarm(), "dimension flags");
        File root = new File("world");
        check(world.dimension.getType().getDirectory(root).equals(new File(root, "_generated/" + HELLO)), "save folder");
        // Decoration changes a few blocks afterwards; the bulk of the chunk is core's terrain.
        final int[] count = new int[2];
        final Chunk chunk = world.getChunk(0, 0);
        spec.fill(0, 0, (x, y, z, state) -> {
            count[0]++;
            if (chunk.getBlockState(new BlockPos(x, y, z)) == States.state(state)) count[1]++;
        });
        check(count[0] > 0 && count[1] >= count[0] * 9 / 10, "chunk 0 0 matches core in " + count[1] + " of " + count[0] + " blocks");
    }

    /**
     * A book turns a nether portal into a neither portal to its text; a second book retargets it; a pig goes through a
     * neither portal; a nether portal inside a generated dimension leads home.
     */
    private void portals() {
        final WorldServer overworld = server.getWorld(DimensionType.OVERWORLD);
        final BlockPos base = overworld.getSpawnPoint().add(16, 0, 16).up(200 - overworld.getSpawnPoint().getY());
        frame(overworld, base, nether());
        final EntityItem first = throwBook(overworld, base.add(1, 1, 0), "hello world");
        waits.add(() -> {
            if (first.isAlive()) return "book still there";
            for (int x = 1; x < 3; x++) for (int y = 1; y < 4; y++) {
                BlockPos pos = base.add(x, y, 0);
                if (overworld.getBlockState(pos).getBlock() != NeitherPortal.BLOCK) return "no neither portal at " + pos;
                if (NeitherPortal.dimension(overworld, pos) != HELLO) return "portal at " + pos + " leads to " + NeitherPortal.dimension(overworld, pos);
            }
            return null;
        });

        final BlockPos retarget = base.add(0, 0, 16);
        frame(overworld, retarget, NeitherPortal.BLOCK.getDefaultState().with(BlockPortal.AXIS, EnumFacing.Axis.X));
        final EntityItem second = throwBook(overworld, retarget.add(1, 1, 0), "cat");
        waits.add(() -> !second.isAlive() && NeitherPortal.dimension(overworld, retarget.add(2, 3, 0)) == DimHash.of("cat")
            ? null : "second book did not retarget the portal");

        final BlockPos travel = base.add(0, 0, 32);
        frame(overworld, travel, NeitherPortal.BLOCK.getDefaultState().with(BlockPortal.AXIS, EnumFacing.Axis.X));
        for (int x = 1; x < 3; x++) for (int y = 1; y < 4; y++) ((NeitherPortalTile) overworld.getTileEntity(travel.add(x, y, 0))).setDimension(HELLO);
        final WorldServer hello = Dimensions.world(server, HELLO);
        final UUID away = pig(overworld, travel.add(1, 1, 0)).getUniqueID();
        waits.add(() -> find(hello, away) != null ? null : "pig not in the generated dimension");

        // Only players build an exit portal, as in the snapshot, so the pigs get theirs.
        BlockPos home = new BlockPos(64, 150, 64);
        frame(hello, home, nether());
        frame(hello, travel, nether());
        frame(overworld, home, nether());
        final UUID back = pig(hello, home.add(1, 1, 0)).getUniqueID();
        waits.add(() -> find(overworld, back) != null ? null : "pig not back in the overworld");
    }

    /** /warp, run by any entity: it lands in the text's dimension on the highest block of chunk 0 0. */
    private void warp() {
        WorldServer overworld = server.getWorld(DimensionType.OVERWORLD);
        final WorldServer hello = Dimensions.world(server, HELLO);
        force(hello, 0, 0);
        BlockPos start = overworld.getSpawnPoint().add(-16, 0, -16);
        force(overworld, start.getX(), start.getZ());
        final UUID id = pig(overworld, overworld.getHeight(Heightmap.Type.MOTION_BLOCKING, start)).getUniqueID();
        server.getCommandManager().handleCommand(server.getCommandSource(), "execute as " + id + " run warp hello world");
        waits.add(() -> {
            Entity pig = find(hello, id);
            return pig != null && pig.posX < 15 && pig.posZ < 15 ? null : "warp did not bring the pig to hello world";
        });
    }

    /** Keeps the chunks around a place loaded, so that the entities there move. */
    /** The snapshot's other blocks and its advancement are there; a box gives the book the snapshot gave; an ant walks. */
    private void snapshotBlocks() {
        check(state("minecraft:ant[facing=east]") == SnapshotBlocks.ANT.getDefaultState().with(SnapshotBlocks.FACING, net.minecraft.util.EnumFacing.EAST), "the snapshot's ant is not the ant");
        for (String name : new String[]{"book_box", "cursor", "footprint", "fine_item"})
            check(net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new net.minecraft.util.ResourceLocation("infiniteportals", name)), "item " + name + " not registered");
        check(net.minecraft.util.registry.IRegistry.CUSTOM_STAT.containsKey(SnapshotBlocks.CHANGE_DIMENSION), "no stat for changes of dimension");
        check(server.getAdvancementManager().getAdvancement(new net.minecraft.util.ResourceLocation("minecraft", "adventure/almost_there")) != null, "no advancement Almost there");
        // What the snapshot's own code gives for a box facing north at 1605 200 1664.
        net.minecraft.nbt.NBTTagCompound book = SnapshotBlocks.BookBoxBlock.book(SnapshotBlocks.bookBox.getDefaultState(), new BlockPos(1605, 200, 1664)).getTag();
        String first = net.minecraft.util.text.ITextComponent.Serializer.fromJson(book.getList("pages", 8).getString(0)).getString();
        check("100/104/0/10/200".equals(book.getString("title")) && first.startsWith("kp,,irp.hqjsldxxwjk") && first.length() == 128, "book box gave " + book.getString("title") + ": " + first);
        // On white concrete an ant turns right, blackens the concrete and steps on.
        final WorldServer overworld = server.getWorld(DimensionType.OVERWORLD);
        final BlockPos ant = new BlockPos(1608, 200, 1664);
        force(overworld, ant.getX(), ant.getZ());
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) overworld.setBlockState(ant.add(x, -1, z), Blocks.WHITE_CONCRETE.getDefaultState(), 2);
        overworld.setBlockState(ant, SnapshotBlocks.ANT.getDefaultState(), 3);
        waits.add(() -> overworld.isAirBlock(ant) && overworld.getBlockState(ant.down()).getBlock() == Blocks.BLACK_CONCRETE ? null : "the ant did not step");
    }

    private static void force(World world, int x, int z) {
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) world.setChunkForced((x >> 4) + i, (z >> 4) + j, true);
    }

    private static void frame(World world, BlockPos base, IBlockState inside) {
        force(world, base.getX(), base.getZ());
        for (int x = 0; x < 4; x++) for (int y = 0; y < 5; y++) {
            boolean edge = x == 0 || x == 3 || y == 0 || y == 4;
            world.setBlockState(base.add(x, y, 0), edge ? Blocks.OBSIDIAN.getDefaultState() : inside, 18);
        }
    }

    private static IBlockState nether() {
        return Blocks.NETHER_PORTAL.getDefaultState().with(BlockPortal.AXIS, EnumFacing.Axis.X);
    }

    /**
     * The living entity with this id. The id map can lose an entity that changed dimension, since unloading its old copy
     * removes the same id, so the loaded list is searched.
     */
    private static Entity find(World world, UUID id) {
        for (Entity entity : world.loadedEntityList) if (entity.isAlive() && entity.getUniqueID().equals(id)) return entity;
        return null;
    }

    private static Entity pig(World world, BlockPos at) {
        EntityPig pig = new EntityPig(world);
        pig.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        world.spawnEntity(pig);
        return pig;
    }

    private static EntityItem throwBook(World world, BlockPos at, String text) {
        ItemStack book = new ItemStack(Items.WRITABLE_BOOK);
        NBTTagList pages = new NBTTagList();
        pages.add(new NBTTagString(text));
        book.setTagInfo("pages", pages);
        EntityItem item = new EntityItem(world, at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, book);
        item.motionX = item.motionY = item.motionZ = 0.0;
        world.spawnEntity(item);
        return item;
    }
}
