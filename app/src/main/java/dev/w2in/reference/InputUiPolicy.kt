package dev.w2in.reference

import kotlin.math.roundToInt

/** How many Back presses open the runtime menu. The Input cannot change this. */
enum class BackMode(val prefValue: String) {
    SINGLE("single"),
    DOUBLE("double"),
    ;

    companion object {
        fun fromPref(value: String?): BackMode =
            if (value == DOUBLE.prefValue) DOUBLE else SINGLE
    }
}

enum class BackAction { OPEN_MENU, SHOW_HINT }

/**
 * Runtime-side Back decision.
 *
 * SINGLE opens the menu immediately. DOUBLE shows a hint on the first press and
 * opens the menu on a second press within [windowMs].
 */
class BackPressPolicy(private val windowMs: Long = 800L) {
    private var lastBackAt: Long? = null

    fun reset() {
        lastBackAt = null
    }

    fun onBack(mode: BackMode, now: Long): BackAction {
        if (mode == BackMode.SINGLE) {
            lastBackAt = null
            return BackAction.OPEN_MENU
        }
        val previous = lastBackAt
        lastBackAt = now
        return if (previous != null && now - previous in 0..windowMs) {
            lastBackAt = null
            BackAction.OPEN_MENU
        } else {
            BackAction.SHOW_HINT
        }
    }
}

/**
 * Visibility of the runtime-owned menu handle. The handle is a host-side
 * escape route that does not depend on the Input's JavaScript.
 */
object RuntimeMenuHandle {
    fun shouldShow(
        fullscreen: Boolean,
        inputScreen: Boolean,
        resumed: Boolean,
        managementVisible: Boolean,
        trustedDialogDepth: Int,
        hasSession: Boolean,
        gestureProtection: Boolean,
    ): Boolean = fullscreen &&
        inputScreen &&
        resumed &&
        !managementVisible &&
        trustedDialogDepth == 0 &&
        hasSession &&
        gestureProtection
}

/** IME detection fallback for API 28-29 using the visible frame. */
object ImeVisibility {
    fun fromVisibleFrame(
        viewHeight: Int,
        visibleBottom: Int,
        threshold: Float = 0.15f,
    ): Boolean {
        if (viewHeight <= 0) return false
        return viewHeight - visibleBottom > viewHeight * threshold
    }
}

/**
 * Edge exclusion rectangles for Android's System Gesture Exclusion API.
 *
 * Only the left and right edges are excluded. The bottom area is kept free so
 * the Home gesture is not blocked. The system limits the vertical extent to
 * 200dp unless the navigation bar is stickily hidden (immersive), so the
 * caller passes [immersive].
 */
object GestureExclusion {
    const val EDGE_WIDTH_DP = 24
    const val BOTTOM_KEEP_DP = 48
    const val SYSTEM_LIMIT_DP = 200

    data class EdgeRect(val left: Int, val top: Int, val right: Int, val bottom: Int)

    fun rects(
        widthPx: Int,
        heightPx: Int,
        density: Float,
        immersive: Boolean,
    ): List<EdgeRect> {
        if (widthPx <= 0 || heightPx <= 0 || density <= 0f) return emptyList()
        val edge = (EDGE_WIDTH_DP * density).roundToInt().coerceAtLeast(1)
        val bottomKeep = (BOTTOM_KEEP_DP * density).roundToInt()
        val availableBottom = heightPx - bottomKeep
        if (availableBottom <= 0 || widthPx <= edge * 2) return emptyList()

        val top: Int
        val bottom: Int
        if (immersive) {
            top = 0
            bottom = availableBottom
        } else {
            val extent = minOf(
                availableBottom,
                (SYSTEM_LIMIT_DP * density).roundToInt().coerceAtLeast(1),
            )
            top = (availableBottom - extent) / 2
            bottom = top + extent
        }
        return listOf(
            EdgeRect(0, top, edge, bottom),
            EdgeRect(widthPx - edge, top, widthPx, bottom),
        )
    }
}
