package io.github.korppujauho.pocketts

import android.content.Context
import io.github.korppujauho.pocketts.proto.ChatHistory
import io.github.korppujauho.pocketts.proto.ServerModel
import org.json.JSONObject

/** A channel to be in when connecting: its path ("Games/Lobby"), and its id, which still finds it once it's renamed or moved. */
data class StartChannel(val path: String, val id: Int = 0) {
    /** This channel among the server's [channels], as it's called now; null when it isn't there. */
    fun among(channels: Map<Int, ServerModel.Channel>): StartChannel? {
        if (path.isEmpty()) return null
        // Most often it's where it was: then no other path is put together
        if (id in channels && pathOf(channels, id) == path) return this
        val found = channels.keys.firstOrNull { pathOf(channels, it) == path } ?: id.takeIf { it in channels } ?: return null
        return StartChannel(pathOf(channels, found), found)
    }

    companion object {
        fun pathOf(channels: Map<Int, ServerModel.Channel>, id: Int): String =
            generateSequence(channels[id]) { channels[it.parent] }.toList().reversed().joinToString("/") { it.name }
    }
}

/**
 * Where to go on a server when connecting to it: the channel the person chose there, and the one they were in last (kept
 * only while the setting for it is on). For connecting by the address; a favourite has its channel with it.
 */
class StartChannels(context: Context) {
    private val prefs = context.getSharedPreferences("startChannels", Context.MODE_PRIVATE)

    fun chosen(server: String): StartChannel? = read("chosen", server)
    fun choose(server: String, channel: StartChannel?) = write("chosen", server, channel)
    fun last(server: String): StartChannel? = read("last", server)
    fun setLast(server: String, channel: StartChannel?) = write("last", server, channel)

    /** The channels people were in last, forgotten: the setting was turned off. */
    fun forgetLast() = prefs.edit().apply { prefs.all.keys.filter { it.startsWith("last ") }.forEach { remove(it) } }.apply()

    private fun read(kind: String, server: String): StartChannel? = try {
        prefs.getString(key(kind, server), null)?.let { JSONObject(it) }?.let { StartChannel(it.optString("path"), it.optInt("id")) }
            ?.takeIf { it.path.isNotEmpty() }
    } catch (_: org.json.JSONException) {
        null
    }

    private fun write(kind: String, server: String, channel: StartChannel?) = prefs.edit().apply {
        if (channel == null) remove(key(kind, server))
        else putString(key(kind, server), JSONObject().put("path", channel.path).put("id", channel.id).toString())
    }.apply()

    // The server as typed in different ways ("Host:9987", "host") is the same server
    private fun key(kind: String, server: String) = "$kind ${ChatHistory.serverKey(server) ?: server}"
}
