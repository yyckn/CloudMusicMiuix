package com.hypermusic.miuix.ui.pages
import com.hypermusic.miuix.ui.components.pageViewportTopInset
import com.hypermusic.miuix.ui.components.pageScrollTopInset

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hypermusic.miuix.ui.components.LocalMusicCard
import com.hypermusic.miuix.ui.components.LocalWideNavigationStartInset
import com.hypermusic.miuix.ui.components.pageLayerBackdrop
import com.hypermusic.miuix.ui.components.rememberPageBlurBackdrop
import com.hypermusic.miuix.ui.components.sharedCover
import com.hypermusic.miuix.ui.components.playlistCoverKey
import com.hypermusic.miuix.ui.components.albumCoverKey
import com.hypermusic.miuix.ui.components.AsyncImage
import com.hypermusic.miuix.data.model.AlbumInfo
import com.hypermusic.miuix.data.model.RecommendPlaylist
import com.hypermusic.miuix.data.model.displayPlaylistTitle
import com.hypermusic.miuix.ui.FeedBottomPads
import com.hypermusic.miuix.viewmodel.RecommendState
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun PlaylistPage(
    recommendState: RecommendState,
    onPlaylistClick: (String, String, String) -> Unit,
    onRefresh: () -> Unit,
    isLoggedIn: Boolean,
    onLoginClick: () -> Unit = {},
    onIntelligenceMode: (String, String) -> Unit = { _, _ -> },
    onNavigateToAlbum: (Long, String) -> Unit = { _, _ -> },
    onSearchClick: () -> Unit = {},
    showSearchAction: Boolean = true,
    onLocalMusicClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    var category by rememberSaveable { mutableStateOf(CollectionCategory.All) }
    val listState = rememberCollectionListState(category)
    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    // 下拉刷新回调
    LaunchedEffect(isRefreshing) {
        if (isRefreshing && isLoggedIn) {
            onRefresh()
            isRefreshing = false
        } else {
            isRefreshing = false
        }
    }

    // 个人收藏的音乐 / 其他人收藏的歌单（归到「歌单」）/ 自建歌单 / 收藏的专辑
    val likedPlaylists = recommendState.userPlaylists.filter {
        it.title.contains("喜欢") || it.title.contains("收藏的音乐")
    }.map { it.copy(title = displayPlaylistTitle(it.title)) }
    // 自建 + 收藏的他人歌单，统一放在「歌单」下
    val otherPlaylists = recommendState.userPlaylists.filter {
        !it.title.contains("喜欢") && !it.title.contains("收藏的音乐")
    }
    val userAlbums = recommendState.userAlbums
    val cloudDiskPlaylist = RecommendPlaylist(
        id = "cloud_disk",
        title = "音乐云盘",
        coverImgUrl = recommendState.cloudDiskCoverUrl,
        trackCount = 0,
        isCloudDisk = true
    )

    val blurBackdrop = rememberPageBlurBackdrop()

    Scaffold(
        topBar = {
            CollectionTopBar(category, { category = it }, scrollBehavior, blurBackdrop, onSearchClick, showSearchAction)
        }
    ) { paddingValues ->
        val topPadding = paddingValues.calculateTopPadding()
        val collectionList: @Composable () -> Unit = {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = LocalWideNavigationStartInset.current)
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(top = pageScrollTopInset(topPadding) + 12.dp, bottom = FeedBottomPads.More),
                overscrollEffect = null,
            ) {
                val cardModifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)
                if (category.includes(CollectionCategory.Personal)) {
                    if (category == CollectionCategory.All) item { SmallTitle("个人收藏") }
                    if (isLoggedIn) {
                        if (likedPlaylists.isEmpty()) item { CollectionMessage("暂无收藏的音乐") }
                        items(likedPlaylists) { playlist ->
                            UserPlaylistCard(playlist, { onPlaylistClick(playlist.id, playlist.coverImgUrl, playlist.title) }, cardModifier)
                        }
                        item {
                            UserPlaylistCard(
                                cloudDiskPlaylist,
                                { onPlaylistClick(cloudDiskPlaylist.id, cloudDiskPlaylist.coverImgUrl, cloudDiskPlaylist.title) },
                                cardModifier,
                            )
                        }
                    }
                    item { LocalMusicCard(onLocalMusicClick) }
                }
                if (!isLoggedIn) {
                    item { CollectionMessage("登录后即可查看收藏") }
                } else {
                    if (category.includes(CollectionCategory.Playlists)) {
                        if (category == CollectionCategory.All && otherPlaylists.isNotEmpty()) item { SmallTitle("歌单") }
                        if (category == CollectionCategory.Playlists && otherPlaylists.isEmpty()) item { CollectionMessage("暂无歌单") }
                        items(otherPlaylists) { playlist ->
                            UserPlaylistCard(playlist, { onPlaylistClick(playlist.id, playlist.coverImgUrl, playlist.title) }, cardModifier)
                        }
                    }
                    if (category.includes(CollectionCategory.Albums)) {
                        if (category == CollectionCategory.All && userAlbums.isNotEmpty()) item { SmallTitle("专辑") }
                        if (category == CollectionCategory.Albums && userAlbums.isEmpty()) item { CollectionMessage("暂无收藏的专辑") }
                        items(userAlbums) { album ->
                            UserAlbumCard(album, onClick = { onNavigateToAlbum(album.id, album.picUrl) }, modifier = cardModifier)
                        }
                    }
                }
            }
        }
        val listModifier = Modifier.padding(top = pageViewportTopInset(topPadding)).pageLayerBackdrop(blurBackdrop)
        if (isLoggedIn) {
            PullToRefresh(
                isRefreshing = isRefreshing,
                onRefresh = { isRefreshing = true },
                pullToRefreshState = pullToRefreshState,
                contentPadding = PaddingValues(top = pageScrollTopInset(topPadding)),
                topAppBarScrollBehavior = scrollBehavior,
                refreshTexts = listOf("继续下拉以刷新", "松手后刷新", "正在刷新...", "刷新成功"),
                modifier = listModifier,
                content = collectionList,
            )
        } else {
            Box(listModifier) { collectionList() }
        }
    }
}

@Composable
internal fun UserPlaylistCard(
    playlist: RecommendPlaylist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(imageLoader = com.hypermusic.miuix.data.cache.ImageCaches.get(androidx.compose.ui.platform.LocalContext.current, com.hypermusic.miuix.data.cache.ImageCaches.Kind.THUMBNAIL), model = playlist.coverImgUrl,
                contentDescription = playlist.title,
                modifier = Modifier
                    .size(56.dp)
                    .sharedCover(playlistCoverKey(playlist.id), 8.dp),
                contentScale = ContentScale.Crop,
                error = com.hypermusic.miuix.ui.components.rememberMusicImageFallbackPainter()
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = playlist.title,
                    style = MiuixTheme.textStyles.main,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (!playlist.isCloudDisk) {
                    Text(
                        text = "${playlist.trackCount}首歌曲",
                        style = MiuixTheme.textStyles.subtitle,
                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun UserAlbumCard(
    album: AlbumInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isQq: Boolean = false
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(imageLoader = com.hypermusic.miuix.data.cache.ImageCaches.get(androidx.compose.ui.platform.LocalContext.current, com.hypermusic.miuix.data.cache.ImageCaches.Kind.THUMBNAIL), model = album.picUrl,
                contentDescription = album.name,
                modifier = Modifier
                    .size(56.dp)
                    .sharedCover(albumCoverKey(album.id, isQq), 8.dp),
                contentScale = ContentScale.Crop,
                error = com.hypermusic.miuix.ui.components.rememberMusicImageFallbackPainter()
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = album.name,
                    style = MiuixTheme.textStyles.main,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (album.artist.isNotEmpty()) album.artist else "${album.size}首歌曲",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatPlayCount(count: Long): String {
    return when {
        count >= 100_000_000 -> "%.1f亿播放".format(count / 100_000_000.0)
        count >= 10_000 -> "%.1f万播放".format(count / 10_000.0)
        else -> "$count 播放"
    }
}
