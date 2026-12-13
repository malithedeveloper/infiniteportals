package com.malidev.infiniteportals.client;

import com.malidev.infiniteportals.core.InfiniteDimension;
import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

/**
 * Some dimensions of the snapshot changed every lightmap color as the last step before the final clamp: they add a
 * fixed color, invert it or scale it. The lightmap is drawn by a shader since 1.21.2, so this reads the 16 by 16
 * result back from its texture, lets the dimension change it, and uploads it again. The colors are already inside 0
 * to 1 at that point in the snapshot too, so only rounding differs. The game redraws the lightmap once a tick, not
 * every frame. Only plain OpenGL calls, so the same code serves every version that draws the lightmap with a shader.
 */
public final class LightmapChange {
    private LightmapChange() {}

    /** Rewrites the 16 by 16 lightmap texture: x is block light, y is sky light. */
    public static void apply(InfiniteDimension dimension, int texture) {
        ByteBuffer pixels = MemoryUtil.memAlloc(16 * 16 * 4);
        // The game keeps its own record of the bound texture; putting the old one back keeps that record true.
        int bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            // Games from 1.21.5 leave the pack layout of their last download set. With a row length left there, rows
            // after the first would land past this buffer.
            GL11.glPixelStorei(GL11.GL_PACK_ROW_LENGTH, 0);
            GL11.glPixelStorei(GL11.GL_PACK_SKIP_ROWS, 0);
            GL11.glPixelStorei(GL11.GL_PACK_SKIP_PIXELS, 0);
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 4);
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            float[] rgb = new float[3];
            for (int sky = 0; sky < 16; sky++) {
                for (int block = 0; block < 16; block++) {
                    int at = (sky * 16 + block) * 4;
                    for (int i = 0; i < 3; i++) rgb[i] = (pixels.get(at + i) & 0xFF) / 255.0F;
                    dimension.modifyLightmap(block, sky, rgb);
                    for (int i = 0; i < 3; i++) pixels.put(at + i, (byte) Math.round(clamp(rgb[i]) * 255.0F));
                }
            }
            // Other uploads leave these set to their own image's layout.
            GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 16, 16, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        } finally {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, bound);
            MemoryUtil.memFree(pixels);
        }
    }

    /** Puts the snapshot's own lightmap in place of the game's, for games whose lightmap left the snapshot's (26.1 on). */
    public static void replace(int texture, byte[] rgba) {
        ByteBuffer pixels = MemoryUtil.memAlloc(rgba.length);
        int bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            pixels.put(rgba).flip();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 16, 16, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        } finally {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, bound);
            MemoryUtil.memFree(pixels);
        }
    }

    private static float clamp(float v) {
        return v < 0.0F ? 0.0F : v > 1.0F ? 1.0F : v;
    }
}
