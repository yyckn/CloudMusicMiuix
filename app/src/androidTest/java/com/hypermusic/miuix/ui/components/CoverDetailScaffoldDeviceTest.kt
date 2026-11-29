package com.hypermusic.miuix.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hypermusic.miuix.ui.theme.LocalEnableBlur
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import top.yukonga.miuix.kmp.theme.MiuixTheme

@RunWith(AndroidJUnit4::class)
class CoverDetailScaffoldDeviceTest {
    @Test fun coverIsLoadedOnceAndBackgroundMovesAcrossListItemBoundaries() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        assumeTrue(context.packageName.endsWith(".platformtest"))
        val automation = instrumentation.uiAutomation
        val coverColor = android.graphics.Color.MAGENTA
        val bitmap = Bitmap.createBitmap(64, 256, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(coverColor)
        val coverBytes = ByteArrayOutputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            it.toByteArray()
        }
        bitmap.recycle()
        automation.executeShellCommand("am start -W -n ${context.packageName}/androidx.activity.ComponentActivity")
            .use { java.io.FileInputStream(it.fileDescriptor).readBytes() }
        val activity = instrumentation.startActivitySync(Intent(context, ComponentActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as ComponentActivity
        val server = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
        val requests = AtomicInteger()
        val serverThread = thread(isDaemon = true, name = "Detail cover fixture") {
            while (true) {
                val client = try { server.accept() } catch (_: java.net.SocketException) { break }
                client.use { socket ->
                    socket.soTimeout = 3000
                    val reader = socket.getInputStream().bufferedReader()
                    if (reader.readLine()?.startsWith("GET ") == true) {
                        while (!reader.readLine().isNullOrEmpty()) { }
                        requests.incrementAndGet()
                        socket.getOutputStream().apply {
                            write(("HTTP/1.1 200 OK\r\nContent-Type: image/png\r\nContent-Length: ${coverBytes.size}\r\n" +
                                "Connection: close\r\nCache-Control: no-store\r\n\r\n").toByteArray())
                            write(coverBytes)
                        }
                    }
                }
            }
        }
        val coverUrl = "http://127.0.0.1:${server.localPort}/${UUID.randomUUID()}.png"
        val scrollRequested = mutableStateOf(false)
        var scrollCompleted = false
        var surface = 0
        fun similar(actual: Int, expected: Int): Boolean = (0..2).all { channel ->
            val offset = channel * 8
            kotlin.math.abs((actual shr offset and 255) - (expected shr offset and 255)) <= 12
        }
        fun mixedColor(opacity: Float) = (0..2).fold(0xFF000000.toInt()) { color, channel ->
            val offset = channel * 8
            val background = surface shr offset and 255
            val foreground = coverColor shr offset and 255
            color or ((background + (foreground - background) * opacity).toInt() shl offset)
        }
        fun assertCover(scrollPx: Int) {
            val deadline = SystemClock.uptimeMillis() + 4000
            do {
                val screenshot = automation.takeScreenshot() ?: continue
                val x = screenshot.width / 3
                val height = screenshot.height
                val fadePx = (96 * activity.resources.displayMetrics.density).toInt()
                val headerCenter = (32 * activity.resources.displayMetrics.density).toInt()
                val coverBottom = height / 2 - scrollPx
                val correct = similar(screenshot.getPixel(x, 4), mixedColor(0.35f)) &&
                    similar(screenshot.getPixel(x, height / 12), mixedColor(0.35f)) &&
                    similar(screenshot.getPixel(screenshot.width - 8, coverBottom - fadePx), mixedColor(0.35f)) &&
                    similar(screenshot.getPixel(x, coverBottom - fadePx / 2), mixedColor(0.175f)) &&
                    similar(screenshot.getPixel(x, coverBottom - 2), surface) &&
                    similar(screenshot.getPixel(x, coverBottom + 4), surface) &&
                    similar(screenshot.getPixel(screenshot.width - headerCenter, headerCenter), coverColor)
                screenshot.recycle()
                if (correct) return
                SystemClock.sleep(100)
            } while (SystemClock.uptimeMillis() < deadline)
            error("Expected the cover and its 96 dp fade to move up by $scrollPx px")
        }
        try {
            instrumentation.runOnMainSync {
                WindowCompat.setDecorFitsSystemWindows(activity.window, false)
                activity.setContent {
                    MiuixTheme {
                        surface = MiuixTheme.colorScheme.surface.toArgb()
                        CompositionLocalProvider(LocalEnableBlur provides false) {
                            val listState = rememberLazyListState()
                            val offset = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.roundToPx() }
                            CoverDetailScaffold(
                                coverUrl,
                                listState = listState,
                                topBar = { _, color, cover ->
                                    Box(Modifier.fillMaxWidth().height(72.dp).background(color)) {
                                        Image(cover, null, Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 16.dp).size(32.dp))
                                    }
                                },
                                floatingActionButton = {},
                            ) { _, cover ->
                                LaunchedEffect(scrollRequested.value) {
                                    if (scrollRequested.value) {
                                        listState.scrollToItem(1, offset)
                                        scrollCompleted = listState.firstVisibleItemIndex == 1
                                    }
                                }
                                LazyColumn(state = listState) {
                                    item { Box(Modifier.height(48.dp)) { Image(cover, null, Modifier.size(32.dp)) } }
                                    items(40) { Box(Modifier.height(64.dp)) }
                                }
                            }
                        }
                    }
                }
            }
            assertCover(0)
            instrumentation.runOnMainSync { scrollRequested.value = true }
            val deadline = SystemClock.uptimeMillis() + 3000
            var scrolled = false
            do {
                instrumentation.runOnMainSync { scrolled = scrollCompleted }
                if (!scrolled) SystemClock.sleep(16)
            } while (!scrolled && SystemClock.uptimeMillis() < deadline)
            assertTrue(scrolled)
            val density = activity.resources.displayMetrics.density
            assertCover(kotlin.math.round(48 * density).toInt() + kotlin.math.round(16 * density).toInt())
            assertEquals(1, requests.get())
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
            server.close()
            serverThread.join(1000)
        }
    }
}
