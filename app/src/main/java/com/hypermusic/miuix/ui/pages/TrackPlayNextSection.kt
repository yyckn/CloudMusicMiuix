package com.hypermusic.miuix.ui.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hypermusic.miuix.data.model.Track
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun TrackPlayNextSection(track: Track?, onPlayNext: (Track) -> Unit) {
    Column {
        SmallTitle("播放")
        Card(
            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        ) {
            ArrowPreference(
                title = "添加到下一首播放",
                enabled = track != null,
                onClick = { track?.let(onPlayNext) },
            )
        }
    }
}
