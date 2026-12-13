package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.DimHash;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiConnecting;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.world.dimension.DimensionType;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** What only a client does: the portal's colour, and with -Dinfiniteportals.selftest=true the client's self test. */
public final class FlattenedClient {
    private int stage, ticks, wait;

    private FlattenedClient() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(FlattenedClient::colors);
        if (SelfTest.ON) MinecraftForge.EVENT_BUS.register(new FlattenedClient());
    }

    private static void colors(ColorHandlerEvent.Block event) {
        event.getBlockColors().register((state, world, pos, tint) -> NeitherPortal.color(world, pos), NeitherPortal.BLOCK);
    }

    /**
     * On a dedicated server (--server and --port), which tells a client its dimensions over the network: /warp into a
     * generated dimension, then forget every generated dimension as a new client would, and join again in it. A
     * client that does not know the dimension cannot enter it.
     */
    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stage < 0) return;
        Minecraft mc = Minecraft.getInstance();
        boolean in = mc.world != null && mc.player != null && mc.world.dimension instanceof SnapshotDimension
            && Dimensions.number(mc.world.dimension.getType()) == DimHash.of("hello world");
        if (++ticks > 6000) finish(mc, "FAIL\nclient test stopped at stage " + stage);
        else if (stage == 0 && mc.player != null && mc.world != null && mc.world.dimension.getType() == DimensionType.OVERWORLD) {
            mc.player.sendChatMessage("/warp hello world");
            stage = 1;
        } else if (stage == 1 && in && ++wait > 100) {
            // A client started with --server has no entry in the server list.
            InetSocketAddress server = (InetSocketAddress) mc.getConnection().getNetworkManager().getRemoteAddress();
            mc.world.sendQuittingDisconnectingPacket();
            mc.loadWorld(null);
            Dimensions.forget();
            mc.displayGuiScreen(new GuiConnecting(new GuiMainMenu(), mc, server.getHostString(), server.getPort()));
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
