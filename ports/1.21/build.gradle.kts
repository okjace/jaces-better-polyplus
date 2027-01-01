import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.tree.AnnotationNode
import org.objectweb.asm.tree.ClassNode
import java.nio.file.FileSystems
import java.nio.file.Files

// The obfuscated Minecraft versions, which need the remapping Loom. The sources are the main project's, with layers on top.
plugins {
    id("net.fabricmc.fabric-loom-remap") version "1.19.7"
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.compose") version "2.5.0"
}

class Target(val fabricApi: String, val modMenu: String, vararg val layers: String) {
    /** On top of [renames] below. */
    var renames = mapOf<String, String>()

    /** Mixins for classes this version doesn't have. */
    var without = listOf<String>()
}

val root = file("../..")
val mc = providers.gradleProperty("mc").getOrElse("1.21.11")
val target = mapOf(
    "1.21.11" to Target("0.141.7+1.21.11", "17.0.1", "before-26.4", "before-26.3", "26.1", "before-26.1"),
    "1.21.1" to Target("0.116.19+1.21.1", "11.0.5", "before-26.4", "before-26.3", "26.1", "before-26.1", "1.21.1").apply {
        renames = linkedMapOf(
            "import net.minecraft.network.chat.FontDescription" to "",
            "FontDescription.DEFAULT" to "Style.DEFAULT_FONT",
            "FontDescription.Resource(" to "(",
            "FontDescription" to "Identifier",
            "Identifier" to "ResourceLocation",
            "style.shadowColor != null || " to "",
            "window.guiScale" to "window.guiScale.toInt()",
            "net.minecraft.util.Util" to "net.minecraft.Util",
            "Screenshot.takeScreenshot(" to "Game.screenshot(",
            "image.pixels.all" to "image.pixelsRGBA.all",
            "MetadataSectionType" to "MetadataSectionSerializer",
            "SoundSource.UI" to "SoundSource.MUSIC",
            "screen is LevelLoadingScreen" to "(screen is LevelLoadingScreen || screen is net.minecraft.client.gui.screens.ReceivingLevelScreen)",
            "\"displayScoreboardSidebar\"" to "\"method_55440\"",
        )
        without = listOf("GuiTextMixin", "TextBuilderMixin", "TutorialToastMixin")
    },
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

/** What 26.1 renamed throughout, so files that differ in nothing else don't need a copy. */
val renames = linkedMapOf(
    "GuiGraphicsExtractor" to "GuiGraphics",
    "extractRenderStateWithTooltipAndSubtitles" to "renderWithTooltipAndSubtitles",
    "extractWidgetRenderState" to "renderWidget",
    "extractRenderState" to "render",
    "\"extractGui\"" to "\"render\"",
    "extractBlurredBackground" to "renderBlurredBackground",
    "extractMenuBackground" to "renderMenuBackground",
    "extractBackground" to "renderBackground",
    "extractPanorama" to "renderPanorama",
    "extractSelection" to "renderSelection",
    "extractListItems" to "renderListItems",
    "extractItem" to "renderItem",
    "extractContent" to "renderContent",
    "resizeGui" to "resizeDisplay",
    "\"text(Lnet/minecraft/client/gui/Font;" to "\"drawString(Lnet/minecraft/client/gui/Font;",
    "net.minecraft.client.renderer.state.gui." to "net.minecraft.client.gui.render.state.",
)

val layered = tasks.register<Sync>("layerSources") {
    val all = renames + target.renames
    inputs.property("renames", all)
    target.without.forEach { exclude("**/$it.java") }
    from(root.resolve("src/main"))
    target.layers.forEach { from(root.resolve("versions/$it")) }
    // The last copy of a file is the one that stays
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    filesMatching(listOf("**/*.java", "**/*.kt")) { filter { line -> all.entries.fold(line) { text, (new, old) -> text.replace(new, old) } } }
    into(layout.buildDirectory.dir("layered/$mc"))
}

loom {
    val name = "resources/jacesbetterpolyplus.ct"
    accessWidenerPath = target.layers.map { root.resolve("versions/$it/$name") }.last { it.exists() }
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:0.20.1")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${target.fabricApi}")
    modImplementation("net.fabricmc:fabric-language-kotlin:1.14.4+kotlin.2.5.0")
    modImplementation("org.polyfrost.oneconfig:$mc-fabric:1.13.0") {
        exclude(group = "com.github.bawnorton.mixinsquared")
        exclude(group = "net.hypixel")
        exclude(group = "com.terraformersmc")
        exclude(group = "net.kyori", module = "adventure-platform-fabric")
    }
    modImplementation("org.polyfrost:polycompose-$mc-fabric:3.3.0")
    // Only for its class names, which its mixins need to be remapped
    modCompileOnly("maven.modrinth:modmenu:${target.modMenu}") { isTransitive = false }
    // The exact PolyPlus build this add-on hooks into
    modImplementation("maven.modrinth:polyplus:2.8.1+$mc-fabric") { isTransitive = false }
}

fun part(name: String) = layered.map { it.destinationDir.resolve(name) }
sourceSets.main {
    java.setSrcDirs(listOf(part("java")))
    kotlin.setSrcDirs(listOf(part("kotlin"), part("java")))
    resources.setSrcDirs(listOf(part("resources")))
}

java { toolchain.languageVersion = JavaLanguageVersion.of(25) }

tasks.withType<JavaCompile>().configureEach { options.release = 21 }

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions.jvmTarget = JvmTarget.JVM_21
    // PolyPlus keeps its lobby classes `internal`; this lets the add-on use them
    friendPaths.from(configurations.compileClasspath.map { it.filter { jar -> "polyplus" in jar.name } })
}

tasks.processResources {
    val v = version.toString()
    inputs.property("version", v)
    inputs.property("minecraft", mc)
    filesMatching("fabric.mod.json") { expand("version" to v, "minecraft" to mc); filter { it.replace("\">=25\"", "\">=21\"").replace("\"~$mc\"", "\"$mc\"") } }
    filesMatching("*.mixins.json") { filter { it.replace("JAVA_25", "JAVA_21") } }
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
