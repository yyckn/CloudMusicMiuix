package com.hypermusic.miuix.ui.components

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverCornerMotionTest {
    @Test
    fun openingMovesByTheFingerDistanceFromTheMiniBarAnchor() {
        val anchor = 800f
        fun top(travel: Float) = anchor * (1f - playerSheetTravelFraction(travel, anchor))
        assertEquals(800f, top(0f), 0.01f)
        assertEquals(750f, top(50f), 0.01f)
        assertEquals(700f, top(100f), 0.01f)
        assertEquals(775f, top(25f), 0.01f)
        assertEquals(800f, top(-50f), 0.01f)
        assertEquals(0f, top(900f), 0.01f)
    }

    @Test
    fun pageBecomesOpaqueAfterFixedTravelAndFadesInReverseOnClose() {
        val fadeDistance = 160f
        assertEquals(0f, playerSheetAlpha(0f, fadeDistance), 0.01f)
        assertEquals(0.5f, playerSheetAlpha(80f, fadeDistance), 0.01f)
        assertEquals(1f, playerSheetAlpha(160f, fadeDistance), 0.01f)
        assertEquals(1f, playerSheetAlpha(400f, fadeDistance), 0.01f)
        assertEquals(0.5f, playerSheetAlpha(800f - 720f, fadeDistance), 0.01f)
        assertEquals(0f, playerSheetAlpha(800f - 800f, fadeDistance), 0.01f)
        assertEquals(1f, playerSheetAlpha(120f, fadeDistance, travelRange = 120f), 0.01f)
    }

    @Test
    fun foregroundOnlyFadesInOverTheFinalFixedDistance() {
        val distance = 800f
        assertEquals(0f, playerForegroundAlpha(0f, distance, 160f), 0.01f)
        assertEquals(0f, playerForegroundAlpha(0.8f, distance, 160f), 0.01f)
        assertEquals(0.5f, playerForegroundAlpha(0.9f, distance, 160f), 0.01f)
        assertEquals(1f, playerForegroundAlpha(1f, distance, 160f), 0.01f)
    }

    @Test
    fun miniPlayerBackgroundStaysVisibleUntilTheExactCutoff() {
        assertTrue(showMiniPlayerBackground(0f, 160f, 800f))
        assertTrue(showMiniPlayerBackground(159f, 160f, 800f))
        assertFalse(showMiniPlayerBackground(160f, 160f, 800f))
        assertFalse(showMiniPlayerBackground(240f, 160f, 800f))
    }

    @Test
    fun floatingShapeUsesEachReportedWindowCornerAndFallsBackToSquare() {
        val anchor = MiniPlayerBarAnchor(Rect(12f, 780f, 340f, 844f), 32f, MiniPlayerBarStyle.FloatingExpanded)
        val viewport = Size(400f, 900f)
        val corners = PlayerWindowCorners(topLeft = 48f, topRight = 52f, bottomLeft = 56f)
        val halfway = anchor.expandedShape(viewport, 0.5f, corners)
        assertEquals(40f, halfway.topLeftCornerRadius.x, 0.01f)
        assertEquals(16f, halfway.bottomRightCornerRadius.x, 0.01f)
        val final = anchor.expandedShape(viewport, 1f, corners)
        assertEquals(48f, final.topLeftCornerRadius.x, 0.01f)
        assertEquals(52f, final.topRightCornerRadius.x, 0.01f)
        assertEquals(56f, final.bottomLeftCornerRadius.x, 0.01f)
        assertEquals(0f, final.bottomRightCornerRadius.x, 0.01f)
    }

    @Test
    fun expandedFloatingBarMovesEveryEdgeByItsOwnDistance() {
        val anchor = MiniPlayerBarAnchor(Rect(12f, 780f, 340f, 844f), 32f, MiniPlayerBarStyle.FloatingExpanded)
        val viewport = Size(400f, 900f)
        val halfway = anchor.expandedShape(viewport, playerSheetTravelFraction(400f, 800f))
        assertEquals(6f, halfway.left, 0.01f)
        assertEquals(390f, halfway.top, 0.01f)
        assertEquals(370f, halfway.right, 0.01f)
        assertEquals(872f, halfway.bottom, 0.01f)
        assertEquals(16f, halfway.topLeftCornerRadius.x, 0.01f)
        assertEquals(0f, anchor.expandedShape(viewport, 1f).topLeftCornerRadius.x, 0.01f)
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
