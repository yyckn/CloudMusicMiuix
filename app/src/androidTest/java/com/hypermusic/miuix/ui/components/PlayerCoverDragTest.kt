package com.hypermusic.miuix.ui.components

import android.content.Intent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.hypermusic.miuix.data.model.Track
import com.hypermusic.miuix.ui.pages.PlayerCoverArtwork
import com.hypermusic.miuix.ui.pages.PlayerCoverDragOverlay
import com.hypermusic.miuix.viewmodel.PlayerState
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

class PlayerCoverDragTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun coverFollowsOpeningAndClosingDragsBeforeRelease() {
        val context = instrumentation.targetContext
        // Start the test activity from the shell on devices that restrict background launches.
        instrumentation.uiAutomation.executeShellCommand(
            "am start -W -n ${context.packageName}/androidx.activity.ComponentActivity"
        ).use { java.io.FileInputStream(it.fileDescriptor).readBytes() }
        val activity = instrumentation.startActivitySync(
            Intent(context, ComponentActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ) as ComponentActivity
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.MAGENTA)
        }
        val artwork = bitmap.asImageBitmap()
        val drag = PlayerCoverDragState()
        val coverFile = File.createTempFile("player-cover", ".png", context.cacheDir)
        coverFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val track = Track("fixture", "Track", "Artist", "", "", "", sourceUrl = "", imgUrl = Uri.fromFile(coverFile).toString())
        try {
            instrumentation.runOnMainSync {
                activity.setContent {
                    var visible by remember { mutableStateOf(true) }
                    SharedTransitionLayout shared@{
                        val corners = remember { CoverCorners() }
                        CompositionLocalProvider(
                            LocalCoverTransitionScope provides this,
                            LocalCoverCorners provides corners,
                            LocalPlayerCoverDrag provides drag,
                            LocalMiniPlayerCoverVisible provides !visible,
                        ) {
                            Box(Modifier.fillMaxSize().background(Color.Black)) {
                                AnimatedVisibility(visible = true, modifier = Modifier.align(Alignment.BottomCenter)) {
                                    PlayerBar(
                                        playerState = PlayerState(currentTrack = track),
                                        onTogglePlayPause = {},
                                        onSwipeUp = { visible = true },
                                        sharedTransitionScope = this@shared,
                                        animatedVisibilityScope = this,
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
            val miniWidth = (48 * density).roundToInt()
            val opened = awaitCover { abs(it - openWidth) <= 1 }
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

            val bottom = origin[1] + content.height
            val barY = bottom - 55f * density
            val beforeCatch = 40f * density
            downTime = startDrag(x, barY, -beforeCatch)
            awaitSheetTop(x.roundToInt(), bottom - 2 * beforeCatch, density * 2, drag)
            sendTouch(downTime, MotionEvent.ACTION_MOVE, x, barY - smallDrag)
            val preview = awaitCover { it in (miniWidth + 1) until opened }
            awaitSheetTop(x.roundToInt(), barY - smallDrag, density * 2, drag)
            val reverseY = barY - 12f * density
            sendTouch(downTime, MotionEvent.ACTION_MOVE, x, reverseY)
            awaitCover { it in (miniWidth + 1) until preview }
            awaitSheetTop(x.roundToInt(), reverseY, density * 2, drag)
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

    private fun awaitSheetTop(x: Int, expected: Float, tolerance: Float, drag: PlayerCoverDragState) {
        val deadline = SystemClock.uptimeMillis() + 2_000L
        var top: Int
        do {
            SystemClock.sleep(32)
            val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
            top = (0 until bitmap.height).firstOrNull {
                val color = bitmap.getPixel(x, it)
                android.graphics.Color.green(color) > 160 && android.graphics.Color.red(color) < 80 &&
                    android.graphics.Color.blue(color) < 80
            } ?: -1
            bitmap.recycle()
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

    private fun awaitCover(matches: (Int) -> Boolean): Int {
        val deadline = SystemClock.uptimeMillis() + 2_000L
        var width: Int
        do {
            SystemClock.sleep(32)
            width = coverWidth()
            if (matches(width)) return width
        } while (SystemClock.uptimeMillis() < deadline)
        assertTrue("Unexpected cover width: $width", matches(width))
        return width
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
