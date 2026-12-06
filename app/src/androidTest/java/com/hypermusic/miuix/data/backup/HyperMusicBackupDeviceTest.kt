package com.hypermusic.miuix.data.backup

import android.content.Context
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.hypermusic.miuix.data.audio.separation.VocalSeparationCache
import com.hypermusic.miuix.data.audio.separation.VocalSeparationEngine
import com.hypermusic.miuix.data.download.DownloadEntry
import com.hypermusic.miuix.data.download.Downloads
import com.hypermusic.miuix.data.download.OfflineLibrary
import com.hypermusic.miuix.data.model.Track
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class HyperMusicBackupDeviceTest {
    @Test fun roundTripsBothVocalSeparationTracksAndSkipsDuplicates() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assumeTrue(context.packageName.endsWith(".backuptest"))
        val cache = VocalSeparationEngine.backupCache(context)
        val songKey = "netease:backup-separation-fixture"
        val modelId = "fixture-model"
        val id = VocalSeparationCache.entryId(songKey, modelId)
        val vocals = ByteArray(120_000) { (it % 113).toByte() }
        val backing = ByteArray(vocals.size) { (it % 71).toByte() }
        val vocalFile = File.createTempFile("fixture-vocals-", ".pcm", context.cacheDir).apply { writeBytes(vocals) }
        val backingFile = File.createTempFile("fixture-backing-", ".pcm", context.cacheDir).apply { writeBytes(backing) }
        val file = File.createTempFile("fixture-stems-", ".hypermusicback", context.cacheDir)
        try {
            cache.commitEntry(songKey, "Fixture", "Artist", "Album", modelId, vocals.size / 4, 0,
                vocalFile, backingFile, "GPU")
            val section = setOf(BackupSection.VocalSeparations)
            file.outputStream().use { HyperMusicBackup.write(it, HyperMusicBackup.snapshot(context), section, coroutineContext) }
            cache.deleteEntry(id)

            val backup = HyperMusicBackup.inspect(context, Uri.fromFile(file), coroutineContext)
            try {
                assertEquals(section, backup.sections)
                val restored = HyperMusicBackup.restore(context, backup, section, coroutineContext)
                assertEquals(1, restored.separations)
                assertFalse(restored.requiresRestart)
                assertEquals("GPU", cache.findEntry(songKey, modelId)?.backend)
                assertArrayEquals(vocals, cache.vocalsFile(id).readBytes())
                assertArrayEquals(backing, cache.instrumentalFile(id).readBytes())
                assertEquals(1, HyperMusicBackup.restore(context, backup, section, coroutineContext).duplicateSeparations)
            } finally { backup.file.delete() }
        } finally {
            cache.deleteEntry(id)
            vocalFile.delete()
            backingFile.delete()
            file.delete()
        }
    }

    @Test fun importsSelectedCategoriesAndIgnoresUnknownSectionsWithoutDuplicatingSongs() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assumeTrue(context.packageName.endsWith(".backuptest"))
        Downloads.init(context)
        val audio = File.createTempFile("fixture-", ".flac", context.cacheDir)
        val file = File.createTempFile("fixture-", ".hypermusicback", context.cacheDir)
        val rawAudio = ByteArray(120_000) { (it % 247).toByte() }
        audio.writeBytes(rawAudio)
        val track = Track("backup-fixture", "Fixture", "Artist", "", "", "", sourceUrl = "", imgUrl = "")
        val entry = DownloadEntry("fixture", track, 0, null, format = "flac")
        val prefs = context.getSharedPreferences("cache_settings", Context.MODE_PRIVATE)
        try {
            OfflineLibrary.find(track)?.let { Downloads.remove(it.id) }
            Downloads.restoreCompleted(entry, audio, emptyMap(), "flac")
            prefs.edit().putInt("audio_gb", 23).commit()
            val selected = setOf(BackupSection.Settings, BackupSection.Downloads)
            file.outputStream().use { HyperMusicBackup.write(it, HyperMusicBackup.snapshot(context), selected, coroutineContext) }
            file.writeText(file.readText().replace("\"sections\":{", "\"sections\":{\"futureSongRules\":{\"matcher\":[1,2]},"))
            Downloads.remove(requireNotNull(OfflineLibrary.find(track)).id)
            prefs.edit().putInt("audio_gb", 8).commit()

            val backup = HyperMusicBackup.inspect(context, Uri.fromFile(file), coroutineContext)
            try {
                assertEquals(selected, backup.sections)
                val downloaded = HyperMusicBackup.restore(context, backup, setOf(BackupSection.Downloads), coroutineContext)
                assertEquals(1, downloaded.songs)
                assertFalse(downloaded.requiresRestart)
                assertEquals(8, prefs.getInt("audio_gb", 0))
                assertArrayEquals(rawAudio, File(requireNotNull(OfflineLibrary.find(track)).path).readBytes())

                val all = HyperMusicBackup.restore(context, backup, selected, coroutineContext)
                assertEquals(0, all.songs)
                assertEquals(1, all.duplicates)
                assertEquals(23, prefs.getInt("audio_gb", 0))
                assertEquals(1, OfflineLibrary.versions(track).size)
            } finally { backup.file.delete() }
        } finally {
            OfflineLibrary.find(track)?.let { Downloads.remove(it.id) }
            prefs.edit().remove("audio_gb").commit()
            audio.delete()
            file.delete()
        }
    }
}
