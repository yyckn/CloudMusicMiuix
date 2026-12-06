package com.hypermusic.miuix.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

internal data class PreloadNetwork(val constrained: Boolean) {
    val leadMs: Long get() = if (constrained) 25_000L else 45_000L
    val maxAudioBytes: Long get() = (if (constrained) 8L else 48L) * 1024 * 1024

    fun readyForMedia(position: Long, duration: Long, buffered: Long, speed: Float): Boolean {
        val remaining = duration - position
        if (remaining <= 0 || remaining / speed.coerceAtLeast(0.5f) > leadMs) return false
        val neededBuffer = if (constrained) remaining else minOf(remaining, 12_000L)
        return buffered - position >= (neededBuffer - 500L).coerceAtLeast(0L)
    }

    companion object {
        fun current(context: Context): PreloadNetwork? {
            val manager = context.getSystemService(ConnectivityManager::class.java) ?: return null
            val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return null
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) return null
            val constrained = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
                caps.linkDownstreamBandwidthKbps < 3_000
            return PreloadNetwork(constrained)
        }
    }
}
