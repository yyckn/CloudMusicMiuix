package com.hypermusic.miuix.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.toSize

internal val LocalPlayerCoverDrag = compositionLocalOf<PlayerCoverDragState?> { null }

internal data class PlayerDragArtwork(
    val bitmap: ImageBitmap?,
    val thumbnailUrl: String?,
    val title: String?,
    val rotation: Float,
)

internal class PlayerCoverDragState {
    class Endpoint(val key: String, val corner: CornerSize, val artwork: () -> PlayerDragArtwork?) {
        var coordinates: LayoutCoordinates? = null
    }

    class Session(
        val key: String,
        val from: Rect,
        val to: Rect,
        fromCorner: CornerSize,
        toCorner: CornerSize,
        val artwork: PlayerDragArtwork,
        val opening: Boolean,
    ) {
        val corners = CoverCornerMotion(from, to, fromCorner, toCorner)
    }

    var overlayCoordinates: LayoutCoordinates? = null
    var sheetCoordinates: LayoutCoordinates? = null
    var sheetContentCoordinates: LayoutCoordinates? = null
    var mini: Endpoint? = null
    var player: Endpoint? = null
    var session by mutableStateOf<Session?>(null)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var isOpening by mutableStateOf(false)
        private set
    var openingRolledBack by mutableStateOf(false)
        private set
    val viewportHeight: Int get() = overlayCoordinates?.takeIf { it.isAttached }?.size?.height ?: 0

    fun distanceFromBottom(source: LayoutCoordinates?, position: Offset): Float {
        val viewport = overlayCoordinates?.takeIf { it.isAttached } ?: return 0f
        if (source == null || !source.isAttached) return 0f
        return (viewport.size.height - viewport.localPositionOf(source, position).y).coerceAtLeast(0f)
    }

    fun start() {
        startCover(opening = false)
    }

    fun beginOpening(): Boolean {
        if (isOpening || session != null || viewportHeight == 0) return false
        openingRolledBack = false
        progress = 0f
        isOpening = true
        return true
    }

    fun locateOpeningCover() {
        if (isOpening) startCover(opening = true)
    }

    suspend fun settleOpening(expand: Boolean, onOpened: () -> Unit) {
        var opened = false
        try {
            animate(progress, if (expand) 1f else 0f, animationSpec = tween(PlayerSheetAnimationMillis)) { value, _ ->
                progress = value
            }
            if (expand) {
                onOpened()
                opened = true
            }
        } finally {
            openingRolledBack = !opened
            isOpening = false
            session = null
            progress = 0f
        }
    }

    private fun startCover(opening: Boolean) {
        if (session != null) return
        val mini = mini ?: return
        val player = player ?: return
        val space = overlayCoordinates?.takeIf { it.isAttached } ?: return
        if (mini.key != player.key) return
        val miniBounds = space.endpointBounds(mini) ?: return
        val playerBounds = if (opening) {
            val sheet = sheetCoordinates?.takeIf { it.isAttached } ?: return
            val content = sheetContentCoordinates?.takeIf { it.isAttached } ?: return
            val origin = space.localPositionOf(sheet, Offset.Zero)
            content.endpointBounds(player)?.translate(origin) ?: return
        } else {
            space.endpointBounds(player) ?: return
        }
        val artwork = player.artwork() ?: return
        session = if (opening) {
            Session(player.key, miniBounds, playerBounds, mini.corner, player.corner, artwork, opening = true)
        } else {
            Session(player.key, playerBounds, miniBounds, player.corner, mini.corner, artwork, opening = false)
        }
    }

    fun update(offset: Float, height: Int) {
        progress = (offset / height.coerceAtLeast(1)).coerceIn(0f, 1f)
    }

    fun finish() {
        session = null
        progress = 0f
        openingRolledBack = false
    }

    private fun LayoutCoordinates.endpointBounds(endpoint: Endpoint): Rect? {
        val coordinates = endpoint.coordinates?.takeIf { it.isAttached } ?: return null
        if (coordinates.size.width == 0 || coordinates.size.height == 0) return null
        return Rect(localPositionOf(coordinates, Offset.Zero), coordinates.size.toSize())
    }
}

internal class PlayerOpeningDrag(private val startGap: Float) {
    private var hasCaughtUp = false

    fun sheetTravel(fingerTravel: Float): Float {
        if (fingerTravel >= startGap) hasCaughtUp = true
        val travel = if (hasCaughtUp) startGap + fingerTravel else fingerTravel * 2f
        return travel.coerceAtLeast(0f)
    }
}

internal fun shouldExpandPlayer(progress: Float, upwardVelocity: Float, flingThreshold: Float): Boolean = when {
    upwardVelocity >= flingThreshold -> true
    upwardVelocity <= -flingThreshold -> false
    else -> progress >= 0.15f
}
