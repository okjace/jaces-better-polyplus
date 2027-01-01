package dev.jace.betterpolyplus

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import dev.jace.betterpolyplus.mixin.compat.PartyNoticeInvoker
import net.minecraft.client.Minecraft
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.oneconfig.api.notifications.v1.Notification
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.polyplus.client.PolyPlusConfig
import org.polyfrost.polyplus.client.network.http.responses.GroupSummary
import org.polyfrost.polyplus.client.network.http.responses.Party
import org.polyfrost.polyplus.client.network.http.responses.PartyInvite
import org.polyfrost.polyplus.client.network.http.responses.PartyInviteStatus
import org.polyfrost.polyplus.client.party.PartyNotices
import org.polyfrost.polyplus.client.party.PartyRepository
import org.polyfrost.polyplus.client.party.PartyVoice
import org.polyfrost.polyplus.client.social.GroupsRepository
import org.polyfrost.polyplus.client.social.PlayerNamesRepository
import java.util.UUID

/**
 * Voice calls with friends and group chats over PolyPlus's party voice.
 *
 * PolyPlus only hands out voice to party members, so a call quietly makes a party, which goes away with the call.
 * A chat message sent just before the invite tells the other side's copy of this mod to ring.
 */
object Calls {
    /** Players without this mod read this in the chat and get a normal party invite. */
    const val MESSAGE = "Voice call: answer with Jace's Better PolyPlus, or join my party."

    private const val ICON = "assets/jacesbetterpolyplus/icons/phone.svg"
    private const val RING = 30_000L
    private const val NOTICE = 6_000L

    /** [own] is a party that only exists for the call. */
    private class Call(val party: String, val own: Boolean, val title: String, val since: Long, var answered: Boolean) {
        var joined = false
        var voiced = false
        var entered = false
    }

    private class Ring(val invite: PartyInvite, val name: String, val since: Long, val notice: Notification?) {
        var sounded = 0L
    }

    private class Later(val at: Long, val run: () -> Unit)

    // Only touched on the game's thread, apart from heard
    private var call: Call? = null
    private var startingSince = 0L
    private var calling: Notification? = null
    private val rings = mutableListOf<Ring>()
    private val later = mutableListOf<Later>()
    private val heard = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /** The friends and groups being called, for the buttons. */
    private var active by mutableStateOf(emptySet<String>())

    private val mc get() = Minecraft.getInstance()
    private val now get() = System.currentTimeMillis()

    // ---- Buttons

    /** Drawn right before PolyPlus's Message button. [ink] is that button's packed color, or 0 for the usual one. No [id] draws nothing. */
    @JvmStatic
    @Composable
    fun FriendButton(id: String?, name: String, offline: Boolean, ink: Long) {
        BetterPolyPlusConfig.observe()
        if (!BetterPolyPlusConfig.showCalls || id == null) return
        CallButton(id, name, if (ink == 0L) Color.Unspecified else Color(ink.toULong())) {
            // Offline friends keep their button, so that it is clear where calls are
            if (offline) say("$name is offline. You can call once they're in the game.") else callFriend(id, name)
        }
    }

    @JvmStatic
    @Composable
    fun GroupButton(group: GroupSummary) {
        BetterPolyPlusConfig.observe()
        if (!BetterPolyPlusConfig.showCalls || group.special) return
        val title = group.name ?: "this group"
        CallButton("group ${group.id}", title, Color.Unspecified) { callGroup(group, title) }
    }

    @OptIn(ExperimentalDesignUiApi::class)
    @Composable
    private fun CallButton(key: String, name: String, tint: Color, call: () -> Unit) {
        val on = key in active
        val label = if (on) "Hang up" else "Call $name"
        val click = { mc.execute { if (on) hangUp() else call() } }
        if (tint == Color.Unspecified) IconButton(ICON, label, click, danger = on, tooltip = label)
        else IconButton(ICON, label, click, danger = on, tooltip = label, tint = tint)
    }

    // ---- Calling

    private fun callFriend(id: String, name: String) = start(id, name, listOf(id)) {
        GroupsRepository.openDirectMessage(id) { result -> result.getOrNull()?.let { announce(it.id) } }
    }

    private fun callGroup(group: GroupSummary, title: String) {
        val others = group.members.filterNot(PartyRepository::isSelf)
        if (others.size >= PartyRepository.MAX_MEMBERS) {
            say("PolyPlus voice fits ${PartyRepository.MAX_MEMBERS} people, so only the first ${PartyRepository.MAX_MEMBERS - 1} others are called.")
        }
        start("group ${group.id}", title, others.take(PartyRepository.MAX_MEMBERS - 1)) { announce(group.id) }
    }

    private fun announce(group: Int) {
        GroupsRepository.sendMessage(group, MESSAGE, UUID.randomUUID().toString())
    }

    private fun start(key: String, title: String, players: List<String>, announce: () -> Unit) {
        if (!PolyPlusConfig.voiceEnabled) return say("Turn on Voice Chat in OneClient's party settings to call $title.")
        if (now - startingSince < 15_000L) return
        val party = PartyRepository.party.value
        if (party != null) return ring(key, title, players, party, call == null, announce)
        startingSince = now
        PartyRepository.create { made -> mc.execute { ring(key, title, players, made, true, announce, own = true) } }
    }

    private fun ring(key: String, title: String, players: List<String>, party: Party, fresh: Boolean, announce: () -> Unit, own: Boolean = false) {
        startingSince = 0L
        if (fresh) call = Call(party.id, own, title, now, answered = !own)
        active = active + key
        announce()
        // The message has to be there first, or the invite looks like any other
        later += Later(now + 1_000L) {
            val there = PartyRepository.party.value ?: return@Later
            if (there.id != party.id) return@Later
            players.filterNot { player -> there.members.any { PartyRepository.samePlayer(it.player, player) } }.forEach(PartyRepository::invite)
        }
        joinVoice()
        calling?.let(PartyNotices::retire)
        calling = PartyNotices.send("Calling $title", NOTICE, "Hang up", { mc.execute(::hangUp) })
    }

    private fun joinVoice() {
        if (PartyVoice.ui.value.inVoice) return
        PartyVoice.join()
        // PolyPlus explains party voice once and asks before joining
        if (!PolyPlusConfig.voiceNoticeAccepted) PartyNotices.showDialogs()
    }

    fun hangUp() {
        val ended = call
        call = null
        active = emptySet()
        later.clear()
        calling?.let(PartyNotices::retire)
        calling = null
        if (ended == null || PartyRepository.party.value?.id != ended.party) return
        for (invite in PartyRepository.outgoingInvites.value) if (invite.partyId == ended.party) PartyRepository.cancel(invite)
        if (PartyVoice.ui.value.inVoice) PartyVoice.leave()
        if (ended.own) PartyRepository.leave()
    }

    // ---- Being called

    /** Returns true when a chat message is a call, which rings instead of showing as a message. */
    @JvmStatic
    fun isCall(sender: String, content: String): Boolean {
        if (content != MESSAGE || !BetterPolyPlusConfig.showCalls) return false
        if (PartyRepository.isSelf(sender)) return true
        heard[sender] = now
        mc.execute {
            PartyRepository.incomingInvites.value.lastOrNull { PartyRepository.samePlayer(it.sender, sender) }?.let(::incoming)
        }
        return true
    }

    /** Returns true when an invite belongs to a call, so PolyPlus doesn't show its own notice. */
    @JvmStatic
    fun rings(invite: PartyInvite): Boolean {
        if (!BetterPolyPlusConfig.showCalls || heard.none { (sender, at) -> now - at < RING && PartyRepository.samePlayer(sender, invite.sender) }) return false
        mc.execute { incoming(invite) }
        return true
    }

    private fun incoming(invite: PartyInvite) {
        if (rings.any { it.invite.id == invite.id }) return
        heard.keys.removeIf { PartyRepository.samePlayer(it, invite.sender) }
        // PolyPlus has already announced it as an invite when the message comes second
        ((PartyRepository as Any) as? PartyNoticeInvoker)?.`betterpolyplus$retireNotice`(invite.id)
        val name = PlayerNamesRepository.nameOr(invite.sender)
        val notice = PartyNotices.send("$name is calling you", RING, "Answer", { mc.execute { answer(invite) } }, "Decline", { mc.execute { decline(invite) } })
        rings += Ring(invite, name, now, notice)
    }

    private fun answer(invite: PartyInvite) {
        val ring = stopRinging(invite.id) ?: return
        call = Call(invite.partyId, PartyRepository.party.value == null, ring.name, now, answered = true)
        active = setOf(invite.sender)
        PartyRepository.accept(invite)
    }

    private fun decline(invite: PartyInvite) {
        stopRinging(invite.id) ?: return
        PartyRepository.decline(invite)
    }

    private fun stopRinging(id: String): Ring? = rings.find { it.invite.id == id }?.also {
        rings -= it
        it.notice?.let(PartyNotices::retire)
    }

    /** An invite was answered, declined or taken back, by either side. */
    @JvmStatic
    fun inviteChanged(id: String, status: PartyInviteStatus) {
        val sent = PartyRepository.outgoingInvites.value.find { it.id == id }
        mc.execute {
            if (status == PartyInviteStatus.Cancelled || status == PartyInviteStatus.Expired) stopRinging(id)?.let { say("Missed call from ${it.name}") }
            val call = call ?: return@execute
            if (status != PartyInviteStatus.Declined || sent?.partyId != call.party) return@execute
            say("${PlayerNamesRepository.nameOr(sent.recipient)} declined your call")
            if (call.own && !call.answered && PartyRepository.outgoingInvites.value.none { it.id != id && it.partyId == call.party }) hangUp()
        }
    }

    // ----

    @JvmStatic
    fun tick() {
        val time = now
        later.filter { it.at <= time }.forEach { later -= it; it.run() }
        heard.values.removeIf { time - it > RING }
        for (ring in rings.toList()) {
            if (time - ring.since > RING) stopRinging(ring.invite.id)
            else if (time - ring.sounded > 1_500L) {
                ring.sounded = time
                Game.chime()
            }
        }
        val call = call ?: return
        val party = PartyRepository.party.value
        if (party?.id != call.party) {
            // An answered call takes a moment to get into the party, longer when PolyPlus asks to leave another one
            if (call.entered || time - call.since > 2 * RING) hangUp()
            return
        }
        call.entered = true
        if (!call.joined) {
            call.joined = true
            joinVoice()
        }
        val alone = PartyRepository.others(party).isEmpty()
        val inVoice = PartyVoice.ui.value.inVoice
        if (inVoice) call.voiced = true
        if (!alone) call.answered = true
        when {
            // Left with PolyPlus's own button
            call.voiced && !inVoice -> hangUp()
            !call.own || !alone -> {}
            call.answered && time - call.since > 5_000L -> { say("Call ended"); hangUp() }
            !call.answered && time - call.since > RING + 5_000L -> { say("No answer from ${call.title}"); hangUp() }
        }
    }

    private fun say(text: String) {
        Notifications.send("Voice call", text)
    }
}
