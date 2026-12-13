package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.DimHash;
import com.malidev.infiniteportals.core.Portals;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.block.BlockPortal;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.gen.Heightmap;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.network.PacketDistributor;

/**
 * Portal travel as the snapshot changed it. The game sends an entity standing in a portal to the nether or back; the
 * neither portal it stood in, or a nether portal inside a generated dimension, sends it elsewhere instead. As in the
 * snapshot the exit is the game's own: the nearest portal within 128 blocks, or a new one a player makes.
 */
public final class Travel {
    /** The neither portal each entity last stood in, and the world time it did. */
    private static final Map<Entity, long[]> PORTALS = new WeakHashMap<Entity, long[]>();
    /** The move each player makes once its client knows the dimension of that registry number. */
    private static final Map<EntityPlayerMP, Map.Entry<Integer, Runnable>> WAITING = new WeakHashMap<EntityPlayerMP, Map.Entry<Integer, Runnable>>();
    private static boolean sending;
    /** Whether the server is ticking a world. Forge 25 walks over its map of worlds then, and a world loaded meanwhile breaks the walk. */
    private static boolean ticking;
    /** What waits for the worlds' tick to end. */
    private static final List<Runnable> LATER = new ArrayList<Runnable>();

    static void enter(Entity entity, int portal) {
        PORTALS.put(entity, new long[]{portal, entity.world.getGameTime()});
    }

    @SubscribeEvent
    public void travel(EntityTravelToDimensionEvent event) {
        if (travel(event.getEntity(), event.getDimension())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void worldTick(TickEvent.WorldTickEvent event) {
        if (!event.world.isRemote) ticking = event.phase == TickEvent.Phase.START;
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || LATER.isEmpty()) return;
        List<Runnable> now = new ArrayList<Runnable>(LATER);
        LATER.clear();
        for (Runnable task : now) task.run();
    }

    /** Runs a task that may load a world: now, or once the worlds' tick is over. */
    private static void safely(Runnable task) {
        if (ticking) LATER.add(task);
        else task.run();
    }

    /** The game lights nether portals with fire in the overworld and the nether only; the snapshot did in its generated dimensions too. */
    @SubscribeEvent
    public void fire(BlockEvent.NeighborNotifyEvent event) {
        if (event.getState().getBlock() != Blocks.FIRE || event.getWorld().isRemote() || !(event.getWorld().getDimension() instanceof SnapshotDimension)) return;
        ((BlockPortal) Blocks.NETHER_PORTAL).trySpawnPortal(event.getWorld(), event.getPos());
    }

    /** The snapshot's way for an entity the game is sending to that dimension; true where the game's way must not run. */
    static boolean travel(Entity entity, DimensionType dimension) {
        if (entity.world.isRemote || sending) return false;
        if (NeitherPortal.beforeTravel(entity)) return true;
        int from = Dimensions.number(entity.dimension);
        if (from < 0) return false;
        long[] stood = PORTALS.remove(entity);
        int portal;
        if (stood != null && stood[1] >= entity.world.getGameTime() - 1) portal = (int) stood[0];
        else if (inNetherPortal(entity)) portal = 0;
        else return false;
        int to = Portals.target(from, portal);
        if (to < 0 || Dimensions.vanilla(to) == dimension && !Portals.isGenerated(from)) return false;
        safely(() -> {
            if (entity.isAlive()) send(entity, from, to);
        });
        return true;
    }

    private static boolean inNetherPortal(Entity entity) {
        BlockPos min = new BlockPos(entity.getBoundingBox().minX, entity.getBoundingBox().minY, entity.getBoundingBox().minZ);
        BlockPos max = new BlockPos(entity.getBoundingBox().maxX, entity.getBoundingBox().maxY, entity.getBoundingBox().maxZ);
        for (BlockPos pos : BlockPos.getAllInBox(min, max)) if (entity.world.getBlockState(pos).getBlock() == Blocks.NETHER_PORTAL) return true;
        return false;
    }

    /** Sends an entity to a snapshot dimension through the game's portal handling. */
    private static void send(Entity entity, int from, int to) {
        WorldServer target = Dimensions.world(entity.getServer(), to);
        if (target == null) return;
        double scale = Portals.scale(from, to);
        // The end has its own arrival; the game knows it.
        move(entity, target.dimension.getType(), to == Portals.END ? null : new Exit(target, entity.posX * scale, entity.posZ * scale));
    }

    /**
     * Moves an entity to another dimension of the game, past this mod's own travel check; null is the game's way. A
     * player's client is told a generated dimension first, and the player moves once it answers.
     */
    static void move(Entity entity, DimensionType type, ITeleporter teleporter) {
        int number = Dimensions.number(type);
        if (entity instanceof EntityPlayerMP && number >= 0 && Portals.isGenerated(number)) {
            final EntityPlayerMP player = (EntityPlayerMP) entity;
            int index = Dimensions.index(type);
            WAITING.put(player, new AbstractMap.SimpleImmutableEntry<Integer, Runnable>(index, () -> now(player, type, teleporter)));
            Dimensions.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Dimensions.Sync(index, number));
            return;
        }
        now(entity, type, teleporter);
    }

    static void learned(EntityPlayerMP player, int index) {
        Map.Entry<Integer, Runnable> waiting = WAITING.get(player);
        if (waiting == null || waiting.getKey() != index) return;
        WAITING.remove(player);
        if (!player.removed) waiting.getValue().run();
    }

    private static void now(Entity entity, DimensionType type, ITeleporter teleporter) {
        sending = true;
        try {
            if (teleporter == null) entity.changeDimension(type);
            else entity.changeDimension(type, teleporter);
        } finally {
            sending = false;
        }
    }

    /** The snapshot's /warp TEXT: to the top of chunk 0, 0 of the dimension that text names. It needs no permission. */
    static int warp(CommandSource source, String text) throws CommandSyntaxException {
        Entity entity = source.assertIsEntity();
        // A command block runs while its world ticks.
        safely(() -> warp(entity, Dimensions.world(source.getServer(), DimHash.of(text))));
        return 1;
    }

    private static void warp(Entity entity, WorldServer world) {
        if (world == null || !entity.isAlive()) return;
        world.getChunk(0, 0);
        // The highest block that stops movement or holds a fluid, as the snapshot's heightmap.
        int[] top = {0, 257, 0};
        for (int x = 0, best = 0; x < 15; x++) {
            for (int z = 0; z < 15; z++) {
                int y = world.getHeight(Heightmap.Type.MOTION_BLOCKING, x, z);
                if (y > best) {
                    best = y;
                    top = new int[]{x, y, z};
                }
            }
        }
        final double x = top[0], y = top[1], z = top[2];
        if (entity.world == world) {
            if (entity instanceof EntityPlayerMP) ((EntityPlayerMP) entity).connection.setPlayerLocation(x, y, z, 0.0F, 0.0F);
            else entity.setLocationAndAngles(x, y, z, 0.0F, 0.0F);
        } else {
            move(entity, world.dimension.getType(), (into, moved, yaw) -> moved.setLocationAndAngles(x, y, z, 0.0F, 0.0F));
        }
        entity.motionY = 0.0;
        entity.onGround = true;
    }

    /** The game's exit search, from where the snapshot put the entity: x and z only change between the overworld and the nether. */
    static final class Exit extends Teleporter {
        private final double x, z;

        Exit(WorldServer world, double x, double z) {
            super(world);
            WorldBorder border = world.getWorldBorder();
            this.x = Math.max(border.minX() + 16.0, Math.min(border.maxX() - 16.0, x));
            this.z = Math.max(border.minZ() + 16.0, Math.min(border.maxZ() - 16.0, z));
        }

        /**
         * The game's search knows only nether portal blocks; the snapshot's found neither portals too. This search
         * finds both, and the game's then starts from what it found.
         */
        @Override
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
            destinationCoordinateCache.put(ChunkPos.asLong(MathHelper.floor(entity.posX), MathHelper.floor(entity.posZ)), new PortalPosition(found, world.getGameTime()));
            return super.placeInExistingPortal(entity, yaw);
        }
    }
}
