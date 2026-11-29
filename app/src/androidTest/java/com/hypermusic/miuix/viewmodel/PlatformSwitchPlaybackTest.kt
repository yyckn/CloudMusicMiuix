package com.hypermusic.miuix.viewmodel

import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.Gson
import com.hypermusic.miuix.data.api.MusicPlatform
import com.hypermusic.miuix.data.api.PlatformManager
import com.hypermusic.miuix.data.model.Track
import com.hypermusic.miuix.ui.theme.OnboardingSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlatformSwitchPlaybackTest {
    @Test fun qishuiSwitchRestoresItsOwnTrackOrShowsAnEmptyPlayer() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        assumeTrue("Requires a disposable test application ID", context.packageName.endsWith(".platformtest"))
        val prefs = context.getSharedPreferences("player_prefs", 0)
        fun seed(platform: MusicPlatform, title: String) {
            val track = Track(id = "test_${platform.storageKey}", title = title, artist = "测试歌手", artistId = "",
                album = "", albumId = "", source = platform.trackSource, sourceUrl = "", imgUrl = "")
            val snapshot = PlatformPlaybackSnapshot(track = track, playlist = listOf(track), position = 4200)
            prefs.edit().putString("playback_snapshot_${platform.storageKey}", Gson().toJson(snapshot)).commit()
        }
        instrumentation.runOnMainSync {
            PlatformManager.select(MusicPlatform.QQ)
            context.getSharedPreferences("onboarding", 0).edit().putBoolean("completed", true).commit()
            OnboardingSettings.init(context)
            seed(MusicPlatform.QQ, "QQ 切换测试歌曲")
            prefs.edit().remove("playback_snapshot_qishui").commit()
        }
        val automation = instrumentation.uiAutomation
        fun find(node: AccessibilityNodeInfo?, label: String): AccessibilityNodeInfo? {
            if (node == null) return null
            if (node.isVisibleToUser && (node.text?.toString() == label || node.contentDescription?.toString() == label)) return node
            for (i in 0 until node.childCount) find(node.getChild(i), label)?.let { return it }
            return null
        }
        fun node(label: String) = find(automation.rootInActiveWindow, label)
        fun waitFor(label: String, visible: Boolean = true) {
            val deadline = SystemClock.uptimeMillis() + 8_000
            while ((node(label) != null) != visible && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(100)
            assertEquals("Visibility of $label", visible, node(label) != null)
        }
        automation.executeShellCommand("am start -W -n ${context.packageName}/com.hypermusic.miuix.MainActivity")
            .use { java.io.FileInputStream(it.fileDescriptor).bufferedReader().readText() }
        run {
            fun click(label: String) {
                waitFor(label)
                var item = node(label)
                while (item != null && !item.isClickable) item = item.parent
                assertTrue("Click $label", item?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true)
            }
            fun switch(title: String) {
                click("切换音乐平台")
                click(title)
            }
            waitFor("QQ 切换测试歌曲")
            switch("汽水音乐")
            waitFor("QQ 切换测试歌曲", visible = false)
            instrumentation.runOnMainSync { assertEquals(MusicPlatform.QISHUI, PlatformManager.current) }
            switch("QQ音乐")
            waitFor("QQ 切换测试歌曲")
            seed(MusicPlatform.QISHUI, "汽水切换测试歌曲")
            switch("汽水音乐")
            waitFor("汽水切换测试歌曲")
        }
    }
}
