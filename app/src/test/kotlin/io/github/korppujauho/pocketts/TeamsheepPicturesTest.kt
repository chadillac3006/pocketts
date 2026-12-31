@file:OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)

package io.github.korppujauho.pocketts

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import io.github.korppujauho.pocketts.proto.ConnectionInfo
import io.github.korppujauho.pocketts.ui.ConnectScreen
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

    @get:Rule
    val compose = androidx.compose.ui.test.junit4.createComposeRule()

    private val line = mutableStateOf(Session.Line(24, 0))

    private fun path(name: String) = "${roborazziSystemPropertyOutputDirectory()}/teamsheep/$name.png"
    private fun shot(name: String, colors: TsColors = TsColors.Dark, content: @Composable () -> Unit) =
        captureRoboImage(path(name)) { PocketTsTheme(colors) { content() } }

    // A window over the screen: the whole screen is captured
    private fun window(name: String, act: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.setContent { PocketTsTheme { content() } }
        compose.waitForIdle()
        act()
        compose.waitForIdle()
        captureScreenRoboImage(path(name))
    }

    @Composable
    private fun Server(state: Session.UiState = Example.state(), view: View = View.CHANNELS) =
        ServerScreen(state, Example.noActions, voices = Example.voices(setOf(4)), startView = view, line = line)

    @Test
    fun server() = shot("server") { Server() }

    @Test
    fun light() = shot("light", TsColors.Light) { Server() }

    @Test
    fun chat() = shot("chat") { Server(Example.chatState(), View.CHAT) }

    @Test
    fun watching() = shot("stream") {
        CompositionLocalProvider(LocalVideoStill provides StreamExample.game()) { Server(StreamExample.watching()) }
    }

    @Test
    fun sharing() = shot("sharing") {
        CompositionLocalProvider(LocalVideoStill provides StreamExample.camera()) { Server(StreamExample.sharing()) }
    }

    @Test
    fun shareScreen() = window("golive") {
        Server()
        ShareDialog(onCamera = { _, _, _ -> }, onScreen = { _, _ -> }, onDismiss = {}, canBoth = true, startScreen = true, screenOptions = ShareOptions(1080, 60, 6700, 0))
    }

    @Test
    fun connect() = shot("connect") {
        ConnectScreen(
            "Jamie", "ts.example.com", "", listOf(
                Favorite("ts.example.com", "Friends", auto = true),
                Favorite("voice.example.org:9988"),
                Favorite("192.0.2.10:9987", "Test server", folder = "Work"),
            ), null, Example.noConnect, settingsActions = Example.noSettings,
        )
    }

    @Test
    fun person() = window("person") {
        val s = Example.state()
        Server(s)
        PersonSheet(
            s.client(4)!!, s.serverKey, isSelf = false, volume = 1.2f, onVolume = {}, onPoke = {}, onChat = {}, onDismiss = {}, onWhisper = {},
            line = ConnectionInfo(4, pingMs = 31.0, lossPercent = 0.2, connectedSeconds = 5_460, bytesSent = 12_400_000, bytesReceived = 48_900_000, sentPerSecond = 5_200, receivedPerSecond = 9_800),
            onLine = {},
        )
    }

    @Test
    fun about() {
        val example = io.github.korppujauho.pocketts.ui.AboutApp(BuildConfig.VERSION_NAME.removeSuffix("-debug"), "GitHub")
        window("about", act = { compose.onNodeWithText("Source code").performScrollTo() }) {
            SettingsContent(VoiceSettings(), Example.noSettings, {}, startTab = 4, modifier = Modifier.fillMaxSize(), about = example)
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
        CompositionLocalProvider(LocalVideoStill provides StreamExample.game()) { Server(StreamExample.watching()) }
    }
}
