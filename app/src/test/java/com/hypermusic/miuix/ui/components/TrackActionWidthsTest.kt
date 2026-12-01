package com.hypermusic.miuix.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackActionWidthsTest {
    @Test fun dividesWidthEvenlyWhenAllLabelsFit() {
        assertEquals(100, trackActionWidth(403, count = 4, minimumWidth = 90))
    }

    @Test fun usesTheWidestLabelForEveryButtonWhenRowNeedsToScroll() {
        assertEquals(90, trackActionWidth(280, count = 4, minimumWidth = 90))
    }
}
