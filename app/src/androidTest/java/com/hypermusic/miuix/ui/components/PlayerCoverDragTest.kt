package com.hypermusic.miuix.ui.components

import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.hypermusic.miuix.data.model.Track
import com.hypermusic.miuix.ui.pages.PlayerCoverArtwork
import com.hypermusic.miuix.ui.pages.PlayerCoverDragOverlay
import com.hypermusic.miuix.ui.theme.LocalEnableBlur
import com.hypermusic.miuix.viewmodel.PlayerState
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.backdrop.layerBackdrop as softGlassLayerBackdrop
import top.yukonga.miuix.kmp.glass.backdrop.rememberLayerBackdrop as rememberSoftGlassLayerBackdrop
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.roundToInt

class PlayerCoverDragTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun normalBarFollowsOpeningAndClosingDragsBeforeRelease() = checkDrags(MiniPlayerBarStyle.Normal)

    @Test
    fun compactFloatingBarFollowsOpeningAndClosingDragsBeforeRelease() = checkDrags(MiniPlayerBarStyle.FloatingCompact)

    @Test
    fun expandedFloatingBarFollowsOpeningAndClosingDragsBeforeRelease() = checkDrags(MiniPlayerBarStyle.FloatingExpanded)

    @Test
    fun softGlassFloatingBarFollowsOpeningAndClosingDragsBeforeRelease() =
        checkDrags(MiniPlayerBarStyle.FloatingExpanded, softGlass = true)

    @Test
    fun compactSoftGlassFloatingBarIsRoundAndKeepsCoverTransitions() =
        checkDrags(MiniPlayerBarStyle.FloatingCompact, softGlass = true)

    @Test
    fun roundedThumbnailMovesWithExpandedFloatingBarWhenLyricsHaveNoCover() = checkThumbnailDrag(floating = true)

    @Test
    fun normalBarKeepsItsBlurredBackgroundAndFixedFooterDuringDrag() = checkThumbnailDrag(floating = false)

    private fun checkThumbnailDrag(floating: Boolean) {
        val activity = startFixture()
        val drag = PlayerCoverDragState()
        val coverFile = File.createTempFile("mini-cover", ".png", activity.cacheDir)
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.MAGENTA)
        }
        coverFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val track = Track("fixture", "Track", "Artist", "", "", "", sourceUrl = "", imgUrl = Uri.fromFile(coverFile).toString())
        try {
            instrumentation.runOnMainSync {
                activity.setContent {
                    SharedTransitionLayout shared@{
                        val corners = remember { CoverCorners() }
                        val backdrop = rememberLayerBackdrop()
                        CompositionLocalProvider(
                            LocalCoverTransitionScope provides this,
                            LocalCoverCorners provides corners,
                            LocalPlayerCoverDrag provides drag,
                            LocalMiniPlayerCoverVisible provides true,
                            LocalEnableBlur provides true,
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                Box(Modifier.fillMaxSize().layerBackdrop(backdrop).background(Color.Black))
                                AnimatedVisibility(true, modifier = Modifier.align(Alignment.BottomCenter)) {
                                    Column {
                                        PlayerBar(
                                            PlayerState(currentTrack = track), onTogglePlayPause = {},
                                            sharedTransitionScope = this@shared, animatedVisibilityScope = this@AnimatedVisibility,
                                            isFloatingStyle = floating,
                                            blurBackdrop = backdrop.takeUnless { floating },
                                            modifier = if (floating) Modifier.width(240.dp) else Modifier,
                                        )
                                        if (!floating) Box(Modifier.fillMaxWidth().height(36.dp).background(Color.Cyan))
                                    }
                                }
                                SwipeablePlayerSheet(false, onDismiss = {}, coverDrag = drag) {
                                    Box(Modifier.fillMaxSize())
                                }
                                PlayerCoverDragOverlay(drag)
                            }
                        }
                    }
                }
            }
            val density = activity.resources.displayMetrics.density
            instrumentation.waitForIdleSync()
            val origin = IntArray(2)
            var barBounds = Rect.Zero
            instrumentation.runOnMainSync {
                activity.findViewById<View>(android.R.id.content).getLocationOnScreen(origin)
                barBounds = requireNotNull(drag.miniBarAnchor).bounds
            }
            val x = barBounds.center.x + origin[0]
            val y = barBounds.center.y + origin[1]
            val resting = awaitThumbnail("near the bar center at y=$y") {
                it.width >= 42 * density && abs(it.center.y - y) <= 4 * density
            }
            val sampleX = (origin[0] + barBounds.left + 4 * density).roundToInt()
            val sampleY = origin[1] + barBounds.bottom.roundToInt()
            fun sampleBottomColors(): Pair<Int, Int> {
                val screenshot = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
                val inset = (8 * density).roundToInt()
                val colors = screenshot.getPixel(sampleX, sampleY - inset) to screenshot.getPixel(sampleX, sampleY + inset)
                screenshot.recycle()
                return colors
            }
            val restingColors = if (!floating) sampleBottomColors() else null
            val distance = 64 * density
            val down = startDrag(x, y, -distance)
            awaitThumbnail("from $resting after dragging from ($x, $y)") {
                it.bottom < resting.bottom - 24 * density &&
                    abs(it.height - resting.height) <= 2 * density && abs(it.width - resting.width) <= 2 * density
            }
            if (restingColors != null) {
                val movingColors = sampleBottomColors()
                assertColorNear(android.graphics.Color.CYAN, restingColors.second)
                assertColorNear(restingColors.first, movingColors.first)
                assertColorNear(restingColors.second, movingColors.second)
            }
            sendTouch(down, MotionEvent.ACTION_CANCEL, x, y - distance)
            awaitThumbnail { abs(it.top - resting.top) <= 2 * density }
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
            coverFile.delete()
        }
    }

    private fun assertColorNear(expected: Int, actual: Int) {
        for (shift in listOf(0, 8, 16)) {
            val difference = abs((expected shr shift and 0xff) - (actual shr shift and 0xff))
            assertTrue("Expected color ${expected.toUInt().toString(16)}, got ${actual.toUInt().toString(16)}", difference <= 3)
        }
    }

    private fun startFixture(): ComponentActivity {
        val context = instrumentation.targetContext
        // Start the test activity from the shell on devices that restrict background launches.
        val monitor = instrumentation.addMonitor(ComponentActivity::class.java.name, null, false)
        return try {
            instrumentation.uiAutomation.executeShellCommand(
                "am start -W -f 0x10008000 -n ${context.packageName}/androidx.activity.ComponentActivity"
            ).use { java.io.FileInputStream(it.fileDescriptor).readBytes() }
            requireNotNull(instrumentation.waitForMonitorWithTimeout(monitor, 10_000)) as ComponentActivity
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }

    @Test
    fun miniBarSwitchesSongsOnlyAfterAHorizontalDragIsReleased() {
        val activity = startFixture()
        val next = AtomicInteger()
        val previous = AtomicInteger()
        val drag = PlayerCoverDragState()
        val first = Track("first", "First song", "Artist one", "", "", "", sourceUrl = "", imgUrl = "")
        val second = first.copy(id = "second", title = "Second song", artist = "Artist two")
        try {
            instrumentation.runOnMainSync {
                activity.setContent {
                    var current by remember { mutableStateOf(first) }
                    SharedTransitionLayout shared@{
                        CompositionLocalProvider(LocalPlayerCoverDrag provides drag, LocalMiniPlayerCoverVisible provides true,
                            LocalMiniPlayerAdjacentTrack provides { step -> if (step > 0) second else first }) {
                            Box(Modifier.fillMaxSize()) {
                                AnimatedVisibility(true, modifier = Modifier.align(Alignment.BottomCenter)) {
                                    PlayerBar(PlayerState(currentTrack = current), onTogglePlayPause = {},
                                        onSwipeLeft = { next.incrementAndGet(); current = second },
                                        onSwipeRight = { previous.incrementAndGet(); current = first },
                                        sharedTransitionScope = this@shared, animatedVisibilityScope = this)
                                }
                                PlayerCoverDragOverlay(drag)
                            }
                        }
                    }
                }
            }
            instrumentation.waitForIdleSync()
            val origin = IntArray(2)
            var center = Offset.Zero
            instrumentation.runOnMainSync {
                activity.findViewById<View>(android.R.id.content).getLocationOnScreen(origin)
                center = requireNotNull(drag.miniBarAnchor).bounds.center
            }
            val x = center.x + origin[0]
            val y = center.y + origin[1]
            val delta = 95f * activity.resources.displayMetrics.density
            for (direction in listOf(-1, 1)) {
                val down = SystemClock.uptimeMillis()
                sendTouch(down, MotionEvent.ACTION_DOWN, x, y)
                for (step in 1..4) {
                    SystemClock.sleep(16)
                    sendTouch(down, MotionEvent.ACTION_MOVE, x + direction * delta * step / 4, y)
                }
                assertEquals(if (direction < 0) 0 else 1, next.get())
                assertEquals(0, previous.get())
                sendTouch(down, MotionEvent.ACTION_UP, x + direction * delta, y)
                instrumentation.waitForIdleSync()
                assertEquals(1, next.get())
                assertEquals(if (direction < 0) 0 else 1, previous.get())
                SystemClock.sleep(320)
            }
        } finally { instrumentation.runOnMainSync { activity.finish() } }
    }

    private fun checkDrags(style: MiniPlayerBarStyle, softGlass: Boolean = false) {
        val context = instrumentation.targetContext
        val activity = startFixture()
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.MAGENTA)
        }
        val artwork = bitmap.asImageBitmap()
        val drag = PlayerCoverDragState()
        val coverFile = File.createTempFile("player-cover", ".png", context.cacheDir)
        coverFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val track = Track("fixture", "Track", "Artist", "", "", "", sourceUrl = "", imgUrl = Uri.fromFile(coverFile).toString())
        var touchSlop = 0f
        try {
            instrumentation.runOnMainSync {
                activity.setContent {
                    touchSlop = LocalViewConfiguration.current.touchSlop
                    var visible by remember { mutableStateOf(true) }
                    SharedTransitionLayout shared@{
                        val corners = remember { CoverCorners() }
                        CompositionLocalProvider(
                            LocalCoverTransitionScope provides this,
                            LocalCoverCorners provides corners,
                            LocalPlayerCoverDrag provides drag,
                            LocalMiniPlayerCoverVisible provides !visible,
                        ) {
                            val backdrop = rememberLayerBackdrop()
                            val softBackdrop = if (softGlass) rememberSoftGlassLayerBackdrop() else null
                            Box(Modifier.fillMaxSize()) {
                                val capture = if (softBackdrop != null) Modifier.softGlassLayerBackdrop(softBackdrop)
                                    else Modifier.layerBackdrop(backdrop)
                                Box(Modifier.fillMaxSize().then(capture).background(Color.Black))
                                AnimatedVisibility(visible = true, modifier = Modifier.align(Alignment.BottomCenter)) {
                                    PlayerBar(
                                        playerState = PlayerState(currentTrack = track),
                                        onTogglePlayPause = {},
                                        onSwipeUp = { visible = true },
                                        sharedTransitionScope = this@shared,
                                        animatedVisibilityScope = this,
                                        modifier = when {
                                            style == MiniPlayerBarStyle.Normal -> Modifier
                                            softGlass && style == MiniPlayerBarStyle.FloatingCompact ->
                                                Modifier.width(GlassNavigationBarDefaults.Height + FloatingPlayerHorizontalInset * 2)
                                            else -> Modifier.width(220.dp)
                                        },
                                        isFloatingStyle = style != MiniPlayerBarStyle.Normal,
                                        compact = style == MiniPlayerBarStyle.FloatingCompact,
                                        liquidBackdrop = backdrop.takeIf { style != MiniPlayerBarStyle.Normal && !softGlass },
                                        softGlassBackdrop = softBackdrop,
                                    )
                                }
                                SwipeablePlayerSheet(visible, onDismiss = { visible = false }, coverDrag = drag) {
                                    CompositionLocalProvider(LocalCoverVisibilityScope provides this) {
                                        Box(Modifier.fillMaxSize().background(Color.Green), contentAlignment = Alignment.Center) {
                                            PlayerCoverArtwork(
                                                artwork, null, null, Modifier.size(160.dp), 0f, playerCoverKey(track), CornerSize(50),
                                            )
                                        }
                                    }
                                }
                                PlayerCoverDragOverlay(drag)
                            }
                        }
                    }
                }
            }
            val density = activity.resources.displayMetrics.density
            val openWidth = (160 * density).roundToInt()
            val miniWidthDp = when {
                softGlass -> 40
                style == MiniPlayerBarStyle.Normal -> 48
                else -> 44
            }
            val miniWidth = (miniWidthDp * density).roundToInt()
            val opened = awaitCover(timeoutMillis = if (softGlass) 8_000 else 2_000) { abs(it - openWidth) <= 1 }
            val content = activity.findViewById<View>(android.R.id.content)
            val origin = IntArray(2)
            instrumentation.runOnMainSync { content.getLocationOnScreen(origin) }
            val x = origin[0] + content.width / 2f
            val y = origin[1] + content.height / 2f
            val smallDrag = content.height * 0.10f
            val largeDrag = content.height * 0.35f

            var downTime = startDrag(x, y, smallDrag)
            val dragged = awaitCover { it in (miniWidth + 1) until opened }
            sendTouch(downTime, MotionEvent.ACTION_MOVE, x, y + smallDrag / 2)
            awaitCover { it in (dragged + 1) until opened }
            sendTouch(downTime, MotionEvent.ACTION_UP, x, y + smallDrag / 2)
            awaitCover { it == opened }

            downTime = startDrag(x, y, largeDrag)
            awaitCover { it in (miniWidth + 1) until dragged }
            sendTouch(downTime, MotionEvent.ACTION_UP, x, y + largeDrag)
            awaitCover { abs(it - miniWidth) <= 1 }
            awaitPlayerDetached(drag)

            var barTop = 0f
            var barY = 0f
            instrumentation.runOnMainSync {
                val bounds = requireNotNull(drag.miniBarAnchor).bounds
                if (softGlass) {
                    assertEquals(GlassNavigationBarDefaults.Height.value * density, bounds.height, 1f)
                    if (style == MiniPlayerBarStyle.FloatingCompact) {
                        assertEquals(bounds.height, bounds.width, 1f)
                    }
                }
                barTop = bounds.top
                barY = origin[1] + bounds.center.y
            }
            val firstDrag = 40f * density
            val travelRange = if (style == MiniPlayerBarStyle.FloatingExpanded) barY - origin[1] - touchSlop else barTop
            fun sheetTop(fingerTravel: Float): Float = barTop * (1f - playerSheetTravelFraction(fingerTravel - touchSlop, travelRange))
            downTime = startDrag(x, barY, -firstDrag)
            awaitSheetTop(sheetTop(firstDrag), density * 2, drag)
            sendTouch(downTime, MotionEvent.ACTION_MOVE, x, barY - smallDrag)
            val preview = awaitCover { it in (miniWidth + 1) until opened }
            awaitSheetTop(sheetTop(smallDrag), density * 2, drag)
            val reverseY = barY - 12f * density
            sendTouch(downTime, MotionEvent.ACTION_MOVE, x, reverseY)
            awaitCover { it in (miniWidth + 1) until preview }
            awaitSheetTop(sheetTop(barY - reverseY), density * 2, drag)
            SystemClock.sleep(120)
            sendTouch(downTime, MotionEvent.ACTION_UP, x, reverseY)
            awaitCover { abs(it - miniWidth) <= 1 }
            awaitPlayerDetached(drag)

            downTime = startDrag(x, barY, -largeDrag)
            awaitCover { it in (preview + 1) until opened }
            SystemClock.sleep(120)
            sendTouch(downTime, MotionEvent.ACTION_UP, x, barY - largeDrag)
            awaitCover { abs(it - opened) <= 1 }
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
            coverFile.delete()
        }
    }

    private fun startDrag(x: Float, y: Float, distance: Float): Long {
        val downTime = SystemClock.uptimeMillis()
        sendTouch(downTime, MotionEvent.ACTION_DOWN, x, y)
        for (step in 1..4) {
            SystemClock.sleep(16)
            sendTouch(downTime, MotionEvent.ACTION_MOVE, x, y + distance * step / 4)
        }
        return downTime
    }

    private fun sendTouch(downTime: Long, action: Int, x: Float, y: Float) {
        val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
        try {
            instrumentation.sendPointerSync(event)
        } finally {
            event.recycle()
        }
    }

    private fun awaitSheetTop(expected: Float, tolerance: Float, drag: PlayerCoverDragState) {
        val deadline = SystemClock.uptimeMillis() + 2_000L
        var top = Float.NaN
        do {
            SystemClock.sleep(32)
            instrumentation.runOnMainSync {
                val overlay = drag.overlayCoordinates
                val sheet = drag.sheetContentCoordinates
                if (overlay?.isAttached == true && sheet?.isAttached == true) top = overlay.localPositionOf(sheet, Offset.Zero).y
            }
            if (abs(top - expected) <= tolerance) return
        } while (SystemClock.uptimeMillis() < deadline)
        assertTrue("Expected the sheet top at $expected, found $top (opening=${drag.isOpening}, progress=${drag.progress})", abs(top - expected) <= tolerance)
    }

    private fun awaitPlayerDetached(drag: PlayerCoverDragState) {
        val deadline = SystemClock.uptimeMillis() + 2_000L
        var attached = true
        do {
            instrumentation.runOnMainSync { attached = drag.sheetCoordinates?.isAttached == true }
            if (!attached) return
            SystemClock.sleep(32)
        } while (SystemClock.uptimeMillis() < deadline)
        assertTrue("The playback page should be detached", !attached)
    }

    private fun awaitCover(timeoutMillis: Long = 2_000L, matches: (Int) -> Boolean): Int {
        val deadline = SystemClock.uptimeMillis() + timeoutMillis
        var width: Int
        do {
            SystemClock.sleep(32)
            width = coverWidth()
            if (matches(width)) return width
        } while (SystemClock.uptimeMillis() < deadline)
        assertTrue("Unexpected cover width: $width", matches(width))
        return width
    }

    private fun awaitThumbnail(description: String = "at rest", matches: (Rect) -> Boolean): Rect {
        val deadline = SystemClock.uptimeMillis() + 2_000L
        var bounds: Rect
        do {
            SystemClock.sleep(32)
            val screenshot = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
            val width = screenshot.width
            val height = screenshot.height
            val pixels = IntArray(width * height)
            screenshot.getPixels(pixels, 0, width, 0, 0, width, height)
            screenshot.recycle()
            var left = width
            var top = height
            var right = -1
            var bottom = -1
            for (index in pixels.indices) {
                val color = pixels[index]
                val red = android.graphics.Color.red(color)
                val blue = android.graphics.Color.blue(color)
                val green = android.graphics.Color.green(color)
                if (minOf(red, blue) - green < 100 || abs(red - blue) > 40) continue
                val x = index % width
                val y = index / width
                left = minOf(left, x)
                top = minOf(top, y)
                right = maxOf(right, x)
                bottom = maxOf(bottom, y)
            }
            bounds = if (right >= 0) Rect(left.toFloat(), top.toFloat(), right + 1f, bottom + 1f) else Rect.Zero
            if (matches(bounds)) return bounds
        } while (SystemClock.uptimeMillis() < deadline)
        assertTrue("Unexpected thumbnail bounds $description: $bounds", matches(bounds))
        return bounds
    }

    private fun coverWidth(): Int {
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        bitmap.recycle()
        var left = width
        var right = -1
        for (index in pixels.indices) {
            if (pixels[index] == android.graphics.Color.MAGENTA) {
                val x = index % width
                left = minOf(left, x)
                right = maxOf(right, x)
            }
        }
        return (right - left + 1).coerceAtLeast(0)
    }
}
