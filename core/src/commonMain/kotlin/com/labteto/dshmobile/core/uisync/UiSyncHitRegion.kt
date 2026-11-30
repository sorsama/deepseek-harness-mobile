package com.labteto.dshmobile.core.uisync

import kotlin.math.abs

/**
 * The touch areas of the latest `ui-sync/hit-rects`, in the web view's own pixels.
 *
 * The page reports rectangles in CSS pixels with their device-pixel ratio; a touch arrives in
 * view pixels. [of] scales once, so the hot path ([contains]) is a few float comparisons per
 * rectangle with no allocation. Edges follow the usual half-open rule: left and top are inside,
 * right and bottom are not.
 */
class UiSyncHitRegion private constructor(
    /** Left, top, right, bottom of each rectangle, in view pixels. */
    private val edges: FloatArray,
    /** The item each rectangle belongs to (`ui-sync/hit-rects` `item`), in the same order. */
    private val items: Array<String>,
) {
    val count: Int get() = edges.size / 4
    val isEmpty: Boolean get() = edges.isEmpty()

    fun contains(x: Float, y: Float): Boolean = indexAt(x, y) >= 0

    /**
     * The item under ([x], [y]), or null outside every rectangle. Where two overlap, the one the
     * page listed last wins: the page lists a dialog after the item that opened it.
     */
    fun itemAt(x: Float, y: Float): String? = indexAt(x, y).takeIf { it >= 0 }?.let { items[it] }

    /** Left, top, right, bottom of rectangle [index], in view pixels; for tests and drawing a debug outline. */
    fun bounds(index: Int): List<Float> = (0 until 4).map { edges[index * 4 + it] }

    /** The item rectangle [index] belongs to; empty when the page named none. */
    fun item(index: Int): String = items[index]

    private fun indexAt(x: Float, y: Float): Int {
        if (!x.isFinite() || !y.isFinite()) return -1
        var i = edges.size - 4
        while (i >= 0) {
            if (x >= edges[i] && y >= edges[i + 1] && x < edges[i + 2] && y < edges[i + 3]) return i / 4
            i -= 4
        }
        return -1
    }

    companion object {
        val Empty: UiSyncHitRegion = UiSyncHitRegion(FloatArray(0), emptyArray())

        /**
         * [message]'s rectangles in view pixels. Its own `dpr` is the scale when the page sent one,
         * because that is the page's CSS-to-device ratio including any page zoom; [fallbackScale]
         * (the display density) is used when it did not. Rectangles that end up empty are dropped.
         */
        fun of(message: UiSyncPageMessage.HitRects, fallbackScale: Float): UiSyncHitRegion =
            of(message.rects, message.dpr?.toFloat() ?: fallbackScale)

        fun of(rects: List<UiSyncRect>, scale: Float): UiSyncHitRegion {
            if (rects.isEmpty() || !scale.isFinite() || scale <= 0f) return Empty
            val out = FloatArray(minOf(rects.size, MAX_RECTS) * 4)
            val ids = ArrayList<String>(out.size / 4)
            var n = 0
            for (rect in rects) {
                if (n == out.size) break
                val left = (rect.x * scale).toFloat()
                val top = (rect.y * scale).toFloat()
                val right = ((rect.x + rect.w) * scale).toFloat()
                val bottom = ((rect.y + rect.h) * scale).toFloat()
                if (!(left.isFinite() && top.isFinite() && right.isFinite() && bottom.isFinite())) continue
                if (right <= left || bottom <= top) continue
                out[n++] = left
                out[n++] = top
                out[n++] = right
                out[n++] = bottom
                ids += rect.item
            }
            return if (n == 0) Empty else UiSyncHitRegion(out.copyOf(n), ids.toTypedArray())
        }
    }
}

/**
 * Who gets a touch: the web layer above the chat, or the native chat below it.
 *
 * The rule from the bridge doc: on the first finger down, a point inside any reported rectangle
 * sends the whole gesture to the web view; anything else goes to the native view underneath.
 * Hover and mouse-wheel events (a mouse on a Chromebook, TalkBack's explore by touch) are decided
 * per event by the same rectangles, so wheel scrolling and touch exploration of the chat work
 * through the transparent layer.
 *
 * One exception keeps an add-on from ever trapping what lies under it: a finger that goes down on
 * an item and stays still for the long-press time is a hold, and a hold belongs to the app
 * ([holdEnabled]). The web view's owner arms a timer when [holdPending] turns true after [onDown],
 * reports movement with [onMove] and a second finger with [onExtraPointer], and calls
 * [onHoldTimeout] when the timer fires; if that returns true the page is sent a cancel and the rest
 * of the gesture ([gestureTaken]) goes nowhere. A drag (the pet moved by its owner) or a tap still
 * reaches the page as before.
 *
 * While the layer is not [enabled] (still loading, covered by the drawer or Details, off screen)
 * every event is native. Main thread only, like the view that owns it.
 */
class UiSyncTouchRouter {
    var region: UiSyncHitRegion = UiSyncHitRegion.Empty
    var enabled: Boolean = false

    /**
     * Whether a hold on an item is the app's right now: the layer is shown and nothing in the page
     * needs a hold of its own (no plugin dialog open, no plugin text field focused, where a hold
     * selects text). Changing it does not touch a gesture already in progress.
     */
    var holdEnabled: Boolean = false

    /** Whether the gesture in progress went to the web view on its first finger down. */
    var gestureToWeb: Boolean = false
        private set

    /** The gesture in progress may still become a hold: on an item, holds allowed, no movement yet. */
    var holdPending: Boolean = false
        private set

    /** The gesture in progress became a hold: the page was told to let go, and the app has it. */
    var gestureTaken: Boolean = false
        private set

    /** Where the first finger went down, in view pixels. */
    var downX: Float = 0f
        private set
    var downY: Float = 0f
        private set

    /** The first finger went down at ([x], [y]): decide the gesture and say whether the web view takes it. */
    fun onDown(x: Float, y: Float): Boolean {
        gestureToWeb = claims(x, y)
        holdPending = gestureToWeb && holdEnabled
        gestureTaken = false
        downX = x
        downY = y
        return gestureToWeb
    }

    /** The finger is at ([x], [y]); past [slop] view pixels from where it went down, it is a drag, not a hold. */
    fun onMove(x: Float, y: Float, slop: Float) {
        if (!holdPending) return
        if (!x.isFinite() || !y.isFinite() || abs(x - downX) > slop || abs(y - downY) > slop) holdPending = false
    }

    /** A second finger came down: a pinch or a two-finger gesture, never a hold. */
    fun onExtraPointer() {
        holdPending = false
    }

    /**
     * The long-press time passed since the first finger went down. True when that made the gesture
     * a hold: the caller cancels the page's gesture and opens the app's own menu for [itemAtDown].
     */
    fun onHoldTimeout(): Boolean {
        if (!holdPending || !gestureToWeb) return false
        holdPending = false
        gestureTaken = true
        return true
    }

    /** The item under the first finger of the gesture in progress, or null. */
    fun itemAtDown(): String? = region.itemAt(downX, downY)

    /** A gesture ended (up or cancel). */
    fun onGestureEnd() {
        gestureToWeb = false
        holdPending = false
        gestureTaken = false
    }

    /** Whether a hover or generic pointer event at ([x], [y]) belongs to the web view. */
    fun claims(x: Float, y: Float): Boolean = enabled && region.contains(x, y)
}
