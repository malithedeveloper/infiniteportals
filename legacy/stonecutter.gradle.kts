stonecutter active "1.12.2-forge"

stonecutter parameters {
    properties { tags(current.version) }
    // Forge 1.7.10 still had its loader under the old cpw package.
    replacements.string(current.parsed < "1.8") { replace("net.minecraftforge.fml.", "cpw.mods.fml.") }
    // Names the mappings of 1.12 changed.
    replacements.regex(current.parsed >= "1.9" && current.parsed < "1.12") {
        replace("net\\.minecraft\\.world\\.gen\\.IChunkGenerator", "net.minecraft.world.chunk.IChunkGenerator"); reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.9") {
        replace("net\\.minecraft\\.world\\.gen\\.IChunkGenerator", "net.minecraft.world.chunk.IChunkProvider"); reverse("(?!)", "")
    }
    replacements.regex(current.parsed < "1.12") { replace("\\bsetTranslationKey\\(", "setUnlocalizedName("); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.12") { replace("\\bonEntityCollision\\(", "onEntityCollidedWithBlock("); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.12") { replace("\\.getChunk\\(", ".getChunkFromChunkCoords("); reverse("(?!)", "") }
    // And those of 1.11.
    replacements.regex(current.parsed < "1.11") { replace("\\.getWorld\\(", ".worldServerForDimension("); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.11") { replace("\\(EntityItem\\) (\\w+)\\)\\.getItem\\(\\)", "(EntityItem) $1).getEntityItem()"); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.11") { replace("\\bgenerateChunk\\(", "provideChunk("); reverse("(?!)", "") }
    // And those of 1.10.
    replacements.regex(current.parsed < "1.10") { replace("\\b(entity|super)\\.world\\b", "$1.worldObj"); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.10") { replace("\\bmc\\.world\\b", "mc.theWorld"); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.10") { replace("\\bmc\\.player\\b", "mc.thePlayer"); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.10") { replace("\\.spawnEntity\\(", ".spawnEntityInWorld("); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.10") { replace("public String getName\\(\\)", "public String getCommandName()"); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.10") { replace("\\bgetUsage\\(", "getCommandUsage("); reverse("(?!)", "") }
    // And those of 1.9, which moved and renamed much.
    for ((from, to) in listOf(
        "net\\.minecraft\\.util\\.math\\.ChunkPos\\b" to "net.minecraft.world.ChunkCoordIntPair",
        "net\\.minecraft\\.util\\.(math|text)\\.(?!ChunkPos)" to "net.minecraft.util.",
        "net\\.minecraft\\.network\\.play\\.server\\.SPacketUpdateTileEntity\\b" to "net.minecraft.network.play.server.S35PacketUpdateTileEntity",
        "\\bSPacketUpdateTileEntity\\b" to "S35PacketUpdateTileEntity",
        "\\bVec3d\\b" to "Vec3",
        "\\bITextComponent\\b" to "IChatComponent",
        "\\bBiome\\b" to "BiomeGenBase",
        "\\bBiomeProvider\\b" to "WorldChunkManager",
        "\\bWorldEntitySpawner\\b" to "SpawnerAnimals",
        "\\bItemWrittenBook\\b" to "ItemEditableBook",
        "\\bIChunkGenerator\\b" to "IChunkProvider",
        "\\bBlock\\.REGISTRY\\b" to "Block.blockRegistry",
        "\\.changeDimension\\(" to ".travelToDimension(",
        "(?<!event\\.)\\bgetDimension\\(\\)" to "getDimensionId()",
        "\\bevent\\.getDimension\\(\\)" to "event.dimension",
        "\\bevent\\.getManager\\(\\)" to "event.manager",
        "\\bevent\\.getEntity\\(\\)" to "event.entity",
        "\\bworld\\.getBiome\\(" to "world.getBiomeGenForCoords(",
        "getBiomeProvider\\(\\)\\.getBiomes\\(" to "getWorldChunkManager().getBiomeGenAt(",
        "\\.connection\\.setPlayerLocation\\(" to ".playerNetServerHandler.setPlayerLocation(",
        "\\bentity\\.getServer\\(\\)" to "net.minecraft.server.MinecraftServer.getServer()",
    )) replacements.regex(current.parsed < "1.9") { replace(from, to); reverse("(?!)", "") }
    // And those of 1.8; what 1.7 lacks, block positions and states, has its own branches in the code.
    replacements.regex(current.parsed < "1.8") { replace("(?<!event\\.)\\bgetDimension(Id)?\\(\\)", "dimensionId"); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.8") { replace("\\bnew Vec3d?\\(", "Vec3.createVectorHelper("); reverse("(?!)", "") }
    // Forge 1.7.10 posts the events of its loader, ticks and connections among them, on a bus of their own; the mod
    // listens to no other events there.
    replacements.regex(current.parsed < "1.8") {
        replace("\\bMinecraftForge\\.EVENT_BUS\\.register\\(", "cpw.mods.fml.common.FMLCommonHandler.instance().bus().register("); reverse("(?!)", "")
    }
    for ((from, to) in listOf(
        "\\bCreativeTabs\\.BUILDING_BLOCKS\\b" to "CreativeTabs.tabBlock",
        "\\bCreativeTabs\\.DECORATIONS\\b" to "CreativeTabs.tabDecorations",
        "\\bTextComponentTranslation\\b" to "ChatComponentTranslation",
        "\\.addStat\\(([\\w.]+)\\)" to ".triggerAchievement($1)",
    )) replacements.regex(current.parsed < "1.9") { replace(from, to); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.12") { replace("\\bEnumFacing\\.byHorizontalIndex\\(", "EnumFacing.getHorizontal("); reverse("(?!)", "") }
    replacements.regex(current.parsed < "1.8") { replace("\\.readStat\\(", ".writeStat("); reverse("(?!)", "") }
    // In 1.8 a block state had no material yet; 1.7 has no states, and its code its own branch.
    replacements.regex(current.parsed >= "1.8" && current.parsed < "1.9") { replace("\\.getMaterial\\(\\)", ".getBlock().getMaterial()"); reverse("(?!)", "") }
    // Their blocks and items were named in lower case.
    for (name in listOf("Blocks.PORTAL", "Blocks.OBSIDIAN", "Blocks.AIR", "Blocks.FIRE", "Blocks.ICE", "Blocks.SNOW_LAYER", "Items.WRITTEN_BOOK", "Items.WRITABLE_BOOK",
            "Items.FLINT_AND_STEEL", "Material.AIR", "Material.LEAVES", "Material.IRON", "Material.WOOD", "Material.ROCK")) {
        replacements.regex(current.parsed < "1.9") { replace("\\b" + Regex.escape(name) + "\\b", name.lowercase().replaceFirstChar { it.uppercase() }); reverse("(?!)", "") }
    }
}

// One folder with every release jar, next to the main build's.
tasks.register<Copy>("collectJars") {
    for (node in subprojects) {
        dependsOn("${node.path}:build")
        // Unimined also leaves a "-dev" jar with readable names next to the release jar; that one is not for players.
        from(node.layout.buildDirectory.dir("libs")) {
            include("infiniteportals-forge-*.jar")
            exclude("*-dev.jar")
        }
    }
    into(layout.projectDirectory.dir("../build/release"))
}
