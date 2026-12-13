package com.malidev.infiniteportals;

import com.google.common.collect.ImmutableSet;
import com.malidev.infiniteportals.block.AntBlock;
import com.malidev.infiniteportals.block.BookBoxBlock;
import com.malidev.infiniteportals.block.NeitherPortalBlock;
import com.malidev.infiniteportals.block.NeitherPortalBlockEntity;
import com.malidev.infiniteportals.core.Core;
//? if >=1.15 {
import com.malidev.infiniteportals.mixin.PoiTypesInvoker;
//?}
import com.malidev.infiniteportals.world.BookContents;
import com.malidev.infiniteportals.world.GeneratedBiomeSource;
import com.malidev.infiniteportals.world.GeneratedChunkGenerator;
//? if <1.16 {
/*import com.malidev.infiniteportals.world.SnapshotBiomes;
*///?}
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntityType;
//? if <26.1 && >=1.16 {
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
//?}

/** What the mod adds to the game's registries. Each loader hands these to its registries when it allows it. */
public final class Content {
    private Content() {}

    /** One loader's way to put a value into a registry; it may ignore entries for registries it is not filling now. */
    public interface Registrar {
        //? if >=1.16 {
        <T> void register(ResourceKey<? extends Registry<T>> registry, ResourceLocation id, Supplier<T> value);
        //?} else {
        /*// Before 1.16 registries had no keys; each stands for itself.
        <T> void register(Registry<T> registry, ResourceLocation id, Supplier<T> value);
        *///?}
    }

    public static ResourceLocation id(String path) {
        return id(Core.MOD_ID, path);
    }

    // Before 1.21 these were the constructors.
    public static ResourceLocation id(String namespace, String path) {
        //? if >=1.21 {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
        //?} else {
        /*return new ResourceLocation(namespace, path);
        *///?}
    }

    public static ResourceLocation parse(String id) {
        //? if >=1.21 {
        return ResourceLocation.parse(id);
        //?} else {
        /*return new ResourceLocation(id);
        *///?}
    }

    //? if <1.16 {
    /*private static boolean lootRegistered;
    *///?}

    /** The snapshot's count of a player's changes of dimension, and the advancement it led to. */
    public static final ResourceLocation CHANGE_DIMENSION = id("change_dimension");
    private static final ResourceLocation ALMOST_THERE = id("minecraft", "adventure/almost_there");

    /** The snapshot's other blocks and items. The book box is left out by Infinite Portals Addon. */
    public static Block ant, bookBox, cursor;
    public static Item bookBoxItem, cursorItem;

    /**
     * Everything, each entry after those it is made of. {@code blockEntityType} builds the portal's
     * block entity type the way the loader can (the game's own constructor is not public everywhere).
     */
    public static void register(Registrar registrar, Function<Block, BlockEntityType<NeitherPortalBlockEntity>> blockEntityType) {
        ResourceLocation portal = id("neither_portal");
        registrar.register(Registries.BLOCK, portal, () -> NeitherPortalBlock.BLOCK = new NeitherPortalBlock(block("neither_portal", NeitherPortalBlock.portalProperties())));
        registrar.register(Registries.BLOCK_ENTITY_TYPE, portal, () -> NeitherPortalBlockEntity.TYPE = blockEntityType.apply(NeitherPortalBlock.BLOCK));
        // The snapshot's ant, cursor and box of infinite books, and its two items that did nothing. None has a recipe.
        registrar.register(Registries.BLOCK, id("ant"), () -> ant = new AntBlock(block("ant", antProperties())));
        registrar.register(Registries.BLOCK, id("cursor"), () -> cursor = new Block(block("cursor", cursorProperties())));
        registrar.register(Registries.ITEM, id("cursor"), () -> cursorItem = new BlockItem(cursor, blockItem("cursor")
            //? if <1.19.3 {
            /*.tab(net.minecraft.world.item.CreativeModeTab.TAB_DECORATIONS)
            *///?}
        ));
        bookBox(registrar);
        registrar.register(Registries.ITEM, id("footprint"), () -> new Item(item("footprint")));
        registrar.register(Registries.ITEM, id("fine_item"), () -> new Item(item("fine_item")));
        registrar.register(Registries.CUSTOM_STAT, CHANGE_DIMENSION, () -> CHANGE_DIMENSION);
        // Before 1.20.5 these registries hold whole codecs, not map codecs. Before 1.16 there were neither codecs nor
        // biomes in data, and loot functions were kept apart from the registries.
        //? if >=1.20.5 {
        registrar.register(Registries.CHUNK_GENERATOR, id("generated"), () -> GeneratedChunkGenerator.CODEC);
        registrar.register(Registries.BIOME_SOURCE, id("generated"), () -> GeneratedBiomeSource.CODEC);
        //?} else if >=1.16 {
        /*registrar.register(Registries.CHUNK_GENERATOR, id("generated"), () -> GeneratedChunkGenerator.CODEC.codec());
        registrar.register(Registries.BIOME_SOURCE, id("generated"), () -> GeneratedBiomeSource.CODEC.codec());
        *///?} else {
        /*registrar.register(Registries.BIOME, parse("minecraft:between"), SnapshotBiomes::between);
        registrar.register(Registries.BIOME, parse("minecraft:shapes"), SnapshotBiomes::shapes);
        registrar.register(Registries.BIOME, parse("minecraft:busy"), SnapshotBiomes::busy);
        *///?}
        //? if <1.19.3 {
        /*// The slots for the snapshot's generated biomes; from 1.19.3 they are data.
        for (int slot = 0; slot < com.malidev.infiniteportals.world.GeneratedBiomes.SLOTS; slot++) {
            int s = slot;
            registrar.register(Registries.BIOME, com.malidev.infiniteportals.world.GeneratedBiomes.id(s), () -> com.malidev.infiniteportals.world.GeneratedBiomes.plains(s));
        }
        *///?}
        //? if >=26.1 {
        /*registrar.register(Registries.LOOT_FUNCTION_TYPE, id("add_book_contents"), () -> BookContents.CODEC);
        *///?} else if <1.16 {
        /*// Forge calls this once for each of its registries; the game's list of loot functions takes the function once.
        if (!lootRegistered) {
            lootRegistered = true;
            net.minecraft.world.level.storage.loot.functions.LootItemFunctions.register(BookContents.SERIALIZER);
        }
        *///?} else if >=1.20.5 {
        registrar.register(Registries.LOOT_FUNCTION_TYPE, id("add_book_contents"), () -> BookContents.TYPE = new LootItemFunctionType<>(BookContents.CODEC));
        //?} else if >=1.20.2 {
        /*registrar.register(Registries.LOOT_FUNCTION_TYPE, id("add_book_contents"), () -> BookContents.TYPE = new LootItemFunctionType(BookContents.CODEC.codec()));
        *///?} else {
        /*registrar.register(Registries.LOOT_FUNCTION_TYPE, id("add_book_contents"), () -> BookContents.TYPE = new LootItemFunctionType(BookContents.SERIALIZER));
        *///?}
    }

    /** Kept apart so that Infinite Portals Addon can leave the book box out. */
    public static void bookBox(Registrar registrar) {
        registrar.register(Registries.BLOCK, id("book_box"), () -> bookBox = new BookBoxBlock(block("book_box", bookBoxProperties())));
        registrar.register(Registries.ITEM, id("book_box"), () -> bookBoxItem = new BlockItem(bookBox, blockItem("book_box")
            //? if <1.19.3 {
            /*.tab(net.minecraft.world.item.CreativeModeTab.TAB_BUILDING_BLOCKS)
            *///?}
        ));
    }

    // From 1.21.2 block and item properties carry the id they will be registered under, and a block's item is named
    // as its block only when told.
    private static BlockBehaviour.Properties block(String name, BlockBehaviour.Properties properties) {
        //? if >=1.21.2 {
        return properties.setId(ResourceKey.create(Registries.BLOCK, id(name)));
        //?} else {
        /*return properties;
        *///?}
    }

    private static Item.Properties item(String name) {
        //? if >=1.21.2 {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
        //?} else {
        /*return new Item.Properties();
        *///?}
    }

    private static Item.Properties blockItem(String name) {
        //? if >=1.21.2 {
        return item(name).useBlockDescriptionPrefix();
        //?} else {
        /*return item(name);
        *///?}
    }

    // The snapshot's properties. Before 1.20 a block's material carried its map color, what pushes it and what mines
    // it; before 1.16 the setters for sound, strength alone and drops were protected.
    private static BlockBehaviour.Properties antProperties() {
        //? if >=1.20 {
        return BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.METAL).sound(SoundType.WET_GRASS).strength(-1.0F, 3600000.0F).noLootTable()
            //? if >=26.3 {
            /*.pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE);
            *///?} else {
            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK);
            //?}
        //?} else if >=1.16 {
        /*return BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.HEAVY_METAL).sound(SoundType.WET_GRASS).strength(-1.0F, 3600000.0F).noLootTable();
        *///?} else {
        /*com.malidev.infiniteportals.mixin.BlockPropertiesInvoker properties = (com.malidev.infiniteportals.mixin.BlockPropertiesInvoker) (Object)
            BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.HEAVY_METAL).strength(-1.0F, 3600000.0F);
        properties.infiniteportals$sound(SoundType.WET_GRASS);
        return properties.infiniteportals$noDrops();
        *///?}
    }

    private static BlockBehaviour.Properties bookBoxProperties() {
        //? if >=1.20 {
        return BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.WOOD)
            .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS).strength(1.5F).sound(SoundType.WOOD).ignitedByLava();
        //?} else if >=1.16 {
        /*return BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.WOOD).strength(1.5F).sound(SoundType.WOOD);
        *///?} else {
        /*com.malidev.infiniteportals.mixin.BlockPropertiesInvoker properties = (com.malidev.infiniteportals.mixin.BlockPropertiesInvoker) (Object)
            BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.WOOD);
        properties.infiniteportals$strength(1.5F);
        return properties.infiniteportals$sound(SoundType.WOOD);
        *///?}
    }

    private static BlockBehaviour.Properties cursorProperties() {
        //? if >=1.20 {
        return BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_GREEN)
            .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(1.8F);
        //?} else if >=1.16 {
        /*return BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.STONE, net.minecraft.world.item.DyeColor.GREEN).requiresCorrectToolForDrops().strength(1.8F);
        *///?} else {
        /*com.malidev.infiniteportals.mixin.BlockPropertiesInvoker properties = (com.malidev.infiniteportals.mixin.BlockPropertiesInvoker) (Object)
            BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.STONE, net.minecraft.world.item.DyeColor.GREEN);
        return properties.infiniteportals$strength(1.8F);
        *///?}
    }

    //? if >=1.19.3 {
    /** From 1.19.3 the loaders fill the creative tabs. The snapshot's decorations tab is gone; its cursor is a colored block. */
    public static void fillTab(Object tab, java.util.function.Consumer<ItemLike> entries) {
        if (tab == net.minecraft.world.item.CreativeModeTabs.BUILDING_BLOCKS && bookBoxItem != null) entries.accept(bookBoxItem);
        if (tab == net.minecraft.world.item.CreativeModeTabs.COLORED_BLOCKS) entries.accept(cursorItem);
    }
    //?}

    /** The snapshot counted each change of dimension; at the billionth its advancement "Almost there" was the player's. */
    public static void changedDimension(ServerPlayer player, MinecraftServer server) {
        Stat<ResourceLocation> stat = Stats.CUSTOM.get(CHANGE_DIMENSION);
        player.awardStat(stat);
        if (player.getStats().getValue(stat) != 1_000_000_000) return;
        //? if >=1.20.2 {
        net.minecraft.advancements.AdvancementHolder advancement = server.getAdvancements().get(ALMOST_THERE);
        //?} else {
        /*net.minecraft.advancements.Advancement advancement = server.getAdvancements().getAdvancement(ALMOST_THERE);
        *///?}
        if (advancement != null) player.getAdvancements().award(advancement, "count");
    }

    /** Fabric's way: straight into the game's registries, which are open while mods initialize. */
    public static final Registrar DIRECT = new Registrar() {
        @Override
        @SuppressWarnings("unchecked")
        //? if >=1.16 {
        public <T> void register(ResourceKey<? extends Registry<T>> registry, ResourceLocation id, Supplier<T> value) {
        //?} else {
        /*public <T> void register(Registry<T> registry, ResourceLocation id, Supplier<T> value) {
        *///?}
            //? if >=1.21.2 {
            Registry.register((Registry<T>) BuiltInRegistries.REGISTRY.getValueOrThrow((ResourceKey) registry), id, value.get());
            //?} else if >=1.19.3 {
            /*Registry.register((Registry<T>) BuiltInRegistries.REGISTRY.getOrThrow((ResourceKey) registry), id, value.get());
            *///?} else if >=1.16 {
            /*// Before 1.19.3 the registries of world generation were kept apart.
            Registry<T> target = (Registry<T>) BuiltInRegistries.REGISTRY.get((ResourceKey) registry);
            if (target == null) target = (Registry<T>) net.minecraft.data.BuiltinRegistries.REGISTRY.get((ResourceKey) registry);
            Registry.register(target, id, value.get());
            *///?} else {
            /*Registry.register(registry, id, value.get());
            *///?}
        }
    };

    /**
     * Run once the registries are filled. Neither portal blocks count as nether portals when the game looks for an exit
     * portal, as in the snapshot. The game makes its own custom stats as it registers them, so the stats screen lists them.
     */
    public static void setup() {
        Stats.CUSTOM.get(CHANGE_DIMENSION, StatFormatter.DEFAULT);
        //? if >=26.4 {
        /*PoiTypesInvoker.infiniteportals$registerBlockStates(PoiTypes.NETHER_PORTAL,
        *///?} else if >=1.21.2 {
        PoiTypesInvoker.infiniteportals$registerBlockStates(BuiltInRegistries.POINT_OF_INTEREST_TYPE.getOrThrow(PoiTypes.NETHER_PORTAL),
        //?} else if >=1.19.3 {
        /*PoiTypesInvoker.infiniteportals$registerBlockStates(BuiltInRegistries.POINT_OF_INTEREST_TYPE.getHolderOrThrow(PoiTypes.NETHER_PORTAL),
        *///?}
        //? if >=1.19.3 {
            ImmutableSet.copyOf(NeitherPortalBlock.BLOCK.getStateDefinition().getPossibleStates()));
        //?} else {
        /*// The game's registerBlockStates, for states the type does not list. Before 1.15 the exit portal search looked
        // at blocks, not points of interest (see PortalForcerMixin).
        //? if >=1.15 {
        //? if >=1.19 {
        net.minecraft.core.Holder<net.minecraft.world.entity.ai.village.poi.PoiType> type = BuiltInRegistries.POINT_OF_INTEREST_TYPE.getHolderOrThrow(PoiTypes.NETHER_PORTAL);
        //?} else {
        net.minecraft.world.entity.ai.village.poi.PoiType type = PoiTypes.NETHER_PORTAL;
        //?}
        for (net.minecraft.world.level.block.state.BlockState state : NeitherPortalBlock.BLOCK.getStateDefinition().getPossibleStates()) {
            //? if forge && >=1.19 {
            Object value = type.value();
            //?} else {
            Object value = type;
            //?}
            if (PoiTypesInvoker.infiniteportals$typeByState().put(state, value) != null)
                throw new IllegalStateException(String.format(java.util.Locale.ROOT, "%s is defined in more than one PoI type", state));
        }
        //?}
        *///?}
        com.malidev.infiniteportals.world.NewerBlocks.add();
    }
}
