package com.hypermusic.miuix.ui.components

import android.os.SystemClock
import android.graphics.Color as PixelColor
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.material.LocalSoftGlassEnabled
import top.yukonga.miuix.kmp.theme.MiuixTheme

class ContourTabRowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun gaussianTabsSelectByDragging() = checkSelection(softGlass = false)

    @Test fun glassTabsSelectByDragging() = checkSelection(softGlass = true)

    @Test fun gaussianTabRespondsWhileHeld() = checkPress(softGlass = false)

    @Test fun glassTabRespondsWhileHeld() = checkPress(softGlass = true)

    @Test fun overflowingTabsScrollAndReboundWithoutChangingSelection() {
        val state = LazyListState()
        val selected = mutableIntStateOf(0)
        withTabs(false) { modifier ->
            TabRowWithContour(
                List(8) { "Tab $it" }, selected.intValue, { selected.intValue = it }, modifier,
                colors = TabRowDefaults.tabRowColors(selectedBackgroundColor = Color.Magenta),
                listState = state,
            )
        }.use { fixture ->
            fixture.awaitIndicatorAtStart()
            fixture.swipe(from = 0.15f, to = 0.8f, beforeRelease = {
                assertFalse("The first tab should stretch away from the edge", fixture.indicatorAtStart())
            })
            fixture.awaitIndicatorAtStart()
            fixture.swipe(from = 0.86f, to = 0.12f)
            instrumentation.runOnMainSync {
                assertTrue(state.firstVisibleItemIndex > 0)
                assertEquals(0, selected.intValue)
            }
        }
    }

    private fun checkSelection(softGlass: Boolean) {
        val selected = mutableIntStateOf(0)
        withTabs(softGlass) { modifier ->
            TabRowWithContour(listOf("First", "Second"), selected.intValue, { selected.intValue = it }, modifier)
        }.use { fixture ->
            fixture.swipe(from = 0.2f, to = 0.8f)
            instrumentation.runOnMainSync { assertEquals(1, selected.intValue) }
            fixture.swipe(from = 0.8f, to = 0.2f, finish = MotionEvent.ACTION_CANCEL)
            instrumentation.runOnMainSync { assertEquals(1, selected.intValue) }
            fixture.swipe(from = 0.8f, to = 0.2f)
            instrumentation.runOnMainSync { assertEquals(0, selected.intValue) }
            fixture.swipe(from = 0.8f, to = 0.8f, steps = 0)
            instrumentation.runOnMainSync { assertEquals(1, selected.intValue) }
        }
    }

    private fun checkPress(softGlass: Boolean) {
        val selected = mutableIntStateOf(0)
        withTabs(softGlass) { modifier ->
            TabRowWithContour(listOf("First", "Second"), selected.intValue, { selected.intValue = it }, modifier)
        }.use { fixture ->
            SystemClock.sleep(350)
            val resting = fixture.pixelAt(0.12f)
            fixture.swipe(from = 0.2f, to = 0.2f, steps = 0, beforeRelease = {
                fixture.awaitPixel(0.12f, "held, resting color $resting") { colorDifference(resting, it) >= 6 }
                instrumentation.runOnMainSync { assertEquals(0, selected.intValue) }
            })
            fixture.awaitPixel(0.12f, "released, resting color $resting") { colorDifference(resting, it) <= 3 }
        }
    }

    private fun colorDifference(first: Int, second: Int): Int = maxOf(
        kotlin.math.abs(PixelColor.red(first) - PixelColor.red(second)),
        kotlin.math.abs(PixelColor.green(first) - PixelColor.green(second)),
        kotlin.math.abs(PixelColor.blue(first) - PixelColor.blue(second)),
    )

    private fun withTabs(softGlass: Boolean, content: @Composable (Modifier) -> Unit): Fixture {
        val monitor = instrumentation.addMonitor(ComponentActivity::class.java.name, null, false)
        val activity = try {
            val packageName = instrumentation.targetContext.packageName
            instrumentation.uiAutomation.executeShellCommand(
                "am start -W -f 0x10008000 -n $packageName/androidx.activity.ComponentActivity"
            ).use { java.io.FileInputStream(it.fileDescriptor).readBytes() }
            requireNotNull(instrumentation.waitForMonitorWithTimeout(monitor, 10_000)) as ComponentActivity
        } finally {
            instrumentation.removeMonitor(monitor)
        }
        return Fixture(activity, softGlass, content)
    }

    private inner class Fixture(
        private val activity: ComponentActivity,
        softGlass: Boolean,
        content: @Composable (Modifier) -> Unit,
    ) : AutoCloseable {
        private var bounds = Rect.Zero

        init {
            instrumentation.runOnMainSync {
                activity.setContent {
                    MiuixTheme {
                        CompositionLocalProvider(LocalSoftGlassEnabled provides softGlass) {
                            Box(Modifier.padding(start = 24.dp, top = 96.dp).width(260.dp)) {
                                content(Modifier.onGloballyPositioned { bounds = it.boundsInRoot() })
                            }
                        }
                    }
                }
            }
            val deadline = SystemClock.uptimeMillis() + 3_000
            do {
                instrumentation.waitForIdleSync()
                var ready = false
                instrumentation.runOnMainSync { ready = bounds.width > 0f && activity.hasWindowFocus() }
                if (ready) break
                SystemClock.sleep(32)
            } while (SystemClock.uptimeMillis() < deadline)
        }

        private fun trackOnScreen(): Rect {
            var track = Rect.Zero
            instrumentation.runOnMainSync {
                val origin = IntArray(2)
                activity.findViewById<View>(android.R.id.content).getLocationOnScreen(origin)
                track = bounds.translate(origin[0].toFloat(), origin[1].toFloat())
            }
            assertTrue("Tab row must be laid out", track.width > 0f)
            return track
        }

        fun indicatorAtStart(): Boolean {
            val pixel = pixelAt(0.065f)
            return PixelColor.red(pixel) > 200 && PixelColor.blue(pixel) > 200 && PixelColor.green(pixel) < 60
        }

        fun pixelAt(fraction: Float): Int {
            val track = trackOnScreen()
            val screenshot = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
            return try {
                screenshot.getPixel((track.left + track.width * fraction).toInt(), track.center.y.toInt())
            } finally {
                screenshot.recycle()
            }
        }

        fun awaitPixel(fraction: Float, state: String, matches: (Int) -> Boolean) {
            val deadline = SystemClock.uptimeMillis() + 2_000
            do {
                if (matches(pixelAt(fraction))) return
                SystemClock.sleep(32)
            } while (SystemClock.uptimeMillis() < deadline)
            val pixel = pixelAt(fraction)
            assertTrue("Unexpected tab color $pixel when $state", matches(pixel))
        }

        fun awaitIndicatorAtStart() {
            val deadline = SystemClock.uptimeMillis() + 2_000
            do {
                if (indicatorAtStart()) return
                SystemClock.sleep(32)
            } while (SystemClock.uptimeMillis() < deadline)
            assertTrue("The indicator should return to the starting edge", indicatorAtStart())
        }

        fun swipe(from: Float, to: Float, steps: Int = 10, finish: Int = MotionEvent.ACTION_UP, beforeRelease: (() -> Unit)? = null) {
            val track = trackOnScreen()
            val downTime = SystemClock.uptimeMillis()
            fun send(action: Int, fraction: Float) {
                val event = MotionEvent.obtain(
                    downTime, SystemClock.uptimeMillis(), action,
                    track.left + track.width * fraction, track.center.y, 0,
                )
                try {
                    instrumentation.sendPointerSync(event)
                } finally {
                    event.recycle()
                }
            }
            send(MotionEvent.ACTION_DOWN, from)
            for (step in 1..steps) {
                SystemClock.sleep(18)
                send(MotionEvent.ACTION_MOVE, from + (to - from) * step / steps)
            }
            try {
                beforeRelease?.invoke()
            } finally {
                send(finish, to)
            }
            instrumentation.waitForIdleSync()
        }

        override fun close() = instrumentation.runOnMainSync { activity.finish() }
    }
}
