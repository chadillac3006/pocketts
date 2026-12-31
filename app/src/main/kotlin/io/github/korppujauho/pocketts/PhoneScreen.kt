package io.github.korppujauho.pocketts

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.Surface
import org.webrtc.CapturerObserver
import org.webrtc.SurfaceTextureHelper
import org.webrtc.ThreadUtils
import org.webrtc.VideoCapturer
import org.webrtc.VideoFrame

/**
 * The phone's screen, or the one app chosen in Android's window, as video: with the [permission] Android gave, in the
 * size [fit] makes of what is shown. WebRTC's own capturer keeps the shape it started with, so a turned phone became a
 * small picture between black bars; this one takes the new shape, on the same permission (Android 14 allows a
 * permission one display). [stopped]: Android or the person ended it.
 */
class PhoneScreen(
    private val permission: Intent, private val fit: (width: Int, height: Int) -> Pair<Int, Int>, private val stopped: () -> Unit,
) : VideoCapturer {
    private lateinit var context: Context
    private lateinit var helper: SurfaceTextureHelper
    private lateinit var observer: CapturerObserver
    private var display: VirtualDisplay? = null
    private var surface: Surface? = null
    private var size = 0 to 0

    /** For recording what the phone plays; while sharing. */
    var projection: MediaProjection? = null
        private set

    private val callback = object : MediaProjection.Callback() {
        override fun onStop() = stopped()

        // Android 14 and later: what is shared, the screen or one app's window, has another size or was turned
        override fun onCapturedContentResize(width: Int, height: Int) = resize(width, height)
    }

    private val turned = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) {}
        override fun onDisplayRemoved(id: Int) {}
        override fun onDisplayChanged(id: Int) {
            if (id == Display.DEFAULT_DISPLAY) size(context).let { (w, h) -> resize(w, h) }
        }
    }

    override fun initialize(helper: SurfaceTextureHelper, context: Context, observer: CapturerObserver) {
        this.helper = helper
        this.context = context
        this.observer = observer
    }

    override fun startCapture(width: Int, height: Int, framerate: Int) {
        val p = context.getSystemService(MediaProjectionManager::class.java).getMediaProjection(Activity.RESULT_OK, permission)
            ?: throw IllegalStateException("No permission to record the screen")
        projection = p
        p.registerCallback(callback, helper.handler)
        size = fit(width, height)
        helper.setTextureSize(size.first, size.second)
        surface = Surface(helper.surfaceTexture)
        display = p.createVirtualDisplay(
            "Teamsheep screen", size.first, size.second, DPI,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION, surface, null, null,
        )
        if (Build.VERSION.SDK_INT < 34) context.getSystemService(DisplayManager::class.java).registerDisplayListener(turned, helper.handler)
        observer.onCapturerStarted(true)
        helper.startListening { observer.onFrameCaptured(it) }
    }

    // On the pictures' own thread
    private fun resize(width: Int, height: Int) {
        val d = display ?: return
        if (width <= 0 || height <= 0) return
        val next = fit(width, height)
        if (next == size) return
        size = next
        AppLog.log("[Streams] The screen is ${width}x$height now: sharing ${next.first}x${next.second}")
        helper.setTextureSize(next.first, next.second)
        d.resize(next.first, next.second, DPI)
    }

    override fun stopCapture() {
        ThreadUtils.invokeAtFrontUninterruptibly(helper.handler, Runnable {
            if (projection == null) return@Runnable
            context.getSystemService(DisplayManager::class.java).unregisterDisplayListener(turned)
            helper.stopListening()
            observer.onCapturerStopped()
            display?.release()
            display = null
            surface?.release()
            surface = null
            projection?.unregisterCallback(callback)
            projection?.stop()
            projection = null
        })
    }

    override fun changeCaptureFormat(width: Int, height: Int, framerate: Int) {
        helper.handler.post { resize(width, height) }
    }

    override fun dispose() {}

    override fun isScreencast() = true

    /**
     * Screen pictures only come when something changes: whoever starts watching a still screen would see nothing. So
     * the last one is sent again after a while without any ([again], every second or so).
     */
    class Repeating(private val out: CapturerObserver) : CapturerObserver {
        @Volatile private var lastAt = 0L
        private var lastStamp = 0L

        fun still(now: Long = System.nanoTime()) = lastAt != 0L && now - lastAt > 900_000_000L

        override fun onCapturerStarted(success: Boolean) = out.onCapturerStarted(success)
        override fun onCapturerStopped() = out.onCapturerStopped()
        override fun onFrameCaptured(frame: VideoFrame) {
            lastAt = System.nanoTime()
            // The same picture again has its old time, and WebRTC drops what isn't newer
            val stamp = stampFor(frame.timestampNs, lastStamp, lastAt)
            lastStamp = stamp
            out.onFrameCaptured(if (stamp == frame.timestampNs) frame else VideoFrame(frame.buffer, frame.rotation, stamp))
        }
    }

    companion object {
        private const val DPI = 400 // as WebRTC's own capturer

        internal fun stampFor(own: Long, last: Long, now: Long) = if (own > last) own else maxOf(now, last + 1)

        /** The whole screen's size, the way the phone is held now. */
        @Suppress("DEPRECATION")
        fun size(context: Context): Pair<Int, Int> {
            val m = DisplayMetrics()
            context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(m)
            return m.widthPixels to m.heightPixels
        }
    }
}
