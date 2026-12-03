package com.kirito.ichiji

import com.kirito.ichiji.ui.motion.motionMillis
import com.kirito.ichiji.ui.motion.allowsMotion
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class PolishMotionTest {
    @Test fun eitherDisabledSystemScaleStopsCustomAnimations() {
        assertFalse(allowsMotion(0f, 1f))
        assertFalse(allowsMotion(1f, 0f))
        assertTrue(allowsMotion(.5f, 1f))
    }

    @Test fun reducedMotionRemovesDurationAndStagger() {
        assertEquals(0, motionMillis(240, false))
        assertEquals(0, motionMillis(48, false))
        assertEquals(240, motionMillis(240, true))
        assertEquals(48, motionMillis(48, true))
    }
}
