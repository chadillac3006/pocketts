package io.github.korppujauho.pocketts

import android.app.NotificationManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerActions
import io.github.korppujauho.pocketts.ui.ServerScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A private message's notification opens the chat it came in. */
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

    @Test
    fun theChatComesInPlaceOfTheSettings() {
        var shown = 0
        val actions = object : ServerActions by Example.noActions {
            override fun chatShown() { shown++ }
        }
        val state = mutableStateOf(Example.chatState())
        compose.setContent { PocketTsTheme { ServerScreen(state.value, actions, startSettings = 0, voices = Example.voices()) } }
        compose.onNodeWithText("Psst", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Playback").assertExists()
        state.value = state.value.copy(chatWanted = "robin=")
        compose.onNodeWithText("Psst", substring = true).assertExists()
        compose.onNodeWithText("Playback").assertDoesNotExist()
        assertEquals(1, shown)
    }
}
