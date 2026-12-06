package com.hypermusic.miuix.ui.components

import android.view.RoundedCorner
import android.view.WindowInsets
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
        private set
    var windowCorners by mutableStateOf(PlayerWindowCorners())
        private set
    private var miniBarLayout by mutableStateOf<Triple<LayoutCoordinates, Float, MiniPlayerBarStyle>?>(null)
    val miniBarAnchor: MiniPlayerBarAnchor?
        get() = miniBarLayout?.let { (source, radius, style) -> barAnchor(source, radius, style) }
    var motionAnchor by mutableStateOf<MiniPlayerBarAnchor?>(null)
        private set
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
    var isClosing by mutableStateOf(false)
        private set
    val dragOpenProgress: Float get() = when {
        isOpening -> progress
        isClosing -> 1f - progress
        else -> 0f
    }
    val viewportHeight: Int get() = overlayCoordinates?.takeIf { it.isAttached }?.size?.height ?: 0
    val viewportSize get() = overlayCoordinates?.takeIf { it.isAttached }?.size?.toSize()

    fun updateViewport(coordinates: LayoutCoordinates, insets: WindowInsets?) {
        overlayCoordinates = coordinates
        fun radius(position: Int) = insets?.getRoundedCorner(position)?.radius?.toFloat() ?: 0f
        windowCorners = PlayerWindowCorners(
            topLeft = radius(RoundedCorner.POSITION_TOP_LEFT),
            topRight = radius(RoundedCorner.POSITION_TOP_RIGHT),
            bottomRight = radius(RoundedCorner.POSITION_BOTTOM_RIGHT),
            bottomLeft = radius(RoundedCorner.POSITION_BOTTOM_LEFT),
        )
    }
    var openingDistance = 0f
        private set
    var motionDistance = 0f
        private set

    fun barAnchor(source: LayoutCoordinates, radius: Float, style: MiniPlayerBarStyle): MiniPlayerBarAnchor? {
        val viewport = overlayCoordinates?.takeIf { it.isAttached } ?: return null
        if (!source.isAttached || source.size.width <= 0 || source.size.height <= 0) return null
        return MiniPlayerBarAnchor(Rect(viewport.localPositionOf(source, Offset.Zero), source.size.toSize()), radius, style)
    }

    fun registerMiniBar(source: LayoutCoordinates, radius: Float, style: MiniPlayerBarStyle) {
        miniBarLayout = Triple(source, radius, style)
    }

    fun distanceToMiniBar(fallback: Float, anchor: MiniPlayerBarAnchor? = miniBarAnchor): Float =
        anchor?.bounds?.top?.takeIf { it > 0f }?.coerceAtMost(fallback) ?: fallback

    fun closingTravelDistance(fallback: Float): Float {
        val anchor = miniBarAnchor ?: motionAnchor
        return if (anchor?.style == MiniPlayerBarStyle.FloatingExpanded && anchor == motionAnchor && openingDistance > 0f) {
            openingDistance.coerceAtMost(fallback)
        } else distanceToMiniBar(fallback, anchor)
    }

    fun start(distance: Float) {
        motionAnchor = miniBarAnchor ?: motionAnchor
        motionDistance = distance
        isClosing = true
        startCover(opening = false)
    }

    fun beginOpening(anchor: MiniPlayerBarAnchor?, fingerY: Float): Boolean {
        if (isOpening || session != null || viewportHeight == 0) return false
        motionAnchor = anchor ?: miniBarAnchor
        val top = distanceToMiniBar(viewportHeight.toFloat(), motionAnchor)
        openingDistance = if (motionAnchor?.style == MiniPlayerBarStyle.FloatingExpanded) {
            (top + fingerY).coerceIn(1f, viewportHeight.toFloat())
        } else top
        motionDistance = openingDistance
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

    fun updateClosing(offset: Float, distance: Float) {
        progress = playerSheetTravelFraction(offset, distance)
    }

    fun updateOpening(fingerTravel: Float) {
        progress = playerSheetTravelFraction(fingerTravel, openingDistance)
    }

    fun finish() {
        session = null
        progress = 0f
        openingRolledBack = false
        isClosing = false
        motionAnchor = null
    }

    private fun LayoutCoordinates.endpointBounds(endpoint: Endpoint): Rect? {
        val coordinates = endpoint.coordinates?.takeIf { it.isAttached } ?: return null
        if (coordinates.size.width == 0 || coordinates.size.height == 0) return null
        return Rect(localPositionOf(coordinates, Offset.Zero), coordinates.size.toSize())
    }
}

internal fun playerSheetTravelFraction(travel: Float, distance: Float): Float =
    (travel / distance.coerceAtLeast(1f)).coerceIn(0f, 1f)

internal fun playerSheetAlpha(travel: Float, fadeDistance: Float, travelRange: Float = fadeDistance): Float =
    playerSheetTravelFraction(travel, minOf(fadeDistance, travelRange))

internal fun shouldExpandPlayer(progress: Float, upwardVelocity: Float, flingThreshold: Float): Boolean = when {
    upwardVelocity >= flingThreshold -> true
    upwardVelocity <= -flingThreshold -> false
    else -> progress >= 0.15f
}
