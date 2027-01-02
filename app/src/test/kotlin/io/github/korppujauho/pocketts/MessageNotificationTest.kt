package io.github.korppujauho.pocketts

import android.app.NotificationManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.korppujauho.pocketts.proto.ServerModel
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerActions
import io.github.korppujauho.pocketts.ui.ServerScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A private message's notification opens the chat it came in, and a person's window the chat with them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MessageNotificationTest {
    @get:Rule
    val compose = createComposeRule()

    private val app = RuntimeEnvironment.getApplication()
    private val notifications = app.getSystemService(NotificationManager::class.java)

    @Test
    fun eachOpensItsOwnChat() {
        ConnectionService.notifyMessage(app, "Robin", "Psst", "robin=")
        ConnectionService.notifyMessage(app, "Noa", "Hello", "noa=")
        ConnectionService.notifyMessage(app, "Lee poked you", "")
        val chats = notifications.activeNotifications.sortedBy { it.id }
            .map { shadowOf(it.notification.contentIntent).savedIntent.getStringExtra(ConnectionService.EXTRA_CHAT) }
        assertEquals(listOf("robin=", "noa=", null), chats)
    }

    @Test
    fun goneOnceTheAppIsOnScreen() {
        ConnectionService.notifyMessage(app, "Robin", "Psst", "robin=")
        ConnectionService.clearMessages(app)
        assertEquals(0, notifications.activeNotifications.size)
    }

    private fun settingsOpen() = compose.onAllNodesWithText("Playback").fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theChatComesInPlaceOfTheSettings() {
        var shown = 0
        val actions = object : ServerActions by Example.noActions {
            override fun chatShown() { shown++ }
        }
        val state = mutableStateOf(Example.chatState())
        compose.setContent { PocketTsTheme { ServerScreen(state.value, actions, startSettings = 0, settingsActions = Example.noSettings, voices = Example.voices()) } }
        compose.onNodeWithText("Psst", substring = true).assertDoesNotExist()
        assertTrue(settingsOpen())
        state.value = state.value.copy(chatWanted = "robin=")
        compose.onNodeWithText("Psst", substring = true).assertExists()
        assertFalse(settingsOpen())
        assertEquals(1, shown)
    }

    /** A private chat gets its tab a moment after it's opened: what's typed until then must not go to the channel. */
    @Test
    fun aPersonsChatOnceItHasItsTab() {
        val opened = mutableListOf<String>()
        val actions = object : ServerActions by Example.noActions {
            override fun openPrivate(person: ServerModel.Client) { opened += person.nickname }
        }
        val state = mutableStateOf<Session.UiState>(Example.state())
        compose.setContent { PocketTsTheme { ServerScreen(state.value, actions, voices = Example.voices()) } }
        compose.onNodeWithText("Noa").performClick()
        compose.onAllNodesWithText("Chat").onLast().performClick()
        assertEquals(listOf("Noa"), opened)
        compose.onNodeWithText("Message to", substring = true).assertDoesNotExist()
        state.value = state.value.copy(privateTabs = listOf(Session.PrivateTab("noa=", "Noa")), chatWanted = "noa=")
        compose.onNodeWithText("Message to Noa", substring = true).assertExists()
    }
}
