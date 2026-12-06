package com.hypermusic.miuix.ui.pages

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import com.hypermusic.miuix.data.cache.ImageCaches
import com.hypermusic.miuix.ui.components.AsyncImage
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.hypermusic.miuix.R
import com.hypermusic.miuix.ui.components.SettingsItemIcon
import com.hypermusic.miuix.data.audio.separation.VocalSeparationEngine
import com.hypermusic.miuix.data.audio.separation.VocalSeparationMix
import com.hypermusic.miuix.data.audio.separation.VocalSeparationModel
import com.hypermusic.miuix.data.audio.separation.VocalSeparationStatus
import com.hypermusic.miuix.data.model.Track
import com.hypermusic.miuix.ui.components.PlayerCoverDragState
import com.hypermusic.miuix.ui.components.PlayerDragArtwork
import com.hypermusic.miuix.ui.components.sharedPlayerCover
import com.hypermusic.miuix.ui.theme.rememberPlayerDark
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipAnchorPosition
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.basic.TooltipState
import top.yukonga.miuix.kmp.basic.rememberTooltipState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Merge
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.NotesFill
import top.yukonga.miuix.kmp.icon.extended.Pause
import top.yukonga.miuix.kmp.icon.extended.Play
import top.yukonga.miuix.kmp.icon.extended.Playlist
import top.yukonga.miuix.kmp.icon.extended.Replace
import top.yukonga.miuix.kmp.icon.extended.ScreenMirroring
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PlayerVocalSeparationControl(trackKey: String, audioReady: Boolean, onOpenSettings: () -> Unit) {
    val ui by VocalSeparationEngine.uiState.collectAsState()
    if (!ui.enabled) return

    val isCurrentSong = ui.trackKey == trackKey
    val status = when (val currentStatus = ui.status) {
        VocalSeparationStatus.MissingModel, VocalSeparationStatus.MissingRuntime -> currentStatus
        else -> if (isCurrentSong) currentStatus else VocalSeparationStatus.Idle
    }
    when (status) {
        VocalSeparationStatus.MissingModel, VocalSeparationStatus.MissingRuntime -> {
            ArrowPreference(
                title = "人声分离",
                summary = if (status == VocalSeparationStatus.MissingRuntime) "还未下载 ONNX Runtime 推理引擎，点此去下载"
                    else "还未下载人声分离模型，点此去下载",
                startAction = { SettingsItemIcon(R.drawable.ic_miuix_recording) },
                onClick = onOpenSettings,
            )
            return
        }
        VocalSeparationStatus.Idle, is VocalSeparationStatus.Failed -> {
            val canStart = isCurrentSong && audioReady && ui.sourceAvailable
            val summary = when {
                !canStart -> "正在等待音频"
                status is VocalSeparationStatus.Failed -> "${status.message}，点此重试"
                else -> "点此分离当前歌曲"
            }
            ArrowPreference(
                title = "人声分离",
                summary = summary,
                startAction = { SettingsItemIcon(R.drawable.ic_miuix_recording) },
                enabled = canStart,
                onClick = VocalSeparationEngine::startSeparation,
            )
            return
        }
        is VocalSeparationStatus.Preparing, is VocalSeparationStatus.Ready -> Unit
    }

    val textStyle = MiuixTheme.textStyles.footnote1
    val textColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
    BasicComponent(
        title = "人声分离",
        startAction = { SettingsItemIcon(R.drawable.ic_miuix_recording) },
        bottomAction = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                when (status) {
                    is VocalSeparationStatus.Preparing -> {
                        val progress = status.progress.coerceIn(0f, 1f)
                        LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(status.stage, style = textStyle, color = textColor)
                            Text("${(progress * 100).roundToInt()}%", style = textStyle, color = textColor)
                        }
                    }
                    is VocalSeparationStatus.Ready -> {
                        val model = VocalSeparationModel.byId(status.entry.modelId).shortLabel
                        val method = when (status.entry.backend) {
                            "GPU · WebGPU" -> "已使用GPU加速"
                            "NPU · QNN" -> "使用 QNN NPU 与 CPU 混合推理"
                            "NNAPI" -> "使用NNAPI推理"
                            "CPU" -> "使用CPU计算"
                            else -> "读取分离缓存"
                        }
                        val mix = ui.mix
                        val accompaniment = (mix.instrumentalGain * 100).roundToInt()
                        val vocals = (mix.vocalGain * 100).roundToInt()
                        Text(
                            "使用${model}模型分离，$method，当前人声${vocals}%、伴奏${accompaniment}%",
                            style = textStyle,
                            color = textColor,
                        )
                        Slider(
                            value = mix.position.toFloat(),
                            onValueChange = { VocalSeparationEngine.setMix(trackKey, VocalSeparationMix(it.roundToInt())) },
                            valueRange = 0f..VocalSeparationMix.MAX_POSITION.toFloat(),
                            steps = VocalSeparationMix.MAX_POSITION - 1,
                            showKeyPoints = true,
                            keyPoints = listOf(0f, 5f, 10f, 15f, 20f),
                            hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Box(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                            Text("仅伴奏", Modifier.align(Alignment.CenterStart), style = textStyle, color = textColor)
                            Text("原曲", Modifier.align(Alignment.Center), style = textStyle, color = textColor)
                            Text("仅人声", Modifier.align(Alignment.CenterEnd), style = textStyle, color = textColor)
                        }
                    }
                }
            }
        },
    )
}

internal fun formatSpeedValue(speed: Float): String {
    val hundredths = (speed * 100f).roundToInt()
    return if (hundredths % 10 == 0) {
        String.format(java.util.Locale.US, "%.1f", speed)
    } else {
        String.format(java.util.Locale.US, "%.2f", speed)
    }
}

/** Local playback has no online account actions; car controls keep their existing arrangement. */
@Composable
internal fun LocalPlayerActions(
    color: Color,
    locked: Boolean,
    playMode: Int,
    onClose: () -> Unit,
    onPlayMode: () -> Unit,
    onPlaylist: () -> Unit,
    onEffects: () -> Unit,
    onMore: () -> Unit,
    onLyrics: (() -> Unit)?,
    lyricsSelected: Boolean
) {
    val tint = color.copy(alpha = 0.6f)
    PlayerCloseButton(tint, onClick = onClose)
    Spacer(Modifier.width(16.dp))
    if (onLyrics != null) {
        PlayerLyricsButton(lyricsSelected, color, onClick = onLyrics)
        Spacer(Modifier.width(16.dp))
    }
    PlayerPlayModeButton(playMode, color, locked, onClick = onPlayMode)
    Spacer(Modifier.width(16.dp))
    PlayerPlaylistButton(color, locked, onClick = onPlaylist)
    Spacer(Modifier.width(16.dp))
    if (onLyrics == null) {
        PlayerControlTooltip("音效") {
            IconButton(onClick = onEffects, modifier = Modifier.size(48.dp)) {
                Icon(painterResource(R.drawable.ic_md3_equalizer), "音效", tint = tint, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(16.dp))
    }
    PlayerMoreButton(color, onClick = onMore)
}

@Composable
internal fun PlayerControlTooltip(
    label: String,
    state: TooltipState = rememberTooltipState(),
    position: TooltipAnchorPosition = TooltipAnchorPosition.Above,
    content: @Composable () -> Unit
) {
    TooltipBox(label, state = state, positioning = position, content = content)
}

@Composable
private fun PlayerTooltipButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tooltipState: TooltipState = rememberTooltipState(),
    buttonSize: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    tooltipPosition: TooltipAnchorPosition = TooltipAnchorPosition.Above,
    onClick: () -> Unit
) {
    PlayerControlTooltip(label, state = tooltipState, position = tooltipPosition) {
        val sizedModifier = if (buttonSize.isSpecified) modifier.size(buttonSize) else modifier
        IconButton(onClick = onClick, modifier = sizedModifier.alpha(if (enabled) 1f else 0.35f), enabled = enabled) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
internal fun PlayerSkipButton(playerText: Color, locked: Boolean, forward: Boolean, onClick: () -> Unit) {
    PlayerTooltipButton(
        label = if (forward) "下一首" else "上一首",
        icon = if (forward) MiuixIcons.ChevronForward else MiuixIcons.ChevronBackward,
        tint = playerText,
        enabled = !locked,
        buttonSize = 56.dp,
        iconSize = 32.dp,
        onClick = onClick
    )
}

@Composable
internal fun PlayerPlaybackButton(isPlaying: Boolean, playerText: Color, onClick: () -> Unit) {
    PlayerTooltipButton(
        label = if (isPlaying) "暂停" else "播放",
        icon = if (isPlaying) MiuixIcons.Pause else MiuixIcons.Play,
        tint = playerText,
        buttonSize = 56.dp,
        iconSize = 40.dp,
        onClick = onClick
    )
}

@Composable
internal fun PlayerCloseButton(tint: Color, buttonSize: Dp = 48.dp, onClick: () -> Unit) {
    PlayerTooltipButton("关闭", MiuixIcons.Close, tint, buttonSize = buttonSize, onClick = onClick)
}

@Composable
internal fun PlayerOutputButton(playerText: Color, onClick: () -> Unit) {
    PlayerTooltipButton(
        "音频投放", MiuixIcons.ScreenMirroring, playerText,
        buttonSize = Dp.Unspecified, tooltipPosition = TooltipAnchorPosition.Below, onClick = onClick
    )
}

@Composable
internal fun PlayerPlayModeButton(playMode: Int, playerText: Color, locked: Boolean, onClick: () -> Unit) {
    val (icon, label) = when (playMode) {
        1 -> MiuixIcons.Merge to "随机播放"
        2 -> MiuixIcons.Replace to "单曲循环"
        else -> MiuixIcons.Sort to "顺序播放"
    }
    var showAfterSwitch by remember { mutableStateOf(false) }
    val tooltip = key(playMode) { rememberTooltipState() }
    LaunchedEffect(tooltip) {
        if (showAfterSwitch) {
            showAfterSwitch = false
            withTimeoutOrNull(1500L) { tooltip.show(MutatePriority.UserInput) }
        }
    }
    PlayerTooltipButton(label, icon, playerText.copy(alpha = 0.6f), enabled = !locked, tooltipState = tooltip) {
        showAfterSwitch = true
        onClick()
    }
}

@Composable
internal fun PlayerLyricsButton(showingLyrics: Boolean, playerText: Color, onClick: () -> Unit) {
    PlayerTooltipButton(
        label = if (showingLyrics) "隐藏歌词" else "显示歌词",
        icon = if (showingLyrics) MiuixIcons.NotesFill else MiuixIcons.Notes,
        tint = if (showingLyrics) playerText else playerText.copy(alpha = 0.6f),
        onClick = onClick
    )
}

@Composable
internal fun PlayerPlaylistButton(playerText: Color, locked: Boolean, onClick: () -> Unit) {
    PlayerTooltipButton("播放列表", MiuixIcons.Playlist, playerText.copy(alpha = 0.6f), enabled = !locked, onClick = onClick)
}

@Composable
internal fun PlayerMoreButton(playerText: Color, onClick: () -> Unit) {
    PlayerTooltipButton("更多", MiuixIcons.More, playerText.copy(alpha = 0.6f), onClick = onClick)
}

@Composable
internal fun PlayerArtistAlbumText(track: Track?, color: Color, fontSize: TextUnit,
    onArtistClick: (Int) -> Unit, onAlbumClick: () -> Unit, modifier: Modifier = Modifier, centered: Boolean = false,
    maxLines: Int = 1) {
    val text = buildPlayerArtistAlbumText(track)
    ClickableText(text = text, modifier = modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        style = TextStyle(fontSize = fontSize, color = color.copy(alpha = 0.7f),
            textAlign = if (centered) TextAlign.Center else TextAlign.Start),
        onClick = { offset ->
            when {
                text.getStringAnnotations("artist", offset, offset).isNotEmpty() ->
                    onArtistClick(text.getStringAnnotations("artist", offset, offset).first().item.toIntOrNull() ?: 0)
                text.getStringAnnotations("album", offset, offset).isNotEmpty() -> onAlbumClick()
            }
        })
}

internal fun isPlayerArtistGroup(track: Track): Boolean =
    track.artistNames.size >= 4 || track.artist.trim() == "群星"

internal fun buildPlayerArtistAlbumText(track: Track?): androidx.compose.ui.text.AnnotatedString {
    val artist = track?.artist ?: "未知歌手"
    val album = track?.album ?: "未知专辑"
    return buildAnnotatedString {
        var cursor = 0
        val names = track?.artistNames.orEmpty()
        val isGroup = track?.let(::isPlayerArtistGroup) ?: false
        if (!isGroup && names.isNotEmpty()) {
            names.forEachIndexed { index, name ->
                if (name.isNotBlank()) {
                    val start = artist.indexOf(name, cursor)
                    if (start >= 0) {
                        append(artist.substring(cursor, start))
                        pushStringAnnotation("artist", index.toString()); append(name); pop()
                        cursor = start + name.length
                    }
                }
            }
        }
        if (cursor < artist.length) {
            pushStringAnnotation("artist", "0"); append(artist.substring(cursor)); pop()
        }
        append(" - ")
        pushStringAnnotation("album", "album"); append(album); pop()
    }
}

@Composable
internal fun PlayerProgressSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    enabled: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val progress = value.coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }
    val lineWidth by animateDpAsState(if (isDragging) 10.dp else 6.dp, label = "playerProgressWidth")
    BoxWithConstraints(modifier = modifier.height(24.dp).pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (kotlin.math.abs(change.position.x - down.position.x) > viewConfiguration.touchSlop) {
                        isDragging = true
                    }
                } while (change.pressed)
            } finally {
                isDragging = false
            }
        }
    }, contentAlignment = Alignment.CenterStart) {
        // 保留 Miuix 滑块的拖动、点击、触觉反馈和无障碍语义，视觉由细轨道单独绘制。
        Slider(
            value = progress,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            enabled = enabled,
            modifier = Modifier.requiredWidth(maxWidth + 18.dp).height(28.dp).alpha(0f)
        )
        ComposeCanvas(Modifier.matchParentSize()) {
            val strokeWidth = lineWidth.toPx()
            val radius = 5.dp.toPx()
            val left = radius
            val right = (size.width - radius).coerceAtLeast(left)
            val thumbX = if (rtl) right - (right - left) * progress else left + (right - left) * progress
            val y = size.height / 2f
            drawLine(color.copy(alpha = 0.3f), Offset(left, y), Offset(right, y), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(if (rtl) right else left, y), Offset(thumbX, y), strokeWidth, StrokeCap.Round)
            drawCircle(color, radius = radius, center = Offset(thumbX, y))
        }
    }
}

internal fun formatPlayerDuration(durationMs: Long): String {
    if (durationMs <= 0) return "0:00"
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

internal fun getQualityText(
    bitrate: Int,
    actualQuality: String,
    isFMMode: Boolean = false,
    isIntelligenceMode: Boolean = false,
    showQuality: Boolean = true,
    fmModeLabel: String = "私人FM"
): String {
    val quality = actualQuality.ifBlank {
        if (bitrate > 0) com.hypermusic.miuix.data.model.AudioQuality.neteaseActual(bitrate, "") else "未知音质"
    }
    val prefix = when {
        isFMMode -> fmModeLabel
        isIntelligenceMode -> "心动模式"
        else -> ""
    }
    // 关闭「显示当前歌曲音质」时只保留私人FM/心动模式文字
    if (!showQuality) return prefix
    return if (prefix.isEmpty()) quality else "$prefix · $quality"
}

/** Render a shared cover bitmap without downloading it again for each layout. */
@Composable
internal fun CoverImage(
    bitmap: ImageBitmap?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Image(
            painter = com.hypermusic.miuix.ui.components.rememberMusicImageFallbackPainter(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

@Composable
internal fun PlayerCoverArtwork(
    bitmap: ImageBitmap?,
    thumbnailUrl: String?,
    title: String?,
    modifier: Modifier,
    rotation: Float,
    sharedCoverKey: String?,
    corner: CornerSize,
) {
    val artwork = PlayerDragArtwork(bitmap, thumbnailUrl, title, rotation)
    CoverArtworkImage(artwork, modifier.sharedPlayerCover(sharedCoverKey, corner, artwork = artwork)) { rotation }
}

@Composable
internal fun PlayerCoverDragOverlay(state: PlayerCoverDragState) {
    val view = androidx.compose.ui.platform.LocalView.current
    Box(Modifier.fillMaxSize().onGloballyPositioned { state.updateViewport(it, view.rootWindowInsets) }) {
        val session = state.session ?: return@Box
        val angle = (session.artwork.rotation + 180f) % 360f - 180f
        CoverArtworkImage(
            artwork = session.artwork.copy(title = null),
            modifier = Modifier.layout { measurable, constraints ->
                val bounds = lerp(session.from, session.to, state.progress)
                val placeable = measurable.measure(
                    Constraints.fixed(bounds.width.roundToInt(), bounds.height.roundToInt())
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place(bounds.left.roundToInt(), bounds.top.roundToInt())
                }
            }.graphicsLayer {
                val bounds = lerp(session.from, session.to, state.progress)
                shape = RoundedCornerShape(session.corners.radiusAt(bounds, this).toDp())
                clip = true
            },
        ) { angle * if (session.opening) state.progress else 1f - state.progress }
    }
}

@Composable
private fun CoverArtworkImage(
    artwork: PlayerDragArtwork,
    modifier: Modifier,
    rotation: () -> Float,
) {
    Box(modifier) {
        val artworkModifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = rotation() }
        if (artwork.bitmap != null || artwork.thumbnailUrl.isNullOrBlank()) {
            CoverImage(artwork.bitmap, artwork.title, artworkModifier)
        } else {
            AsyncImage(
                model = artwork.thumbnailUrl,
                contentDescription = artwork.title,
                modifier = artworkModifier,
                imageLoader = ImageCaches.get(LocalContext.current, ImageCaches.Kind.THUMBNAIL),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
internal fun FmLikeButton(
    isLiked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerDark = rememberPlayerDark()
    val playerText = if (playerDark) Color.White else Color.Black
    PlayerFavoriteButton(isLiked, playerText, modifier, onClick)
}

@Composable
internal fun PlayerFavoriteButton(
    isLiked: Boolean,
    playerText: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    PlayerTooltipButton(
        label = if (isLiked) "取消喜欢" else "喜欢",
        icon = if (isLiked) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
        tint = if (isLiked) Color.Red else playerText.copy(alpha = 0.6f),
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
internal fun PlayerShareButton(
    playerText: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    PlayerTooltipButton("分享", MiuixIcons.Share, playerText.copy(alpha = 0.6f), modifier, onClick = onClick)
}

@Composable
internal fun PlayerCommentButton(
    playerText: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    PlayerTooltipButton("评论", Icons.AutoMirrored.Filled.Comment, playerText.copy(alpha = 0.6f), modifier, onClick = onClick)
}
