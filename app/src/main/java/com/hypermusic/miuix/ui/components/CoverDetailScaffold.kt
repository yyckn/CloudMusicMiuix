package com.hypermusic.miuix.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.material.LocalScaffoldBackgroundLayer
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.hypermusic.miuix.data.cache.ImageCaches
import com.hypermusic.miuix.data.download.OfflineLibrary
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.filterNotNull
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CoverDetailScaffold(
    coverUrl: String,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    imageKind: ImageCaches.Kind = ImageCaches.Kind.COVER,
    showCoverBackground: Boolean = true,
    topBarOffset: () -> Float = { 0f },
    topBar: @Composable (backdrop: LayerBackdrop?, color: Color, cover: Painter) -> Unit,
    floatingActionButton: @Composable () -> Unit,
    content: @Composable (padding: PaddingValues, cover: Painter) -> Unit,
) {
    val backdrop = rememberPageBlurBackdrop()
    val leadingItemOffsets = remember(listState) { mutableStateOf(emptyList<Int>()) }
    val customBackground = LocalScaffoldBackgroundLayer.current != null
    val showDetailBackground = showCoverBackground && !customBackground
    if (showDetailBackground && coverUrl.isNotBlank()) {
        LaunchedEffect(listState) {
            snapshotFlow {
                val info = listState.layoutInfo
                val first = info.visibleItemsInfo.firstOrNull()?.takeIf { it.index == 0 }
                    ?: return@snapshotFlow null
                // Remember the measured prefix so the image keeps moving when the first item leaves the list.
                info.visibleItemsInfo.map { it.offset - first.offset }
            }.filterNotNull().collect { leadingItemOffsets.value = it }
        }
    }
    val coverState = if (coverUrl.isNotBlank()) {
        val context = LocalContext.current
        val model = OfflineLibrary.coverForUrl(coverUrl) ?: coverUrl
        val decodeSize = with(LocalDensity.current) { maxOf(640, 240.dp.roundToPx()) }
        rememberAsyncImagePainter(
            model = remember(context, model, decodeSize) {
                ImageRequest.Builder(context).data(model).size(decodeSize).build()
            },
            imageLoader = ImageCaches.get(context, imageKind),
        ).state
    } else null
    val cover = (coverState as? AsyncImagePainter.State.Success)?.painter
    val headerCover = when (coverState) {
        is AsyncImagePainter.State.Success -> coverState.painter
        null, is AsyncImagePainter.State.Error -> rememberMusicImageFallbackPainter()
        else -> remember { ColorPainter(Color.Transparent) }
    }
    val backgroundCover = cover.takeIf { showDetailBackground }
    val intrinsic = backgroundCover?.intrinsicSize
    val aspectRatio = if (intrinsic != null && intrinsic.isSpecified && intrinsic.width > 0f && intrinsic.height > 0f) {
        (intrinsic.width / intrinsic.height).takeIf { it.isFinite() && it > 0f }
    } else null
    val windowHeight = LocalWindowInfo.current.containerSize.height
    Scaffold(
        modifier = modifier,
        topBar = {
            val barColor = if (backdrop != null || aspectRatio != null || customBackground) Color.Transparent else MiuixTheme.colorScheme.surface
            topBar(backdrop, barColor, headerCover)
        },
        floatingActionButton = floatingActionButton,
    ) { padding ->
        Box(Modifier.fillMaxSize().pageLayerBackdrop(backdrop)) {
            if (backgroundCover != null && aspectRatio != null) {
                Image(
                    painter = backgroundCover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth()
                        .layout { measurable, constraints ->
                            val width = constraints.maxWidth
                            val maxHeight = if (windowHeight > 0) windowHeight / 2 else constraints.maxHeight / 2
                            val height = minOf(width / aspectRatio, maxHeight.toFloat(), constraints.maxHeight.toFloat()).roundToInt()
                            val image = measurable.measure(Constraints.fixed(width, height))
                            layout(width, height) { image.placeRelative(0, 0) }
                        }
                        .graphicsLayer {
                            val index = listState.firstVisibleItemIndex
                            val itemOffset = if (index == 0) 0 else leadingItemOffsets.value.getOrNull(index)
                            translationY = if (itemOffset == null) -size.height else {
                                (topBarOffset() - itemOffset - listState.firstVisibleItemScrollOffset)
                                    .coerceIn(-size.height, 0f)
                            }
                            alpha = 0.35f
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithCache {
                            val bottom = size.height.coerceAtLeast(1f)
                            val fade = Brush.verticalGradient(
                                colors = listOf(Color.Black, Color.Transparent),
                                startY = (bottom - 96.dp.toPx()).coerceAtLeast(0f),
                                endY = bottom,
                            )
                            onDrawWithContent {
                                drawContent()
                                drawRect(fade, blendMode = BlendMode.DstIn)
                            }
                        }
                        .blur(28.dp),
                )
            }
            content(padding, headerCover)
        }
    }
}
