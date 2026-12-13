package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.Core;
import com.malidev.infiniteportals.core.DimHash;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * What only a client does: the portal's colour, and with -Dinfiniteportals.selftest=true the client's self test.
 * Public because the event bus of Forge 1.7.10 calls its listeners from a class of its own.
 */
public final class LegacyClient {
    private int stage, ticks, wait;

    private LegacyClient() {}

    /** Before 1.13 an item names its model, before the models load: from 1.12 when the game asks, before when it is registered. */
    static void preInit() {
        //? if >=1.12 {
        MinecraftForge.EVENT_BUS.register(LegacyClient.class);
        //?} else if >=1.8 {
        /*models();
        *///?}
    }

    //? if >=1.8 {
    //? if >=1.12 {
    @SubscribeEvent
    public static void models(net.minecraftforge.client.event.ModelRegistryEvent event) {
        models();
    }
    //?}

    private static void models() {
        model(SnapshotBlocks.FOOTPRINT, "footprint");
        model(SnapshotBlocks.FINE_ITEM, "fine_item");
        model(net.minecraft.item.Item.getItemFromBlock(SnapshotBlocks.CURSOR), "cursor");
        if (SnapshotBlocks.BOOK_BOX != null) model(net.minecraft.item.Item.getItemFromBlock(SnapshotBlocks.BOOK_BOX), "book_box");
    }

    private static void model(net.minecraft.item.Item item, String name) {
        //? if >=1.9 {
        net.minecraft.client.renderer.block.model.ModelResourceLocation model = new net.minecraft.client.renderer.block.model.ModelResourceLocation(Core.MOD_ID + ":" + name, "inventory");
        //?} else
        /*net.minecraft.client.resources.model.ModelResourceLocation model = new net.minecraft.client.resources.model.ModelResourceLocation(Core.MOD_ID + ":" + name, "inventory");*/
        net.minecraftforge.client.model.ModelLoader.setCustomModelResourceLocation(item, 0, model);
    }
    //?}

    static void init() {
        //? if >=1.9
        Minecraft.getMinecraft().getBlockColors().registerBlockColorHandler((state, world, pos, tint) -> NeitherPortal.color(world, pos), NeitherPortal.BLOCK);
        if (SelfTest.ON) MinecraftForge.EVENT_BUS.register(new LegacyClient());
    }

    /**
     * On a dedicated server (--server and --port), which tells a client its dimensions over the network: /warp into a
     * generated dimension, then leave and join again in it. A client that does not know the dimension cannot enter it.
     */
    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stage < 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        boolean in = mc.world != null && mc.player != null && mc.world.provider instanceof GeneratedProvider
            && mc.world.provider.getDimension() == -DimHash.of("hello world");
        if (++ticks > 6000) finish(mc, "FAIL\nclient test stopped at stage " + stage);
        else if (stage == 0 && mc.player != null && mc.world != null && mc.world.provider.getDimension() == 0) {
            mc.player.sendChatMessage("/warp hello world");
            stage = 1;
        } else if (stage == 1 && in && ++wait > 100) {
            ServerData server = mc.getCurrentServerData();
            mc.world.sendQuittingDisconnectingPacket();
            mc.loadWorld(null);
            FMLClientHandler.instance().connectToServer(new GuiMainMenu(), server);
            wait = 0;
            stage = 2;
        } else if (stage == 2 && in && ++wait > 100) {
            finish(mc, "PASS");
        }
    }

    private void finish(Minecraft mc, String result) {
        stage = -1;
        System.out.println("infiniteportals client self test: " + result);
        try {
            Files.write(Paths.get("selftest-result.txt"), (result + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException error) {
            error.printStackTrace();
        }
        mc.shutdown();
    }
}
