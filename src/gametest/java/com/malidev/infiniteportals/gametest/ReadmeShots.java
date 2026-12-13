package com.malidev.infiniteportals.gametest;

import com.malidev.infiniteportals.block.NeitherPortalBlock;
import com.malidev.infiniteportals.core.DimHash;
import com.malidev.infiniteportals.core.GeneratedDimension;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Stages the scenes for the pictures in .github/assets/ and saves them as screenshots; tools/make_assets.py crops them.
 * Runs only with -Dinfiniteportals.readmeShots (./gradlew :1.21.4-fabric:runReadmeShots). Every world in the
 * pictures is the one its book text leads to, so a reader can visit it.
 */
public class ReadmeShots implements FabricClientGameTest {
    static final boolean ENABLED = Boolean.getBoolean("infiniteportals.readmeShots");
    /** The overworld seed of the pictures. Generated worlds take their land from it too. */
    private static final String SEED = "20w14infinite";
    /** The books of the portals in the first picture, left to right; their worlds are pictured after it. */
    private static final String[] PORTALS = {"dusk", "rust", "gold", "ocean", "jelly"};
    /** Hand-made worlds pictured last, each with where the camera goes from where /warp puts the player. */
    private static final String[][] SCENES = {
        {"fleet", "-24 118 -24 -45 12"},
        {"shapes", "8 80 8 -45 10"},
        {"skygrid", "2 98 2 -45 15"},
        {"retro", "~ ~4 ~ -45 5"},
    };
    /** The book of the portal in the icon. */
    private static final String ICON = "hello world";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ENABLED) return;
        context.getInput().resizeWindow(1280, 720);
        context.runOnClient(client -> {
            //? if >=26.2 {
            /*if (!client.gui.hud.isHidden()) client.gui.hud.toggle();
            *///?} else {
            client.options.hideGui = true;
            //?}
            // The chunk wait expects a full square of chunks, and the server sends a circle: from 7 on the corners never come.
            client.options.renderDistance().set(6);
        });
        try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(creator -> {
            creator.setWorldType(new WorldCreationUiState.WorldTypeEntry(creator.getSettings().worldgenLoadContext()
                .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
            creator.setSeed(SEED);
            // The test default turns structures off; a new world has them, and the fleet's ships are one.
            creator.setGenerateStructures(true);
        }).create()) {
            TestServerContext server = world.getServer();
            server.runCommand("gamemode spectator @a");
            server.runCommand("time set 6000");
            BlockPos spawn = server.computeOnServer(s -> {
                //? if >=1.21.9 {
                /*BlockPos at = s.getRespawnData().pos();
                *///?} else {
                BlockPos at = s.overworld().getSharedSpawnPos();
                //?}
                return new BlockPos(at.getX(), s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ());
            });
            int x = spawn.getX(), y = spawn.getY(), z = spawn.getZ() + 6;
            // Facing south, east is on the left, so the first portal of the list gets the largest x.
            flatten(server, x - 3, y, z - 16, x + 26, z + 4);
            for (int i = 0; i < PORTALS.length; i++) portal(server, x + (PORTALS.length - 1 - i) * 5, y, z, PORTALS[i]);
            // The icon's portal stands alone, out of the first picture.
            int iconX = x + 44, iconY = server.computeOnServer(s -> s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, iconX, z));
            flatten(server, iconX - 4, iconY, z - 8, iconX + 7, z + 3);
            portal(server, iconX, iconY, z, ICON);
            // Each book has to reach its portal before the entities go; on a slow machine that can take a while.
            BlockPos[] insides = new BlockPos[PORTALS.length + 1];
            for (int i = 0; i < PORTALS.length; i++) insides[i] = new BlockPos(x + i * 5 + 1, y + 1, z);
            insides[PORTALS.length] = new BlockPos(iconX + 1, iconY + 1, z);
            for (final BlockPos at : insides) {
                for (int tick = 0; !server.computeOnServer(s -> s.overworld().getBlockState(at).is(NeitherPortalBlock.BLOCK)); tick++) {
                    if (tick > 600) throw new AssertionError("the book at " + at + " did not turn its portal");
                    context.waitTick();
                }
            }
            // Animals wander into the pictures. The floating book comes after this, so it stays.
            server.runCommand("gamerule doMobLoot false");
            server.runCommand("kill @e[type=!player]");
            server.runCommand(String.format("summon item %d.0 %d.6 %d.8 {NoGravity:1b,PickupDelay:32767,Age:-32768,"
                + "Item:{id:\"minecraft:writable_book\",count:1}}", iconX + 2, iconY + 1, z - 2));
            server.runCommand(String.format("tp @a %d.0 %d.9 %d.5 0 3", x + 12, y, z - 12));
            shoot(context, world, "portals");
            server.runCommand(String.format("tp @a %d.0 %d.9 %d.0 0 0", iconX + 2, iconY, z - 4));
            shoot(context, world, "icon");

            for (String word : PORTALS) {
                server.runCommand("execute as @a run warp " + word);
                context.waitTicks(20);
                int id = DimHash.of(word);
                GeneratedDimension.Terrain.Kind kind = GeneratedDimension.of(id).terrain.kind;
                if (kind == GeneratedDimension.Terrain.Kind.FLOATING_ISLANDS) {
                    server.runCommand("execute as @a at @s run tp @s 8 110 8 45 20");
                } else if (kind == GeneratedDimension.Terrain.Kind.CAVES) {
                    BlockPos cave = server.computeOnServer(s -> cave(GeneratedLevels.level(s, id)));
                    server.runCommand(String.format("execute as @a at @s run tp @s %d.5 %d %d.5 45 10", cave.getX(), cave.getY(), cave.getZ()));
                } else {
                    server.runCommand("execute as @a at @s run tp @s ~ ~12 ~ 45 15");
                }
                shoot(context, world, word);
            }
            for (String[] scene : SCENES) {
                server.runCommand("execute as @a run warp " + scene[0]);
                context.waitTicks(20);
                server.runCommand("execute as @a at @s run tp @s " + scene[1]);
                shoot(context, world, scene[0]);
            }
        }
    }

    /** Grass at y - 1 with dirt under it, and air up to 12 blocks above. */
    private static void flatten(TestServerContext server, int x0, int y, int z0, int x1, int z1) {
        server.runCommand(String.format("fill %d %d %d %d %d %d air", x0, y, z0, x1, y + 12, z1));
        server.runCommand(String.format("fill %d %d %d %d %d %d dirt", x0, y - 4, z0, x1, y - 2, z1));
        server.runCommand(String.format("fill %d %d %d %d %d %d grass_block", x0, y - 1, z0, x1, y - 1, z1));
    }

    /** An obsidian frame 4 wide and 5 high along x, lit, with a book of the given text thrown in. */
    private static void portal(TestServerContext server, int left, int y, int z, String text) {
        server.runCommand(String.format("fill %d %d %d %d %d %d obsidian", left, y, z, left + 3, y + 4, z));
        server.runCommand(String.format("fill %d %d %d %d %d %d nether_portal[axis=x]", left + 1, y + 1, z, left + 2, y + 3, z));
        server.runCommand(String.format("summon item %d.5 %d.2 %d.5 {Item:{id:\"minecraft:writable_book\",count:1,"
            + "components:{\"minecraft:writable_book_content\":{pages:[\"%s\"]}}}}", left + 1, y + 2, z, text));
    }

    private static void shoot(ClientGameTestContext context, TestSingleplayerContext world, String name) {
        world.getClientWorld().waitForChunksRender(true, 6000);
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }

    /** The middle of the tallest run of air in chunk 0, 0 below y 110, where a cave world shows the most. */
    private static BlockPos cave(ServerLevel level) {
        BlockPos best = new BlockPos(8, 64, 8);
        int bestRun = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int run = 0;
            for (int y = level.getMinY() + 1; y < 110; y++) {
                run = level.getBlockState(new BlockPos(x, y, z)).isAir() ? run + 1 : 0;
                if (run > bestRun) {
                    bestRun = run;
                    best = new BlockPos(x, y - run / 2, z);
                }
            }
        }
        return best;
    }
}
