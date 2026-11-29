package com.hypermusic.miuix.ui.components

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverCornerMotionTest {
    @Test
    fun openingCatchesTheFingerThenStaysAlignedDuringReversal() {
        val drag = PlayerOpeningDrag(startGap = 50f)
        assertEquals(0f, drag.sheetTravel(0f), 0.01f)
        assertEquals(50f, drag.sheetTravel(25f), 0.01f)
        assertEquals(100f, drag.sheetTravel(50f), 0.01f)
        assertEquals(120f, drag.sheetTravel(70f), 0.01f)
        assertEquals(80f, drag.sheetTravel(30f), 0.01f)
        assertEquals(0f, drag.sheetTravel(-50f), 0.01f)
    }

    @Test
    fun openingUsesDistanceAndFlingDirection() {
        assertFalse(shouldExpandPlayer(0.10f, 0f, 800f))
        assertTrue(shouldExpandPlayer(0.20f, 0f, 800f))
        assertTrue(shouldExpandPlayer(0.05f, 900f, 800f))
        assertFalse(shouldExpandPlayer(0.20f, -900f, 800f))
    }

    @Test
    fun vinylCornerUsesTheDiscSizeInBothDirections() {
        val thumbnail = Rect(0f, 0f, 48f, 48f)
        val disc = Rect(0f, 0f, 160f, 160f)
        val halfway = Rect(0f, 0f, 104f, 104f)
        val density = Density(1f)
        val thumbnailCorner = CornerSize(8.dp)
        val discCorner = CornerSize(50)

        val opening = CoverCornerMotion(thumbnail, disc, thumbnailCorner, discCorner)
        assertEquals(8f, opening.radiusAt(thumbnail, density), 0.01f)
        assertEquals(44f, opening.radiusAt(halfway, density), 0.01f)
        assertEquals(80f, opening.radiusAt(disc, density), 0.01f)

        val closing = CoverCornerMotion(disc, thumbnail, discCorner, thumbnailCorner)
        assertEquals(80f, closing.radiusAt(disc, density), 0.01f)
        assertEquals(44f, closing.radiusAt(halfway, density), 0.01f)
        assertEquals(8f, closing.radiusAt(thumbnail, density), 0.01f)
    }
}
