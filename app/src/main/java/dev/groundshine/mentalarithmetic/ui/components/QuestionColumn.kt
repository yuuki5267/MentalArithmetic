package dev.groundshine.mentalarithmetic.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import dev.groundshine.mentalarithmetic.data.Question
import dev.groundshine.mentalarithmetic.ui.theme.tabularNumbers
import kotlin.math.absoluteValue

/**
 * A question written out as a vertical sum: right-aligned, tabular digits so place values line up,
 * an operator before every row after the first ("+ 1093", "− 560").
 */
@Composable
fun QuestionColumn(
    question: Question,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineSmall,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val numberStyle = style.tabularNumbers()
    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        question.numbers.forEachIndexed { index, number ->
            Text(
                text = formatRow(index, number),
                style = numberStyle,
                fontWeight = FontWeight.SemiBold,
                color = color,
            )
        }
    }
}

/** "4821", "+ 1093", "− 560"; a negative first number is written "−839". */
internal fun formatRow(index: Int, number: Int): String {
    val sign = when {
        index == 0 -> if (number < 0) MINUS else ""
        number < 0 -> "$MINUS "
        else -> "+ "
    }
    return sign + number.absoluteValue
}

/** Typographic minus (U+2212): same width as "+", unlike the hyphen. */
const val MINUS = "−"
