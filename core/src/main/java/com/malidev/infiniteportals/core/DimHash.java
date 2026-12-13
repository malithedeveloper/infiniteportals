package com.malidev.infiniteportals.core;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

/** Turns the text of a book into the number of a dimension, the way the snapshot did. */
public final class DimHash {
    /** The one page the snapshot read from a written book without a valid tag: a red error line, formatting codes included. */
    public static final String INVALID_BOOK = "\u00a74* Invalid book tag *\u00a7r";

    private static volatile String lastText = "";

    private DimHash() {}

    /**
     * The first four bytes of a salted SHA-256, read little-endian, without the sign bit. Remembers the text, as the
     * snapshot did: the last page dimension reads the last text hashed when it is created.
     */
    public static int of(String text) {
        lastText = text;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest((text + ":why_so_salty#LazyCrypto").getBytes(StandardCharsets.UTF_8));
            return ((digest[0] & 0xFF) | (digest[1] & 0xFF) << 8 | (digest[2] & 0xFF) << 16 | (digest[3] & 0xFF) << 24) & Integer.MAX_VALUE;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * The text a book stands for: its pages as plain text, one line break between two pages. A book whose text is
     * empty does nothing; a book of two empty pages is a single line break, which is not empty.
     */
    public static String bookText(List<String> pages) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) {
            if (i > 0) text.append('\n');
            text.append(pages.get(i));
        }
        return text.toString();
    }

    /** The text hashed last, empty before the first; the snapshot's getLastPasshphrase. */
    public static String lastText() {
        return lastText;
    }
}
