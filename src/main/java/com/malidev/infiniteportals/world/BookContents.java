package com.malidev.infiniteportals.world;

//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;
//?}
//? if >=1.16 {
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
//?}
import java.util.Collections;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
//? if <26.1 && >=1.16 {
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
//?}
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * The snapshot's add_book_contents loot function, which filled the chests on the ships of the fleet dimension: a
 * written book "Orders" by an unreadable author with one random order. "orders" was its only content source.
 */
public final class BookContents extends LootItemConditionalFunction {
    //? if >=1.20.2 {
    private static final java.util.function.Function<String, DataResult<String>> ORDERS =
        name -> "orders".equals(name) ? DataResult.success(name) : DataResult.error(() -> "Invalid content source " + name);
    // validate() itself, which the DataFixerUpper of 1.20.4 does not have yet.
    private static final Codec<String> PROVIDER = Codec.STRING.flatXmap(ORDERS, ORDERS);
    public static final MapCodec<BookContents> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
        .and(PROVIDER.fieldOf("provider").forGetter(f -> "orders"))
        .apply(i, (conditions, provider) -> new BookContents(conditions)));
    //?} else {
    /*// Before 1.20.2 loot functions were read from JSON with Gson, as in the snapshot; before 1.16 the serializer named the function.
    //? if >=1.16 {
    public static final net.minecraft.world.level.storage.loot.Serializer<BookContents> SERIALIZER = new LootItemConditionalFunction.Serializer<BookContents>() {
    //?} else {
    public static final LootItemConditionalFunction.Serializer<BookContents> SERIALIZER =
        new LootItemConditionalFunction.Serializer<BookContents>(com.malidev.infiniteportals.Content.id("add_book_contents"), BookContents.class) {
    //?}
        @Override
        public void serialize(com.google.gson.JsonObject json, BookContents function, com.google.gson.JsonSerializationContext context) {
            super.serialize(json, function, context);
            json.addProperty("provider", "orders");
        }

        @Override
        public BookContents deserialize(com.google.gson.JsonObject json, com.google.gson.JsonDeserializationContext context, LootItemCondition[] conditions) {
            String provider = net.minecraft.util.GsonHelper.getAsString(json, "provider");
            if (!"orders".equals(provider)) throw new IllegalArgumentException("Invalid content source " + provider);
            return new BookContents(conditions);
        }
    };
    *///?}
    //? if <26.1 && >=1.20.5 {
    public static LootItemFunctionType<BookContents> TYPE;
    //?} else if <1.20.5 && >=1.16 {
    /*public static LootItemFunctionType TYPE;
    *///?}
    private static final String[] VERBS = {
        "capture", "destroy", "cut", "find", "obliterate", "discover", "observe", "reinforce", "build", "deploy", "restore", "deliver"
    };
    private static final String[] OBJECTS = {
        "cheese", "footprints", "bananas", "toeshoes", "mah brewskis", "bicycle build for two", "my canoe", "Minecraft 3D: Lost Floppies",
        "content", "those pesky modders", "license-free mappings", "those VHS", "pre-mixed coctails", "quasi-connectivity"
    };

    //? if >=26.3 {
    /*private BookContents(java.util.Optional<net.minecraft.core.Holder<LootItemCondition>> conditions) {
    *///?} else if >=1.20.2 {
    private BookContents(List<LootItemCondition> conditions) {
    //?} else {
    /*private BookContents(LootItemCondition[] conditions) {
    *///?}
        super(conditions);
    }

    //? if >=26.1 {
    /*@Override
    public MapCodec<BookContents> codec() {
        return CODEC;
    }
    *///?} else if >=1.20.5 {
    @Override
    public LootItemFunctionType<BookContents> getType() {
        return TYPE;
    }
    //?} else if >=1.16 {
    /*@Override
    public LootItemFunctionType getType() {
        return TYPE;
    }
    *///?}

    //? if >=26.4 {
    /*@Override
    protected void validateCustom(net.minecraft.world.level.storage.loot.ValidationContext context) {}
    *///?}

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        RandomSource random = context.getRandom();
        String order = VERBS[random.nextInt(VERBS.length)] + " " + ChatFormatting.OBFUSCATED + OBJECTS[random.nextInt(OBJECTS.length)];
        return written(stack, "Orders", ChatFormatting.OBFUSCATED + "Deepest Lore", Collections.singletonList(order));
    }

    /** Makes {@code stack} a written book of plain text {@code pages}, as the snapshot wrote its books. */
    public static ItemStack written(ItemStack stack, String title, String author, List<String> pages) {
        //? if >=1.20.5 {
        List<Filterable<Component>> text = new java.util.ArrayList<Filterable<Component>>();
        for (String page : pages) text.add(Filterable.passThrough((Component) Component.literal(page)));
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title), author, 0, text, true));
        //?} else {
        /*// Before 1.20.5 the book is its tag, which the snapshot wrote the same way.
        net.minecraft.nbt.CompoundTag tag = stack.getOrCreateTag();
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (String page : pages) list.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(Component.literal(page))));
        tag.put("pages", list);
        tag.putString("author", author);
        tag.putString("title", title);
        *///?}
        return stack;
    }
}
