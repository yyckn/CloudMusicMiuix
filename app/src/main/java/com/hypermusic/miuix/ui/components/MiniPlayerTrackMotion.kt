package com.hypermusic.miuix.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.hypermusic.miuix.data.model.Track
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalMiniPlayerAdjacentTrack = staticCompositionLocalOf<(Int) -> Track?> { { null } }

internal data class MiniPlayerTitleSwipe(val from: Track, val to: Track?, val step: Int)

internal fun Track?.miniPlayerTrackKey(): List<String?>? = this?.let { listOf(source, id, localDownloadId) }

@Composable
internal fun MiniPlayerTitles(track: Track?, swipe: MiniPlayerTitleSwipe?, offset: () -> Float,
    onWidthChanged: (Int) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.clipToBounds().onSizeChanged { onWidthChanged(it.width) }) {
        MiniPlayerTitle(swipe?.from ?: track, Modifier.graphicsLayer { translationX = if (swipe == null) 0f else offset() })
        if (swipe?.to != null) {
            MiniPlayerTitle(swipe.to, Modifier.graphicsLayer { translationX = swipe.step * size.width + offset() })
        }
    }
}

@Composable
private fun MiniPlayerTitle(track: Track?, modifier: Modifier) {
    Column(modifier.fillMaxWidth()) {
        Text(track?.title ?: "HyperMusic", style = MiuixTheme.textStyles.main, color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (track != null) {
            Text(track.artist, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun MiniPlayerFlippingCover(track: Track?, step: Int, content: @Composable (Track?, Modifier) -> Unit) {
    var displayed by remember { mutableStateOf(track) }
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(track) {
        when {
            displayed == null || track == null || displayed.miniPlayerTrackKey() == track.miniPlayerTrackKey() -> {
                displayed = track
                if (rotation.value != 0f) rotation.animateTo(0f, tween(120))
            }
            else -> {
                val edge = if (step < 0) 90f else -90f
                rotation.animateTo(edge, tween(140, easing = LinearEasing))
                displayed = track
                rotation.snapTo(-edge)
                rotation.animateTo(0f, tween(140, easing = LinearEasing))
            }
        }
    }
    content(displayed, Modifier.graphicsLayer {
        cameraDistance = 10f * density
        rotationY = rotation.value
    })
}
