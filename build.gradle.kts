import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("net.fabricmc.fabric-loom") version "1.19.7"
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.compose") version "2.5.0"
}

/** Minecraft version, Fabric API, and the folders in `versions` whose files replace the ones in `src`, later ones winning. */
class Target(val minecraft: String, val fabricApi: String, vararg val layers: String)

val mc = providers.gradleProperty("mc").getOrElse("26.4")
val target = mapOf(
    "26.4" to Target("26.4.1", "0.170.1+26.4.1"),
    "26.3" to Target("26.3", "0.170.0+26.3", "before-26.4", "26.3"),
    "26.2" to Target("26.2", "0.161.2+26.2", "before-26.4", "before-26.3", "26.2"),
    "26.1" to Target("26.1.2", "0.155.5+26.1.2", "before-26.4", "before-26.3", "26.1"),
).getValue(mc)

version = "1.0.0+$mc"
group = "dev.jace"
base.archivesName = "jaces-better-polyplus"

repositories {
    exclusiveContent {
        forRepository { maven("https://repo.polyfrost.org/releases") }
        filter { includeGroupAndSubgroups("org.polyfrost") }
    }
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") }
        filter { includeGroup("maven.modrinth") }
    }
    exclusiveContent {
        forRepository { google() }
        filter { includeGroupAndSubgroups("androidx") }
    }
    exclusiveContent {
        forRepository { maven("https://central.sonatype.com/repository/maven-snapshots/") { name = "Snapshots" } }
        filter { includeVersionByRegex("net\\.kyori", ".*", ".*-SNAPSHOT") }
    }
    mavenCentral()
}

val polyplus: Configuration by configurations.creating { isTransitive = false }

loom {
    val name = "resources/jacesbetterpolyplus.ct"
    accessWidenerPath = target.layers.map { file("versions/$it/$name") }.lastOrNull { it.exists() } ?: file("src/main/$name")
}

dependencies {
    minecraft("com.mojang:minecraft:${target.minecraft}")
    implementation("net.fabricmc:fabric-loader:0.20.1")
    implementation("net.fabricmc.fabric-api:fabric-api:${target.fabricApi}")
    implementation("net.fabricmc:fabric-language-kotlin:1.14.4+kotlin.2.5.0")
    implementation("org.polyfrost.oneconfig:$mc-fabric:1.13.0") {
        // Bundled inside OneConfig already, and not needed to compile
        exclude(group = "com.github.bawnorton.mixinsquared")
        exclude(group = "net.hypixel")
        exclude(group = "com.terraformersmc")
        exclude(group = "net.kyori", module = "adventure-platform-fabric")
    }
    implementation("org.polyfrost:polycompose-$mc-fabric:3.3.0")
    // The exact PolyPlus build this add-on hooks into
    polyplus("maven.modrinth:polyplus:2.8.1+$mc-fabric")
    implementation(files(polyplus))
}

if (target.layers.isNotEmpty()) {
    val layered = tasks.register<Sync>("layerSources") {
        from("src/main")
        target.layers.forEach { from("versions/$it") }
        // The last copy of a file is the one that stays
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
        into(layout.buildDirectory.dir("layered/$mc"))
    }
    fun part(name: String) = layered.map { it.destinationDir.resolve(name) }
    sourceSets.main {
        java.setSrcDirs(listOf(part("java")))
        kotlin.setSrcDirs(listOf(part("kotlin"), part("java")))
        resources.setSrcDirs(listOf(part("resources")))
    }
}

java { toolchain.languageVersion = JavaLanguageVersion.of(25) }

tasks.withType<KotlinCompile>().configureEach {
    // PolyPlus keeps its lobby classes `internal`; this lets the add-on use them
    friendPaths.from(polyplus)
}

tasks.processResources {
    val v = version.toString()
    inputs.property("version", v)
    inputs.property("minecraft", mc)
    filesMatching("fabric.mod.json") { expand("version" to v, "minecraft" to mc) }
}

tasks.jar { from("LICENSE") }
