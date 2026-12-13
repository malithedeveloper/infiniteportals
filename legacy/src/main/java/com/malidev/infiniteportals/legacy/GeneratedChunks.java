package com.malidev.infiniteportals.legacy;

import com.malidev.infiniteportals.core.InfiniteDimension;
import com.malidev.infiniteportals.core.gen.ChunkWriter;
import com.malidev.infiniteportals.core.gen.WorldWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
//? if <1.8
/*import net.minecraft.block.Block;*/
import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.Material;
//? if >=1.8
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
//? if >=1.8
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
//? if >=1.8
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;

/**
 * Chunks of a snapshot dimension: core's terrain, then the game's own biome decoration where the snapshot ran its
 * vanilla one, then core's decoration. Before 1.13 a chunk is decorated once it and the three chunks after it exist.
 */
final class GeneratedChunks implements IChunkGenerator {
    private final World world;
    private final InfiniteDimension dimension;
    private final Random random = new Random();
    /** Ticks core asked for while making terrain, run when the chunk is decorated, as the snapshot's ran when it loaded. */
    private final Map<Long, List<int[]>> ticks = new ConcurrentHashMap<Long, List<int[]>>();

    GeneratedChunks(World world, InfiniteDimension dimension) {
        this.world = world;
        this.dimension = dimension;
    }

    @Override
    public Chunk generateChunk(int chunkX, int chunkZ) {
        //? if >=1.8 {
        final ChunkPrimer primer = new ChunkPrimer();
        //?} else {
        /*// Before 1.8 a new chunk takes arrays of blocks and metadata, by x, then z, then y.
        final Block[] blocks = new Block[65536];
        final byte[] metas = new byte[65536];
        *///?}
        final List<NBTTagCompound> blockEntities = new ArrayList<NBTTagCompound>();
        final List<int[]> pending = new ArrayList<int[]>();
        final int baseX = chunkX * 16, baseZ = chunkZ * 16;
        dimension.fill(chunkX, chunkZ, new ChunkWriter() {
            @Override
            public void set(int x, int y, int z, int state) {
                //? if >=1.8 {
                primer.setBlockState(x, y, z, LegacyStates.state(state));
                //?} else {
                /*int key = LegacyStates.state(state);
                blocks[x << 12 | z << 8 | y] = Block.getBlockById(key >> 4);
                metas[x << 12 | z << 8 | y] = (byte) (key & 15);
                *///?}
            }

            @Override
            public void blockEntity(int x, int y, int z, String snbt) {
                NBTTagCompound tag = parse(snbt);
                if (tag != null) blockEntities.add(at(tag, x, y, z));
            }

            /** Core gives the chunk's own x and z here. */
            @Override
            public void blockTick(int x, int y, int z) {
                pending.add(new int[]{baseX + (x & 15), y, baseZ + (z & 15)});
            }

            @Override
            public void fluidTick(int x, int y, int z) {
                blockTick(x, y, z);
            }
        });
        //? if >=1.8 {
        Chunk chunk = new Chunk(world, primer, chunkX, chunkZ);
        //?} else
        /*Chunk chunk = new Chunk(world, blocks, metas, chunkX, chunkZ);*/
        byte[] biomes = chunk.getBiomeArray();
        Biome[] column = world.getBiomeProvider().getBiomes(null, chunkX * 16, chunkZ * 16, 16, 16, false);
        //? if >=1.9 {
        for (int i = 0; i < biomes.length; i++) biomes[i] = (byte) Biome.getIdForBiome(column[i]);
        //?} else
        /*for (int i = 0; i < biomes.length; i++) biomes[i] = (byte) column[i].biomeID;*/
        for (NBTTagCompound tag : blockEntities) {
            // A chunk being made is not in the world yet, so the block entity goes straight into it.
            //? if >=1.10 {
            TileEntity entity = TileEntity.create(world, tag);
            //?} else if >=1.9 {
            /*TileEntity entity = TileEntity.create(tag);
            *///?} else {
            /*TileEntity entity = TileEntity.createAndLoadEntity(tag);
            *///?}
            if (entity != null) chunk.addTileEntity(entity);
        }
        if (!pending.isEmpty()) ticks.put(key(chunkX, chunkZ), pending);
        chunk.generateSkylightMap();
        return chunk;
    }

    @Override
    //? if >=1.9 {
    public void populate(int chunkX, int chunkZ) {
    //?} else
    /*public void populate(IChunkGenerator provider, int chunkX, int chunkZ) {*/
        BlockFalling.fallInstantly = true;
        List<int[]> pending = ticks.remove(key(chunkX, chunkZ));
        if (pending != null) for (int[] at : pending) new Writer(world).blockTick(at[0], at[1], at[2]);
        //? if >=1.8 {
        BlockPos origin = new BlockPos(chunkX * 16, 0, chunkZ * 16);
        if (dimension.vanillaDecoration()) {
            // The game's overworld decoration with its seeding; its lakes, dungeons and structures are left out.
            // ponytail: no villages or strongholds here yet, add them with the game's MapGen classes if they matter.
            Biome biome = world.getBiome(origin.add(16, 0, 16));
            random.setSeed(world.getSeed());
            long a = random.nextLong() / 2L * 2L + 1L, b = random.nextLong() / 2L * 2L + 1L;
            random.setSeed(chunkX * a + chunkZ * b ^ world.getSeed());
            biome.decorate(world, random, origin);
            WorldEntitySpawner.performWorldGenSpawning(world, biome, origin.getX() + 8, origin.getZ() + 8, 16, 16, random);
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    BlockPos top = world.getPrecipitationHeight(origin.add(x + 8, 0, z + 8));
                    if (world.canBlockFreezeWater(top.down())) world.setBlockState(top.down(), Blocks.ICE.getDefaultState(), 2);
                    if (world.canSnowAt(top, true)) world.setBlockState(top, Blocks.SNOW_LAYER.getDefaultState(), 2);
                }
            }
        }
        //?} else {
        /*int originX = chunkX * 16, originZ = chunkZ * 16;
        if (dimension.vanillaDecoration()) {
            Biome biome = world.getBiomeGenForCoords(originX + 16, originZ + 16);
            random.setSeed(world.getSeed());
            long a = random.nextLong() / 2L * 2L + 1L, b = random.nextLong() / 2L * 2L + 1L;
            random.setSeed(chunkX * a + chunkZ * b ^ world.getSeed());
            biome.decorate(world, random, originX, originZ);
            WorldEntitySpawner.performWorldGenSpawning(world, biome, originX + 8, originZ + 8, 16, 16, random);
            for (int x = originX + 8; x < originX + 24; x++) {
                for (int z = originZ + 8; z < originZ + 24; z++) {
                    int top = world.getPrecipitationHeight(x, z);
                    if (world.isBlockFreezable(x, top - 1, z)) world.setBlock(x, top - 1, z, Blocks.ice, 0, 2);
                    if (world.canSnowAt(x, top, z, true)) world.setBlock(x, top, z, Blocks.snow_layer, 0, 2);
                }
            }
        }
        *///?}
        dimension.decorate(chunkX, chunkZ, new Writer(world));
        BlockFalling.fallInstantly = false;
    }

    //? if >=1.9 {
    @Override
    public boolean generateStructures(Chunk chunk, int x, int z) {
        return false;
    }
    //?} else if >=1.8 {
    /*@Override
    public boolean populateChunk(IChunkGenerator provider, Chunk chunk, int x, int z) {
        return false;
    }

    @Override
    public Chunk provideChunk(BlockPos pos) {
        return provideChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }
    *///?} else {
    /*@Override
    public Chunk loadChunk(int x, int z) {
        return provideChunk(x, z);
    }
    *///?}
    //? if <1.9 {

    /*/^* Before 1.9 a chunk generator is also asked what only the game's chunk cache knows. ^/
    @Override
    public boolean chunkExists(int x, int z) {
        return true;
    }

    @Override
    public boolean saveChunks(boolean all, net.minecraft.util.IProgressUpdate progress) {
        return true;
    }

    @Override
    public boolean unloadQueuedChunks() {
        return false;
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public String makeString() {
        return "GeneratedChunks";
    }

    @Override
    public int getLoadedChunkCount() {
        return 0;
    }

    @Override
    public void saveExtraData() {
    }
    *///?}

    //? if >=1.8 {
    @Override
    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
        return world.getBiome(pos).getSpawnableList(type);
    }

    @Override
    //? if >=1.11 {
    public BlockPos getNearestStructurePos(World world, String name, BlockPos pos, boolean findUnexplored) {
    //?} else {
    /*public BlockPos getStrongholdGen(World world, String name, BlockPos pos) {
    *///?}
        return null;
    }

    @Override
    public void recreateStructures(Chunk chunk, int x, int z) {
    }
    //?} else {
    /*@Override
    public List getPossibleCreatures(EnumCreatureType type, int x, int y, int z) {
        return world.getBiomeGenForCoords(x, z).getSpawnableList(type);
    }

    @Override
    public net.minecraft.world.ChunkPosition findClosestStructure(World world, String name, int x, int y, int z) {
        return null;
    }

    @Override
    public void recreateStructures(int x, int z) {
    }
    *///?}

    //? if >=1.12 {
    @Override
    public boolean isInsideStructure(World world, String name, BlockPos pos) {
        return false;
    }
    //?}

    /** The game's number for a chunk, as its maps of chunks use it. */
    static long key(int x, int z) {
        return x & 0xFFFFFFFFL | (z & 0xFFFFFFFFL) << 32;
    }

    /** Block entity data as the snapshot wrote it, which these versions mostly read the same way. */
    static NBTTagCompound parse(String snbt) {
        // The snapshot's blocks and items that the game never got are this mod's.
        snbt = snbt.replaceAll("\"minecraft:(ant|book_box|cursor|footprint|fine_item)\"", "\"infiniteportals:$1\"");
        try {
            //? if >=1.8 {
            return JsonToNBT.getTagFromJson(snbt);
            //?} else {
            /*net.minecraft.nbt.NBTBase tag = JsonToNBT.func_150315_a(snbt);
            return tag instanceof NBTTagCompound ? (NBTTagCompound) tag : null;
            *///?}
        } catch (Exception e) {
            // NBTException, which the 1.7.10 game jar does not declare, or any other text it cannot read.
            return null;
        }
    }

    private static NBTTagCompound at(NBTTagCompound tag, int x, int y, int z) {
        tag.setInteger("x", x);
        tag.setInteger("y", y);
        tag.setInteger("z", z);
        return tag;
    }

    /** The world around a chunk being decorated, for core. */
    static final class Writer implements WorldWriter {
        private final World world;

        Writer(World world) {
            this.world = world;
        }

        @Override
        public int get(int x, int y, int z) {
            //? if >=1.8 {
            return LegacyStates.id(world.getBlockState(new BlockPos(x, y, z)));
            //?} else
            /*return LegacyStates.id(world.getBlock(x, y, z), world.getBlockMetadata(x, y, z));*/
        }

        @Override
        public void set(int x, int y, int z, int state) {
            //? if >=1.8 {
            world.setBlockState(new BlockPos(x, y, z), LegacyStates.state(state), 2);
            //?} else {
            /*int key = LegacyStates.state(state);
            world.setBlock(x, y, z, Block.getBlockById(key >> 4), key & 15, 2);
            *///?}
        }

        @Override
        public int height(int x, int z, boolean noLeaves) {
            Chunk chunk = world.getChunk(x >> 4, z >> 4);
            for (int y = chunk.getTopFilledSegment() + 15; y >= 0; y--) {
                //? if >=1.8 {
                Material material = chunk.getBlockState(new BlockPos(x & 15, y, z & 15)).getMaterial();
                //?} else
                /*Material material = chunk.getBlock(x & 15, y, z & 15).getMaterial();*/
                if ((material.blocksMovement() || material.isLiquid()) && !(noLeaves && material == Material.LEAVES)) return y + 1;
            }
            return 0;
        }

        @Override
        public void blockEntity(int x, int y, int z, String snbt) {
            //? if >=1.8 {
            TileEntity entity = world.getTileEntity(new BlockPos(x, y, z));
            //?} else
            /*TileEntity entity = world.getTileEntity(x, y, z);*/
            NBTTagCompound tag = parse(snbt);
            if (entity != null && tag != null) entity.readFromNBT(at(tag, x, y, z));
        }

        @Override
        public void entity(String snbt) {
            NBTTagCompound tag = parse(snbt);
            Entity entity = tag != null ? EntityList.createEntityFromNBT(tag, world) : null;
            if (entity != null) world.spawnEntity(entity);
        }

        @Override
        public void blockTick(int x, int y, int z) {
            //? if >=1.8 {
            BlockPos pos = new BlockPos(x, y, z);
            IBlockState state = world.getBlockState(pos);
            world.scheduleUpdate(pos, state.getBlock(), 0);
            //?} else
            /*world.scheduleBlockUpdate(x, y, z, world.getBlock(x, y, z), 0);*/
        }

        @Override
        public void fluidTick(int x, int y, int z) {
            blockTick(x, y, z);
        }
    }
}
