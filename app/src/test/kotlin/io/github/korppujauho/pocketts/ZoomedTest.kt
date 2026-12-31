package io.github.korppujauho.pocketts

import io.github.korppujauho.pocketts.ui.Zoomed
import org.junit.Assert.assertEquals
import org.junit.Test

/** Zooming a stream on the full screen, and voices catching up after the network stood still. */
class ZoomedTest {
    private val w = 1000f
    private val h = 500f

    @Test
    fun theSpotUnderTheFingersStays() {
        val z = Zoomed().moved(2f, 0f, 0f, 750f, 250f, w, h)
        assertEquals(2f, z.scale)
        // Where the picture's point under the fingers is drawn now: middle + (point - middle) * scale + shift
        assertEquals(750f, 500f + (750f - 500f) * z.scale + z.x, 0.01f)
        assertEquals(0f, z.y, 0.01f)
    }

    @Test
    fun noEmptyEdges() {
        val z = Zoomed().moved(2f, 5000f, -5000f, 500f, 250f, w, h)
        assertEquals("the left edge at the screen's", Zoomed(2f, 500f, -250f), z)
        assertEquals("back at 1x it's in its place", Zoomed(), z.moved(0.1f, 40f, 40f, 0f, 0f, w, h))
        assertEquals("not larger than five times", Zoomed.MOST, Zoomed().moved(30f, 0f, 0f, 500f, 250f, w, h).scale)
        assertEquals("a drag at 1x moves nothing", Zoomed(), Zoomed().moved(1f, 80f, 20f, 500f, 250f, w, h))
    }

    @Test
    fun aDoubleTap() {
        val z = Zoomed().doubleTapped(0f, 0f, w, h)
        assertEquals(Zoomed(2f, 500f, 250f), z)
        assertEquals(Zoomed(), z.doubleTapped(900f, 10f, w, h))
    }

    @Test
    fun voicesCatchUp() {
        assertEquals(0, VoicePlayer.tooOld(3))
        assertEquals(0, VoicePlayer.tooOld(30))
        assertEquals("only the newest 120 ms are kept", 25, VoicePlayer.tooOld(31))
    }
}
