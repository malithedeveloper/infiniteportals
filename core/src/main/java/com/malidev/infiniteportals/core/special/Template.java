package com.malidev.infiniteportals.core.special;

import com.malidev.infiniteportals.core.Core;
import com.malidev.infiniteportals.core.gen.BlockStates;
import com.malidev.infiniteportals.core.noise.Maths;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A structure template of the snapshot, read from the .nbt file the platform puts on the class path from the snapshot
 * jar, and the snapshot's StructureTemplate.placeInWorld with no processors but the ship's.
 *
 * <p>After placing, the snapshot let every placed block and its neighbours update their shape. Core ports what those
 * updates change in the templates the specials use: wall connections and stair shapes, and the block ticks of leaves
 * and the fluid ticks of liquids and waterlogged blocks. Other blocks keep the state the template gives them.
 */
final class Template {
    private static final Map<String, Template> CACHE = new ConcurrentHashMap<String, Template>();
    private static final Template MISSING = new Template();
    /** Down, up, north, south, west, east, as the snapshot's Direction. */
    private static final int[][] STEP = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    private static final int[] OPPOSITE = {1, 0, 3, 2, 5, 4};
    private static final String[] NAMES = {"down", "up", "north", "south", "west", "east"};
    /** Horizontal directions clockwise from north, as the snapshot rotated them. */
    private static final int[] CLOCKWISE = {-1, -1, 5, 4, 2, 3}, COUNTER = {-1, -1, 4, 5, 3, 2};
    private static final int[] SHAPE_ORDER = {4, 5, 2, 3, 0, 1};
    /** Paintings at least two blocks wide, and two blocks high, which hang half a block off their block's centre. */
    private static final List<String> WIDE = java.util.Arrays.asList("minecraft:pool", "minecraft:courbet", "minecraft:sea", "minecraft:sunset",
        "minecraft:creebet", "minecraft:match", "minecraft:bust", "minecraft:stage", "minecraft:void", "minecraft:skull_and_roses", "minecraft:wither",
        "minecraft:fighters", "minecraft:pointer", "minecraft:pigscene", "minecraft:burning_skull", "minecraft:skeleton", "minecraft:donkey_kong");
    private static final List<String> TALL = java.util.Arrays.asList("minecraft:wanderer", "minecraft:graham", "minecraft:match", "minecraft:bust",
        "minecraft:stage", "minecraft:void", "minecraft:skull_and_roses", "minecraft:wither", "minecraft:fighters", "minecraft:pointer",
        "minecraft:pigscene", "minecraft:burning_skull");

    /** The size the template was saved with, all zero for a missing template. */
    final int[] size;
    private final int[][] pos;
    private final int[] state;
    private final String[] names;
    private final Map<String, Object>[] nbt;
    private final List<Map<String, Object>> entities;

    private Template() {
        size = new int[3];
        pos = new int[0][];
        state = new int[0];
        names = new String[0];
        @SuppressWarnings("unchecked")
        Map<String, Object>[] none = new Map[0];
        nbt = none;
        entities = new ArrayList<Map<String, Object>>();
    }

    @SuppressWarnings("unchecked")
    private Template(Map<String, Object> root) {
        List<Object> sizes = (List<Object>) root.get("size");
        size = new int[] {(Integer) sizes.get(0), (Integer) sizes.get(1), (Integer) sizes.get(2)};
        List<Object> palette = (List<Object>) root.get("palette");
        String[] paletteNames = new String[palette.size()];
        for (int i = 0; i < paletteNames.length; i++) {
            Map<String, Object> entry = (Map<String, Object>) palette.get(i);
            Map<String, String> values = new LinkedHashMap<String, String>();
            Map<String, Object> properties = (Map<String, Object>) entry.get("Properties");
            if (properties != null) for (Map.Entry<String, Object> e : properties.entrySet()) values.put(e.getKey(), (String) e.getValue());
            paletteNames[i] = States.lenient((String) entry.get("Name"), values);
        }
        List<Object> blocks = new ArrayList<Object>((List<Object>) root.get("blocks"));
        // Sorted by height only, keeping the file's order otherwise, as the snapshot did.
        java.util.Collections.sort(blocks, new java.util.Comparator<Object>() {
            public int compare(Object a, Object b) {
                return Integer.compare(y(a), y(b));
            }
        });
        int n = blocks.size();
        pos = new int[n][];
        state = new int[n];
        names = new String[n];
        nbt = new Map[n];
        for (int i = 0; i < n; i++) {
            Map<String, Object> block = (Map<String, Object>) blocks.get(i);
            List<Object> p = (List<Object>) block.get("pos");
            pos[i] = new int[] {(Integer) p.get(0), (Integer) p.get(1), (Integer) p.get(2)};
            names[i] = paletteNames[(Integer) block.get("state")];
            state[i] = BlockStates.id(names[i]);
            nbt[i] = (Map<String, Object>) block.get("nbt");
        }
        entities = new ArrayList<Map<String, Object>>();
        List<Object> list = (List<Object>) root.get("entities");
        if (list != null) for (Object e : list) if (((Map<String, Object>) e).containsKey("nbt")) entities.add((Map<String, Object>) e);
    }

    @SuppressWarnings("unchecked")
    private static int y(Object block) {
        return (Integer) ((List<Object>) ((Map<String, Object>) block).get("pos")).get(1);
    }

    /** The template of this name, or one with nothing in it when the platform did not provide the file. */
    static Template get(String name) {
        Template t = CACHE.get(name);
        if (t != null) return t;
        try (InputStream in = Core.snapshotFile("data/minecraft/structures/" + name + ".nbt")) {
            t = in == null ? MISSING : new Template(Nbt.read(in));
        } catch (IOException e) {
            throw new IllegalStateException("cannot read template " + name, e);
        }
        CACHE.put(name, t);
        return t;
    }

    /** How a template is placed: turned clockwise {@code rotation} quarter turns, clipped to a box, maybe as the ship. */
    static final class Placement {
        int rotation;
        /** Inclusive x0, y0, z0, x1, y1, z1, or null for no clipping. */
        int[] box;
        /** The ship's processor: structure blocks and air are not placed; its entities are not either. */
        boolean ship;
    }

    /** StructureTemplate.placeInWorld at an origin, rotated around the origin. */
    void place(Region region, int x0, int y0, int z0, Placement settings) {
        if (pos.length == 0 && (settings.ship || entities.isEmpty()) || size[0] < 1 || size[1] < 1 || size[2] < 1) return;
        List<int[]> placed = new ArrayList<int[]>();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (int i = 0; i < pos.length; i++) {
            if (settings.ship && (state[i] == States.AIR || States.block(names[i]).equals("minecraft:structure_block"))) continue;
            int[] p = transform(pos[i], settings.rotation, x0, y0, z0);
            if (!inside(settings.box, p)) continue;
            region.set(p[0], p[1], p[2], settings.rotation == 0 ? state[i] : BlockStates.id(rotate(names[i], settings.rotation)));
            minX = Math.min(minX, p[0]);
            minY = Math.min(minY, p[1]);
            minZ = Math.min(minZ, p[2]);
            maxX = Math.max(maxX, p[0]);
            maxY = Math.max(maxY, p[1]);
            maxZ = Math.max(maxZ, p[2]);
            placed.add(p);
            if (nbt[i] != null) region.blockEntity(p[0], p[1], p[2], blockEntity(nbt[i], p));
        }
        if (minX <= maxX) {
            int sx = maxX - minX + 1, sy = maxY - minY + 1, sz = maxZ - minZ + 1;
            boolean[] full = new boolean[sx * sy * sz];
            for (int[] p : placed) full[((p[0] - minX) * sy + p[1] - minY) * sz + p[2] - minZ] = true;
            edges(region, full, sx, sy, sz, minX, minY, minZ);
            for (int[] p : placed) {
                int before = region.get(p[0], p[1], p[2]);
                int after = before;
                for (int d : SHAPE_ORDER) after = updateShape(region, after, d, p[0], p[1], p[2]);
                if (after != before) region.set(p[0], p[1], p[2], after);
            }
        }
        if (!settings.ship) {
            for (Map<String, Object> e : entities) placeEntity(region, e, x0, y0, z0, settings);
        }
    }

    /** The data markers of structure blocks, rotated and moved like the blocks: {x, y, z} and the marker text. */
    @SuppressWarnings("unchecked")
    List<Object[]> markers(int x0, int y0, int z0, Placement settings) {
        List<Object[]> out = new ArrayList<Object[]>();
        for (int i = 0; i < pos.length; i++) {
            if (nbt[i] == null || !States.block(names[i]).equals("minecraft:structure_block")) continue;
            int[] p = transform(pos[i], settings.rotation, x0, y0, z0);
            if (inside(settings.box, p) && "DATA".equals(nbt[i].get("mode"))) out.add(new Object[] {p, nbt[i].get("metadata")});
        }
        return out;
    }

    private static boolean inside(int[] box, int[] p) {
        return box == null || p[0] >= box[0] && p[1] >= box[1] && p[2] >= box[2] && p[0] <= box[3] && p[1] <= box[4] && p[2] <= box[5];
    }

    /** StructureTemplate.transform with the pivot at the origin. */
    private static int[] transform(int[] p, int rotation, int x0, int y0, int z0) {
        int x = p[0], z = p[2];
        switch (rotation) {
            case 1: return new int[] {x0 - z, y0 + p[1], z0 + x};
            case 2: return new int[] {x0 - x, y0 + p[1], z0 - z};
            case 3: return new int[] {x0 + z, y0 + p[1], z0 - x};
            default: return new int[] {x0 + x, y0 + p[1], z0 + z};
        }
    }

    /**
     * A state turned clockwise by quarter turns: the facing of the block and the sides it connects to. Those are all
     * the rotating properties of the one template the specials place turned.
     */
    static String rotate(String state, int rotation) {
        if (rotation == 0 || state.indexOf('[') < 0) return state;
        Map<String, String> values = States.properties(state);
        String facing = values.get("facing");
        if (facing != null && !facing.equals("up") && !facing.equals("down")) {
            int d = index(facing);
            for (int r = 0; r < rotation; r++) d = CLOCKWISE[d];
            values.put("facing", NAMES[d]);
        }
        if (values.containsKey("north") && values.containsKey("east") && values.containsKey("south") && values.containsKey("west")) {
            String[] sides = {values.get("north"), values.get("east"), values.get("south"), values.get("west")};
            for (int i = 0; i < 4; i++) values.put(NAMES[CLOCKWISE_ORDER[(i + rotation) % 4]], sides[i]);
        }
        return States.name(States.block(state), values);
    }

    private static final int[] CLOCKWISE_ORDER = {2, 5, 3, 4};

    private static int index(String direction) {
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(direction)) return i;
        throw new IllegalArgumentException(direction);
    }

    /** The block entity data the snapshot saved after loading the template's: position set, an empty lock gone. */
    private static String blockEntity(Map<String, Object> tag, int[] p) {
        Map<String, Object> copy = new TreeMap<String, Object>(tag);
        copy.put("x", p[0]);
        copy.put("y", p[1]);
        copy.put("z", p[2]);
        if ("".equals(copy.get("Lock"))) copy.remove("Lock");
        // The snapshot's beacon saves its level but does not load it; it counts again once the chunk is loaded.
        if ("minecraft:beacon".equals(copy.get("id"))) copy.put("Levels", 0);
        return Nbt.snbt(copy);
    }

    @SuppressWarnings("unchecked")
    private static void placeEntity(Region region, Map<String, Object> e, int x0, int y0, int z0, Placement settings) {
        List<Object> blockPos = (List<Object>) e.get("blockPos");
        int[] at = transform(new int[] {(Integer) blockPos.get(0), (Integer) blockPos.get(1), (Integer) blockPos.get(2)}, settings.rotation, x0, y0, z0);
        if (!inside(settings.box, at)) return;
        List<Object> p = (List<Object>) e.get("pos");
        double x = (Double) p.get(0), y = (Double) p.get(1), z = (Double) p.get(2);
        double wx = x0 + x, wy = y0 + y, wz = z0 + z;
        Map<String, Object> tag = new TreeMap<String, Object>((Map<String, Object>) e.get("nbt"));
        // The snapshot removed it too, so each placed entity got a random one.
        tag.remove("UUID");
        if (tag.containsKey("TileX")) {
            // A hanging entity takes its block from its new position, then its position from that block and its facing.
            int tx = Maths.floor(wx), ty = Maths.floor(wy), tz = Maths.floor(wz);
            tag.put("TileX", tx);
            tag.put("TileY", ty);
            tag.put("TileZ", tz);
            int facing = (Byte) tag.get("Facing");
            if ("minecraft:item_frame".equals(tag.get("id"))) {
                int[] d = STEP[facing];
                wx = tx + 0.5 - d[0] * 0.46875;
                wy = ty + 0.5 - d[1] * 0.46875;
                wz = tz + 0.5 - d[2] * 0.46875;
            } else {
                // Facing counts south, west, north, east; the counterclockwise side of (x, z) is (z, -x).
                int[] d = STEP[new int[] {3, 4, 2, 5}[facing]];
                String motive = (String) tag.get("Motive");
                double h = WIDE.contains(motive) ? 0.5 : 0.0, i = TALL.contains(motive) ? 0.5 : 0.0;
                wx = tx + 0.5;
                wy = ty + 0.5;
                wz = tz + 0.5;
                wx -= d[0] * 0.46875;
                wz -= d[2] * 0.46875;
                wy += i;
                wx += h * d[2];
                wz += h * -d[0];
            }
        }
        List<Object> position = new ArrayList<Object>();
        position.add(wx);
        position.add(wy);
        position.add(wz);
        tag.put("Pos", position);
        region.entity(Nbt.snbt(tag));
    }

    /** StructureTemplate.updateShapeAtEdge: every face between a placed block and one not placed, both sides told. */
    private static void edges(Region region, boolean[] full, int sx, int sy, int sz, int x0, int y0, int z0) {
        // Faces along z, then y, then x, in the order the snapshot's voxel shape visited them.
        for (int a = 0; a < sx; a++) for (int b = 0; b < sy; b++) faces(region, full, sx, sy, sz, x0, y0, z0, a, b, -1, 2, 3);
        for (int c = 0; c < sz; c++) for (int a = 0; a < sx; a++) faces(region, full, sx, sy, sz, x0, y0, z0, a, -1, c, 0, 1);
        for (int b = 0; b < sy; b++) for (int c = 0; c < sz; c++) faces(region, full, sx, sy, sz, x0, y0, z0, -1, b, c, 4, 5);
    }

    /** One line of cells along the axis given as -1; {@code negative} and {@code positive} are its two directions. */
    private static void faces(Region region, boolean[] full, int sx, int sy, int sz, int x0, int y0, int z0, int a, int b, int c, int negative, int positive) {
        int length = a < 0 ? sx : b < 0 ? sy : sz;
        boolean last = false;
        for (int n = 0; n <= length; n++) {
            int x = a < 0 ? n : a, y = b < 0 ? n : b, z = c < 0 ? n : c;
            boolean now = n != length && full[(x * sy + y) * sz + z];
            if (!last && now) face(region, negative, x0 + x, y0 + y, z0 + z);
            if (last && !now) face(region, positive, x0 + (a < 0 ? n - 1 : x), y0 + (b < 0 ? n - 1 : y), z0 + (c < 0 ? n - 1 : z));
            last = now;
        }
    }

    private static void face(Region region, int d, int x, int y, int z) {
        int nx = x + STEP[d][0], ny = y + STEP[d][1], nz = z + STEP[d][2];
        int s1 = region.get(x, y, z), s2 = region.get(nx, ny, nz);
        int s1u = updateShape(region, s1, d, x, y, z);
        if (s1u != s1) region.set(x, y, z, s1u);
        int s2u = updateShape(region, s2, OPPOSITE[d], nx, ny, nz, s1u);
        if (s2u != s2) region.set(nx, ny, nz, s2u);
    }

    private static int updateShape(Region region, int state, int d, int x, int y, int z) {
        return updateShape(region, state, d, x, y, z, region.get(x + STEP[d][0], y + STEP[d][1], z + STEP[d][2]));
    }

    /** BlockState.updateShape for the blocks whose updates core ports; the neighbour is in direction {@code d}. */
    private static int updateShape(Region region, int state, int d, int x, int y, int z, int neighbour) {
        if (state >= Facts.UPDATES.length || !Facts.UPDATES[state]) return state;
        String name = BlockStates.name(state);
        String block = States.block(name);
        Facts facts = Facts.of(block);
        if (facts == null) return state;
        Map<String, String> values = States.properties(name);
        if ("true".equals(values.get("waterlogged")) && !facts.liquid) region.fluidTick(x, y, z);
        if (facts.leaves) {
            String other = BlockStates.name(neighbour);
            Facts nf = Facts.of(States.block(other));
            int distance = nf != null && nf.log ? 0 : nf != null && nf.leaves ? Integer.parseInt(States.get(other, "distance")) : 7;
            int i = distance + 1;
            if (i != 1 || Integer.parseInt(values.get("distance")) != i) region.blockTick(x, y, z);
            return state;
        }
        if (facts.liquid) {
            if ((Facts.mask(state) & Facts.SOURCE) != 0 || (Facts.mask(neighbour) & Facts.SOURCE) != 0) region.fluidTick(x, y, z);
            return state;
        }
        if (facts.stairs) {
            if (d < 2) return state;
            values.put("shape", stairsShape(region, values, x, y, z));
            return BlockStates.id(States.name(block, values));
        }
        if (facts.wall) {
            if (d == 0) return state;
            boolean[] connected = new boolean[4];
            for (int i = 0; i < 4; i++) connected[i] = !"none".equals(values.get(NAMES[CLOCKWISE_ORDER[i]]));
            int above;
            if (d == 1) {
                above = neighbour;
            } else {
                int opposite = OPPOSITE[d];
                for (int i = 0; i < 4; i++) {
                    if (CLOCKWISE_ORDER[i] == d) connected[i] = connectsTo(neighbour, (Facts.mask(neighbour) & 1 << opposite) != 0, opposite);
                }
                above = region.get(x, y + 1, z);
            }
            boolean n = connected[0], e = connected[1], s = connected[2], w = connected[3];
            int cover = Facts.mask(above);
            Facts aboveFacts = Facts.of(States.block(BlockStates.name(above)));
            boolean bl5 = (!n || e || !s || w) && (n || !e || s || !w);
            boolean up = bl5 || aboveFacts != null && aboveFacts.postOverride || (cover & Facts.COVERS_POST) != 0;
            values.put("up", Boolean.toString(up));
            for (int i = 0; i < 4; i++) {
                values.put(NAMES[CLOCKWISE_ORDER[i]], !connected[i] ? "none" : (cover & Facts.COVERS_SIDE[i]) != 0 ? "tall" : "low");
            }
            return BlockStates.id(States.name(block, values));
        }
        return state;
    }

    private static boolean connectsTo(int state, boolean sturdy, int direction) {
        String name = BlockStates.name(state);
        Facts facts = Facts.of(States.block(name));
        boolean noConnect = facts != null && facts.noConnect;
        boolean wall = facts != null && facts.walls;
        boolean gate = facts != null && facts.gate && axis(index(States.get(name, "facing"))) == axis(CLOCKWISE[direction]);
        return !noConnect && sturdy || wall || gate;
    }

    private static int axis(int d) {
        return d < 2 ? 1 : d < 4 ? 2 : 0;
    }

    /** StairBlock.getStairsShape. */
    private static String stairsShape(Region region, Map<String, String> values, int x, int y, int z) {
        int facing = index(values.get("facing"));
        String half = values.get("half");
        String front = stairs(region, x + STEP[facing][0], y, z + STEP[facing][2]);
        if (front != null && half.equals(States.get(front, "half"))) {
            int f2 = index(States.get(front, "facing"));
            if (axis(f2) != axis(facing) && canTakeShape(region, values, x, y, z, OPPOSITE[f2])) return f2 == COUNTER[facing] ? "outer_left" : "outer_right";
        }
        int back = OPPOSITE[facing];
        String behind = stairs(region, x + STEP[back][0], y, z + STEP[back][2]);
        if (behind != null && half.equals(States.get(behind, "half"))) {
            int f3 = index(States.get(behind, "facing"));
            if (axis(f3) != axis(facing) && canTakeShape(region, values, x, y, z, f3)) return f3 == COUNTER[facing] ? "inner_left" : "inner_right";
        }
        return "straight";
    }

    private static boolean canTakeShape(Region region, Map<String, String> values, int x, int y, int z, int d) {
        String other = stairs(region, x + STEP[d][0], y + STEP[d][1], z + STEP[d][2]);
        return other == null || !values.get("facing").equals(States.get(other, "facing")) || !values.get("half").equals(States.get(other, "half"));
    }

    /** The state at a position if it is stairs, else null. */
    private static String stairs(Region region, int x, int y, int z) {
        String name = BlockStates.name(region.get(x, y, z));
        Facts facts = Facts.of(States.block(name));
        return facts != null && facts.stairs ? name : null;
    }

    /**
     * What shape updates ask of a block, from shape_facts.txt: per state, which faces are sturdy, which parts of a
     * wall below it the bottom of its collision shape covers, and whether it holds a fluid source.
     */
    static final class Facts {
        static final int COVERS_POST = 1 << 6, SOURCE = 1 << 11;
        /** North, east, south, west: the wall tests in the order of the resource. */
        static final int[] COVERS_SIDE = {1 << 7, 1 << 8, 1 << 9, 1 << 10};
        private static final Map<String, Facts> BLOCKS = new HashMap<String, Facts>();
        private static final Map<String, Integer> MASKS = new HashMap<String, Integer>();
        /** Per state number, whether a shape update can change the state or schedule a tick. */
        static final boolean[] UPDATES;

        static {
            for (String line : States.lines("shape_facts.txt")) {
                int colon = line.indexOf(" :");
                String[] parts = (colon < 0 ? line : line.substring(0, colon)).split(" ");
                String block = parts[0];
                int[] all = States.possible(block);
                int k = 0;
                for (int i = 1; i < parts.length; i++) {
                    String[] run = parts[i].split("\\*");
                    int mask = Integer.parseInt(run[0]), count = run.length > 1 ? Integer.parseInt(run[1]) : 1;
                    for (int c = 0; c < count; c++) MASKS.put(BlockStates.name(all[k++]), mask);
                }
                Facts f = new Facts();
                if (colon >= 0) {
                    for (String kind : line.substring(colon + 2).split(",")) {
                        if (kind.equals("leaves")) f.leaves = true;
                        else if (kind.equals("stairs")) f.stairs = true;
                        else if (kind.equals("wall")) f.wall = true;
                        else if (kind.equals("gate")) f.gate = true;
                        else if (kind.equals("liquid")) f.liquid = true;
                        else if (kind.equals("log")) f.log = true;
                        else if (kind.equals("walls")) f.walls = true;
                        else if (kind.equals("post_override")) f.postOverride = true;
                        else if (kind.equals("no_connect")) f.noConnect = true;
                    }
                }
                BLOCKS.put(block, f);
            }
            // The loop above numbered every state of every snapshot block, so a later number is never a snapshot state.
            UPDATES = new boolean[BlockStates.count()];
            for (Map.Entry<String, Integer> e : MASKS.entrySet()) {
                Facts f = BLOCKS.get(States.block(e.getKey()));
                UPDATES[BlockStates.id(e.getKey())] = f.leaves || f.stairs || f.wall || f.liquid || e.getKey().contains("waterlogged=true");
            }
        }

        boolean leaves, stairs, wall, gate, liquid, log, walls, postOverride, noConnect;

        static Facts of(String block) {
            return BLOCKS.get(block);
        }

        static int mask(int state) {
            Integer m = MASKS.get(BlockStates.name(state));
            return m == null ? 0 : m;
        }
    }
}
