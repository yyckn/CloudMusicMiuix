package com.hypermusic.miuix.ui.components

import android.graphics.Rect
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsOwner
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.hypermusic.miuix.ui.theme.ThemeSettings
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.LocalSmallTopAppBarTitleAlpha
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Search
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.material.LocalSoftGlassEnabled
import top.yukonga.miuix.kmp.theme.MiuixTheme

class MainWideNavigationDeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun glassRailMovesToTheTopAndRestoresItsPositionAfterChangingStyle() {
        val savedPosition = ThemeSettings.glassRailExpanded
        val glass = mutableStateOf(true)
        val selected = mutableIntStateOf(0)
        val searchClicks = mutableIntStateOf(0)
        var contentWidth = 0
        var startInset = 0.dp
        lateinit var rowState: LazyListState
        lateinit var gestureScope: CoroutineScope
        var smallTitleAlpha = -1f
        val monitor = instrumentation.addMonitor(ComponentActivity::class.java.name, null, false)
        val activity = try {
            val packageName = instrumentation.targetContext.packageName
            shell("am start -W -f 0x10008000 -n $packageName/androidx.activity.ComponentActivity")
            requireNotNull(instrumentation.waitForMonitorWithTimeout(monitor, 10_000)) as ComponentActivity
        } finally {
            instrumentation.removeMonitor(monitor)
        }
        try {
            instrumentation.runOnMainSync {
                ThemeSettings.updateGlassRailExpanded(true)
                activity.setContent {
                    MiuixTheme {
                        CompositionLocalProvider(LocalSoftGlassEnabled provides glass.value) {
                            MainWideNavigation(
                                labels = listOf("推荐", "设置", "搜索"),
                                icons = listOf(MiuixIcons.Home, MiuixIcons.Settings, MiuixIcons.Basic.Search),
                                selectedIndex = selected.intValue,
                                onSelect = { selected.intValue = it },
                                dividerBeforeIndex = 2,
                                expandedOnlyItemStart = 2,
                            ) {
                                val titleAlpha = LocalSmallTopAppBarTitleAlpha.current
                                startInset = LocalWideNavigationStartInset.current
                                rowState = rememberLazyListState()
                                gestureScope = rememberCoroutineScope()
                                Box(Modifier.fillMaxSize().onSizeChanged { contentWidth = it.width }.drawWithContent {
                                    smallTitleAlpha = titleAlpha()
                                    drawContent()
                                }) {
                                    Row(Modifier.align(Alignment.TopEnd).statusBarsPadding()) {
                                        SearchPlatformActions(onSearch = { searchClicks.intValue++ }, showSearch = false)
                                    }
                                    Column(Modifier.align(Alignment.Center)) {
                                        LazyRow(
                                            state = rowState,
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = recommendationRowPadding(),
                                        ) {
                                            items(20) { Box(Modifier.size(100.dp)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val moveToTop = "将导航栏移到顶部"
            val moveToSide = "将导航栏移到左侧"
            val leftToggle = awaitNode(activity, moveToTop, description = true)
            val home = awaitNode(activity, "推荐")
            val settings = awaitNode(activity, "设置")
            val search = awaitNode(activity, "搜索")
            assertTrue(search.centerY() - settings.centerY() > settings.centerY() - home.centerY())
            var wideContent = 0
            awaitMain { activity.hasWindowFocus() && contentWidth > 0 && smallTitleAlpha == 1f && startInset > 0.dp }
            instrumentation.runOnMainSync { wideContent = contentWidth }
            awaitMain { rowState.layoutInfo.viewportSize.width == wideContent }
            instrumentation.runOnMainSync {
                gestureScope.launch {
                    rowState.scrollBy(rowState.layoutInfo.beforeContentPadding / 2f)
                }
            }
            awaitMain {
                val layout = rowState.layoutInfo
                val firstCard = layout.visibleItemsInfo.firstOrNull()
                firstCard != null && firstCard.offset in (layout.viewportStartOffset + 1)..-1
            }

            tap(leftToggle)
            awaitMain({ "tap=$leftToggle width=$contentWidth/$wideContent alpha=$smallTitleAlpha expanded=${ThemeSettings.glassRailExpanded}" }) {
                contentWidth == wideContent && startInset == 0.dp && smallTitleAlpha == 0f && !ThemeSettings.glassRailExpanded
            }
            var topContent = 0
            instrumentation.runOnMainSync { topContent = contentWidth }
            val topToggle = awaitNode(activity, moveToSide, description = true)
            assertTrue(topToggle.centerX() > leftToggle.centerX())
            val headerSearch = awaitNode(activity, "搜索", description = true)
            val platform = awaitNode(activity, "切换音乐平台", description = true)
            assertTrue(headerSearch.centerX() < platform.centerX() && headerSearch.centerX() > topToggle.centerX())
            assertNull(findNodeBounds(activity, "搜索", description = false))
            tap(headerSearch)
            awaitMain { searchClicks.intValue == 1 }
            tap(awaitNode(activity, "设置"))
            awaitMain { selected.intValue == 1 }

            instrumentation.runOnMainSync { glass.value = false }
            awaitMain { smallTitleAlpha == 1f && contentWidth < topContent }
            instrumentation.runOnMainSync { glass.value = true }
            awaitMain { smallTitleAlpha == 0f && contentWidth == wideContent }
            tap(awaitNode(activity, moveToSide, description = true))
            awaitMain { smallTitleAlpha == 1f && contentWidth == wideContent && startInset > 0.dp && ThemeSettings.glassRailExpanded }
        } finally {
            instrumentation.runOnMainSync {
                activity.finish()
                ThemeSettings.updateGlassRailExpanded(savedPosition)
            }
        }
    }

    private fun awaitMain(details: () -> String = { "" }, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 5_000
        do {
            var matches = false
            instrumentation.runOnMainSync { matches = condition() }
            if (matches) return
            SystemClock.sleep(32)
        } while (SystemClock.uptimeMillis() < deadline)
        error("The navigation layout did not settle. ${details()}")
    }

    private fun findNodeBounds(activity: ComponentActivity, value: String, description: Boolean): Rect? {
        fun findNode(node: SemanticsNode): SemanticsNode? {
            val matches = if (description) node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(value)
                else node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == value }
            return if (matches == true) node else node.children.firstNotNullOfOrNull(::findNode)
        }
        fun findInView(view: View): Rect? {
            val owner = view.javaClass.methods.firstOrNull { it.name == "getSemanticsOwner" }
                ?.invoke(view) as? SemanticsOwner
            val bounds = owner?.rootSemanticsNode?.let(::findNode)?.boundsInRoot
            if (bounds != null && !bounds.isEmpty) {
                val origin = IntArray(2)
                view.getLocationOnScreen(origin)
                return Rect(bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt(), bounds.bottom.toInt())
                    .apply { offset(origin[0], origin[1]) }
            }
            return if (view is ViewGroup) (0 until view.childCount).firstNotNullOfOrNull { findInView(view.getChildAt(it)) }
                else null
        }
        var bounds: Rect? = null
        instrumentation.runOnMainSync { bounds = findInView(activity.window.decorView) }
        return bounds
    }

    private fun awaitNode(activity: ComponentActivity, value: String, description: Boolean = false): Rect {
        val deadline = SystemClock.uptimeMillis() + 5_000
        do {
            findNodeBounds(activity, value, description)?.let { return it }
            SystemClock.sleep(48)
        } while (SystemClock.uptimeMillis() < deadline)
        error("Navigation item not found: $value")
    }

    private fun tap(bounds: Rect) {
        val downTime = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action,
                bounds.exactCenterX(), bounds.exactCenterY(), 0)
            try {
                instrumentation.sendPointerSync(event)
            } finally {
                event.recycle()
            }
            SystemClock.sleep(24)
        }
    }

    private fun shell(command: String) {
        instrumentation.uiAutomation.executeShellCommand(command)
            .use { java.io.FileInputStream(it.fileDescriptor).readBytes() }
    }
}
