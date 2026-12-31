package io.github.korppujauho.pocketts

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.korppujauho.pocketts.ui.PocketTsTheme
import io.github.korppujauho.pocketts.ui.ShareDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Share window: size, frame rate, bitrate and viewers, for the camera and the screen each on their own. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class ShareDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private var camera: ShareOptions? = null
    private var screen: ShareOptions? = null

    private fun open() = compose.setContent {
        PocketTsTheme {
            ShareDialog(onCamera = { _, o, _ -> camera = o }, onScreen = { o, _ -> screen = o }, onDismiss = {})
        }
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test
    fun theCameraAsChosen() {
        open()
        tap("1080p")
        tap("60 fps")
        compose.onNodeWithText("6750 kbit/s").assertExists()
        repeat(2) { compose.onNodeWithContentDescription("More viewers").performScrollTo().performClick() }
        compose.onNodeWithText("Start").performClick() // under the scrolling part
        assertEquals(ShareOptions(1080, 60, 6750, 2), camera)
    }

    @Test
    fun theScreenHasItsOwnChoices() {
        open()
        tap("480p") // the camera's
        tap("Screen")
        compose.onNodeWithText("4500 kbit/s").assertExists()
        tap("Source")
        tap("15 fps")
        compose.onNodeWithText("Start").performClick() // under the scrolling part
        assertEquals(ShareOptions(ShareOptions.SOURCE, 15, 3250, 0), screen)
        assertEquals(null, camera)
    }
}
