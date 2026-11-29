package com.hypermusic.miuix.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun shouldShowDevelopmentWarning(version: String, acceptedVersion: String?): Boolean {
    val suffix = version.substringBefore('+').dropWhile { it.isDigit() || it == '.' || it == 'v' || it == 'V' }
    return version != acceptedVersion && listOf("dev", "beta", "alpha").any { suffix.contains(it, ignoreCase = true) }
}

@Composable
internal fun DevelopmentVersionWarning(onConfirm: () -> Unit) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("开发版本", style = MiuixTheme.textStyles.title2)
                Text(
                    text = "您正在使用开发中的测试版本，仅用于测试新功能，部分新功能可能会不稳定，请谨慎使用。点击下方按钮即表示您已了解开发版本存在的风险。\n" +
                        "如果应用存在闪退问题，您可在关于页面连续点击五次版本号打开“开发者选项”页面，将闪退日志提供给开发者辅助定位问题。",
                    style = MiuixTheme.textStyles.body2,
                )
                TextButton(
                    text = "已了解风险并继续",
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
