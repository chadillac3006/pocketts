package io.github.korppujauho.pocketts

import org.webrtc.VideoSink
import org.webrtc.VideoTrack
import java.util.Collections
import java.util.WeakHashMap

/**
 * Puts a track's pictures on a view and takes them off again, one at a time with the track's end. WebRTC keeps a track's
 * views without a lock: a view that left on the main thread, just as the stream's thread let the track go, had its link
 * freed twice, and that closed the app.
 */
object TrackViews {
    private val ended = Collections.newSetFromMap(WeakHashMap<VideoTrack, Boolean>())

    @Synchronized
    fun show(track: VideoTrack, view: VideoSink) {
        if (track !in ended) track.addSink(view)
    }

    @Synchronized
    fun leave(track: VideoTrack, view: VideoSink) {
        if (track !in ended) track.removeSink(view)
    }

    /** Said before [track] is let go: no view touches it any more, and it frees those it still has by itself. */
    @Synchronized
    fun end(track: VideoTrack?) {
        if (track != null) ended += track
    }
}
