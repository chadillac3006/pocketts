package io.github.korppujauho.pocketts

import android.service.quicksettings.TileService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The Quick Settings buttons: what they show, and that Android finds them (only Android itself may use them). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuickTilesTest {
    @Test
    fun onOffAndGrey() {
        val connected = Session.UiState(phase = Session.Phase.CONNECTED)
        assertEquals(true, MicTile().on(connected))
        assertEquals(false, MicTile().on(connected.copy(inputMuted = true)))
        assertEquals(false, SoundTile().on(connected.copy(outputMuted = true)))
        assertEquals("each its own", true, SoundTile().on(connected.copy(inputMuted = true)))
        assertNull("not connected: greyed out", MicTile().on(Session.UiState()))
        assertNull(SoundTile().on(Session.UiState()))
    }

    @Test
    fun androidFindsThem() {
        val app = RuntimeEnvironment.getApplication()
        val found = app.packageManager.queryIntentServices(
            android.content.Intent(TileService.ACTION_QS_TILE).setPackage(app.packageName), 0,
        ).map { it.serviceInfo }
        assertEquals(setOf(MicTile::class.java.name, SoundTile::class.java.name), found.map { it.name }.toSet())
        assertEquals(setOf("android.permission.BIND_QUICK_SETTINGS_TILE"), found.map { it.permission }.toSet())
    }
}
