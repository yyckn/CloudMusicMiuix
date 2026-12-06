package com.hypermusic.miuix.data.backup

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.hypermusic.miuix.data.api.AdditionalAccounts
import com.hypermusic.miuix.data.api.MusicPlatform
import com.hypermusic.miuix.data.model.PlaybackQualityPreferences

internal enum class BackupSection(val key: String, val title: String, val containsAudio: Boolean = false) {
    Downloads("downloads", "本地下载歌曲", containsAudio = true),
    VocalSeparations("vocalSeparations", "人声分离歌曲", containsAudio = true),
    Settings("settings", "设置项"),
    LyricMatches("lyricMatches", "歌词匹配规则"),
    LyricExclusions("lyricExclusions", "歌词排除规则"),
    Audio("audioEffects", "音效"),
    Accounts("accounts", "账号信息"),
}

internal object BackupPreferences {
    private val gson = Gson()
    private val additionalPlatforms = listOf(MusicPlatform.BODIAN, MusicPlatform.KUGOU, MusicPlatform.QISHUI)
    private val themeToggles = setOf("use_floating_bar", "gaussian_blur_enabled", "auto_collapse_floating_player",
        "follow_monet", "predictive_back", "use_round_cover", "large_screen_car_layout", "keep_screen_on",
        "player_immersive_mode", "word_by_word_lyrics", "auto_upgrade_lyrics", "show_japanese_romaji",
        "show_cast_button", "show_quality", "fade_enabled", "background_photo_enabled")
    private val stores = mapOf(
        BackupSection.Settings to mapOf(
            "theme_settings" to null, "keyboard_shortcuts" to null, "app_icon_settings" to null,
            "cache_settings" to null, "lyricon_prefs" to null, "vocal_separation" to null, "music_platform" to null,
            "listening_history_settings" to setOf("recording", "upload", "mode", "retention"),
            "player_prefs" to (setOf("play_mode", "playback_speed", "total_audio_quality_index", "audio_quality_index") +
                MusicPlatform.entries.map(PlaybackQualityPreferences::key)),
            "downloads" to setOf("warn_mobile", "parallel", "quality_netease", "quality_qq", "quality_bodian", "quality_kugou", "quality_qishui"),
        ),
        BackupSection.LyricMatches to mapOf("lyric_matches" to null),
        BackupSection.LyricExclusions to mapOf("lyric_exclusion_settings" to null),
        BackupSection.Audio to mapOf("audio_effects" to null),
        BackupSection.Accounts to mapOf(
            "netease_prefs" to setOf("accounts", "cookies", "multi_account_enabled"),
            "qqmusic_prefs" to setOf("accounts", "credential", "account_name", "data_account_id", "playback_account_id", "multi_account_enabled"),
            "player_prefs" to setOf("data_account_index", "playback_account_index"),
            "shared_playback_accounts" to null,
        ),
    )

    fun snapshot(context: Context, section: BackupSection): JsonObject = JsonObject().apply {
        stores[section].orEmpty().forEach { (store, allowed) ->
            val values = JsonObject()
            context.getSharedPreferences(store, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                if (allowed == null || key in allowed) encode(value)?.let { values.add(key, it) }
            }
            if (values.size() != 0) add(store, values)
        }
        if (section == BackupSection.Accounts) {
            val additional = JsonObject()
            additionalPlatforms.forEach { platform ->
                val data = AdditionalAccounts(context, platform).exportBackup()
                if (data.accounts.isNotEmpty()) additional.add(platform.storageKey, gson.toJsonTree(data))
            }
            if (additional.size() != 0) add("additionalAccounts", additional)
        }
    }

    fun restore(context: Context, section: BackupSection, data: JsonObject) {
        stores[section].orEmpty().forEach { (store, allowed) ->
            val values = data.get(store)?.takeIf { it.isJsonObject }?.asJsonObject ?: return@forEach
            val prefs = context.getSharedPreferences(store, Context.MODE_PRIVATE)
            val current = prefs.all
            val editor = prefs.edit()
            values.entrySet().forEach { (key, raw) ->
                if (allowed == null || key in allowed) {
                    val decoded = raw.takeIf { it.isJsonObject }?.asJsonObject?.let(::decode)
                    if (decoded != null && hasStorageType(store, key, decoded) &&
                        (current[key] == null || current[key]?.javaClass == decoded.javaClass || (current[key] is Set<*> && decoded is Set<*>))) {
                        editor.write(key, decoded)
                    }
                }
            }
            check(editor.commit()) { "无法保存${section.title}" }
        }
        if (section == BackupSection.Accounts) {
            val additional = data.get("additionalAccounts")?.takeIf { it.isJsonObject }?.asJsonObject ?: return
            additionalPlatforms.forEach { platform ->
                additional.get(platform.storageKey)?.let {
                    AdditionalAccounts(context, platform).restoreBackup(gson.fromJson(it, AdditionalAccounts.PortableAccounts::class.java))
                }
            }
        }
    }

    private fun hasStorageType(store: String, key: String, value: Any): Boolean = when (store) {
        "theme_settings" -> when (key) {
            "page_scale" -> value is Float
            in themeToggles -> value is Boolean
            else -> value is Int
        }
        "keyboard_shortcuts" -> if (key == "enabled") value is Boolean else value is Int
        "downloads" -> if (key == "warn_mobile") value is Boolean else value is Int
        "audio_effects" -> if (key == "loudness") value is Int else value is String
        "player_prefs" -> if (key == "playback_speed") value is Float else value is Int
        "lyric_exclusion_settings" -> if (key == "enabled") value is Boolean else value is String
        "cache_settings" -> value is Int
        "lyricon_prefs" -> value is Boolean
        "listening_history_settings" -> if (key == "recording" || key == "upload") value is Boolean else value is String
        "netease_prefs", "qqmusic_prefs" -> if (key == "multi_account_enabled") value is Boolean else value is String
        else -> value is String
    }

    private fun encode(value: Any?): JsonObject? = JsonObject().apply {
        when (value) {
            is Boolean -> { addProperty("type", "boolean"); addProperty("value", value) }
            is Int -> { addProperty("type", "int"); addProperty("value", value) }
            is Long -> { addProperty("type", "long"); addProperty("value", value) }
            is Float -> { addProperty("type", "float"); addProperty("value", value) }
            is String -> { addProperty("type", "string"); addProperty("value", value) }
            is Set<*> -> {
                addProperty("type", "strings")
                add("value", JsonArray().apply { value.filterIsInstance<String>().forEach { add(it) } })
            }
            else -> return null
        }
    }

    private fun decode(record: JsonObject): Any? = runCatching {
        val value = record.get("value") ?: return null
        when (record.get("type")?.asString) {
            "boolean" -> value.asJsonPrimitive.takeIf { it.isBoolean }?.asBoolean
            "int" -> value.asJsonPrimitive.takeIf { it.isNumber }?.asString?.toIntOrNull()
            "long" -> value.asJsonPrimitive.takeIf { it.isNumber }?.asString?.toLongOrNull()
            "float" -> value.asJsonPrimitive.takeIf { it.isNumber }?.asString?.toFloatOrNull()?.takeIf(Float::isFinite)
            "string" -> value.asJsonPrimitive.takeIf { it.isString }?.asString
            "strings" -> value.asJsonArray.map { it.asJsonPrimitive.asString }.toSet()
            else -> null
        }
    }.getOrNull()

    private fun SharedPreferences.Editor.write(key: String, value: Any) {
        when (value) {
            is Boolean -> putBoolean(key, value)
            is Int -> putInt(key, value)
            is Long -> putLong(key, value)
            is Float -> putFloat(key, value)
            is String -> putString(key, value)
            is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
        }
    }
}
