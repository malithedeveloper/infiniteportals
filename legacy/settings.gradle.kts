// Forge for Minecraft 1.7.10 to 1.12.2 is built here, apart from the main build: its tool, Unimined, and the main
// build's Loom both bring their own copy of the same remapper and cannot share one Gradle build. The engine in
// ../core is the same source both builds compile.
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.minecraftforge.net/")
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases/")
        maven("https://maven.kikugie.dev/releases")
        maven("https://maven.wagyourtail.xyz/releases")
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        for (version in listOf("1.7.10", "1.8.9", "1.9.4", "1.10.2", "1.11.2", "1.12.2", "1.13.2")) version("$version-forge", version).buildscript("build.gradle")
        vcsVersion = "1.12.2-forge"
    }
}

rootProject.name = "infiniteportals-legacy"
