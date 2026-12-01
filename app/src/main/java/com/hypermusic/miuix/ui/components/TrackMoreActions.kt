package com.hypermusic.miuix.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hypermusic.miuix.data.model.Track
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipAnchorPosition
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalOpenTrackPlaylistPicker = staticCompositionLocalOf<((Track) -> Unit)?> { null }

/** Shared top actions for song detail sheets. */
@Composable
fun TrackMoreActions(
    liked: Boolean,
    onShare: () -> Unit,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onDownload: () -> Unit,
    track: Track?,
    openPlaylistPicker: ((Track) -> Unit)?,
    likeLabel: String = if (liked) "取消收藏" else "收藏",
    likeEnabled: Boolean = true,
    showTooltips: Boolean = false,
) {
    val labels = listOf("分享", likeLabel, "添加到", "评论", "下载歌曲")
    val gap = 8.dp
    val horizontalPadding = 10.dp
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val textStyle = MiuixTheme.textStyles.body2
    val minimumWidth = with(density) {
        val widestLabel = labels.maxOf { measurer.measure(it, style = textStyle, maxLines = 1).size.width }
        maxOf(24.dp.roundToPx(), widestLabel) + 2 * horizontalPadding.roundToPx()
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        val available = with(density) { constraints.maxWidth - gap.roundToPx() * (labels.size - 1) }
        val width = trackActionWidth(available, labels.size, minimumWidth)
        val scrolls = width * labels.size > available
        val actionWidth = with(density) { Modifier.width(width.toDp()) }
        @Composable
        fun Action(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
                   onClick: () -> Unit, enabled: Boolean = true, highlighted: Boolean = false,
                   modifier: Modifier = Modifier) {
            @Composable
            fun ActionButton(buttonModifier: Modifier) {
                Button(onClick = onClick, enabled = enabled, modifier = buttonModifier,
                    insideMargin = PaddingValues(horizontal = horizontalPadding, vertical = 12.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp),
                            tint = if (highlighted) Color.Red else MiuixTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f))
                        Spacer(Modifier.height(6.dp))
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f))
                    }
                }
            }
            if (showTooltips) {
                TooltipBox(label, modifier = modifier, positioning = TooltipAnchorPosition.Above) {
                    ActionButton(Modifier.fillMaxWidth())
                }
            } else {
                ActionButton(modifier)
            }
        }
        val rowModifier = if (scrolls) Modifier.horizontalScroll(rememberScrollState()) else Modifier.align(Alignment.TopCenter)
        Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(gap)) {
            Action(labels[0], MiuixIcons.Share, onShare, modifier = actionWidth)
            Action(labels[1], if (liked) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                onLike, enabled = likeEnabled, highlighted = liked, modifier = actionWidth)
            Action(labels[2], MiuixIcons.Add, enabled = track != null && openPlaylistPicker != null, modifier = actionWidth, onClick = {
                if (track != null) openPlaylistPicker?.invoke(track)
            })
            Action(labels[3], Icons.AutoMirrored.Filled.Comment, onComment, modifier = actionWidth)
            Action(labels[4], MiuixIcons.Download, onDownload, modifier = actionWidth)
        }
    }
}

internal fun trackActionWidth(available: Int, count: Int, minimumWidth: Int): Int =
    maxOf(available / count, minimumWidth)
