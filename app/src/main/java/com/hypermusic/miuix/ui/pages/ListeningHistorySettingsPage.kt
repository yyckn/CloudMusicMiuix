package com.hypermusic.miuix.ui.pages

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hypermusic.miuix.data.history.ListeningHistory
import com.hypermusic.miuix.data.history.ListeningHistorySettings
import com.hypermusic.miuix.data.history.ListeningRetention
import com.hypermusic.miuix.data.history.ListeningTimeMode
import com.hypermusic.miuix.ui.FeedBottomPads
import com.hypermusic.miuix.ui.components.*
import com.hypermusic.miuix.ui.navigation.BackHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
internal fun ListeningHistorySettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by ListeningHistorySettings.state.collectAsState()
    val backdrop = rememberPageBlurBackdrop()
    val scrollBehavior = MiuixScrollBehavior()
    var confirmClear by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    BackHandler(enabled = !confirmClear, onBack = onBack)

    Scaffold(topBar = {
        BlurredBar(backdrop = backdrop) {
            SmallTopAppBar(title = "听歌记录设置", scrollBehavior = scrollBehavior, defaultWindowInsetsPadding = false,
                color = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
                navigationIcon = { PageBackButton(onClick = onBack) })
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(top = pageViewportTopInset(padding.calculateTopPadding()))
                .overScrollVertical().nestedScroll(scrollBehavior.nestedScrollConnection).pageLayerBackdrop(backdrop),
            contentPadding = PaddingValues(top = pageScrollTopInset(padding.calculateTopPadding()) + 12.dp, bottom = FeedBottomPads.None),
            overscrollEffect = null,
        ) {
            item {
                Card(Modifier.padding(horizontal = 12.dp)) {
                    SwitchPreference(title = "记录听歌记录", checked = settings.recording, onCheckedChange = { enabled ->
                        ListeningHistorySettings.update { it.copy(recording = enabled) }
                    })
                    if (settings.recording) {
                        SwitchPreference(title = "上传听歌记录到网易云官方", checked = settings.upload, onCheckedChange = { enabled ->
                            ListeningHistorySettings.update { it.copy(upload = enabled) }
                        })
                        WindowDropdownPreference(title = "听歌时长计算方式", items = ListeningTimeMode.entries.map { it.label },
                            selectedIndex = settings.mode.ordinal, onSelectedIndexChange = { index ->
                                ListeningHistorySettings.update { it.copy(mode = ListeningTimeMode.entries[index]) }
                            })
                        WindowDropdownPreference(title = "自动删除本地听歌记录", items = ListeningRetention.entries.map { it.label },
                            selectedIndex = settings.retention.ordinal, onSelectedIndexChange = { index ->
                                ListeningHistorySettings.update { it.copy(retention = ListeningRetention.entries[index]) }
                            })
                        BasicComponent(enabled = !clearing, onClick = { confirmClear = true },
                            startAction = {
                                Icon(MiuixIcons.Delete, null, tint = MiuixTheme.colorScheme.error,
                                    modifier = Modifier.padding(end = 12.dp).size(24.dp))
                            }) {
                            Text("立即清空本地听歌记录", style = MiuixTheme.textStyles.headline1, color = MiuixTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    OverlayDialog(show = confirmClear, title = "立即清空本地听歌记录",
        summary = "确定清空此设备上所有账号的本地听歌记录？网易云上的记录会继续保留。",
        onDismissRequest = { confirmClear = false }, content = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton("取消", modifier = Modifier.weight(1f), onClick = { confirmClear = false })
                TextButton("清空", modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(color = MiuixTheme.colorScheme.error, textColor = MiuixTheme.colorScheme.onError),
                    onClick = {
                        confirmClear = false
                        clearing = true
                        scope.launch {
                            try {
                                val count = ListeningHistory.clearLocal()
                                Toast.makeText(context, "已清空 $count 条本地听歌记录", Toast.LENGTH_SHORT).show()
                            } catch (error: CancellationException) { throw error }
                            catch (_: Exception) { Toast.makeText(context, "清空本地听歌记录失败", Toast.LENGTH_SHORT).show() }
                            finally { clearing = false }
                        }
                    })
            }
        })
}
