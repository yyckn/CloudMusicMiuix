package com.hypermusic.miuix.ui.pages

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hypermusic.miuix.ui.components.BlurredBar
import com.hypermusic.miuix.ui.components.LocalWideNavigationStartInset
import com.hypermusic.miuix.ui.components.SearchPlatformActions
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal enum class CollectionCategory(val title: String) {
    All("全部"), Personal("收藏"), Playlists("歌单"), Albums("专辑");

    fun includes(section: CollectionCategory): Boolean = this == All || this == section
}

@Composable
internal fun CollectionTopBar(
    category: CollectionCategory,
    onCategorySelected: (CollectionCategory) -> Unit,
    scrollBehavior: ScrollBehavior,
    backdrop: LayerBackdrop?,
    onSearch: () -> Unit,
    showSearch: Boolean,
) {
    BlurredBar(backdrop = backdrop) {
        TopAppBar(
            title = "收藏",
            color = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
            scrollBehavior = scrollBehavior,
            defaultWindowInsetsPadding = false,
            contentStartPadding = LocalWideNavigationStartInset.current,
            actions = { SearchPlatformActions(onSearch, showSearch) },
            bottomContent = {
                TabRow(
                    tabs = CollectionCategory.entries.map { it.title },
                    selectedTabIndex = category.ordinal,
                    onTabSelected = { onCategorySelected(CollectionCategory.entries[it]) },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            },
        )
    }
}

@Composable
internal fun rememberCollectionListState(
    category: CollectionCategory,
    allState: LazyListState = rememberLazyListState(),
): LazyListState {
    val personalState = rememberLazyListState()
    val playlistsState = rememberLazyListState()
    val albumsState = rememberLazyListState()
    return when (category) {
        CollectionCategory.All -> allState
        CollectionCategory.Personal -> personalState
        CollectionCategory.Playlists -> playlistsState
        CollectionCategory.Albums -> albumsState
    }
}

@Composable
internal fun CollectionMessage(message: String) {
    Text(
        text = message,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}
