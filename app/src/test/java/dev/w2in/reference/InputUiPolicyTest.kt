package dev.w2in.reference

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class InputUiPolicyTest {

    @Test
    fun singleModeOpensImmediately() {
        val policy = BackPressPolicy(800)
        assertEquals(BackAction.OPEN_MENU, policy.onBack(BackMode.SINGLE, 1000))
    }

    @Test
    fun doubleModeOpensOnSecondPressWithinWindow() {
        val policy = BackPressPolicy(800)
        assertEquals(BackAction.SHOW_HINT, policy.onBack(BackMode.DOUBLE, 1000))
        assertEquals(BackAction.OPEN_MENU, policy.onBack(BackMode.DOUBLE, 1800))
    }

    @Test
    fun doubleModeResetsAfterWindow() {
        val policy = BackPressPolicy(800)
        assertEquals(BackAction.SHOW_HINT, policy.onBack(BackMode.DOUBLE, 1000))
        assertEquals(BackAction.SHOW_HINT, policy.onBack(BackMode.DOUBLE, 1801))
        assertEquals(BackAction.OPEN_MENU, policy.onBack(BackMode.DOUBLE, 2000))
    }

    @Test
    fun resetClearsPendingPress() {
        val policy = BackPressPolicy(800)
        policy.onBack(BackMode.DOUBLE, 1000)
        policy.reset()
        assertEquals(BackAction.SHOW_HINT, policy.onBack(BackMode.DOUBLE, 1200))
    }

    @Test
    fun modeChangeFromDoubleToSingleOpens() {
        val policy = BackPressPolicy(800)
        policy.onBack(BackMode.DOUBLE, 1000)
        assertEquals(BackAction.OPEN_MENU, policy.onBack(BackMode.SINGLE, 1100))
    }

    @Test
    fun gestureRectsKeepBottomFreeInImmersiveMode() {
        val density = 2.5f
        val rects = GestureExclusion.rects(1000, 2000, density, immersive = true)
        assertEquals(2, rects.size)
        val edge = (GestureExclusion.EDGE_WIDTH_DP * density).roundToInt()
        val keep = (GestureExclusion.BOTTOM_KEEP_DP * density).roundToInt()
        assertEquals(0, rects[0].left)
        assertEquals(edge, rects[0].right)
        assertEquals(1000 - edge, rects[1].left)
        assertEquals(1000, rects[1].right)
        assertTrue(rects.all { it.bottom == 2000 - keep })
    }

    @Test
    fun gestureRectsRespect200dpOutsideImmersiveMode() {
        val density = 2.5f
        val rects = GestureExclusion.rects(1000, 2000, density, immersive = false)
        assertEquals(2, rects.size)
        val maxExtent = (GestureExclusion.SYSTEM_LIMIT_DP * density).roundToInt()
        assertTrue(rects.all { it.bottom - it.top <= maxExtent })
        assertTrue(rects.all { it.bottom <= 2000 - (GestureExclusion.BOTTOM_KEEP_DP * density).roundToInt() })
    }

    @Test
    fun gestureRectsRejectTinyOrInvalidSize() {
        assertTrue(GestureExclusion.rects(0, 100, 1f, true).isEmpty())
        assertTrue(GestureExclusion.rects(10, 10, 1f, true).isEmpty())
        assertTrue(GestureExclusion.rects(100, 100, 0f, true).isEmpty())
    }

    @Test
    fun menuHandleOnlyShowsInResumedFullscreenInputWithGestureProtection() {
        assertTrue(
            RuntimeMenuHandle.shouldShow(
                fullscreen = true,
                inputScreen = true,
                resumed = true,
                managementVisible = false,
                trustedDialogDepth = 0,
                hasSession = true,
                gestureProtection = true,
            ),
        )
        assertFalse(RuntimeMenuHandle.shouldShow(true, true, true, false, 0, true, false))
        assertFalse(RuntimeMenuHandle.shouldShow(true, true, false, false, 0, true, true))
        assertFalse(RuntimeMenuHandle.shouldShow(false, true, true, false, 0, true, true))
        assertFalse(RuntimeMenuHandle.shouldShow(true, false, true, false, 0, true, true))
        assertFalse(RuntimeMenuHandle.shouldShow(true, true, true, true, 0, true, true))
        assertFalse(RuntimeMenuHandle.shouldShow(true, true, true, false, 1, true, true))
        assertFalse(RuntimeMenuHandle.shouldShow(true, true, true, false, 0, false, true))
    }

    @Test
    fun imeFallbackUsesVisibleFrame() {
        assertTrue(ImeVisibility.fromVisibleFrame(2000, 1200))
        assertFalse(ImeVisibility.fromVisibleFrame(2000, 1900))
        assertFalse(ImeVisibility.fromVisibleFrame(0, 0))
    }
}
