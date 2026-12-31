package io.github.korppujauho.pocketts.proto

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The line to the server as we see it, and as others' apps report theirs. */
class LineQualityTest {
    @Test
    fun pingAndLoss() {
        val q = LineQuality()
        assertNull(q.pingMs)
        assertEquals(0, q.lossPercent)
        repeat(3) { q.pinged(); q.answered(40L + it) }
        assertEquals(42, q.pingMs)
        q.pinged()
        assertEquals(42, q.pingMs, "still on its way")
        q.pinged()
        assertNull(q.pingMs, "a second without an answer")
        assertEquals(25, q.lossPercent)
        repeat(30) { q.answered(50); q.pinged() }
        assertEquals(0, q.lossPercent, "only the last half minute counts")
    }

    @Test
    fun anAnswerNobodyWaitsForIsntCounted() {
        val q = LineQuality()
        q.answered(20)
        assertNull(q.pingMs)
        q.pinged(); q.answered(20); q.answered(900)
        assertEquals(20, q.pingMs)
    }

    @Test
    fun whatAnOutageHeldBackIsLeftOut() {
        val q = LineQuality()
        repeat(6) { q.pinged() }
        q.answered(4987)
        assertNull(q.pingMs)
        q.answered(23)
        assertEquals(23, q.pingMs)
    }

    @Test
    fun someoneElsesLine() {
        val cmd = Commands.parse(
            "notifyconnectioninfo clid=7 connection_ping=23.6 connection_ping_deviation=1.2 connection_connected_time=754000 " +
                "connection_client2server_packetloss_total=0.0050 connection_server2client_packetloss_total=0.0210 " +
                "connection_bytes_sent_speech=1000 connection_bytes_sent_keepalive=200 connection_bytes_sent_control=34 " +
                "connection_bandwidth_received_last_second_total=5120",
        )
        val i = ConnectionInfo.parse(cmd)!!
        assertEquals(7, i.clientId)
        assertEquals(23.6, i.pingMs)
        assertEquals(2.1, i.lossPercent!!, 0.001)
        assertEquals(754, i.connectedSeconds)
        assertEquals(1234, i.bytesSent)
        assertNull(i.bytesReceived)
        assertEquals(5120, i.receivedPerSecond)
    }

    @Test
    fun nothingTold() {
        assertTrue(ConnectionInfo.parse(Commands.parse("notifyconnectioninfo clid=7"))!!.isEmpty)
        assertNull(ConnectionInfo.parse(Commands.parse("notifyclientleftview clid=7")))
        assertEquals("getconnectioninfo clid=7 return_code=quiet-line", ConnectionInfo.request(7, "quiet-line"))
    }
}
