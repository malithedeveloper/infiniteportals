package com.malidev.infiniteportals.core;

/**
 * The snapshot's test that a portal block still sits in a whole obsidian frame filled with its own kind of portal.
 * Newer games only know frames filled with nether portal blocks, so the neither portal keeps this one.
 */
public final class PortalFrame {
    /** What {@link World#kind} reports for a block. */
    public static final int OTHER = 0, OBSIDIAN = 1, EMPTY = 2, PORTAL = 3;

    /** The blocks around a portal. EMPTY means air or fire; PORTAL means the portal block being tested. */
    public interface World {
        int kind(int x, int y, int z);
    }

    private PortalFrame() {}

    /**
     * Whether the portal at x, y, z is still whole. {@code alongX} is true for a portal whose blocks line up along
     * the x axis. {@code minY} is the lowest block of the world, 0 in the snapshot.
     */
    public static boolean isComplete(World world, int x, int y, int z, boolean alongX, int minY) {
        int leftX = alongX ? 1 : 0, leftZ = alongX ? 0 : -1;
        int bottom = y;
        while (bottom > y - 21 && bottom > minY && empty(world.kind(x, bottom - 1, z))) bottom--;
        int i = edge(world, x, bottom, z, leftX, leftZ) - 1;
        if (i < 0) return false;
        int cornerX = x + leftX * i, cornerZ = z + leftZ * i;
        int width = edge(world, cornerX, bottom, cornerZ, -leftX, -leftZ);
        if (width < 2 || width > 21) return false;
        int portals = 0, height;
        rows:
        for (height = 0; height < 21; height++) {
            for (int j = 0; j < width; j++) {
                int px = cornerX - leftX * j, py = bottom + height, pz = cornerZ - leftZ * j;
                int kind = world.kind(px, py, pz);
                if (!empty(kind)) break rows;
                if (kind == PORTAL) portals++;
                if (j == 0) {
                    if (world.kind(px + leftX, py, pz + leftZ) != OBSIDIAN) break rows;
                } else if (j == width - 1) {
                    if (world.kind(px - leftX, py, pz - leftZ) != OBSIDIAN) break rows;
                }
            }
        }
        for (int j = 0; j < width; j++) {
            if (world.kind(cornerX - leftX * j, bottom + height, cornerZ - leftZ * j) != OBSIDIAN) {
                height = 0;
                break;
            }
        }
        return height >= 3 && height <= 21 && portals >= width * height;
    }

    private static boolean empty(int kind) { return kind == EMPTY || kind == PORTAL; }

    /** Steps along empty blocks standing on obsidian; the count if obsidian ends the row, else 0. */
    private static int edge(World world, int x, int y, int z, int dx, int dz) {
        int i;
        for (i = 0; i < 22; i++) {
            if (!empty(world.kind(x + dx * i, y, z + dz * i)) || world.kind(x + dx * i, y - 1, z + dz * i) != OBSIDIAN) break;
        }
        return world.kind(x + dx * i, y, z + dz * i) == OBSIDIAN ? i : 0;
    }
}
