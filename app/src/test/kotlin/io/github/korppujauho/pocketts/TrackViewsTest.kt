package io.github.korppujauho.pocketts

import org.junit.Assert.assertEquals
import org.junit.Test
import org.webrtc.VideoSink
import org.webrtc.VideoTrack

/** A view and a stream's end at the same moment: once the track is let go, no view touches it (it closed the app). */
class TrackViewsTest {
    private class Track : VideoTrack(1) {
        val views = mutableListOf<VideoSink>()
        var touched = 0
        override fun addSink(sink: VideoSink) { touched++; views += sink }
        override fun removeSink(sink: VideoSink) { touched++; views -= sink }
    }

    @Test
    fun noViewTouchesATrackThatEnded() {
        val track = Track()
        val preview = VideoSink { }
        val full = VideoSink { }
        TrackViews.show(track, preview)
        TrackViews.show(track, full)
        TrackViews.leave(track, full)
        assertEquals(listOf(preview), track.views)
        TrackViews.end(track)
        TrackViews.leave(track, preview)
        TrackViews.show(track, full)
        assertEquals("left alone", 3, track.touched)
        TrackViews.end(null)
    }
}
