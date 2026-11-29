package dev.groundshine.mentalarithmetic.ui.motion

import androidx.compose.animation.core.EaseOutBack
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Fades and slides an element up into place as a shared [progress] (0 → 1) advances. Elements with
 * a higher [index] start later, so a column of them enters one after another.
 *
 * [progress] is read inside `graphicsLayer`, i.e. only in the draw phase: the animation re-draws
 * these layers without recomposing or re-measuring anything.
 */
fun Modifier.staggeredEntrance(index: Int, progress: () -> Float): Modifier = graphicsLayer {
    val start = index * STAGGER
    val local = ((progress() - start) / ITEM_SPAN).coerceIn(0f, 1f)
    alpha = local
    translationY = (1f - EaseOutBack.transform(local)) * 28.dp.toPx()
}

/** Progress at which consecutive items start. */
private const val STAGGER = 0.12f

/** Share of the total progress each item takes to arrive. */
private const val ITEM_SPAN = 0.4f

/** Total progress needed for [count] items to finish; animate the shared progress to this value. */
fun staggeredEntranceEnd(count: Int): Float = (count - 1) * STAGGER + ITEM_SPAN
