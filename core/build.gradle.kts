plugins { `java-library` }

repositories { mavenCentral() }

// Core reads the snapshot's own files from infiniteportals/snapshot/ on the class path (see Core.snapshotFile).
val snapshotFiles = tasks.register<Sync>("snapshotFiles") {
    from(zipTree(rootProject.file(".snapshot/20w14infinite.jar"))) { include("chars.bin", "credits.txt", "data/minecraft/structures/**") }
    into(layout.buildDirectory.dir("snapshot/infiniteportals/snapshot"))
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("com.google.code.gson:gson:2.11.0")
    // Templates, glyphs and credits of the snapshot, where a platform's build puts them too; never committed.
    testRuntimeOnly(files(layout.buildDirectory.dir("snapshot")).builtBy(snapshotFiles))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 8
    options.compilerArgs.add("-Xlint:-options")
}

tasks.test { useJUnitPlatform() }
