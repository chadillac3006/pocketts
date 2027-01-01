package io.github.korppujauho.pocketts

import android.content.Context
import io.github.korppujauho.pocketts.proto.Json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Whether a newer Teamsheep is out on GitHub, for the version installed from there (Google Play updates apps by
 * itself). Each time the app opens it asks GitHub for the newest releases; nothing about the person is sent. A newer
 * one is told in a window ([told]), over whatever screen the app opens on, and stays as a card on the connect screen until
 * it's dismissed or that version is installed. Off in Settings > General > Check for updates. A button there and in What's
 * new asks at once ([checkNow]), also when it's off.
 */
object UpdateCheck {
    data class Release(val version: String, val url: String)

    // The list and not releases/latest, which leaves test versions out
    private const val NEWEST = "https://api.github.com/repos/chadillac3006/pocketts/releases?per_page=20"
    private const val RELEASES = "https://github.com/chadillac3006/pocketts/releases"
    private const val TAG = "teamsheep-v" // apart from PocketTS's own tags, which the fork has too
    private const val PAUSE_MS = 10 * 60 * 1000L // opened again and again: GitHub answers sixty questions an hour from one address

    private val _available = MutableStateFlow<Release?>(null)
    val available: StateFlow<Release?> = _available

    private val _told = MutableStateFlow(false)
    /** The window about [available] was closed: not again until the app is opened anew. */
    val told: StateFlow<Boolean> = _told

    fun tell() {
        _told.value = true
    }

    /** What the button for it says: nothing yet, or how the last press went. A newer version is told in the window instead. */
    enum class Asked { NOT, NOW, NEWEST, FAILED }

    private val _asked = MutableStateFlow(Asked.NOT)
    val asked: StateFlow<Asked> = _asked

    /** The button comes on the screen anew: an answer from before may not be true any more. */
    fun forgetAsked() {
        _asked.compareAndSet(Asked.NEWEST, Asked.NOT)
        _asked.compareAndSet(Asked.FAILED, Asked.NOT)
    }

    /** Whether this build checks at all (the GitHub release does; test builds don't). */
    val enabled: Boolean get() = BuildConfig.UPDATE_CHECK

    fun start(context: Context) {
        if (!enabled || !VoiceSettings.load(context).checkUpdates) return
        val prefs = prefs(context)
        // The last answer shows at once, also without a network
        prefs.getString("version", null)?.let { offer(prefs, it, prefs.getString("url", null) ?: RELEASES) }
        if (System.currentTimeMillis() - prefs.getLong("checked", 0) in 0 until PAUSE_MS) return
        ask { it?.let { r -> took(prefs, r) } }
    }

    /** The button: asks now, however short ago it was asked, and tells also of a version that "Not now" was said to. */
    fun checkNow(context: Context) {
        val before = _asked.value
        if (!enabled || before == Asked.NOW || !_asked.compareAndSet(before, Asked.NOW)) return
        val prefs = prefs(context)
        ask { answered(prefs, it) }
    }

    /** GitHub's answer to the button, or null for none. */
    internal fun answered(prefs: android.content.SharedPreferences, r: Release?, own: String = BuildConfig.VERSION_NAME) {
        if (r == null) {
            _asked.value = Asked.FAILED
            return
        }
        val newer = newer(r.version, own)
        if (newer) {
            prefs.edit().remove("dismissed").apply()
            _told.value = false
        }
        took(prefs, r, own)
        _asked.value = if (newer) Asked.NOT else Asked.NEWEST
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("updates", Context.MODE_PRIVATE)

    private fun took(prefs: android.content.SharedPreferences, r: Release, own: String = BuildConfig.VERSION_NAME) {
        prefs.edit().putLong("checked", System.currentTimeMillis()).putString("version", r.version).putString("url", r.url).apply()
        AppLog.log("Update check: latest is ${r.version}")
        offer(prefs, r.version, r.url, own)
    }

    /** Asks GitHub on a thread of its own, and gives [done] the newest release there, or null when it didn't say. */
    private fun ask(done: (Release?) -> Unit) {
        Thread({
            val found = try {
                val c = java.net.URL(NEWEST).openConnection() as java.net.HttpURLConnection
                c.connectTimeout = 10_000
                c.readTimeout = 10_000
                c.setRequestProperty("Accept", "application/vnd.github+json")
                c.setRequestProperty("User-Agent", "Teamsheep")
                val body = try {
                    if (c.responseCode != 200) null else c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
                } finally {
                    c.disconnect()
                }
                body?.let { read(it) }
            } catch (e: Exception) {
                AppLog.log("Update check failed: ${e.javaClass.simpleName}")
                null
            }
            done(found)
        }, "update-check").apply { isDaemon = true }.start()
    }

    /** "Not now": this version isn't offered again (a later one is). */
    fun dismiss(context: Context) {
        val r = _available.value ?: return
        prefs(context).edit().putString("dismissed", r.version).apply()
        _available.value = null
    }

    private fun offer(prefs: android.content.SharedPreferences, version: String, url: String, own: String = BuildConfig.VERSION_NAME) {
        if (newer(version, own) && version != prefs.getString("dismissed", null)) {
            _available.value = Release(version, url)
        }
    }

    /** The newest Teamsheep in GitHub's answer, a list of releases; null when it has none. */
    internal fun read(body: String): Release? = (Json.parse(body) as? List<*>).orEmpty().mapNotNull { r ->
        val release = r as? Map<*, *> ?: return@mapNotNull null
        val version = (release["tag_name"] as? String)?.trim()?.takeIf { it.startsWith(TAG) }?.removePrefix(TAG)?.ifEmpty { null } ?: return@mapNotNull null
        Release(version, (release["html_url"] as? String)?.takeIf { it.startsWith("$RELEASES/") } ?: RELEASES)
    }.reduceOrNull { best, r -> if (newer(r.version, best.version)) r else best }

    /**
     * Whether version [a] is later than [b]: "0.10.0" after "0.9.2", "0.1.0-test10" after "0.1.0-test9", and "0.1.0"
     * after its tests (anything else after a "-" is left out).
     */
    fun newer(a: String, b: String): Boolean {
        fun parts(v: String): List<Int> {
            val main = v.substringBefore('-').split('.').map { it.trim().toIntOrNull() ?: 0 }
            val test = Regex("-test(\\d+)").find(v)?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE
            return main + List(maxOf(0, 3 - main.size)) { 0 } + test
        }
        val x = parts(a)
        val y = parts(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
            if (d != 0) return d > 0
        }
        return false
    }
}
