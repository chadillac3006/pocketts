package io.github.korppujauho.pocketts.proto

import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A connection's bad moments: another network, a tunnel, a slow handshake. It goes on whenever the server would. */
class GoingOnTest {
    private class Person(port: Int, host: String = "127.0.0.1") : TsClient.Listener, AutoCloseable {
        val down = CopyOnWriteArrayList<Boolean>()
        val heard = CopyOnWriteArrayList<String>()
        @Volatile var ended = false
        val client = TsClient(this)

        init {
            client.connect(TsClient.Options(host, port, Identity.generate(0), "Jamie"))
        }

        override fun onCommand(cmd: Command) { heard += cmd.name }
        override fun onDisconnected(reason: String?) { ended = true }
        override fun onLineDown(down: Boolean) { this.down += down }
        val on: Boolean get() = client.state == TsClient.State.CONNECTED
        override fun close() = client.disconnect()
    }

    private fun wait(seconds: Int, done: () -> Boolean): Boolean {
        val end = System.nanoTime() + seconds * 1_000_000_000L
        while (System.nanoTime() < end) {
            if (done()) return true
            Thread.sleep(20)
        }
        return done()
    }

    @Test
    fun anotherNetworkDoesntEndIt() {
        PretendServer().use { server ->
            Person(server.port).use { jamie ->
                assertTrue(wait(10) { jamie.on }, "didn't connect: ${jamie.client.end}")
                repeat(3) { n ->
                    val before = server.heardFrom.size
                    jamie.client.networkChanged("changed")
                    assertTrue(wait(5) { server.heardFrom.size > before }, "change ${n + 1}: nothing came from the new socket")
                    // Commands go both ways over it
                    jamie.client.sendCommand("hello$n")
                    assertTrue(wait(5) { server.commands.any { it.name == "hello$n" } }, "change ${n + 1}: the server didn't hear us")
                    server.command("notifyhello$n")
                    assertTrue(wait(5) { "notifyhello$n" in jamie.heard }, "change ${n + 1}: we didn't hear the server")
                }
                assertTrue(jamie.on && !jamie.ended)
            }
        }
    }

    /** A TeamSpeak 6 server goes along to a new address only once in ten seconds (four here). */
    @Test
    fun theOldNetworkIsUsedUntilTheServerAnswersOverTheNew() {
        PretendServer(followsAfterMs = 4_000).use { server ->
            Person(server.port).use { jamie ->
                assertTrue(wait(10) { jamie.on })
                jamie.client.networkChanged("changed")
                repeat(12) { n ->
                    jamie.client.sendCommand("hello$n")
                    assertTrue(wait(2) { server.commands.any { it.name == "hello$n" } }, "$n: the server didn't hear us")
                    server.command("notifyhello$n")
                    assertTrue(wait(2) { "notifyhello$n" in jamie.heard }, "$n: we didn't hear the server")
                    Thread.sleep(500)
                }
                assertEquals(2, server.heardFrom.size, "the server came along to the new address")
                assertTrue(jamie.down.isEmpty(), "${jamie.down}")
                assertTrue(jamie.on)
            }
        }
    }

    @Test
    fun leavingIsHeardWhileGoingOver() {
        PretendServer(followsAfterMs = 60_000).use { server ->
            val jamie = Person(server.port)
            assertTrue(wait(10) { jamie.on })
            jamie.client.networkChanged("changed")
            Thread.sleep(200)
            jamie.close()
            assertTrue(wait(2) { server.commands.any { it.name == "clientdisconnect" } })
        }
    }

    @Test
    fun theNewNetworkIsTakenAtOnceWhenTheOldIsGone() {
        PretendServer().use { server ->
            Person(server.port).use { jamie ->
                assertTrue(wait(10) { jamie.on })
                server.silent = true // no answer yet over the new one
                jamie.client.networkChanged("changed")
                Thread.sleep(200)
                jamie.client.dropNetwork()
                jamie.client.sendCommand("hello")
                Thread.sleep(200)
                server.silent = false
                assertTrue(wait(3) { server.commands.any { it.name == "hello" } })
                assertEquals(2, server.heardFrom.size)
                assertTrue(jamie.on)
            }
        }
    }

    @Test
    fun aConnectionThatEndedLeavesNoThread() {
        val before = Thread.getAllStackTraces().keys.toSet()
        fun left() = Thread.getAllStackTraces().keys.filter { it !in before && it.isAlive && it.name.startsWith("ts-") }
        val people = (1..3).map {
            PretendServer().use { server ->
                Person(server.port).also { jamie ->
                    assertTrue(wait(10) { jamie.on })
                    jamie.client.networkChanged("changed")
                    jamie.close()
                    assertTrue(wait(5) { jamie.ended })
                }
            }
        }
        assertTrue(wait(10) { left().isEmpty() }, "${left().map { it.name }}")
        // Asked something afterwards, it still answers
        val asked = java.util.concurrent.CountDownLatch(1)
        people[0].client.post { asked.countDown() }
        assertTrue(asked.await(2, java.util.concurrent.TimeUnit.SECONDS))
    }

    @Test
    fun aSilentServerIsWaitedForAndSaid() {
        PretendServer().use { server ->
            Person(server.port).use { jamie ->
                assertTrue(wait(10) { jamie.on })
                server.silent = true
                assertTrue(wait(8) { jamie.down.toList() == listOf(true) }, "${jamie.down}")
                // Longer than the ten seconds that used to end it
                Thread.sleep(8_000)
                assertTrue(jamie.on, "ended with ${jamie.client.end}")
                server.silent = false
                assertTrue(wait(5) { jamie.down.toList() == listOf(true, false) }, "${jamie.down}")
            }
        }
    }

    @Test
    fun aServerThatStaysSilentIsLost() {
        PretendServer().use { server ->
            Person(server.port).use { jamie ->
                assertTrue(wait(10) { jamie.on })
                jamie.client.patienceMs = 3_000
                server.silent = true
                assertTrue(wait(10) { jamie.ended })
                assertEquals(TsClient.End.LOST, jamie.client.end)
                assertTrue(jamie.client.lostConnection)
            }
        }
    }

    @Test
    fun noNetworkIsWaitedOut() {
        PretendServer().use { server ->
            Person(server.port).use { jamie ->
                assertTrue(wait(10) { jamie.on })
                jamie.client.networkAway("gone")
                jamie.client.tunnel = true
                assertTrue(wait(2) { jamie.down.toList() == listOf(true) })
                Thread.sleep(2_000)
                jamie.client.tunnel = false
                jamie.client.networkChanged("changed")
                assertTrue(wait(5) { jamie.down.toList() == listOf(true, false) }, "${jamie.down}")
                assertTrue(jamie.on)
            }
        }
    }

    @Test
    fun aNetworkChangeWhileConnectingEndsThatTry() {
        java.net.DatagramSocket(0, InetAddress.getLoopbackAddress()).use { silent ->
            Person(silent.localPort).use { jamie ->
                assertTrue(wait(5) { jamie.client.state == TsClient.State.CONNECTING })
                jamie.client.networkChanged("changed")
                assertTrue(wait(5) { jamie.ended })
                assertEquals(TsClient.End.NETWORK_GONE, jamie.client.end)
            }
        }
    }

    /** The answer the server took and the keys made here must have the same random number in them. */
    @Test
    fun aPuzzleThatComesTwiceIsAnsweredTheSame() {
        repeat(5) {
            PretendServer(puzzles = 3).use { server ->
                Person(server.port).use { jamie ->
                    assertTrue(wait(10) { jamie.on || jamie.ended })
                    assertTrue(jamie.on, "ended with ${jamie.client.end}")
                    assertEquals(1, server.alphas.size)
                }
            }
        }
    }

    @Test
    fun aLatePuzzleDoesntDisturbAConnection() {
        PretendServer().use { server ->
            Person(server.port).use { jamie ->
                assertTrue(wait(10) { jamie.on })
                server.sendOldPuzzle()
                Thread.sleep(500)
                jamie.client.sendCommand("hello")
                assertTrue(wait(5) { server.commands.any { it.name == "hello" } })
                assertTrue(jamie.on)
            }
        }
    }

    @Test
    fun theServersFloodProtectionIsToldFromABan() {
        PretendServer(refuse = "3329" to "flood prevention, please try again later").use { server ->
            Person(server.port).use { jamie ->
                assertTrue(wait(10) { jamie.ended })
                assertEquals("3329", jamie.client.refusal)
                assertTrue(jamie.client.refusedForFlooding)
            }
        }
        PretendServer(refuse = "3329" to "").use { server ->
            Person(server.port).use { jamie ->
                assertTrue(wait(10) { jamie.ended })
                assertFalse(jamie.client.refusedForFlooding)
            }
        }
    }

    @Test
    fun theOtherKindOfAddressIsTriedSecond() {
        val v6 = (1..3).map { InetAddress.getByName("2001:db8::$it") }
        val v4 = (1..3).map { InetAddress.getByName("192.0.2.$it") }
        assertEquals(listOf(v6[0], v4[0], v6[1], v6[2]), TsClient.inOrder(v6 + v4))
        assertEquals(listOf(v4[0], v6[0], v4[1], v4[2]), TsClient.inOrder(v4 + v6))
        assertEquals(v4.take(2), TsClient.inOrder(listOf(v4[0], v4[0], v4[1])))
        assertTrue(TsClient.inOrder(emptyList<Inet4Address>()).isEmpty())
    }

    @Test
    fun onlyAShortPauseOfOurOwnIsForgiven() {
        assertEquals(0, TsClient.ownPause(100))
        assertEquals(4_000, TsClient.ownPause(4_000))
        assertEquals(0, TsClient.ownPause(60_000))
    }
}
