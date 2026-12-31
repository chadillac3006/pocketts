package io.github.korppujauho.pocketts.proto

/**
 * How the line to the server is doing, for our own screen: the last ping's round trip, and how many of the pings of the
 * last half minute got no answer. What others are told about us is in [ConnectionStats].
 */
class LineQuality {
    private val answers = ArrayDeque<Boolean>()
    private var waiting = false

    /** The last ping's round trip in milliseconds; null: it got no answer yet. */
    var pingMs: Int? = null
        private set

    /** The share of recent pings that went unanswered, 0 - 100. */
    val lossPercent: Int get() = if (answers.isEmpty()) 0 else answers.count { !it } * 100 / answers.size

    /** The next ping goes out, a second after the last: one still unanswered counts as lost. */
    fun pinged() {
        if (waiting) {
            count(false)
            pingMs = null
        }
        waiting = true
    }

    /** A ping came back after [ms]. What an outage held back comes in a heap afterwards: it says nothing about now. */
    fun answered(ms: Long) {
        if (!waiting || ms !in 0..2_999) return
        waiting = false
        pingMs = ms.toInt()
        count(true)
    }

    fun reset() {
        answers.clear()
        waiting = false
        pingMs = null
    }

    private fun count(answered: Boolean) {
        answers.addLast(answered)
        if (answers.size > 30) answers.removeFirst()
    }
}
