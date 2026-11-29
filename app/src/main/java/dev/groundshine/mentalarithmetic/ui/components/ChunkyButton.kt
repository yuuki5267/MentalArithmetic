package dev.groundshine.mentalarithmetic.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * A "physical" button: a coloured face sitting on a darker edge. Pressing it pushes the face down
 * onto the edge, like a real key.
 *
 * Built on Material's clickable [Surface], so it keeps ripple, focus, the button role for
 * accessibility services, and a 48dp+ touch target.
 */
@Composable
fun ChunkyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.tertiary,
    contentColor: Color = MaterialTheme.colorScheme.onTertiary,
    depth: Dp = 5.dp,
    shape: Shape = RoundedCornerShape(20.dp),
    minHeight: Dp = 56.dp,
    contentPadding: Dp = 24.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    // A disabled button rests "pressed in", so it reads as unavailable even without colour.
    val pressOffset = animateDpAsState(
        targetValue = if (pressed || !enabled) depth else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "chunkyPress",
    )
    val face = if (enabled) containerColor else lerp(containerColor, MaterialTheme.colorScheme.surface, 0.55f)
    val faceContent = if (enabled) contentColor else contentColor.copy(alpha = 0.5f)
    val edgeColor = lerp(face, Color.Black, 0.3f)

    Box(modifier) {
        // The edge: same shape, darker, peeking out `depth` below the face.
        Box(
            Modifier
                .matchParentSize()
                .padding(top = depth)
                .background(edgeColor, shape),
        )
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            color = face,
            contentColor = faceContent,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depth)
                // Read the animated value in the layout phase only: no recomposition per frame.
                .offset { IntOffset(0, pressOffset.value.roundToPx()) },
        ) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = minHeight)
                    .padding(horizontal = contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}
