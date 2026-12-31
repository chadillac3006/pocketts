package io.github.korppujauho.pocketts

/**
 * A watched stream that is connected and shows nothing yet: when to stop waiting and start it over (the streamer then
 * begins with a whole picture). Looked at once a second.
 */
class FirstPicture {
    /** Seconds connected without a picture. */
    var waited = 0
        private set
    private var useless = 0 // seconds in which packets came that make no picture

    /** Whether to start over, with [packets] of video received so far and [frames] whole pictures made of them. */
    fun startOver(packets: Long, frames: Long): Boolean {
        waited++
        useless = if (packets > 30 && frames == 0L) useless + 1 else 0
        // Plenty has been coming for seconds and not one whole picture: no use in waiting any longer
        return waited >= 10 || useless >= 4
    }

    companion object {
        const val MAX_TRIES = 3

        /** Something came and couldn't be shown: another video format is asked for first. */
        fun unshowable(packets: Long) = packets > 10
    }
}

/**
 * A share's encoder: the phone's own H.264 encoder can stop giving anything (another app takes it, or it can't do the
 * size). Pictures go in and none come out. Looked at every few seconds.
 */
class EncoderCheck {
    private var taken = -1L
    private var made = -1L
    private var stuck = 0

    /** Whether it has stopped: twice in a row [takenNow] pictures went on and [madeNow] didn't. */
    fun stopped(takenNow: Long, madeNow: Long): Boolean {
        stuck = if (taken >= 0 && takenNow > taken + 1 && madeNow <= made) stuck + 1 else 0
        taken = takenNow
        made = madeNow
        return stuck >= 2
    }

    fun reset() {
        taken = -1
        made = -1
        stuck = 0
    }
}
