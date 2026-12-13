package com.malidev.infiniteportals.client;

//? if <1.16 {
/*/^* The color helpers the mod uses from the game's own, which came with 1.16, written as the game wrote them. ^/
public final class Argb {
    private Argb() {}

    public static int color(int alpha, int red, int green, int blue) {
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    public static int opaque(int color) {
        return color | 0xFF000000;
    }

    public static int multiply(int a, int b) {
        return color((a >>> 24) * (b >>> 24) / 255, (a >> 16 & 0xFF) * (b >> 16 & 0xFF) / 255, (a >> 8 & 0xFF) * (b >> 8 & 0xFF) / 255,
            (a & 0xFF) * (b & 0xFF) / 255);
    }
}
*///?}
