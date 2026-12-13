package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.gen.ChunkWriter;
import com.malidev.infiniteportals.core.gen.WorldWriter;
import java.util.List;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.IWorld;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.provider.BiomeProvider;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.IChunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.gen.AbstractChunkGenerator;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.gen.OverworldGenSettings;
import net.minecraft.world.gen.WorldGenRegion;

/**
 * Chunks of a snapshot dimension: core's terrain, then the game's own biome decoration where the snapshot ran its
 * vanilla one, then core's decoration. The settings are the overworld's defaults, which place structures as usual.
 */
final class GeneratedChunks extends AbstractChunkGenerator<OverworldGenSettings> {
    private final InfiniteDimension dimension;
    private final OverworldGenSettings settings = new OverworldGenSettings();

    GeneratedChunks(IWorld world, BiomeProvider biomes, InfiniteDimension dimension) {
        super(world, biomes);
        this.dimension = dimension;
    }

    @Override
    public void makeBase(final IChunk chunk) {
        ChunkPos at = chunk.getPos();
        final int baseX = at.getXStart(), baseZ = at.getZStart();
        chunk.setBiomes(biomeProvider.getBiomeBlock(baseX, baseZ, 16, 16));
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // Core hands over local x and z; "& 15" also keeps world coordinates inside this chunk.
        dimension.fill(at.x, at.z, new ChunkWriter() {
            @Override
            public void set(int x, int y, int z, int state) {
                chunk.setBlockState(pos.setPos(baseX + x, y, baseZ + z), States.state(state), false);
            }

            @Override
            public void blockEntity(int x, int y, int z, String snbt) {
                NBTTagCompound tag = parse(snbt);
                if (tag != null) chunk.addTileEntity(at(tag, baseX + (x & 15), y, baseZ + (z & 15)));
            }

            @Override
            public void blockTick(int x, int y, int z) {
                BlockPos at = new BlockPos(baseX + (x & 15), y, baseZ + (z & 15));
                chunk.getBlocksToBeTicked().scheduleTick(at, chunk.getBlockState(at).getBlock(), 0);
            }

            @Override
            public void fluidTick(int x, int y, int z) {
                BlockPos at = new BlockPos(baseX + (x & 15), y, baseZ + (z & 15));
                chunk.getFluidsToBeTicked().scheduleTick(at, chunk.getFluidState(at).getFluid(), 0);
            }
        });
        chunk.createHeightMap(Heightmap.Type.WORLD_SURFACE_WG, Heightmap.Type.OCEAN_FLOOR_WG);
        chunk.setStatus(ChunkStatus.BASE);
    }

    /** Core makes its own caves. */
    @Override
    public void carve(WorldGenRegion region, GenerationStage.Carving step) {
    }

    @Override
    public void decorate(WorldGenRegion region) {
        if (dimension.vanillaDecoration()) super.decorate(region);
        dimension.decorate(region.getMainChunkX(), region.getMainChunkZ(), new Decoration(region));
    }

    @Override
    public void spawnMobs(WorldGenRegion region) {
    }

    @Override
    public int spawnMobs(World world, boolean hostile, boolean peaceful) {
        return 0;
    }

    @Override
    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
        return world.getBiome(pos).getSpawns(type);
    }

    @Override
    public OverworldGenSettings getSettings() {
        return settings;
    }

    /** Only the game's surface builder asks for this noise, and these chunks do not run it. */
    @Override
    public double[] generateNoiseRegion(int x, int z) {
        return new double[256];
    }

    /** The height to spawn at: the overworld's, just above the sea. */
    @Override
    public int getGroundHeight() {
        return dimension.seaLevel() + 1;
    }

    @Override
    public int getMaxHeight() {
        return dimension.genDepth();
    }

    /** Block entity and entity data as the snapshot wrote it, which 1.13 mostly reads the same way. */
    static NBTTagCompound parse(String snbt) {
        try {
            // The snapshot's blocks and items that the game never got are this mod's.
            return JsonToNBT.getTagFromJson(snbt.replaceAll("\"minecraft:(ant|book_box|cursor|footprint|fine_item)\"", "\"infiniteportals:$1\""));
        } catch (Exception e) {
            return null;
        }
    }

    private static NBTTagCompound at(NBTTagCompound tag, int x, int y, int z) {
        tag.putInt("x", x);
        tag.putInt("y", y);
        tag.putInt("z", z);
        return tag;
    }

    /** What core's decoration reads and writes: the region the game hands out, one chunk around the decorated one. */
    private static final class Decoration implements WorldWriter {
        private final WorldGenRegion region;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        Decoration(WorldGenRegion region) {
            this.region = region;
        }

        @Override
        public int get(int x, int y, int z) {
            return States.id(region.getBlockState(pos.setPos(x, y, z)));
        }

        @Override
        public void set(int x, int y, int z, int state) {
            region.setBlockState(pos.setPos(x, y, z), States.state(state), 2);
        }

        // ponytail: scans down from the top every call, since the game only updates these heightmaps after decoration;
        // keep a per-column cache if decoration gets slow.
        @Override
        public int height(int x, int z, boolean noLeaves) {
            for (int y = 255; y >= 0; y--) {
                Material material = region.getBlockState(pos.setPos(x, y, z)).getMaterial();
                if ((material.blocksMovement() || material.isLiquid()) && !(noLeaves && material == Material.LEAVES)) return y + 1;
            }
            return 0;
        }

        /** A chunk being made keeps the data of its block entities, which this replaces. */
        @Override
        public void blockEntity(int x, int y, int z, String snbt) {
            NBTTagCompound tag = parse(snbt);
            if (tag != null) region.getChunk(x >> 4, z >> 4).addTileEntity(at(tag, x, y, z));
        }

        /** Without a UUID in the data, the entity keeps the random one it was made with, as in the snapshot. */
        @Override
        public void entity(String snbt) {
            NBTTagCompound tag = parse(snbt);
            // The game's loader hands over each rider too.
            Entity entity = tag != null ? AnvilChunkLoader.readWorldEntity(tag, region.getWorld(), false) : null;
            if (entity != null) region.spawnEntity(entity);
        }

        @Override
        public void blockTick(int x, int y, int z) {
            BlockPos at = new BlockPos(x, y, z);
            IBlockState state = region.getBlockState(at);
            region.getPendingBlockTicks().scheduleTick(at, state.getBlock(), 0);
        }

        @Override
        public void fluidTick(int x, int y, int z) {
            BlockPos at = new BlockPos(x, y, z);
            region.getPendingFluidTicks().scheduleTick(at, region.getFluidState(at).getFluid(), 0);
        }
    }
}
