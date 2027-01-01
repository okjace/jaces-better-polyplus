package dev.jace.betterpolyplus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.jace.betterpolyplus.mixin.compat.JoinInvoker
import kotlinx.coroutines.launch
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screen.Screen
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Divider
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.polyplus.client.PolyPlusClient
import org.polyfrost.polyplus.client.network.http.responses.SessionInvite
import org.polyfrost.polyplus.client.network.p2p.P2PSessionManager

/** An address to join the worlds PolyPlus hosts by. */
@OptIn(ExperimentalDesignUiApi::class)
object HostedWorld {
    /**
     * PolyPlus worlds have no IP, only the host's id and the name of the session, which are all its own join code needs.
     * An address is those two with this behind them.
     */
    private const val SUFFIX = ".polyplus"
    private val ADDRESS = Regex("([0-9a-f]{16,64})\\.([0-9a-z-]{8,64})\\.polyplus", RegexOption.IGNORE_CASE)

    private val mc get() = Minecraft.getInstance()

    private var published by mutableStateOf(false)

    fun tick() {
        val open = mc.server?.isPublished == true
        if (open != published) published = open
    }

    // ---- Address

    private fun addressOf(session: String?): String? {
        val host = P2PSessionManager.activeBridge?.localUser?.raw ?: return null
        return session?.let { "$host.$it$SUFFIX" }?.takeIf(ADDRESS::matches)
    }

    /** Whether [address] is a PolyPlus one, in which case PolyPlus is now joining it. */
    @JvmStatic
    fun join(address: String): Boolean {
        val (host, session) = ADDRESS.matchEntire(address.trim().substringBefore(':'))?.destructured ?: return false
        if (session == P2PSessionManager.currentSessionId) {
            say("That's the world you're hosting.")
            return true
        }
        // What PolyPlus gets when an invite is accepted, minus the invite
        val invite = SessionInvite(0, session, "", host, null, "", "accepted", null, null)
        PolyPlusClient.SCOPE.launch {
            (P2PSessionManager as Any as JoinInvoker).`betterpolyplus$join`(invite)
        }
        say("Joining through PolyPlus. This can take a few seconds.")
        return true
    }

    // ---- In PolyPlus's menus

    /** Below the title of PolyPlus's World panel, while the world is open. */
    @JvmStatic
    @Composable
    fun Panel() {
        if (!published) return
        val session by P2PSessionManager.currentSessionIdFlow.collectAsState()
        val address = addressOf(session)
        if (address == null) return
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
            Line("PolyPlus address", "Friends with this mod can join with it from Direct Connect") {
                TextButton("Copy", { copy(address) })
            }
        }
        Divider()
    }

    @Composable
    private fun Line(title: String, detail: String, action: @Composable () -> Unit) {
        val theme = PolyTheme.current
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = theme.typography.body)
                Text(detail, color = theme.mutedText, style = theme.typography.small)
            }
            action()
        }
    }

    private fun copy(text: String) {
        Screen.setClipboard(text)
        say("Address copied. Anyone who has it can join until you stop hosting.")
    }

    fun say(text: String) = mc.execute { Notifications.send("Hosted world", text) }
}
