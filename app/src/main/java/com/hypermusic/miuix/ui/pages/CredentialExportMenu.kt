package com.hypermusic.miuix.ui.pages

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val SKIP_WARNING = "skip_export_warning"
private const val WARNING_SECONDS = 3
private enum class ExportMethod { Qr, Clipboard, File }

@Composable
internal fun CredentialExportMenu(
    onShareQr: () -> Unit,
    onCopy: () -> Unit,
    onSaveFile: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("credential_export", Context.MODE_PRIVATE)
    }
    var pendingExport by remember { mutableStateOf<ExportMethod?>(null) }
    var skipWarning by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(WARNING_SECONDS) }

    fun export(method: ExportMethod) {
        when (method) {
            ExportMethod.Qr -> onShareQr()
            ExportMethod.Clipboard -> onCopy()
            ExportMethod.File -> onSaveFile()
        }
    }

    fun requestExport(method: ExportMethod) {
        if (prefs.getBoolean(SKIP_WARNING, false)) {
            export(method)
            return
        }
        skipWarning = false
        countdown = WARNING_SECONDS
        pendingExport = method
    }

    LaunchedEffect(pendingExport) {
        if (pendingExport == null) return@LaunchedEffect
        repeat(WARNING_SECONDS) {
            delay(1000)
            countdown--
        }
    }

    OverlayIconDropdownMenu(
        entry = DropdownEntry(
            items = listOf(
                DropdownItem(text = "二维码分享登录凭证", onClick = { requestExport(ExportMethod.Qr) }),
                DropdownItem(text = "复制登录凭证到剪贴板", onClick = { requestExport(ExportMethod.Clipboard) }),
                DropdownItem(text = "将登录凭证导出为文件", onClick = { requestExport(ExportMethod.File) }),
            ),
        ),
    ) {
        Icon(MiuixIcons.Share, contentDescription = "导出", tint = MiuixTheme.colorScheme.onSurface)
    }

    OverlayDialog(
        show = pendingExport != null,
        title = "警告",
        summary = "登录凭证为极其重要的数据，其他人也可通过登录凭证登录此账号，请勿随意分享给他人。导出后，登录凭证将会有泄露的风险。",
        onDismissRequest = { pendingExport = null },
    ) {
        val canExport = countdown == 0
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CheckboxPreference(
                title = "我已充分了解风险，不再提醒",
                checked = skipWarning,
                onCheckedChange = { skipWarning = it },
                insideMargin = PaddingValues(vertical = 8.dp),
            )
            TextButton(
                text = if (canExport) "已了解风险，继续导出" else "已了解风险，继续导出（$countdown）",
                modifier = Modifier.fillMaxWidth(),
                enabled = canExport,
                colors = ButtonDefaults.textButtonColors(
                    color = if (canExport) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.surfaceVariant,
                    textColor = if (canExport) MiuixTheme.colorScheme.onError
                        else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                ),
                onClick = confirm@{
                    val method = pendingExport ?: return@confirm
                    if (!canExport) return@confirm
                    if (skipWarning) prefs.edit().putBoolean(SKIP_WARNING, true).apply()
                    pendingExport = null
                    export(method)
                },
            )
            TextButton(
                text = "取消",
                modifier = Modifier.fillMaxWidth(),
                onClick = { pendingExport = null },
            )
        }
    }
}
