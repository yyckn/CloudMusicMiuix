package com.hypermusic.miuix.ui.pages

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsOwner
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.test.platform.app.InstrumentationRegistry
import com.hypermusic.miuix.data.download.DownloadEntry
import com.hypermusic.miuix.data.download.Downloads
import com.hypermusic.miuix.data.model.AlbumInfo
import com.hypermusic.miuix.data.model.RecommendPlaylist
import com.hypermusic.miuix.data.model.Track
import com.hypermusic.miuix.viewmodel.RecommendState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.material.SoftGlassTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import java.util.UUID
import kotlin.math.abs

class CollectionPageDeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun tabsFilterContentAndStayPinnedAfterTheTitleCollapses() {
        val context = instrumentation.targetContext
        val monitor = instrumentation.addMonitor(ComponentActivity::class.java.name, null, false)
        val activity = try {
            instrumentation.uiAutomation.executeShellCommand(
                "am start -W -f 0x10008000 -n ${context.packageName}/androidx.activity.ComponentActivity"
            ).use { java.io.FileInputStream(it.fileDescriptor).readBytes() }
            requireNotNull(instrumentation.waitForMonitorWithTimeout(monitor, 10_000)) as ComponentActivity
        } finally {
            instrumentation.removeMonitor(monitor)
        }
        val audio = File.createTempFile("collection-fixture", ".mp3", context.cacheDir).apply { writeBytes(byteArrayOf(1)) }
        val songId = UUID.randomUUID().toString()
        var downloadId: String? = null
        try {
            val track = Track(songId, "本地测试歌曲", "测试歌手", "", "", "", imgUrl = "", sourceUrl = "")
            val library = RecommendState(
                userPlaylists = listOf(RecommendPlaylist("liked", "喜欢的音乐", "")) +
                    List(48) { RecommendPlaylist("list-$it", "测试歌单 $it", "") },
                userAlbums = listOf(AlbumInfo(id = 1, name = "测试专辑")),
            )
            instrumentation.runOnMainSync {
                Downloads.init(context)
                context.filesDir.resolve("downloads").mkdirs()
                assertTrue(Downloads.restoreCompleted(DownloadEntry(songId, track, 0, null), audio, emptyMap(), "mp3"))
                downloadId = Downloads.entries.first { it.track.id == songId }.id
                activity.setContent {
                    MiuixTheme {
                        SoftGlassTheme(enabled = true, isDark = false) {
                            PlaylistPage(library, onPlaylistClick = { _, _, _ -> }, onRefresh = {}, isLoggedIn = true)
                        }
                    }
                }
            }
            awaitMain { activity.hasWindowFocus() && activity.tab("全部") != null }
            instrumentation.runOnMainSync {
                val nodes = activity.nodes()
                assertTrue(nodes.any { it.hasText("个人收藏") })
                val cloud = nodes.first { it.hasText("音乐云盘") }
                val local = nodes.first { it.hasText("本地音乐") }
                assertTrue(local.boundsInRoot.top > cloud.boundsInRoot.top)
            }
            clickTab(activity, "收藏")
            awaitMain { activity.nodes().any { it.hasText("本地音乐") } }
            instrumentation.runOnMainSync {
                val nodes = activity.nodes()
                assertFalse(nodes.any { it.hasText("个人收藏") })
                assertFalse(nodes.any { it.hasText("测试歌单 0") })
            }
            clickTab(activity, "专辑")
            awaitMain { activity.nodes().any { it.hasText("测试专辑") } }
            instrumentation.runOnMainSync { assertFalse(activity.nodes().any { it.hasText("本地音乐") }) }
            clickTab(activity, "歌单")
            awaitMain { activity.nodes().any { it.hasText("测试歌单 0") } }
            val expandedY = tabTop(activity)
            swipeUp(activity)
            awaitMain { (activity.tab("全部")?.boundsInRoot?.top ?: expandedY) < expandedY - 20f }
            val collapsedY = tabTop(activity)
            swipeUp(activity)
            assertTrue("The tabs stay under the collapsed app bar", abs(tabTop(activity) - collapsedY) <= 1f)
            instrumentation.runOnMainSync { assertEquals(true, activity.tab("歌单")?.config?.getOrNull(SemanticsProperties.Selected)) }
        } finally {
            instrumentation.runOnMainSync {
                activity.finish()
                downloadId?.let { Downloads.remove(it) }
            }
            audio.delete()
        }
    }

    private fun ComponentActivity.nodes(): List<SemanticsNode> = buildList {
        fun read(node: SemanticsNode) { add(node); node.children.forEach(::read) }
        fun visit(view: View) {
            val owner = view.javaClass.methods.firstOrNull { it.name == "getSemanticsOwner" }?.invoke(view) as? SemanticsOwner
            if (owner != null) read(owner.rootSemanticsNode)
            if (view is ViewGroup) for (index in 0 until view.childCount) visit(view.getChildAt(index))
        }
        visit(window.decorView)
    }

    private fun SemanticsNode.hasText(text: String): Boolean =
        config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true

    private fun ComponentActivity.tab(label: String): SemanticsNode? = nodes().firstNotNullOfOrNull { node ->
        if (!node.hasText(label)) return@firstNotNullOfOrNull null
        generateSequence(node) { it.parent }.firstOrNull { it.config.getOrNull(SemanticsProperties.Selected) != null }
    }

    private fun clickTab(activity: ComponentActivity, label: String) {
        instrumentation.runOnMainSync {
            assertTrue(requireNotNull(activity.tab(label)).config[SemanticsActions.OnClick].action!!.invoke())
        }
    }

    private fun tabTop(activity: ComponentActivity): Float {
        var y = 0f
        instrumentation.runOnMainSync { y = requireNotNull(activity.tab("全部")).boundsInRoot.top }
        return y
    }

    private fun swipeUp(activity: ComponentActivity) {
        val view = activity.findViewById<View>(android.R.id.content)
        val origin = IntArray(2)
        instrumentation.runOnMainSync { view.getLocationOnScreen(origin) }
        val downTime = SystemClock.uptimeMillis()
        val x = origin[0] + view.width * 0.45f
        val y = origin[1] + view.height * 0.72f
        val travel = view.height * 0.35f
        for (step in 0..13) {
            val action = when (step) { 0 -> MotionEvent.ACTION_DOWN; 13 -> MotionEvent.ACTION_UP; else -> MotionEvent.ACTION_MOVE }
            val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y - travel * step / 13f, 0)
            try { instrumentation.sendPointerSync(event) } finally { event.recycle() }
            SystemClock.sleep(18)
        }
        SystemClock.sleep(350)
    }

    private fun awaitMain(condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 4_000
        do {
            var matched = false
            instrumentation.runOnMainSync { matched = condition() }
            if (matched) return
            SystemClock.sleep(32)
        } while (SystemClock.uptimeMillis() < deadline)
        error("The collection page did not reach the expected state")
    }
}
