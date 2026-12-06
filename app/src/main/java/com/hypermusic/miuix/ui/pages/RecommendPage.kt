package com.hypermusic.miuix.ui.pages
import com.hypermusic.miuix.ui.components.pageViewportTopInset
import com.hypermusic.miuix.ui.components.pageScrollTopInset


import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.hypermusic.miuix.ui.components.BlurredBar
import com.hypermusic.miuix.ui.components.LocalWideNavigationStartInset
import com.hypermusic.miuix.ui.components.recommendationRowPadding
import com.hypermusic.miuix.ui.components.pageLayerBackdrop
import com.hypermusic.miuix.ui.components.rememberPageBlurBackdrop
import com.hypermusic.miuix.ui.components.sharedCover
import com.hypermusic.miuix.ui.components.playlistCoverKey
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hypermusic.miuix.ui.components.AsyncImage
import com.hypermusic.miuix.data.model.AlbumInfo
import com.hypermusic.miuix.data.model.ArtistInfo
import com.hypermusic.miuix.data.model.RecommendPlaylist
import com.hypermusic.miuix.data.model.Track
import com.hypermusic.miuix.ui.FeedBottomPads
import com.hypermusic.miuix.ui.theme.ThemeSettings
import com.hypermusic.miuix.viewmodel.MusicPlayerViewModel
import com.hypermusic.miuix.viewmodel.RecommendState
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecommendPage(
    recommendState: RecommendState,
    onPlaylistClick: (String, String, String) -> Unit,
    viewModel: MusicPlayerViewModel,
    isLoggedIn: Boolean,
    isPlayerPageVisible: Boolean = false,
    onOpenPlayerPage: () -> Unit = {},
    onIntelligenceMode: (String, String) -> Unit = { _, _ -> },
    onArtistClick: (String) -> Unit = {},
    onAlbumClick: (Long) -> Unit = {},
    onSearchClick: () -> Unit = {},
    showSearchAction: Boolean = true,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = MiuixScrollBehavior()
    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()
    val context = LocalContext.current

    // 下拉刷新回调
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            // 不显示全屏加载态，仅刷新数据（顶部 4 个卡片保持不重建，仅每日推荐封面随数据更新）
            viewModel.loadRecommendPlaylists(showLoading = false)
            viewModel.loadDailyRecommendSongs()
            viewModel.loadUserPlaylists(force = true)
            viewModel.loadRadarPlaylists()
            viewModel.loadTopArtists()
            viewModel.loadNewAlbums()
            isRefreshing = false
        }
    }

    val blurBackdrop = rememberPageBlurBackdrop()

    Scaffold(
        topBar = {
            BlurredBar(backdrop = blurBackdrop) {
                TopAppBar(
                    actions = { com.hypermusic.miuix.ui.components.SearchPlatformActions(onSearchClick, showSearchAction && scrollBehavior.state.collapsedFraction >= 0.99f) },
                    title = "推荐",
                    largeTitle = "推荐",
                    color = if (blurBackdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
                    scrollBehavior = scrollBehavior,
                    defaultWindowInsetsPadding = false,
                    contentStartPadding = LocalWideNavigationStartInset.current,
                )
            }
        }
    ) { paddingValues ->
        PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = { isRefreshing = true },
            pullToRefreshState = pullToRefreshState,
            contentPadding = PaddingValues(top = pageScrollTopInset(paddingValues.calculateTopPadding())),
            topAppBarScrollBehavior = scrollBehavior,
            refreshTexts = listOf(
                "继续下拉以刷新",
                "松手后刷新",
                "正在刷新...",
                "刷新成功"
            ),
            modifier = Modifier
                .padding(top = pageViewportTopInset(paddingValues.calculateTopPadding()))
                .pageLayerBackdrop(blurBackdrop)
        ) {
            run {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(top = pageScrollTopInset(paddingValues.calculateTopPadding()) + 8.dp, bottom = FeedBottomPads.More)
                ) {
                    if (showSearchAction) item { SearchEntry(onSearchClick) }
                    item { SmallTitle("专属推荐", Modifier.padding(start = LocalWideNavigationStartInset.current)) }

                    // 2. 播放模式（仅卡片，无标题/解释）
                    item {
                        PlayModeRow(
                            dailySongs = recommendState.dailySongs,
                            userPlaylists = recommendState.userPlaylists,
                            isLoggedIn = isLoggedIn,
                            randomBackgroundActive = !isPlayerPageVisible,
                            onRandomPlayClick = {
                                if (isLoggedIn) {
                                    viewModel.playRandomOne()
                                    onOpenPlayerPage()
                                } else {
                                    android.widget.Toast.makeText(context, "请登录后使用", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            },
                            onDailyRecommendClick = {
                                onPlaylistClick("daily_recommend", "", "每日推荐")
                            },
                            onFmClick = {
                                if (isLoggedIn) {
                                    if (viewModel.isFMMode) {
                                        android.widget.Toast.makeText(context, "已经在私人FM模式中", android.widget.Toast.LENGTH_SHORT).show()
                                    } else {
                                        viewModel.enterFMMode()
                                        onOpenPlayerPage()
                                    }
                                } else {
                                    android.widget.Toast.makeText(context, "请登录后使用", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            },
                            onIntelligenceModeClick = { trackId, playlistId ->
                                if (isLoggedIn) {
                                    if (viewModel.isIntelligenceMode) {
                                        android.widget.Toast.makeText(context, "已经在心动模式中", android.widget.Toast.LENGTH_SHORT).show()
                                    } else {
                                        onIntelligenceMode(trackId, playlistId)
                                    }
                                } else {
                                    android.widget.Toast.makeText(context, "请登录后使用", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }

                    // 2. 专属歌单 / 推荐歌单
                    if (recommendState.playlists.isNotEmpty()) {
                        item {
                            val sectionTitle = "专属歌单"
                            HomeSection(title = sectionTitle, lastCardTitle = recommendState.playlists.lastOrNull()?.title) {
                                items(recommendState.playlists, key = { it.id }) { playlist ->
                                    CoverCard(
                                        modifier = Modifier.animateItem(),
                                        coverUrl = playlist.coverImgUrl,
                                        sharedCoverKey = playlistCoverKey(playlist.id),
                                        title = playlist.title,
                                        subtitle = if (playlist.playCount > 0) formatRecommendPlayCount(playlist.playCount) else "",
                                        onClick = { onPlaylistClick(playlist.id, playlist.coverImgUrl, playlist.title) }
                                    )
                                }
                            }
                        }
                    }

                    // 3. 雷达歌单
                    if (recommendState.radarPlaylists.isNotEmpty()) {
                        item {
                            HomeSection(
                                title = "雷达歌单",
                                lastCardTitle = recommendState.radarPlaylists.lastOrNull()?.title?.substringAfterLast("|")?.trim()
                            ) {
                                items(recommendState.radarPlaylists, key = { it.id }) { playlist ->
                                    // 「私人雷达」等个性化歌单：首页只显示基础名称（如「私人雷达」），点进去再看完整歌单
                                    val displayTitle = if (playlist.title.contains("|")) {
                                        playlist.title.substringAfterLast("|").trim()
                                    } else {
                                        playlist.title
                                    }
                                    CoverCard(
                                        coverUrl = playlist.coverImgUrl,
                                        sharedCoverKey = playlistCoverKey(playlist.id),
                                        title = displayTitle,
                                        subtitle = if (playlist.playCount > 0) formatRecommendPlayCount(playlist.playCount) else "",
                                        onClick = { onPlaylistClick(playlist.id, playlist.coverImgUrl, displayTitle) }
                                    )
                                }
                            }
                        }
                    }

                    // 4. 新碟上架
                    if (recommendState.newAlbums.isNotEmpty()) {
                        item {
                            HomeSection(
                                title = "新碟上架",
                                lastCardTitle = recommendState.newAlbums.lastOrNull()?.name
                            ) {
                                items(recommendState.newAlbums, key = { it.id }) { album ->
                                    AlbumCard(
                                        modifier = Modifier.animateItem(),
                                        album = album,
                                        onClick = { if (album.id > 0) onAlbumClick(album.id) }
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }

    }
}

/**
 * 首页板块：标准小标题和一行横向卡片
 */
@Composable
internal fun HomeSection(
    title: String,
    lastCardTitle: String? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    val rowState = rememberLazyListState()
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val titleLayout = measurer.measure(
        text = lastCardTitle.orEmpty(),
        style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        constraints = Constraints(maxWidth = with(density) { 156.dp.roundToPx() })
    )
    val footerLayout = measurer.measure("0次播放", MiuixTheme.textStyles.footnote2)
    val placeholderHeight = 156.dp + 8.dp + 4.dp + with(density) {
        (titleLayout.size.height + footerLayout.size.height).toDp()
    }
    val placeholderColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Column(modifier = Modifier.fillMaxWidth()) {
        SmallTitle(title, Modifier.padding(start = LocalWideNavigationStartInset.current))
        Box(Modifier.fillMaxWidth().padding(bottom = 12.dp)
            .heightIn(min = if (lastCardTitle != null) placeholderHeight else 0.dp)) {
            // Paint only unused viewport space; placeholders are never LazyRow items.
            Canvas(Modifier.matchParentSize()) {
                val info = rowState.layoutInfo
                val last = info.visibleItemsInfo.lastOrNull()
                if (lastCardTitle != null && last != null && last.index == info.totalItemsCount - 1) {
                    val gap = 12.dp.toPx()
                    val cardSize = 156.dp.toPx()
                    var x = last.offset + last.size - info.viewportStartOffset + gap
                    val right = size.width - gap
                    val lineCount = titleLayout.lineCount.coerceAtLeast(1)
                    val lineHeight = titleLayout.size.height.toFloat() / lineCount
                    clipRect(right = right) {
                        while (x < right) {
                            drawRoundRect(placeholderColor, Offset(x, 0f), Size(cardSize, cardSize), CornerRadius(12.dp.toPx()))
                            val titleTop = cardSize + 8.dp.toPx()
                            repeat(lineCount) { line ->
                                drawRoundRect(placeholderColor,
                                    Offset(x, titleTop + line * lineHeight + lineHeight * 0.18f),
                                    Size(cardSize * (if (line == 0) 0.9f else 0.65f), lineHeight * 0.64f), CornerRadius(4.dp.toPx()))
                            }
                            val footerHeight = footerLayout.size.height.toFloat()
                            drawRoundRect(placeholderColor,
                                Offset(x, titleTop + titleLayout.size.height + 4.dp.toPx() + footerHeight * 0.18f),
                                Size(cardSize * 0.45f, footerHeight * 0.64f), CornerRadius(4.dp.toPx()))
                            x += cardSize + gap
                        }
                    }
                }
            }
            LazyRow(
                state = rowState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = recommendationRowPadding()
            ) {
                content()
            }
        }
    }
}

/**
 * 平板首页板块：两行卡片，按列横向滚动
 */
@Composable
internal fun <T> TabletHomeSection(
    title: String,
    cards: List<T>,
    card: @Composable (T, Modifier) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SmallTitle(title, Modifier.padding(start = LocalWideNavigationStartInset.current))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            val cardWidth = ((maxWidth - LocalWideNavigationStartInset.current) / 3.2f).coerceIn(220.dp, 300.dp)
            val columns = (cards.size + 1) / 2
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = recommendationRowPadding()
            ) {
                items(columns) { columnIndex ->
                    val top = cards[columnIndex]
                    val bottom = cards.getOrNull(columnIndex + columns)
                    Column(
                        modifier = Modifier.width(cardWidth),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        card(top, Modifier.fillMaxWidth())
                        if (bottom != null) {
                            card(bottom, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

/**
 * 平板首页横向卡片：左封面，右信息
 */
@Composable
internal fun TabletCoverCard(
    coverUrl: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedCoverKey: String? = null
) {
    Card(
        modifier = modifier,
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(imageLoader = com.hypermusic.miuix.data.cache.ImageCaches.get(androidx.compose.ui.platform.LocalContext.current, com.hypermusic.miuix.data.cache.ImageCaches.Kind.THUMBNAIL), model = coverUrl,
                contentDescription = title,
                modifier = Modifier
                    .size(64.dp)
                    .sharedCover(sharedCoverKey, 8.dp),
                contentScale = ContentScale.Crop,
                error = com.hypermusic.miuix.ui.components.rememberMusicImageFallbackPainter()
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * 封面卡片：上图下标题、解释（首页通用卡片样式）
 */
@Composable
internal fun CoverCard(
    coverUrl: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedCoverKey: String? = null,
    imageScale: Float = 1f
) {
    Column(modifier = modifier.width(156.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            pressFeedbackType = PressFeedbackType.Tilt,
            showIndication = true,
            onClick = onClick
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AsyncImage(
                imageLoader = com.hypermusic.miuix.data.cache.ImageCaches.get(androidx.compose.ui.platform.LocalContext.current, com.hypermusic.miuix.data.cache.ImageCaches.Kind.THUMBNAIL),
                model = coverUrl, contentDescription = title,
                modifier = Modifier.fillMaxSize(imageScale.coerceIn(.1f, 1f)).sharedCover(sharedCoverKey, 12.dp),
                contentScale = if (imageScale < 1f) ContentScale.Fit else ContentScale.Crop, error = com.hypermusic.miuix.ui.components.rememberMusicImageFallbackPainter()
            )
            }
        }
        Column(modifier = Modifier.fillMaxWidth().clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        ).padding(top = 8.dp)) {
            Text(text = title, style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface, maxLines = 2,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.5f), minLines = 1, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * 歌手卡片：圆形头像 + 名称
 */
@Composable
private fun ArtistCard(
    artist: ArtistInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.width(136.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Card(modifier = Modifier.size(96.dp).clip(CircleShape), pressFeedbackType = PressFeedbackType.Tilt,
            showIndication = true, onClick = onClick) {
            AsyncImage(imageLoader = com.hypermusic.miuix.data.cache.ImageCaches.get(androidx.compose.ui.platform.LocalContext.current, com.hypermusic.miuix.data.cache.ImageCaches.Kind.ARTIST),
                model = artist.picUrl, contentDescription = artist.name,
                modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop,
                error = com.hypermusic.miuix.ui.components.rememberMusicImageFallbackPainter())
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = artist.name, style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick))
    }
}

/**
 * 新碟卡片：方形封面 + 专辑名 + 歌手
 */
@Composable
private fun AlbumCard(
    album: AlbumInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CoverCard(coverUrl = album.picUrl, title = album.name, subtitle = album.artist,
        onClick = onClick, modifier = modifier)

}

/**
 * 播放模式：随机播放 / 每日推荐 / 私人FM / 心动模式
 */
@Composable
private fun PlayModeRow(
    dailySongs: List<Track>,
    userPlaylists: List<RecommendPlaylist>,
    isLoggedIn: Boolean,
    onRandomPlayClick: () -> Unit,
    onDailyRecommendClick: () -> Unit,
    onFmClick: () -> Unit,
    onIntelligenceModeClick: (String, String) -> Unit,
    randomBackgroundActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val likedPlaylistId = userPlaylists.firstOrNull { it.title.contains("喜欢") }?.id
        ?: userPlaylists.firstOrNull()?.id
        ?: ""
    val heartSeedId = dailySongs.firstOrNull()?.id ?: ""

    val dailyCover = dailySongs.firstOrNull()?.imgUrl
    // 每日推荐始终使用「浅色模式」的主题色（不受深色模式影响）
    val dailyColor = run {
        val lightMode = if (ThemeSettings.followMonet) {
            top.yukonga.miuix.kmp.theme.ColorSchemeMode.MonetLight
        } else {
            top.yukonga.miuix.kmp.theme.ColorSchemeMode.Light
        }
        val controller = remember(lightMode) { top.yukonga.miuix.kmp.theme.ThemeController(lightMode) }
        controller.currentColors().primary
    }
    val randomColor = Color(0xFFB88B64)
    val fmColor = Color(0xFF7D4F2A)
    val heartColor = Color(0xFF6B2D38)

    LazyRow(
        modifier = modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = recommendationRowPadding()
    ) {
        item {
            PlayModeCard(
                title = "每日推荐",
                subtitle = "每天为你精选",
                gradientColor = dailyColor,
                onClick = onDailyRecommendClick,
                backgroundCoverUrl = dailyCover,
                plainLoadingBackground = true
            ) {
                if (!dailyCover.isNullOrEmpty()) {
                    AsyncImage(imageLoader = com.hypermusic.miuix.data.cache.ImageCaches.get(androidx.compose.ui.platform.LocalContext.current, com.hypermusic.miuix.data.cache.ImageCaches.Kind.COVER), model = dailyCover,
                        contentDescription = "每日推荐",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.background))
                }
            }
        }
        item {
            PlayModeCard(
                title = "随机播放",
                subtitle = "试试手气",
                gradientColor = if (ThemeSettings.followMonet) MiuixTheme.colorScheme.primary else dailyColor,
                onClick = onRandomPlayClick,
                randomGradientBackground = true,
                randomBackgroundActive = randomBackgroundActive
            ) { }
        }
        item {
            PlayModeCard(
                title = "私人FM",
                subtitle = "为你不停推荐",
                gradientColor = fmColor,
                onClick = onFmClick,
                fanGradientBackground = true,
                randomBackgroundActive = randomBackgroundActive
            ) { }
        }
        item {
            PlayModeCard(
                title = "心动模式",
                subtitle = "根据喜好智能播放",
                gradientColor = heartColor,
                onClick = { onIntelligenceModeClick(heartSeedId, likedPlaylistId) },
                curveGradientBackground = true,
                randomBackgroundActive = randomBackgroundActive
            ) { }
        }
    }
}

@Composable
internal fun PlayModeCard(
    title: String,
    subtitle: String,
    gradientColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundCoverUrl: String? = null,
    blurCover: Boolean = false,
    randomGradientBackground: Boolean = false,
    fanGradientBackground: Boolean = false,
    curveGradientBackground: Boolean = false,
    randomBackgroundActive: Boolean = true,
    plainLoadingBackground: Boolean = false,
    cover: @Composable () -> Unit
) {
    var coverReady by remember(backgroundCoverUrl) { mutableStateOf(false) }
    val plainPlaceholder = plainLoadingBackground && !coverReady
    val onColor = if (plainPlaceholder) MiuixTheme.colorScheme.onBackground else Color.White
    Card(
        modifier = modifier.width(210.dp),
        pressFeedbackType = PressFeedbackType.Tilt,
        showIndication = true,
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxWidth().background(if (plainPlaceholder) MiuixTheme.colorScheme.background else Color.Transparent)) {
            // 每日推荐：用封面放大裁切、模糊、压暗作为整张卡片背景
            val useBlurredCover = plainLoadingBackground || blurCover || !backgroundCoverUrl.isNullOrEmpty()
            val useAnimatedBackground = randomGradientBackground || fanGradientBackground || curveGradientBackground
            if (useAnimatedBackground) {
                if (curveGradientBackground) {
                    com.hypermusic.miuix.ui.effects.CurveCardBackground(
                        modifier = Modifier.matchParentSize(), active = randomBackgroundActive
                    )
                } else if (fanGradientBackground) {
                    com.hypermusic.miuix.ui.effects.FanCardBackground(
                        modifier = Modifier.matchParentSize(), active = randomBackgroundActive
                    )
                } else {
                    com.hypermusic.miuix.ui.effects.FluidCardBackground(
                        modifier = Modifier.matchParentSize(), active = randomBackgroundActive
                    )
                }
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.68f to Color.Transparent,
                    0.84f to Color.Black.copy(alpha = 0.32f),
                    1f to Color.Black.copy(alpha = 0.48f)
                )))
            }
            if (useBlurredCover) {
                Box(Modifier.matchParentSize().blur(40.dp)) {
                    if (!backgroundCoverUrl.isNullOrEmpty()) {
                        AsyncImage(imageLoader = com.hypermusic.miuix.data.cache.ImageCaches.get(androidx.compose.ui.platform.LocalContext.current, com.hypermusic.miuix.data.cache.ImageCaches.Kind.COVER), model = backgroundCoverUrl, contentDescription = null,
                            onSuccess = { coverReady = true }, onError = { coverReady = false },
                            placeholder = androidx.compose.ui.graphics.painter.ColorPainter(MiuixTheme.colorScheme.background),
                            error = androidx.compose.ui.graphics.painter.ColorPainter(MiuixTheme.colorScheme.background),
                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else if (!plainPlaceholder) {
                        cover()
                    }
                }
                if (!plainPlaceholder) Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Black.copy(alpha = 0.5f)
                                )
                            )
                        )
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                ) {
                    if (!useBlurredCover && !useAnimatedBackground) {
                        cover()
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.8f to Color.Transparent,
                                        1f to gradientColor
                                    )
                                )
                        )
                    } else if (useBlurredCover) {
                        // 封面底部渐隐：0.8 处不透明 → 1.0 处完全透明，露出模糊背景
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = if (plainPlaceholder) 0f else 1f }
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.8f to Color.Black,
                                            1f to Color.Transparent
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        ) {
                            cover()
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (!useBlurredCover && !useAnimatedBackground) {
                                Modifier.background(gradientColor)
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = title,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                        color = onColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (subtitle.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MiuixTheme.textStyles.footnote2,
                            color = onColor.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GradientCover(brush: Brush, emoji: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = emoji,
            fontSize = 48.sp
        )
    }
}

internal fun formatRecommendPlayCount(count: Long): String {
    return when {
        count >= 100_000_000 -> "%.1f亿播放".format(count / 100_000_000.0)
        count >= 10_000 -> "%.1f万播放".format(count / 10_000.0)
        else -> "$count 播放"
    }
}
