package com.malidev.infiniteportals.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class BookBoxTest {
    /** What the snapshot's own code gives (scratch BookOracle, from the decompiled BookBoxBlock). */
    @Test void snapshotBook() {
        BookBox box = BookBox.at(1605, 200, 1664, "NORTH");
        assertEquals("100/104/0/10/200", box.title());
        List<String> pages = box.pages();
        assertEquals(16, pages.size());
        assertEquals(128, pages.get(0).length());
        assertTrue(pages.get(0).startsWith("kp,,irp.hqjsldxxwjk"), pages.get(0));
        assertTrue(pages.get(15).endsWith("vgpmtwzs.ixt"), pages.get(15));
        assertNull(BookBox.at(1600, 200, 1664, "NORTH"));
        assertNull(BookBox.at(1600, 200, 1664, "SOUTH"));
    }
}
