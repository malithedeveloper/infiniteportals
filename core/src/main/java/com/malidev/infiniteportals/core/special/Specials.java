package com.malidev.infiniteportals.core.special;

import com.malidev.infiniteportals.core.Core;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.InfiniteDimension.WorldType;
import com.malidev.infiniteportals.core.Special;
import com.malidev.infiniteportals.core.gen.ChunkWriter;
import com.malidev.infiniteportals.core.gen.WorldWriter;
import com.malidev.infiniteportals.core.gen.terrain.Mth;
import com.malidev.infiniteportals.core.gen.terrain.PerlinSimplexNoise;
import java.util.List;
import java.util.Random;

/** The snapshot's 43 hand-made dimensions, G01 to G40 with G14 three times, and the last page. */
public final class Specials {
    private Specials() {}

    /** The dimension a special number leads to, in a world with this seed, type and "generate structures" setting. */
    public static InfiniteDimension create(Special s, long seed, WorldType type, boolean structures) {
        switch (s) {
            case G01: return new G01(s, seed, type, structures);
            case G02: return new G02(s, seed, type, structures);
            case G03: return new G03(s, seed, type, structures);
            case G04: return new G04(s, seed, type, structures);
            case G05: return new G05(s, seed, type, structures);
            case G06: return new G06(s, seed, type, structures);
            case G07: return new Letters(s, seed, type, structures, Letters.credits(), "minecraft:netherite_block");
            case G08: return new G08(s, seed, type, structures);
            case G09: return new G09(s, seed, type, structures);
            case G10: return new G10(s, seed, type, structures);
            case G11: return new G11(s, seed, type, structures);
            case G12: return new G12(s, seed, type, structures);
            case G13: return new G13(s, seed, type, structures);
            case G14_RED: return new G14(s, seed, type, structures, rgb(1.0F, 0.0F, 0.0F));
            case G14_GREEN: return new G14(s, seed, type, structures, rgb(0.0F, 1.0F, 0.0F));
            case G14_BLUE: return new G14(s, seed, type, structures, rgb(0.0F, 0.0F, 1.0F));
            case G15: return new G15(s, seed, type, structures);
            case G16: return new G16(s, seed, type, structures);
            case G17: return new G17(s, seed, type, structures);
            case G18: return new G18(s, seed, type, structures);
            case G19: return new G19(s, seed, type, structures);
            case G20: return new G20(s, seed, type, structures);
            case G21: return new G21(s, seed, type, structures);
            case G22: return new G22(s, seed, type, structures);
            case G23: return new G23(s, seed, type, structures);
            case G24: return new G24(s, seed, type, structures);
            case G25: return new G25(s, seed, type, structures);
            case G26: return new G26(s, seed, type, structures);
            case G27: return new G27(s, seed, type, structures);
            case G28: return new G28(s, seed, type, structures);
            case G29: return new G29(s, seed, type, structures);
            case G30: return new G30(s, seed, type, structures);
            case G31: return new G31(s, seed, type, structures);
            case G32: return new G32(s, seed, type, structures);
            case G33: return new G33(s, seed, type, structures);
            case G34: return new G34(s, seed, type, structures);
            case G35: return new G35(s, seed, type, structures);
            case G36: return new G36(s, seed, type, structures);
            case G37: return new G37(s, seed, type, structures);
            case G38: return new G38(s, seed, type, structures);
            case G39: return new G39(s, seed, type, structures);
            case G40: return new G40(s, seed, type, structures);
            case LAST_PAGE: return new Letters(s, seed, type, structures, LastPage.message(), "minecraft:grass_block");
            default: throw new IllegalArgumentException(s.toString());
        }
    }

    private static float[] rgb(float r, float g, float b) {
        return SpecialDimension.rgb(r, g, b);
    }

    /** The snapshot's ColoredBlocks: wool, carpet, glass, panes, terracotta, glazed terracotta, concrete, powder. */
    static final int[][] COLORED = colored();

    private static int[][] colored() {
        String[] colors = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue",
            "brown", "green", "red", "black"};
        String[] kinds = {"wool", "carpet", "stained_glass", "stained_glass_pane", "terracotta", "glazed_terracotta", "concrete", "concrete_powder"};
        int[][] out = new int[kinds.length][colors.length];
        for (int k = 0; k < kinds.length; k++) for (int c = 0; c < colors.length; c++) out[k][c] = States.of("minecraft:" + colors[c] + "_" + kinds[k]);
        return out;
    }

    /** A sign's block entity as the snapshot saved it, with the given text on lines 2 and 3. */
    static String sign(int x, int y, int z, String line2, String line3) {
        return "{Color:\"black\",Text1:" + Nbt.quote(text("")) + ",Text2:" + Nbt.quote(text(line2)) + ",Text3:" + Nbt.quote(text(line3))
            + ",Text4:" + Nbt.quote(text("")) + ",id:\"minecraft:sign\",x:" + x + ",y:" + y + ",z:" + z + "}";
    }

    private static String text(String s) {
        return "{\"text\":\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}";
    }

    static final class G01 extends SpecialDimension {
        G01(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 0.0F, 12000.0F, "minecraft:desert", 100); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 8; i++) {
                int[] blocks = COLORED[((chunkX & Integer.MAX_VALUE) ^ i ^ (chunkZ & Integer.MAX_VALUE)) % COLORED.length];
                for (int k = 0; k < 16; k++) {
                    for (int l = 0; l < 16; l++) {
                        for (int m = 0; m < 16; m++) {
                            int n = 16 * i + l;
                            w.set(k, n, m, blocks[(k ^ n ^ m) % blocks.length]);
                        }
                    }
                }
            }
        }
    }

    static final class G02 extends SpecialDimension {
        private static final int BLUE = States.of("minecraft:blue_concrete"), LIGHT_BLUE = States.of("minecraft:light_blue_concrete");

        G02(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 0.0F, "minecraft:jungle", 100); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) for (int k = 0; k < 16; k++) w.set(i, j, k, BLUE);
            // The snapshot's own precedence: the shift is by 16 + z.
            Random random = new Random(chunkX << 16 + chunkZ);
            slash(w, 0, 0, random.nextBoolean());
            slash(w, 0, 8, random.nextBoolean());
            slash(w, 8, 0, random.nextBoolean());
            slash(w, 8, 8, random.nextBoolean());
        }

        private static void slash(ChunkWriter w, int i, int j, boolean left) {
            for (int k = 0; k < 8; k++) {
                for (int l = 0; l < 8; l++) {
                    if (Math.abs(left ? k - l : k + l - 7) > 1) continue;
                    for (int m = 16; m < 32; m++) w.set(k + i, m, l + j, LIGHT_BLUE);
                }
            }
        }
    }

    static final class G04 extends SpecialDimension {
        private static final int WHITE = States.of("minecraft:white_concrete"), ANT = States.of("minecraft:ant"),
            SIGN = States.of("minecraft:acacia_wall_sign");

        G04(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 12000.0F, "minecraft:the_void", 0); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) w.set(i, 0, j, WHITE);
            if (chunkX == 0 && chunkZ == 0) {
                w.set(0, 1, 0, ANT);
                w.blockTick(0, 1, 0);
                w.set(0, 3, 0, SIGN);
                w.blockEntity(0, 3, 0, sign(0, 3, 0, "PATIENCE", ""));
            }
        }
    }

    static final class G05 extends SpecialDimension {
        private static final int SPONGE = States.of("minecraft:sponge");

        G05(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 12000.0F, "minecraft:the_void", 0); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            if (chunkX < 0 || chunkZ < 0) return;
            for (int i = 0; i < 16; i++) {
                for (int j = 0; j < 256; j++) {
                    for (int k = 0; k < 16; k++) if (inSponge(chunkX * 16 + i, j, chunkZ * 16 + k)) w.set(i, j, k, SPONGE);
                }
            }
        }

        private static boolean inSponge(int i, int j, int k) {
            while (i != 0 || j != 0 || k != 0) {
                int ones = (i % 3 == 1 ? 1 : 0) + (j % 3 == 1 ? 1 : 0) + (k % 3 == 1 ? 1 : 0);
                if (ones >= 2) return false;
                i /= 3;
                j /= 3;
                k /= 3;
            }
            return true;
        }
    }

    /** G08 to G11, G14: the world's own overworld with a tint or lightmap of their own. */
    static final class G08 extends SpecialDimension.Overworld {
        private static final float[] GREEN = rgb(129.0F / 255.0F, 185.0F / 255.0F, 0.0F / 255.0F), YELLOW = rgb(255.0F / 255.0F, 185.0F / 255.0F, 2.0F / 255.0F),
            BLUE = rgb(1.0F / 255.0F, 164.0F / 255.0F, 239.0F / 255.0F), RED = rgb(244.0F / 255.0F, 78.0F / 255.0F, 36.0F / 255.0F);

        G08(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, true, null); }

        private static float[] color(int x, int z) {
            if (x < 0) return z > 0 ? GREEN : YELLOW;
            return z > 0 ? RED : BLUE;
        }

        @Override public float[] blockTint(int state, int x, int y, int z) { return color(x, z); }

        @Override public float[] entityTint(int type, int x, int y, int z) { return color(x, z); }
    }

    static final class G09 extends SpecialDimension.Overworld {
        private static final float[] WHITE = rgb(1.0F, 1.0F, 1.0F), BLACK = rgb(0.0F, 0.0F, 0.0F);

        G09(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, true, null); }

        @Override public float[] blockTint(int state, int x, int y, int z) { return ((x ^ y ^ z) & 1) == 0 ? WHITE : BLACK; }

        @Override public float[] entityTint(int type, int x, int y, int z) { return blockTint(0, x, y, z); }
    }

    static final class G10 extends SpecialDimension.Overworld {
        G10(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, true, null); }

        @Override
        public void modifyLightmap(int blockLight, int skyLight, float[] rgb) {
            for (int i = 0; i < 3; i++) rgb[i] = 1.0F - rgb[i];
        }
    }

    static final class G11 extends SpecialDimension.Overworld {
        G11(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, true, null); }

        @Override
        public float[] blockTint(int state, int x, int y, int z) {
            double d = x, e = z;
            double f = Math.sqrt(d * d + e * e);
            double v = 1.0 - (f - 50.0) / (100.0 - 50.0);
            float g = (float) (v < 0.0 ? 0.0 : v > 1.0 ? 1.0 : v);
            return rgb(g, g, g);
        }

        @Override public float[] entityTint(int type, int x, int y, int z) { return blockTint(0, x, y, z); }

        @Override public double[] fogColor(double[] biomeFog, float brightness) { return new double[3]; }
    }

    static final class G14 extends SpecialDimension.Overworld {
        private final float[] selector;

        G14(Special s, long seed, WorldType t, boolean st, float[] selector) {
            super(s, seed, t, st, true, null);
            this.selector = selector;
        }

        @Override public float[] blockTint(int state, int x, int y, int z) { return selector; }

        @Override public float[] entityTint(int type, int x, int y, int z) { return selector; }

        @Override public double[] fogColor(double[] biomeFog, float brightness) { return new double[] {selector[0], selector[1], selector[2]}; }

        @Override
        public void modifyLightmap(int blockLight, int skyLight, float[] rgb) {
            for (int i = 0; i < 3; i++) rgb[i] *= selector[i];
        }

        @Override public float[] sunTint() { return selector; }

        @Override public float[] moonTint() { return selector; }
    }

    static final class G12 extends SpecialDimension {
        private static final String[] FACE = {"00000000", "01100110", "01100110", "00011000", "00011000", "00111100", "00100100", "00000000"};
        private final PerlinSimplexNoise face, background;

        G12(Special s, long seed, WorldType t, boolean st) {
            super(s, seed, t, st, 1.0F, 0.0F, "minecraft:jungle", 100);
            // The snapshot drew both noises from an unseeded random, so faces changed from run to run; core seeds it with the world seed.
            Random random = new Random(seed);
            face = new PerlinSimplexNoise(random, -5, 0);
            background = new PerlinSimplexNoise(random, -5, 0);
        }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            face(w, chunkX, chunkZ, 0, 0);
            face(w, chunkX, chunkZ, 0, 8);
            face(w, chunkX, chunkZ, 8, 0);
            face(w, chunkX, chunkZ, 8, 8);
        }

        private void face(ChunkWriter w, int chunkX, int chunkZ, int i, int j) {
            double d = (1.0 + face.getValue(chunkX, chunkZ, false)) * 16.0;
            double e = (1.0 + background.getValue(chunkX, chunkZ, false)) * 16.0;
            Random random = Region.chunkRandom(2 * chunkX + i, 2 * chunkZ + j);
            int[] blocks = COLORED[random.nextInt(COLORED.length)];
            int faceState = blocks[random.nextInt(blocks.length)];
            int backState = blocks[random.nextInt(blocks.length)];
            for (int k = 0; k < 8; k++) {
                for (int l = 0; l < 8; l++) {
                    boolean bl = FACE[k].charAt(l) == '1';
                    double f = bl ? d : e;
                    for (int m = 1; m < f; m++) w.set(k + i, m, l + j, bl ? faceState : backState);
                }
            }
        }
    }

    static final class G20 extends SpecialDimension {
        private static final int BLACK = States.of("minecraft:black_concrete"), LIME = States.of("minecraft:lime_concrete");
        private static final double[] PURPLISH = {207.0F / 255.0F, 104.0F / 255.0F, 255.0F / 255.0F};
        private final PerlinSimplexNoise noise = new PerlinSimplexNoise(new Random(1234L), -5, 0);

        G20(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 0.75F, "minecraft:jungle", 100); }

        @Override public boolean isNatural() { return true; }

        @Override public double[] fogColor(double[] biomeFog, float brightness) { return PURPLISH.clone(); }

        @Override public boolean isFoggyAt(int x, int z) { return true; }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 16; i++) {
                for (int j = 0; j < 16; j++) {
                    // Float sums, as the snapshot computed the position.
                    double d = 64.0 + (noise.getValue(chunkX + i / 16.0F, chunkZ + j / 16.0F, false) + 1.0) * 20.0;
                    for (int k = 0; k < d; k++) w.set(i, k, j, i != 0 && k % 16 != 0 && j != 0 ? BLACK : LIME);
                }
            }
        }
    }

    static final class G23 extends SpecialDimension {
        private static final List<String> BLOCKS = com.malidev.infiniteportals.core.SnapshotData.RANDOM_BLOCKS;

        G23(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 0.0F, 0.0F, null, 100); }

        @Override public boolean isNatural() { return true; }

        @Override public float timeOfDay(long dayTime, float partialTick) { return dayTime(dayTime, 24000.0); }

        @Override public double[] fogColor(double[] biomeFog, float brightness) { return normalFog(biomeFog, brightness); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            Random random = Region.chunkRandom(chunkX, chunkZ);
            for (int i = 0; i < 16; i += 4) {
                for (int j = 0; j < 256; j += 4) {
                    for (int k = 0; k < 16; k += 4) {
                        int[] states = States.possible(BLOCKS.get(random.nextInt(BLOCKS.size())));
                        w.set(i, j, k, states[random.nextInt(states.length)]);
                    }
                }
            }
        }
    }

    static final class G24 extends SpecialDimension {
        private static final List<String> BLOCKS = com.malidev.infiniteportals.core.SnapshotData.STABLE_BLOCKS;
        private static final int SMOOTH = States.of("minecraft:smooth_quartz"), CHISELED = States.of("minecraft:chiseled_quartz_block");

        G24(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 0.0F, 0.5F, "minecraft:the_void", 100); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            Random random = Region.chunkRandom(chunkX, chunkZ);
            float f = random.nextFloat() / 10.0F;
            float g = random.nextFloat() / 10.0F;
            for (int i = 0; i < 16; i++) {
                for (int j = 0; j < 16; j++) {
                    int k = i - 8, l = j - 8;
                    float h = (float) Math.sqrt((float) (k * k + l * l));
                    if (h <= 9.0F && h >= 6.0F) w.set(i, 128, j, (int) h == 7 ? SMOOTH : CHISELED);
                }
            }
            int m = 10 + random.nextInt(75);
            for (int n = -m; n < m; n++) {
                int[] states = States.possible(BLOCKS.get(random.nextInt(BLOCKS.size())));
                int state = states[random.nextInt(states.length)];
                int o = 8 + (int) (5.0F * Mth.sin(f * n));
                int p = 8 + (int) (5.0F * Mth.sin(g * n));
                set(w, o, 128 + n, p, state);
                set(w, o, 128 - n, p, state);
            }
        }

        private static void set(ChunkWriter w, int x, int y, int z, int state) {
            if (y >= 0 && y < 256) w.set(x, y, z, state);
        }
    }

    static final class G25 extends SpecialDimension.Overworld {
        private static final float[] RED = rgb(1.0F, 0.0F, 0.0F), BLUE = rgb(0.0F, 0.0F, 1.0F);
        private static final int BEDROCK = States.of("minecraft:bedrock");

        G25(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, false, null); }

        @Override public float[] blockTint(int state, int x, int y, int z) { return x > 0 ? RED : x < 0 ? BLUE : NO_CHANGE; }

        @Override public float[] entityTint(int type, int x, int y, int z) { return blockTint(0, x, y, z); }

        @Override
        void extra(int chunkX, int chunkZ, Region region) {
            if (chunkX != 0) return;
            for (int k = 0; k < 16; k++) for (int l = 0; l < 256; l++) region.set(0, l, 16 * chunkZ + k, BEDROCK);
            if (chunkZ == 0) {
                int y = terrain().heights(0, 0)[0];
                region.set(0, y, 0, States.of("minecraft:iron_door", "facing", "east", "half", "lower"));
                region.set(0, y + 1, 0, States.of("minecraft:iron_door", "facing", "east", "half", "upper"));
            }
        }
    }

    static final class G26 extends SpecialDimension {
        private static final String[] INSTRUMENTS = {"harp", "basedrum", "snare", "hat", "bass", "flute", "bell", "guitar", "chime", "xylophone",
            "iron_xylophone", "cow_bell", "didgeridoo", "bit", "banjo", "pling"};
        private final PerlinSimplexNoise tone, instrument;

        G26(Special s, long seed, WorldType t, boolean st) {
            super(s, seed, t, st, 1.0F, 12000.0F, "minecraft:the_void", 0);
            Random random = new Random(seed);
            tone = new PerlinSimplexNoise(random, -4, 1);
            instrument = new PerlinSimplexNoise(random, -5, 2);
        }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 16; i++) {
                for (int j = 0; j < 16; j++) {
                    int k = (int) ((tone.getValue(chunkX * 16 + i, chunkZ * 16 + j, false) + 1.0) / 2.0 * 24.0);
                    int l = (int) ((instrument.getValue((chunkX * 16 + i) / 4.0F, (chunkZ * 16 + j) / 4.0F, false) + 1.0) / 2.0 * INSTRUMENTS.length);
                    w.set(i, 0, j, States.of("minecraft:note_block", "instrument", INSTRUMENTS[l], "note", Integer.toString(k)));
                }
            }
        }
    }

    static final class G27 extends SpecialDimension {
        private static final int WHITE = States.of("minecraft:white_concrete"), BLACK = States.of("minecraft:black_concrete");

        G27(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 0.0F, 0.0F, "minecraft:the_void", 100); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            pattern(w, chunkX, chunkZ, 0, 0);
            pattern(w, chunkX, chunkZ, 1, 0);
            pattern(w, chunkX, chunkZ, 0, 1);
            pattern(w, chunkX, chunkZ, 1, 1);
        }

        private static void pattern(ChunkWriter w, int chunkX, int chunkZ, int i, int j) {
            long l = (chunkX * 2L + i & 8388607L) << 31 | (chunkZ * 2L + j & 8388607L) << 8;
            for (int m = 0; m < 256; m++) {
                long n = l | m;
                for (int o = 0; o < 7; o++) {
                    for (int p = 0; p < 7; p++) {
                        boolean bl = (n & 1L) != 0L;
                        n >>= 1;
                        w.set(o + i * 8, m, p + j * 8, bl ? WHITE : BLACK);
                    }
                }
            }
        }
    }

    static final class G28 extends SpecialDimension {
        G28(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.5F, 0.0F, "minecraft:the_void", 0); }

        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            if (chunkX != 31415 || chunkZ != 92653) return;
            int x = chunkX * 16, z = chunkZ * 16;
            world.set(x, 99, z, States.of("minecraft:grass_block"));
            world.set(x, 100, z, States.of("minecraft:acacia_sign"));
            world.blockEntity(x, 100, z, sign(x, 100, z, "Ha! I lied!", "This isn't nothing!"));
        }
    }

    static final class G29 extends SpecialDimension {
        private static final int BLACK = States.of("minecraft:black_concrete"), YELLOW = States.of("minecraft:yellow_concrete"),
            SIGN = States.of("minecraft:oak_sign");

        G29(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 0.5F, "minecraft:the_void", 0); }

        @Override public boolean isNatural() { return true; }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) for (int k = 0; k < 16; k++) w.set(i, j, k, (i + j + k & 2) == 0 ? BLACK : YELLOW);
            if (chunkX == 0 && chunkZ == 0) {
                // The snapshot keyed both signs by one mutable position: a chunk it saved before the chunk was finished
                // kept only the upper sign. A finished chunk has both, as here.
                w.set(0, 17, 0, SIGN);
                w.blockEntity(0, 17, 0, sign(0, 17, 0, "IOU", "1x Custom Worlds"));
                w.set(0, 18, 0, SIGN);
                w.blockEntity(0, 18, 0, sign(0, 18, 0, "UNDER", "CONSTRUCTION"));
            }
        }
    }

    static final class G30 extends SpecialDimension.Overworld {
        private static final int SLIME = States.of("minecraft:slime_block");

        G30(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, false, null); }

        @Override
        void extra(int chunkX, int chunkZ, Region region) {
            for (int i = 0; i < 16; i++) {
                for (int j = 0; j < 16; j++) {
                    int k = chunkX * 16 + i, l = chunkZ * 16 + j;
                    int m = region.height(k, l, false);
                    for (int n = 0; n < 10; n++) region.set(k, m + n, l, SLIME);
                }
            }
        }
    }

    static final class G31 extends SpecialDimension {
        private static final int GRASS = States.of("minecraft:grass_block"), MOSSY = States.of("minecraft:mossy_cobblestone");

        G31(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 0.0F, 0.0F, "minecraft:the_void", 100); }

        @Override public boolean isNatural() { return true; }

        @Override public float timeOfDay(long dayTime, float partialTick) { return dayTime(dayTime, 24000.0); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            int i = chunkX * 16, j = chunkZ * 16;
            int l = chunkX >= 0 ? 0 : chunkZ >= 0 ? -1 : 1;
            for (int o = 0; o < 16; o++) {
                for (int p = 0; p < 16; p++) {
                    int q = Math.max(Math.abs(i + o - l), Math.abs(j + p));
                    if (q % 2 == 0) {
                        w.set(o, 50, p, MOSSY);
                        w.set(o, 51, p, MOSSY);
                        w.set(o, 52, p, MOSSY);
                    } else {
                        w.set(o, 50, p, GRASS);
                    }
                }
            }
        }
    }

    static final class G32 extends SpecialDimension {
        private static final int LANTERN = States.of("minecraft:sea_lantern");
        private static final java.util.BitSet N = new java.util.BitSet(), S = new java.util.BitSet(), W = new java.util.BitSet(),
            E = new java.util.BitSet(), U = new java.util.BitSet(), D = new java.util.BitSet(), CHAMBER = new java.util.BitSet();

        static {
            for (int i = 6; i < 10; i++) {
                for (int j = 6; j < 10; j++) {
                    for (int k = 0; k <= 8; k++) {
                        N.set(index(i, j, k));
                        S.set(index(i, j, 15 - k));
                        W.set(index(k, j, i));
                        E.set(index(15 - k, j, i));
                        U.set(index(i, 15 - k, j));
                        D.set(index(i, k, j));
                    }
                }
            }
            for (int l = 5; l < 11; l++) for (int m = 5; m < 11; m++) for (int n = 5; n < 11; n++) CHAMBER.set(index(l, m, n));
        }

        private static int index(int x, int y, int z) {
            return x << 8 | y << 4 | z;
        }

        G32(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 0.0F, 12000.0F, "minecraft:the_end", 100); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 16; i++) {
                Random random = new Random();
                int j = 2 * chunkX, k = 2 * i, l = 2 * chunkZ;
                java.util.BitSet open = new java.util.BitSet();
                side(random, j + 1, k, l, open, E);
                side(random, j - 1, k, l, open, W);
                side(random, j, k, l + 1, open, S);
                side(random, j, k, l - 1, open, N);
                side(random, j, k + 1, l, open, U);
                side(random, j, k - 1, l, open, D);
                if (open.get(index(8, 8, 8))) open.or(CHAMBER);
                for (int m = 0; m < 16; m++) {
                    for (int n = 0; n < 16; n++) {
                        for (int o = 0; o < 16; o++) if (!open.get(index(m, n, o))) w.set(m, 16 * i + n, o, LANTERN);
                    }
                }
            }
        }

        private static void side(Random random, int i, int j, int k, java.util.BitSet open, java.util.BitSet tunnel) {
            if (j < 0) return;
            random.setSeed(i * 341873128712L + k * 132897987541L);
            random.setSeed(random.nextInt() * 341873128712L + j * 132897987541L);
            if (random.nextBoolean()) open.or(tunnel);
        }
    }

    static final class G33 extends SpecialDimension.Overworld {
        G33(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, false, "minecraft:busy"); }
    }

    static final class G35 extends SpecialDimension.Overworld {
        private static final int BRICKS = States.of("minecraft:bricks");

        G35(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, false, null); }

        @Override
        void extra(int i, int j, Region region) {
            boolean bl = Math.floorMod(i, 4) == 2;
            boolean bl2 = Math.floorMod(j, 4) == 2;
            for (int k = 0; k < 16; k++) {
                for (int l = 0; l < 16; l++) if (l != 0 || k != 0 || !bl || !bl2) region.set(16 * i + l, 255, 16 * j + k, BRICKS);
            }
            if (i % 4 == 0) {
                for (int m = 0; m < 16; m++) for (int n = 0; n < 256; n++) region.set(16 * i, n, 16 * j + m, BRICKS);
                if (bl2) door(region, 16 * i, 16 * j, i, j, "east", "west");
            }
            if (j % 4 == 0) {
                for (int o = 0; o < 16; o++) for (int p = 0; p < 256; p++) region.set(16 * i + o, p, 16 * j, BRICKS);
                if (bl) door(region, 16 * i, 16 * j, i, j, "south", "north");
            }
        }

        /** An oak door at the surface the chunk had before decoration, with a wall torch on each side above it. */
        private void door(Region region, int x, int z, int chunkX, int chunkZ, String facing, String back) {
            int y = terrain().heights(chunkX, chunkZ)[0];
            region.set(x, y, z, States.of("minecraft:oak_door", "facing", facing, "half", "lower"));
            region.set(x, y + 1, z, States.of("minecraft:oak_door", "facing", facing, "half", "upper"));
            boolean east = facing.equals("east");
            region.set(x + (east ? 1 : 0), y + 2, z + (east ? 0 : 1), States.of("minecraft:wall_torch", "facing", facing));
            region.set(x - (east ? 1 : 0), y + 2, z - (east ? 0 : 1), States.of("minecraft:wall_torch", "facing", back));
        }
    }

    static final class G36 extends SpecialDimension {
        G36(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 0.0F, 0.0F, "minecraft:plains", 100); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            if (chunkX != 0 || chunkZ != 0) return;
            w.set(0, 0, 0, States.of("minecraft:diamond_block"));
            for (int i = 1; i <= 4; i++) {
                w.set(0, i, 0, States.of("minecraft:lime_stained_glass"));
                w.set(i, 0, 0, States.of("minecraft:red_stained_glass"));
                w.set(0, 0, i, States.of("minecraft:blue_stained_glass"));
            }
        }
    }

    static final class G37 extends SpecialDimension.Overworld {
        private static final int OBSIDIAN = States.of("minecraft:obsidian");

        G37(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, false, null); }

        @Override
        void extra(int i, int j, Region region) {
            Random random = Region.chunkRandom(i, j);
            if (random.nextInt(10) != 0) return;
            int k = 1 + random.nextInt(10);
            int l = k * k + 1;
            int m = k + 3;
            int n = m * m + 1;
            for (int o = -m; o <= m; o++) {
                for (int p = -m; p <= m; p++) {
                    int q = o * o + p * p;
                    if (q <= l) {
                        for (int r = 0; r < 256; r++) region.set(16 * i + o, r, 16 * j + p, OBSIDIAN);
                    } else if (q <= n) {
                        for (int r = 0; r < 256; r++) region.set(16 * i + o, r, 16 * j + p, States.AIR);
                    }
                }
            }
        }
    }

    static final class G38 extends SpecialDimension.Overworld {
        G38(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, false, null); }

        @Override
        void extra(int i, int j, Region region) {
            Random random = Region.chunkRandom(i, j);
            int k = i * i + j * j;
            int l = Math.min(com.malidev.infiniteportals.core.noise.Maths.floor(Math.sqrt(k) / 3.0 + 1.0), 16);
            int m = random.nextInt(Math.min(k / 2 + 1, 32768));
            for (int n = 0; n < m; n++) {
                int o = 16 * i + random.nextInt(16);
                int p = 16 * j + random.nextInt(16);
                int q = region.height(o, p, false);
                int r = random.nextInt(q + 5);
                int x2 = o + random.nextInt(l), y2 = r + random.nextInt(l), z2 = p + random.nextInt(l);
                int state = region.get(o, r, p);
                region.set(o, r, p, region.get(x2, y2, z2));
                region.set(x2, y2, z2, state);
            }
        }
    }

    static final class G39 extends SpecialDimension.Overworld {
        private static final int ZONE = States.of("minecraft:zone");
        private final PerlinSimplexNoise noise;

        G39(Special s, long seed, WorldType t, boolean st) {
            super(s, seed, t, st, false, null);
            noise = new PerlinSimplexNoise(new Random(seed), -4, 1);
        }

        @Override
        void extra(int i, int j, Region region) {
            for (int k = 0; k < 16; k++) {
                for (int l = 0; l < 16; l++) {
                    int m = 16 * i + k, n = 16 * j + l;
                    int o = region.height(m, n, true);
                    int p = (int) (noise.getValue(m / 16.0F, n / 16.0F, false) * o / 3.0) - 1;
                    for (int q = -p; q < p; q++) if (region.isAir(m, o + q, n)) region.set(m, o + q, n, ZONE);
                }
            }
        }
    }

    static final class G06 extends SpecialDimension {
        private static final int FEATURES = 152;
        private static final int[][] MATERIALS = new int[FEATURES][];
        private static final int[] METRICS = new int[FEATURES];
        private static final float[] MIN = new float[FEATURES], MAX = new float[FEATURES];
        private static final int DEFAULT;

        static {
            // The shapes biome built its feature list once, from a random of its own.
            Random random = new Random(12461L);
            int n = 0;
            for (int[] kind : COLORED) {
                for (int state : kind) {
                    MIN[n] = 1.0F + random.nextFloat() * 5.0F;
                    MAX[n] = Math.min(MIN[n] + random.nextFloat() * 10.0F, 15.0F);
                    METRICS[n] = random.nextInt(3);
                    MATERIALS[n++] = new int[] {state};
                }
            }
            for (int[] kind : COLORED) {
                for (int metric = 0; metric < 3; metric++) {
                    MIN[n] = 1.0F + random.nextFloat() * 5.0F;
                    MAX[n] = Math.min(MIN[n] + random.nextFloat() * 10.0F, 15.0F);
                    METRICS[n] = metric;
                    MATERIALS[n++] = kind;
                }
            }
            DEFAULT = random.nextInt(FEATURES);
        }

        G06(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 0.0F, "minecraft:shapes", 0); }

        @Override public float timeOfDay(long dayTime, float partialTick) { return dayTime(dayTime, 3000.0); }

        /** The biome's only feature: one shape at a chance range position, picked by a random selector. */
        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            Random random = Region.featureRandom(Region.decorationSeed(seed, chunkX * 16, chunkZ * 16), 0, 3);
            if (!(random.nextFloat() < 1.0F)) return;
            int x = random.nextInt(16) + chunkX * 16;
            int z = random.nextInt(16) + chunkZ * 16;
            int y = random.nextInt(128 - 16) + 16;
            int chosen = DEFAULT;
            for (int i = 0; i < FEATURES; i++) {
                if (random.nextFloat() < 1.0F / FEATURES) {
                    chosen = i;
                    break;
                }
            }
            Shapes.place(new Region(world), random, x, y, z, METRICS[chosen], MIN[chosen], MAX[chosen], MATERIALS[chosen]);
        }
    }

    /** G07 and the last page: one character of a text per quarter chunk, the lines going south. */
    static final class Letters extends SpecialDimension {
        private static final int[] EAST = {1, 0, 0}, SOUTH = {0, 0, 1};
        private final String[] lines;
        private final int material;

        Letters(Special s, long seed, WorldType t, boolean st, String[] lines, String block) {
            super(s, seed, t, st, 1.0F, 12000.0F, "minecraft:the_void", 0);
            this.lines = lines;
            material = States.of(block);
        }

        /** The snapshot's credits.txt, which the platform puts on the class path from the snapshot jar. */
        static String[] credits() {
            java.io.InputStream in = Core.snapshotFile("credits.txt");
            if (in == null) return new String[0];
            java.util.List<String> lines = new java.util.ArrayList<String>();
            try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null; ) lines.add(line);
            } catch (java.io.IOException e) {
                return new String[0];
            }
            return lines.toArray(new String[0]);
        }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            int i = chunkX * 2, j = chunkZ * 2;
            letter(w, j, i, 0, 0);
            letter(w, j, i, 1, 0);
            letter(w, j, i, 0, 1);
            letter(w, j, i, 1, 1);
        }

        private void letter(final ChunkWriter w, int i, int j, int k, int l) {
            int m = j + k, n = i + l;
            if (n < 0 || n >= lines.length || m < 0 || m >= lines[n].length()) return;
            Glyphs.place(lines[n].charAt(m), 8 * k, 20, 8 * l, EAST, SOUTH, new Glyphs.Pixel() {
                public void set(int x, int y, int z) { w.set(x & 15, y, z & 15, material); }
            });
        }
    }

    static final class G34 extends SpecialDimension {
        private static final String TEXT = " We apologise for the inconvenience.";
        private static final int[] EAST = {1, 0, 0}, DOWN = {0, -1, 0};
        private static final int FIRE = States.of("minecraft:fire", "east", "true", "north", "true", "south", "true", "up", "true", "west", "true");

        G34(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 0.0F, "minecraft:the_void", 0); }

        @Override
        public void fill(int chunkX, int chunkZ, final ChunkWriter w) {
            if (chunkZ != 0 || chunkX < 0 || chunkX >= TEXT.length()) return;
            Glyphs.place(TEXT.charAt(chunkX), 0, 0, 0, EAST, DOWN, new Glyphs.Pixel() {
                public void set(int x, int y, int z) {
                    for (int dy = 0; dy < 2; dy++) {
                        for (int dz = 0; dz < 2; dz++) for (int dx = 0; dx < 2; dx++) w.set(2 * x + dx & 15, 2 * y + 100 + dy, 2 * z + dz & 15, FIRE);
                    }
                }
            });
        }
    }

    static final class G40 extends SpecialDimension.Overworld {
        private static final int[] AIR = {States.AIR};

        G40(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, false, null); }

        @Override
        void extra(int i, int j, Region region) {
            Random random = Region.chunkRandom(i, j);
            int k = random.nextInt(4);
            for (int l = 0; l < k; l++) {
                int m = 16 * i + random.nextInt(16);
                int n = 16 * j + random.nextInt(16);
                int o = region.height(m, n, true);
                double d = o * (1.0 + random.nextGaussian() / 2.0);
                int p = (int) d;
                if (d > p) p++;
                int metric = random.nextInt(3);
                float f = 2.0F + random.nextFloat() * 5.0F;
                float g = Math.min(f + random.nextFloat() * 10.0F, 15.0F);
                Shapes.place(region, random, m, p, n, metric, f, g, AIR);
            }
        }
    }

    /**
     * Places a template unturned at a position, as the snapshot's generators did during decoration. With structures off
     * the snapshot never loaded the template, which it did while looking for structure starts, and crashed here; core
     * places it in any case.
     */
    static void template(Region region, String name, int x, int y, int z) {
        Template.get(name).place(region, x, y, z, new Template.Placement());
    }

    static final class G03 extends SpecialDimension {
        private static final int[] Y = {50, 100, 150};

        G03(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.5F, 0.0F, "minecraft:between", 0); }

        /**
         * The between biome's ship structure: three end ships above each other in every chunk with even coordinates,
         * their chests with fleet orders. Only with structures on, as in the snapshot.
         */
        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            Template ship = Template.get("end_city/ship");
            if (!structures || ship.size[0] == 0) return;
            Region region = new Region(world);
            Random random = Region.featureRandom(Region.decorationSeed(seed, chunkX * 16, chunkZ * 16), 0, 3);
            int x0 = chunkX * 16, z0 = chunkZ * 16;
            Template.Placement settings = new Template.Placement();
            settings.ship = true;
            settings.box = new int[] {x0, 1, z0, x0 + 15, 512, z0 + 15};
            // Starts whose ships reach this chunk; ships of different starts never share a chunk's chests, so their order does not matter.
            for (int sx = chunkX - 8 & ~1; sx <= chunkX; sx += 2) {
                for (int sz = chunkZ - 8 & ~1; sz <= chunkZ; sz += 2) {
                    int px = sx * 16 + 9, pz = sz * 16 + 9;
                    if (px > x0 + 15 || pz > z0 + 15 || px + ship.size[0] - 1 < x0 || pz + ship.size[2] - 1 < z0) continue;
                    for (int y : Y) {
                        ship.place(region, px, y, pz, settings);
                        for (Object[] marker : ship.markers(px, y, pz, settings)) {
                            int[] p = (int[]) marker[0];
                            if (!((String) marker[1]).startsWith("Chest") || p[1] - 1 < settings.box[1]) continue;
                            String below = com.malidev.infiniteportals.core.gen.BlockStates.name(region.get(p[0], p[1] - 1, p[2]));
                            if (!States.block(below).equals("minecraft:chest")) continue;
                            long lootSeed = random.nextLong();
                            region.blockEntity(p[0], p[1] - 1, p[2], "{LootTable:\"minecraft:chests/fleet_orders\"" + (lootSeed != 0L ? ",LootTableSeed:" + lootSeed + "L" : "")
                                + ",id:\"minecraft:chest\",x:" + p[0] + ",y:" + (p[1] - 1) + ",z:" + p[2] + "}");
                        }
                    }
                }
            }
        }
    }

    static final class G13 extends SpecialDimension {
        private static final int BEDROCK = States.of("minecraft:bedrock");

        G13(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 12000.0F, "minecraft:the_void", 0); }

        @Override public boolean requirePortalGen() { return true; }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 16; i++) for (int j = 0; j < 256; j++) for (int k = 0; k < 16; k++) w.set(i, j, k, BEDROCK);
        }

        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            template(new Region(world), "llama", 16 * chunkX + 8, 64, 16 * chunkZ + 8);
        }
    }

    static final class G15 extends SpecialDimension {
        G15(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 12000.0F, "minecraft:the_void", 0); }

        @Override public boolean isNatural() { return true; }

        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            if (chunkX == -1 && chunkZ == -1) template(new Region(world), "desire", -6, 64, -26);
        }
    }

    static final class G16 extends SpecialDimension {
        G16(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 0.0F, "minecraft:the_void", 0); }

        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            Region region = new Region(world);
            for (int k = 0; k < 16; k++) template(region, "library", 16 * chunkX, k * 16, 16 * chunkZ);
        }
    }

    static final class G17 extends SpecialDimension {
        private static final int COBBLESTONE = States.of("minecraft:cobblestone");

        G17(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 0.0F, 0.0F, null, 0); }

        @Override public boolean isNatural() { return true; }

        @Override public float timeOfDay(long dayTime, float partialTick) { return dayTime(dayTime, 24000.0); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) for (int k = 0; k < 64; k++) w.set(i, k, j, COBBLESTONE);
        }

        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            Region region = new Region(world);
            for (int k = 0; k < 16; k++) {
                int l = 16 * chunkX + k;
                if (Math.floorMod(l, 10) != 0) continue;
                for (int m = 0; m < 16; m++) {
                    int n = 16 * chunkZ + m;
                    if (Math.floorMod(n, 10) == 0) template(region, "9x9", l, 64, n);
                }
            }
        }
    }

    static final class G18 extends SpecialDimension {
        G18(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 0.0F, "minecraft:plains", 0); }

        @Override public boolean isNatural() { return true; }

        @Override public boolean mayRespawn() { return true; }

        @Override public float timeOfDay(long dayTime, float partialTick) { return dayTime(dayTime, 12000.0); }

        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            if (chunkX % 32 == 0 && chunkZ % 32 == 0) template(new Region(world), "content", 16 * chunkX + 8, 64, 16 * chunkZ + 8);
        }
    }

    static final class G19 extends SpecialDimension {
        G19(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 0.0F, "minecraft:the_void", 0); }

        @Override
        public void decorate(int i, int j, WorldWriter world) {
            Region region = new Region(world);
            int y = 0;
            for (int l = 0; l < 32; l++, y += 4) template(region, "b_legs", 16 * i + 5, y, 16 * j + 5);
            template(region, "b_center", 16 * i + 5, y, 16 * j + 5);
            if (Region.chunkRandom(2 * i, 2 * j - 1).nextBoolean()) side(region, 16 * i + 10, 16 * j + 4, 2);
            if (Region.chunkRandom(2 * i, 2 * j + 1).nextBoolean()) side(region, 16 * i + 5, 16 * j + 11, 0);
            if (Region.chunkRandom(2 * i - 1, 2 * j).nextBoolean()) side(region, 16 * i + 4, 16 * j + 5, 1);
            if (Region.chunkRandom(2 * i + 1, 2 * j).nextBoolean()) side(region, 16 * i + 11, 16 * j + 10, 3);
        }

        private static void side(Region region, int x, int z, int rotation) {
            Template.Placement settings = new Template.Placement();
            settings.rotation = rotation;
            Template.get("b_side").place(region, x, 128, z, settings);
        }
    }

    static final class G21 extends SpecialDimension {
        private static final int BLACK = States.of("minecraft:black_concrete");

        G21(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 0.5F, "minecraft:the_void", 0); }

        @Override public double[] fogColor(double[] biomeFog, float brightness) { return new double[3]; }

        @Override public boolean isFoggyAt(int x, int z) { return true; }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) for (int k = 0; k < 16; k++) w.set(i, k, j, BLACK);
        }

        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            if (chunkX == 0 && chunkZ == 0) template(new Region(world), "command.com", 0, 15, 0);
        }
    }

    static final class G22 extends SpecialDimension {
        private static final int DIRT = States.of("minecraft:dirt");

        G22(Special s, long seed, WorldType t, boolean st) { super(s, seed, t, st, 1.0F, 0.0F, "minecraft:the_void", 0); }

        @Override public boolean isNatural() { return true; }

        @Override public float timeOfDay(long dayTime, float partialTick) { return dayTime(dayTime, 24000.0); }

        @Override
        public void fill(int chunkX, int chunkZ, ChunkWriter w) {
            for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) for (int k = 0; k < 64; k++) w.set(i, k, j, DIRT);
        }

        @Override
        public void decorate(int chunkX, int chunkZ, WorldWriter world) {
            if (chunkX == 0 && chunkZ == 0) template(new Region(world), "house_of_bob", 0, 60, 0);
        }
    }

    /** The last page's text, locked with the text hashed last before the dimension was made. */
    static final class LastPage {
        private static final String DATA = "SLkhjD0Zlz1F3hagU9cEZDGItODoaZk5m5tyJy3QxmqtSIieDm+3JtXj78DQ68HyB7+NPcKHbP4YVMJ1czSoEh5zLI+FWE2GD/N7VYr04gdotazHhI/aVDQGokNMO2lSXL/M5tItXi8K8qr0AW+ViY0gxKRr/kltgJXM+fp+YrmkDNdThA7N8QT9v9xjP3dALhUKHun2ptz8lppU7zo7tJnkoQRwEgOyfbELeMXA29ET61r3v21GrfwiKZMb7B08bYtKkMZMYAm/Vj8+cKhg3UA5I1no2Hlqmpnot2eSOGGuN8ucFrxoCGKIv+ImcsUeQok7o2vOcyhQTcOawpKwqxN7iEaJCz8eXElR7fJ6mZQmjJwyh/mDPdTaixAOm0+gWQxU3Crrk/l1QCYSn8ZJAilGq0sGe0y+NdcZ8pjtQ+T3kTuTIzlsZCh0loACbbUDE1eIO+zxSthq/YYTojWZxNwCNB8/EeDDjAUJdbjkg2PKgmAVHSYjWuBZMGwKzIsCtobrd36SjTmJyyuACmF6fpFncVplLAkFZljolPgqQS4=";
        private static final byte[] IV = {-114, 123, -36, 36, 6, 2, 31, 116, -76, -125, -62, -61, -41, -121, 82, -106};

        private LastPage() {}

        static String[] message() {
            try {
                javax.crypto.SecretKeyFactory factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                javax.crypto.spec.PBEKeySpec spec = new javax.crypto.spec.PBEKeySpec(com.malidev.infiniteportals.core.DimHash.lastText().toCharArray(),
                    "pinch_of_salt".getBytes(java.nio.charset.StandardCharsets.UTF_8), 65536, 128);
                javax.crypto.spec.SecretKeySpec key = new javax.crypto.spec.SecretKeySpec(factory.generateSecret(spec).getEncoded(), "AES");
                javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/CBC/PKCS5Padding");
                cipher.init(javax.crypto.Cipher.DECRYPT_MODE, key, new javax.crypto.spec.IvParameterSpec(IV));
                byte[] bs = cipher.doFinal(java.util.Base64.getDecoder().decode(DATA));
                return java.nio.charset.StandardCharsets.UTF_8.decode(java.nio.ByteBuffer.wrap(bs)).toString().split("\n");
            } catch (Exception e) {
                return new String[] {"Uh uh uh! You didn't say the magic word!"};
            }
        }
    }
}
