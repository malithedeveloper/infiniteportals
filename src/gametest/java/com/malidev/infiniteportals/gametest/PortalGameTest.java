package com.malidev.infiniteportals.gametest;

//? if <1.21.5 {
import com.malidev.infiniteportals.block.NeitherPortalBlock;
import com.malidev.infiniteportals.block.NeitherPortalBlockEntity;
import com.malidev.infiniteportals.core.DimHash;
import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.Special;
import com.malidev.infiniteportals.world.GeneratedLevels;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PortalGameTest implements FabricGameTest {
    private static final int HELLO = DimHash.of("hello world");

    /** An obsidian frame 4 wide and 5 high along x, filled with {@code inside}. Returns the bottom left inner block. */
    private static BlockPos portal(GameTestHelper helper, BlockState inside) {
        for (int x = 0; x < 4; x++) for (int y = 1; y < 6; y++) {
            if (x == 0 || x == 3 || y == 1 || y == 5) helper.setBlock(new BlockPos(x, y, 1), Blocks.OBSIDIAN.defaultBlockState());
        }
        for (int x = 1; x < 3; x++) for (int y = 2; y < 5; y++) helper.setBlock(new BlockPos(x, y, 1), inside);
        return new BlockPos(1, 2, 1);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static ItemEntity throwBook(GameTestHelper helper, BlockPos inner, String text) {
        ItemStack book = new ItemStack(Items.WRITABLE_BOOK);
        book.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(List.of(Filterable.passThrough(text))));
        BlockPos at = helper.absolutePos(inner.above());
        ItemEntity item = new ItemEntity(helper.getLevel(), at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, book, 0, 0, 0);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    /** A second book sends an existing neither portal somewhere else; only the server learns of it, as in the snapshot. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void secondBookRetargets(GameTestHelper helper) {
        BlockPos inner = portal(helper, Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, net.minecraft.core.Direction.Axis.X));
        ItemEntity first = throwBook(helper, inner, "hello world");
        helper.runAfterDelay(20, () -> {
            check(first.isRemoved(), "first book still there");
            ItemEntity second = throwBook(helper, inner, "cat");
            helper.succeedWhen(() -> {
                check(second.isRemoved(), "second book still there");
                NeitherPortalBlockEntity entity = (NeitherPortalBlockEntity) helper.getBlockEntity(new BlockPos(2, 4, 1));
                check(entity.dimension() == DimHash.of("cat"), "portal leads to " + entity.dimension());
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bookTurnsNetherPortal(GameTestHelper helper) {
        BlockPos inner = portal(helper, Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, net.minecraft.core.Direction.Axis.X));
        ItemEntity item = throwBook(helper, inner, "hello world");
        helper.succeedWhen(() -> {
            check(item.isRemoved(), "book still there");
            for (int x = 1; x < 3; x++) for (int y = 2; y < 5; y++) {
                BlockPos pos = new BlockPos(x, y, 1);
                helper.assertBlockPresent(NeitherPortalBlock.BLOCK, pos);
                NeitherPortalBlockEntity entity = (NeitherPortalBlockEntity) helper.getBlockEntity(pos);
                check(entity.dimension() == HELLO, "portal leads to " + entity.dimension());
            }
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void generatedLevelExists(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(GeneratedLevels.key(HELLO));
        check(level != null, "no level");
        GeneratedDimension spec = GeneratedDimension.of(HELLO);
        check(level.dimensionType().hasSkyLight() == spec.skylight && level.dimensionType().hasCeiling() == spec.hasCeiling
            && level.dimensionType().ultraWarm() == spec.ultraWarm && level.dimensionType().natural() == spec.natural, "dimension type flags");
        // Features and structures change a few blocks afterwards; the bulk of the chunk is core's terrain.
        int[] blocks = new int[2];
        net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunk(0, 0);
        new com.malidev.infiniteportals.core.gen.terrain.Terrain(spec, level.getSeed()).fill(0, 0, (x, y, z, state) -> {
            blocks[0]++;
            if (chunk.getBlockState(new BlockPos(x, y, z)) == com.malidev.infiniteportals.world.GeneratedChunkGenerator.state(state)) blocks[1]++;
        });
        check(blocks[0] > 0 && blocks[1] >= blocks[0] * 9 / 10, "chunk 0 0 matches core in " + blocks[1] + " of " + blocks[0] + " blocks");
        check(level.getTimeOfDay(0.0F) == spec.timeOfDay(level.getDayTime()), "time of day");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void warpCommand(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.getLevel().getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack(), "warp hello world");
        helper.succeedWhen(() -> {
            check(player.level().dimension().equals(GeneratedLevels.key(HELLO)), "player in " + player.level().dimension().location());
            check(player.getX() == 0.0 && player.getZ() == 0.0 && !player.level().getBlockState(player.blockPosition().below()).isAir(), "player at " + player.position());
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void netherPortalLeadsHome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(GeneratedLevels.key(HELLO));
        BlockPos base = new BlockPos(64, 150, 64);
        level.setChunkForced(base.getX() >> 4, base.getZ() >> 4, true);
        for (int x = 0; x < 4; x++) for (int y = 0; y < 5; y++) {
            boolean edge = x == 0 || x == 3 || y == 0 || y == 4;
            level.setBlock(base.offset(x, y, 0), edge ? Blocks.OBSIDIAN.defaultBlockState()
                : Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, net.minecraft.core.Direction.Axis.X), 18);
        }
        Pig pig = EntityType.PIG.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        pig.moveTo(base.getX() + 1.5, base.getY() + 1, base.getZ() + 0.5);
        level.addFreshEntity(pig);
        UUID id = pig.getUUID();
        helper.succeedWhen(() -> check(helper.getLevel().getServer().overworld().getEntity(id) != null, "pig not back in the overworld"));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void pigTravelsAndReturns(GameTestHelper helper) {
        BlockState neither = NeitherPortalBlock.BLOCK.defaultBlockState().setValue(NetherPortalBlock.AXIS, net.minecraft.core.Direction.Axis.X);
        BlockPos inner = portal(helper, neither);
        for (int x = 1; x < 3; x++) for (int y = 2; y < 5; y++) ((NeitherPortalBlockEntity) helper.getBlockEntity(new BlockPos(x, y, 1))).setDimension(HELLO);
        Pig pig = helper.spawn(EntityType.PIG, inner);
        UUID id = pig.getUUID();
        helper.succeedWhen(() -> {
            ServerLevel target = helper.getLevel().getServer().getLevel(GeneratedLevels.key(HELLO));
            check(target.getEntity(id) != null, "pig not in the generated dimension");
        });
    }

    /** Chunk 0 0 of every hand-made dimension generates and decorates, and the three biomes the snapshot added load. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400)
    public void everySpecialGenerates(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        for (Special special : Special.values()) {
            ServerLevel level = GeneratedLevels.level(server, special.id);
            check(level != null, special + ": no level");
            level.getChunk(0, 0);
        }
        biome(server, Special.G03, "between");
        biome(server, Special.G06, "shapes");
        biome(server, Special.G33, "busy");
        helper.succeed();
    }

    private static void biome(MinecraftServer server, Special special, String name) {
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome = GeneratedLevels.level(server, special.id).getBiome(new BlockPos(8, 64, 8));
        check(biome.is(ResourceLocation.withDefaultNamespace(name)), special + " has the biome " + biome.getRegisteredName());
    }

    /**
     * The llama dimension: bedrock with the llama room in every chunk, the room's block entities upgraded from the
     * snapshot's data, and its portals found in the chunks a portal search generates.
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400)
    public void llamaDimension(GameTestHelper helper) {
        ServerLevel level = GeneratedLevels.level(helper.getLevel().getServer(), Special.G13.id);
        level.getChunk(0, 1);
        check(level.getBlockState(new BlockPos(0, 0, 0)).is(Blocks.BEDROCK), "no bedrock at 0 0 0");
        check(level.getBlockEntity(new BlockPos(15, 65, 8)) instanceof ChestBlockEntity, "no chest at 15 65 8");
        BlockEntity sign = level.getBlockEntity(new BlockPos(10, 66, 16));
        check(sign instanceof SignBlockEntity && "ENJOY!".equals(((SignBlockEntity) sign).getFrontText().getMessage(1, false).getString()),
            "sign at 10 66 16: " + sign);
        java.util.Optional<BlockPos> portal = level.getPortalForcer().findClosestPortalPosition(new BlockPos(1000, 64, 1000), false, level.getWorldBorder());
        check(portal.isPresent() && level.getBlockState(portal.get()).is(Blocks.NETHER_PORTAL), "portal found near 1000 64 1000: " + portal);
        helper.succeed();
    }

    /** The fleet's chests: the snapshot's loot table and its book function load, and give a written book of orders. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void fleetOrders(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pos);
        chest.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
            ResourceLocation.withDefaultNamespace("chests/fleet_orders")), 1L);
        chest.unpackLootTable(null);
        int books = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            net.minecraft.world.item.component.WrittenBookContent content = chest.getItem(i).get(DataComponents.WRITTEN_BOOK_CONTENT);
            if (content != null && "Orders".equals(content.title().raw())) books++;
        }
        check(books == 1, books + " books of orders");
        helper.succeed();
    }
}
//?} else {
/*// ponytail: Fabric API 1.21.5 replaced this game test API; the self test (src/main SelfTest) covers these checks on
// every version until the tests move to the new one. The empty class keeps the entrypoint and the client tests working.
public class PortalGameTest {}
*///?}
