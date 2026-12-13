package com.malidev.infiniteportals.core.special;

import com.malidev.infiniteportals.core.Core;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * The snapshot's CharFeature: an 8 by 8 picture of a character from chars.bin, which the platform puts on the class
 * path from the snapshot jar. Rows go along {@code down}, the pixels of a row along {@code east}.
 */
final class Glyphs {
    private static final Map<Character, byte[]> CONTENTS = load();
    private static final byte[] REPLACEMENT = CONTENTS.get('�');

    interface Pixel {
        void set(int x, int y, int z);
    }

    private Glyphs() {}

    private static Map<Character, byte[]> load() {
        Map<Character, byte[]> map = new HashMap<Character, byte[]>();
        InputStream stream = Core.snapshotFile("chars.bin");
        if (stream == null) return map;
        try (DataInputStream in = new DataInputStream(stream)) {
            while (true) {
                char c = in.readChar();
                byte[] bs = new byte[8];
                if (in.read(bs) != 8) break;
                map.put(c, bs);
            }
        } catch (EOFException e) {
            // The end of the file.
        } catch (IOException e) {
            // The snapshot kept what it had read.
        }
        return map;
    }

    /** {@code east} and {@code down} are steps as {x, y, z}. */
    static void place(char c, int x, int y, int z, int[] east, int[] down, Pixel pixel) {
        byte[] bs = CONTENTS.containsKey(c) ? CONTENTS.get(c) : REPLACEMENT;
        if (bs == null) return;
        for (int i = 0; i < 8; i++) {
            int px = x + down[0] * i, py = y + down[1] * i, pz = z + down[2] * i;
            for (int bit = 128; bit != 0; bit >>= 1) {
                if ((bs[i] & bit) != 0) pixel.set(px, py, pz);
                px += east[0];
                py += east[1];
                pz += east[2];
            }
        }
    }
}
