package com.hypermusic.miuix.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackActionWidthsTest {
    @Test fun dividesWidthEvenlyWhenAllLabelsFit() {
        assertEquals(100, trackActionWidth(403, count = 4, minimumWidth = 90))
    }

    @Test fun usesListWhenHorizontalButtonsDoNotFit() {
        assertNull(trackActionWidth(359, count = 4, minimumWidth = 90))
        assertNull(trackActionWidth(449, count = 5, minimumWidth = 90))
    }

    @Test fun keepsHorizontalButtonsAtTheExactWidthThreshold() {
        assertEquals(90, trackActionWidth(360, count = 4, minimumWidth = 90))
        assertEquals(90, trackActionWidth(450, count = 5, minimumWidth = 90))
    }
}
