package com.hypermusic.miuix.ui.pages

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.hypermusic.miuix.data.download.DownloadEntry
import com.hypermusic.miuix.data.download.Downloads
import com.hypermusic.miuix.data.download.OfflineLibrary
import com.hypermusic.miuix.data.download.comparisonSize
import com.hypermusic.miuix.ui.components.rememberDownloadFileActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File

internal enum class LocalMusicBatchAction(val title: String, val icon: ImageVector) {
    Share("批量分享歌曲文件", MiuixIcons.Share),
    Export("批量导出歌曲文件", MiuixIcons.Download),
    Delete("批量删除歌曲文件", MiuixIcons.Delete),
}

@Composable
internal fun LocalMusicBatchSheet(action: LocalMusicBatchAction?, entries: List<DownloadEntry>, onDismiss: () -> Unit) {
    val fileActions = rememberDownloadFileActions()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedIds by remember(action) { mutableStateOf(emptySet<String>()) }
    var confirmingDelete by remember(action) { mutableStateOf(false) }
    if (action == null) return

    val selected = entries.filter { it.id in selectedIds }
    OverlayBottomSheet(show = true, title = action.title, insideMargin = DpSize(12.dp, 0.dp),
        onDismissRequest = onDismiss,
        startAction = {
            val state = when {
                selected.isEmpty() -> ToggleableState.Off
                selected.size == entries.size -> ToggleableState.On
                else -> ToggleableState.Indeterminate
            }
            Checkbox(state, enabled = entries.isNotEmpty(), onClick = {
                selectedIds = if (state == ToggleableState.On) emptySet() else entries.map { it.id }.toSet()
            })
        },
        endAction = {
            IconButton(enabled = selected.isNotEmpty(), onClick = {
                when (action) {
                    LocalMusicBatchAction.Share -> { fileActions.shareAll(selected); onDismiss() }
                    LocalMusicBatchAction.Export -> { fileActions.exportAll(selected); onDismiss() }
                    LocalMusicBatchAction.Delete -> confirmingDelete = true
                }
            }) { Icon(Icons.Filled.Check, "确认") }
        },
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 40.dp),
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        ) {
            LazyColumn(Modifier.fillMaxWidth()) {
                items(entries, key = { it.id }) { entry ->
                    val checked = entry.id in selectedIds
                    val toggle = { selectedIds = if (checked) selectedIds - entry.id else selectedIds + entry.id }
                    val track = OfflineLibrary.localTrack(entry)
                    BasicComponent(
                        title = track.title,
                        summary = listOf(track.artist, track.album).filter(String::isNotBlank).joinToString(" - "),
                        role = Role.Checkbox,
                        onClick = toggle,
                        startAction = {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 10.dp)) {
                                Checkbox(if (checked) ToggleableState.On else ToggleableState.Off, onClick = toggle)
                                SharedTrackCover(track)
                            }
                        },
                        endActions = {
                            Text(entry.comparisonSize()?.let { Formatter.formatShortFileSize(context, it) } ?: "未知大小",
                                style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        },
                    )
                }
            }
        }
    }

    if (confirmingDelete) OverlayDialog(show = true, title = "批量删除歌曲文件",
        summary = "确定删除选中的 ${selected.size} 个歌曲文件？",
        onDismissRequest = { confirmingDelete = false }, content = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton("取消", modifier = Modifier.weight(1f), onClick = { confirmingDelete = false })
                TextButton("删除", modifier = Modifier.weight(1f), enabled = selected.isNotEmpty(), onClick = {
                    onDismiss()
                    scope.launch {
                        val deleted = withContext(Dispatchers.IO) {
                            selected.count { entry ->
                                runCatching { Downloads.remove(entry.id); !File(entry.path).exists() }.getOrDefault(false)
                            }
                        }
                        Toast.makeText(context, "已删除 $deleted 个文件，失败 ${selected.size - deleted} 个", Toast.LENGTH_SHORT).show()
                    }
                })
            }
        })
}
