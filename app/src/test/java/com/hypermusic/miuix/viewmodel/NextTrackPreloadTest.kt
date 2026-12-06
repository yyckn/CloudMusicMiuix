package com.hypermusic.miuix.viewmodel

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NextTrackPreloadTest {
    @Test fun largeAssetsWaitUntilNearTheEndAndForTheCurrentBuffer() {
        val stable = PreloadNetwork(constrained = false)
        assertFalse(stable.readyForMedia(130_000L, 180_000L, 180_000L, 1f))
        assertFalse(stable.readyForMedia(150_000L, 180_000L, 155_000L, 1f))
        assertTrue(stable.readyForMedia(150_000L, 180_000L, 165_000L, 1f))
        assertTrue(stable.readyForMedia(130_000L, 180_000L, 150_000L, 2f))
    }

    @Test fun constrainedNetworksWaitForTheRemainderOfTheCurrentSong() {
        val weak = PreloadNetwork(constrained = true)
        assertFalse(weak.readyForMedia(150_000L, 180_000L, 180_000L, 1f))
        assertFalse(weak.readyForMedia(160_000L, 180_000L, 177_000L, 1f))
        assertTrue(weak.readyForMedia(160_000L, 180_000L, 180_000L, 1f))
        assertTrue(weak.maxAudioBytes < PreloadNetwork(constrained = false).maxAudioBytes)
    }
}
