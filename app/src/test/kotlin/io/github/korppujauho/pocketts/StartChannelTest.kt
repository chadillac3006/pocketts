package io.github.korppujauho.pocketts

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.korppujauho.pocketts.proto.ServerModel
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerActions
import io.github.korppujauho.pocketts.ui.ServerScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The channel to join when connecting to a server: chosen in the list, kept, and found again. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartChannelTest {
    @get:Rule
    val compose = createComposeRule()

    private fun channels(vararg list: ServerModel.Channel) = list.associateBy { it.id }
    private val games = ServerModel.Channel(2, 0, 0, "Games")
    private val lobby = ServerModel.Channel(5, 2, 0, "Lobby")

    @Test
    fun foundWhereItIsNow() {
        val start = StartChannel("Games/Lobby", 5)
        assertEquals(start, start.among(channels(games, lobby)))
        assertEquals("renamed", StartChannel("Games/Hall", 5), start.among(channels(games, lobby.copy(name = "Hall"))))
        assertEquals("moved", StartChannel("Lobby", 5), start.among(channels(games, lobby.copy(parent = 0))))
        // Made anew: another id, and its old one is another channel's
        assertEquals(StartChannel("Games/Lobby", 9), start.among(channels(games, lobby.copy(id = 9), ServerModel.Channel(5, 0, 2, "Music"))))
        assertEquals("typed, so without an id", start, StartChannel("Games/Lobby").among(channels(games, lobby)))
        assertNull("gone", start.among(channels(games)))
    }

    @Test
    fun keptForEachServer() {
        val starts = StartChannels(RuntimeEnvironment.getApplication())
        assertNull(starts.chosen("example.com"))
        starts.choose("example.com", StartChannel("Games/Lobby", 5))
        starts.setLast("example.com", StartChannel("Music", 7))
        assertEquals("however it's typed", StartChannel("Games/Lobby", 5), starts.chosen("Example.com:9987"))
        assertNull("another server", starts.chosen("example.com:9988"))
        starts.forgetLast()
        assertNull(starts.last("example.com"))
        assertEquals("still chosen", "Games/Lobby", starts.chosen("example.com")?.path)
        starts.choose("example.com", null)
        assertNull(starts.chosen("example.com"))
    }

    @Test
    fun theServersFavouritesFollow() {
        val plain = Favorite("example.com")
        val own = Favorite("example.com", channel = "Music", channelId = 7, channelPassword = "pw")
        val other = Favorite("other.example.com")
        val lobby = StartChannel("Games/Lobby", 5)
        val chosen = Favorites.starting(listOf(plain, own, other), "Example.com:9987", null, lobby)
        assertEquals("its own channel stays, and so does another server", listOf(plain.copy(channel = "Games/Lobby", channelId = 5), own, other), chosen)
        assertEquals("taken back", listOf(plain, own, other), Favorites.starting(chosen, "example.com", lobby, null))
        // The same channel under a new name keeps its password, another one doesn't get it
        assertEquals(own.copy(channel = "Songs"), Favorites.starting(listOf(own), "example.com", own.start, StartChannel("Songs", 7)).single())
        assertEquals("", Favorites.starting(listOf(own), "example.com", own.start, lobby).single().channelPassword)
    }

    @Test
    fun chosenByHoldingTheChannel() {
        val asked = mutableListOf<String?>()
        val actions = object : ServerActions by Example.noActions {
            override fun setStartChannel(channel: ServerModel.Channel?) { asked += channel?.name }
        }
        val gaming = Example.state().tree.first { it.channel.name == "Gaming" }.channel
        val state = androidx.compose.runtime.mutableStateOf<Session.UiState>(Example.state())
        compose.setContent { PocketTsTheme { ServerScreen(state.value, actions, voices = Example.voices()) } }
        compose.onNodeWithText("Gaming").performTouchInput { longClick() }
        compose.onNodeWithText("Join here when connecting").performClick()
        assertEquals(listOf<String?>("Gaming"), asked)
        // Said in the window, and marked in the list behind it
        state.value = state.value.copy(start = StartChannel("Gaming", gaming.id))
        compose.onNodeWithText("You join here when connecting").assertExists()
        compose.onNodeWithContentDescription("You join here when connecting", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Don't join here when connecting").performClick()
        assertEquals(listOf("Gaming", null), asked)
        compose.onAllNodesWithText("Join here when connecting").assertCountEquals(0)
    }
}
