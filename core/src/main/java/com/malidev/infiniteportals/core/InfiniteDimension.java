package com.malidev.infiniteportals.core;

import com.malidev.infiniteportals.core.gen.ChunkWriter;
import com.malidev.infiniteportals.core.gen.WorldWriter;
import com.malidev.infiniteportals.core.noise.Maths;
import java.util.Collection;

/**
 * Everything a platform asks of one dimension of the snapshot, hand-made or generated. A platform never needs to know
 * which kind it has: every value comes through these methods. Methods a dimension does not override give the
 * snapshot's base Dimension behaviour.
 *
 * <p>Create one with {@link #of(int, long, WorldType, boolean)} on the server and with {@link #of(int)} on a client,
 * which only asks for the client look. On the server, a chunk is made in two steps: {@link #fill} when the chunk
 * gets its terrain, then, once its neighbours within 8 chunks have their terrain too, the platform's own vanilla
 * biome decoration if {@link #vanillaDecoration()} says so, then {@link #decorate}.
 *
 * <p>Block states are numbers of {@link com.malidev.infiniteportals.core.gen.BlockStates}, written as the snapshot
 * names them. "Snapshot state number" and "snapshot entity type number" mean the snapshot's own registry numbers,
 * see {@link SnapshotData#blockStateId} and {@link SnapshotData#entityTypeId}. Faces count down, up, north, south,
 * west, east, like the snapshot's Direction.
 */
public abstract class InfiniteDimension {
    /** The world types the overworld generator of the snapshot knows. A platform maps its own world type onto one. */
    public enum WorldType { NORMAL, LARGE_BIOMES, AMPLIFIED }

    /** The snapshot's Dimension.NO_CHANGE: a tint that leaves a colour as it is. Never change the returned arrays. */
    protected static final float[] NO_CHANGE = {1.0F, 1.0F, 1.0F};
    private static final float[] DEFAULT_SHADE = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F};

    /** The dimension with this number for a client: right for the client look only, its world generation is seed 0. */
    public static InfiniteDimension of(int id) {
        return of(id, 0L, WorldType.NORMAL, true);
    }

    /**
     * The dimension with this number in a world with this seed and type. {@code structures} is the world's "generate
     * structures" setting, which the snapshot also checked for the structures a hand-made dimension makes.
     */
    public static InfiniteDimension of(int id, long worldSeed, WorldType type, boolean structures) {
        Special special = Special.byId(id);
        if (special != null) return com.malidev.infiniteportals.core.special.Specials.create(special, worldSeed, type, structures);
        return GeneratedDimension.of(id, worldSeed, type == WorldType.AMPLIFIED);
    }

    /** The dimension's number, the hash of the book that leads there. */
    public abstract int id();

    /** How the biome grid turns into a biome per block. */
    public abstract Special.Zoomer zoomer();

    /** Whether the dimension has sky light. */
    public boolean hasSkyLight() {
        return true;
    }

    /** Whether the dimension has a ceiling, like the nether. */
    public boolean hasCeiling() {
        return false;
    }

    /** Whether water evaporates, like in the nether. */
    public boolean isUltraWarm() {
        return false;
    }

    /** Whether beds work and compasses point somewhere, the snapshot's isNaturalDimension. */
    public abstract boolean isNatural();

    /** Whether a player who dies there comes back there instead of the overworld. */
    public abstract boolean mayRespawn();

    /** Whether a portal search there generates chunks up to their decoration, the snapshot's requirePortalGen. */
    public boolean requirePortalGen() {
        return false;
    }

    /** The ambient light the brightness ramp starts from. */
    public abstract float ambientLight();

    private volatile float[] brightness;

    /** Brightness per light level 0 to 15. Mobs ask for it all the time, so it is worked out once; never change it. */
    public float[] brightness() {
        float[] ramp = brightness;
        if (ramp != null) return ramp;
        ramp = new float[16];
        for (int i = 0; i <= 15; i++) {
            float level = i / 15.0F;
            ramp[i] = Maths.lerp(ambientLight(), level / (4.0F - 3.0F * level), 1.0F);
        }
        return brightness = ramp;
    }

    /** Where the sun is at a day time and partial tick, the snapshot's getTimeOfDay; some answers lie outside 0 to 1. */
    public abstract float timeOfDay(long dayTime, float partialTick);

    /**
     * The overworld day time, on the same day, at which the overworld's sun stands where this dimension's sun stands at
     * {@code dayTime}. Games from 1.21.11 drive the sun and everything that follows it from the day time. Every sun of
     * the snapshot follows the overworld's curve, (2d + 0.5 - cos(pi d) / 2) / 3 for the part d of a day since noon,
     * so this inverts it.
     */
    public long overworldDayTime(long dayTime) {
        float sun = timeOfDay(dayTime, 0.0F);
        double low = 0.0, high = 1.0;
        for (int i = 0; i < 32; i++) {
            double mid = (low + high) / 2.0;
            if ((mid * 2.0 + 0.5 - Math.cos(mid * Math.PI) / 2.0) / 3.0 < sun) low = mid; else high = mid;
        }
        return Math.floorDiv(dayTime, 24000L) * 24000L + Math.round((low + 0.25) * 24000.0) % 24000L;
    }

    /** The fog colour from the biome's fog colour and a brightness from 0 to 1, as a new array. */
    public abstract double[] fogColor(double[] biomeFog, float brightness);

    /** Whether the fog is thick at a column, like in the nether. */
    public abstract boolean isFoggyAt(int x, int z);

    /** Whether the sky is drawn like the end's. */
    public boolean isEndSky() {
        return false;
    }

    /** Size of the sun. */
    public float sunSize() {
        return 30.0F;
    }

    /** Size of the moon. */
    public float moonSize() {
        return 20.0F;
    }

    /** Colour the sun is multiplied by. */
    public float[] sunTint() {
        return NO_CHANGE;
    }

    /** Colour the moon is multiplied by. */
    public float[] moonTint() {
        return NO_CHANGE;
    }

    /** Height of the clouds. */
    public float cloudHeight() {
        return 128.0F;
    }

    /**
     * Changes one lightmap colour in place, before the platform clamps it to 0 to 1 and scales it to 255. {@code rgb}
     * is the colour the snapshot built for this block light and sky light.
     */
    public void modifyLightmap(int blockLight, int skyLight, float[] rgb) {
    }

    /**
     * The snapshot's whole lightmap for this dimension, as its client built it: RGBA bytes, block light along x and sky
     * light along y, this dimension's brightness curve and change included. For games whose own lightmap no longer
     * follows the snapshot's (Minecraft 26.1 on). The inputs are the game's for the moment: sky light factor and
     * colour, block light factor with its flicker, night vision, boss fog darkening, the darkness effect (newer than
     * the snapshot, taken off as the game does) and the brightness option.
     */
    public byte[] lightmap(float skyFactor, float[] skyColor, float blockFactor, float nightVision, float darken, float darkness, float gamma) {
        return lightmap(brightness(), skyFactor, skyColor, blockFactor, nightVision, darken, darkness, gamma, this);
    }

    static byte[] lightmap(float[] brightness, float skyFactor, float[] skyColor, float blockFactor, float nightVision, float darken,
                           float darkness, float gamma, InfiniteDimension change) {
        byte[] pixels = new byte[16 * 16 * 4];
        float[] rgb = new float[3];
        for (int sky = 0; sky < 16; sky++) {
            for (int block = 0; block < 16; block++) {
                float s = brightness[sky] * skyFactor, b = brightness[block] * blockFactor;
                rgb[0] = b;
                rgb[1] = b * ((b * 0.6F + 0.4F) * 0.6F + 0.4F);
                rgb[2] = b * (b * b * 0.6F + 0.4F);
                for (int i = 0; i < 3; i++) {
                    rgb[i] = Maths.lerp(0.04F, rgb[i] + skyColor[i] * s, 0.75F);
                    rgb[i] = clamp(Maths.lerp(darken, rgb[i], rgb[i] * (i == 0 ? 0.7F : 0.6F)));
                }
                float max = Math.max(rgb[0], Math.max(rgb[1], rgb[2]));
                for (int i = 0; i < 3; i++) {
                    if (nightVision > 0.0F && max < 1.0F) rgb[i] = Maths.lerp(nightVision, rgb[i], rgb[i] / max);
                    rgb[i] = clamp(rgb[i] - darkness);
                }
                for (int i = 0; i < 3; i++) rgb[i] = Maths.lerp(0.04F, Maths.lerp(gamma, rgb[i], notGamma(rgb[i])), 0.75F);
                if (change != null) change.modifyLightmap(block, sky, rgb);
                int at = (sky * 16 + block) * 4;
                for (int i = 0; i < 3; i++) pixels[at + i] = (byte) (int) (clamp(rgb[i]) * 255.0F);
                pixels[at + 3] = (byte) 255;
            }
        }
        return pixels;
    }

    private static float notGamma(float v) {
        float inverted = 1.0F - v;
        return 1.0F - inverted * inverted * inverted * inverted;
    }

    private static float clamp(float v) {
        return v < 0.0F ? 0.0F : v > 1.0F ? 1.0F : v;
    }

    /** Shade of a block face; faces the renderer does not shade keep 1. */
    public float blockShade(int face, boolean shaded) {
        return shaded ? DEFAULT_SHADE[face] : 1.0F;
    }

    /** Colour a block is multiplied by, from its snapshot state number and position. */
    public float[] blockTint(int state, int x, int y, int z) {
        return NO_CHANGE;
    }

    /** Colour a living entity is multiplied by, from its snapshot entity type number and its block position. */
    public float[] entityTint(int type, int x, int y, int z) {
        return NO_CHANGE;
    }

    /** Writes the terrain of a chunk: what the snapshot made before decoration, carvers included. */
    public abstract void fill(int chunkX, int chunkZ, ChunkWriter writer);

    /**
     * The snapshot's decoration of a chunk, which may reach into neighbouring chunks. The platform calls it once per
     * chunk, after the chunks around it have their terrain and after its own vanilla decoration if any.
     */
    public void decorate(int chunkX, int chunkZ, WorldWriter world) {
    }

    /**
     * Whether the snapshot also ran the biomes' vanilla features and structures for this dimension. Core does not
     * port those; when this is true the platform runs its own before {@link #decorate}.
     */
    public boolean vanillaDecoration() {
        return false;
    }

    /**
     * Whether the dimension uses the world's own overworld generator. Core generates it for the three world types it
     * knows; in a world of any other type (flat, debug, ...) the platform uses its own generator instead of
     * {@link #fill}, {@link #noiseBiome}, {@link #biome} and {@link #baseHeight}.
     */
    public boolean usesWorldGenerator() {
        return false;
    }

    /** The biome of the biome grid at quarter coordinates (block coordinates divided by 4). */
    public abstract GeneratedDimension.BiomeRef noiseBiome(int quartX, int quartY, int quartZ);

    /** Every biome {@link #noiseBiome} can answer, for a platform that has to know them up front. */
    public abstract Collection<GeneratedDimension.BiomeRef> possibleBiomes();

    /** The biome at a block, through {@link #zoomer()}. */
    public abstract GeneratedDimension.BiomeRef biome(int x, int y, int z);

    /**
     * The snapshot's getBaseHeight: the first free height of a column before decoration, counting blocks that are
     * not air, or with {@code oceanFloor} only blocks that block motion.
     */
    public abstract int baseHeight(int x, int z, boolean oceanFloor);

    /** The generator's sea level. */
    public int seaLevel() {
        return 63;
    }

    /** The generator's generation depth. */
    public int genDepth() {
        return 256;
    }
}
