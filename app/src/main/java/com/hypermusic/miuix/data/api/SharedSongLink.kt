package com.hypermusic.miuix.data.api

import android.content.Context
import com.google.gson.JsonParser
import com.hypermusic.miuix.data.model.Track
import com.hypermusic.miuix.data.model.TrackPlatformData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** Resolves public song links to catalog entries. Audio still uses the regular account and player. */
internal object SharedSongLink {
    private val urlPattern = Regex("""https?://[^\s<>'"，。！？、；【】《》]+""", RegexOption.IGNORE_CASE)
    private val number = Regex("[1-9][0-9]{0,23}")
    private val qqMid = Regex("[A-Za-z0-9]{14}")
    private val kugouPath = Regex("/(?:kg)?mixsong/([a-zA-Z0-9]{1,32})\\.html")
    private val kugouData = Regex("""\bvar\s+phpParam\s*=\s*(\{[^\r\n]*\});""")
    private val redirectClient = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .callTimeout(8, TimeUnit.SECONDS)
        .build()

    internal data class Target(val platform: MusicPlatform, val id: String, val kugouSharePage: Boolean = false)

    internal fun platform(url: HttpUrl): MusicPlatform? {
        if (url.username.isNotEmpty() || url.password.isNotEmpty() || url.port != if (url.isHttps) 443 else 80) return null
        return when (url.host) {
            "music.163.com", "y.music.163.com", "163cn.tv" -> MusicPlatform.NETEASE
            "y.qq.com", "i.y.qq.com", "c.y.qq.com", "c6.y.qq.com" -> MusicPlatform.QQ
            "qishui.com", "www.qishui.com", "qishui.douyin.com", "music.douyin.com" -> MusicPlatform.QISHUI
            "www.kugou.com", "m.kugou.com", "m3ws.kugou.com", "t1.kugou.com", "t3.kugou.com" -> MusicPlatform.KUGOU
            "h5app.kuwo.cn" -> MusicPlatform.BODIAN
            else -> null
        }
    }

    internal fun extract(text: String): HttpUrl? = urlPattern.findAll(text.take(16_384))
        .mapNotNull { it.value.trimEnd(')', '）', ']', '.', ',', ';', '!', '?').toHttpUrlOrNull() }
        .firstOrNull { platform(it) != null && (target(it) != null || canRedirect(it)) }

    internal fun target(url: HttpUrl): Target? {
        val platform = platform(url) ?: return null
        val page = url.fragment?.takeIf { it.startsWith('/') && !it.startsWith("//") }
            ?.let { url.resolve(it) } ?: url
        val path = page.encodedPath.trimEnd('/')
        val id = when (platform) {
            MusicPlatform.NETEASE -> when (path) {
                "/song", "/m/song" -> page.queryParameter("id")?.takeIf { it.matches(number) }
                else -> Regex("/(?:m/)?song/([0-9]+)").matchEntire(path)?.groupValues?.get(1)?.takeIf { it.matches(number) }
            }?.takeIf { it.toLongOrNull() != null }
            MusicPlatform.QQ -> {
                val candidate = Regex("/(?:n/ryqq/songDetail|n/yqq/song)/([A-Za-z0-9]+)(?:\\.html)?")
                    .matchEntire(path)?.groupValues?.get(1)
                    ?: if (path in setOf("/v8/playsong.html", "/n2/m/share/details/song.html")) {
                        page.queryParameter("songmid") ?: page.queryParameter("songid")
                    } else null
                candidate?.takeIf { it.matches(qqMid) || it.matches(number) && it.toLongOrNull() != null }
            }
            MusicPlatform.QISHUI -> when (path) {
                "/qishui/share/track", "/share/track" -> page.queryParameter("track_id")
                else -> Regex("/track/([0-9]+)").matchEntire(path)?.groupValues?.get(1)
            }?.takeIf { it.matches(number) }
            MusicPlatform.KUGOU -> if (path == "/share/song.html" && page.host in setOf("m.kugou.com", "m3ws.kugou.com")) {
                (page.queryParameter("chain") ?: page.queryParameter("id"))?.takeIf { it.matches(Regex("[a-zA-Z0-9]{1,32}")) }
            } else kugouPath.matchEntire(path)?.groupValues?.get(1)
            MusicPlatform.BODIAN -> page.queryParameter("musicId")
                ?.takeIf { path == "/m/bodian/playMusic.html" && it.matches(number) && it.length <= 20 }
        } ?: return null
        return Target(platform, id, kugouSharePage = platform == MusicPlatform.KUGOU && path == "/share/song.html")
    }

    private fun canRedirect(url: HttpUrl): Boolean = when (url.host) {
        "163cn.tv" -> url.encodedPath.length > 1
        "t1.kugou.com", "t3.kugou.com" -> url.encodedPath == "/song.html"
        "c.y.qq.com", "c6.y.qq.com" -> url.encodedPath.startsWith("/base/fcgi-bin/")
        "qishui.douyin.com", "www.qishui.com", "qishui.com" -> url.encodedPath.startsWith("/s/")
        else -> false
    }

    suspend fun resolve(context: Context, text: String): Track {
        val url = extract(text) ?: error("没有找到受支持的单曲链接")
        val target = target(url) ?: withContext(Dispatchers.IO) { followSongRedirects(url) }
        return when (target.platform) {
            MusicPlatform.NETEASE -> NeteaseApi.getTracksByIds(listOf(target.id.toLong())).getOrThrow()
                .singleOrNull { it.id.removePrefix("netrack_") == target.id }
                ?: error("网易云音乐未返回该歌曲")
            MusicPlatform.QQ -> QqMusicApi.getSharedSong(target.id)
            MusicPlatform.QISHUI -> QishuiCatalog.parseTrack(QishuiCatalog(QishuiClient(context)).songDetail(target.id))
            MusicPlatform.KUGOU -> withContext(Dispatchers.IO) { kugouSong(target) }
            MusicPlatform.BODIAN -> {
                val detail = BodianCatalog(BodianClient(context)).songDetail(target.id)
                BodianCatalog.parseSong(detail).takeIf { it.id == "bodian_${target.id}" && it.title.isNotBlank() }
                    ?.copy(sourceUrl = "https://h5app.kuwo.cn/m/bodian/playMusic.html?musicId=${target.id}")
                    ?: error("波点音乐未返回该歌曲")
            }
        }
    }

    private suspend fun followSongRedirects(start: HttpUrl): Target {
        val sourcePlatform = platform(start)
        var url = start
        repeat(6) {
            currentCoroutineContext().ensureActive()
            target(url)?.let { return it }
            check(canRedirect(url)) { "该链接未指向单曲" }
            url = redirectClient.newCall(publicRequest(url)).execute().use { response ->
                val next = response.header("Location")?.let(url::resolve)
                check(response.isRedirect && next != null && platform(next) == sourcePlatform) { "短链接已失效或未指向单曲" }
                next
            }
        }
        return target(url) ?: error("音乐短链接跳转次数过多")
    }

    private fun publicRequest(url: HttpUrl): Request = Request.Builder()
        .url(url.newBuilder().scheme("https").port(443).build())
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/125.0.0.0 Mobile Safari/537.36")
        .build()

    private fun kugouSong(target: Target): Track {
        val url = if (target.kugouSharePage) {
            requireNotNull("https://m.kugou.com/share/song.html".toHttpUrlOrNull()).newBuilder()
                .addQueryParameter("chain", target.id).addQueryParameter("id", target.id).build()
        } else requireNotNull("https://m.kugou.com/kgmixsong/${target.id}.html".toHttpUrlOrNull())
        val html = redirectClient.newCall(publicRequest(url)).execute().use { response ->
            check(response.isSuccessful) { "酷狗音乐分享页无法加载" }
            response.peekBody(512 * 1024L).string()
        }
        return parseKugouSong(html, url.toString())
    }

    internal fun parseKugouSong(html: String, sourceUrl: String): Track {
        val data = kugouData.find(html)?.groupValues?.get(1)?.let { JsonParser.parseString(it).asJsonObject }
            ?: error("酷狗音乐分享页没有歌曲信息")
        val song = data.getAsJsonObject("song_info")?.getAsJsonObject("data") ?: error("酷狗音乐未返回该歌曲")
        val hash = data.get("hash")?.asString.orEmpty().uppercase().takeIf { it.matches(Regex("[A-F0-9]{32}")) }
            ?: error("酷狗音乐歌曲标识无效")
        val audioId = data.get("album_audio_id")?.asString.orEmpty().takeIf { it.matches(number) }.orEmpty()
        val title = song.get("songName")?.asString?.takeIf { it.isNotBlank() } ?: error("酷狗音乐歌曲名称缺失")
        val artist = song.get("singerName")?.asString.orEmpty()
        return Track(id = "kugou_${audioId.ifBlank { hash }}", title = title, artist = artist,
            artistId = song.get("singerId")?.asString.orEmpty(), album = "", albumId = data.get("album_id")?.asString.orEmpty(),
            source = "kugou", sourceUrl = sourceUrl, imgUrl = song.get("imgUrl")?.asString.orEmpty().replace("{size}", "400"),
            duration = (song.get("timeLength")?.asLong ?: 0L) * 1000,
            isVip = (song.get("pay_type")?.asInt ?: 0) > 0,
            platformData = TrackPlatformData(kugouHash = hash, kugouAlbumAudioId = audioId))
    }
}
