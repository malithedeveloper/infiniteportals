package com.malidev.infiniteportals.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.MixinEnvironment;

/**
 * The client half of SelfTest (-Dinfiniteportals.selftest=client): once the first menu shows, every mixin is
 * applied to its target, which fails loudly on a target that changed; then the game quits. The result goes to
 * selftest-result.txt in the game folder.
 */
public final class ClientSelfTest {
    public static final boolean ON = "client".equals(System.getProperty("infiniteportals.selftest"));
    private static boolean done;

    private ClientSelfTest() {}

    public static void tick(Minecraft minecraft) {
        // The first menu: the title screen, or on a first start the accessibility screen before it.
        //? if >=26.2 {
        /*if (done || minecraft.gui.screen() == null || minecraft.gui.overlay() != null) return;
        *///?} else {
        if (done || minecraft.screen == null || minecraft.getOverlay() != null) return;
        //?}
        done = true;
        String result;
        try {
            MixinEnvironment.getCurrentEnvironment().audit();
            result = "PASS";
        } catch (Throwable error) {
            error.printStackTrace();
            result = "FAIL\n" + error;
        }
        System.out.println("infiniteportals client self test: " + result);
        try {
            Files.write(Paths.get("selftest-result.txt"), (result + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException error) {
            error.printStackTrace();
        }
        minecraft.stop();
    }
}
