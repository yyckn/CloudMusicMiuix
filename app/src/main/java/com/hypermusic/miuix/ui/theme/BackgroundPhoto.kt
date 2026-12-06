package com.hypermusic.miuix.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.AtomicFile
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.material.LocalScaffoldBackgroundLayer
import top.yukonga.miuix.kmp.material.drawScaffoldBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

internal const val DefaultBackgroundTransparency = 65
internal const val DefaultBackgroundBlur = 20

internal object BackgroundPhoto {
    private const val MAX_EDGE = 3200
    private val importLock = Mutex()

    private fun file(context: Context) = File(context.noBackupFilesDir, "background-photo.webp")

    suspend fun import(context: Context, uri: Uri) = importLock.withLock {
        withContext(Dispatchers.IO) { savePhoto(context, uri) }
    }

    private fun savePhoto(context: Context, uri: Uri) {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            val scale = (MAX_EDGE.toFloat() / maxOf(width, height)).coerceAtMost(1f)
            decoder.setTargetSize((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        try {
            AtomicFile(file(context)).let { destination ->
                val stream = destination.startWrite()
                try {
                    if (!bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 95, stream)) {
                        throw IOException("Could not save background photo")
                    }
                    destination.finishWrite(stream)
                } catch (exception: Exception) {
                    destination.failWrite(stream)
                    throw exception
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun load(context: Context): Bitmap? = withContext(Dispatchers.IO) {
        val photo = file(context)
        try {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(photo))
        } catch (_: IOException) {
            null
        }
    }
}

@Composable
internal fun BackgroundPhotoHost(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val enabled = ThemeSettings.backgroundPhotoEnabled
    val revision = ThemeSettings.backgroundPhotoRevision
    val bitmap by produceState<Bitmap?>(null, context, revision, enabled) {
        value = if (enabled) BackgroundPhoto.load(context) else null
    }
    val image = bitmap?.takeIf { enabled }
    val layer = rememberGraphicsLayer()
    val surface = MiuixTheme.colorScheme.surface
    val background = if (image != null) {
        val painter = remember(image) { BitmapPainter(image.asImageBitmap()) }
        Modifier.drawWithCache {
            val blur = ThemeSettings.backgroundBlur.dp.toPx()
            layer.renderEffect = if (blur > 0f) BlurEffect(blur, blur, TileMode.Clamp) else null
            layer.alpha = 1f - ThemeSettings.backgroundTransparency / 100f
            layer.clip = true
            val zoom = maxOf(size.width / image.width, size.height / image.height)
            val scaled = Size(image.width * zoom, image.height * zoom)
            var needsRecording = true
            onDrawWithContent {
                if (needsRecording) {
                    layer.record {
                        translate((size.width - scaled.width) / 2f, (size.height - scaled.height) / 2f) {
                            with(painter) { draw(scaled) }
                        }
                    }
                    needsRecording = false
                }
                drawScaffoldBackground(surface, layer)
                drawContent()
            }
        }
    } else Modifier
    CompositionLocalProvider(
        LocalBackgroundPhotoSelected provides (bitmap != null),
        LocalScaffoldBackgroundLayer provides layer.takeIf { image != null },
    ) {
        Box(Modifier.fillMaxSize().then(background)) { content() }
    }
}

internal val LocalBackgroundPhotoSelected = compositionLocalOf { false }

@Composable
internal fun Modifier.backgroundPhotoPreview(): Modifier {
    val layer = LocalScaffoldBackgroundLayer.current ?: return this
    return drawWithCache {
        onDrawBehind {
            if (layer.size.width > 0 && layer.size.height > 0) {
                scale(size.width / layer.size.width, size.height / layer.size.height, pivot = Offset.Zero) {
                    drawLayer(layer)
                }
            }
        }
    }
}
