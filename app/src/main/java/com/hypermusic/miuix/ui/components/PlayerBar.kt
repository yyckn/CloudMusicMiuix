package com.hypermusic.miuix.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.hypermusic.miuix.data.cache.ImageCaches
import com.hypermusic.miuix.viewmodel.PlayerState
import com.hypermusic.miuix.ui.effects.liquid.lens
import com.hypermusic.miuix.ui.effects.liquid.vibrancy
import com.hypermusic.miuix.ui.theme.LocalEnableBlur
import com.hypermusic.miuix.ui.theme.isInDarkTheme
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Playlist
import top.yukonga.miuix.kmp.icon.extended.Pause
import top.yukonga.miuix.kmp.icon.extended.Play
import kotlin.math.abs
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

@Composable
fun PlayerBar(
    playerState: PlayerState,
    onTogglePlayPause: () -> Unit,
    onPlayerBarClick: () -> Unit = {},
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
    onSwipeLeft: () -> Unit = {},
    onSwipeRight: () -> Unit = {},
    onPlaylistClick: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    hasBottomBar: Boolean = true,
    isFloatingStyle: Boolean = false,
    hidePlaylistButton: Boolean = false,
    blurBackdrop: LayerBackdrop? = null,
    liquidBackdrop: Backdrop? = null,
    liquidAlpha: Float = 0.6f,
    floatingProgress: Float = if (isFloatingStyle) 1f else 0f,
    floatingBottomMargin: Dp = 12.dp,
    compact: Boolean = false,
    enableSwipeUp: Boolean = true,
    allowInteractiveSwipeUp: Boolean = true,
    modifier: Modifier = Modifier
) {
    val track = playerState.currentTrack
    val compactContent = compact && track != null
    val currentSwipeLeft by rememberUpdatedState(onSwipeLeft)
    val currentSwipeRight by rememberUpdatedState(onSwipeRight)
    val currentSwipeUp by rememberUpdatedState(onSwipeUp)
    val currentSwipeDown by rememberUpdatedState(onSwipeDown)
    val verticalSwipeEnabled by rememberUpdatedState(enableSwipeUp)
    val interactiveSwipeEnabled by rememberUpdatedState(allowInteractiveSwipeUp)
    val gestureScope = rememberCoroutineScope()
    var gestureCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val navBarBottomPadding = if (!hasBottomBar) {
        WindowInsets.navigationBars.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }

    val floatingFraction = floatingProgress.coerceIn(0f, 1f)
    var barHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    // 未测量前按悬浮样式的最终高度估算，避免首帧圆角为 0
    val measuredHeight = if (barHeightPx > 0) with(density) { barHeightPx.toDp() } else 66.dp
    val surfaceShape = RoundedCornerShape((measuredHeight / 2) * floatingFraction)
    val coverSize = lerp(48.dp, 44.dp, floatingFraction)
    val coverCorner = lerp(8.dp, 10.dp, floatingFraction)
    val coverVisible = LocalMiniPlayerCoverVisible.current
    val coverDrag = LocalPlayerCoverDrag.current
    val liquidContainerColor = MiuixTheme.colorScheme.surfaceContainer.copy(liquidAlpha)
    // With Gaussian blur disabled, both the bar and its navigation-inset filler are opaque.
    val translucentBarColor = MiuixTheme.colorScheme.surfaceVariant.copy(
        alpha = if (LocalEnableBlur.current) 0.72f else 1f
    )
    val liquidModifier = if (liquidBackdrop != null) {
        val liquidHighlight = rememberFloatingGlassHighlight()
        Modifier.drawBackdrop(
            backdrop = liquidBackdrop,
            shape = { surfaceShape },
            effects = {
                padding = maxOf(padding, 40.dp.toPx())
                vibrancy()
                blur(4.dp.toPx(), 4.dp.toPx())
                lens(
                    refractionHeight = 24.dp.toPx(),
                    refractionAmount = 24.dp.toPx(),
                )
            },
            highlight = { liquidHighlight.value.copy(alpha = 0.75f) },
            onDrawSurface = { drawRect(liquidContainerColor) },
        )
    } else {
        Modifier
    }
    val blurModifier = if (blurBackdrop != null) {
        Modifier.continuousBottomBlur(
            backdrop = blurBackdrop,
            shape = surfaceShape,
            tint = translucentBarColor,
        )
    } else {
        Modifier
    }
    val liquidShadowModifier = if (liquidBackdrop != null) {
        Modifier.dropShadow(
            shape = surfaceShape,
            shadow = Shadow(
                radius = 10.dp,
                color = Color.Black,
                alpha = if (isInDarkTheme()) 0.2f else 0.1f,
            ),
        )
    } else {
        Modifier
    }
    val backgroundModifier = if (liquidBackdrop != null) {
        liquidShadowModifier.then(liquidModifier)
    } else {
        blurModifier
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        with(sharedTransitionScope) {
            Surface(
                onClick = { onPlayerBarClick() },
                enabled = track != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 12.dp * floatingFraction,
                        end = 12.dp * floatingFraction,
                        bottom = floatingBottomMargin * floatingFraction
                    )
                    .onSizeChanged { barHeightPx = it.height }
                    .sharedElement(
                        sharedContentState = rememberSharedContentState(key = "player_bar"),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                    .then(
                        if (track != null) {
                            Modifier.onPlaced { gestureCoordinates = it }.pointerInput(coverDrag) {
                                var totalX = 0f
                                var totalY = 0f
                                var triggered = false
                                var opening = false
                                var lastMovement = 0L
                                var fingerStartY = 0f
                                var fingerTravel = 0f
                                var openingDrag = PlayerOpeningDrag(0f)
                                val velocity = VelocityTracker()
                                val threshold = 30.dp.toPx()
                                val flingThreshold = 800.dp.toPx()
                                fun settleOpening(expand: Boolean) {
                                    if (!opening) return
                                    opening = false
                                    gestureScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        coverDrag?.settleOpening(expand) { currentSwipeUp() }
                                    }
                                }
                                detectDragGestures(
                                    orientationLock = null,
                                    onDragStart = { down, _, _ ->
                                        totalX = 0f
                                        totalY = 0f
                                        triggered = false
                                        opening = false
                                        lastMovement = 0L
                                        fingerStartY = down.position.y
                                        fingerTravel = 0f
                                        openingDrag = PlayerOpeningDrag(coverDrag?.distanceFromBottom(gestureCoordinates, down.position) ?: 0f)
                                        velocity.resetTracking()
                                    },
                                    onDrag = { change, dragAmount ->
                                        totalX += dragAmount.x
                                        totalY += dragAmount.y
                                        fingerTravel = fingerStartY - change.position.y
                                        velocity.addPosition(change.uptimeMillis, change.position)
                                        lastMovement = change.uptimeMillis
                                        change.consume()
                                        if (opening && coverDrag != null) {
                                            coverDrag.update(openingDrag.sheetTravel(fingerTravel), coverDrag.viewportHeight)
                                            return@detectDragGestures
                                        }
                                        if (!triggered) {
                                            if (abs(totalX) > abs(totalY)) {
                                                if (totalX < -threshold) {
                                                    triggered = true
                                                    currentSwipeLeft()
                                                } else if (totalX > threshold) {
                                                    triggered = true
                                                    currentSwipeRight()
                                                }
                                            } else if (verticalSwipeEnabled) {
                                                if (totalY < 0f && interactiveSwipeEnabled && coverDrag != null) {
                                                    opening = coverDrag.beginOpening()
                                                    if (opening) {
                                                        triggered = true
                                                        coverDrag.update(openingDrag.sheetTravel(fingerTravel), coverDrag.viewportHeight)
                                                    }
                                                } else if (totalY < -threshold) {
                                                    triggered = true
                                                    currentSwipeUp()
                                                } else if (totalY > threshold) {
                                                    triggered = true
                                                    currentSwipeDown()
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (opening && coverDrag != null) {
                                            val upwardVelocity = if (SystemClock.uptimeMillis() - lastMovement < 100L) {
                                                -velocity.calculateVelocity().y
                                            } else 0f
                                            val fingerProgress = fingerTravel / coverDrag.viewportHeight.coerceAtLeast(1)
                                            settleOpening(shouldExpandPlayer(fingerProgress, upwardVelocity, flingThreshold))
                                        }
                                    },
                                    onDragCancel = { settleOpening(expand = false) }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .then(backgroundModifier),
                shape = surfaceShape,
                color = if (liquidBackdrop != null || blurBackdrop != null) {
                    Color.Transparent
                } else {
                    translucentBarColor
                }
            ) {
                Column {
                    if (!compactContent && track != null) {
                        val progress = if (playerState.duration > 0) {
                            playerState.currentPosition.toFloat() / playerState.duration.toFloat()
                        } else {
                            0f
                        }

                        LinearProgressIndicator(
                            progress = progress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            colors = ProgressIndicatorDefaults.progressIndicatorColors(
                                foregroundColor = MiuixTheme.colorScheme.primary,
                                backgroundColor = MiuixTheme.colorScheme.surfaceVariant
                            ),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (compactContent) 10.dp else 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 封面图片
                        AsyncImage(
                            imageLoader = ImageCaches.get(LocalContext.current, ImageCaches.Kind.THUMBNAIL),
                            model = track?.imgUrl,
                            contentDescription = track?.title,
                            modifier = Modifier.size(coverSize).sharedPlayerCover(
                                key = if (coverVisible != null) playerCoverKey(track) else null,
                                corner = CornerSize(coverCorner),
                                visible = coverVisible,
                            ),
                            contentScale = ContentScale.Crop,
                        )

                        if (!compactContent) {
                            Spacer(modifier = Modifier.width(12.dp))

                            // 歌曲信息
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = track?.title ?: "HyperMusic",
                                    style = MiuixTheme.textStyles.main,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (track != null) {
                                    Text(
                                        text = track.artist,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }

                        if (!compactContent && track != null) {
                            Spacer(modifier = Modifier.width(8.dp))

                            // 播放/暂停按钮
                            if (playerState.isLoading) {
                                InfiniteProgressIndicator(
                                    modifier = Modifier.size(36.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onTogglePlayPause() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (playerState.isPlaying) MiuixIcons.Pause else MiuixIcons.Play,
                                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                        tint = MiuixTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            // 列表按钮
                            if (!hidePlaylistButton) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onPlaylistClick() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Playlist,
                                        contentDescription = "播放列表",
                                        tint = MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Keep the inset outside the shared element, but use the same full-resolution
        // Gaussian sampling and tint as the moving player surface above it.
        if (!isFloatingStyle && navBarBottomPadding > 0.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(navBarBottomPadding)
                    .then(if (blurBackdrop != null) blurModifier else Modifier.background(translucentBarColor))
            )
        }
    }
}
