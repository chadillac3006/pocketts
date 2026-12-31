package io.github.korppujauho.pocketts

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.korppujauho.pocketts.proto.ConnectionInfo
import io.github.korppujauho.pocketts.ui.LineCard
import io.github.korppujauho.pocketts.ui.LineGrade
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ServerScreen
import io.github.korppujauho.pocketts.ui.lineGrade
import io.github.korppujauho.pocketts.ui.lineRows
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Our line to the server in the channels' header, the notice while nothing comes, and someone else's line in their window. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class LineViewsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theHeaderFollowsTheLine() {
        val line = mutableStateOf(Session.Line(24, 0))
        compose.setContent { PocketTsTheme { ServerScreen(Example.state(), Example.noActions, line = line) } }
        compose.onNodeWithText("24 ms", substring = true).assertExists()
        line.value = Session.Line(180, 7)
        compose.onNodeWithText("Packet loss", substring = true).assertExists()
        line.value = Session.Line(null, 40)
        compose.onNodeWithText("No answer").assertExists()
    }

    @Test
    fun aSilentServerIsSaidWhileItLasts() {
        val state = mutableStateOf(Example.state().copy(lineDown = true))
        compose.setContent { PocketTsTheme { ServerScreen(state.value, Example.noActions) } }
        compose.onNodeWithText("Connection lost").assertExists()
        state.value = Example.state()
        compose.onAllNodesWithText("Connection lost").assertCountEquals(0)
    }

    @Test
    fun grades() {
        assertEquals(LineGrade.GOOD, lineGrade(Session.Line(40, 0)))
        assertEquals(LineGrade.FAIR, lineGrade(Session.Line(150, 0)))
        assertEquals(LineGrade.FAIR, lineGrade(Session.Line(40, 3)))
        assertEquals(LineGrade.POOR, lineGrade(Session.Line(40, 12)))
        assertEquals(LineGrade.POOR, lineGrade(Session.Line(null, 3)))
    }

    @Test
    fun someonesLine() {
        val info = ConnectionInfo(5, pingMs = 23.6, lossPercent = 2.1, connectedSeconds = 754, bytesSent = 1_234_567, sentPerSecond = 5120)
        assertEquals(listOf("24 ms", "2.1 %", "12 min 34 s", "5.1 kB/s", "1.2 MB"), lineRows(info).map { it.second })
        var asked = 0
        val told = mutableStateOf<ConnectionInfo?>(null)
        compose.setContent { PocketTsTheme { LineCard(told.value) { asked++ } } }
        compose.waitForIdle()
        assertEquals("asked for when it opens", 1, asked)
        compose.onNodeWithText("Loading…").assertExists()
        told.value = info
        compose.onNodeWithText("12 min 34 s", substring = true).assertExists()
        compose.onNodeWithContentDescription("Refresh").performClick()
        assertEquals(2, asked)
        told.value = ConnectionInfo(5)
        compose.onNodeWithText("The server says nothing about it.").assertExists()
    }
}
