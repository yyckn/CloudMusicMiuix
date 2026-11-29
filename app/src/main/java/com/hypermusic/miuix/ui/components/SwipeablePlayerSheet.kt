package com.hypermusic.miuix.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import com.hypermusic.miuix.ui.navigation.BackHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    var draggedClosed by remember { mutableStateOf(false) }
    val dismiss by rememberUpdatedState(onDismiss)
    val visibility = remember { MutableTransitionState(false) }
    val opening = coverDrag.isOpening
    visibility.targetState = isVisible || opening

    BackHandler(enabled = isVisible) { dismiss() }

    LaunchedEffect(isVisible, opening, visibility.isIdle) {
        if (!isVisible && !opening && visibility.isIdle) {
            dragOffset = 0f
            draggedClosed = false
            coverDrag.finish()
        }
    }

    AnimatedVisibility(
        visibleState = visibility,
        enter = if (opening) EnterTransition.None else slideInVertically(tween(PlayerSheetAnimationMillis)) { it },
        exit = if (draggedClosed || coverDrag.openingRolledBack) ExitTransition.None else slideOutVertically(tween(PlayerSheetAnimationMillis)) { height ->
            (height - dragOffset).roundToInt().coerceAtLeast(0)
        },
    ) {
        val visibilityScope = this
        val dragModifier = if (isVisible && !opening && enableSwipeToDismiss) {
            Modifier.pointerInput(coverDrag) {
                var settleJob: Job? = null
                fun settle(closing: Boolean) {
                    val height = size.height
                    settleJob?.cancel()
                    if (closing && coverDrag.session == null) {
                        dismiss()
                    } else {
                        settleJob = scope.launch {
                            val target = if (closing) height.toFloat() else 0f
                            animate(dragOffset, target, animationSpec = tween(PlayerSheetAnimationMillis)) { value, _ ->
                                dragOffset = value
                                coverDrag.update(value, height)
                            }
                            if (closing) {
                                draggedClosed = true
                                dismiss()
                            } else {
                                coverDrag.finish()
                            }
                        }
                    }
                }

                detectVerticalDragGestures(
                    onDragStart = { settleJob?.cancel() },
                    onDragEnd = { settle(closing = dragOffset > size.height * 0.15f) },
                    onDragCancel = { settle(closing = false) },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        if (dragOffset == 0f && dragAmount > 0f && visibility.isIdle) coverDrag.start()
                        dragOffset = (dragOffset + dragAmount).coerceIn(0f, size.height.toFloat())
                        coverDrag.update(dragOffset, size.height)
                    },
                )
            }
        } else Modifier

        // Keep the gesture coordinates stationary while the player content follows the finger.
        Box(modifier.fillMaxSize().then(dragModifier).onGloballyPositioned {
            coverDrag.sheetCoordinates = it
            coverDrag.locateOpeningCover()
        }) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                translationY = if (coverDrag.isOpening || coverDrag.openingRolledBack) {
                    size.height * (1f - coverDrag.progress)
                } else dragOffset
            }.onGloballyPositioned {
                coverDrag.sheetContentCoordinates = it
                coverDrag.locateOpeningCover()
            }) {
                content(visibilityScope)
            }
        }
    }
}
