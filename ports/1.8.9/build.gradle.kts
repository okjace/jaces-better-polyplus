import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.tree.AnnotationNode
import org.objectweb.asm.tree.ClassNode
import java.nio.file.FileSystems
import java.nio.file.Files

// Minecraft 1.8.9 on Ornithe. Everything that draws is written for this version, the rest comes from the main project
plugins {
    id("net.fabricmc.fabric-loom-remap") version "1.19.7"
    id("ploceus") version "1.19.2"
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.compose") version "2.5.0"
}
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
    mavenCentral()
}
val root = file("../..")
version = "1.0.0+1.8.9"
group = "dev.jace"
base.archivesName = "jaces-better-polyplus"

val shared = listOf(
    "LobbyButtons.kt", "Calls.kt", "MenuInset.java",
    "CallButtonsMixin.java", "CallGroupMixin.java", "CallInviteMixin.java", "CallMessageMixin.java", "CallOverviewMixin.java",
    "JoinInvoker.java", "PartyNoticeInvoker.java", "HudBackgroundMixin.java", "MergedHudMixin.java", "WorldPaneMixin.java",
    "HudPointerMixin.java", "LobbyAmbienceMixin.java", "LobbyChromeAccessor.java", "LobbyChromeMixin.java", "LobbyDockMixin.java",
    "LobbyMusicButtonMixin.java", "LobbyPageMixin.java", "LobbySceneMixin.java", "ScreenRouterMixin.java", "ShellFrameMixin.java",
)
val gathered = tasks.register<Sync>("shareSources") {
    from(root.resolve("src/main")) {
        include(shared.map { "**/$it" })
        filesMatching(listOf("**/*.java", "**/*.kt")) { filter { it.replace("net.minecraft.client.gui.screens.Screen;", "net.minecraft.client.gui.screen.Screen;") } }
    }
    from(root.resolve("src/main")) {
        include("resources/assets/jacesbetterpolyplus/**", "resources/META-INF/**")
        exclude("**/font/*.json", "**/*.mcmeta")
    }
    into(layout.buildDirectory.dir("shared"))
}

fun part(name: String) = gathered.map { it.destinationDir.resolve(name) }
sourceSets.main {
    java.srcDir(part("java"))
    kotlin.srcDirs(part("kotlin"), part("java"), "src/main/java")
    resources.srcDir(part("resources"))
}

loom {
    clientOnlyMinecraftJar()
    accessWidenerPath = file("src/main/resources/jacesbetterpolyplus.ct")
}
ploceus { setIntermediaryGeneration(2) }
dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings(ploceus.featherMappings("3"))
    modImplementation("net.fabricmc:fabric-loader:0.20.1")
    modImplementation("net.fabricmc:fabric-language-kotlin:1.14.4+kotlin.2.5.0")
    listOf("org.polyfrost.oneconfig:1.8.9-ornithe:1.13.0", "org.polyfrost:polycompose-1.8.9-ornithe:3.3.0").forEach {
        modImplementation(it) {
            exclude(group = "com.github.bawnorton.mixinsquared")
            exclude(group = "net.hypixel")
            exclude(group = "pl.tomgirl")
            exclude(group = "com.terraformersmc")
        }
    }
    modImplementation("maven.modrinth:polyplus:2.8.1+1.8.9-ornithe") { isTransitive = false }
}
java { toolchain.languageVersion = JavaLanguageVersion.of(25) }

tasks.withType<JavaCompile>().configureEach { options.release = 25 }

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions.jvmTarget = JvmTarget.JVM_25
    // PolyPlus keeps its lobby classes `internal`; this lets the add-on use them
    friendPaths.from(configurations.compileClasspath.map { it.filter { jar -> "polyplus" in jar.name } })
}

tasks.processResources {
    val v = version.toString()
    inputs.property("version", v)
    filesMatching("fabric.mod.json") { expand("version" to v) }
}

// Remapping turns `name=/^Some-/` into the full name of the method it found, but Mixin refuses names with a dash unless they are a pattern
tasks.remapJar {
    doLast {
        val dashed = Regex("L[\\w/$]+;(\\w+-)[\\w-]+\\(.*")
        fun fix(value: Any?): Any? = when (value) {
            is String -> dashed.matchEntire(value)?.let { "name=/^${it.groupValues[1]}/" } ?: value
            is List<*> -> value.map(::fix)
            is AnnotationNode -> value.apply { values = values?.map(::fix) }
            else -> value
        }
        FileSystems.newFileSystem(archiveFile.get().asFile.toPath()).use { jar ->
            Files.walk(jar.getPath("dev/jace/betterpolyplus/mixin")).filter { it.toString().endsWith(".class") }.toList().forEach { file ->
                val node = ClassNode().also { ClassReader(Files.readAllBytes(file)).accept(it, 0) }
                node.methods.forEach { method -> method.visibleAnnotations?.forEach(::fix) }
                Files.write(file, ClassWriter(0).also(node::accept).toByteArray())
            }
        }
    }
}

tasks.jar { from(root.resolve("LICENSE")) }
