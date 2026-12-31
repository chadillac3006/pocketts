package io.github.korppujauho.pocketts

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.UpdateDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The window that tells about a newer version when the app opens. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateDialogTest {
    @get:Rule
    val compose = createComposeRule()
    private val opened = mutableListOf<String>()
    private var closed = 0

    private fun show() = compose.setContent {
        val browser = object : UriHandler { override fun openUri(uri: String) { opened += uri } }
        CompositionLocalProvider(LocalUriHandler provides browser) {
            PocketTsTheme { UpdateDialog("0.1.0-test2", "https://example.com/new") { closed++ } }
        }
    }

    @Test
    fun downloadOpensItsPage() {
        show()
        compose.onNodeWithText("Teamsheep 0.1.0-test2 is out").assertExists()
        compose.onNodeWithText("Download").performClick()
        assertEquals(listOf("https://example.com/new"), opened)
        assertEquals(1, closed)
    }

    @Test
    fun notNowOnlyClosesIt() {
        show()
        compose.onNodeWithText("Not now").performClick()
        assertEquals(emptyList<String>(), opened)
        assertEquals(1, closed)
    }
}
