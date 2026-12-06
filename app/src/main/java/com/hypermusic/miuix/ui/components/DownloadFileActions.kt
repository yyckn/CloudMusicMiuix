package com.hypermusic.miuix.ui.components

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.hypermusic.miuix.data.download.DownloadEntry
import com.hypermusic.miuix.data.download.exportedSongName
import com.hypermusic.miuix.data.download.prepareAudioShareFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal class DownloadFileActions(val shareAll: (List<DownloadEntry>) -> Unit, val exportAll: (List<DownloadEntry>) -> Unit) {
    fun share(entry: DownloadEntry) = shareAll(listOf(entry))
    fun export(entry: DownloadEntry) = exportAll(listOf(entry))
}

@Composable
internal fun rememberDownloadFileActions(): DownloadFileActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(emptyList<DownloadEntry>()) }
    fun toast(message: String) = android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val entries = exporting
        exporting = emptyList()
        if (uri != null && entries.isNotEmpty()) scope.launch {
            try {
                val failures = withContext(Dispatchers.IO) {
                    val tree = DocumentFile.fromTreeUri(context, uri) ?: error("无法打开目录")
                    entries.mapNotNull { entry ->
                        ensureActive()
                        try {
                            val file = File(entry.path)
                            check(file.isFile) { "歌曲文件不存在" }
                            val name = exportedSongName(entry.track, file.extension)
                            val mime = "audio/${if (file.extension == "m4a") "mp4" else file.extension}"
                            val target = tree.createFile(mime, name) ?: error("无法创建文件")
                            try {
                                val output = context.contentResolver.openOutputStream(target.uri) ?: error("无法写入文件")
                                output.use { file.inputStream().use { input -> input.copyTo(it) } }
                            } catch (error: Exception) {
                                target.delete()
                                throw error
                            }
                            null
                        } catch (error: CancellationException) { throw error }
                        catch (error: Exception) { error.message ?: "导出失败" }
                    }
                }
                toast(if (entries.size == 1) failures.firstOrNull() ?: "导出成功"
                    else "已导出 ${entries.size - failures.size} 个文件，失败 ${failures.size} 个")
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { toast(error.message ?: "导出失败") }
        }
    }
    return DownloadFileActions(shareAll = { entries ->
        scope.launch {
            try {
                val files = withContext(Dispatchers.IO) {
                    entries.map { entry ->
                        ensureActive()
                        val source = File(entry.path)
                        prepareAudioShareFile(source, context.cacheDir.resolve("shared_audio"),
                            exportedSongName(entry.track, source.extension))
                    }
                }
                val uris = files.map { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it, it.name) }
                val share = if (uris.size == 1) Intent(Intent.ACTION_SEND)
                    .putExtra(Intent.EXTRA_STREAM, uris.single()).putExtra(Intent.EXTRA_TITLE, files.single().name)
                else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList<Uri>(uris))
                val clips = ClipData.newRawUri(files.first().name, uris.first())
                uris.drop(1).forEach { clips.addItem(ClipData.Item(it)) }
                share.clipData = clips
                share.type = "audio/*"
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(share, "分享文件"))
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { toast("分享失败：${error.message}") }
        }
    }, exportAll = { entries -> exporting = entries; picker.launch(null) })
}
