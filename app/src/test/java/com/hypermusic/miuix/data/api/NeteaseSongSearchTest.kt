package com.hypermusic.miuix.data.api

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NeteaseSongSearchTest {
    @Test fun cloudResultKeepsTheOriginalNameAndDisplaysTheTranslation() {
        val response = JsonParser.parseString("""{"code":200,"result":{"songs":[{"id":1,"name":"僕が死のうと思ったのは","tns":["曾经我也想过一了百了"],"ar":[{"id":2,"name":"中島美嘉"}],"al":{"id":3,"name":"Album"},"dt":345000}]}}""").asJsonObject
        val song = NeteaseApi.parseSongSearch(response).single()
        assertEquals("僕が死のうと思ったのは", song.title)
        assertEquals("僕が死のうと思ったのは（曾经我也想过一了百了）", song.searchDisplayTitle())
        assertEquals(listOf("neartist_2"), song.artistIds)
        assertEquals(345000L, song.duration)
    }

    @Test fun legacyRowsAndUntranslatedSongsRemainUsable() {
        val response = JsonParser.parseString("""{"result":{"songs":[null,{"id":2,"name":"Song","tns":["Song"],"artists":[{"id":5,"name":"Artist"}],"album":{"id":8,"name":"Album"},"duration":1000}]}}""").asJsonObject
        val song = NeteaseApi.parseSongSearch(response).single()
        assertEquals("Song", song.searchDisplayTitle())
        assertNull(song.translatedTitle)
        assertEquals("nealbum_8", song.albumId)
    }

    @Test fun anEmptySearchReturnsZeroRows() {
        val response = JsonParser.parseString("""{"code":200,"result":{"songCount":0}}""").asJsonObject
        assertEquals(emptyList<Any>(), NeteaseApi.parseSongSearch(response))
    }
}
