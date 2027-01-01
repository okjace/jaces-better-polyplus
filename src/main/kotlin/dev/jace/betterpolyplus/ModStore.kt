package dev.jace.betterpolyplus

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.JsonParser
import net.fabricmc.loader.api.FabricLoader
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration
import java.util.HexFormat

/** Adds mods for hosted worlds from Modrinth, only when their button is clicked. */
object ModStore {
    enum class State(val label: String, val clickable: Boolean) {
        MISSING("Add", true), LOADING("Adding", false), ADDED("Restart to use", false), FAILED("Try again", true)
    }

    /** [mods] pairs a mod's id with its name on Modrinth. */
    class Pack(vararg val mods: Pair<String, String>) {
        var state by mutableStateOf(State.MISSING)
    }

    val BEDROCK = Pack("geyser-fabric" to "geyser", "floodgate" to "floodgate")
    val WORLDEDIT = Pack("worldedit" to "worldedit")

    private val client by lazy { HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build() }

    fun get(pack: Pack) {
        if (!pack.state.clickable) return
        pack.state = State.LOADING
        Thread.ofVirtual().name("Adding mods").start {
            pack.state = try {
                val missing = pack.mods.filterNot { (id, _) -> FabricLoader.getInstance().isModLoaded(id) }
                // All of them are checked before any is added
                val files = missing.map { (_, project) -> download(project) }
                files.forEach { (name, bytes) -> add(name, bytes) }
                State.ADDED
            } catch (e: Exception) {
                BetterPolyPlus.LOGGER.error("Couldn't add {}", pack.mods.joinToString { it.second }, e)
                HostedWorld.say(e.message?.takeIf { e is IllegalStateException } ?: "Couldn't download the mod from Modrinth.")
                State.FAILED
            }
        }
    }

    private fun download(project: String): Pair<String, ByteArray> {
        val version = FabricLoader.getInstance().getModContainer("minecraft").get().metadata.version.friendlyString
        val url = "https://api.modrinth.com/v2/project/$project/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%22$version%22%5D"
        val found = JsonParser.parseString(fetch(url).decodeToString()).asJsonArray
        check(!found.isEmpty) { "${project.replaceFirstChar(Char::uppercase)} isn't out for Minecraft $version yet." }
        val files = found[0].asJsonObject["files"].asJsonArray.map { it.asJsonObject }
        val file = files.firstOrNull { it["primary"].asBoolean } ?: files.first()
        val source = file["url"].asString
        val name = file["filename"].asString
        check(source.startsWith("https://cdn.modrinth.com/") && Regex("[\\w.+-]+\\.jar").matches(name)) { "Modrinth sent something unexpected." }
        val bytes = fetch(source)
        val hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(bytes))
        check(hash == file["hashes"].asJsonObject["sha512"].asString) { "The download was damaged. Try again." }
        return name to bytes
    }

    private fun fetch(url: String): ByteArray {
        val request = HttpRequest.newBuilder(URI(url)).timeout(Duration.ofMinutes(5)).header("User-Agent", "jacesbetterpolyplus").build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
        check(response.statusCode() == 200) { "Modrinth isn't answering right now." }
        return response.body()
    }

    /** OneClient gives every instance its own mods folder, outside of the game's. */
    private val folder: Path
        get() = System.getProperty("fabric.modsFolder")?.let(Path::of) ?: FabricLoader.getInstance().gameDir.resolve("mods")

    private fun add(name: String, bytes: ByteArray) {
        val target = folder.resolve(name)
        if (Files.exists(target)) return
        val part = folder.resolve("$name.part")
        Files.write(part, bytes)
        Files.move(part, target, StandardCopyOption.ATOMIC_MOVE)
    }
}
