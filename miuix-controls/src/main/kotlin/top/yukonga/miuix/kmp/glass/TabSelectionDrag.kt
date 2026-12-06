package top.yukonga.miuix.kmp.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

internal data class TabSelectionDrag(val index: Int, val left: Float, val delta: Float, val changedTab: Boolean)

@Composable
internal fun Modifier.dragTabSelection(
    tabCount: Int,
    tabWidth: Float,
    gap: Float,
    drag: MutableState<TabSelectionDrag?>,
    onSelect: (Int) -> Unit,
): Modifier {
    val select by rememberUpdatedState(onSelect)
    if (tabCount < 2 || tabWidth <= 0f) return this
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    return pointerInput(tabCount, tabWidth, gap, direction, drag) {
        val stride = tabWidth + gap
        fun logicalX(x: Float) = if (direction < 0f) size.width - x else x
        fun indexAt(x: Float) = ((x + gap / 2f) / stride).toInt().coerceIn(0, tabCount - 1)
        var grabOffset = 0f
        var index = 0
        try {
            detectDragGestures(
                orientationLock = Orientation.Horizontal,
                onDragStart = { down, _, _ ->
                    val downX = logicalX(down.position.x)
                    index = indexAt(downX)
                    grabOffset = downX - index * stride
                },
                onDrag = { change, amount ->
                    change.consume()
                    val delta = amount.x * direction
                    val position = logicalX(change.position.x)
                    val next = indexAt(position)
                    drag.value = TabSelectionDrag(next, position - grabOffset, delta, next != index)
                    index = next
                },
                onDragEnd = {
                    drag.value?.let { select(it.index) }
                    drag.value = null
                },
                onDragCancel = { drag.value = null },
            )
        } finally {
            drag.value = null
        }
    }
}

@Composable
internal fun tabIndicatorEdges(
    selectedLeft: Float,
    tabWidth: Float,
    trackWidth: Float,
    drag: TabSelectionDrag?,
): () -> Offset {
    val target = drag?.let { navigationDragTarget(it.left, tabWidth, trackWidth, it.delta, it.changedTab) }
    val left = animateFloatAsState(target?.left ?: selectedLeft, target?.leftSpring ?: GlassMotion.default())
    val right = animateFloatAsState(target?.right ?: selectedLeft + tabWidth, target?.rightSpring ?: GlassMotion.default())
    return { Offset(left.value, right.value.coerceAtLeast(left.value)) }
}
