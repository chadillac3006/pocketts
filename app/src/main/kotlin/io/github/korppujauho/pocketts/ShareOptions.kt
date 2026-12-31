package io.github.korppujauho.pocketts

import android.content.SharedPreferences

/**
 * How a share is sent, as chosen before it starts: the picture's size ([height], its short side as in "720p"; 0 as the
 * screen or the camera gives it), pictures a second, the most data it may take, and how many may watch (0: no limit).
 */
data class ShareOptions(val height: Int = 720, val fps: Int = 30, val kbps: Int = suggested(height, fps), val viewerLimit: Int = 0) {
    /** Another size or frame rate, with the bitrate that suits it. */
    fun sized(height: Int = this.height, fps: Int = this.fps) = copy(height = height, fps = fps, kbps = suggested(height, fps))

    /**
     * A screen of [width] x [height] made to fit: the short side at most what was chosen and the long one at most 16:9's,
     * with the screen's own shape. Even numbers, which video needs.
     */
    fun fit(width: Int, height: Int): Pair<Int, Int> {
        val scale = if (this.height == SOURCE) 1.0 else
            minOf(1.0, this.height.toDouble() / minOf(width, height), longSide(this.height).toDouble() / maxOf(width, height))
        return (width * scale).toInt() / 2 * 2 to (height * scale).toInt() / 2 * 2
    }

    /** The camera's picture to ask for, lying down as cameras give it. */
    val cameraSize: Pair<Int, Int> get() = when (height) {
        SOURCE -> 3840 to 2160 // the closest one it has: its largest, up to 4K
        480 -> 640 to 480 // 4:3, as cameras offer it
        else -> longSide(height) to height
    }

    fun save(e: SharedPreferences.Editor, name: String): SharedPreferences.Editor =
        e.putInt("$name.height", height).putInt("$name.fps", fps).putInt("$name.kbps", kbps).putInt("$name.viewers", viewerLimit)

    companion object {
        const val SOURCE = 0
        val HEIGHTS = listOf(480, 720, 1080, 1440, SOURCE)
        val RATES = listOf(5, 15, 30, 60)
        val KBPS = 500..10_000
        const val MAX_VIEWERS = 99

        /** At first: the camera in HD as before, the screen in Full HD, where text stays readable. */
        val CAMERA = ShareOptions(720)
        val SCREEN = ShareOptions(1080)

        private fun longSide(height: Int) = height * 16 / 9

        /** A bitrate that suits a picture's size and rate. */
        fun suggested(height: Int, fps: Int): Int {
            val base = when (height) { 480 -> 1200; 720 -> 2500; 1080 -> 4500; 1440 -> 7000; else -> 6500 }
            return when {
                fps >= 60 -> minOf(KBPS.last, base * 3 / 2)
                fps <= 15 -> maxOf(KBPS.first, base / 2)
                else -> base
            }
        }

        fun load(p: SharedPreferences, name: String, first: ShareOptions) = ShareOptions(
            height = p.getInt("$name.height", first.height).takeIf { it in HEIGHTS } ?: first.height,
            fps = p.getInt("$name.fps", first.fps).takeIf { it in RATES } ?: first.fps,
            kbps = p.getInt("$name.kbps", first.kbps).coerceIn(KBPS),
            viewerLimit = p.getInt("$name.viewers", first.viewerLimit).coerceIn(0, MAX_VIEWERS),
        )
    }
}
