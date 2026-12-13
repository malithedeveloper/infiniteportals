package com.malidev.infiniteportals.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The snapshot's box of infinite books: the book a box holds follows from where it is and the side it faces. A box
 * holds none in the first and last column of its chunk.
 */
public final class BookBox {
    private static final String CHARACTERS = " ,.abcdefghijklmnopqrstuvwxyz";
    /** Obfuscated text, as the snapshot wrote it. */
    public static final String AUTHOR = "§kUniverse itself";

    private final int chunkX, chunkZ, i, j, k;

    private BookBox(int x, int y, int z, String facing) {
        chunkX = x >> 4;
        chunkZ = z >> 4;
        i = y;
        if (facing.equals("NORTH")) {
            j = 15 - x & 15;
            k = 0;
        } else if (facing.equals("SOUTH")) {
            j = x & 15;
            k = 2;
        } else if (facing.equals("EAST")) {
            j = 15 - z & 15;
            k = 1;
        } else {
            j = z & 15;
            k = 3;
        }
    }

    /** The book of a box at x y z facing NORTH, SOUTH, EAST or WEST, or null. */
    public static BookBox at(int x, int y, int z, String facing) {
        BookBox box = new BookBox(x, y, z, facing);
        return box.j > 0 && box.j < 15 ? box : null;
    }

    public String title() {
        return chunkX + "/" + chunkZ + "/" + k + "/" + j + "/" + i;
    }

    /** Sixteen pages of 128 characters each. */
    public List<String> pages() {
        Random first = new Random(chunkX), second = new Random(chunkZ), third = new Random((j << 8) + (i << 4) + k);
        List<String> pages = new ArrayList<String>();
        for (int page = 0; page < 16; page++) {
            StringBuilder text = new StringBuilder();
            for (int c = 0; c < 128; c++) text.append(CHARACTERS.charAt(Math.floorMod(first.nextInt() + second.nextInt() - third.nextInt(), CHARACTERS.length())));
            pages.add(text.toString());
        }
        return pages;
    }
}
