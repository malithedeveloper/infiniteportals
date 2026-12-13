package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.DimHash;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
//? if >=1.8
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemWrittenBook;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
//? if >=1.8
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;

/** The snapshot's books in portals. */
final class Books {
    private Books() {}

    /**
     * The snapshot's book check, run before the game's own portal handling. A thrown written or writable book whose
     * text is not empty turns the touched portal into a neither portal to the dimension that text names, and is used
     * up. No book travels through. Returns whether the entity was such a book.
     */
    //? if >=1.8 {
    static boolean throwIn(World world, BlockPos pos, IBlockState state, Entity entity) {
    //?} else
    /*static boolean throwIn(World world, int x, int y, int z, Entity entity) {*/
        if (!(entity instanceof EntityItem)) return false;
        List<String> pages = pages(((EntityItem) entity).getItem());
        if (pages == null) return false;
        String text = DimHash.bookText(pages);
        if (!text.isEmpty() && !world.isRemote) {
            //? if >=1.8 {
            NeitherPortal.fill(world, pos, state, DimHash.of(text));
            //?} else
            /*NeitherPortal.fill(world, x, y, z, DimHash.of(text));*/
            entity.setDead();
        }
        return true;
    }

    /**
     * A book about to go through a nether portal: the game gives no hook where it touches one, so the check runs here,
     * on the portal block it is in. Returns whether the entity was a book.
     */
    static boolean beforeTravel(Entity entity) {
        if (!(entity instanceof EntityItem) || pages(((EntityItem) entity).getItem()) == null) return false;
        //? if >=1.8 {
        BlockPos min = new BlockPos(entity.getEntityBoundingBox().minX, entity.getEntityBoundingBox().minY, entity.getEntityBoundingBox().minZ);
        BlockPos max = new BlockPos(entity.getEntityBoundingBox().maxX, entity.getEntityBoundingBox().maxY, entity.getEntityBoundingBox().maxZ);
        for (BlockPos pos : BlockPos.getAllInBox(min, max)) {
            IBlockState state = entity.world.getBlockState(pos);
            if (state.getBlock() == Blocks.PORTAL) return throwIn(entity.world, pos, state, entity);
        }
        //?} else {
        /*net.minecraft.util.AxisAlignedBB box = entity.boundingBox;
        for (int x = (int) Math.floor(box.minX); x <= (int) Math.floor(box.maxX); x++) {
            for (int y = (int) Math.floor(box.minY); y <= (int) Math.floor(box.maxY); y++) {
                for (int z = (int) Math.floor(box.minZ); z <= (int) Math.floor(box.maxZ); z++) {
                    if (entity.worldObj.getBlock(x, y, z) == Blocks.portal) return throwIn(entity.worldObj, x, y, z, entity);
                }
            }
        }
        *///?}
        return true;
    }

    /** The pages as the snapshot read them: plain text of each, or null for anything but a book. */
    private static List<String> pages(ItemStack stack) {
        Item item = stack.getItem();
        boolean written = item == Items.WRITTEN_BOOK;
        if (!written && item != Items.WRITABLE_BOOK) return null;
        NBTTagCompound tag = stack.getTagCompound();
        if (written && (tag == null || !ItemWrittenBook.validBookTagContents(tag))) return Collections.singletonList(DimHash.INVALID_BOOK);
        List<String> pages = new ArrayList<String>();
        if (tag == null) return pages;
        NBTTagList list = tag.getTagList("pages", 8);
        //? if >=1.8 {
        for (int i = 0; i < list.tagCount(); i++) pages.add(written ? page(list.getStringTagAt(i)) : list.getStringTagAt(i));
        //?} else {
        /*// Before 1.8 a written page is plain text too.
        for (int i = 0; i < list.tagCount(); i++) pages.add(list.getStringTagAt(i));
        *///?}
        return pages;
    }
    //? if >=1.8 {

    /** A written page is JSON text; the snapshot showed text that is not JSON as it is. */
    private static String page(String json) {
        try {
            ITextComponent page = ITextComponent.Serializer.jsonToComponent(json);
            if (page != null) return page.getUnformattedText();
        } catch (Exception e) {
            // shown as it is
        }
        return json;
    }
    //?}
}
