package com.malidev.infiniteportals;

//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
//?}
import com.malidev.infiniteportals.block.BookBoxBlock;
import com.malidev.infiniteportals.block.NeitherPortalBlock;
import com.malidev.infiniteportals.block.NeitherPortalBlockEntity;
import com.malidev.infiniteportals.core.DimHash;
import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.core.gen.terrain.Terrain;
import com.malidev.infiniteportals.core.Special;
import com.malidev.infiniteportals.world.GeneratedChunkGenerator;
import com.malidev.infiniteportals.world.GeneratedLevels;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
//? if >=1.21.2 {
import net.minecraft.world.entity.EntitySpawnReason;
//?}
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The same checks on every target, inside a dedicated server: ./gradlew :TARGET:runSelftest. It runs only with
 * -Dinfiniteportals.selftest=true, writes PASS or the failures to selftest-result.txt in the server folder, and stops
 * the server. Each check names what the snapshot does; core's own tests prove core against the snapshot itself.
 */
public final class SelfTest {
    public static final boolean ON = Boolean.getBoolean("infiniteportals.selftest");
    private static final int HELLO = DimHash.of("hello world");
    /** Far from spawn, so nothing else loads or changes these chunks. */
    private static final BlockPos BASE = new BlockPos(1600, 200, 1600);
    private static final int TIMEOUT = 600;

    private static final List<String> failures = new ArrayList<String>();
    private static final List<Wait> waits = new ArrayList<Wait>();
    private static int tick;
    private static volatile boolean done;

    private SelfTest() {}

    private interface Wait {
        /** Null once satisfied, else what is still missing. */
        String missing();
    }

    private static void check(boolean condition, String message) {
        if (!condition) failures.add(message);
    }

    /** Called at the end of every server tick. */
    public static void tick(MinecraftServer server) {
        if (done) return;
        if (++tick == 1) {
            try {
                start(server);
            } catch (Throwable error) {
                failures.add("setup threw " + error);
                error.printStackTrace();
            }
            return;
        }
        // A check counts once it has held: entities that went through a portal unload with its chunk later on.
        List<String> missing = new ArrayList<String>();
        for (java.util.Iterator<Wait> it = waits.iterator(); it.hasNext(); ) {
            String what = it.next().missing();
            if (what == null) it.remove();
            else missing.add(what);
        }
        if (missing.isEmpty() || tick > TIMEOUT) {
            failures.addAll(missing);
            finish(server);
        }
    }

    private static void start(MinecraftServer server) {
        // A crash on a worker thread can leave the server thread waiting for a chunk forever; fail instead of hanging.
        final Thread serverThread = Thread.currentThread();
        Thread watchdog = new Thread(() -> {
            try {
                Thread.sleep(300_000L);
            } catch (InterruptedException e) {
                return;
            }
            if (done) return;
            StringBuilder stack = new StringBuilder("FAIL\ntimed out; server thread:");
            for (StackTraceElement frame : serverThread.getStackTrace()) stack.append("\n  at ").append(frame);
            write(stack.toString());
            Runtime.getRuntime().halt(1);
        }, "infiniteportals self test watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        check(BuiltInRegistries.BLOCK.getKey(NeitherPortalBlock.BLOCK).equals(Content.id("neither_portal")), "neither portal not registered");
        check(NeitherPortalBlockEntity.TYPE != null, "no block entity type");
        //? if >=1.16 {
        check(BuiltInRegistries.CHUNK_GENERATOR.containsKey(Content.id("generated")), "chunk generator not registered");
        //?}
        generatedLevel(server);
        //? if >=1.17 {
        // Blocks and mobs newer than the snapshot join its pools; a snapshot block the game renamed is no newer block.
        check(com.malidev.infiniteportals.core.SnapshotData.GROUND_BLOCKS.contains("minecraft:copper_block")
            && !com.malidev.infiniteportals.core.SnapshotData.RANDOM_BLOCKS.contains("minecraft:dirt_path")
            && com.malidev.infiniteportals.core.SnapshotData.ENTITY_TYPES.contains("minecraft:axolotl"), "the pools miss newer blocks or mobs, or count renamed blocks");
        //?}
        specials(server);
        //? if >=1.15 {
        for (Special.Zoomer zoomer : Special.Zoomer.values()) zoom(server, zoomer);
        //?}
        generatedBiome(server);
        llama(server);
        fleetOrders(server);
        snapshotBlocks(server);
        portals(server);
        warp(server);
    }

    /** The level of "hello world": its flags, the bulk of chunk 0 0 as core's terrain, its time of day. */
    private static void generatedLevel(MinecraftServer server) {
        ServerLevel level = server.getLevel(GeneratedLevels.key(HELLO));
        if (level == null) {
            failures.add("no level for hello world");
            return;
        }
        GeneratedDimension spec = GeneratedDimension.of(HELLO);
        //? if >=1.21.11 {
        /*check(level.dimensionType().hasSkyLight() == spec.skylight && level.dimensionType().hasCeiling() == spec.hasCeiling
            && level.dimensionType().attributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.WATER_EVAPORATES, false) == spec.ultraWarm
            && level.dimensionType().attributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, false) == spec.natural, "dimension type flags");
        *///?} else if >=1.16 {
        check(level.dimensionType().hasSkyLight() == spec.skylight && level.dimensionType().hasCeiling() == spec.hasCeiling
            && level.dimensionType().ultraWarm() == spec.ultraWarm && level.dimensionType().natural() == spec.natural, "dimension type flags");
        //?} else {
        /*check(level.getDimension().isHasSkyLight() == spec.skylight && level.getDimension().isHasCeiling() == spec.hasCeiling
            && level.getDimension().isUltraWarm() == spec.ultraWarm && level.getDimension().isNaturalDimension() == spec.natural, "dimension type flags");
        *///?}
        // Features and structures change a few blocks afterwards; the bulk of the chunk is core's terrain.
        final int[] blocks = new int[2];
        final net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunk(0, 0);
        new Terrain(spec, level.getSeed()).fill(0, 0, (x, y, z, state) -> {
            blocks[0]++;
            if (chunk.getBlockState(new BlockPos(x, y, z)) == GeneratedChunkGenerator.state(state)) blocks[1]++;
        });
        check(blocks[0] > 0 && blocks[1] >= blocks[0] * 9 / 10, "chunk 0 0 matches core in " + blocks[1] + " of " + blocks[0] + " blocks");
        //? if >=1.21.11 {
        /*// The day timeline draws the sun's course with a curve close to the snapshot's.
        float angle = level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.SUN_ANGLE, BlockPos.ZERO), expected = spec.timeOfDay(com.malidev.infiniteportals.world.GeneratedAttributes.time(level)) * 360.0F;
        check(Math.abs(Mth.wrapDegrees(angle - expected)) < 2.0F, "sun at " + angle + " degrees, snapshot " + expected);
        *///?} else {
        check(level.getTimeOfDay(0.0F) == spec.timeOfDay(level.getDayTime()), "time of day");
        //?}
    }

    /** Chunk 0 0 of every hand-made dimension generates and decorates; the three biomes the snapshot added load. */
    private static void specials(MinecraftServer server) {
        for (Special special : Special.values()) {
            ServerLevel level = GeneratedLevels.level(server, special.id);
            if (level == null) failures.add(special + ": no level");
            else level.getChunk(0, 0);
        }
        biome(server, Special.G03, "between");
        biome(server, Special.G06, "shapes");
        biome(server, Special.G33, "busy");
    }

    private static void biome(MinecraftServer server, Special special, String name) {
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome = GeneratedLevels.level(server, special.id).getBiome(new BlockPos(8, 64, 8));
        //? if >=1.20.5 {
        check(biome.is(Content.id("minecraft", name)), special + " has the biome " + biome.getRegisteredName());
        //?} else if >=1.18 {
        /*check(biome.is(Content.id("minecraft", name)), special + " has the biome " + biome.unwrapKey().map(Object::toString).orElse("[unregistered]"));
        *///?} else if >=1.16 {
        /*net.minecraft.resources.ResourceLocation id = server.registryAccess().registryOrThrow(Registries.BIOME).getKey(biome);
        check(Content.id("minecraft", name).equals(id), special + " has the biome " + id);
        *///?} else {
        /*net.minecraft.resources.ResourceLocation id = net.minecraft.core.Registry.BIOME.getKey(biome);
        check(Content.id("minecraft", name).equals(id), special + " has the biome " + id);
        *///?}
    }

    //? if >=1.15 {
    /**
     * A world with each of the snapshot's biome rules keeps it: by a biome border, the column rule gives every height
     * the biome at height 0, the grid rule the biome of the 4 by 4 by 4 cell, and the game's blend differs from both.
     */
    private static void zoom(MinecraftServer server, Special.Zoomer zoomer) {
        int id = 1;
        while (!com.malidev.infiniteportals.core.Portals.isGenerated(id) || com.malidev.infiniteportals.core.InfiniteDimension.of(id).zoomer() != zoomer
            || com.malidev.infiniteportals.core.InfiniteDimension.of(id).possibleBiomes().stream().distinct().count() < 2) id++;
        ServerLevel level = GeneratedLevels.level(server, id);
        int x = 0;
        while (x < 1 << 16 && level.getBiome(new BlockPos(x + 16, 64, 0)).equals(level.getBiome(new BlockPos(x, 64, 0)))) x += 16;
        // 26.4 zooms while generating, so the blocks compared must be in generated chunks.
        for (int cx = (x >> 4) - 1; cx <= (x >> 4) + 2; cx++) for (int cz = -1; cz <= 0; cz++) level.getChunk(cx, cz);
        int blended = 0, wrong = 0;
        for (int i = x - 16; i < x + 32; i++) for (int j = -8; j < 8; j++) for (int y = 60; y < 72; y += 3) {
            Object biome = level.getBiome(new BlockPos(i, y, j));
            boolean cell = biome.equals(level.getBiome(new BlockPos(i & ~3, y & ~3, j & ~3)));
            if (!cell) blended++;
            if (zoomer == Special.Zoomer.NEAREST ? !cell : zoomer == Special.Zoomer.COLUMN && !biome.equals(level.getBiome(new BlockPos(i, 0, j)))) wrong++;
        }
        check(wrong == 0, zoomer + " world " + id + ": " + wrong + " blocks by x " + x + " break its rule");
        if (zoomer == Special.Zoomer.FUZZY) check(blended > 0, "no blend by x " + x + " in world " + id);
    }
    //?}

    /** A biome the snapshot generated is one of this mod's slots, with the snapshot's temperature and mobs in its own world. */
    private static void generatedBiome(MinecraftServer server) {
        int id = 1;
        while (!com.malidev.infiniteportals.core.Portals.isGenerated(id) || com.malidev.infiniteportals.core.InfiniteDimension.of(id).zoomer() != Special.Zoomer.NEAREST
            || com.malidev.infiniteportals.core.InfiniteDimension.of(id).possibleBiomes().stream().allMatch(b -> b.name != null)) id++;
        ServerLevel level = GeneratedLevels.level(server, id);
        com.malidev.infiniteportals.core.InfiniteDimension dimension = GeneratedLevels.spec(level);
        int x = 0;
        while (x < 1 << 16 && dimension.noiseBiome(x >> 2, 16, 0).name != null) x += 4;
        GeneratedDimension.BiomeRef ref = dimension.noiseBiome(x >> 2, 16, 0);
        level.getChunk(x >> 4, 0);
        //? if >=1.18 {
        net.minecraft.world.level.biome.Biome biome = level.getBiome(new BlockPos(x, 64, 0)).value();
        //?} else
        /*net.minecraft.world.level.biome.Biome biome = level.getBiome(new BlockPos(x, 64, 0));*/
        int before = com.malidev.infiniteportals.world.GeneratedBiomes.enter(id);
        //? if >=1.16 {
        float temperature = biome.getBaseTemperature();
        //?} else
        /*float temperature = biome.getTemperature();*/
        //? if >=26.3 {
        /*boolean mobs = biome.getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS, null)
            == com.malidev.infiniteportals.world.GeneratedBiomes.spawns(com.malidev.infiniteportals.world.GeneratedBiomes.properties(biome));
        *///?} else if >=1.16 {
        boolean mobs = biome.getMobSettings() == com.malidev.infiniteportals.world.GeneratedBiomes.spawns(com.malidev.infiniteportals.world.GeneratedBiomes.properties(biome));
        //?} else
        /*boolean mobs = biome.getMobs(net.minecraft.world.entity.MobCategory.MONSTER) == com.malidev.infiniteportals.world.GeneratedBiomes.spawns(com.malidev.infiniteportals.world.GeneratedBiomes.properties(biome), net.minecraft.world.entity.MobCategory.MONSTER);*/
        com.malidev.infiniteportals.world.GeneratedBiomes.enter(before);
        int slot = ((com.malidev.infiniteportals.world.GeneratedBiomes.Slot) (Object) biome).infiniteportals$slot();
        check(ref.name == null && slot >= 0 && slot == com.malidev.infiniteportals.world.GeneratedBiomes.slot(dimension, ref)
            && temperature == com.malidev.infiniteportals.core.gen.terrain.BiomeProperties.of(ref).temperature && mobs,
            "generated biome by x " + x + " in world " + id + ": slot " + slot + ", temperature " + temperature + ", own mobs " + mobs);
    }

    /** Bedrock with the llama room in every chunk, the room's block entities upgraded, its portals found by a portal search. */
    private static void llama(MinecraftServer server) {
        ServerLevel level = GeneratedLevels.level(server, Special.G13.id);
        level.getChunk(0, 1);
        check(level.getBlockState(new BlockPos(0, 0, 0)).is(Blocks.BEDROCK), "llama: no bedrock at 0 0 0");
        check(level.getBlockEntity(new BlockPos(15, 65, 8)) instanceof ChestBlockEntity, "llama: no chest at 15 65 8");
        BlockEntity sign = level.getBlockEntity(new BlockPos(10, 66, 16));
        //? if >=26.3 {
        /*check(sign instanceof SignBlockEntity && "ENJOY!".equals(((SignBlockEntity) sign).getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT).getMessages(false).get(1).getString()),
        *///?} else if >=1.20 {
        check(sign instanceof SignBlockEntity && "ENJOY!".equals(((SignBlockEntity) sign).getFrontText().getMessage(1, false).getString()),
        //?} else if >=1.17 {
        /*check(sign instanceof SignBlockEntity && "ENJOY!".equals(((SignBlockEntity) sign).getMessage(1, false).getString()),
        *///?} else {
        /*// Before 1.17 only the client could read a sign's line; the server has its saved text.
        check(sign instanceof SignBlockEntity && "ENJOY!".equals(net.minecraft.network.chat.Component.Serializer.fromJson(sign.save(new net.minecraft.nbt.CompoundTag()).getString("Text2")).getString()),
        *///?}
            "llama: sign at 10 66 16: " + sign + " in " + level.getBlockState(new BlockPos(10, 66, 16)));
        //? if >=1.21 {
        java.util.Optional<BlockPos> portal = level.getPortalForcer().findClosestPortalPosition(new BlockPos(1000, 64, 1000), false, level.getWorldBorder());
        //?} else if >=1.18 {
        /*java.util.Optional<BlockPos> portal = level.getPortalForcer().findPortalAround(new BlockPos(1000, 64, 1000), false, level.getWorldBorder()).map(found -> found.minCorner);
        *///?} else if >=1.16 {
        /*java.util.Optional<BlockPos> portal = level.getPortalForcer().findPortalAround(new BlockPos(1000, 64, 1000), false).map(found -> found.minCorner);
        *///?} else if >=1.15 {
        /*// Before 1.16 the search returned where to put the entity; this is its search, up to the portal it found.
        net.minecraft.world.entity.ai.village.poi.PoiManager poi = level.getPoiManager();
        poi.ensureLoadedAndValid(level, new BlockPos(1000, 64, 1000), 128);
        java.util.Optional<BlockPos> portal = poi.getInSquare(type -> type == net.minecraft.world.entity.ai.village.poi.PoiType.NETHER_PORTAL, new BlockPos(1000, 64, 1000), 128,
            net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).map(net.minecraft.world.entity.ai.village.poi.PoiRecord::getPos).findFirst();
        *///?} else {
        /*// Before 1.15 the search looked at blocks and returned where to put the entity: the middle of the portal it found.
        net.minecraft.world.level.block.state.pattern.BlockPattern.PortalInfo found = level.getPortalForcer().findPortal(new BlockPos(1000, 64, 1000),
            net.minecraft.world.phys.Vec3.ZERO, net.minecraft.core.Direction.NORTH, 0.5, 0.5, false);
        java.util.Optional<BlockPos> portal = found == null ? java.util.Optional.<BlockPos>empty() : java.util.Optional.of(new BlockPos(found.pos));
        *///?}
        check(portal.isPresent() && level.getBlockState(portal.get()).is(Blocks.NETHER_PORTAL), "llama: portal found near 1000 64 1000: " + portal);
    }

    /** The fleet's chests: the snapshot's loot table and book function give one written book of orders. */
    private static void fleetOrders(MinecraftServer server) {
        ServerLevel level = server.overworld();
        BlockPos pos = BASE.below(10);
        level.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 2);
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(pos);
        //? if >=1.20.5 {
        chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Content.id("minecraft", "chests/fleet_orders")), 1L);
        //?} else {
        /*chest.setLootTable(Content.id("minecraft", "chests/fleet_orders"), 1L);
        *///?}
        chest.unpackLootTable(null);
        int books = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            //? if >=1.20.5 {
            WrittenBookContent content = chest.getItem(i).get(DataComponents.WRITTEN_BOOK_CONTENT);
            if (content != null && "Orders".equals(content.title().raw())) books++;
            //?} else {
            /*ItemStack stack = chest.getItem(i);
            if (stack.is(Items.WRITTEN_BOOK) && stack.hasTag() && "Orders".equals(stack.getTag().getString("title"))) books++;
            *///?}
        }
        check(books == 1, "fleet: " + books + " books of orders");
    }

    /** An obsidian frame 4 wide and 5 high along x at {@code base}, filled with {@code inside}. */
    /** The snapshot's other blocks and its advancement are there; a box gives the book the snapshot gave; an ant walks. */
    private static void snapshotBlocks(MinecraftServer server) {
        for (String name : new String[]{"ant", "book_box", "cursor"}) check(BuiltInRegistries.BLOCK.containsKey(Content.id(name)), "block " + name + " not registered");
        for (String name : new String[]{"book_box", "cursor", "footprint", "fine_item"}) check(BuiltInRegistries.ITEM.containsKey(Content.id(name)), "item " + name + " not registered");
        check(BuiltInRegistries.CUSTOM_STAT.containsKey(Content.CHANGE_DIMENSION), "no stat for changes of dimension");
        //? if >=1.20.2 {
        check(server.getAdvancements().get(Content.id("minecraft", "adventure/almost_there")) != null, "no advancement Almost there");
        //?} else {
        /*check(server.getAdvancements().getAdvancement(Content.id("minecraft", "adventure/almost_there")) != null, "no advancement Almost there");
        *///?}

        // What the snapshot's own code gives for a box facing north at 1605 200 1664.
        ItemStack book = BookBoxBlock.book(Content.bookBox.defaultBlockState(), new BlockPos(1605, 200, 1664));
        //? if >=1.20.5 {
        WrittenBookContent content = book.get(DataComponents.WRITTEN_BOOK_CONTENT);
        String title = content.title().raw(), first = content.pages().get(0).raw().getString(), last = content.pages().get(content.pages().size() - 1).raw().getString();
        //?} else {
        /*String title = book.getTag().getString("title");
        net.minecraft.nbt.ListTag pages = book.getTag().getList("pages", 8);
        String first = net.minecraft.network.chat.Component.Serializer.fromJson(pages.getString(0)).getString();
        String last = net.minecraft.network.chat.Component.Serializer.fromJson(pages.getString(pages.size() - 1)).getString();
        *///?}
        check("100/104/0/10/200".equals(title) && first.startsWith("kp,,irp.hqjsldxxwjk") && first.length() == 128 && last.endsWith("vgpmtwzs.ixt"),
            "book box gave " + title + ": " + first + " ... " + last);

        // The box drops itself, through the tag that Infinite Portals Addon leaves empty.
        final ServerLevel level = server.overworld();
        //? if >=26.4 {
        /*java.util.List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(Content.bookBox.defaultBlockState(), level, BASE, null, null, ItemStack.EMPTY);
        *///?} else
        java.util.List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(Content.bookBox.defaultBlockState(), level, BASE, null);
        check(drops.size() == 1 && drops.get(0).getItem() == Content.bookBoxItem, "book box dropped " + drops);

        // On white concrete an ant turns right, blackens the concrete and steps on.
        final BlockPos ant = BASE.offset(8, 0, 64);
        level.setChunkForced(ant.getX() >> 4, ant.getZ() >> 4, true);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setBlock(ant.offset(x, -1, z), Blocks.WHITE_CONCRETE.defaultBlockState(), 2);
        level.setBlock(ant, Content.ant.defaultBlockState(), 3);
        waits.add(() -> level.getBlockState(ant).isAir() && level.getBlockState(ant.below()).getBlock() == Blocks.BLACK_CONCRETE ? null : "the ant did not step");
    }

    private static void frame(ServerLevel level, BlockPos base, BlockState inside) {
        level.setChunkForced(base.getX() >> 4, base.getZ() >> 4, true);
        for (int x = 0; x < 4; x++) for (int y = 0; y < 5; y++) {
            boolean edge = x == 0 || x == 3 || y == 0 || y == 4;
            level.setBlock(base.offset(x, y, 0), edge ? Blocks.OBSIDIAN.defaultBlockState() : inside, 18);
        }
    }

    private static BlockState nether() {
        return Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, Direction.Axis.X);
    }

    private static Entity pig(ServerLevel level, BlockPos at) {
        //? if >=1.21.2 {
        Entity pig = EntityType.PIG.create(level, EntitySpawnReason.COMMAND);
        //?} else {
        /*Entity pig = EntityType.PIG.create(level);
        *///?}
        //? if >=1.21.5 {
        /*pig.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        *///?} else if >=1.16 {
        pig.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        //?} else {
        /*pig.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        *///?}
        level.addFreshEntity(pig);
        return pig;
    }

    /**
     * A book turns a nether portal into a neither portal to its text; a second book retargets it; a pig goes through a
     * neither portal; a nether portal inside a generated dimension leads home.
     */
    private static void portals(final MinecraftServer server) {
        final ServerLevel overworld = server.overworld();
        final BlockPos book = BASE;
        frame(overworld, book, nether());
        final ItemEntity first = throwBook(overworld, book.offset(1, 1, 0), "hello world");
        waits.add(() -> {
            if (!first.isRemoved()) return "book still there";
            for (int x = 1; x < 3; x++) for (int y = 1; y < 4; y++) {
                BlockPos pos = book.offset(x, y, 0);
                if (!overworld.getBlockState(pos).is(NeitherPortalBlock.BLOCK)) return "no neither portal at " + pos;
                if (NeitherPortalBlock.dimension(overworld, pos) != HELLO) return "portal at " + pos + " leads to " + NeitherPortalBlock.dimension(overworld, pos);
            }
            return null;
        });

        final BlockPos retarget = BASE.offset(0, 0, 16);
        frame(overworld, retarget, NeitherPortalBlock.BLOCK.defaultBlockState().setValue(NetherPortalBlock.AXIS, Direction.Axis.X));
        final ItemEntity second = throwBook(overworld, retarget.offset(1, 1, 0), "cat");
        waits.add(() -> second.isRemoved() && NeitherPortalBlock.dimension(overworld, retarget.offset(2, 3, 0)) == DimHash.of("cat")
            ? null : "second book did not retarget the portal");

        final BlockPos travel = BASE.offset(0, 0, 32);
        frame(overworld, travel, NeitherPortalBlock.BLOCK.defaultBlockState().setValue(NetherPortalBlock.AXIS, Direction.Axis.X));
        for (int x = 1; x < 3; x++) for (int y = 1; y < 4; y++) {
            ((NeitherPortalBlockEntity) overworld.getBlockEntity(travel.offset(x, y, 0))).setDimension(HELLO);
        }
        final UUID away = pig(overworld, travel.offset(1, 1, 0)).getUUID();
        waits.add(() -> server.getLevel(GeneratedLevels.key(HELLO)).getEntity(away) != null ? null : "pig not in the generated dimension: " + where(server, away));

        ServerLevel hello = server.getLevel(GeneratedLevels.key(HELLO));
        BlockPos home = new BlockPos(64, 150, 64);
        frame(hello, home, nether());
        //? if <1.21 {
        /*// Before 1.21 only players build an exit portal, as in the snapshot, so the pigs get theirs.
        frame(hello, travel, nether());
        frame(overworld, home, nether());
        *///?}
        final UUID back = pig(hello, home.offset(1, 1, 0)).getUUID();
        waits.add(() -> overworld.getEntity(back) != null ? null : "pig not back in the overworld: " + where(server, back));
    }

    /** Where an entity is now, for a failure message. */
    private static String where(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity != null) return level.dimension() + " " + entity.position() + (entity.isRemoved() ? " removed" : "");
        }
        StringBuilder pigs = new StringBuilder("nowhere; pigs:");
        for (ServerLevel level : server.getAllLevels()) {
            //? if >=1.16 {
            for (Entity entity : level.getAllEntities())
            //?} else {
            /*for (Entity entity : level.getEntities(EntityType.PIG, entity -> true))
            *///?}
                if (entity.getType() == EntityType.PIG) pigs.append(' ').append(level.dimension()).append(entity.blockPosition());
        }
        return pigs.toString();
    }

    private static ItemEntity throwBook(ServerLevel level, BlockPos at, String text) {
        ItemStack book = new ItemStack(Items.WRITABLE_BOOK);
        //? if >=1.20.5 {
        book.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(java.util.Collections.singletonList(Filterable.passThrough(text))));
        //?} else {
        /*net.minecraft.nbt.ListTag pages = new net.minecraft.nbt.ListTag();
        pages.add(net.minecraft.nbt.StringTag.valueOf(text));
        book.getOrCreateTag().put("pages", pages);
        *///?}
        //? if >=1.17 {
        ItemEntity item = new ItemEntity(level, at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, book, 0, 0, 0);
        //?} else {
        /*ItemEntity item = new ItemEntity(level, at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, book);
        item.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        *///?}
        level.addFreshEntity(item);
        return item;
    }

    /** /warp, run by any entity: it lands in the text's dimension on the highest block of chunk 0 0. */
    private static void warp(final MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        BlockPos start = BASE.offset(8, 0, 48);
        overworld.setChunkForced(start.getX() >> 4, start.getZ() >> 4, true);
        final UUID id = pig(overworld, start).getUUID();
        // The command finds the pig once its chunk has loaded, a few ticks from now.
        final boolean[] sent = new boolean[1];
        waits.add(() -> {
            if (!sent[0]) {
                if (server.overworld().getEntity(id) == null) return "pig for /warp never loaded";
                sent[0] = true;
                // The game adds no ticket where an animal lands, so the pig is only seen while that chunk stays loaded.
                GeneratedLevels.level(server, HELLO).setChunkForced(0, 0, true);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "execute as " + id + " run warp hello world");
            }
            Entity pig = server.getLevel(GeneratedLevels.key(HELLO)).getEntity(id);
            //? if >=1.15 {
            return pig != null && pig.getX() < 15 && pig.getZ() < 15 ? null : "warp did not bring the pig to hello world: " + where(server, id);
            //?} else {
            /*return pig != null && pig.x < 15 && pig.z < 15 ? null : "warp did not bring the pig to hello world: " + where(server, id);
            *///?}
        });
    }

    private static void finish(MinecraftServer server) {
        done = true;
        String result = failures.isEmpty() ? "PASS" : "FAIL\n" + String.join("\n", failures);
        write(result);
        server.halt(false);
    }

    private static void write(String result) {
        System.out.println("infiniteportals self test: " + result);
        try {
            Files.write(Paths.get("selftest-result.txt"), (result + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException error) {
            error.printStackTrace();
        }
    }
}
