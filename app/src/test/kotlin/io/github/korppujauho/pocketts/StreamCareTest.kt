package io.github.korppujauho.pocketts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When a stream without a picture is started over, when a share's encoder counts as stopped, and a still screen's times. */
class StreamCareTest {
    @Test
    fun nothingComing() {
        val p = FirstPicture()
        repeat(9) { assertFalse("second ${it + 1}", p.startOver(packets = 0, frames = 0)) }
        assertTrue(p.startOver(0, 0))
        assertEquals(10, p.waited)
        assertFalse("nothing came: the format isn't to blame", FirstPicture.unshowable(0))
    }

    @Test
    fun packetsWithoutAWholePicture() {
        val p = FirstPicture()
        assertFalse(p.startOver(20, 0))
        repeat(3) { assertFalse(p.startOver(100L + it, 0)) }
        assertTrue("four seconds of plenty and not one picture", p.startOver(400, 0))
        assertTrue(FirstPicture.unshowable(400))
    }

    @Test
    fun wholePicturesAreGivenTime() {
        val p = FirstPicture()
        repeat(9) { assertFalse(p.startOver(200L * it, frames = it.toLong() + 1)) }
        assertTrue("whole ones came and none could be shown", p.startOver(2000, 10))
    }

    @Test
    fun anEncoderThatStops() {
        val e = EncoderCheck()
        assertFalse(e.stopped(30, 29))
        assertFalse(e.stopped(120, 119))
        assertFalse("once can be chance", e.stopped(210, 119))
        assertTrue(e.stopped(300, 119))
    }

    @Test
    fun aStillScreenIsNoStoppedEncoder() {
        val e = EncoderCheck()
        assertFalse(e.stopped(30, 30))
        repeat(5) { assertFalse(e.stopped(31L, 30)) } // nothing goes in, nothing comes out
        e.reset()
        assertFalse(e.stopped(500, 30))
    }

    @Test
    fun theSamePictureAgainIsNewer() {
        assertEquals("a new one keeps its time", 500L, PhoneScreen.stampFor(own = 500, last = 400, now = 900))
        assertEquals("the same again: now", 900L, PhoneScreen.stampFor(own = 400, last = 400, now = 900))
        assertEquals("and always later than the last", 951L, PhoneScreen.stampFor(own = 400, last = 950, now = 900))
    }
}
