package com.hypermusic.miuix.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionDefaults
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.lerp

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalCoverTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalCoverVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }
internal val LocalCoverCorners = staticCompositionLocalOf<CoverCorners?> { null }

internal class CoverCorners {
    class Entry(val visibility: AnimatedVisibilityScope, val radius: Dp)

    val entries = mutableMapOf<String, MutableList<Entry>>()
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCover(key: String?, radius: Dp): Modifier {
    val transition = LocalCoverTransitionScope.current
    val visibility = LocalCoverVisibilityScope.current
    val corners = LocalCoverCorners.current
    val shape = remember(radius) { RoundedCornerShape(radius) }
    if (key.isNullOrBlank() || transition == null || visibility == null || corners == null) {
        return clip(shape)
    }

    val entry = remember(visibility, radius) { CoverCorners.Entry(visibility, radius) }
    DisposableEffect(corners, key, entry) {
        val entries = corners.entries.getOrPut(key) { mutableListOf() }
        entries.add(entry)
        onDispose {
            entries.remove(entry)
            if (entries.isEmpty()) corners.entries.remove(key)
        }
    }

    val overlayClip = remember(key, entry) { CoverOverlayClip(radius) }
    return with(transition) {
        val sharedState = rememberSharedContentState(key)
        sharedElement(
            sharedState,
            animatedVisibilityScope = visibility,
            boundsTransform = BoundsTransform { initial, target ->
                val entering = visibility.transition.targetState == EnterExitState.Visible
                val otherRadius = corners.entries[key]?.lastOrNull {
                    it.visibility !== visibility &&
                        (it.visibility.transition.targetState == EnterExitState.Visible) != entering
                }?.radius ?: radius
                overlayClip.motion = if (entering) {
                    CoverCornerMotion(initial, target, otherRadius, radius)
                } else {
                    CoverCornerMotion(initial, target, radius, otherRadius)
                }
                SharedTransitionDefaults.BoundsTransform.createAnimationSpec(initial, target)
            },
            clipInOverlayDuringTransition = overlayClip,
        ).graphicsLayer {
            this.shape = shape
            // Let the overlay apply the interpolated clip without also clipping to this endpoint.
            clip = !transition.isTransitionActive || !sharedState.isMatchFound
        }
    }
}

private class CoverCornerMotion(
    private val initial: Rect,
    private val target: Rect,
    private val from: Dp,
    private val to: Dp,
) {
    fun radiusAt(bounds: Rect): Dp {
        if (from == to) return to
        // Prefer size to position so that page scrolling does not change the corner radius.
        val widthChange = target.width - initial.width
        val heightChange = target.height - initial.height
        val sizeDistanceSquared = widthChange * widthChange + heightChange * heightChange
        val progress = if (sizeDistanceSquared > 0f) {
            ((bounds.width - initial.width) * widthChange +
                (bounds.height - initial.height) * heightChange) / sizeDistanceSquared
        } else {
            val travel = target.topLeft - initial.topLeft
            val offset = bounds.topLeft - initial.topLeft
            val distanceSquared = travel.getDistanceSquared()
            if (distanceSquared > 0f) (offset.x * travel.x + offset.y * travel.y) / distanceSquared else 1f
        }
        return lerp(from, to, progress.coerceIn(0f, 1f))
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private class CoverOverlayClip(private val radius: Dp) : SharedTransitionScope.OverlayClip {
    private val path = Path()
    var motion: CoverCornerMotion? = null

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val corner = with(density) { (motion?.radiusAt(bounds) ?: radius).toPx() }
        path.rewind()
        path.addRoundRect(RoundRect(bounds, CornerRadius(corner)))
        return path
    }
}

fun playlistCoverKey(id: String): String = "playlist_cover_$id"
fun albumCoverKey(id: Long, isQq: Boolean): String = "album_cover_${if (isQq) "qq" else "netease"}_$id"
