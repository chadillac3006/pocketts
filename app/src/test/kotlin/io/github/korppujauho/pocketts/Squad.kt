package io.github.korppujauho.pocketts

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options
import io.github.korppujauho.pocketts.proto.Chat
import io.github.korppujauho.pocketts.proto.Commands
import io.github.korppujauho.pocketts.proto.Pictures
import io.github.korppujauho.pocketts.proto.ServerModel
import io.github.korppujauho.pocketts.proto.Streams

/**
 * The README's example server: a made-up gaming community whose squad plays a made-up space game. Nova flies and covers the
 * others on the ground; four of them stream. The game's pictures are drawn for Teamsheep: no real game, ship or place.
 */
object Squad {
    private val people = listOf("Jamie", "Alex", "Mia", "Sam", "Jo", "Nova", "Leo", "Kai", "Quinn", "Riley", "Robin")
    private const val ME = 1
    const val SAM = 4
    const val NOVA = 6
    private const val OPS = 2
    private val photo = Pictures.pictureMessage("2026-12-30_22-14-08_landing.jpg", OPS)

    private fun bitmap(name: String): Bitmap = Squad::class.java.getResourceAsStream("/$name")!!.use { BitmapFactory.decodeStream(it) }
    fun still(name: String): ImageBitmap = bitmap(name).asImageBitmap()

    /** What Nova streams: the cockpit, over the bunker. */
    fun pilot() = still("stream-pilot.jpg")

    /** What Sam streams: the same fight from the ground, with Nova's ship above. */
    fun ground() = still("stream-ground.jpg")

    private fun uid(n: Int) = java.util.Base64.getEncoder().encodeToString(ByteArray(20) { n.toByte() })

    /** Gives each person's picture and the chat's, as the server would. */
    fun loader(): ImageLoader {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val faces = bitmap("squad-avatars.jpg")
        return ImageLoader.Builder(context).components {
            add(Fetcher.Factory<TsFile> { file, _: Options, _ ->
                Fetcher {
                    val n = file.version.removePrefix("a").toIntOrNull()
                    val b = if (n != null) Bitmap.createBitmap(faces, (n - 1) * 192, 0, 192, 192) else bitmap("squad-photo.jpg")
                    ImageFetchResult(BitmapDrawable(context.resources, b).asImage(), isSampled = false, dataSource = DataSource.DISK) as FetchResult
                }
            })
        }.build()
    }

    private fun model(): ServerModel {
        val m = ServerModel()
        fun cmd(s: String) = m.apply(Commands.parse(s))
        cmd("initserver virtualserver_name=Nightfall\\sGaming aclid=$ME")
        cmd(
            "channellist cid=1 cpid=0 channel_order=0 channel_name=Lobby channel_flag_default=1" +
                "|cid=8 cpid=0 channel_order=1 channel_name=[cspacer]Space\\sOps channel_flag_permanent=1" +
                "|cid=2 cpid=0 channel_order=8 channel_name=Frozen\\sGate channel_description=Tonight\\sat\\s9:\\sthe\\sbunker\\srun.\\sWatch\\sthe\\spilot\\sor\\sthe\\sground\\steam\\slive." +
                "|cid=3 cpid=0 channel_order=2 channel_name=Flight\\sWing" +
                "|cid=9 cpid=0 channel_order=3 channel_name=[cspacer1]More\\sgames channel_flag_permanent=1" +
                "|cid=4 cpid=0 channel_order=9 channel_name=Ranked" +
                "|cid=5 cpid=0 channel_order=4 channel_name=Co-op\\snight channel_flag_password=1" +
                "|cid=6 cpid=0 channel_order=5 channel_name=AFK",
        )
        fun person(n: Int, cid: Int, extra: String = "") = cmd(
            "notifycliententerview ctid=$cid clid=$n client_nickname=${people[n - 1]} client_type=0 client_talk_power=75 " +
                "client_unique_identifier=${uid(n)} client_flag_avatar=a$n $extra",
        )
        person(NOVA, OPS, "client_is_streaming=1")
        person(SAM, OPS, "client_is_streaming=1")
        person(2, OPS, "client_is_streaming=1")
        person(3, OPS, "client_is_streaming=1")
        person(7, OPS)
        person(5, OPS, "client_input_muted=1")
        person(ME, OPS)
        person(8, 3)
        person(9, 4)
        person(10, 4, "client_is_streaming=1")
        person(11, 6, "client_away=1")
        return m
    }

    fun state(m: ServerModel = model()) = Session.UiState(
        phase = Session.Phase.CONNECTED,
        address = "nightfall.example.com",
        serverName = m.serverName,
        tree = m.tree(),
        ownId = ME,
        ownChannel = OPS,
        start = StartChannel("Frozen Gate", OPS),
        micAllowed = true,
        voice = VoiceSettings(activation = VoiceSettings.Activation.PTT),
        badges = m.clients.values.associate { it.id to m.badges(it) },
    )

    fun watching(who: Int) = state().copy(stream = StreamExample.watching().stream.copy(watching = who))

    /** Our own screen, live to the squad. */
    fun sharing() = state().copy(
        stream = StreamExample.sharing().stream.copy(sharing = Streams.Kind.SCREEN, shareSound = true, viewers = 4, shareFlash = false, zoomMax = 1f),
    )

    fun chat(): Session.UiState {
        val m = model()
        val chat = Chat()
        var t = Example.T0
        chat.now = { t.also { t += 40_000 } }
        fun say(n: Int, text: String) = chat.handle(
            Commands.parse(Commands.build("notifytextmessage", "targetmode" to 2, "msg" to text, "invokerid" to n, "invokername" to people[n - 1], "invokeruid" to uid(n))), m,
        )
        say(3, "Landing was clean last night $photo")
        say(SAM, "Gate team is set. Nova, we need cover")
        say(NOVA, "On my way in. **Heads down**, guns hot in 10")
        say(ME, "Watching both of you live, this is great")
        say(2, "That strafing run! :D")
        say(7, "Next one Friday at 9: https://example.com/ops")
        return state(m).copy(chat = chat.keys().associateWith { chat.entries(it) })
    }
}
