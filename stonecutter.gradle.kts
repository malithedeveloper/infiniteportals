stonecutter active "1.21.4-fabric"

stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)
    properties { tags(version, loader) }
    constants { match(loader, "fabric", "forge", "neoforge") }
    // Each loader's entry points live in a package of their own and are left out of the other builds.
    for (other in listOf("fabric", "forge", "neoforge")) files.disable(loader != other, "com/malidev/infiniteportals/$other/")
    replacements.string(current.parsed >= "1.21.11") { replace("ResourceLocation", "Identifier") }
    // Names 1.21.2 gave to things that were already there.
    replacements.string(current.parsed < "1.21.2") { replace("TeleportTransition", "DimensionTransition") }
    replacements.string(current.parsed >= "1.16" && current.parsed < "1.21.2") { replace("import net.minecraft.util.ARGB;", "import net.minecraft.util.FastColor;") }
    replacements.string(current.parsed >= "1.16" && current.parsed < "1.21.2") { replace("ARGB.", "FastColor.ARGB32.") }
    // Before 1.16 the game had no color helpers; Argb has the few the mod uses.
    replacements.string(current.parsed < "1.16") { replace("import net.minecraft.util.ARGB;", "import com.malidev.infiniteportals.client.Argb;") }
    replacements.string(current.parsed < "1.16") { replace("ARGB.", "Argb.") }
    replacements.string(current.parsed >= "1.17" && current.parsed < "1.21.2") { replace("level.getMinY()", "level.getMinBuildHeight()") }
    replacements.string(current.parsed < "1.21.2") { replace("SkyType.OVERWORLD", "SkyType.NORMAL") }
    // Before 1.19.3 Registry held both the built-in registries and the keys of all registries. The reverse patterns
    // match nothing in the sources, which are written for a newer game.
    replacements.regex(current.parsed < "1.19.3") {
        replace("import net\\.minecraft\\.core\\.(registries\\.BuiltInRegistries|registries\\.Registries|HolderGetter);", "import net.minecraft.core.Registry;")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.19.3") {
        replace("\\bBuiltInRegistries\\.", "Registry.")
        reverse("\\bRegistry\\.(?=(BLOCK|ENTITY_TYPE|POINT_OF_INTEREST_TYPE|CHUNK_GENERATOR|REGISTRY)\\b)", "BuiltInRegistries.")
    }
    replacements.regex(current.parsed >= "1.16" && current.parsed < "1.19.3") {
        replace("\\bRegistries\\.(?!LOOT_FUNCTION_TYPE\\b)([A-Z_]+)", "Registry.\$1_REGISTRY")
        reverse("\\bRegistry\\.(?!LOOT_FUNCTION_REGISTRY\\b)([A-Z_]+)_REGISTRY\\b", "Registries.\$1")
    }
    replacements.regex(current.parsed >= "1.16" && current.parsed < "1.19.3") {
        replace("\\bRegistries\\.LOOT_FUNCTION_TYPE\\b", "Registry.LOOT_FUNCTION_REGISTRY")
        reverse("\\bRegistry\\.LOOT_FUNCTION_REGISTRY\\b", "Registries.LOOT_FUNCTION_TYPE")
    }
    replacements.string(current.parsed < "1.19.3") { replace("HolderGetter<Biome>", "Registry<Biome>") }
    // Before 1.16 the registries had no keys, and a dimension was named by its type alone; the game's own levels are
    // found through the server's level map, and a block state only tests tags.
    replacements.regex(current.parsed < "1.16") {
        replace("\\bRegistries\\.([A-Z_]+)", "Registry.\$1")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("import net\\.minecraft\\.resources\\.ResourceKey;", "import java.lang.Object;")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("\\bResourceKey<Level>", "net.minecraft.world.level.dimension.DimensionType")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("\\bLevel\\.(OVERWORLD|NETHER)\\b", "net.minecraft.world.level.dimension.DimensionType.\$1")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("\\bLevel\\.END\\b", "net.minecraft.world.level.dimension.DimensionType.THE_END")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("\\b(level|from|target)\\.dimension\\(\\)", "\$1.getDimension().getType()")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("\\.overworld\\(\\)", ".getLevel(net.minecraft.world.level.dimension.DimensionType.OVERWORLD)")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("\\.is\\((Blocks\\.\\w+|NeitherPortalBlock\\.BLOCK|this)\\)", ".getBlock().equals(\$1)")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("\\.is\\(BlockTags\\.FIRE\\)", ".getBlock().equals(net.minecraft.world.level.block.Blocks.FIRE)")
        reverse("(?!)", "")
    }
    // Before 1.15 the client named its level and vertex buffers otherwise, and set GL state through GlStateManager.
    replacements.regex(current.parsed < "1.15") {
        replace("\\bBlockAndTintGetter\\b", "BlockAndBiomeGetter")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.15") {
        replace("\\bVertexConsumer\\b", "BufferBuilder")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.15") {
        replace("\\bClientLevel\\b", "MultiPlayerLevel")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.15") {
        replace("com/mojang/blaze3d/systems/RenderSystem", "com/mojang/blaze3d/platform/GlStateManager")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.15") {
        replace("com\\.mojang\\.blaze3d\\.systems\\.RenderSystem\\b", "com.mojang.blaze3d.platform.GlStateManager")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.15") {
        replace("(?<![\\w.])RenderSystem\\.", "GlStateManager.")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.15") {
        replace("\\bnet\\.minecraft\\.nbt\\.StringTag\\.valueOf\\(", "new net.minecraft.nbt.StringTag(")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("import net\\.minecraft\\.world\\.level\\.block\\.state\\.BlockBehaviour;", "import java.lang.Object;")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("\\bBlockBehaviour\\.Properties\\b", "Block.Properties")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("\\.lightLevel\\(state -> (\\d+)\\)", ".lightLevel(\$1)")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("(?<!\\.)\\bWorldGenLevel\\b", "WorldGenRegion")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.16") {
        replace("\\b(\\w+)\\.blockPosition\\(\\)", "new net.minecraft.core.BlockPos(\$1)")
        reverse("(?!)", "")
    }
    // Before 1.17 every world started at 0, an entity was removed by a flag, and item stacks and tags had fewer helpers.
    replacements.regex(current.parsed < "1.17") {
        replace("\\blevel\\.getMinY\\(\\)", "0")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.17") {
        replace("\\.discard\\(\\)", ".remove()")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.17") {
        replace("\\.isRemoved\\(\\)", ".removed")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.17") {
        replace("\\b(\\w+)\\.is\\((Items\\.\\w+)\\)", "(\$1.getItem() == \$2)")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.17") {
        replace("\\bnet\\.minecraft\\.nbt\\.Tag\\.TAG_STRING\\b", "8")
        reverse("(?!)", "")
    }
    // The registry lookup by name was the client's alone before 1.17; registries are named in capitals, maps are not.
    replacements.regex(current.parsed < "1.17") {
        replace("(?<=\\b[A-Z_]{2,40})\\.containsKey\\(", ".keySet().contains(")
        reverse("(?!)", "")
    }
    // Before 1.18 registries handed out their values, not holders of them, and a level stem's type was a supplier.
    replacements.regex(current.parsed < "1.18") {
        replace("import net\\.minecraft\\.core\\.Holder;", "import java.lang.Object;")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.18") {
        replace("\\b(?:net\\.minecraft\\.core\\.)?Holder<([\\w.]+)>", "\$1")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.18") {
        replace("\\.getHolderOrThrow\\(", ".getOrThrow(")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.18") {
        replace("\\.getHolder\\(", ".getOptional(")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.18") {
        replace("\\.typeHolder\\(\\)", ".type()")
        reverse("(?!)", "")
    }
    // Before 1.19 the game's random was Java's, text components had classes of their own, the points of interest
    // types were constants of PoiType, and a chunk generator was made for one seed instead of getting a random state:
    // the generator keeps an unused Object in that place.
    replacements.regex(current.parsed < "1.19") {
        replace("import net\\.minecraft\\.util\\.RandomSource;", "import java.util.Random;")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.19") {
        replace("(?<!\\.)\\bRandomSource\\b", "Random")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.19") {
        replace("\\bComponent\\.literal\\(", "new net.minecraft.network.chat.TextComponent(")
        reverse("(?!)", "")
    }
    replacements.string(current.parsed < "1.19") { replace("performPrefixedCommand(", "performCommand(") }
    replacements.string(current.parsed < "1.19") { replace(".noLootTable()", ".noDrops()") }
    replacements.regex(current.parsed < "1.19") {
        replace("\\bStructureManager\\b", "StructureFeatureManager")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.19") {
        replace("\\bPoiTypes\\b", "PoiType")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.19") {
        replace("import net\\.minecraft\\.world\\.level\\.levelgen\\.RandomState;", "import java.lang.Object;")
        reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.19") {
        replace("(?<!\\.)\\bRandomState\\b", "Object")
        reverse("(?!)", "")
    }
    // 1.20.5 moved the chunk status to its own package.
    replacements.string(current.parsed < "1.20.5") { replace("net.minecraft.world.level.chunk.status.ChunkStatus", "net.minecraft.world.level.chunk.ChunkStatus") }
    replacements.string(current.parsed < "1.20.5") { replace("net/minecraft/world/level/chunk/status/ChunkStatus", "net/minecraft/world/level/chunk/ChunkStatus") }
    // Fabric's client game test API names the client's world a level in 26.1 and calls it the connection from 26.2.
    replacements.string(current.parsed >= "26.1" && current.parsed < "26.2") { replace("getClientWorld()", "getClientLevel()") }
    replacements.string(current.parsed >= "26.2") { replace("getClientWorld()", "getConnection()") }
    // 26.2 moved the vanilla entity types into a class of their own.
    replacements.string(current.parsed >= "26.2") { replace("EntityType.PIG", "net.minecraft.world.entity.EntityTypes.PIG") }
    // 26.2 hands the sun and moon colors over as the mutable vector type (SkyRendererMixin).
    replacements.string(current.parsed >= "26.2") { replace("org.joml.Vector4fc ", "org.joml.Vector4f ") }
    // 26.2 keeps the sixteen colors of a block together.
    replacements.string(current.parsed >= "26.2") { replace("Blocks.WHITE_CONCRETE", "Blocks.CONCRETE.white()") }
    replacements.string(current.parsed >= "26.2") { replace("Blocks.BLACK_CONCRETE", "Blocks.CONCRETE.black()") }
    // 26.4 moved the noise column to the world generation package and gives block sounds as keys to sound sets.
    replacements.string(current.parsed >= "26.4") { replace("net.minecraft.world.level.NoiseColumn", "net.minecraft.world.level.levelgen.NoiseColumn") }
    replacements.string(current.parsed >= "26.4") { replace("net.minecraft.world.level.block.SoundType", "net.minecraft.world.level.block.sounds.BlockSoundSets") }
    replacements.string(current.parsed >= "26.4") { replace("SoundType.", "BlockSoundSets.") }
    // 26.4 only takes command arguments of its own; Brigadier's string argument is wrapped in StringArgument.
    replacements.string(current.parsed >= "26.4") { replace("com.mojang.brigadier.arguments.StringArgumentType", "net.minecraft.commands.arguments.StringArgument") }
    replacements.string(current.parsed >= "26.4") { replace("StringArgumentType.", "StringArgument.") }
}

// One folder with every release jar, ready to upload.
tasks.register<Copy>("collectJars") {
    val version = providers.gradleProperty("mod_version").get()
    for (node in subprojects.filter { it.name != "core" }) {
        dependsOn("${node.path}:build")
        from(node.layout.buildDirectory.dir("libs")) { include("infiniteportals-*-$version.jar") }
    }
    into(layout.buildDirectory.dir("release"))
}
