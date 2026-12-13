package com.malidev.infiniteportals.legacy;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

/** The number a neither portal leads to, kept by every block of the portal. The client needs it for the colour. */
public class NeitherPortalTile extends TileEntity {
    private int dimension;

    int dimension() {
        return dimension;
    }

    void setDimension(int dimension) {
        this.dimension = dimension;
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        dimension = tag.getInteger("Dimension");
    }

    //? if >=1.9 {
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Dimension", dimension);
        return tag;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }
    //?} else if >=1.8 {
    /*@Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Dimension", dimension);
    }

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new SPacketUpdateTileEntity(pos, 0, tag);
    }
    *///?} else {
    /*@Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Dimension", dimension);
    }

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new SPacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    /^* Before 1.8 every block entity ticks unless it says no. ^/
    @Override
    public boolean canUpdate() {
        return false;
    }
    *///?}

    @Override
    public void onDataPacket(NetworkManager connection, SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
        //? if >=1.8 {
        super.world.markBlockRangeForRenderUpdate(pos, pos);
        //?} else
        /*super.worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);*/
    }
}
