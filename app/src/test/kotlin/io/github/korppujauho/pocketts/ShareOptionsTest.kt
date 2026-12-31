package io.github.korppujauho.pocketts

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** How a share is sent: the picture's size, the bitrate that suits it, and that the choices are remembered. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShareOptionsTest {
    @Test
    fun theScreenKeepsItsShape() {
        // A 1080 x 2400 phone, held upright and sideways
        assertEquals(576 to 1280, ShareOptions(720).fit(1080, 2400))
        assertEquals(1280 to 576, ShareOptions(720).fit(2400, 1080))
        assertEquals("the long side as in Full HD", 864 to 1920, ShareOptions(1080).fit(1080, 2400))
        assertEquals("never made larger", 1080 to 2400, ShareOptions(1440).fit(1080, 2400))
        assertEquals("as it is, in even numbers", 1080 to 2338, ShareOptions(ShareOptions.SOURCE).fit(1080, 2339))
        // A tablet: here the short side counts
        assertEquals(1152 to 720, ShareOptions(720).fit(2560, 1600))
    }

    @Test
    fun theCamerasPicture() {
        assertEquals(640 to 480, ShareOptions(480).cameraSize)
        assertEquals(1280 to 720, ShareOptions(720).cameraSize)
        assertEquals(1920 to 1080, ShareOptions(1080).cameraSize)
        assertEquals(2560 to 1440, ShareOptions(1440).cameraSize)
    }

    @Test
    fun anotherSizeOrRateBringsItsBitrate() {
        assertEquals("as PocketTS sends the camera", 2500, ShareOptions.CAMERA.kbps)
        assertEquals(4500, ShareOptions.SCREEN.kbps)
        assertEquals(6750, ShareOptions(1080).sized(fps = 60).kbps)
        assertEquals("never more than allowed", 10_000, ShareOptions(1440).sized(fps = 60).kbps)
        assertEquals(600, ShareOptions(480).sized(fps = 5).kbps)
        val own = ShareOptions(720).copy(kbps = 9000, viewerLimit = 4)
        assertEquals("another size takes the bitrate along, not the viewers", ShareOptions(1080, 30, 4500, 4), own.sized(height = 1080))
    }

    @Test
    fun choicesAreRemembered() {
        val app = RuntimeEnvironment.getApplication()
        assertEquals(ShareOptions.CAMERA, VoiceSettings.load(app).cameraShare)
        val camera = ShareOptions(1080, 60, 8000, 5)
        val screen = ShareOptions(ShareOptions.SOURCE, 15, 3200, 0)
        VoiceSettings(cameraShare = camera, screenShare = screen).save(app)
        assertEquals(camera, VoiceSettings.load(app).cameraShare)
        assertEquals(screen, VoiceSettings.load(app).screenShare)
        // What can't be chosen (an older or broken setting) is as at first
        app.getSharedPreferences("voice", Context.MODE_PRIVATE).edit().putInt("cameraShare.height", 777).putInt("cameraShare.kbps", 99_999).commit()
        assertEquals(720, VoiceSettings.load(app).cameraShare.height)
        assertEquals(10_000, VoiceSettings.load(app).cameraShare.kbps)
    }
}
