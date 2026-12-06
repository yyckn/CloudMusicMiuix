package com.hypermusic.miuix.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import com.hypermusic.miuix.ui.navigation.BackHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal val LocalPlayerForegroundAlpha = compositionLocalOf<(Float, Float) -> Float> { { _, _ -> 1f } }

@Composable
internal fun SwipeablePlayerSheet(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    coverDrag: PlayerCoverDragState,
    enableSwipeToDismiss: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var closingDistance by remember { mutableFloatStateOf(0f) }
    var draggedClosed by remember { mutableStateOf(false) }
    val dismiss by rememberUpdatedState(onDismiss)
    val visibility = remember { MutableTransitionState(false) }
    val opening = coverDrag.isOpening
    visibility.targetState = isVisible || opening

    BackHandler(enabled = isVisible) { dismiss() }

    LaunchedEffect(isVisible, opening, visibility.isIdle) {
        if (!isVisible && !opening && visibility.isIdle) {
            dragOffset = 0f
            closingDistance = 0f
            draggedClosed = false
            coverDrag.finish()
        }
    }

    AnimatedVisibility(
        visibleState = visibility,
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        val visibilityScope = this
        val animatedProgress by transition.animateFloat(
            transitionSpec = {
                when {
                    opening || draggedClosed || coverDrag.openingRolledBack -> snap()
                    targetState == EnterExitState.Visible -> tween(PlayerSheetOpenAnimationMillis)
                    else -> tween(PlayerSheetAnimationMillis)
                }
            },
            label = "playerSheetOpenProgress",
        ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
        val dragModifier = if (isVisible && !opening && enableSwipeToDismiss) {
            Modifier.pointerInput(coverDrag) {
                var settleJob: Job? = null
                fun settle(closing: Boolean) {
                    settleJob?.cancel()
                    val distance = closingDistance
                    settleJob = scope.launch {
                        val target = if (closing) distance else 0f
                        animate(dragOffset, target, animationSpec = tween(PlayerSheetAnimationMillis)) { value, _ ->
                            dragOffset = value
                            coverDrag.updateClosing(value, distance)
                        }
                        if (closing) {
                            draggedClosed = true
                            dismiss()
                        } else {
                            closingDistance = 0f
                            coverDrag.finish()
                        }
                    }
                }

                detectVerticalDragGestures(
                    onDragStart = {
                        settleJob?.cancel()
                        if (dragOffset == 0f) closingDistance = coverDrag.closingTravelDistance(size.height.toFloat())
                    },
                    onDragEnd = { settle(closing = dragOffset > size.height * 0.15f) },
                    onDragCancel = { settle(closing = false) },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        if (dragOffset == 0f && dragAmount > 0f && visibility.isIdle) coverDrag.start(closingDistance)
                        dragOffset = (dragOffset + dragAmount).coerceIn(0f, closingDistance)
                        coverDrag.updateClosing(dragOffset, closingDistance)
                    },
                )
            }
        } else Modifier

        fun anchor() = coverDrag.motionAnchor ?: coverDrag.miniBarAnchor
        fun gestureOpening() = coverDrag.isOpening || coverDrag.openingRolledBack
        fun distance(height: Float) = when {
            gestureOpening() -> coverDrag.openingDistance
            closingDistance > 0f -> closingDistance
            else -> coverDrag.closingTravelDistance(height)
        }
        fun openProgress(distance: Float) = if (gestureOpening()) coverDrag.progress
            else animatedProgress * (1f - playerSheetTravelFraction(dragOffset, distance))

        // Keep the gesture coordinates stationary while the player content follows the finger.
        Box(modifier.fillMaxSize().then(dragModifier).drawWithCache {
            val anchor = anchor()
            val progress = openProgress(distance(size.height))
            val corners = coverDrag.windowCorners
            val outline = if (anchor?.style == MiniPlayerBarStyle.FloatingExpanded && (progress < 1f || corners.hasRadius)) {
                Path().apply { addRoundRect(anchor.expandedShape(size, progress, corners)) }
            } else null
            onDrawWithContent {
                if (outline != null) clipPath(outline) { this@onDrawWithContent.drawContent() } else drawContent()
            }
        }.onGloballyPositioned {
            coverDrag.sheetCoordinates = it
            coverDrag.locateOpeningCover()
        }) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                val distance = distance(size.height)
                val openProgress = openProgress(distance)
                translationY = (anchor()?.bounds?.top ?: distance) * (1f - openProgress)
                alpha = playerSheetAlpha(distance * openProgress, PlayerFadeDistance.toPx(), distance)
            }.onGloballyPositioned {
                coverDrag.sheetContentCoordinates = it
                coverDrag.locateOpeningCover()
            }) {
                CompositionLocalProvider(LocalPlayerForegroundAlpha provides { height, fadeDistance ->
                    val travel = distance(coverDrag.viewportHeight.takeIf { it > 0 }?.toFloat() ?: height)
                    playerForegroundAlpha(openProgress(travel), travel, fadeDistance)
                }) { content(visibilityScope) }
            }
        }
    }
}
