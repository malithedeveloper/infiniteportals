package com.malidev.infiniteportals.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PortalsTest {
    @Test void targets() {
        assertEquals(Portals.NETHER, Portals.target(Portals.OVERWORLD, 0));
        assertEquals(Portals.OVERWORLD, Portals.target(Portals.NETHER, 0));
        assertEquals(Portals.NETHER, Portals.target(Portals.END, 0));
        assertEquals(Portals.OVERWORLD, Portals.target(726931095, 0));
        assertEquals(42, Portals.target(726931095, 42));
        assertEquals(8.0, Portals.scale(Portals.NETHER, Portals.OVERWORLD));
        assertEquals(1.0, Portals.scale(Portals.NETHER, 42));
        assertEquals(42, Portals.parse("_generated", "42"));
        assertEquals(-1, Portals.parse("_generated", "1"));
        assertEquals(-1, Portals.parse("_generated", "042"));
        assertEquals(-1, Portals.parse("_generated", "2147483648"));
        assertEquals(-1, Portals.parse("minecraft", "42"));
    }

    @Test void overworldDayTime() {
        for (int id = 1; id < 300; id++) {
            InfiniteDimension dimension = InfiniteDimension.of(id * 7919);
            for (long time = 0; time < 100000; time += 997) {
                long overworld = dimension.overworldDayTime(time);
                assertEquals(time / 24000, overworld / 24000, "same day");
                double day = ((overworld / 24000.0 - 0.25) % 1.0 + 1.0) % 1.0;
                double sun = (day * 2.0 + 0.5 - Math.cos(day * Math.PI) / 2.0) / 3.0;
                // One tick of an overworld day moves the sun by at most 1/12000 of a turn on this curve.
                assertEquals(dimension.timeOfDay(time, 0.0F), sun, 1e-4, "dimension " + id * 7919 + " at " + time);
            }
        }
    }

    @Test void lightmap() {
        // No ambient light, full daylight, no effects: the snapshot's numbers by hand, truncated as it did.
        float[] ramp = new float[16];
        for (int i = 0; i < 16; i++) ramp[i] = i / 15.0F / (4.0F - 3.0F * i / 15.0F);
        byte[] pixels = InfiniteDimension.lightmap(ramp, 1.0F, new float[] {1.0F, 1.0F, 1.0F}, 1.5F, 0.0F, 0.0F, 0.0F, 0.0F, null);
        assertEquals(14, pixels[0] & 0xFF, "no light");
        assertEquals(250, pixels[15 * 16 * 4] & 0xFF, "sky 15");
        assertEquals(252, pixels[15 * 4] & 0xFF, "block 15, red");
        assertEquals(255, pixels[3] & 0xFF, "alpha");
    }

    @Test void frames() {
        // A frame 4 wide and 5 high along x, the inside filled with portal blocks.
        final Map<Long, Integer> blocks = new HashMap<Long, Integer>();
        for (int x = 0; x < 4; x++) for (int y = 0; y < 5; y++) {
            boolean edge = x == 0 || x == 3 || y == 0 || y == 4;
            blocks.put(key(x, y), edge ? PortalFrame.OBSIDIAN : PortalFrame.PORTAL);
        }
        PortalFrame.World world = new PortalFrame.World() {
            @Override public int kind(int x, int y, int z) {
                Integer kind = z == 0 ? blocks.get(key(x, y)) : null;
                return kind == null ? PortalFrame.EMPTY : kind;
            }
        };
        assertTrue(PortalFrame.isComplete(world, 1, 1, 0, true, 0));
        assertTrue(PortalFrame.isComplete(world, 2, 3, 0, true, 0));
        assertFalse(PortalFrame.isComplete(world, 1, 1, 0, false, 0));
        blocks.put(key(2, 2), PortalFrame.EMPTY);
        assertFalse(PortalFrame.isComplete(world, 1, 1, 0, true, 0));
        blocks.put(key(2, 2), PortalFrame.PORTAL);
        blocks.put(key(3, 2), PortalFrame.OTHER);
        assertFalse(PortalFrame.isComplete(world, 1, 1, 0, true, 0));
    }

    private static long key(int x, int y) { return (long) x << 32 | y & 0xFFFFFFFFL; }
}
