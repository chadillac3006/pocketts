@file:OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class, coil3.annotation.DelicateCoilApi::class)

package io.github.korppujauho.pocketts

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import io.github.korppujauho.pocketts.proto.ConnectionInfo
import io.github.korppujauho.pocketts.ui.ConnectScreen
import io.github.korppujauho.pocketts.ui.FavoriteDialog
import io.github.korppujauho.pocketts.ui.LocalVideoStill
import io.github.korppujauho.pocketts.ui.PersonSheet
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerScreen
import io.github.korppujauho.pocketts.ui.SettingsContent
import io.github.korppujauho.pocketts.ui.ShareDialog
import io.github.korppujauho.pocketts.ui.TsColors
import io.github.korppujauho.pocketts.ui.UpdateDialog
import io.github.korppujauho.pocketts.ui.View
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Teamsheep's pictures for the README (docs/screenshots/teamsheep/), in the size of a Pixel 11 Pro XL: 1344 x 2992. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w448dp-h997dp-xxhdpi", sdk = [36])
class TeamsheepPicturesTest {
    init {
        io.github.korppujauho.pocketts.ui.chatNow = { Example.T0 + 600_000 }
    }

    // The people's and the chat's pictures, as if the server had sent them
    @org.junit.Before
    fun pictures() = coil3.SingletonImageLoader.setUnsafe(Squad.loader())

    @org.junit.After
    fun noPictures() = coil3.SingletonImageLoader.reset()

    @get:Rule
    val compose = androidx.compose.ui.test.junit4.createComposeRule()

    private val line = mutableStateOf(Session.Line(24, 0))

    private fun path(name: String) = "${roborazziSystemPropertyOutputDirectory()}/teamsheep/$name.png"
    private fun shot(name: String, colors: TsColors = TsColors.Dark, content: @Composable () -> Unit) = window(name, colors = colors, content = content)

    // A window over the screen: the whole screen is captured
    private fun window(name: String, act: () -> Unit = {}, colors: TsColors = TsColors.Dark, content: @Composable () -> Unit) {
        compose.setContent { PocketTsTheme(colors) { content() } }
        settle()
        act()
        settle()
        captureScreenRoboImage(path(name))
    }

    // The pictures come from other threads
    private fun settle() = repeat(10) {
        compose.waitForIdle()
        Thread.sleep(30)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
    }

    @Composable
    private fun Server(state: Session.UiState = Squad.state(), view: View = View.CHANNELS) =
        ServerScreen(state, Example.noActions, voices = Example.voices(setOf(Squad.NOVA, Squad.SAM)), startView = view, line = line)

    @Test
    fun server() = shot("server") { Server() }

    /** The channel to join when connecting: held in the list, before it's chosen. */
    @Test
    fun startChannel() = window("start-channel", act = { compose.onNodeWithText("Frozen Gate").performTouchInput { longClick() } }) {
        Server(Squad.state().copy(start = null))
    }

    @Test
    fun startChannelInFavourite() = window("start-favourite") {
        Connect()
        FavoriteDialog(
            Favorite("nightfall.example.com", "Nightfall Gaming", nickname = "Jamie", auto = true, channel = "Frozen Gate", channelId = 2),
            onSave = {}, onDelete = {}, onDismiss = {},
        )
    }

    @Test
    fun lastChannel() = window("last-channel", act = { compose.onNodeWithText("Allow joining spacer channels").performScrollTo() }) {
        val actions = object : io.github.korppujauho.pocketts.ui.SettingsActions by Example.noSettings {
            override fun identities() = listOf(io.github.korppujauho.pocketts.ui.IdentityInfo("main", "Main", "Jamie", isDefault = true, level = 24))
        }
        SettingsContent(VoiceSettings(lastChannel = true), actions, {}, startTab = 0, modifier = Modifier.fillMaxSize())
    }

    @Test
    fun light() = shot("light", TsColors.Light) { Server() }

    @Test
    fun chat() = shot("chat") { Server(Squad.chat(), View.CHAT) }

    @Test
    fun watching() = shot("stream") {
        CompositionLocalProvider(LocalVideoStill provides Squad.pilot()) { Server(Squad.watching(Squad.NOVA)) }
    }

    @Test
    fun watchingTheGround() = shot("stream-ground") {
        CompositionLocalProvider(LocalVideoStill provides Squad.ground()) { Server(Squad.watching(Squad.SAM)) }
    }

    @Test
    fun background() {
        val picture = Squad.still("squad-background.jpg")
        compose.setContent {
            PocketTsTheme(TsColors.Dark.overPicture(0.45f), picture = picture, solid = TsColors.Dark) { Server() }
        }
        settle()
        captureScreenRoboImage(path("background"))
    }

    @Test
    fun whatsNew() = window("whats-new") {
        SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 4, modifier = Modifier.fillMaxSize(), about = installed)
        io.github.korppujauho.pocketts.ui.WhatsNewDialog(BuildConfig.VERSION_NAME.removeSuffix("-debug"), WhatsNew.load(RuntimeEnvironment.getApplication()), updates = true) {}
    }

    @Test
    fun sharing() = shot("sharing") {
        CompositionLocalProvider(LocalVideoStill provides Squad.ground()) { Server(Squad.sharing()) }
    }

    @Test
    fun shareScreen() = window("golive") {
        Server()
        ShareDialog(onCamera = { _, _, _ -> }, onScreen = { _, _ -> }, onDismiss = {}, canBoth = true, startScreen = true, screenOptions = ShareOptions(1080, 60, 6700, 0))
    }

    @Test
    fun connect() = shot("connect") { Connect() }

    @Composable
    private fun Connect() {
        ConnectScreen(
            "Jamie", "nightfall.example.com", "", listOf(
                Favorite("nightfall.example.com", "Nightfall Gaming", auto = true),
                Favorite("ranked.example.com", "Ranked Nights", folder = "Gaming"),
                Favorite("coop.example.org:9988", "Co-op Crew", folder = "Gaming"),
                Favorite("192.0.2.10:9987", "Test server", folder = "Work"),
            ), null, Example.noConnect, settingsActions = Example.noSettings,
        )
    }

    @Test
    fun person() = window("person") {
        val s = Squad.state()
        Server(s)
        PersonSheet(
            s.client(Squad.NOVA)!!, s.serverKey, isSelf = false, volume = 1.2f, onVolume = {}, onPoke = {}, onChat = {}, onDismiss = {}, onWhisper = {},
            line = ConnectionInfo(Squad.NOVA, pingMs = 31.0, lossPercent = 0.2, connectedSeconds = 5_460, bytesSent = 12_400_000, bytesReceived = 48_900_000, sentPerSecond = 5_200, receivedPerSecond = 9_800),
            onLine = {},
        )
    }

    // As the version from GitHub says it, and not this test build
    private val installed = io.github.korppujauho.pocketts.ui.AboutApp(BuildConfig.VERSION_NAME.removeSuffix("-debug"), "GitHub")

    @Test
    fun about() {
        window("about", act = { compose.onNodeWithText("Source code").performScrollTo() }) {
            SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 4, modifier = Modifier.fillMaxSize(), about = installed)
        }
    }

    @Test
    fun capture() = shot("settings") { SettingsContent(VoiceSettings(aiNoiseRemoval = true), Example.noSettings, {}, startTab = 2, modifier = Modifier.fillMaxSize()) }

    @Test
    fun update() = window("update") {
        Server()
        UpdateDialog("0.2.0", "https://example.com", installed = "0.1.0") {}
    }

    @Test
    @Config(qualifiers = "w997dp-h448dp-land-xxhdpi")
    fun fullScreen() = window("fullscreen", act = {
        compose.onNodeWithContentDescription(RuntimeEnvironment.getApplication().getString(R.string.stream_full_screen)).performClick()
    }) {
        CompositionLocalProvider(LocalVideoStill provides Squad.pilot()) { Server(Squad.watching(Squad.NOVA)) }
    }

    @Test
    @Config(qualifiers = "w997dp-h448dp-land-xxhdpi")
    fun fullScreenGround() = window("fullscreen-ground", act = {
        compose.onNodeWithContentDescription(RuntimeEnvironment.getApplication().getString(R.string.stream_full_screen)).performClick()
    }) {
        CompositionLocalProvider(LocalVideoStill provides Squad.ground()) { Server(Squad.watching(Squad.SAM)) }
    }
}
