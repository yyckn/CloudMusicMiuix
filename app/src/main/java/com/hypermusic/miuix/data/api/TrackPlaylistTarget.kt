package com.hypermusic.miuix.data.api

import android.content.Context
import com.hypermusic.miuix.data.model.Track

internal data class TrackPlaylistTarget(
    val id: String,
    val title: String,
    val cover: String,
    val count: Long?,
    val append: suspend () -> Unit,
)

internal suspend fun editablePlaylists(context: Context, track: Track): List<TrackPlaylistTarget> = when (track.source) {
    "netease" -> NeteaseApi.editablePlaylists(track)
    "qqmusic" -> QqMusicApi.editablePlaylists(track)
    "bodian" -> {
        val client = BodianClient(context)
        val auth = BodianAuth(context, client)
        val revision = auth.sessionRevision()
        val library = BodianLibrary(client, auth, BodianCatalog(client))
        val lists = library.playlists()
        lists.created.filter { !it.isAlbum && it.id != lists.liked?.id }.distinctBy { it.id }.map { list ->
            TrackPlaylistTarget("bodian:${list.source}:${list.id}", list.title, list.cover, list.count.toLong()) {
                library.updateOwnedPlaylist(list.id, listOf(track.id), false, revision)
            }
        }
    }
    "kugou" -> {
        val client = KugouClient(context)
        val auth = KugouAuth(context, client)
        val revision = auth.sessionGeneration()
        val library = KugouLibrary(client, auth)
        val lists = mutableListOf<KugouLibrary.Collection>()
        var page: Int? = 1
        val seen = mutableSetOf<Int>()
        while (page != null) {
            check(seen.add(page) && seen.size <= 200) { "酷狗音乐歌单分页异常" }
            val result = library.collections(page)
            lists += result.items
            page = result.nextPage
        }
        lists.filter { it.owned && !it.album && !it.liked && it.listId.isNotBlank() }.distinctBy { it.listId }.map { list ->
            TrackPlaylistTarget(list.globalId.ifBlank { list.listId }, list.title, list.cover, list.count.toLong()) {
                library.addToOwnedPlaylist(track, list.listId, revision)
            }
        }
    }
    "qishui" -> {
        val client = QishuiClient(context)
        val auth = QishuiAuth(context, client)
        val revision = auth.sessionGeneration()
        val library = QishuiLibrary(client, auth)
        val lists = mutableListOf<QishuiLibrary.Playlist>()
        var cursor = ""
        val seen = mutableSetOf<String>()
        do {
            check(seen.add(cursor) && seen.size <= 500) { "汽水音乐歌单分页异常" }
            val result = library.playlists(cursor)
            lists += result.items
            cursor = if (result.hasMore) requireNotNull(result.nextCursor) else ""
        } while (cursor.isNotEmpty())
        lists.filter { it.owned && !it.liked }.distinctBy { it.id }.map { list ->
            val info = QishuiCatalog.playlistEntity(list.data)
            TrackPlaylistTarget(info?.id ?: "qishui:${list.id}:${list.ownerId}", info?.title.orEmpty(), info?.imageUrl.orEmpty(), info?.songCount) {
                library.editPlaylist(list.id, listOf(track.id.removePrefix("qishui_")), false, revision)
            }
        }
    }
    else -> error("此平台暂未接入个人歌单编辑")
}
