package com.hypermusic.miuix.viewmodel

import com.hypermusic.miuix.data.model.Track

internal fun Track.hasSameQueueIdentity(other: Track): Boolean = source == other.source && id == other.id

internal fun moveTrackAfterCurrent(queue: List<Track>, current: Track, next: Track): List<Track> {
    if (next.hasSameQueueIdentity(current)) return queue
    val queuedTrack = if (next.localDownloadId.isNullOrBlank()) {
        queue.firstOrNull { it.hasSameQueueIdentity(next) } ?: next
    } else next
    val updated = queue.filterNot { it.hasSameQueueIdentity(next) }.toMutableList()
    val index = updated.indexOfFirst { it.hasSameQueueIdentity(current) }
    if (index < 0) updated.add(0, current)
    updated.add(if (index < 0) 1 else index + 1, queuedTrack)
    return updated
}
