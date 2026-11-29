package com.hypermusic.miuix.data.api

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class MusicPlatform(val storageKey: String, val trackSource: String) {
    NETEASE("netease", "netease"),
    QQ("qq", "qqmusic"),
    BODIAN("bodian", "bodian"),
    KUGOU("kugou", "kugou"),
    QISHUI("qishui", "qishui");

    companion object {
        fun fromStorageKey(value: String?): MusicPlatform? = entries.firstOrNull { it.storageKey == value }
        fun fromTrackSource(value: String?): MusicPlatform? = entries.firstOrNull { it.trackSource == value }
    }
}

object PlatformManager {
    var current by mutableStateOf(MusicPlatform.NETEASE)
        private set
    private val selectedPlatform = MutableStateFlow(current)
    internal val selection = selectedPlatform.asStateFlow()
    private var context: Context? = null

    fun init(context: Context) {
        this.context = context.applicationContext
        val platform = MusicPlatform.fromStorageKey(context.getSharedPreferences("music_platform", Context.MODE_PRIVATE)
                .getString("current", "netease")) ?: MusicPlatform.NETEASE
        updateCurrent(platform)
    }

    fun select(platform: MusicPlatform) {
        context?.getSharedPreferences("music_platform", Context.MODE_PRIVATE)?.edit()
            ?.putString("current", platform.storageKey)?.apply()
        updateCurrent(platform)
    }

    private fun updateCurrent(platform: MusicPlatform) {
        current = platform
        selectedPlatform.value = platform
    }
}
