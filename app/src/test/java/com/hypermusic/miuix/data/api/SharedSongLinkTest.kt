package com.hypermusic.miuix.data.api

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SharedSongLinkTest {
    @Test fun matchesSingleSongsAcrossPlatforms() {
        val samples = listOf(
            Triple("https://music.163.com/#/song?id=566436427", MusicPlatform.NETEASE, "566436427"),
            Triple("https://y.music.163.com/m/song?id=566436427&userid=1", MusicPlatform.NETEASE, "566436427"),
            Triple("https://y.qq.com/n/ryqq/songDetail/0039MnYb0qxYhV", MusicPlatform.QQ, "0039MnYb0qxYhV"),
            Triple("https://y.qq.com/n/ryqq/songDetail/109192643", MusicPlatform.QQ, "109192643"),
            Triple("https://i.y.qq.com/v8/playsong.html?songmid=0039MnYb0qxYhV", MusicPlatform.QQ, "0039MnYb0qxYhV"),
            Triple("https://music.douyin.com/qishui/share/track?track_id=7512772704484722704", MusicPlatform.QISHUI, "7512772704484722704"),
            Triple("https://www.qishui.com/track/7512772704484722704", MusicPlatform.QISHUI, "7512772704484722704"),
            Triple("https://www.kugou.com/mixsong/j60tx59.html?share=1", MusicPlatform.KUGOU, "j60tx59"),
            Triple("https://m.kugou.com/kgmixsong/j60tx59.html", MusicPlatform.KUGOU, "j60tx59"),
            Triple("https://h5app.kuwo.cn/m/bodian/playMusic.html?uid=-1&musicId=338382328&opusId=", MusicPlatform.BODIAN, "338382328"),
        )
        samples.forEach { (url, platform, id) ->
            assertEquals(url, SharedSongLink.Target(platform, id), SharedSongLink.target(url.toHttpUrl()))
        }
    }

    @Test fun extractsLinksFromShareTextAndRecognizesShortLinks() {
        val link = "https://music.163.com/song?id=123"
        assertEquals(link.toHttpUrl(), SharedSongLink.extract("网易云分享（$link）。 https://example.com/"))
        assertNotNull(SharedSongLink.extract("分享 https://c6.y.qq.com/base/fcgi-bin/u?__=CuU2m4lL02Xv"))
        assertNotNull(SharedSongLink.extract("https://163cn.tv/abc"))
        assertNotNull(SharedSongLink.extract("https://qishui.douyin.com/s/iX7WJ2W2/"))
        assertNotNull(SharedSongLink.extract("https://t1.kugou.com/song.html?id=aZ007ebEnV2"))
        assertEquals(SharedSongLink.Target(MusicPlatform.KUGOU, "aZ007ebEnV2", kugouSharePage = true),
            SharedSongLink.target("https://m.kugou.com/share/song.html?chain=aZ007ebEnV2&id=aZ007ebEnV2".toHttpUrl()))
    }

    @Test fun avoidsUnrelatedPagesAndUntrustedHosts() {
        listOf(
            "https://music.163.com/#/playlist?id=123",
            "https://y.qq.com/n/ryqq/playlist/123",
            "https://i.y.qq.com/n2/m/share/details/taoge.html?songid=123",
            "https://music.douyin.com/qishui/share/ugc_video?track_id=123",
            "https://music.163.com.evil.example/song?id=123",
            "https://ignored@music.163.com/song?id=123",
            "https://music.163.com:8443/song?id=123",
        ).forEach { assertNull(it, SharedSongLink.extract(it)) }
    }

    @Test fun kugouSharePageUsesCatalogIdentifiersRatherThanTheWebAudioUrl() {
        val track = SharedSongLink.parseKugouSong(
            """<script>var phpParam = {"hash":"4CBCEFC45B564328E86B45F5C2954EBA","album_id":977304,"album_audio_id":"32193717","song_info":{"data":{"songName":"Punky Funky Love","singerName":"GRANRODEO","timeLength":271,"pay_type":1,"url":"https://example.com/audio"}}};</script>""",
            "https://m.kugou.com/kgmixsong/j60tx59.html",
        )
        assertEquals("kugou_32193717", track.id)
        assertEquals("Punky Funky Love", track.title)
        assertEquals("4CBCEFC45B564328E86B45F5C2954EBA", track.platform.kugouHash)
        assertEquals(271_000L, track.duration)
        assertNull(track.url)
    }
}
