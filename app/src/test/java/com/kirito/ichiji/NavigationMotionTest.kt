package com.kirito.ichiji

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.kirito.ichiji.ui.home.routeEnter
import com.kirito.ichiji.ui.home.routeExit
import com.kirito.ichiji.ui.motion.allowsMotion
import org.junit.Assert.assertSame
import org.junit.Test

class NavigationMotionTest {
    @Test fun removingSystemAnimationsDisablesPushPopAndTabMotion() {
        for ((animator, transition) in listOf(0f to 1f, 1f to 0f)) {
            val motion = allowsMotion(animator, transition)
            for ((tabs, offset) in listOf(false to 30, false to -30, true to 30)) {
                assertSame(EnterTransition.None, routeEnter(motion, tabs, offset))
                assertSame(ExitTransition.None, routeExit(motion, tabs, offset))
            }
        }
    }
}
