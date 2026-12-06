package com.hypermusic.miuix.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hypermusic.miuix.data.model.Track
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalOpenTrackPlaylistPicker = staticCompositionLocalOf<((Track) -> Unit)?> { null }

private data class TrackMoreAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val highlighted: Boolean = false,
    val listLabel: String = label,
)

/** Shared top actions for song detail sheets. */
@Composable
fun TrackMoreActions(
    liked: Boolean,
    onShare: () -> Unit,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onDownload: (() -> Unit)?,
    track: Track?,
    openPlaylistPicker: ((Track) -> Unit)?,
    likeLabel: String = if (liked) "取消收藏" else "收藏",
    likeEnabled: Boolean = true,
) {
    val actions = buildList {
        add(TrackMoreAction("分享链接", MiuixIcons.Share, onShare))
        add(TrackMoreAction(likeLabel, if (liked) MiuixIcons.FavoritesFill else MiuixIcons.Favorites, onLike,
            enabled = likeEnabled, highlighted = liked))
        add(TrackMoreAction("添加到", MiuixIcons.Add, { if (track != null) openPlaylistPicker?.invoke(track) },
            enabled = track != null && openPlaylistPicker != null, listLabel = "添加到歌单"))
        add(TrackMoreAction("评论", Icons.AutoMirrored.Filled.Comment, onComment))
        if (onDownload != null) add(TrackMoreAction("下载歌曲", MiuixIcons.Download, onDownload))
    }
    val gap = 8.dp
    val horizontalPadding = 10.dp
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val textStyle = MiuixTheme.textStyles.body2
    val minimumWidth = with(density) {
        val widestLabel = actions.maxOf { measurer.measure(it.label, style = textStyle, maxLines = 1).size.width }
        maxOf(24.dp.roundToPx(), widestLabel) + 2 * horizontalPadding.roundToPx()
    }
    Column {
        SmallTitle("歌曲")
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
            val available = with(density) { constraints.maxWidth - gap.roundToPx() * (actions.size - 1) }
            val width = trackActionWidth(available, actions.size, minimumWidth)
            if (width != null) {
                val actionWidth = with(density) { Modifier.width(width.toDp()) }
                Row(Modifier.align(Alignment.TopCenter), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    actions.forEach { action ->
                        Button(onClick = action.onClick, enabled = action.enabled, modifier = actionWidth,
                            insideMargin = PaddingValues(horizontal = horizontalPadding, vertical = 12.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                TrackMoreActionIcon(action)
                                Spacer(Modifier.height(6.dp))
                                Text(action.label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = textStyle,
                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = if (action.enabled) 1f else 0.4f))
                            }
                        }
                    }
                }
            } else {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)) {
                    actions.forEach { action ->
                        BasicComponent(title = action.listLabel, enabled = action.enabled, modifier = Modifier.fillMaxWidth(),
                            startAction = { TrackMoreActionIcon(action) },
                            onClick = action.onClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackMoreActionIcon(action: TrackMoreAction) {
    Icon(action.icon, contentDescription = null, modifier = Modifier.size(24.dp),
        tint = if (action.highlighted) Color.Red else MiuixTheme.colorScheme.onSurface.copy(alpha = if (action.enabled) 1f else 0.4f))
}

internal fun trackActionWidth(available: Int, count: Int, minimumWidth: Int): Int? =
    (available / count).takeIf { it >= minimumWidth }
