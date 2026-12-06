package com.hypermusic.miuix.data.backup

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import com.hypermusic.miuix.data.audio.separation.VocalSeparationCache
import com.hypermusic.miuix.data.audio.separation.VocalSeparationEngine
import com.hypermusic.miuix.data.download.DownloadEntry
import com.hypermusic.miuix.data.download.Downloads
import com.hypermusic.miuix.data.download.OfflineLibrary
import com.hypermusic.miuix.data.download.withStorageDefaults
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import kotlin.coroutines.CoroutineContext

internal object HyperMusicBackup {
    const val MIME_TYPE = "application/vnd.hypermusic.backup+json"
    const val EXTENSION = "hypermusicback"
    private const val FORMAT = "HyperMusicBackup"
    private val gson = Gson()
    private val knownSections = BackupSection.entries.associateBy { it.key }
    private val assetNames = listOf("track.json", "cover.original", "thumbnail.jpg", "lyrics.json")
    private val audioExtension = Regex("[a-z0-9]{1,8}")
    private val stemNames = setOf(VocalSeparationCache.VOCALS_FILE, VocalSeparationCache.INST_FILE)

    data class Song(val entry: DownloadEntry, val audio: File, val assets: Map<String, File>)
    data class Separation(val metadata: JsonObject, val stems: Map<String, File>)
    data class Export(val values: Map<BackupSection, JsonObject>, val songs: List<Song>,
        val separations: List<Separation>, val sizes: Map<BackupSection, Long>)
    data class Import(val file: File, val sections: Set<BackupSection>)
    data class Restored(val sections: Int, val songs: Int, val duplicates: Int, val requiresRestart: Boolean,
        val separations: Int, val duplicateSeparations: Int, val restoredSeparationSection: Boolean)

    fun suggestedName(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("uuuu-MM-dd_HH:mm:ss")) + ".$EXTENSION"

    fun snapshot(context: Context): Export {
        Downloads.init(context)
        val values = BackupSection.entries.filterNot { it.containsAudio }.associateWith {
            BackupPreferences.snapshot(context, it)
        }
        val songs = OfflineLibrary.available().map { entry ->
            val folder = context.filesDir.resolve("downloads/assets/${entry.id}")
            Song(
                entry.copy(path = "", accountId = null, track = entry.track.copy(url = null, localDownloadId = null),
                    originalTrack = entry.originalTrack?.copy(url = null, localDownloadId = null), replaces = emptyList()),
                File(entry.path),
                assetNames.mapNotNull { name -> folder.resolve(name).takeIf(File::isFile)?.let { name to it } }.toMap(),
            )
        }
        val cache = VocalSeparationEngine.backupCache(context)
        val separations = cache.listEntries().map { entry ->
            Separation(JsonParser.parseString(cache.metaFile(entry.id).readText()).asJsonObject,
                stemNames.associateWith { cache.entryDirectory(entry.id).resolve(it) })
        }
        val sizes = values.mapValues { it.value.toString().toByteArray(Charsets.UTF_8).size.toLong() } + mapOf(
            BackupSection.Downloads to songs.sumOf { it.audio.length() + it.assets.values.sumOf(File::length) },
            BackupSection.VocalSeparations to separations.sumOf { it.stems.values.sumOf(File::length) +
                it.metadata.toString().toByteArray(Charsets.UTF_8).size },
        )
        return Export(values, songs, separations, sizes)
    }

    fun write(output: OutputStream, backup: Export, selected: Set<BackupSection>, job: CoroutineContext) {
        JsonWriter(output.bufferedWriter(Charsets.UTF_8)).use { writer ->
            writer.beginObject().name("format").value(FORMAT).name("version").value(1)
            writer.name("sections").beginObject()
            selected.forEach { section ->
                job.ensureActive()
                writer.name(section.key)
                if (section == BackupSection.Downloads) {
                    writer.beginArray()
                    backup.songs.forEach { song ->
                        writer.beginObject().name("entry")
                        gson.toJson(song.entry, DownloadEntry::class.java, writer)
                        writer.name("extension").value(song.audio.extension.lowercase())
                        writer.name("files").beginObject()
                        writer.name("audio").writeChunks(song.audio, job)
                        song.assets.forEach { (name, file) -> writer.name(name).writeChunks(file, job) }
                        writer.endObject().endObject()
                    }
                    writer.endArray()
                } else if (section == BackupSection.VocalSeparations) {
                    writer.beginArray()
                    backup.separations.forEach { separation ->
                        writer.beginObject().name("metadata")
                        gson.toJson(separation.metadata, writer)
                        separation.stems.forEach { (name, file) -> writer.name(name).writeChunks(file, job) }
                        writer.endObject()
                    }
                    writer.endArray()
                } else gson.toJson(backup.values.getValue(section), writer)
            }
            writer.endObject().endObject()
        }
    }

    fun inspect(context: Context, uri: Uri, job: CoroutineContext): Import {
        val file = File.createTempFile("import-", ".$EXTENSION", workingDirectory(context))
        try {
            val input = context.contentResolver.openInputStream(uri) ?: error("无法打开备份文件")
            input.use { stream -> file.outputStream().buffered().use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    job.ensureActive()
                    val count = stream.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                }
            } }
            val sections = linkedSetOf<BackupSection>()
            visit(file) { section, reader ->
                job.ensureActive()
                if (section != null && reader.peek() == section.jsonToken()) {
                    sections += section
                }
                reader.skipValue()
            }
            check(sections.isNotEmpty()) { "未找到可恢复的 HyperMusic 数据" }
            return Import(file, sections)
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    fun restore(context: Context, backup: Import, selected: Set<BackupSection>, job: CoroutineContext): Restored {
        Downloads.init(context)
        var restored = 0
        var duplicates = 0
        var separations = 0
        var duplicateSeparations = 0
        var sections = 0
        var requiresRestart = false
        val visited = mutableSetOf<BackupSection>()
        visit(backup.file) { section, reader ->
            job.ensureActive()
            if (section == null || section !in selected || reader.peek() != section.jsonToken() || !visited.add(section)) {
                reader.skipValue()
            } else if (section == BackupSection.Downloads) {
                reader.beginArray()
                while (reader.hasNext()) {
                    job.ensureActive()
                    val added = reader.restoreSong(context, job)
                    if (added) restored++ else duplicates++
                }
                reader.endArray()
                sections++
            } else if (section == BackupSection.VocalSeparations) {
                val cache = VocalSeparationEngine.backupCache(context)
                reader.beginArray()
                while (reader.hasNext()) {
                    job.ensureActive()
                    if (reader.restoreSeparation(context, cache, job)) separations++ else duplicateSeparations++
                }
                reader.endArray()
                sections++
            } else {
                val data = JsonParser.parseReader(reader).asJsonObject
                BackupPreferences.restore(context, section, data)
                requiresRestart = true
                sections++
            }
        }
        return Restored(sections, restored, duplicates, requiresRestart, separations, duplicateSeparations,
            BackupSection.VocalSeparations in visited)
    }

    fun shareFile(context: Context, name: String): File {
        val folder = context.cacheDir.resolve("backup-share").apply { mkdirs() }
        val expiration = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        folder.listFiles()?.filter { it.isFile && it.lastModified() < expiration }?.forEach { it.delete() }
        return folder.resolve(name)
    }

    private fun workingDirectory(context: Context) = context.cacheDir.resolve("backup-restore").apply { mkdirs() }

    private fun BackupSection.jsonToken() = if (containsAudio) JsonToken.BEGIN_ARRAY else JsonToken.BEGIN_OBJECT

    private fun visit(file: File, visitSection: (BackupSection?, JsonReader) -> Unit) {
        JsonReader(file.bufferedReader(Charsets.UTF_8)).use { reader ->
            reader.beginObject()
            var formatMatches = false
            while (reader.hasNext()) when (reader.nextName()) {
                "format" -> formatMatches = reader.nextString() == FORMAT
                "sections" -> {
                    reader.beginObject()
                    while (reader.hasNext()) visitSection(knownSections[reader.nextName()], reader)
                    reader.endObject()
                }
                else -> reader.skipValue()
            }
            reader.endObject()
            check(formatMatches && reader.peek() == JsonToken.END_DOCUMENT) { "这不是有效的 HyperMusic 备份文件" }
        }
    }

    private fun JsonWriter.writeChunks(file: File, job: CoroutineContext) {
        val encoder = Base64.getEncoder()
        beginArray()
        file.inputStream().buffered().use { input ->
            val bytes = ByteArray(48 * 1024)
            while (true) {
                job.ensureActive()
                val count = input.read(bytes)
                if (count < 0) break
                value(encoder.encodeToString(if (count == bytes.size) bytes else bytes.copyOf(count)))
            }
        }
        endArray()
    }

    private fun JsonReader.restoreSong(context: Context, job: CoroutineContext): Boolean {
        val directory = java.nio.file.Files.createTempDirectory(workingDirectory(context).toPath(), "song-").toFile()
        try {
            var entry: DownloadEntry? = null
            var extension = "bin"
            val files = mutableMapOf<String, File>()
            beginObject()
            while (hasNext()) when (nextName()) {
                "entry" -> entry = gson.fromJson(this, DownloadEntry::class.java)
                "extension" -> extension = nextString().lowercase().takeIf(audioExtension::matches) ?: "bin"
                "files" -> {
                    beginObject()
                    while (hasNext()) {
                        val name = nextName()
                        if (name != "audio" && name !in assetNames) { skipValue(); continue }
                        val file = directory.resolve(name)
                        readChunks(file, job)
                        files[name] = file
                    }
                    endObject()
                }
                else -> skipValue()
            }
            endObject()
            val song = requireNotNull(entry) { "备份缺少歌曲信息" }.withStorageDefaults()
            val track = song.track
            check(!track.id.isNullOrBlank() && !track.source.isNullOrBlank()) { "备份歌曲标识无效" }
            val audio = files.remove("audio")?.takeIf { it.length() > 0 } ?: error("备份缺少歌曲音频")
            return Downloads.restoreCompleted(song.copy(track = track.copy(url = null, localDownloadId = null),
                originalTrack = song.originalTrack?.copy(url = null, localDownloadId = null)), audio, files, extension)
        } finally {
            directory.deleteRecursively()
        }
    }

    private fun JsonReader.restoreSeparation(context: Context, cache: VocalSeparationCache, job: CoroutineContext): Boolean {
        val directory = java.nio.file.Files.createTempDirectory(workingDirectory(context).toPath(), "stems-").toFile()
        try {
            beginObject()
            while (hasNext()) when (val name = nextName()) {
                "metadata" -> directory.resolve(VocalSeparationCache.META_FILE).writeText(JsonParser.parseReader(this).asJsonObject.toString())
                in stemNames -> readChunks(directory.resolve(name), job)
                else -> skipValue()
            }
            endObject()
            return cache.restoreBackupEntry(directory)
        } finally {
            directory.deleteRecursively()
        }
    }

    private fun JsonReader.readChunks(file: File, job: CoroutineContext) {
        val decoder = Base64.getDecoder()
        file.outputStream().buffered().use { output ->
            beginArray()
            while (hasNext()) {
                job.ensureActive()
                val chunk = nextString()
                check(chunk.length <= 128 * 1024) { "备份音频数据块无效" }
                output.write(decoder.decode(chunk))
            }
            endArray()
        }
    }
}
