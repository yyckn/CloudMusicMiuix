package com.hypermusic.miuix.ui.pages

import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.hypermusic.miuix.data.api.TrackPlaylistTarget
import com.hypermusic.miuix.data.api.editablePlaylists
import com.hypermusic.miuix.data.cache.ImageCaches
import com.hypermusic.miuix.data.model.Track
import com.hypermusic.miuix.ui.components.AsyncImage
import com.hypermusic.miuix.ui.components.songRowBackground
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.CheckboxLocation
import top.yukonga.miuix.kmp.preference.CheckboxPreference

@Composable
internal fun AddTrackToPlaylistSheet(
    show: Boolean,
    track: Track,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSaved: (Track, Set<String>) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var targets by remember(track) { mutableStateOf(emptyList<TrackPlaylistTarget>()) }
    var selected by remember(track) { mutableStateOf(emptySet<String>()) }
    var saved by remember(track) { mutableStateOf(emptySet<String>()) }
    var loading by remember(track) { mutableStateOf(true) }
    var saving by remember(track) { mutableStateOf(false) }
    var error by remember(track) { mutableStateOf<String?>(null) }
    var retry by remember(track) { mutableIntStateOf(0) }
    LaunchedEffect(track, retry) {
        loading = true
        error = null
        try {
            targets = editablePlaylists(context, track)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "歌单加载失败"
        } finally {
            loading = false
        }
    }

    OverlayBottomSheet(
        show = show,
        title = "添加到歌单",
        insideMargin = DpSize(12.dp, 0.dp),
        allowDismiss = !saving,
        onDismissRequest = { if (!saving) onDismiss() },
        onDismissFinished = onDismissFinished,
        startAction = {
            IconButton(onClick = onDismiss, enabled = !saving) { Icon(MiuixIcons.Close, "关闭") }
        },
        endAction = {
            IconButton(enabled = !loading && !saving && selected.isNotEmpty(), onClick = {
                if (saving) return@IconButton
                val pending = targets.filter { it.id in selected }
                saving = true
                scope.launch {
                    val completed = mutableSetOf<String>()
                    var failure: String? = null
                    try {
                        for (target in pending) {
                            try {
                                target.append()
                                completed += target.id
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                if (failure == null) failure = e.message ?: "添加失败"
                            }
                        }
                        if (completed.isNotEmpty()) onSaved(track, completed)
                        saved += completed
                        selected -= completed
                        if (failure == null) {
                            Toast.makeText(context, "已添加到${completed.size}个歌单", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        } else {
                            val message = if (completed.isEmpty()) failure else "已添加到${completed.size}个歌单，部分失败：$failure"
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    } finally {
                        saving = false
                    }
                }
            }) { Icon(Icons.Filled.Check, "保存") }
        },
    ) {
        LazyColumn(
            Modifier.fillMaxWidth().heightIn(max = 600.dp).navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            when {
                loading -> item { Text("正在加载个人歌单…", Modifier.padding(24.dp)) }
                error != null -> item { ArrowPreference(title = error ?: "加载失败", summary = "点击重试", onClick = { retry++ }) }
                targets.isEmpty() -> item { Text("暂无可添加的个人歌单", Modifier.padding(24.dp)) }
                else -> items(targets, key = { it.id }) { target ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.defaultColors(color = songRowBackground(isPlaying = false)),
                    ) {
                        CheckboxPreference(
                            title = target.title.ifBlank { "未命名歌单" },
                            summary = target.count?.let { "$it 首歌曲" } ?: "歌曲数未知",
                            checked = target.id in selected || target.id in saved,
                            enabled = !saving && target.id !in saved,
                            onCheckedChange = { checked -> selected = if (checked) selected + target.id else selected - target.id },
                            checkboxLocation = CheckboxLocation.End,
                            startAction = {
                                AsyncImage(
                                    model = target.cover,
                                    contentDescription = null,
                                    imageLoader = ImageCaches.get(context, ImageCaches.Kind.THUMBNAIL),
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
