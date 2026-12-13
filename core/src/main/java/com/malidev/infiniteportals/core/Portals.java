package com.malidev.infiniteportals.core;

/**
 * Where portals lead. Dimensions are numbered as in the snapshot's dimension registry: 0 is the nether, 1 the
 * overworld, 2 the end, and every other number a dimension made from that number. The snapshot named those
 * "_generated:NUMBER", and so does this port.
 */
public final class Portals {
    public static final int NETHER = 0, OVERWORLD = 1, END = 2;
    public static final String NAMESPACE = "_generated";

    private Portals() {}

    /**
     * Where an entity in dimension {@code from} goes. {@code portal} is the number a neither portal stores, 0 for a
     * nether portal. A negative result means nowhere: the snapshot crashed there.
     */
    public static int target(int from, int portal) {
        if (portal != 0) return portal;
        if (isGenerated(from)) return OVERWORLD;
        return from == NETHER ? OVERWORLD : NETHER;
    }

    public static boolean isGenerated(int id) { return id != NETHER && id != OVERWORLD && id != END; }

    /** How much x and z are multiplied by on the way. Only trips between the overworld and the nether change them. */
    public static double scale(int from, int to) {
        if (from == OVERWORLD && to == NETHER) return 1.0 / 8.0;
        if (from == NETHER && to == OVERWORLD) return 8.0;
        return 1.0;
    }

    /** The number in a "_generated:NUMBER" name, or -1 for any other name. */
    public static int parse(String namespace, String path) {
        if (!NAMESPACE.equals(namespace) || path.isEmpty() || path.length() > 10) return -1;
        for (int i = 0; i < path.length(); i++) if (path.charAt(i) < '0' || path.charAt(i) > '9') return -1;
        long id = Long.parseLong(path);
        return id > Integer.MAX_VALUE || !isGenerated((int) id) || !path.equals(Long.toString(id)) ? -1 : (int) id;
    }
}
