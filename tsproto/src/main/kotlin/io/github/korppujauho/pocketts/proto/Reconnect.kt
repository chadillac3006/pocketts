package io.github.korppujauho.pocketts.proto

/**
 * When a dropped connection is tried again, and after how long. The pace is what a TeamSpeak 6 server allows (measured):
 * it counts the connections from an address, about four are free, and each is forgiven after some twelve seconds. Whoever
 * goes on trying faster than that stays locked out.
 */
class Reconnect {
    companion object {
        /** "too many clones already connected": our identity is still on from the connection that just dropped. */
        const val CLONE_STILL_ON = "521"
        const val MAX_RETRIES = 20
        const val MAX_OLD_WAITS = 12

        /** While the server still has our old connection: it lets go of it after about 25 seconds of silence. */
        private val OLD_WAIT_SECONDS = listOf(8, 10, 12, 13)

        /** After too many connections in a short time. */
        const val FLOOD_SECONDS = 30
        const val MAX_FLOOD_WAITS = 8
        const val MAX_FIRST_AGAIN = 2

        /** What trying again doesn't change: a ban, the server's password, a security level, a channel's password. */
        private val FINAL = setOf(TsClient.FLOODED, "781", "519", "520", "1541")
    }

    /** Try again after [seconds]; [waitingForOld]: the server still has our old connection. */
    data class Retry(val seconds: Int, val attempt: Int, val waitingForOld: Boolean = false)

    var retries = 0
        private set
    private var oldWaits = 0
    private var floodWaits = 0
    private var firstAgain = 0

    /** Connected: the count starts over. */
    fun connected() {
        retries = 0
        oldWaits = 0
        floodWaits = 0
    }

    /**
     * The very first try ended before the connection was up. True: have another go at once, without a word. That is for
     * the network's hiccups (Wi-Fi waking up, a name that couldn't be looked up yet), which are over a second later. A
     * server that doesn't answer at all, or refuses, is told right away.
     */
    fun firstTryAgain(end: TsClient.End?): Boolean {
        if (firstAgain >= MAX_FIRST_AGAIN) return false
        return when (end) {
            TsClient.End.NETWORK_GONE, TsClient.End.NETWORK_ERROR, TsClient.End.NO_SUCH_HOST,
            TsClient.End.SERVER_SILENT, TsClient.End.LOST, TsClient.End.HANDSHAKE,
            -> { firstAgain++; true }
            else -> false
        }
    }

    /**
     * A connection ended; null: that was it. [lost]: the network's doing (not a kick, ban or our own leaving) or a failed
     * try while already reconnecting; [wasConnected]: it had been up; [refusal]: the server's error number if it refused
     * us; [flooded]: because there were too many connections in a short time.
     */
    fun ended(lost: Boolean, wasConnected: Boolean, refusal: String?, flooded: Boolean = false): Retry? {
        if (flooded) {
            if (!(wasConnected || oldWaits > 0) || floodWaits >= MAX_FLOOD_WAITS) return null
            floodWaits++
            retries = maxOf(1, retries)
            return Retry(FLOOD_SECONDS, retries)
        }
        if (refusal in FINAL) return null
        val oldStillThere = refusal == CLONE_STILL_ON && oldWaits < MAX_OLD_WAITS
        if (oldStillThere) {
            val wait = OLD_WAIT_SECONDS[minOf(oldWaits, OLD_WAIT_SECONDS.size - 1)]
            oldWaits++
            if (retries == 0) retries = 1
            return Retry(wait, retries, waitingForOld = true)
        }
        if (!lost || !wasConnected || retries >= MAX_RETRIES) return null
        retries++
        return Retry(minOf(30, 2 * retries), retries)
    }
}
