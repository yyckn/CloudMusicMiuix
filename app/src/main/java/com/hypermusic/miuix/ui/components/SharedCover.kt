package com.hypermusic.miuix.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionDefaults
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import com.hypermusic.miuix.data.model.Track

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalCoverTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalCoverVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }
internal val LocalCoverCorners = staticCompositionLocalOf<CoverCorners?> { null }
internal val LocalMiniPlayerCoverVisible = compositionLocalOf<Boolean?> { null }
internal const val PlayerSheetAnimationMillis = 300
internal const val PlayerSheetOpenAnimationMillis = 550

internal class CoverCorners {
    class Entry(val isVisible: () -> Boolean, val corner: CornerSize)

    val entries = mutableMapOf<String, MutableList<Entry>>()
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCover(key: String?, radius: Dp): Modifier = sharedCover(key, CornerSize(radius))

internal fun playerCoverKey(track: Track?): String? = track?.let { "player_cover:${it.source}:${it.id}:${it.imgUrl}" }

@Composable
internal fun Modifier.sharedPlayerCover(
    key: String?,
    corner: CornerSize,
    visible: Boolean? = null,
    artwork: PlayerDragArtwork? = null,
    motion: Modifier = Modifier,
): Modifier {
    val drag = LocalPlayerCoverDrag.current
    val isMini = visible != null
    if (drag == null || key == null) return then(motion).sharedCover(key, corner, visible, isPlayerCover = true)

    val currentArtwork = rememberUpdatedState(artwork)
    val endpoint = remember(key, corner) { PlayerCoverDragState.Endpoint(key, corner) { currentArtwork.value } }
    DisposableEffect(drag, endpoint, isMini) {
        if (isMini) drag.mini = endpoint else drag.player = endpoint
        onDispose {
            if (isMini && drag.mini === endpoint) drag.mini = null
            if (!isMini && drag.player === endpoint) drag.player = null
        }
    }
    val dragging = drag.session?.key == key
    return onGloballyPositioned {
        endpoint.coordinates = it
        drag.locateOpeningCover()
    }
        .then(motion)
        .sharedCover(key.takeUnless { dragging || drag.isOpening || drag.openingRolledBack }, corner, visible, isPlayerCover = true)
        .graphicsLayer { alpha = if (drag.session?.key == key) 0f else 1f }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Modifier.sharedCover(
    key: String?,
    corner: CornerSize,
    visible: Boolean? = null,
    isPlayerCover: Boolean = false,
): Modifier {
    val transition = LocalCoverTransitionScope.current
    val visibility = LocalCoverVisibilityScope.current
    val corners = LocalCoverCorners.current
    val shape = remember(corner) { RoundedCornerShape(corner) }
    if (key.isNullOrBlank() || transition == null || (visible == null && visibility == null) || corners == null) {
        return clip(shape)
    }

    val callerVisibility = rememberUpdatedState(visible)
    val entry = remember(visibility, corner) {
        CoverCorners.Entry({ callerVisibility.value ?: (visibility?.transition?.targetState == EnterExitState.Visible) }, corner)
    }
    DisposableEffect(corners, key, entry) {
        val entries = corners.entries.getOrPut(key) { mutableListOf() }
        entries.add(entry)
        onDispose {
            entries.remove(entry)
            if (entries.isEmpty()) corners.entries.remove(key)
        }
    }

    val overlayClip = remember(key, entry) { CoverOverlayClip(corner) }
    return with(transition) {
        val sharedState = rememberSharedContentState(key)
        val boundsTransform = BoundsTransform { initial, target ->
            val entering = entry.isVisible()
            val otherCorner = corners.entries[key]?.lastOrNull {
                it !== entry && it.isVisible() != entering
            }?.corner ?: corner
            overlayClip.motion = if (entering) {
                CoverCornerMotion(initial, target, otherCorner, corner)
            } else {
                CoverCornerMotion(initial, target, corner, otherCorner)
            }
            if (isPlayerCover) {
                val opening = if (visible != null) !entering else entering
                tween(if (opening) PlayerSheetOpenAnimationMillis else PlayerSheetAnimationMillis)
            }
            else SharedTransitionDefaults.BoundsTransform.createAnimationSpec(initial, target)
        }
        val sharedModifier = if (visible != null) {
            sharedElementWithCallerManagedVisibility(
                sharedState, visible, boundsTransform,
                zIndexInOverlay = 1f,
                clipInOverlayDuringTransition = overlayClip,
            )
        } else {
            sharedElement(
                sharedState, checkNotNull(visibility), boundsTransform,
                zIndexInOverlay = if (isPlayerCover) 1f else 0f,
                clipInOverlayDuringTransition = overlayClip,
            )
        }
        sharedModifier.graphicsLayer {
            this.shape = shape
            // Let the overlay apply the interpolated clip without also clipping to this endpoint.
            clip = !transition.isTransitionActive || !sharedState.isMatchFound
        }
    }
}

internal class CoverCornerMotion(
    private val initial: Rect,
    private val target: Rect,
    private val from: CornerSize,
    private val to: CornerSize,
) {
    fun radiusAt(bounds: Rect, density: Density): Float {
        if (from == to) return to.toPx(bounds.size, density)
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
        return lerp(from.toPx(initial.size, density), to.toPx(target.size, density), progress.coerceIn(0f, 1f))
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private class CoverOverlayClip(private val corner: CornerSize) : SharedTransitionScope.OverlayClip {
    private val path = Path()
    var motion: CoverCornerMotion? = null

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val radius = motion?.radiusAt(bounds, density) ?: corner.toPx(bounds.size, density)
        path.rewind()
        path.addRoundRect(RoundRect(bounds, CornerRadius(radius)))
        return path
    }
}

fun playlistCoverKey(id: String): String = "playlist_cover_$id"
fun albumCoverKey(id: Long, isQq: Boolean): String = "album_cover_${if (isQq) "qq" else "netease"}_$id"
