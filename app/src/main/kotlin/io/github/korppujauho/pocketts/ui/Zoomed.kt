package io.github.korppujauho.pocketts.ui

/**
 * A picture zoomed in on: [scale] times its size, its middle moved by [x] and [y] pixels. It never leaves an empty edge:
 * at 1x it's in its place.
 */
internal data class Zoomed(val scale: Float = 1f, val x: Float = 0f, val y: Float = 0f) {
    /**
     * After a pinch ([zoom] times larger around the fingers at [atX], [atY]) and a drag ([dx], [dy]) on a screen of
     * [width] x [height].
     */
    fun moved(zoom: Float, dx: Float, dy: Float, atX: Float, atY: Float, width: Float, height: Float): Zoomed {
        val next = (scale * zoom).coerceIn(1f, MOST)
        val by = next / scale
        // The spot under the fingers stays under them
        fun shift(old: Float, at: Float, size: Float, drag: Float): Float {
            val most = (next - 1) * size / 2
            return ((at - size / 2) * (1 - by) + old * by + drag).coerceIn(-most, most) + 0f // no minus zero
        }
        return Zoomed(next, shift(x, atX, width, dx), shift(y, atY, height, dy))
    }

    /** A double tap: twice as large there, or back to 1x. */
    fun doubleTapped(atX: Float, atY: Float, width: Float, height: Float) =
        if (scale > 1f) Zoomed() else moved(2f, 0f, 0f, atX, atY, width, height)

    companion object {
        const val MOST = 5f
    }
}
