package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.Core;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;

/** The number a neither portal leads to, kept by every block of the portal. The client needs it for the colour. */
public class NeitherPortalTile extends TileEntity {
    static final TileEntityType<NeitherPortalTile> TYPE = TileEntityType.Builder.create(NeitherPortalTile::new).build(null);

    static {
        TYPE.setRegistryName(Core.MOD_ID, "neither_portal");
    }

    private int dimension;

    public NeitherPortalTile() {
        super(TYPE);
    }

    int dimension() {
        return dimension;
    }

    void setDimension(int dimension) {
        this.dimension = dimension;
        markDirty();
    }

    @Override
    public void read(NBTTagCompound tag) {
        super.read(tag);
        dimension = tag.getInt("Dimension");
    }

    @Override
    public NBTTagCompound write(NBTTagCompound tag) {
        super.write(tag);
        tag.putInt("Dimension", dimension);
        return tag;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return write(new NBTTagCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager connection, SPacketUpdateTileEntity packet) {
        read(packet.getNbtCompound());
        world.markBlockRangeForRenderUpdate(pos, pos);
    }
}
