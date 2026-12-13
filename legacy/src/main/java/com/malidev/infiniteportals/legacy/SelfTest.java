package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.DimHash;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.Special;
import com.malidev.infiniteportals.core.gen.BlockStates;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.BlockPortal;
//? if >=1.8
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
//? if >=1.8
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Run with -Dinfiniteportals.selftest=true on a dedicated server: checks the port in a running game, writes PASS or
 * FAIL and the failures to selftest-result.txt and stops the server.
 * Public because the event bus of Forge 1.7.10 calls its listeners from a class of its own.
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
        ForgeChunkManager.setForcedChunkLoadingCallback(LegacyEntry.instance, (tickets, world) -> {});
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
        // An unregistered block would work in this world, but not be saved.
        check(net.minecraft.block.Block.getBlockFromName("infiniteportals:neither_portal") == NeitherPortal.BLOCK, "neither portal not registered");
        String blocks = LegacyStates.TABLE.check();
        check(blocks == null, "legacy blocks: " + blocks);
        int log = BlockStates.id("minecraft:oak_log[axis=x]");
        //? if >=1.8 {
        check(LegacyStates.id(LegacyStates.state(log)) == log, "oak log does not come back as itself");
        check(LegacyStates.state(BlockStates.id("minecraft:cave_air")) == Blocks.AIR.getDefaultState(), "cave air is not air");
        //?} else {
        /*int key = LegacyStates.state(log);
        check(LegacyStates.id(net.minecraft.block.Block.getBlockById(key >> 4), key & 15) == log, "oak log does not come back as itself");
        check(LegacyStates.state(BlockStates.id("minecraft:cave_air")) == 0, "cave air is not air");
        *///?}
        snapshotBlocks();
        generated();
        for (Special special : Special.values()) {
            WorldServer world = Dimensions.world(server, special.id);
            if (world == null) failures.add(special + ": no world");
            else world.getChunk(0, 0);
        }
        portals();
        // 1.7.10 has no /execute and no entity there gives commands; the client self test runs /warp.
        //? if >=1.8
        warp();
    }

    /** The world of "hello world": its provider, and the bulk of chunk 0 0 as core's terrain. */
    private void generated() {
        WorldServer world = Dimensions.world(server, HELLO);
        if (world == null || !(world.provider instanceof GeneratedProvider)) {
            failures.add("no generated world for hello world");
            return;
        }
        InfiniteDimension spec = Dimensions.spec(world);
        //? if >=1.8 {
        check(world.provider.doesWaterVaporize() == spec.isUltraWarm(), "provider flags");
        //?} else
        /*check(world.provider.isHellWorld == spec.isUltraWarm(), "provider flags");*/
        check(world.getSaveHandler().getWorldDirectory() != null && world.provider.getSaveFolder().equals("dimensions/_generated/" + HELLO), "save folder");
        // Decoration changes a few blocks afterwards; the bulk of the chunk is core's terrain.
        final int[] count = new int[2];
        final Chunk chunk = world.getChunk(0, 0);
        spec.fill(0, 0, (x, y, z, state) -> {
            count[0]++;
            //? if >=1.8 {
            if (chunk.getBlockState(new BlockPos(x, y, z)) == LegacyStates.state(state)) count[1]++;
            //?} else {
            /*int key = net.minecraft.block.Block.getIdFromBlock(chunk.getBlock(x, y, z)) << 4 | chunk.getBlockMetadata(x, y, z);
            if (key == LegacyStates.state(state)) count[1]++;
            *///?}
        });
        check(count[0] > 0 && count[1] >= count[0] * 9 / 10, "chunk 0 0 matches core in " + count[1] + " of " + count[0] + " blocks");
    }

    /**
     * A book turns a nether portal into a neither portal to its text; a second book retargets it; a pig goes through a
     * neither portal; a nether portal inside a generated dimension leads home.
     */
    //? if >=1.8 {
    private void portals() {
        final WorldServer overworld = server.getWorld(0);
        final BlockPos base = overworld.getSpawnPoint().add(16, 0, 16).up(200 - overworld.getSpawnPoint().getY());
        frame(overworld, base, nether());
        final EntityItem first = throwBook(overworld, base.add(1, 1, 0), "hello world");
        waits.add(() -> {
            if (!first.isDead) return "book still there";
            for (int x = 1; x < 3; x++) for (int y = 1; y < 4; y++) {
                BlockPos pos = base.add(x, y, 0);
                if (overworld.getBlockState(pos).getBlock() != NeitherPortal.BLOCK) return "no neither portal at " + pos;
                if (NeitherPortal.dimension(overworld, pos) != HELLO) return "portal at " + pos + " leads to " + NeitherPortal.dimension(overworld, pos);
            }
            return null;
        });

        final BlockPos retarget = base.add(0, 0, 16);
        frame(overworld, retarget, NeitherPortal.BLOCK.getDefaultState().withProperty(BlockPortal.AXIS, EnumFacing.Axis.X));
        final EntityItem second = throwBook(overworld, retarget.add(1, 1, 0), "cat");
        waits.add(() -> second.isDead && NeitherPortal.dimension(overworld, retarget.add(2, 3, 0)) == DimHash.of("cat")
            ? null : "second book did not retarget the portal");

        final BlockPos travel = base.add(0, 0, 32);
        frame(overworld, travel, NeitherPortal.BLOCK.getDefaultState().withProperty(BlockPortal.AXIS, EnumFacing.Axis.X));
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
    //?} else {
    /*private void portals() {
        final WorldServer overworld = server.worldServerForDimension(0);
        final int x = overworld.getSpawnPoint().posX + 16, y = 200, z = overworld.getSpawnPoint().posZ + 16;
        frame(overworld, x, y, z, Blocks.portal);
        final EntityItem first = throwBook(overworld, x + 1, y + 1, z, "hello world");
        waits.add(() -> {
            if (!first.isDead) return "book still there";
            for (int i = 1; i < 3; i++) for (int j = 1; j < 4; j++) {
                if (overworld.getBlock(x + i, y + j, z) != NeitherPortal.BLOCK) return "no neither portal at " + (x + i) + " " + (y + j);
                int to = NeitherPortal.dimension(overworld, x + i, y + j, z);
                if (to != HELLO) return "portal at " + (x + i) + " " + (y + j) + " leads to " + to;
            }
            return null;
        });

        final int retarget = z + 16;
        frame(overworld, x, y, retarget, NeitherPortal.BLOCK);
        final EntityItem second = throwBook(overworld, x + 1, y + 1, retarget, "cat");
        waits.add(() -> second.isDead && NeitherPortal.dimension(overworld, x + 2, y + 3, retarget) == DimHash.of("cat")
            ? null : "second book did not retarget the portal");

        final int travel = z + 32;
        frame(overworld, x, y, travel, NeitherPortal.BLOCK);
        for (int i = 1; i < 3; i++) for (int j = 1; j < 4; j++) ((NeitherPortalTile) overworld.getTileEntity(x + i, y + j, travel)).setDimension(HELLO);
        final WorldServer hello = Dimensions.world(server, HELLO);
        final UUID away = pig(overworld, x + 1, y + 1, travel).getUniqueID();
        waits.add(() -> find(hello, away) != null ? null : "pig not in the generated dimension");

        frame(hello, 64, 150, 64, Blocks.portal);
        frame(hello, x, y, travel, Blocks.portal);
        frame(overworld, 64, 150, 64, Blocks.portal);
        final UUID back = pig(hello, 65, 151, 64).getUniqueID();
        waits.add(() -> find(overworld, back) != null ? null : "pig not back in the overworld");
    }
    *///?}

    //? if >=1.8 {
    /** /warp, run by any entity: it lands in the text's dimension on the highest block of chunk 0 0. */
    private void warp() {
        WorldServer overworld = server.getWorld(0);
        final WorldServer hello = Dimensions.world(server, HELLO);
        force(hello, 0, 0);
        BlockPos start = overworld.getSpawnPoint().add(-16, 0, -16);
        force(overworld, start.getX(), start.getZ());
        final UUID id = pig(overworld, overworld.getTopSolidOrLiquidBlock(start)).getUniqueID();
        server.getCommandManager().executeCommand(server, "execute " + id + " ~ ~ ~ warp hello world");
        waits.add(() -> {
            Entity pig = find(hello, id);
            return pig != null && pig.posX < 15 && pig.posZ < 15 ? null : "warp did not bring the pig to hello world";
        });
    }

    //?}

    /** The snapshot's other blocks stand for its states; a box gives the snapshot's book; an ant walks; the advancement is there. */
    private void snapshotBlocks() {
        check(net.minecraft.block.Block.getBlockFromName("infiniteportals:cursor") == SnapshotBlocks.CURSOR
            && net.minecraft.block.Block.getBlockFromName("infiniteportals:book_box") == SnapshotBlocks.BOOK_BOX, "blocks not registered");
        // What the snapshot's own code gives for a box facing north at 1605 200 1664.
        String title = SnapshotBlocks.BookBoxBlock.book(2, 1605, 200, 1664).getTagCompound().getString("title");
        check("100/104/0/10/200".equals(title), "book box gave " + title);
        // Forge reads a mod's advancements where its classes are: in a jar, but in development a folder without assets.
        //? if >=1.12 {
        if (net.minecraftforge.fml.common.Loader.instance().getIndexedModList().get("infiniteportals").getSource().isFile())
            check(server.getAdvancementManager().getAdvancement(new net.minecraft.util.ResourceLocation("infiniteportals", "adventure/almost_there")) != null, "no advancement Almost there");
        //?}
        // On white concrete, wool before 1.12, an ant turns right, blackens what it stands on and steps on.
        //? if >=1.8 {
        check(LegacyStates.state(BlockStates.id("minecraft:ant[facing=east]")) == SnapshotBlocks.ANT.getStateFromMeta(3), "the snapshot's ant is not the ant");
        final WorldServer overworld = server.getWorld(0);
        final BlockPos ant = new BlockPos((overworld.getSpawnPoint().getX() & ~15) + 40, 200, (overworld.getSpawnPoint().getZ() & ~15) + 56);
        force(overworld, ant.getX(), ant.getZ());
        final IBlockState white = SnapshotBlocks.concrete("white"), black = SnapshotBlocks.concrete("black");
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) overworld.setBlockState(ant.add(x, -1, z), white, 2);
        overworld.setBlockState(ant, SnapshotBlocks.ANT.getDefaultState(), 3);
        waits.add(() -> overworld.isAirBlock(ant) && overworld.getBlockState(ant.down()) == black ? null : "the ant did not step");
        //?} else {
        /*check(LegacyStates.state(BlockStates.id("minecraft:ant[facing=east]")) == (net.minecraft.block.Block.getIdFromBlock(SnapshotBlocks.ANT) << 4 | 3), "the snapshot's ant is not the ant");
        final WorldServer overworld = server.worldServerForDimension(0);
        final int x = (overworld.getSpawnPoint().posX & ~15) + 40, y = 200, z = (overworld.getSpawnPoint().posZ & ~15) + 56;
        force(overworld, x, z);
        final int white = SnapshotBlocks.concrete("white"), black = SnapshotBlocks.concrete("black");
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) overworld.setBlock(x + i, y - 1, z + j, net.minecraft.block.Block.getBlockById(white >> 4), white & 15, 2);
        overworld.setBlock(x, y, z, SnapshotBlocks.ANT, 2, 3);
        waits.add(() -> overworld.isAirBlock(x, y, z)
            && (net.minecraft.block.Block.getIdFromBlock(overworld.getBlock(x, y - 1, z)) << 4 | overworld.getBlockMetadata(x, y - 1, z)) == black ? null : "the ant did not step");
        *///?}
    }

    private static void force(World world, int x, int z) {
        ForgeChunkManager.Ticket ticket = ForgeChunkManager.requestTicket(LegacyEntry.instance, world, ForgeChunkManager.Type.NORMAL);
        ForgeChunkManager.forceChunk(ticket, new net.minecraft.util.math.ChunkPos(x >> 4, z >> 4));
    }

    //? if >=1.8 {
    private static void frame(World world, BlockPos base, IBlockState inside) {
        force(world, base.getX(), base.getZ());
        for (int x = 0; x < 4; x++) for (int y = 0; y < 5; y++) {
            boolean edge = x == 0 || x == 3 || y == 0 || y == 4;
            world.setBlockState(base.add(x, y, 0), edge ? Blocks.OBSIDIAN.getDefaultState() : inside, 18);
        }
    }

    private static IBlockState nether() {
        return Blocks.PORTAL.getDefaultState().withProperty(BlockPortal.AXIS, EnumFacing.Axis.X);
    }
    //?} else {
    /*/^* A portal frame along x, its inside of this block with the metadata of that axis. ^/
    private static void frame(World world, int x, int y, int z, net.minecraft.block.Block inside) {
        force(world, x, z);
        for (int i = 0; i < 4; i++) for (int j = 0; j < 5; j++) {
            boolean edge = i == 0 || i == 3 || j == 0 || j == 4;
            world.setBlock(x + i, y + j, z, edge ? Blocks.obsidian : inside, edge ? 0 : 1, 2);
        }
    }
    *///?}

    /**
     * The living entity with this id. The id map can lose an entity that changed dimension, since unloading its old copy
     * removes the same id, so the loaded list is searched.
     */
    private static Entity find(World world, UUID id) {
        for (Object each : world.loadedEntityList) {
            Entity entity = (Entity) each;
            if (!entity.isDead && entity.getUniqueID().equals(id)) return entity;
        }
        return null;
    }

    //? if >=1.8 {
    private static Entity pig(World world, BlockPos at) {
        return pig(world, at.getX(), at.getY(), at.getZ());
    }

    private static EntityItem throwBook(World world, BlockPos at, String text) {
        return throwBook(world, at.getX(), at.getY(), at.getZ(), text);
    }
    //?}

    private static Entity pig(World world, int x, int y, int z) {
        EntityPig pig = new EntityPig(world);
        pig.setLocationAndAngles(x + 0.5, y, z + 0.5, 0.0F, 0.0F);
        world.spawnEntity(pig);
        return pig;
    }

    private static EntityItem throwBook(World world, int x, int y, int z, String text) {
        ItemStack book = new ItemStack(Items.WRITABLE_BOOK);
        NBTTagList pages = new NBTTagList();
        pages.appendTag(new NBTTagString(text));
        book.setTagInfo("pages", pages);
        EntityItem item = new EntityItem(world, x + 0.5, y + 0.2, z + 0.5, book);
        item.motionX = item.motionY = item.motionZ = 0.0;
        world.spawnEntity(item);
        return item;
    }
}
