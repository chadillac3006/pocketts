package io.github.korppujauho.pocketts.proto

import io.github.korppujauho.pocketts.proto.Reconnect.Retry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReconnectTest {
    private fun Reconnect.lost(refusal: String? = null, flooded: Boolean = false) = ended(lost = true, wasConnected = true, refusal, flooded)

    @Test
    fun aLostConnectionIsRetriedWithGrowingWaits() {
        val r = Reconnect()
        assertEquals(Retry(2, 1), r.lost())
        assertEquals(Retry(4, 2), r.lost())
        repeat(12) { r.lost() }
        assertEquals(Retry(30, 15), r.lost())
        repeat(5) { r.lost() }
        assertNull(r.lost(), "after twenty tries it gives up")
        r.connected()
        assertEquals(Retry(2, 1), r.lost())
    }

    @Test
    fun kicksAndFirstConnectionsAreNotRetried() {
        assertNull(Reconnect().ended(lost = false, wasConnected = true, refusal = null))
        assertNull(Reconnect().ended(lost = true, wasConnected = false, refusal = null))
        for (id in listOf("3329", "781", "519", "520", "1541")) {
            val r = Reconnect()
            r.lost()
            assertNull(r.lost(id), id)
        }
    }

    @Test
    fun aFirstTryTheNetworkCutShortGoesAgainTwice() {
        val r = Reconnect()
        assertTrue(r.firstTryAgain(TsClient.End.NETWORK_GONE))
        assertTrue(r.firstTryAgain(TsClient.End.NO_SUCH_HOST))
        assertFalse(r.firstTryAgain(TsClient.End.NETWORK_GONE), "then the person is told")
        for (end in listOf(TsClient.End.NO_ANSWER, TsClient.End.REFUSED, TsClient.End.BANNED, TsClient.End.KICKED, null)) {
            assertFalse(Reconnect().firstTryAgain(end), "$end is told right away")
        }
    }

    @Test
    fun theOldConnectionStillThereIsWaitedOut() {
        // Also when the first connection was never up: the app was closed and opened again
        val r = Reconnect()
        assertEquals(Retry(8, 1, waitingForOld = true), r.ended(lost = false, wasConnected = false, refusal = "521"))
        repeat(11) { r.lost("521") }
        assertNull(r.ended(lost = false, wasConnected = true, refusal = "521"))
    }

    /**
     * The server's own arithmetic, as measured: 46 to 54 seconds' worth of connections are free, each costs 12.5 of
     * them, and one second is forgiven a second. Whatever happens, our tries never use it up.
     */
    @Test
    fun ourPaceNeverLocksUsOut() {
        for (start in 0..3) {
            val r = Reconnect()
            var used = 12.5
            for (i in 0 until 14) {
                val again = r.lost(if (i < start) null else "521") ?: break
                used = maxOf(0.0, used - again.seconds) + 12.5
                assertTrue(used < 46, "start $start, try $i: $used")
            }
        }
    }

    @Test
    fun aPauseTheServerWantsIsKept() {
        val r = Reconnect()
        r.lost()
        repeat(8) { assertEquals(Retry(30, 1), r.lost("3329", flooded = true)) }
        assertNull(r.lost("3329", flooded = true))
        // Someone who only wants to connect is told
        assertNull(Reconnect().ended(lost = false, wasConnected = false, refusal = "3329", flooded = true))
    }
}
