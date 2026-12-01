package com.hypermusic.miuix.viewmodel

import com.hypermusic.miuix.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayNextQueueTest {
    @Test fun movesAnExistingSongFromEitherSideAndRemovesDuplicates() {
        val current = track("current")
        val next = track("next")
        val otherPlatform = next.copy(source = "qqmusic")
        val previous = track("previous")
        val last = track("last")
        val queue = listOf(next, previous, current, otherPlatform, last, next)

        assertEquals(listOf(previous, current, next, otherPlatform, last), moveTrackAfterCurrent(queue, current, next))
    }

    @Test fun insertsAfterTheCurrentSongAndKeepsAnExplicitOfflineVersion() {
        val current = track("current")
        val next = track("next")
        val local = next.copy(localDownloadId = "local-version")

        assertEquals(listOf(current, local), moveTrackAfterCurrent(listOf(next), current, local))
        assertEquals(listOf(current, local), moveTrackAfterCurrent(listOf(current, local), current, next))
        assertEquals(listOf(current, local), moveTrackAfterCurrent(listOf(current, local), current, current))
    }

    private fun track(id: String) = Track(id, id, "", "", "", "", sourceUrl = "", imgUrl = "")
}
