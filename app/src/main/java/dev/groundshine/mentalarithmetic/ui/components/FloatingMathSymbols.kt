package dev.groundshine.mentalarithmetic.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

@Immutable
private data class MathSymbol(
    val glyph: String,
    val alignment: BiasAlignment,
    val size: TextUnit,
    val tone: Tone,
    /** Offset in the shared animation cycle, so symbols don't bob in sync. */
    val phase: Float,
)

private enum class Tone { Primary, Tertiary, Secondary }

private val Symbols = listOf(
    MathSymbol("+", BiasAlignment(-0.82f, -0.86f), 40.sp, Tone.Primary, 0.00f),
    MathSymbol("×", BiasAlignment(0.84f, -0.66f), 34.sp, Tone.Tertiary, 0.31f),
    MathSymbol("÷", BiasAlignment(-0.90f, 0.30f), 30.sp, Tone.Secondary, 0.58f),
    MathSymbol("−", BiasAlignment(0.88f, 0.12f), 42.sp, Tone.Primary, 0.77f),
    MathSymbol("=", BiasAlignment(-0.30f, -0.97f), 26.sp, Tone.Tertiary, 0.45f),
)

/**
 * Decorative background of softly bobbing math symbols. Purely visual: hidden from accessibility
 * services, and still when [animate] is `false` (e.g. the user turned animations off).
 */
@Composable
fun FloatingMathSymbols(modifier: Modifier = Modifier, animate: Boolean = true) {
    val cycle: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "floatingSymbols").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7_000, easing = LinearEasing), RepeatMode.Restart),
            label = "cycle",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().clearAndSetSemantics { }) {
        Symbols.forEach { symbol ->
            val color: Color = when (symbol.tone) {
                Tone.Primary -> colors.primary
                Tone.Tertiary -> colors.tertiary
                Tone.Secondary -> colors.secondary
            }.copy(alpha = 0.35f)
            Text(
                text = symbol.glyph,
                color = color,
                fontSize = symbol.size,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(symbol.alignment)
                    .graphicsLayer {
                        // Draw-phase read: animating these never recomposes the screen.
                        val angle = (cycle.value + symbol.phase) * 2f * PI.toFloat()
                        translationY = sin(angle) * 10.dp.toPx()
                        rotationZ = sin(angle + 1f) * 10f
                    },
            )
        }
    }
}
