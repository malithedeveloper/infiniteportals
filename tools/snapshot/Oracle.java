import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.math.Vector3f;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimHash;
import net.minecraft.world.level.dimension.Dimension;
import net.minecraft.world.level.dimension.DimensionGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.ChunkGeneratorSettings;
import net.minecraft.world.level.levelgen.NetherGeneratorSettings;
import net.minecraft.world.level.levelgen.OverworldGeneratorSettings;
import net.minecraft.world.level.levelgen.TheEndGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldgenRandom;

/**
 * Runs the snapshot's own code and prints what it produced, as JSON, for the port's tests to compare against.
 *
 *   hash TEXT...         the dimension id of each text
 *   dimension ID...      every value a generated dimension draws from its id
 *   lists                the block and biome lists the generators pick from, in the snapshot's order
 */
@SuppressWarnings("unchecked")
public class Oracle {
    public static void main(String[] args) throws Exception {
        // The bootstrap sends System.out through the logger; the JSON goes to the real stream.
        java.io.PrintStream stdout = System.out;
        SharedConstants.IS_RUNNING_IN_IDE = false;
        Bootstrap.bootStrap();
        JsonElement out;
        switch (args[0]) {
            case "hash": {
                JsonObject o = new JsonObject();
                for (int i = 1; i < args.length; i++) o.addProperty(args[i], DimHash.getHash(args[i]));
                out = o;
                break;
            }
            case "dimension": {
                JsonArray a = new JsonArray();
                for (int i = 1; i < args.length; i++) a.add(dimension(Integer.parseInt(args[i])));
                out = a;
                break;
            }
            case "lists": {
                JsonObject o = new JsonObject();
                o.add("ground_blocks", states(OverworldGeneratorSettings.GROUND_BLOCKS));
                o.add("safe_blocks", states(OverworldGeneratorSettings.SAFE_BLOCKS));
                JsonArray biomes = new JsonArray();
                for (Biome biome : (List<Biome>) get(null, Biomes.class, "VANILLA_BIOMES")) biomes.add(Registry.BIOME.getKey(biome).toString());
                o.add("vanilla_biomes", biomes);
                JsonObject ids = new JsonObject();
                for (net.minecraft.resources.ResourceLocation key : Registry.BIOME.keySet()) ids.addProperty(key.toString(), Registry.BIOME.getId(Registry.BIOME.get(key)));
                o.add("biome_ids", ids);
                out = o;
                break;
            }
            case "invalidbook": {
                // The single page the snapshot reads from a written book whose tag is missing or invalid.
                net.minecraft.world.item.ItemStack book = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WRITTEN_BOOK);
                net.minecraft.util.BookAccess access = net.minecraft.util.BookAccess.fromItem(book);
                JsonObject o = new JsonObject();
                o.addProperty("pages", access.getPageCount());
                o.addProperty("text", access.getPage(0).getString());
                o.addProperty("hash", DimHash.getHash(access.getPage(0).getString()));
                out = o;
                break;
            }
            case "ids": {
                // Block state and entity type numbers pick a generated dimension's tints; newer versions number them differently.
                JsonObject o = new JsonObject();
                JsonArray states = new JsonArray();
                for (net.minecraft.world.level.block.state.BlockState state : net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY) {
                    if (net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY.getId(state) != states.size()) throw new IllegalStateException("gap in block state ids");
                    states.add(net.minecraft.commands.arguments.blocks.BlockStateParser.serialize(state));
                }
                o.add("block_states", states);
                JsonArray entities = new JsonArray();
                for (int id = 0; id < Registry.ENTITY_TYPE.keySet().size(); id++) entities.add(Registry.ENTITY_TYPE.getKey(Registry.ENTITY_TYPE.byId(id)).toString());
                o.add("entity_types", entities);
                out = o;
                break;
            }
            default:
                throw new IllegalArgumentException(args[0]);
        }
        stdout.println(new GsonBuilder().setPrettyPrinting().serializeSpecialFloatingPointValues().create().toJson(out));
        System.exit(0);
    }

    static JsonObject dimension(int id) throws Exception {
        JsonObject o = new JsonObject();
        DimensionType type = DimensionGenerator.perform(id);
        o.addProperty("id", id);
        o.addProperty("zoomer", type.getBiomeZoomer().getClass().getSimpleName());
        o.addProperty("skylight", type.hasSkyLight());
        Dimension d = type.create(null);
        o.addProperty("class", d.getClass().getName());
        o.add("brightness", floats((float[]) get(d, Dimension.class, "brightnessRamp")));
        o.addProperty("ultraWarm", (Boolean) get(d, Dimension.class, "ultraWarm"));
        o.addProperty("hasCeiling", (Boolean) get(d, Dimension.class, "hasCeiling"));
        if (!d.getClass().getName().endsWith("GeneratedDimension")) return o;
        for (String name : new String[]{"fixedTime", "fixedTimeValue", "ticksPerDay", "naturalDimension", "endSky", "foggy", "sunSize", "moonSize", "cloudHeight"}) {
            o.add(name, value(get(d, d.getClass(), name)));
        }
        for (String name : new String[]{"fogA", "fogB", "sunTint", "moonTint"}) o.add(name, value(get(d, d.getClass(), name)));
        Map<Direction, Float> shade = (Map<Direction, Float>) get(d, d.getClass(), "customShade");
        if (shade == null) o.add("customShade", JsonNull.INSTANCE);
        else {
            JsonArray a = new JsonArray();
            for (Direction direction : Direction.values()) a.add(shade.get(direction));
            o.add("customShade", a);
        }
        o.add("lightmapNoise", value(get(d, d.getClass(), "lightmapNoise")));
        o.add("tintVariants", value(get(d, d.getClass(), "tintVariants")));

        // The generator is made lazily from values its supplier captured: the level, the biome source and a seed.
        Supplier<?> provider = (Supplier<?>) get(d, d.getClass(), "generatorProvider");
        Object level = null;
        BiomeSource source = null;
        Integer seed = null;
        for (Field field : provider.getClass().getDeclaredFields()) {
            field.setAccessible(true);
            Object value = field.get(provider);
            if (value instanceof BiomeSource) source = (BiomeSource) value;
            else if (value instanceof Integer) seed = (Integer) value;
        }
        JsonObject generator = new JsonObject();
        ChunkGeneratorSettings settings;
        // The three lambdas are numbered in source order: surface, caves, floating islands.
        int kind = lambdaIndex(provider);
        if (kind == 0) settings = new OverworldGeneratorSettings(new WorldgenRandom(seed));
        else if (kind == 1) settings = new NetherGeneratorSettings(new WorldgenRandom(seed));
        else settings = new TheEndGeneratorSettings(new WorldgenRandom(seed));
        generator.addProperty("type", kind == 0 ? "surface" : kind == 1 ? "caves" : "floating_islands");
        generator.addProperty("seed", seed);
        generator.addProperty("defaultBlock", state(settings.getDefaultBlock()));
        generator.addProperty("defaultFluid", state(settings.getDefaultFluid()));
        if (settings instanceof OverworldGeneratorSettings) {
            generator.addProperty("seaLevel", (Integer) get(settings, OverworldGeneratorSettings.class, "seaLevel"));
            generator.addProperty("biomeSize", ((OverworldGeneratorSettings) settings).getBiomeSize());
            generator.addProperty("riverSize", ((OverworldGeneratorSettings) settings).getRiverSize());
        }
        o.add("generator", generator);

        Map<Biome, List<Biome.ClimateParameters>> points = (Map<Biome, List<Biome.ClimateParameters>>) get(source, source.getClass(), "biomePoints");
        JsonArray biomes = new JsonArray();
        for (Map.Entry<Biome, List<Biome.ClimateParameters>> e : points.entrySet()) {
            JsonObject b = new JsonObject();
            b.addProperty("id", Registry.BIOME.getId(e.getKey()));
            b.addProperty("name", Registry.BIOME.getKey(e.getKey()).toString());
            JsonArray climates = new JsonArray();
            for (Biome.ClimateParameters c : e.getValue()) {
                JsonArray p = new JsonArray();
                for (String n : new String[]{"temperature", "humidity", "altitude", "weirdness", "weight"}) p.add((Float) get(c, c.getClass(), n));
                climates.add(p);
            }
            b.add("climate", climates);
            biomes.add(b);
        }
        o.add("biomes", biomes);
        return o;
    }

    /**
     * Which of the three generators a supplier makes. Each one calls ChunkGeneratorType.X.create(level, ...);
     * with no level the generator's constructor fails, and the stack trace names it.
     */
    static int lambdaIndex(Object lambda) {
        try {
            ((Supplier<?>) lambda).get();
        } catch (Throwable t) {
            for (Throwable c = t; c != null; c = c.getCause()) {
                for (StackTraceElement e : c.getStackTrace()) {
                    String cls = e.getClassName();
                    if (cls.endsWith("OverworldLevelSource")) return 0;
                    if (cls.endsWith("NetherLevelSource")) return 1;
                    if (cls.endsWith("TheEndLevelSource")) return 2;
                }
            }
            throw new IllegalStateException("unknown generator for " + lambda.getClass().getName(), t);
        }
        throw new IllegalStateException("generator built without a level: " + lambda.getClass().getName());
    }

    static Object get(Object target, Class<?> owner, String name) throws Exception {
        for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(owner.getName() + "." + name);
    }

    static JsonElement value(Object v) {
        if (v == null) return JsonNull.INSTANCE;
        if (v instanceof Boolean) return new JsonPrimitive((Boolean) v);
        if (v instanceof Number) return new JsonPrimitive((Number) v);
        if (v instanceof Vector3f) {
            Vector3f f = (Vector3f) v;
            JsonArray a = new JsonArray();
            a.add(f.x());
            a.add(f.y());
            a.add(f.z());
            return a;
        }
        if (v instanceof net.minecraft.world.phys.Vec3) {
            net.minecraft.world.phys.Vec3 f = (net.minecraft.world.phys.Vec3) v;
            JsonArray a = new JsonArray();
            a.add(f.x);
            a.add(f.y);
            a.add(f.z);
            return a;
        }
        if (v instanceof Object[]) {
            JsonArray a = new JsonArray();
            for (Object e : (Object[]) v) a.add(value(e));
            return a;
        }
        throw new IllegalArgumentException(v.getClass().getName());
    }

    static JsonArray floats(float[] values) {
        JsonArray a = new JsonArray();
        for (float f : values) a.add(f);
        return a;
    }

    static String state(BlockState state) {
        return net.minecraft.commands.arguments.blocks.BlockStateParser.serialize(state);
    }

    static JsonArray states(List<BlockState> states) {
        JsonArray a = new JsonArray();
        for (BlockState s : states) a.add(state(s));
        return a;
    }
}
