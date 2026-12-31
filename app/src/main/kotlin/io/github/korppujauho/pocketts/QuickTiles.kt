package io.github.korppujauho.pocketts

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The microphone and the sound as buttons in Android's Quick Settings, which can be pulled down over any app and on the
 * lock screen. The person adds them there. Greyed out while not connected.
 */
abstract class QuickTile : TileService() {
    /** Whether it's on in [s]; null: not to be used now. */
    internal abstract fun on(s: Session.UiState): Boolean?
    protected abstract fun toggle()

    private var following: Job? = null

    // Quick Settings are open: the button follows the app until they're closed
    override fun onStartListening() {
        following?.cancel()
        following = CoroutineScope(Dispatchers.Main.immediate).launch {
            Session.state.map { on(it) }.distinctUntilChanged().collect { show(it) }
        }
    }

    override fun onStopListening() {
        following?.cancel()
        following = null
    }

    override fun onClick() {
        if (on(Session.state.value) != null) toggle()
    }

    private fun show(on: Boolean?) {
        val t = qsTile ?: return
        t.state = when (on) {
            null -> Tile.STATE_UNAVAILABLE
            true -> Tile.STATE_ACTIVE
            false -> Tile.STATE_INACTIVE
        }
        t.updateTile()
    }
}

class MicTile : QuickTile() {
    override fun on(s: Session.UiState) = if (s.phase == Session.Phase.IDLE) null else !s.inputMuted
    override fun toggle() = Session.toggleMic()
}

class SoundTile : QuickTile() {
    override fun on(s: Session.UiState) = if (s.phase == Session.Phase.IDLE) null else !s.outputMuted
    override fun toggle() = Session.toggleSound()
}
