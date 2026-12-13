package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.Portals;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.block.BlockPortal;
import net.minecraft.init.Blocks;
//? if >=1.8
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
//? if >=1.8
import net.minecraft.world.border.WorldBorder;
//? if >=1.8
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/**
 * Portal travel as the snapshot changed it. The game sends an entity standing in a portal to the nether or back; the
 * neither portal it stood in, or a nether portal inside a generated dimension, sends it elsewhere instead. As in the
 * snapshot the exit is the game's own: the nearest portal within 128 blocks, or a new one a player makes.
 * Public because the event bus of Forge 1.7.10 calls its listeners from a class of its own.
 */
public final class Travel {
    /** The neither portal each entity last stood in, and the world time it did. */
    private static final Map<Entity, long[]> PORTALS = new WeakHashMap<Entity, long[]>();
    private static boolean sending;
    /** The world's own teleporter, which the game always takes before 1.12. */
    private static final Field DEFAULT = ReflectionHelper.findField(WorldServer.class, "worldTeleporter", "field_85177_Q");
    /** Where the game's search remembers portals; private before 1.11. */
    private static final Field CACHE = ReflectionHelper.findField(Teleporter.class, "destinationCoordinateCache", "field_85191_c");

    static void enter(Entity entity, int portal) {
        PORTALS.put(entity, new long[]{portal, entity.world.getTotalWorldTime()});
    }

    //? if >=1.8 {
    @SubscribeEvent
    public void travel(EntityTravelToDimensionEvent event) {
        if (travel(event.getEntity(), event.getDimension())) event.setCanceled(true);
    }
    //?} else {
    /*private static final Field IN_PORTAL = ReflectionHelper.findField(Entity.class, "inPortal", "field_71087_bX");
    private static final Field PORTAL_COUNTER = ReflectionHelper.findField(Entity.class, "portalCounter", "field_82153_h");

    /^*
     * 1.7.10 has no travel event, so before a world's entities move, this finds the ones the game sends through a
     * portal in this tick, by the game's own test: in a portal long enough and riding nothing.
     ^/
    @SubscribeEvent
    public void tick(cpw.mods.fml.common.gameevent.TickEvent.WorldTickEvent event) {
        if (event.phase != cpw.mods.fml.common.gameevent.TickEvent.Phase.START || event.world.isRemote) return;
        if (!net.minecraft.server.MinecraftServer.getServer().getAllowNether()) return;
        // ponytail: reads two fields of every loaded entity each tick; hook the portal blocks instead if that shows.
        for (Object each : new java.util.ArrayList<Object>(event.world.loadedEntityList)) {
            Entity entity = (Entity) each;
            try {
                int max = entity.getMaxInPortalTime();
                if (!IN_PORTAL.getBoolean(entity) || entity.ridingEntity != null || PORTAL_COUNTER.getInt(entity) < max) continue;
                // What the game sets before it sends an entity, so that the copy it sends keeps the cooldown.
                PORTAL_COUNTER.setInt(entity, max);
                entity.timeUntilPortal = entity.getPortalCooldown();
                if (travel(entity, entity.dimension == -1 ? 0 : -1)) IN_PORTAL.setBoolean(entity, false);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }
    *///?}

    /** The snapshot's way for an entity the game is sending to that dimension; true where the game's way must not run. */
    static boolean travel(Entity entity, int dimension) {
        if (entity.world.isRemote || sending) return false;
        if (Books.beforeTravel(entity)) return true;
        int from = Dimensions.snapshot(entity.dimension);
        if (from < 0) return false;
        long[] stood = PORTALS.remove(entity);
        int portal;
        if (stood != null && stood[1] >= entity.world.getTotalWorldTime() - 1) portal = (int) stood[0];
        else if (inNetherPortal(entity)) portal = 0;
        else return false;
        int to = Portals.target(from, portal);
        if (to < 0 || Dimensions.legacy(to) == dimension && !Portals.isGenerated(from)) return false;
        send(entity, to);
        return true;
    }

    private static boolean inNetherPortal(Entity entity) {
        //? if >=1.8 {
        BlockPos min = new BlockPos(entity.getEntityBoundingBox().minX, entity.getEntityBoundingBox().minY, entity.getEntityBoundingBox().minZ);
        BlockPos max = new BlockPos(entity.getEntityBoundingBox().maxX, entity.getEntityBoundingBox().maxY, entity.getEntityBoundingBox().maxZ);
        for (BlockPos pos : BlockPos.getAllInBox(min, max)) if (entity.world.getBlockState(pos).getBlock() == Blocks.PORTAL) return true;
        //?} else {
        /*net.minecraft.util.AxisAlignedBB box = entity.boundingBox;
        for (int x = (int) Math.floor(box.minX); x <= (int) Math.floor(box.maxX); x++) {
            for (int y = (int) Math.floor(box.minY); y <= (int) Math.floor(box.maxY); y++) {
                for (int z = (int) Math.floor(box.minZ); z <= (int) Math.floor(box.maxZ); z++) {
                    if (entity.worldObj.getBlock(x, y, z) == Blocks.portal) return true;
                }
            }
        }
        *///?}
        return false;
    }

    /** Sends an entity to a snapshot dimension through the game's portal handling. */
    static void send(Entity entity, int to) {
        WorldServer target = Dimensions.world(entity.getServer(), to);
        if (target == null) return;
        int id = Dimensions.legacy(to);
        double scale = Portals.scale(Dimensions.snapshot(entity.dimension), to);
        // The end has its own arrival; the game knows it.
        move(entity, id, to == Portals.END ? null : new Exit(target, entity.posX * scale, entity.posZ * scale));
    }

    /** Moves an entity to another dimension of the game, past this mod's own travel check; null is the game's way. */
    static void move(Entity entity, int id, Teleporter teleporter) {
        sending = true;
        try {
            //? if >=1.12 {
            if (teleporter == null) entity.changeDimension(id);
            else entity.changeDimension(id, teleporter);
            //?} else {
            /*// Before 1.12 the game always takes the world's own teleporter, so this one stands in for it meanwhile.
            WorldServer world = entity.getServer().getWorld(id);
            Object own = teleporter == null ? null : swap(world, teleporter);
            try {
                entity.changeDimension(id);
            } finally {
                if (own != null) swap(world, own);
            }
            *///?}
        } finally {
            sending = false;
        }
    }

    /** Puts a teleporter in the place of the world's own and returns the one that was there. */
    private static Object swap(WorldServer world, Object teleporter) {
        try {
            Object old = DEFAULT.get(world);
            DEFAULT.set(world, teleporter);
            return old;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Puts an entity at one place, as /warp does. */
    static final class Spot extends Teleporter {
        private final double x, y, z;

        Spot(WorldServer world, double x, double y, double z) {
            super(world);
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        //? if >=1.8 {
        public boolean placeInExistingPortal(Entity entity, float yaw) {
        //?} else
        /*public boolean placeInExistingPortal(Entity entity, double atX, double atY, double atZ, float yaw) {*/
            entity.setLocationAndAngles(x, y, z, 0.0F, 0.0F);
            return true;
        }
    }

    /** The game's exit search, from where the snapshot put the entity: x and z only change between the overworld and the nether. */
    static final class Exit extends Teleporter {
        private final double x, z;

        private final WorldServer world;

        Exit(WorldServer world, double x, double z) {
            super(world);
            this.world = world;
            //? if >=1.8 {
            WorldBorder border = world.getWorldBorder();
            this.x = Math.max(border.minX() + 16.0, Math.min(border.maxX() - 16.0, x));
            this.z = Math.max(border.minZ() + 16.0, Math.min(border.maxZ() - 16.0, z));
            //?} else {
            /*// No world border before 1.8: the bounds of the default one.
            this.x = Math.max(-29999984.0, Math.min(29999984.0, x));
            this.z = Math.max(-29999984.0, Math.min(29999984.0, z));
            *///?}
        }

        /**
         * The game's search knows only nether portal blocks; the snapshot's found neither portals too. This search
         * finds both, and the game's then starts from what it found.
         */
        @Override
        //? if >=1.8 {
        public boolean placeInExistingPortal(Entity entity, float yaw) {
            // ponytail: the game measures a neither portal as one block, so the entity comes out at its bottom block.
            entity.setLocationAndAngles(x, entity.posY, z, entity.rotationYaw, entity.rotationPitch);
            BlockPos from = new BlockPos(entity), found = null;
            double best = -1.0;
            for (int i = -128; i <= 128; i++) {
                for (int j = -128; j <= 128; j++) {
                    for (int y = world.getActualHeight() - 1; y >= 0; y--) {
                        BlockPos pos = new BlockPos(from.getX() + i, y, from.getZ() + j);
                        if (!(world.getBlockState(pos).getBlock() instanceof BlockPortal)) continue;
                        while (pos.getY() > 0 && world.getBlockState(pos.down()).getBlock() instanceof BlockPortal) pos = pos.down();
                        y = pos.getY();
                        double distance = pos.distanceSq(from);
                        if (best < 0.0 || distance < best) {
                            best = distance;
                            found = pos;
                        }
                    }
                }
            }
            if (found == null) return false;
            long key = GeneratedChunks.key((int) Math.floor(entity.posX), (int) Math.floor(entity.posZ));
            try {
                //? if >=1.9 {
                @SuppressWarnings("unchecked")
                Map<Long, Object> cache = (Map<Long, Object>) CACHE.get(this);
                cache.put(key, new PortalPosition(found, world.getTotalWorldTime()));
                //?} else {
                /*((net.minecraft.util.LongHashMap<Object>) CACHE.get(this)).add(key, new PortalPosition(found, world.getTotalWorldTime()));
                *///?}
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
            return super.placeInExistingPortal(entity, yaw);
        }
        //?} else {
        /*public boolean placeInExistingPortal(Entity entity, double atX, double atY, double atZ, float yaw) {
            entity.setLocationAndAngles(x, entity.posY, z, entity.rotationYaw, entity.rotationPitch);
            int fromX = (int) Math.floor(x), fromY = (int) Math.floor(entity.posY), fromZ = (int) Math.floor(z);
            int[] found = null;
            double best = -1.0;
            for (int i = -128; i <= 128; i++) {
                for (int j = -128; j <= 128; j++) {
                    for (int y = world.getActualHeight() - 1; y >= 0; y--) {
                        if (!(world.getBlock(fromX + i, y, fromZ + j) instanceof BlockPortal)) continue;
                        while (y > 0 && world.getBlock(fromX + i, y - 1, fromZ + j) instanceof BlockPortal) y--;
                        double distance = (double) i * i + (double) (y - fromY) * (y - fromY) + (double) j * j;
                        if (best < 0.0 || distance < best) {
                            best = distance;
                            found = new int[]{fromX + i, y, fromZ + j};
                        }
                    }
                }
            }
            if (found == null) return false;
            long key = GeneratedChunks.key((int) Math.floor(entity.posX), (int) Math.floor(entity.posZ));
            // The 1.7.10 game jar lost its inner class marks, so the teleporter goes in as the compiled constructor takes it.
            try {
                ((net.minecraft.util.LongHashMap) CACHE.get(this)).add(key, new PortalPosition(this, found[0], found[1], found[2], world.getTotalWorldTime()));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
            return super.placeInExistingPortal(entity, atX, atY, atZ, yaw);
        }
        *///?}
    }
}
