package com.hypermusic.miuix.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hypermusic.miuix.ui.theme.ThemeSettings
import top.yukonga.miuix.kmp.basic.LocalSmallTopAppBarTitleAlpha
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.backdrop.layerBackdrop
import top.yukonga.miuix.kmp.glass.backdrop.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.material.LocalSoftGlassEnabled
import top.yukonga.miuix.kmp.material.LocalScaffoldBackgroundLayer
import top.yukonga.miuix.kmp.material.drawScaffoldBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalWideNavigationStartInset = compositionLocalOf { 0.dp }

@Composable
internal fun recommendationRowPadding() =
    PaddingValues(start = LocalWideNavigationStartInset.current + 12.dp, end = 12.dp)

@Composable
internal fun MainWideNavigation(
    labels: List<String>,
    icons: List<ImageVector>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    dividerBeforeIndex: Int? = null,
    expandedOnlyItemStart: Int? = null,
    floatingBottomMargin: Dp = 20.dp,
    content: @Composable () -> Unit,
) {
    if (!LocalSoftGlassEnabled.current) {
        val railState = rememberNavigationRailState(initialValue = NavigationRailValue.Expanded)
        Row(Modifier.fillMaxSize()) {
            NavigationRail(state = railState) {
                labels.forEachIndexed { index, label ->
                    if (index > 0 && index == dividerBeforeIndex) {
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    }
                    NavigationRailItem(
                        selected = selectedIndex == index,
                        onClick = { onSelect(index) },
                        icon = icons[index],
                        label = label,
                    )
                }
            }
            content()
        }
        return
    }

    val railState = rememberGlassNavigationRailState(initialExpanded = ThemeSettings.glassRailExpanded)
    LaunchedEffect(railState.expanded) { ThemeSettings.updateGlassRailExpanded(railState.expanded) }
    val items = remember(labels, icons) { labels.zip(icons) { label, icon -> GlassNavigationItem(icon, label) } }
    val visibleItems = if (!railState.expanded && expandedOnlyItemStart != null) items.take(expandedOnlyItemStart) else items
    val surface = MiuixTheme.colorScheme.surface
    val background = LocalScaffoldBackgroundLayer.current
    val backdrop = rememberLayerBackdrop {
        drawScaffoldBackground(surface, background)
        drawContent()
    }
    val safePadding = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    val safeStart = safePadding.calculateStartPadding(LocalLayoutDirection.current)
    val railBottomMargin = (floatingBottomMargin - safePadding.calculateBottomPadding()).coerceAtLeast(0.dp)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val railWidth = minOf(GlassNavigationRailDefaults.ExpandedWidth, maxWidth * 0.4f)
        val expandedInset = safeStart + railWidth + GlassNavigationRailDefaults.Margin * 2
        Box(Modifier.matchParentSize().layerBackdrop(backdrop)) {
            val titleAlpha = remember(railState) { { railState.progress.coerceIn(0f, 1f) } }
            CompositionLocalProvider(
                LocalWideNavigationStartInset provides (expandedInset * titleAlpha()),
                LocalSmallTopAppBarTitleAlpha provides titleAlpha,
                LocalForceToolbarSearch provides !railState.expanded,
                content = content,
            )
        }
        GlassNavigationRail(
            items = visibleItems,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            backdrop = backdrop,
            state = railState,
            expandedWidth = railWidth,
            expandContentDescription = "将导航栏移到左侧",
            collapseContentDescription = "将导航栏移到顶部",
            dividerBeforeIndex = dividerBeforeIndex,
            expandedBottomMargin = railBottomMargin,
        )
    }
}
