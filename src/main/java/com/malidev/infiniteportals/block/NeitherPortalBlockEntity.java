package com.malidev.infiniteportals.block;

import java.util.Random;
import net.minecraft.core.BlockPos;
//? if >=1.19 {
import net.minecraft.core.HolderLookup;
//?}
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers which dimension a neither portal block leads to. Clients need the number too: it is the portal's color. */
public class NeitherPortalBlockEntity extends BlockEntity
    //? if fabric && <1.18 {
    /*implements net.fabricmc.fabric.api.block.entity.BlockEntityClientSerializable
    *///?}
{
    public static BlockEntityType<NeitherPortalBlockEntity> TYPE;
    /** A neither portal placed without a book leads somewhere random, as in the snapshot. */
    private static final Random RANDOM = new Random();
    private int dimension = Math.abs(RANDOM.nextInt());

    //? if >=1.17 {
    public NeitherPortalBlockEntity(BlockPos pos, BlockState state) {
        super(TYPE, pos, state);
    }
    //?} else {
    /*public NeitherPortalBlockEntity() {
        super(TYPE);
    }
    *///?}

    public int dimension() { return dimension; }

    /**
     * Only sets the field, as the snapshot did. A book turning a nether portal also replaces the blocks, and the game
     * then sends and saves this data with them. A neither portal given a new book keeps its blocks, so clients keep
     * the old color and the chunk may be saved without the new number: the snapshot's behaviour, kept on purpose.
     */
    public void setDimension(int dimension) {
        this.dimension = dimension;
    }

    //? if >=1.21.6 {
    /*@Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        dimension = input.getIntOr("Dimension", 0);
    }

    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Dimension", dimension);
    }
    *///?} else if >=1.20.5 {
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        //? if >=1.21.5 {
        /*dimension = tag.getIntOr("Dimension", 0);
        *///?} else {
        dimension = tag.getInt("Dimension");
        //?}
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Dimension", dimension);
    }
    //?} else if >=1.18 {
    /*@Override
    public void load(CompoundTag tag) {
        super.load(tag);
        dimension = tag.getInt("Dimension");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Dimension", dimension);
    }
    *///?} else {
    /*@Override
    //? if >=1.17 {
    public void load(CompoundTag tag) {
        super.load(tag);
    //?} else if >=1.16 {
    public void load(BlockState state, CompoundTag tag) {
        super.load(state, tag);
    //?} else {
    public void load(CompoundTag tag) {
        super.load(tag);
    //?}
        dimension = tag.getInt("Dimension");
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        super.save(tag);
        tag.putInt("Dimension", dimension);
        return tag;
    }
    *///?}

    // Before 1.18 the game's client only loads the block entities it knows from an update packet. Forge loads the
    // others through onDataPacket, Fabric API through BlockEntityClientSerializable.
    //? if >=1.18 {
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    //?} else if forge {
    /*@Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() { return new ClientboundBlockEntityDataPacket(worldPosition, 0, getUpdateTag()); }
    *///?} else {
    /*@Override
    public void fromClientTag(CompoundTag tag) { dimension = tag.getInt("Dimension"); }

    @Override
    public CompoundTag toClientTag(CompoundTag tag) {
        tag.putInt("Dimension", dimension);
        return tag;
    }
    *///?}

    //? if >=26.4 {
    /*@Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) { return saveWithoutMetadata(registries); }
    *///?} else if >=1.20.5 {
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    //?} else if >=1.18 {
    /*@Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    *///?} else {
    /*@Override
    public CompoundTag getUpdateTag() { return save(new CompoundTag()); }
    *///?}
}
