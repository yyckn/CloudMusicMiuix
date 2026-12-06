package com.hypermusic.miuix.ui.pages

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Process
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.hypermusic.miuix.AppRestartActivity
import com.hypermusic.miuix.data.backup.BackupSection
import com.hypermusic.miuix.data.backup.HyperMusicBackup
import com.hypermusic.miuix.ui.FeedBottomPads
import com.hypermusic.miuix.ui.components.BlurredBar
import com.hypermusic.miuix.ui.components.PageBackButton
import com.hypermusic.miuix.ui.components.pageLayerBackdrop
import com.hypermusic.miuix.ui.components.pageScrollTopInset
import com.hypermusic.miuix.ui.components.pageViewportTopInset
import com.hypermusic.miuix.ui.components.rememberPageBlurBackdrop
import com.hypermusic.miuix.ui.navigation.BackHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.util.Locale

@Composable
internal fun BackupPage(incoming: Uri?, onIncomingConsumed: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backdrop = rememberPageBlurBackdrop()
    val scrollBehavior = MiuixScrollBehavior()
    var exporting by remember { mutableStateOf<HyperMusicBackup.Export?>(null) }
    var restoring by remember { mutableStateOf<HyperMusicBackup.Import?>(null) }
    var selection by remember { mutableStateOf(emptySet<BackupSection>()) }
    var exportMethod by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<HyperMusicBackup.Restored?>(null) }
    val importFile = restoring?.file
    DisposableEffect(importFile) { onDispose { importFile?.delete() } }

    fun runOperation(failure: String, action: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { Toast.makeText(context, failure, Toast.LENGTH_LONG).show() }
            finally { busy = false }
        }
    }

    fun openBackup(uri: Uri) {
        runOperation("无法读取备份，请检查文件是否完整") {
            val backup = withContext(Dispatchers.IO) { HyperMusicBackup.inspect(context, uri, coroutineContext) }
            restoring = backup
            selection = backup.sections
        }
    }

    val canOpenIncoming = !busy && exporting == null && restoring == null && result == null
    LaunchedEffect(incoming, canOpenIncoming) {
        if (incoming != null && canOpenIncoming) {
            openBackup(incoming)
            onIncomingConsumed()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::openBackup)
    }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(HyperMusicBackup.MIME_TYPE)) { uri ->
        val backup = exporting
        if (uri != null && backup != null) {
            val selected = selection
            runOperation("备份导出失败，请检查保存位置和剩余空间") {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("无法打开保存位置")
                    output.use { HyperMusicBackup.write(it, backup, selected, coroutineContext) }
                }
                exporting = null
                Toast.makeText(context, "备份已保存", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler { if (!busy) onBack() }
    Scaffold(topBar = {
        BlurredBar(backdrop = backdrop) {
            SmallTopAppBar(
                title = "备份与恢复",
                color = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
                scrollBehavior = scrollBehavior,
                defaultWindowInsetsPadding = false,
                navigationIcon = { PageBackButton(onClick = { if (!busy) onBack() }) },
            )
        }
    }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pageViewportTopInset(padding.calculateTopPadding()))
                .overScrollVertical().nestedScroll(scrollBehavior.nestedScrollConnection).pageLayerBackdrop(backdrop),
            contentPadding = PaddingValues(top = pageScrollTopInset(padding.calculateTopPadding()) + 12.dp, bottom = FeedBottomPads.None),
            overscrollEffect = null,
        ) {
            item { SmallTitle("备份与恢复") }
            item {
                Card(Modifier.padding(horizontal = 12.dp)) {
                    ArrowPreference(title = "导出备份数据", enabled = !busy, onClick = {
                        runOperation("无法读取要备份的数据") {
                            exporting = withContext(Dispatchers.IO) { HyperMusicBackup.snapshot(context) }
                            selection = BackupSection.entries.toSet() - BackupSection.Accounts
                        }
                    })
                    ArrowPreference(title = "恢复备份数据", enabled = !busy, onClick = { picker.launch(arrayOf("*/*")) })
                }
            }
            if (busy) item { Text("正在处理备份数据…", Modifier.padding(24.dp)) }
        }
    }

    val backup = exporting
    val imported = restoring
    val sections = backup?.sizes?.keys ?: imported?.sections.orEmpty()
    if (backup != null || imported != null) {
        OverlayBottomSheet(
            show = true,
            title = if (backup != null) "选择导出的内容" else "选择恢复的内容",
            allowDismiss = !busy,
            insideMargin = DpSize(12.dp, 0.dp),
            startAction = {
                val state = when {
                    selection.isEmpty() -> ToggleableState.Off
                    selection.containsAll(sections) -> ToggleableState.On
                    else -> ToggleableState.Indeterminate
                }
                Checkbox(state, enabled = !busy, onClick = { selection = if (state == ToggleableState.On) emptySet() else sections.toSet() })
            },
            endAction = {
                if (backup != null) IconButton(onClick = { exportMethod = true }, enabled = selection.isNotEmpty() && !busy) {
                    Icon(Icons.Filled.Check, "选择导出方式")
                } else IconButton(onClick = { restoring = null }, enabled = !busy) { Icon(MiuixIcons.Close, "关闭") }
            },
            onDismissRequest = { if (!busy) { exporting = null; restoring = null } },
        ) {
            Column(Modifier.fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    contentPadding = PaddingValues(top = 8.dp, bottom = if (imported == null) 28.dp else 0.dp),
                ) {
                    if (sections.isNotEmpty()) item {
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                        ) {
                            BackupSection.entries.filter { it in sections }.forEach { section ->
                                val size = backup?.sizes?.get(section)?.let(::backupSize)
                                CheckboxPreference(
                                    title = section.title,
                                    summary = if (section == BackupSection.Accounts && size != null) "$size · 含登录凭据，请妥善保管备份" else size,
                                    checked = section in selection,
                                    enabled = !busy,
                                    onCheckedChange = { checked -> selection = if (checked) selection + section else selection - section },
                                )
                            }
                        }
                    }
                }
                if (busy) Text("正在处理备份数据…", Modifier.padding(12.dp))
                if (imported != null) TextButton("恢复选中的内容", enabled = selection.isNotEmpty() && !busy,
                    modifier = Modifier.fillMaxWidth().padding(12.dp), onClick = {
                        val selected = selection
                        runOperation("恢复未完成，已成功恢复的内容会保留") {
                            result = withContext(Dispatchers.IO) { HyperMusicBackup.restore(context, imported, selected, coroutineContext) }
                            restoring = null
                        }
                    })
            }
        }
    }

    if (exportMethod && backup != null) OverlayDialog(show = true, title = "选择导出方式",
        summary = if (BackupSection.Accounts in selection) "此备份包含登录凭据，请只保存到可信位置或分享给自己。" else null,
        onDismissRequest = { exportMethod = false }, content = {
            Row {
                TextButton("保存到文件", modifier = Modifier.weight(1f), onClick = {
                    exportMethod = false
                    saveFile.launch(HyperMusicBackup.suggestedName())
                })
                TextButton("分享文件", modifier = Modifier.weight(1f), onClick = {
                    exportMethod = false
                    val selected = selection
                    runOperation("无法生成或分享备份文件") {
                        val file = withContext(Dispatchers.IO) {
                            val target = HyperMusicBackup.shareFile(context, HyperMusicBackup.suggestedName())
                            try {
                                target.outputStream().use { HyperMusicBackup.write(it, backup, selected, coroutineContext) }
                                target
                            } catch (e: Exception) { target.delete(); throw e }
                        }
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = HyperMusicBackup.MIME_TYPE
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newRawUri(file.name, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(share, "分享备份文件"))
                        exporting = null
                    }
                })
            }
        })

    result?.let { restored ->
        val summary = buildString {
            append("已恢复 ${restored.sections} 类数据，导入 ${restored.songs} 首歌曲，跳过 ${restored.duplicates} 首重复歌曲。")
            if (restored.restoredSeparationSection) {
                append("已恢复 ${restored.separations} 项人声分离结果，跳过 ${restored.duplicateSeparations} 项重复结果。")
            }
        }
        OverlayDialog(show = true, title = "恢复完成",
            summary = summary + if (restored.requiresRestart) " 重启应用后，恢复的设置和账号将生效。" else "",
            onDismissRequest = { result = null }, content = {
                Row {
                    TextButton(if (restored.requiresRestart) "稍后" else "完成", modifier = Modifier.weight(1f), onClick = { result = null })
                    if (restored.requiresRestart) TextButton("重启应用", modifier = Modifier.weight(1f), onClick = {
                        com.hypermusic.miuix.ui.theme.AppIconSettings.init(context)
                        com.hypermusic.miuix.ui.theme.AppIconSettings.applySaved(context)
                        context.startActivity(Intent(context, AppRestartActivity::class.java)
                            .putExtra("previous_pid", Process.myPid()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    })
                }
            })
    }
}

private fun backupSize(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> String.format(Locale.ROOT, "%.1f GB", bytes / 1_000_000_000.0)
    bytes >= 1_000_000 -> String.format(Locale.ROOT, "%.1f MB", bytes / 1_000_000.0)
    bytes >= 1_000 -> String.format(Locale.ROOT, "%.1f KB", bytes / 1_000.0)
    else -> "$bytes B"
}
