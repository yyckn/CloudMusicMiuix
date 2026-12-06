package com.hypermusic.miuix.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

internal val PlayerFadeDistance = 160.dp

internal fun playerForegroundAlpha(progress: Float, distance: Float, fadeDistance: Float): Float =
    1f - playerSheetAlpha(distance * (1f - progress), fadeDistance, distance)

internal fun showMiniPlayerBackground(travel: Float, fadeDistance: Float, travelRange: Float): Boolean =
    playerSheetAlpha(travel, fadeDistance, travelRange) < 1f

internal enum class MiniPlayerBarStyle { Normal, FloatingCompact, FloatingExpanded }

internal data class PlayerWindowCorners(
    val topLeft: Float = 0f,
    val topRight: Float = 0f,
    val bottomRight: Float = 0f,
    val bottomLeft: Float = 0f,
) {
    val hasRadius: Boolean get() = topLeft > 0f || topRight > 0f || bottomRight > 0f || bottomLeft > 0f
}

internal data class MiniPlayerBarAnchor(val bounds: Rect, val radius: Float, val style: MiniPlayerBarStyle) {
    fun cornerRadiiAt(progress: Float, target: PlayerWindowCorners) = PlayerWindowCorners(
        topLeft = lerp(radius, target.topLeft, progress), topRight = lerp(radius, target.topRight, progress),
        bottomRight = lerp(radius, target.bottomRight, progress), bottomLeft = lerp(radius, target.bottomLeft, progress),
    )

    fun expandedShape(viewport: Size, progress: Float, corners: PlayerWindowCorners = PlayerWindowCorners()): RoundRect {
        val radii = cornerRadiiAt(progress, corners)
        return RoundRect(
            Rect(lerp(bounds.left, 0f, progress), lerp(bounds.top, 0f, progress),
                lerp(bounds.right, viewport.width, progress), lerp(bounds.bottom, viewport.height, progress)),
            topLeft = CornerRadius(radii.topLeft), topRight = CornerRadius(radii.topRight),
            bottomRight = CornerRadius(radii.bottomRight), bottomLeft = CornerRadius(radii.bottomLeft),
        )
    }
}

private fun PlayerCoverDragState.normalBarTravel(): Float =
    motionAnchor?.takeIf { it.style == MiniPlayerBarStyle.Normal }?.let { it.bounds.top.coerceAtLeast(0f) * dragOpenProgress } ?: 0f

internal fun Modifier.liftNormalPlayerContents(state: PlayerCoverDragState): Modifier = drawWithContent {
    translate(top = -state.normalBarTravel().roundToInt().toFloat()) { this@drawWithContent.drawContent() }
}

internal fun Modifier.expandNormalPlayerSurface(state: PlayerCoverDragState): Modifier =
    layout { measurable, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val travel = state.normalBarTravel().roundToInt()
        val surface = measurable.measure(Constraints.fixed(width, height + travel))
        layout(width, height) { surface.place(0, -travel) }
    }

internal fun Modifier.expandFloatingPlayerSurface(state: PlayerCoverDragState): Modifier =
    layout { measurable, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val progress = state.dragOpenProgress
        val anchor = state.motionAnchor
        val viewport = state.viewportSize
        val distance = state.motionDistance
        if (progress == 0f || !showMiniPlayerBackground(distance * progress, PlayerFadeDistance.toPx(), distance) ||
            anchor?.style != MiniPlayerBarStyle.FloatingExpanded || viewport == null) {
            val surface = measurable.measure(constraints)
            layout(width, height) { surface.place(0, 0) }
        } else {
            val shape = anchor.expandedShape(viewport, progress, state.windowCorners)
            val surface = measurable.measure(Constraints.fixed(shape.width.roundToInt(), shape.height.roundToInt()))
            layout(width, height) {
                surface.place((shape.left - anchor.bounds.left).roundToInt(), (shape.top - anchor.bounds.top).roundToInt())
            }
        }
    }.graphicsLayer {
        val distance = state.motionDistance
        alpha = if (showMiniPlayerBackground(distance * state.dragOpenProgress, PlayerFadeDistance.toPx(), distance)) 1f else 0f
    }
