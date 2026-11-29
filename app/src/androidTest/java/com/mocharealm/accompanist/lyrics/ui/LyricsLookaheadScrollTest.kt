package com.mocharealm.accompanist.lyrics.ui

import android.content.Intent
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mocharealm.accompanist.lyrics.ui.composable.list.LyricsLazyListState
import com.mocharealm.accompanist.lyrics.ui.composable.list.LyricsListItem
import com.mocharealm.accompanist.lyrics.ui.internal.layout.LyricsLazyColumn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LyricsLookaheadScrollTest {
    @OptIn(ExperimentalSharedTransitionApi::class)
    @Test fun lookaheadScrollMeasuresNewSlotsBeforePlacingThem() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        instrumentation.uiAutomation.executeShellCommand("am start -W -n ${context.packageName}/androidx.activity.ComponentActivity")
            .use { java.io.FileInputStream(it.fileDescriptor).readBytes() }
        val activity = instrumentation.startActivitySync(Intent(context, ComponentActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as ComponentActivity
        val sharedState = LyricsLazyListState()
        val plainState = LyricsLazyListState()
        val expanded = mutableIntStateOf(-1)
        val items = List(80) { LyricsListItem(it, estimatedHeightPx = 120) }
        try {
            instrumentation.runOnMainSync {
                activity.setContent {
                    Column {
                        SharedTransitionLayout {
                            LyricsLazyColumn(items, sharedState, Modifier.size(260.dp, 240.dp)) { index ->
                                Box(Modifier.height(if (index == expanded.intValue) 110.dp else 40.dp))
                            }
                        }
                        LyricsLazyColumn(items, plainState, Modifier.size(260.dp, 160.dp)) {
                            Box(Modifier.height(40.dp))
                        }
                    }
                }
            }
            val deadline = SystemClock.uptimeMillis() + 5000
            var ready = false
            while (!ready && SystemClock.uptimeMillis() < deadline) {
                instrumentation.runOnMainSync { ready = sharedState.ready && plainState.ready }
                if (!ready) SystemClock.sleep(16)
            }
            assertTrue("Both lyric lists must complete their first layout", ready)
            instrumentation.runOnMainSync {
                assertNull(sharedState.tryPlacementScroll)
                assertNotNull(plainState.tryPlacementScroll)
                val before = sharedState.measurePasses
                val plainBefore = plainState.measurePasses
                sharedState.dispatchRawDelta(1f)
                plainState.dispatchRawDelta(1f)
                assertTrue(sharedState.measurePasses > before)
                assertEquals(plainBefore, plainState.measurePasses)
            }
            repeat(48) { step ->
                instrumentation.runOnMainSync {
                    expanded.intValue = sharedState.firstVisibleItemIndex + 1
                    sharedState.dispatchRawDelta(if (step % 8 < 6) 180f else -240f)
                }
                SystemClock.sleep(16)
            }
            instrumentation.runOnMainSync { assertTrue(sharedState.firstVisibleItemIndex > 0) }
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }
}
