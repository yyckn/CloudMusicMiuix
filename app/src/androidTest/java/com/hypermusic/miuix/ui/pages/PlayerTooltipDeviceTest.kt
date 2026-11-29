package com.hypermusic.miuix.ui.pages

import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.accessibilityservice.AccessibilityServiceInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import top.yukonga.miuix.kmp.theme.MiuixTheme

@RunWith(AndroidJUnit4::class)
class PlayerTooltipDeviceTest {
    @Test fun modeClickAndMouseHoverShowTooltipsByControls() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        assumeTrue(context.packageName.endsWith(".platformtest"))
        val automation = instrumentation.uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        }
        automation.executeShellCommand("am start -W -n ${context.packageName}/androidx.activity.ComponentActivity")
            .use { java.io.FileInputStream(it.fileDescriptor).readBytes() }
        val activity = instrumentation.startActivitySync(Intent(context, ComponentActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as ComponentActivity
        fun find(node: AccessibilityNodeInfo?, label: String, byText: Boolean): Rect? {
            if (node == null) return null
            val name = if (byText) node.text else node.contentDescription
            if (node.isVisibleToUser && name?.toString() == label) return Rect().also(node::getBoundsInScreen)
            for (index in 0 until node.childCount) find(node.getChild(index), label, byText)?.let { return it }
            return null
        }
        fun await(label: String, byText: Boolean): Rect {
            val deadline = SystemClock.uptimeMillis() + 3500
            do {
                automation.windows.firstNotNullOfOrNull { find(it.root, label, byText) }?.let { return it }
                SystemClock.sleep(50)
            } while (SystemClock.uptimeMillis() < deadline)
            error("No visible ${if (byText) "tooltip" else "button"}: $label")
        }
        fun mouseHover(x: Int, y: Int) {
            val now = SystemClock.uptimeMillis()
            val pointer = MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_MOUSE }
            val coords = MotionEvent.PointerCoords().apply { this.x = x.toFloat(); this.y = y.toFloat() }
            val event = MotionEvent.obtain(now, now, MotionEvent.ACTION_HOVER_MOVE, 1, arrayOf(pointer), arrayOf(coords),
                0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0)
            try {
                assertTrue(automation.injectInputEvent(event, true))
            } finally {
                event.recycle()
            }
        }
        fun tap(button: Rect) {
            automation.executeShellCommand("input tap ${button.centerX()} ${button.centerY()}")
                .use { java.io.FileInputStream(it.fileDescriptor).readBytes() }
        }
        try {
            instrumentation.runOnMainSync {
                activity.setContent {
                    MiuixTheme {
                        var mode by remember { mutableIntStateOf(0) }
                        var lyrics by remember { mutableStateOf(false) }
                        var liked by remember { mutableStateOf(false) }
                        var playing by remember { mutableStateOf(false) }
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(verticalArrangement = Arrangement.spacedBy(60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Row {
                                    PlayerPlayModeButton(mode, Color.Black, locked = false) { mode = (mode + 1) % 3 }
                                    PlayerLyricsButton(lyrics, Color.Black) { lyrics = !lyrics }
                                    PlayerPlaylistButton(Color.Black, locked = false) {}
                                    PlayerFavoriteButton(liked, Color.Black) { liked = !liked }
                                    PlayerMoreButton(Color.Black) {}
                                    PlayerCommentButton(Color.Black) {}
                                }
                                Row {
                                    PlayerSkipButton(Color.Black, locked = false, forward = false) {}
                                    PlayerPlaybackButton(playing, Color.Black) { playing = !playing }
                                    PlayerSkipButton(Color.Black, locked = false, forward = true) {}
                                    PlayerCloseButton(Color.Black) {}
                                    PlayerShareButton(Color.Black) {}
                                    PlayerOutputButton(Color.Black) {}
                                }
                            }
                        }
                    }
                }
            }
            var modeLabel = "顺序播放"
            for (nextLabel in listOf("随机播放", "单曲循环", "顺序播放")) {
                val button = await(modeLabel, byText = false)
                tap(button)
                await(nextLabel, byText = false)
                assertTrue(await(nextLabel, byText = true).bottom <= button.top)
                modeLabel = nextLabel
            }
            val upperTooltips = listOf("显示歌词", "播放列表", "喜欢", "更多", "评论", "顺序播放",
                "上一首", "播放", "下一首", "关闭", "分享")
            for (label in upperTooltips) {
                val button = await(label, byText = false)
                mouseHover(button.centerX(), button.centerY())
                assertTrue(await(label, byText = true).bottom <= button.top)
            }
            val output = await("音频投放", byText = false)
            mouseHover(output.centerX(), output.centerY())
            assertTrue(await("音频投放", byText = true).top >= output.bottom)
            for ((before, after) in listOf("显示歌词" to "隐藏歌词", "喜欢" to "取消喜欢", "播放" to "暂停")) {
                tap(await(before, byText = false))
                val button = await(after, byText = false)
                mouseHover(button.centerX(), button.centerY())
                assertTrue(await(after, byText = true).bottom <= button.top)
            }
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }
}
