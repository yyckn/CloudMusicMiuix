package com.hypermusic.miuix.data.cache

import android.content.Context
import coil.request.ImageRequest
import coil.request.ImageResult
import coil.request.SuccessResult
import com.hypermusic.miuix.data.download.OfflineLibrary
import com.hypermusic.miuix.data.model.Track
import java.util.concurrent.ConcurrentHashMap

internal object PlayerArtwork {
    private val loading = ConcurrentHashMap<Pair<String, String>, Int>()

    fun isLoading(track: Track): Boolean = loading.containsKey(track.source to track.id)

    fun beginLoading(track: Track): () -> Unit {
        val key = track.source to track.id
        loading.compute(key) { _, count -> (count ?: 0) + 1 }
        return { loading.computeIfPresent(key) { _, count -> (count - 1).takeIf { it > 0 } }; Unit }
    }

    suspend fun load(context: Context, track: Track): ImageResult? {
        val url = track.imgUrl.takeIf(String::isNotBlank)?.let { cover ->
            if (track.source == "qqmusic" && cover.startsWith("https://y.gtimg.cn/music/photo_new/T002R"))
                cover.replace(Regex("T002R(?:300x300|800x800)M000"), "T002R1500x1500M000")
            else cover
        }
        val local = OfflineLibrary.cover(track)
        if (local == null && url == null) return null
        val loader = ImageCaches.get(context, ImageCaches.Kind.COVER)
        val finishLoading = beginLoading(track)
        try {
            val request = ImageRequest.Builder(context)
                .data(local ?: url)
                .size(if (track.source == "qqmusic") 1500 else 1080)
                .apply {
                    if (local == null && url != null) memoryCacheKey("player_cover_$url").diskCacheKey(url)
                }.build()
            val result = loader.execute(request)
            if (result is SuccessResult || track.source != "qqmusic" || url?.contains("T002R1500x1500M000") != true) return result
            val fallback = url.replace("T002R1500x1500M000", "T002R800x800M000")
            return loader.execute(ImageRequest.Builder(context).data(fallback).size(800)
                .memoryCacheKey("player_cover_$fallback").diskCacheKey(fallback).build())
        } finally {
            finishLoading()
        }
    }
}
