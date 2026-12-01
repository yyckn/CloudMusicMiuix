package com.hypermusic.miuix.ui.pages

import org.junit.Assert.assertEquals
import org.junit.Test

class LargeScreenPlayerStyleTest {
    @Test fun fullscreenFallsBackToCardRegardlessOfTheCarSwitch() {
        assertEquals(1, resolveLargeScreenPlayerStyle(1, 4f / 3f, carLayout = true))
        assertEquals(0, resolveLargeScreenPlayerStyle(1, 1f, carLayout = false))
        assertEquals(0, resolveLargeScreenPlayerStyle(1, 2136f / 3200f, carLayout = true))
    }
    @Test fun theCarSwitchControlsCardLayoutAtAnyAspectRatio() {
        assertEquals(0, resolveLargeScreenPlayerStyle(0, 10f / 16f, carLayout = false))
        assertEquals(2, resolveLargeScreenPlayerStyle(0, 10f / 16f, carLayout = true))
        assertEquals(0, resolveLargeScreenPlayerStyle(0, 2f, carLayout = false))
        assertEquals(2, resolveLargeScreenPlayerStyle(0, 2f, carLayout = true))
    }
    @Test fun vinylRemainsSelectedAtDifferentAspectRatios() {
        assertEquals(3, resolveLargeScreenPlayerStyle(3, 2f, carLayout = false))
        assertEquals(3, resolveLargeScreenPlayerStyle(3, 0.6f, carLayout = true))
    }
}
