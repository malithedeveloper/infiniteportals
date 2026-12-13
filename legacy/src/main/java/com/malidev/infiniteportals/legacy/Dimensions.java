package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.Core;
import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.Portals;
import io.netty.buffer.ByteBuf;
import java.io.File;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
//? if >=1.9
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The snapshot's dimensions under the numbers of these versions: its nether, overworld and end are -1, 0 and 1, and
 * a generated dimension N is -N. A number of 0 or less lets fire light nether portals there, as the snapshot did.
 * Each is saved in dimensions/_generated/N, like the snapshot's, and registered when first needed.
 */
final class Dimensions {
    /** The dimension type every generated dimension shares; the game only asks it for the provider class. */
    //? if >=1.9 {
    static DimensionType type;
    //?} else
    /*static final int type = -2014;*/
    static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(Core.MOD_ID);

    private Dimensions() {}

    static void init() {
        // The game lights portals only where the type's number is not above 0.
        //? if >=1.9 {
        type = DimensionType.register("_generated", "_generated", -2014, GeneratedProvider.class, false);
        //?} else
        /*DimensionManager.registerProviderType(type, GeneratedProvider.class, false);*/
        CHANNEL.registerMessage(Sync.Handler.class, Sync.class, 0, Side.CLIENT);
    }

    static int legacy(int dimension) {
        if (dimension == Portals.NETHER) return -1;
        if (dimension == Portals.OVERWORLD) return 0;
        return dimension == Portals.END ? 1 : -dimension;
    }

    /** The snapshot's number of a dimension of the game, or -1 for one that is neither vanilla nor generated here. */
    static int snapshot(int legacy) {
        if (legacy == -1) return Portals.NETHER;
        if (legacy == 0) return Portals.OVERWORLD;
        if (legacy == 1) return Portals.END;
        return legacy < -2 && DimensionManager.isDimensionRegistered(legacy) && DimensionManager.getProviderType(legacy) == type ? -legacy : -1;
    }

    /** The world of a snapshot dimension, loaded and registered if needed; null where another mod has that number. */
    static WorldServer world(MinecraftServer server, int dimension) {
        int id = legacy(dimension);
        if (Portals.isGenerated(dimension)) {
            if (!DimensionManager.isDimensionRegistered(id)) register(id);
            else if (DimensionManager.getProviderType(id) != type) return null;
        }
        return server.getWorld(id);
    }

    static InfiniteDimension spec(World world) {
        return world.provider instanceof GeneratedProvider ? ((GeneratedProvider) world.provider).dimension() : null;
    }

    /** What core knows of this world's type: the three it generates, else null (flat and the rest). */
    static InfiniteDimension.WorldType worldType(World world) {
        WorldType type = world.getWorldInfo().getTerrainType();
        if (type == WorldType.DEFAULT) return InfiniteDimension.WorldType.NORMAL;
        if (type == WorldType.LARGE_BIOMES) return InfiniteDimension.WorldType.LARGE_BIOMES;
        return type == WorldType.AMPLIFIED ? InfiniteDimension.WorldType.AMPLIFIED : null;
    }

    private static void register(int id) {
        DimensionManager.registerDimension(id, type);
        CHANNEL.sendToAll(new Sync(id));
    }

    /** Registers the generated dimensions this world has saved, before a player who left in one comes back. */
    static void registerSaved() {
        String[] saved = new File(DimensionManager.getCurrentSaveRootDirectory(), "dimensions/_generated").list();
        if (saved == null) return;
        for (String name : saved) {
            int dimension = Portals.parse(Portals.NAMESPACE, name);
            if (dimension >= 0 && !DimensionManager.isDimensionRegistered(legacy(dimension))) register(legacy(dimension));
        }
    }

    /** Tells a connecting client every generated dimension, before the game puts its player in one. */
    static void sendAll(NetworkManager connection) {
        for (int id : DimensionManager.getStaticDimensionIDs()) {
            if (DimensionManager.getProviderType(id) != type) continue;
            //? if >=1.8 {
            connection.sendPacket(CHANNEL.getPacketFrom(new Sync(id)));
            //?} else
            /*connection.scheduleOutboundPacket(CHANNEL.getPacketFrom(new Sync(id)));*/
        }
    }

    /** A dimension number the client registers with the generated type. */
    public static final class Sync implements IMessage {
        private int id;

        public Sync() {}

        Sync(int id) {
            this.id = id;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            id = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(id);
        }

        public static final class Handler implements IMessageHandler<Sync, IMessage> {
            @Override
            public IMessage onMessage(Sync message, MessageContext context) {
                if (!DimensionManager.isDimensionRegistered(message.id)) DimensionManager.registerDimension(message.id, type);
                return null;
            }
        }
    }
}
