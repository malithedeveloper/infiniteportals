package com.malidev.infiniteportals.client;

import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.SnapshotData;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Extra tints of the snapshot's dimensions that have them. The snapshot chose them by the block state's or entity
 * type's number and by position, so this passes the snapshot's numbers; blocks, states and entities it did not have
 * pass this version's numbers.
 */
public final class Tints {
    private static volatile int[] snapshotStates;

    private Tints() {}

    //? if >=26.1 {
    /*/^* The neither portal's tint from 26.1, when the layer a block draws in follows its texture's transparency. ^/
    public static final net.minecraft.client.color.block.BlockTintSource PORTAL = new net.minecraft.client.color.block.BlockTintSource() {
        @Override
        public int color(BlockState state) {
            return -1;
        }

        @Override
        public int colorInWorld(BlockState state, net.minecraft.client.renderer.block.BlockAndTintGetter level, BlockPos pos) {
            return ARGB.opaque(com.malidev.infiniteportals.block.NeitherPortalBlock.color(level, pos));
        }
    };
    *///?}

    /** The red, green and blue factors for a block at a position in the player's dimension, or null for none. */
    public static float[] block(BlockState state, BlockPos pos) {
        InfiniteDimension dimension = GeneratedEffects.current();
        if (dimension == null) return null;
        int[] table = snapshotStates;
        if (table == null) snapshotStates = table = snapshotStates();
        float[] tint = dimension.blockTint(table[Block.BLOCK_STATE_REGISTRY.getId(state)], pos.getX(), pos.getY(), pos.getZ());
        return tint[0] == 1.0F && tint[1] == 1.0F && tint[2] == 1.0F ? null : tint;
    }

    /** The color a living entity's model is multiplied by at its position in the player's dimension, white for none. */
    public static int entity(EntityType<?> type, BlockPos pos) {
        float[] tint = entityFactors(type, pos);
        return tint == null ? -1 : opaque(tint);
    }

    /** Red, green and blue factors as an opaque color, made as the game's colorFromFloat makes it. */
    public static int opaque(float[] tint) {
        //? if >=1.20.5 {
        return ARGB.colorFromFloat(1.0F, tint[0], tint[1], tint[2]);
        //?} else {
        /*return ARGB.color(255, net.minecraft.util.Mth.floor(tint[0] * 255.0F), net.minecraft.util.Mth.floor(tint[1] * 255.0F), net.minecraft.util.Mth.floor(tint[2] * 255.0F));
        *///?}
    }

    /** The same as red, green and blue factors, or null for none. */
    public static float[] entityFactors(EntityType<?> type, BlockPos pos) {
        InfiniteDimension dimension = GeneratedEffects.current();
        if (dimension == null) return null;
        int id = SnapshotData.entityTypeId(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        if (id < 0) id = BuiltInRegistries.ENTITY_TYPE.getId(type);
        return dimension.entityTint(id, pos.getX(), pos.getY(), pos.getZ());
    }

    private static int[] snapshotStates() {
        int[] table = new int[Block.BLOCK_STATE_REGISTRY.size()];
        for (BlockState state : Block.BLOCK_STATE_REGISTRY) {
            int id = Block.BLOCK_STATE_REGISTRY.getId(state);
            int old = SnapshotData.blockStateId(BlockStateParser.serialize(state));
            table[id] = old >= 0 ? old : id;
        }
        return table;
    }
}
