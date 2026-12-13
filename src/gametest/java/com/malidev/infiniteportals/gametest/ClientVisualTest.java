package com.malidev.infiniteportals.gametest;

import com.malidev.infiniteportals.block.NeitherPortalBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

/**
 * Plays the snapshot's main path in a real client and saves screenshots to look at: a book thrown into a nether
 * portal, then the dimension the book names. It checks that the portal turned and that the world's generated biomes
 * have their water colors; the pictures are for a person.
 */
public class ClientVisualTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ReadmeShots.ENABLED) return;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            TestServerContext server = world.getServer();
            world.getClientWorld().waitForChunksRender();
            server.runCommand("gamemode spectator @a");
            server.runCommand("time set 6000");
            server.runCommand("fill 0 -60 3 3 -56 3 minecraft:obsidian");
            server.runCommand("fill 1 -59 3 2 -57 3 minecraft:nether_portal[axis=x]");
            server.runCommand("summon item 1.5 -58.5 3.5 {Item:{id:\"minecraft:writable_book\",count:1,components:{\"minecraft:writable_book_content\":{pages:[\"hello world\"]}}}}");
            server.runCommand("tp @a 2.0 -58.5 -1.5 0 0");
            context.waitTicks(20);
            boolean turned = server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(1, -58, 3)).is(NeitherPortalBlock.BLOCK));
            if (!turned) throw new AssertionError("the book did not turn the nether portal");
            world.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            context.takeScreenshot("neither_portal");

            // "pen" names a surface dimension with extra tints and lightmap noise.
            server.runCommand("execute as @a run warp pen");
            context.waitTicks(40);
            // The client's copies of the slot biomes take the colors of this world's generated biomes.
            int checked = context.computeOnClient(client -> {
                com.malidev.infiniteportals.core.InfiniteDimension dimension = com.malidev.infiniteportals.world.GeneratedLevels.spec(client.level);
                int n = 0;
                for (com.malidev.infiniteportals.core.GeneratedDimension.BiomeRef ref : dimension.possibleBiomes()) {
                    int slot = com.malidev.infiniteportals.world.GeneratedBiomes.slot(dimension, ref);
                    if (slot < 0) continue;
                    net.minecraft.world.level.biome.Biome biome = client.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME)
                        .getValue(com.malidev.infiniteportals.world.GeneratedBiomes.id(slot));
                    int water = com.malidev.infiniteportals.world.GeneratedBiomes.rgb(com.malidev.infiniteportals.core.gen.terrain.BiomeProperties.of(ref).waterColor);
                    if (biome.getWaterColor() != water) throw new AssertionError("slot " + slot + " has water " + biome.getWaterColor() + ", the snapshot's " + water);
                    n++;
                }
                return n;
            });
            if (checked == 0) throw new AssertionError("pen has no generated biome");
            server.runCommand("execute as @a at @s run fill ~-3 ~-1 ~2 ~3 ~-1 ~8 minecraft:stone");
            server.runCommand("execute as @a at @s run fill ~-1 ~-1 ~4 ~1 ~-1 ~6 minecraft:water");
            server.runCommand("execute as @a at @s run setblock ~2 ~ ~5 minecraft:oak_log");
            server.runCommand("execute as @a at @s run summon pig ~-2 ~ ~3 {NoAI:1b}");
            server.runCommand("execute as @a at @s run tp @s ~ ~1 ~ 0 25");
            world.getClientWorld().waitForChunksRender();
            context.waitTicks(20);
            context.takeScreenshot("generated_ahead");
            server.runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 -60");
            context.waitTicks(10);
            context.takeScreenshot("generated_sky");
            server.runCommand("time set 18000");
            context.waitTicks(10);
            context.takeScreenshot("generated_night_sky");

            // "rust" is not natural: no sky and no clouds, only the fog color. "darkness" tints blocks toward black from 50 to
            // 100 blocks out of 0,0. "red" tints blocks, fog, sun and moon red and multiplies the lightmap by it.
            server.runCommand("time set 6000");
            for (String word : new String[] {"rust", "darkness", "red"}) {
                server.runCommand("execute as @a run warp " + word);
                context.waitTicks(40);
                server.runCommand("execute as @a at @s run tp @s ~ ~12 ~ -45 10");
                world.getClientWorld().waitForChunksRender();
                context.waitTicks(20);
                context.takeScreenshot("special_" + word);
            }
        }
    }
}
