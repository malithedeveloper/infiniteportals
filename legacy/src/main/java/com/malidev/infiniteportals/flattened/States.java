package com.malidev.infiniteportals.flattened;

import com.malidev.infiniteportals.core.gen.BlockStates;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.arguments.BlockStateParser;
import net.minecraft.init.Blocks;
import net.minecraft.state.IProperty;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Core's block state numbers as blocks of 1.13.2, and back. 1.13 names blocks as the snapshot does, but no data fixer
 * takes the snapshot's newer names back: a block 1.13 lacks becomes the closest one it has, by the renames below, and
 * stone where there is none.
 */
final class States {
    private static final List<String> SIDES = Arrays.asList("north", "east", "south", "west");
    private static volatile IBlockState[] states = new IBlockState[0];
    /** The snapshot state each block came from, so that core reads back what it wrote. */
    private static final Map<IBlockState, Integer> IDS = new ConcurrentHashMap<IBlockState, Integer>();

    private States() {}

    /** The block for a state number of core. Parsed once per number; chunks are made on several threads. */
    static IBlockState state(int id) {
        IBlockState[] known = states;
        if (id < known.length && known[id] != null) return known[id];
        synchronized (States.class) {
            known = states;
            if (id >= known.length) known = Arrays.copyOf(known, Math.max(id + 1, known.length * 2));
            if (known[id] == null) {
                IBlockState state = parse(BlockStates.name(id));
                IDS.putIfAbsent(state, id);
                known[id] = state;
            }
            states = known;
            return known[id];
        }
    }

    /** Core's number for a block of the game: the snapshot state that became it, else the block's own name. */
    static int id(IBlockState state) {
        Integer id = IDS.get(state);
        return id != null ? id : BlockStates.id(BlockStateParser.toString(state, null));
    }

    /** The first block of {@link #names} 1.13 has, with the properties it knows. */
    private static IBlockState parse(String snapshot) {
        int bracket = snapshot.indexOf('[');
        String name = bracket < 0 ? snapshot : snapshot.substring(0, bracket);
        for (String each : names(name)) {
            ResourceLocation key = new ResourceLocation(each);
            if (!ForgeRegistries.BLOCKS.containsKey(key)) continue;
            Block block = ForgeRegistries.BLOCKS.getValue(key);
            IBlockState state = block.getDefaultState();
            if (bracket < 0) return state;
            for (String pair : snapshot.substring(bracket + 1, snapshot.length() - 1).split(",")) {
                int equals = pair.indexOf('=');
                String property = pair.substring(0, equals), value = pair.substring(equals + 1);
                // A wall of the snapshot had a low or tall side where 1.13 has a side or none.
                if (each.endsWith("_wall") && SIDES.contains(property)) value = Boolean.toString(!"none".equals(value));
                IProperty<?> found = block.getStateContainer().getProperty(property);
                if (found != null) state = with(state, found, value);
            }
            return state;
        }
        return Blocks.STONE.getDefaultState();
    }

    private static <T extends Comparable<T>> IBlockState with(IBlockState state, IProperty<T> property, String value) {
        Optional<T> parsed = property.parseValue(value);
        return parsed.isPresent() ? state.with(property, parsed.get()) : state;
    }

    /** The block name and the names of blocks to show in its place, best first. */
    static List<String> names(String name) {
        List<String> names = new ArrayList<String>();
        String path = name.substring(name.indexOf(':') + 1);
        // The snapshot's blocks that the game never got are this mod's.
        if (name.equals("minecraft:ant") || name.equals("minecraft:book_box") || name.equals("minecraft:cursor")) names.add("infiniteportals:" + path);
        names.add(name);
        // As the 1.15 port does, the nether woods become oak.
        if (path.contains("crimson_") || path.contains("warped_")) {
            path = path.replace("crimson_", "oak_").replace("warped_", "oak_").replace("oak_stem", "oak_log").replace("oak_hyphae", "oak_wood");
            names.add("minecraft:" + path);
        }
        // Before 1.14 signs were oak only, and the smooth stone slab was the stone slab.
        if (path.endsWith("_wall_sign")) names.add("minecraft:wall_sign");
        else if (path.endsWith("_sign")) names.add("minecraft:sign");
        if (path.equals("smooth_stone_slab")) names.add("minecraft:stone_slab");
        // Slabs, stairs and walls of stones that had none become the stone itself.
        for (String kind : new String[]{"_slab", "_stairs", "_wall"}) {
            if (!path.endsWith(kind)) continue;
            String base = path.substring(0, path.length() - kind.length());
            names.add("minecraft:" + base);
            names.add("minecraft:" + base + "s");
        }
        return names;
    }
}
