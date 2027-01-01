package dev.jace.betterpolyplus

import net.minecraft.client.Minecraft
import androidx.compose.runtime.mutableIntStateOf
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch

private const val MENUS = "Every Menu"
private const val TOOLS = "Top Bar Buttons"
private const val TABS = "Tabs"
private const val DOCK = "Bottom Bar"
private const val GAME = "Whole Game"
private const val SOCIAL = "Social"

object BetterPolyPlusConfig : Config("jacesbetterpolyplus.json", "Jace's Better PolyPlus", Category.OTHER) {

    @JvmStatic
    @Switch(title = "Lobby Background", description = "Show the live lobby scene behind every menu outside a world.", subcategory = MENUS)
    var backgroundEverywhere = true

    @JvmStatic
    @Switch(title = "Blur Background", description = "Blur the lobby scene behind menus that aren't part of the lobby, using your Menu Background Blur setting.", subcategory = MENUS)
    var blurBackground = true

    @JvmStatic
    @Switch(title = "Lobby Music", description = "Keep the lobby music playing in every menu outside a world.", subcategory = MENUS)
    var musicEverywhere = true

    @JvmStatic
    @Switch(title = "Lobby Music While Paused", description = "Also play the lobby music in the pause menu and the menus you open from it.", subcategory = MENUS)
    var musicWhilePaused = true

    @JvmStatic
    @Switch(title = "Lobby Buttons", description = "Show the lobby's top bar in every menu outside a world.", subcategory = MENUS)
    var buttonsEverywhere = true

    @JvmStatic
    @Switch(title = "Lobby Style Buttons", description = "Give the buttons, sliders, text boxes, lists and text in other menus the lobby's look, also in menus opened from the pause menu.", subcategory = MENUS)
    var styleWidgets = true

    @JvmStatic
    @Switch(title = "Lobby Style Menus", description = "Open settings, packs, worlds, Realms and connection screens as lobby pages, whatever is picked in Screens (OneClient).", subcategory = MENUS)
    var lobbyStyleMenus = true

    @JvmStatic
    @Switch(title = "Discord", description = "Show the Discord button.", subcategory = TOOLS)
    var showDiscord = true

    @JvmStatic
    @Switch(title = "Notifications", description = "Show the notifications bell.", subcategory = TOOLS)
    var showNotifications = true

    @JvmStatic
    @Switch(title = "Mod Menu", description = "Show the Mod Menu button. Hide Mod Buttons in Main Menu (OneClient) must be off too.", subcategory = TOOLS)
    var showModMenu = true

    @JvmStatic
    @Switch(title = "Other Mods' Buttons", description = "Show buttons other mods add to the bar. Hide Mod Buttons in Main Menu (OneClient) must be off too.", subcategory = TOOLS)
    var showModIntegrations = true

    @JvmStatic
    @Switch(title = "OneConfig Mods", description = "Show the button that opens OneConfig. Your OneConfig keybind still works.", subcategory = TOOLS)
    var showOneConfig = true

    @JvmStatic
    @Switch(title = "Minecraft Settings", description = "Show the Minecraft settings button.", subcategory = TOOLS)
    var showSettings = true

    @JvmStatic
    @Switch(title = "More", description = "Show the three dots menu.", subcategory = TOOLS)
    var showMore = true

    @JvmStatic
    @Switch(title = "Account", description = "Show your name and head, which open the account switcher.", subcategory = TOOLS)
    var showAccount = true

    @JvmStatic
    @Switch(title = "Fullscreen", description = "Show the fullscreen button.", subcategory = TOOLS)
    var showFullscreen = true

    @JvmStatic
    @Switch(title = "Quit", description = "Show the quit button.", subcategory = TOOLS)
    var showQuit = true

    @JvmStatic
    @Switch(title = "Service Status", description = "Show the warning button while OneClient services have problems.", subcategory = TOOLS)
    var showServiceStatus = true

    @JvmStatic
    @Switch(title = "Marketplace", description = "Show the Marketplace tab.", subcategory = TABS)
    var showMarketplace = true

    @JvmStatic
    @Switch(title = "Stats", description = "Show the Stats tab.", subcategory = TABS)
    var showStats = true

    @JvmStatic
    @Switch(title = "News", description = "Show the News tab.", subcategory = TABS)
    var showNews = true

    @JvmStatic
    @Switch(title = "Customize Lobby", description = "Show the Customize lobby button.", subcategory = DOCK)
    var showCustomize = true

    @JvmStatic
    @Switch(title = "Music", description = "Show the lobby music button.", subcategory = DOCK)
    var showMusic = true

    @JvmStatic
    @Switch(title = "Hotbar and HUDs", description = "Give the hotbar, hearts, hunger, armor, air, experience and boss bars the Polyfrost look, along with the HUDs of other mods.", subcategory = GAME)
    var styleHud = true

    @JvmStatic
    @Switch(title = "Inventories", description = "Give inventories, containers and in-game buttons the Polyfrost look.", subcategory = GAME)
    var styleInventories = true

    @JvmStatic
    @Switch(title = "Tooltips and Toasts", description = "Give item tooltips and pop-ups in the corner the Polyfrost look.", subcategory = GAME)
    var styleTooltips = true

    @JvmStatic
    @Switch(title = "Chat and Scoreboard", description = "Give the chat, tab list and scoreboard backgrounds the theme's color.", subcategory = GAME)
    var styleChat = true

    @JvmStatic
    @Switch(title = "Font Everywhere", description = "Use the Polyfrost font for all of the game's text, not just in menus.", subcategory = GAME)
    var fontEverywhere = true

    @JvmStatic
    @Switch(title = "Replace Button Textures", description = "Swap the game's own button, slider, text box and slot textures like a resource pack on top of all others. Changing this reloads your resource packs.", subcategory = GAME)
    var replaceTextures = true

    @JvmStatic
    @Switch(title = "Calls", description = "Show Call buttons on friends and group chats, and ring when someone calls you. Calls use OneClient's party voice, and whoever you call needs this mod too.", subcategory = SOCIAL)
    var showCalls = true

    @JvmStatic
    @Switch(title = "Bedrock Players", description = "Let Bedrock players on your network join the worlds you host. Needs the Geyser and Floodgate mods, which the World panel can add.", subcategory = "Hosted Worlds")
    var allowBedrock = true

    private val revision = mutableIntStateOf(0)

    private val buttonOptions = listOf(
        "showDiscord", "showNotifications", "showModMenu", "showModIntegrations", "showOneConfig", "showSettings", "showMore",
        "showAccount", "showFullscreen", "showQuit", "showServiceStatus", "showMarketplace", "showStats", "showNews",
        "showCustomize", "showMusic", "styleHud", "showCalls", "allowBedrock",
    )

    init {
        preload()
        for (option in buttonOptions) addCallback(option) { revision.intValue++ }
        addCallback("replaceTextures") { Minecraft.getInstance().let { mc -> mc.execute { mc.reloadResourcePacks() } } }
        addCallback("allowBedrock") { HostedWorld.bedrockChanged() }
        addCallback("styleInventories") { ServerMenus.settingChanged() }
        hideIf("blurBackground") { !backgroundEverywhere }
    }

    /** Reading this while composing makes the caller recompose when a button is toggled. */
    fun observe() {
        revision.intValue
    }

    fun changed() {
        revision.intValue++
    }
}
