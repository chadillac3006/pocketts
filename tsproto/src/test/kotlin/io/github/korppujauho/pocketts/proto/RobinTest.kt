package io.github.korppujauho.pocketts.proto

import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue

/**
 * Robin, a second person on the test server while the app is tried out on an emulator (scripts/phone): does what the
 * lines of the file "say" ask for, and writes what happens on the server to "heard". Skipped without TS_ROBIN_DIR.
 */
class RobinTest {
    private val dir = System.getenv("TS_ROBIN_DIR").orEmpty()
    private val server = System.getenv("TS_TEST_SERVER").orEmpty()
    private val heard by lazy { File(dir, "heard") }
    private val model = ServerModel()
    private val connected = CountDownLatch(1)
    @Volatile private var gone: String? = null

    @Synchronized
    private fun hear(line: String) = heard.appendText(line.replace("\n", " ") + "\n")

    // Everyone's voice together: how many pieces came, and the longest wait between two since it was last asked
    @Volatile private var pieces = 0
    @Volatile private var longest = 0L
    private var lastPiece = 0L

    private val listener = object : TsClient.Listener {
        override fun onConnected(clientId: Int) {
            hear("connected")
            connected.countDown()
        }

        override fun onDisconnected(reason: String?) {
            gone = reason ?: "left"
            hear("gone $gone")
        }

        private val voices = HashMap<Int, Int>()
        override fun onVoice(voice: TsClient.Voice) {
            val now = System.nanoTime() / 1_000_000
            if (pieces > 0) longest = maxOf(longest, now - lastPiece)
            lastPiece = now
            pieces++
            if (voice.data.isEmpty()) hear("voice ${name(voice.clientId)} ${voices.remove(voice.clientId) ?: 0}")
            else voices.merge(voice.clientId, 1, Int::plus)
        }

        override fun onCommand(cmd: Command) {
            when (cmd.name) {
                "channellistfinished" -> client.sendCommand("channelsubscribeall")
                "notifychannelcreated" -> client.sendCommand(Commands.build("channelsubscribe", "cid" to cmd["cid"]))
                "notifytextmessage" -> hear("text ${cmd["invokername"]}|${cmd["targetmode"]}|${cmd["msg"]}")
                "notifyclientpoke" -> hear("poke ${cmd["invokername"]}|${cmd["msg"]}")
                "notifyclientupdated" -> hear("updated ${name(cmd["clid"]?.toIntOrNull() ?: 0)} ${cmd.params.filterKeys { it != "clid" }}")
                "notifystreamstarted" -> hear("stream-on ${name(cmd["clid"]?.toIntOrNull() ?: 0)} ${cmd.params.filterKeys { it != "id" }}")
                "notifystreamstopped" -> hear("stream-off")
                "notifyclientleftview" -> for (g in cmd.groups) hear("left ${name(g["clid"]?.toIntOrNull() ?: 0)} ${cmd["reasonid"]}")
                "error" -> if (cmd["id"] != "0") hear("refused ${cmd["id"]} ${cmd["msg"]} ${cmd["return_code"]}")
            }
            val before = model.clients.keys.toSet()
            model.apply(cmd)
            for (id in model.clients.keys - before) hear("came ${name(id)} ${model.channels[model.clients[id]?.channel]?.name}")
            if (cmd.name == "notifyclientmoved") hear("moved ${name(cmd["clid"]?.toIntOrNull() ?: 0)} ${model.channels[cmd["ctid"]?.toIntOrNull()]?.name}")
        }
    }
    private val client: TsClient = TsClient(listener) { }

    private fun name(id: Int) = model.clients[id]?.nickname ?: "?$id"
    private fun person(name: String) = model.clients.values.firstOrNull { it.nickname == name }?.id
    private fun channel(name: String) = model.channels.values.firstOrNull { it.name == name }?.id

    @Test
    fun robin() {
        assumeTrue(dir.isNotEmpty() && server.isNotEmpty(), "TS_ROBIN_DIR and TS_TEST_SERVER not set")
        client.connect(TsClient.Options(server.substringBeforeLast(':'), server.substringAfterLast(':').toInt(), Identity.generate(8), "Robin"))
        assertTrue(connected.await(20, TimeUnit.SECONDS), "Robin didn't connect: $gone")
        val asked = File(dir, "say")
        var read = 0
        val end = System.currentTimeMillis() + 90 * 60_000L
        while (System.currentTimeMillis() < end && gone == null) {
            val lines = if (asked.exists()) asked.readLines() else emptyList()
            for (line in lines.drop(read)) {
                read++
                val what = line.substringBefore(' ')
                val rest = line.substringAfter(' ', "")
                val (a, b) = rest.substringBefore('|') to rest.substringAfter('|', "")
                client.post {
                    when (what) {
                        "text" -> client.sendCommand(Commands.build("sendtextmessage", "targetmode" to 2, "target" to 0, "msg" to rest))
                        "pm" -> client.sendCommand(Commands.build("sendtextmessage", "targetmode" to 1, "target" to person(a), "msg" to b))
                        "poke" -> client.sendCommand(Commands.build("clientpoke", "clid" to person(a), "msg" to b))
                        "key" -> client.sendCommand(Commands.build("privilegekeyuse", "token" to rest, "return_code" to "key"))
                        "create" -> client.sendCommand(Commands.build("channelcreate", "channel_name" to a, "channel_password" to Crypto.hashPassword(b).ifEmpty { null }, "channel_flag_permanent" to 1, "return_code" to "create"))
                        "delete" -> client.sendCommand(Commands.build("channeldelete", "cid" to channel(rest), "force" to 1, "return_code" to "delete"))
                        "go" -> client.sendCommand(Commands.build("clientmove", "cid" to channel(a), "clid" to client.clientId, "cpw" to Crypto.hashPassword(b).ifEmpty { null }, "return_code" to "go"))
                        "move" -> client.sendCommand(Commands.build("clientmove", "cid" to channel(b), "clid" to person(a), "return_code" to "move"))
                        "count" -> { hear("count $a $pieces $longest"); longest = 0 }
                        // The group Robin has from the key: the server's admins
                        "admin" -> client.sendCommand(Commands.build("servergroupaddclient", "sgid" to model.clients[client.clientId]?.serverGroups?.first(), "cldbid" to model.clients[person(a)]?.databaseId, "return_code" to "admin"))
                        "where" -> hear("where " + model.clients.values.filter { it.type == 0 }.joinToString(";") { "${it.nickname}@${model.channels[it.channel]?.name}${if (it.inputMuted) " mic-off" else ""}${if (it.outputMuted) " sound-off" else ""}${if (it.away) " away" else ""}" })
                    }
                }
                if (what == "talk") talk(rest.toLong())
                if (what == "quit") {
                    client.disconnect("bye")
                    Thread.sleep(1000)
                    return
                }
            }
            Thread.sleep(200)
        }
        assertTrue(gone == null, "Robin was lost: $gone")
    }

    // Opus's frame of silence: real voice to the app, and nothing to hear
    private fun talk(ms: Long) {
        val frame = byteArrayOf(0xF8.toByte(), 0xFF.toByte(), 0xFE.toByte())
        var at = System.nanoTime()
        val stop = at + ms * 1_000_000
        while (at < stop) {
            client.sendVoice(4, frame)
            at += 20_000_000
            val wait = (at - System.nanoTime()) / 1_000_000
            if (wait > 0) Thread.sleep(wait)
        }
        client.sendVoiceStop(4)
    }
}
