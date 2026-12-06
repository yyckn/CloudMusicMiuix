package com.hypermusic.miuix.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Search

internal val LocalForceToolbarSearch = compositionLocalOf { false }

@Composable
fun SearchPlatformActions(onSearch: () -> Unit, showSearch: Boolean = true) {
    if (showSearch || LocalForceToolbarSearch.current) IconButton(onClick = onSearch) {
        Icon(imageVector = MiuixIcons.Basic.Search, contentDescription = "搜索")
    }
    PlatformSwitch()
}
