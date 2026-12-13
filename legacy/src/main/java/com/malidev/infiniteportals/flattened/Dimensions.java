package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.Core;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.Portals;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.PacketBuffer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldType;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.storage.DimensionSavedDataManager;
import net.minecraft.world.storage.WorldSavedDataStorage;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.ModDimension;
import net.minecraftforge.fml.network.FMLHandshakeMessages;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.minecraftforge.registries.ClearableRegistry;
import org.apache.commons.lang3.tuple.Pair;

/**
 * The snapshot's dimensions in the dimension registry of Forge 25. The nether, overworld and end are the game's; a
 * generated dimension N is registered as _generated:N the first time it is needed, and saved in _generated/N. Forge
 * keeps the registry numbers it gives them in level.dat but tells no client, and a client reads the number of the
 * dimension it is sent to as soon as the packet arrives: this mod tells a client every generated dimension while it
 * logs in, and one more before its player enters it.
 */
final class Dimensions {
    static final ModDimension MOD = new ModDimension() {
        @Override
        public Function<DimensionType, ? extends Dimension> getFactory() {
            return SnapshotDimension::new;
        }
    }.setRegistryName(Core.MOD_ID, "generated");
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(Core.MOD_ID, "main"), () -> "1", "1"::equals, "1"::equals);

    private Dimensions() {}

    static void init() {
        CHANNEL.messageBuilder(Sync.class, 0).encoder(Sync::encode).decoder(Sync::new).loginIndex(sync -> sync.loginIndex, (sync, index) -> sync.loginIndex = index)
            // A client of the integrated server shares its registry.
            .buildLoginPacketList(local -> local ? Collections.<Pair<String, Sync>>emptyList() : Collections.singletonList(Pair.of("generated dimensions", all())))
            .consumer(Dimensions::received).add();
        CHANNEL.messageBuilder(Learned.class, 1).encoder(Learned::encode).decoder(Learned::new).consumer(Dimensions::learned).add();
    }

    static ResourceLocation name(int number) {
        return new ResourceLocation(Portals.NAMESPACE, Integer.toString(number));
    }

    /** The snapshot's number of a dimension of the game, or -1 for one that is neither vanilla nor generated here. */
    static int number(DimensionType type) {
        if (type == DimensionType.NETHER) return Portals.NETHER;
        if (type == DimensionType.OVERWORLD) return Portals.OVERWORLD;
        if (type == DimensionType.THE_END) return Portals.END;
        ResourceLocation name = DimensionType.getKey(type);
        return name != null && type.getModType() == MOD ? Portals.parse(name.getNamespace(), name.getPath()) : -1;
    }

    /** The game's type of the snapshot's nether, overworld or end, else null. */
    static DimensionType vanilla(int number) {
        if (number == Portals.NETHER) return DimensionType.NETHER;
        if (number == Portals.OVERWORLD) return DimensionType.OVERWORLD;
        return number == Portals.END ? DimensionType.THE_END : null;
    }

    /** The world of a snapshot dimension, registered and loaded if needed; null where another mod has that name. */
    static WorldServer world(MinecraftServer server, int number) {
        DimensionType type = vanilla(number);
        if (type == null) {
            type = DimensionType.byName(name(number));
            if (type == null) savedData(server, type = DimensionManager.registerDimension(name(number), MOD, null));
            else if (type.getModType() != MOD) return null;
        }
        return DimensionManager.getWorld(server, type, true, true);
    }

    /**
     * Forge 25 makes the saved data of every dimension it knows when the server starts, and has none for one
     * registered later; this adds it. The map is the one field of its type, found so because names differ by jar.
     */
    @SuppressWarnings("unchecked")
    private static void savedData(MinecraftServer server, DimensionType type) {
        WorldServer overworld = server.getWorld(DimensionType.OVERWORLD);
        WorldSavedDataStorage storage = overworld.getSavedDataStorage();
        try {
            for (Field field : WorldSavedDataStorage.class.getDeclaredFields()) {
                if (field.getType() != Map.class) continue;
                field.setAccessible(true);
                Map<DimensionType, DimensionSavedDataManager> managers = new HashMap<DimensionType, DimensionSavedDataManager>((Map<DimensionType, DimensionSavedDataManager>) field.get(storage));
                DimensionSavedDataManager manager = new DimensionSavedDataManager(type, overworld.getSaveHandler());
                manager.loadIdCounts();
                managers.put(type, manager);
                field.set(storage, managers);
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    static InfiniteDimension spec(World world) {
        return world.dimension instanceof SnapshotDimension ? ((SnapshotDimension) world.dimension).spec() : null;
    }

    /** What core knows of this world's type: the three it generates, else null (flat and the rest). */
    static InfiniteDimension.WorldType worldType(World world) {
        WorldType type = world.getWorldInfo().getGenerator();
        if (type == WorldType.DEFAULT) return InfiniteDimension.WorldType.NORMAL;
        if (type == WorldType.LARGE_BIOMES) return InfiniteDimension.WorldType.LARGE_BIOMES;
        return type == WorldType.AMPLIFIED ? InfiniteDimension.WorldType.AMPLIFIED : null;
    }

    /** The registry number of a dimension, the one its packets carry plus one. */
    static int index(DimensionType type) {
        return DimensionManager.getRegistry().getId(type);
    }

    /** Every generated dimension of the registry. */
    private static Sync all() {
        // ponytail: read on the network thread while the server thread may register one; copy the registry if that ever throws.
        List<Integer> pairs = new ArrayList<Integer>();
        // The registry of these mappings lost its element type.
        for (Object each : DimensionManager.getRegistry()) {
            DimensionType type = (DimensionType) each;
            int number = number(type);
            if (number < 0 || !Portals.isGenerated(number)) continue;
            pairs.add(index(type));
            pairs.add(number);
        }
        int[] array = new int[pairs.size()];
        for (int i = 0; i < array.length; i++) array[i] = pairs.get(i);
        return new Sync(array);
    }

    /**
     * On a client: registers each dimension under the server's number. Forge rebuilds the registry from level.dat when a
     * world loads, but a client keeps what the last server told it, so an entry of another server in the way goes first.
     */
    static void learn(int[] pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            final int index = pairs[i];
            final ResourceLocation name = name(pairs[i + 1]);
            ClearableRegistry<DimensionType> registry = registry();
            DimensionType known = registry.get(name);
            if (known != null && registry.getId(known) == index) continue;
            keep(registry, (key, id) -> !key.equals(name) && id != index);
            DimensionManager.registerDimensionInternal(index, name, MOD, null);
        }
    }

    /** Leaves out every generated dimension, as a client that never met them; for the client self test. */
    static void forget() {
        keep(registry(), (key, id) -> !Portals.NAMESPACE.equals(key.getNamespace()));
    }

    private interface Keep {
        boolean test(ResourceLocation key, int id);
    }

    private static void keep(ClearableRegistry<DimensionType> registry, Keep keep) {
        List<Object[]> kept = new ArrayList<Object[]>();
        for (Object each : registry) {
            DimensionType type = (DimensionType) each;
            ResourceLocation key = registry.getKey(type);
            if (keep.test(key, registry.getId(type))) kept.add(new Object[]{registry.getId(type), key, type});
        }
        registry.clear();
        for (Object[] entry : kept) registry.register((Integer) entry[0], (ResourceLocation) entry[1], (DimensionType) entry[2]);
    }

    @SuppressWarnings("unchecked")
    private static ClearableRegistry<DimensionType> registry() {
        return (ClearableRegistry<DimensionType>) DimensionManager.getRegistry();
    }

    private static void received(Sync sync, Supplier<NetworkEvent.Context> source) {
        NetworkEvent.Context context = source.get();
        context.setPacketHandled(true);
        if (context.getDirection() == NetworkDirection.LOGIN_TO_CLIENT) {
            // Login packets are handled on the network thread, before the game is told the player's dimension.
            learn(sync.pairs);
            acknowledge(context);
        } else {
            context.enqueueWork(() -> {
                learn(sync.pairs);
                CHANNEL.sendToServer(new Learned(sync.pairs[0]));
            });
        }
    }

    /** Forge waits for an answer to each login packet, and counts only those of its own channel. */
    private static void acknowledge(NetworkEvent.Context context) {
        try {
            Field channel = FMLNetworkConstants.class.getDeclaredField("handshakeChannel");
            channel.setAccessible(true);
            ((SimpleChannel) channel.get(null)).reply(new FMLHandshakeMessages.C2SAcknowledge(), context);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void learned(Learned learned, Supplier<NetworkEvent.Context> source) {
        NetworkEvent.Context context = source.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> Travel.learned(context.getSender(), learned.index));
    }

    /** Pairs of a registry number and the snapshot's number of a generated dimension. */
    static final class Sync {
        final int[] pairs;
        int loginIndex;

        Sync(int... pairs) {
            this.pairs = pairs;
        }

        Sync(PacketBuffer buffer) {
            this(buffer.readVarIntArray());
        }

        void encode(PacketBuffer buffer) {
            buffer.writeVarIntArray(pairs);
        }
    }

    /** A client's answer: it knows the dimension of this registry number now. */
    static final class Learned {
        final int index;

        Learned(int index) {
            this.index = index;
        }

        Learned(PacketBuffer buffer) {
            this(buffer.readVarInt());
        }

        void encode(PacketBuffer buffer) {
            buffer.writeVarInt(index);
        }
    }
}
