package com.malidev.infiniteportals.client;

import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
//? if <1.21.11 && >=1.16 {
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
//?}

/**
 * Sky, fog and clouds of every dimension of the snapshot. All of them share this one object, so it reads the dimension
 * the player is in; the sunrise colors stay the overworld's, as they were in the snapshot.
 */
//? if >=1.21.11 || <1.16 {
/*// From 1.21.11 dimensions have no effects object, and before 1.16 the dimension itself has the sky, fog and clouds
// (see SnapshotDimension); the mixins read the dimension from here.
public class GeneratedEffects {
*///?} else {
public class GeneratedEffects extends DimensionSpecialEffects.OverworldEffects {
//?}
    private static volatile Memo memo = new Memo(null, null);

    /** The snapshot dimension the player is in, or null. Chunk meshing asks for every quad, so the last answer is kept. */
    public static InfiniteDimension current() {
        return memo().dimension;
    }

    /** Whether the player's dimension changes the lightmap, which costs a read back from the graphics card. */
    public static boolean changesLightmap() {
        return memo().lightmap;
    }

    private static Memo memo() {
        ClientLevel level = Minecraft.getInstance().level;
        Memo last = memo;
        if (last.level != level) memo = last = new Memo(level, level == null ? null : GeneratedLevels.spec(level));
        return last;
    }

    private static final class Memo {
        final ClientLevel level;
        final InfiniteDimension dimension;
        final boolean lightmap;

        Memo(ClientLevel level, InfiniteDimension dimension) {
            this.level = level;
            this.dimension = dimension;
            lightmap = dimension != null && changesLightmap(dimension);
        }

        /** Tries every cell with a grey that inverting, scaling and adding all move. */
        private static boolean changesLightmap(InfiniteDimension dimension) {
            for (int sky = 0; sky < 16; sky++) {
                for (int block = 0; block < 16; block++) {
                    float[] rgb = {0.25F, 0.25F, 0.25F};
                    dimension.modifyLightmap(block, sky, rgb);
                    if (rgb[0] != 0.25F || rgb[1] != 0.25F || rgb[2] != 0.25F) return true;
                }
            }
            return false;
        }
    }

    //? if <1.21.6 && >=1.16 {
    /** The snapshot drew clouds only in natural dimensions. From 1.21.6 the dimension type has the height: see LevelRendererMixin. */
    @Override
    public float getCloudHeight() {
        InfiniteDimension dimension = current();
        if (dimension == null) return super.getCloudHeight();
        return dimension.isNatural() ? dimension.cloudHeight() : Float.NaN;
    }
    //?}

    //? if <1.21.11 && >=1.16 {
    /** The snapshot drew the end's sky, or the normal sky in a natural dimension, or none: the fog color shows through. */
    @Override
    public DimensionSpecialEffects.SkyType skyType() {
        InfiniteDimension dimension = current();
        if (dimension == null) return super.skyType();
        if (dimension.isEndSky()) return DimensionSpecialEffects.SkyType.END;
        return dimension.isNatural() ? DimensionSpecialEffects.SkyType.OVERWORLD : DimensionSpecialEffects.SkyType.NONE;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        InfiniteDimension dimension = current();
        if (dimension == null) return super.getBrightnessDependentFogColor(color, brightness);
        double[] fog = dimension.fogColor(new double[] {color.x, color.y, color.z}, brightness);
        return new Vec3(fog[0], fog[1], fog[2]);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        InfiniteDimension dimension = current();
        return dimension != null && dimension.isFoggyAt(x, z);
    }
    //?}
}
