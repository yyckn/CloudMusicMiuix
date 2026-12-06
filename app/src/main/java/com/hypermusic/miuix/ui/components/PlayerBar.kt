package com.hypermusic.miuix.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.hypermusic.miuix.data.cache.ImageCaches
import com.hypermusic.miuix.data.cache.PlayerArtwork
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
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.backdrop.Backdrop as SoftGlassBackdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Playlist
import top.yukonga.miuix.kmp.icon.extended.Pause
import top.yukonga.miuix.kmp.icon.extended.Play
import kotlin.math.abs
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

internal val FloatingPlayerHorizontalInset = 12.dp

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
    softGlassBackdrop: SoftGlassBackdrop? = null,
    liquidAlpha: Float = 0.6f,
    floatingProgress: Float = if (isFloatingStyle) 1f else 0f,
    floatingBottomMargin: Dp = 12.dp,
    compact: Boolean = false,
    enableSwipeUp: Boolean = true,
    onExpandCollapsedBar: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val track = playerState.currentTrack
    val softGlassHeight = GlassNavigationBarDefaults.Height.takeIf { softGlassBackdrop != null }
    val compactContent = compact && (track != null || softGlassHeight != null)
    val currentSwipeLeft by rememberUpdatedState(onSwipeLeft)
    val currentSwipeRight by rememberUpdatedState(onSwipeRight)
    val currentSwipeUp by rememberUpdatedState(onSwipeUp)
    val currentSwipeDown by rememberUpdatedState(onSwipeDown)
    val expandCollapsedBar by rememberUpdatedState(onExpandCollapsedBar)
    val verticalSwipeEnabled by rememberUpdatedState(enableSwipeUp)
    val gestureScope = rememberCoroutineScope()
    val currentTrack by rememberUpdatedState(track)
    val adjacentTrack by rememberUpdatedState(LocalMiniPlayerAdjacentTrack.current)
    var titleSwipe by remember { mutableStateOf<MiniPlayerTitleSwipe?>(null) }
    var titleTravel by remember { mutableFloatStateOf(0f) }
    var titleWidth by remember { mutableIntStateOf(0) }
    var coverFlipStep by remember { mutableIntStateOf(1) }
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
    val measuredHeight = softGlassHeight
        ?: if (barHeightPx > 0) with(density) { barHeightPx.toDp() } else 66.dp
    val surfaceShape = RoundedCornerShape((measuredHeight / 2) * floatingFraction)
    val floatingCoverSize = if (softGlassHeight != null) 40.dp else 44.dp
    val coverSize = lerp(48.dp, floatingCoverSize, floatingFraction)
    val coverCorner = lerp(8.dp, 10.dp, floatingFraction)
    val coverVisible = LocalMiniPlayerCoverVisible.current
    val coverDrag = LocalPlayerCoverDrag.current
    val barStyle = when {
        !isFloatingStyle -> MiniPlayerBarStyle.Normal
        compactContent -> MiniPlayerBarStyle.FloatingCompact
        else -> MiniPlayerBarStyle.FloatingExpanded
    }
    val currentBarStyle by rememberUpdatedState(barStyle)
    val radius = with(density) { ((measuredHeight / 2) * floatingFraction).toPx() }
    val currentRadius by rememberUpdatedState(radius)
    val floatingMotion = coverVisible != null && barStyle == MiniPlayerBarStyle.FloatingExpanded && coverDrag != null
    val normalMotion = coverVisible != null && barStyle == MiniPlayerBarStyle.Normal && coverDrag != null
    val normalContentMotion = if (normalMotion) Modifier.liftNormalPlayerContents(coverDrag) else Modifier
    val openingControls = if (floatingMotion) {
        Modifier.graphicsLayer {
            val anchor = coverDrag.motionAnchor
            val viewport = coverDrag.viewportSize
            if (anchor?.style == barStyle && viewport != null) {
                val progress = coverDrag.dragOpenProgress
                val shape = anchor.expandedShape(viewport, progress)
                translationX = (shape.left + shape.right - anchor.bounds.left - anchor.bounds.right) / 2f
                translationY = shape.top - anchor.bounds.top
                val distance = coverDrag.motionDistance
                alpha = 1f - playerSheetAlpha(distance * progress, PlayerFadeDistance.toPx(), distance)
            } else {
                translationX = 0f
                translationY = 0f
                alpha = 1f
            }
        }
    } else Modifier
    val liquidContainerColor = MiuixTheme.colorScheme.surfaceContainer.copy(liquidAlpha)
    // With Gaussian blur disabled, both the bar and its navigation-inset filler are opaque.
    val translucentBarColor = MiuixTheme.colorScheme.surfaceVariant.copy(
        alpha = if (LocalEnableBlur.current) 0.72f else 1f
    )
    val movingSurfaceShape = if (floatingMotion) {
        val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val fadeDistance = with(density) { PlayerFadeDistance.toPx() }
        val shape by remember(coverDrag, fadeDistance, ltr, surfaceShape) {
            derivedStateOf {
                val anchor = coverDrag.motionAnchor
                val progress = coverDrag.dragOpenProgress
                val distance = coverDrag.motionDistance
                if (anchor?.style == MiniPlayerBarStyle.FloatingExpanded && progress > 0f &&
                    showMiniPlayerBackground(distance * progress, fadeDistance, distance)) {
                    val radii = anchor.cornerRadiiAt(progress, coverDrag.windowCorners)
                    // The glass lens and outline cache both need a shape with concrete corner sizes.
                    RoundedCornerShape(
                        topStart = CornerSize(if (ltr) radii.topLeft else radii.topRight),
                        topEnd = CornerSize(if (ltr) radii.topRight else radii.topLeft),
                        bottomEnd = CornerSize(if (ltr) radii.bottomRight else radii.bottomLeft),
                        bottomStart = CornerSize(if (ltr) radii.bottomLeft else radii.bottomRight),
                    )
                } else surfaceShape
            }
        }
        shape
    } else surfaceShape
    val liquidModifier = if (liquidBackdrop != null) {
        val liquidHighlight = rememberFloatingGlassHighlight()
        Modifier.drawBackdrop(
            backdrop = liquidBackdrop,
            shape = { movingSurfaceShape },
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
            shape = movingSurfaceShape,
            tint = translucentBarColor,
        )
    } else {
        Modifier
    }
    val liquidShadowModifier = if (liquidBackdrop != null) {
        Modifier.dropShadow(
            shape = movingSurfaceShape,
            shadow = Shadow(
                radius = 10.dp,
                color = Color.Black,
                alpha = if (isInDarkTheme()) 0.2f else 0.1f,
            ),
        )
    } else {
        Modifier
    }
    val backgroundModifier = when {
        softGlassBackdrop != null -> {
            val shape = remember(movingSurfaceShape) {
                GlassShape(movingSurfaceShape.topStart, movingSurfaceShape.topEnd, movingSurfaceShape.bottomEnd, movingSurfaceShape.bottomStart)
            }
            Modifier.glassPanel(
                backdrop = softGlassBackdrop,
                shape = shape,
                material = GlassNavigationBarDefaults.material(),
                stroke = GlassNavigationBarDefaults.stroke(),
                shadow = GlassShadows.Float,
                shading = false,
                fallback = Modifier.clip(shape).background(MiuixTheme.colorScheme.surfaceContainer),
            )
        }
        liquidBackdrop != null -> liquidShadowModifier.then(liquidModifier)
        else -> blurModifier
    }

    Column(modifier = modifier.fillMaxWidth()) {
        with(sharedTransitionScope) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = FloatingPlayerHorizontalInset * floatingFraction,
                        end = FloatingPlayerHorizontalInset * floatingFraction,
                        bottom = floatingBottomMargin * floatingFraction
                    )
                    .onSizeChanged { barHeightPx = it.height }
                    .sharedElement(
                        sharedContentState = rememberSharedContentState(key = "player_bar"),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                    .then(
                        if (track != null) {
                            Modifier.onGloballyPositioned {
                                gestureCoordinates = it
                                if (coverVisible != null) coverDrag?.registerMiniBar(it, radius, barStyle)
                            }.pointerInput(coverDrag) {
                                var totalX = 0f
                                var totalY = 0f
                                var triggered = false
                                var opening = false
                                var lastMovement = 0L
                                var fingerStartY = 0f
                                var fingerTravel = 0f
                                var openingStartY = 0f
                                var horizontal = false
                                var startedTrack: com.hypermusic.miuix.data.model.Track? = null
                                var titleSettle: Job? = null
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
                                fun settleTitle(commit: Boolean) {
                                    if (!horizontal) return
                                    horizontal = false
                                    val swipe = titleSwipe
                                    val step = if (totalX > 0f) -1 else 1
                                    val switch = commit && startedTrack.miniPlayerTrackKey() == currentTrack.miniPlayerTrackKey()
                                    if (switch) {
                                        coverFlipStep = step
                                        if (step == 1) currentSwipeLeft() else currentSwipeRight()
                                    }
                                    titleSettle = gestureScope.launch {
                                        val target = if (switch && swipe?.to != null) -step * titleWidth.toFloat() else 0f
                                        animate(titleTravel, target, animationSpec = tween(180)) { value, _ -> titleTravel = value }
                                        if (target != 0f && currentTrack.miniPlayerTrackKey() == swipe?.from.miniPlayerTrackKey()) {
                                            withTimeoutOrNull(350L) {
                                                while (currentTrack.miniPlayerTrackKey() == swipe?.from.miniPlayerTrackKey()) delay(16L)
                                            }
                                            if (currentTrack.miniPlayerTrackKey() == swipe?.from.miniPlayerTrackKey()) {
                                                animate(titleTravel, 0f, animationSpec = tween(150)) { value, _ -> titleTravel = value }
                                            }
                                        }
                                        titleSwipe = null
                                        titleTravel = 0f
                                    }
                                }
                                detectDragGestures(
                                    orientationLock = null,
                                    onDragStart = { down, slopChange, overSlop ->
                                        titleSettle?.cancel()
                                        titleSwipe = null
                                        titleTravel = 0f
                                        horizontal = false
                                        startedTrack = currentTrack
                                        totalX = 0f
                                        totalY = 0f
                                        triggered = false
                                        opening = false
                                        lastMovement = 0L
                                        fingerStartY = down.position.y
                                        fingerTravel = 0f
                                        openingStartY = slopChange.position.y - overSlop.y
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
                                            coverDrag.updateOpening(openingStartY - change.position.y)
                                            return@detectDragGestures
                                        }
                                        if (horizontal || (!triggered && abs(totalX) > abs(totalY))) {
                                            horizontal = true
                                            triggered = true
                                            val step = if (totalX > 0f) -1 else 1
                                            val from = startedTrack
                                            if (from != null) {
                                                if (titleSwipe?.step != step || titleSwipe?.to == null) {
                                                    titleSwipe = MiniPlayerTitleSwipe(from, adjacentTrack(step), step)
                                                }
                                                titleTravel = totalX.coerceIn(-titleWidth.toFloat(), titleWidth.toFloat())
                                            }
                                            return@detectDragGestures
                                        }
                                        if (!triggered) {
                                            if (verticalSwipeEnabled) {
                                                val expandBar = expandCollapsedBar
                                                if (totalY < 0f && expandBar != null) {
                                                    if (totalY < -threshold) {
                                                        triggered = true
                                                        expandBar()
                                                    }
                                                } else if (totalY < 0f && coverDrag != null) {
                                                    val anchor = gestureCoordinates?.let { coverDrag.barAnchor(it, currentRadius, currentBarStyle) }
                                                    opening = coverDrag.beginOpening(anchor, openingStartY)
                                                    if (opening) {
                                                        triggered = true
                                                        coverDrag.updateOpening(openingStartY - change.position.y)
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
                                        settleTitle(commit = abs(totalX) >= threshold)
                                        if (opening && coverDrag != null) {
                                            val upwardVelocity = if (SystemClock.uptimeMillis() - lastMovement < 100L) {
                                                -velocity.calculateVelocity().y
                                            } else 0f
                                            val fingerProgress = fingerTravel / coverDrag.viewportHeight.coerceAtLeast(1)
                                            settleOpening(shouldExpandPlayer(fingerProgress, upwardVelocity, flingThreshold))
                                        }
                                    },
                                    onDragCancel = { settleTitle(commit = false); settleOpening(expand = false) }
                                )
                            }
                        } else {
                            Modifier
                        }
                    ),
            ) {
                val showProgress = !compactContent && track != null
                if (normalMotion) {
                    Box(
                        Modifier.matchParentSize()
                            .expandNormalPlayerSurface(coverDrag)
                            .then(if (blurBackdrop != null) blurModifier else Modifier.background(translucentBarColor)),
                    )
                }
                Surface(
                    onClick = onPlayerBarClick,
                    enabled = track != null,
                    modifier = Modifier.matchParentSize()
                        .then(if (floatingMotion) Modifier.expandFloatingPlayerSurface(coverDrag) else Modifier)
                        .then(normalContentMotion)
                        .then(if (normalMotion) Modifier else backgroundModifier),
                    shape = movingSurfaceShape,
                    color = if (normalMotion || softGlassBackdrop != null || liquidBackdrop != null || blurBackdrop != null) Color.Transparent else translucentBarColor,
                ) {
                    if (showProgress) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        val progress = if (playerState.duration > 0) {
                            playerState.currentPosition.toFloat() / playerState.duration.toFloat()
                        } else {
                            0f
                        }

                        LinearProgressIndicator(
                            progress = progress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (floatingMotion) Modifier.graphicsLayer {
                                    val distance = coverDrag.motionDistance
                                    alpha = 1f - playerSheetAlpha(distance * coverDrag.dragOpenProgress, PlayerFadeDistance.toPx(), distance)
                                } else Modifier)
                                .height(2.dp),
                            colors = ProgressIndicatorDefaults.progressIndicatorColors(
                                foregroundColor = MiuixTheme.colorScheme.primary,
                                backgroundColor = MiuixTheme.colorScheme.surfaceVariant
                            ),
                        )
                    }
                }
                Column(normalContentMotion) {
                    if (showProgress && softGlassHeight == null) Spacer(Modifier.height(2.dp))
                    val rowSize = if (softGlassHeight != null) {
                        Modifier.height(softGlassHeight).padding(horizontal = if (compactContent) 0.dp else 12.dp)
                    } else {
                        Modifier.padding(horizontal = if (compactContent) 10.dp else 12.dp, vertical = 10.dp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().then(rowSize),
                        horizontalArrangement = if (compactContent && softGlassHeight != null) Arrangement.Center else Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 封面图片
                        MiniPlayerFlippingCover(track, coverFlipStep) { displayed, flip ->
                            var loading by remember(displayed) { mutableStateOf(false) }
                            DisposableEffect(displayed, loading) {
                                val finishLoading = displayed?.takeIf { loading }?.let(PlayerArtwork::beginLoading)
                                onDispose { finishLoading?.invoke() }
                            }
                            AsyncImage(
                                imageLoader = ImageCaches.get(LocalContext.current, ImageCaches.Kind.THUMBNAIL),
                                model = remember(displayed) {
                                    displayed?.let { com.hypermusic.miuix.data.download.OfflineLibrary.cover(it, thumbnail = true) ?: it.imgUrl }
                                },
                                contentDescription = displayed?.title,
                                onLoading = { loading = true },
                                onSuccess = { loading = false },
                                onError = { loading = false },
                                modifier = Modifier.size(coverSize)
                                    .sharedPlayerCover(
                                        key = if (coverVisible != null) playerCoverKey(displayed) else null,
                                        corner = CornerSize(coverCorner),
                                        visible = coverVisible,
                                        motion = openingControls,
                                    )
                                    .then(flip),
                                contentScale = ContentScale.Crop,
                            )
                        }

                        if (!compactContent) {
                            Spacer(modifier = Modifier.width(12.dp))

                            // 歌曲信息
                            MiniPlayerTitles(track, titleSwipe, { titleTravel }, { titleWidth = it },
                                Modifier.weight(1f).then(openingControls))
                        }

                        if (!compactContent && track != null) {
                            Spacer(modifier = Modifier.width(8.dp))

                            // 播放/暂停按钮
                            if (playerState.isLoading) {
                                InfiniteProgressIndicator(
                                    modifier = Modifier.size(36.dp).then(openingControls)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .then(openingControls)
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
                                        .then(openingControls)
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

        // The inset stays fixed and samples the same backdrop as the expanding surface.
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
