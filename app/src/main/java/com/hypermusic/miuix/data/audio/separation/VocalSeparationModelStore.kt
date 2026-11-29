package com.hypermusic.miuix.data.audio.separation

import android.content.Context
import android.os.SystemClock
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.ZipFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request

sealed interface VocalModelDownloadState {
    data object Idle : VocalModelDownloadState
    data class Downloading(val downloaded: Long, val total: Long, val bytesPerSecond: Long) : VocalModelDownloadState
    data object Verifying : VocalModelDownloadState
    data object Ready : VocalModelDownloadState
    data class Failed(val message: String) : VocalModelDownloadState
}

/** 端侧模型目录、完整性校验与下载任务。 */
object VocalSeparationModelStore {
    private const val DIR = "vocal_separation_models"
    private val resources: List<VocalSeparationResource> =
        VocalSeparationModel.entries + VocalSeparationRuntime.entries
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val calls = mutableMapOf<String, Call>()
    private val mutableStates = MutableStateFlow<Map<String, VocalModelDownloadState>>(emptyMap())
    val states = mutableStates.asStateFlow()

    private var appContext: Context? = null
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    fun init(context: Context) {
        if (appContext != null) return
        synchronized(this) {
            if (appContext != null) return
            appContext = context.applicationContext
            mutableStates.value = resources.associate { model ->
                model.id to if (isReady(model)) VocalModelDownloadState.Ready else VocalModelDownloadState.Idle
            }
        }
    }

    fun directory(context: Context = requireContext()): File =
        File(context.filesDir, DIR).apply { if (!isDirectory) mkdirs() }

    fun runtimeDirectory(runtime: VocalSeparationRuntime, context: Context): File =
        File(context.noBackupFilesDir, "vocal_separation_runtime/${runtime.id}")

    fun file(model: VocalSeparationResource, context: Context = requireContext()): File =
        if (model is VocalSeparationRuntime) runtimeDirectory(model, context)
        else File(directory(context), model.fileName)

    private fun marker(model: VocalSeparationResource, context: Context): File =
        File(file(model, context).path + ".verified")

    fun isReady(model: VocalSeparationResource, context: Context = requireContext()): Boolean {
        val file = file(model, context)
        val installed = if (model is VocalSeparationRuntime) {
            model.archiveEntries.all { File(file, it).let { lib -> lib.isFile && lib.length() > 0L } }
        } else {
            file.isFile && file.length() == model.installedSize
        }
        return installed && runCatching {
            marker(model, context).readText().trim().equals(model.sha256, ignoreCase = true)
        }.getOrDefault(false)
    }

    fun downloadedBytes(model: VocalSeparationModel): Long =
        appContext?.let { file(model, it).takeIf(File::isFile)?.length() } ?: 0L

    private fun state(model: VocalSeparationResource): VocalModelDownloadState =
        mutableStates.value[model.id] ?: VocalModelDownloadState.Idle

    @Synchronized
    fun refresh() {
        val context = appContext ?: return
        mutableStates.value = resources.associate { model ->
            model.id to when {
                model.id in calls -> state(model)
                isReady(model, context) -> VocalModelDownloadState.Ready
                else -> VocalModelDownloadState.Idle
            }
        }
    }

    @Synchronized
    fun download(model: VocalSeparationResource) {
        val context = appContext ?: return
        if (model.id in calls) return
        if (isReady(model, context)) {
            updateState(model, VocalModelDownloadState.Ready)
            return
        }
        val target = file(model, context)
        val partial = File(target.path + ".part")
        val offset = partial.length().takeIf { it in 1..model.sizeBytes } ?: 0L
        val request = Request.Builder().url(model.url).header("Accept-Encoding", "identity")
        if (offset in 1 until model.sizeBytes) request.header("Range", "bytes=$offset-")
        val call = client.newCall(request.build())
        calls[model.id] = call
        updateState(model, VocalModelDownloadState.Downloading(offset, model.sizeBytes, 0L))
        scope.launch {
            val staging = File(target.path + ".installing")
            try {
                partial.parentFile?.mkdirs()
                if (offset < model.sizeBytes) call.execute().use { response ->
                    val append = response.code == 206 && offset > 0L &&
                        response.header("Content-Range") == "bytes $offset-${model.sizeBytes - 1}/${model.sizeBytes}"
                    if (!append && response.code != 200) {
                        if (response.code == 206 || response.code == 416) partial.delete()
                        error("下载失败（HTTP ${response.code}）")
                    }
                    val body = response.body ?: error("下载响应为空")
                    val total = model.sizeBytes
                    var downloaded = if (append) offset else 0L
                    var lastBytes = downloaded
                    var lastTime = SystemClock.elapsedRealtime()
                    FileOutputStream(partial, append).use { output ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(256 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                if (downloaded + read > total) {
                                    partial.delete()
                                    error("下载文件大小异常")
                                }
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastTime >= 250L) {
                                    val speed = ((downloaded - lastBytes) * 1000L) / (now - lastTime).coerceAtLeast(1L)
                                    updateState(model, VocalModelDownloadState.Downloading(downloaded, total, speed))
                                    lastBytes = downloaded
                                    lastTime = now
                                }
                            }
                        }
                    }
                    updateState(model, VocalModelDownloadState.Downloading(downloaded, total, 0L))
                }
                if (call.isCanceled()) error("已取消下载")
                check(partial.length() == model.sizeBytes) { "下载不完整，重试可继续下载" }
                updateState(model, VocalModelDownloadState.Verifying)
                val actual = sha256(partial)
                if (actual != model.sha256) {
                    partial.delete()
                    error("文件校验失败，请重试")
                }
                val installed = if (model.archiveEntries.isEmpty()) partial
                    else extractArchive(model, partial, staging, call)
                synchronized(this@VocalSeparationModelStore) {
                    if (!call.isCanceled()) {
                        marker(model, context).delete()
                        check(!target.exists() || target.deleteRecursively()) { "无法替换已安装文件" }
                        check(installed.renameTo(target)) { "无法保存下载文件" }
                        marker(model, context).writeText(model.sha256)
                        partial.delete()
                    }
                    staging.deleteRecursively()
                    calls.remove(model.id)
                    updateState(
                        model,
                        if (call.isCanceled()) VocalModelDownloadState.Idle else VocalModelDownloadState.Ready,
                    )
                }
            } catch (error: Exception) {
                synchronized(this@VocalSeparationModelStore) {
                    staging.deleteRecursively()
                    calls.remove(model.id)
                    updateState(
                        model,
                        if (call.isCanceled()) VocalModelDownloadState.Idle
                        else VocalModelDownloadState.Failed(error.message ?: "下载失败"),
                    )
                }
            }
        }
    }

    @Synchronized
    fun cancelDownload(model: VocalSeparationResource) {
        calls[model.id]?.cancel()
    }

    @Synchronized
    fun delete(model: VocalSeparationResource) {
        val context = appContext ?: return
        if (model.id in calls) return
        if (!file(model, context).deleteRecursively()) {
            updateState(model, VocalModelDownloadState.Failed("无法删除已下载文件"))
            return
        }
        marker(model, context).delete()
        File(file(model, context).path + ".part").delete()
        updateState(model, VocalModelDownloadState.Idle)
    }

    @Synchronized
    private fun updateState(model: VocalSeparationResource, state: VocalModelDownloadState) {
        mutableStates.value = mutableStates.value + (model.id to state)
    }

    private fun extractArchive(
        resource: VocalSeparationResource,
        archive: File,
        staging: File,
        call: Call,
    ): File {
        staging.deleteRecursively()
        check(staging.mkdirs()) { "无法创建解压目录" }
        ZipFile(archive).use { zip ->
            val names = resource.archiveEntries +
                if (resource == VocalSeparationRuntime.QNN) setOf("NOTICE.txt", "LICENSE.pdf") else emptySet()
            for (name in names) {
                val entry = zip.getEntry(name) ?: error("压缩包缺少 $name")
                check(!entry.isDirectory && entry.size > 0L) { "压缩包条目无效：$name" }
                val output = File(staging, name)
                zip.getInputStream(entry).use { input ->
                    FileOutputStream(output).use { stream ->
                        val buffer = ByteArray(256 * 1024)
                        while (true) {
                            check(!call.isCanceled()) { "已取消下载" }
                            val read = input.read(buffer)
                            if (read < 0) break
                            stream.write(buffer, 0, read)
                        }
                    }
                }
                check(output.length() == entry.size) { "解压文件不完整：$name" }
                if (name.endsWith(".so")) check(output.setReadOnly()) { "无法保护运行库文件：$name" }
            }
        }
        if (resource is VocalSeparationRuntime) return staging
        val model = File(staging, resource.fileName)
        check(model.length() == resource.installedSize && sha256(model) == resource.installedSha256) {
            "解压后的模型校验失败"
        }
        return model
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1024 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun requireContext(): Context =
        appContext ?: error("VocalSeparationModelStore 尚未初始化")
}
