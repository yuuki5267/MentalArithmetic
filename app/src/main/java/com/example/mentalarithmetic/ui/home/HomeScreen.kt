package com.example.mentalarithmetic.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import com.example.mentalarithmetic.R
import com.example.mentalarithmetic.data.GameMode
import com.example.mentalarithmetic.data.GameSettings
import com.example.mentalarithmetic.ui.components.ChunkyButton
import com.example.mentalarithmetic.ui.components.FloatingMathSymbols
import com.example.mentalarithmetic.ui.labelRes
import com.example.mentalarithmetic.ui.motion.rememberReducedMotion
import com.example.mentalarithmetic.ui.motion.staggeredEntrance
import com.example.mentalarithmetic.ui.motion.staggeredEntranceEnd
import com.example.mentalarithmetic.ui.theme.MentalArithmeticTheme

/** Number of elements that take part in the entrance animation (logo, title, tagline, chips, buttons). */
private const val ENTRANCE_ITEMS = 6

/**
 * Main menu. Stateless: it renders [settings] and reports clicks; the caller decides what they do.
 *
 * @param settings current settings, or `null` while they are still loading (the chips are hidden).
 * @param animate plays the entrance and background motion. Previews and tests pass `false` for a
 *   static, fully visible screen; it's also forced off when the user disabled animations.
 */
@Composable
fun HomeScreen(
    settings: GameSettings?,
    onPlayClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val motion = animate && !rememberReducedMotion()
    val entranceEnd = staggeredEntranceEnd(ENTRANCE_ITEMS)
    val entrance = remember { Animatable(if (motion) 0f else entranceEnd) }
    if (motion) {
        LaunchedEffect(Unit) {
            entrance.animateTo(entranceEnd, tween(durationMillis = 1_400, easing = LinearEasing))
        }
    }
    val progress = { entrance.value }

    val colors = MaterialTheme.colorScheme
    // Pastel wash of the brand colour; derived from theme roles so dark mode follows automatically.
    val background = lerp(colors.surface, colors.primaryContainer, 0.75f)
    // Chips and the secondary button sit slightly above the background: white on the light pastel,
    // a lighter purple wash on the dark one (pure surface colours look like holes there).
    val raised = if (background.luminance() > 0.5f) colors.surfaceContainerLowest else lerp(background, Color.White, 0.14f)

    Scaffold(modifier = modifier, containerColor = background) { innerPadding ->
        Box(Modifier.fillMaxSize()) {
            FloatingMathSymbols(animate = motion, modifier = Modifier.padding(innerPadding))

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                // Top group and button group are pushed apart when there's room, and scroll
                // when there isn't (small screens, landscape, large fonts).
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Header(settings, raised, progress, Modifier.widthIn(max = 420.dp).padding(top = 24.dp))
                    Spacer(Modifier.height(40.dp))
                    Actions(onPlayClick, onSettingsClick, raised, progress, Modifier.widthIn(max = 420.dp))
                }
            }
        }
    }
}

@Composable
private fun Header(
    settings: GameSettings?,
    raised: Color,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        LogoTile(Modifier.staggeredEntrance(0, progress))
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier.staggeredEntrance(1, progress),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.home_tagline),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.staggeredEntrance(2, progress),
        )
        Spacer(Modifier.height(24.dp))
        if (settings != null) {
            SettingsChips(settings, raised, Modifier.staggeredEntrance(3, progress))
        }
    }
}

/** Tilted app tile with a sample sum, the visual anchor of the screen. Decorative. */
@Composable
private fun LogoTile(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(84.dp)
            .graphicsLayer { rotationZ = -8f }
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp))
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "7+5",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun SettingsChips(settings: GameSettings, raised: Color, modifier: Modifier = Modifier) {
    val digits = pluralStringResource(R.plurals.digits_count, settings.digits, settings.digits)
    val numbers = pluralStringResource(R.plurals.numbers_count, settings.amount, settings.amount)
    val mode = stringResource(settings.mode.labelRes)
    val description = stringResource(R.string.home_current_settings_a11y, digits, numbers, mode)
    val colors = MaterialTheme.colorScheme

    // One accessibility node reading "Current settings: 4 digits, 4 numbers, Addition only".
    FlowRow(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Chip(digits, raised, colors.onPrimaryContainer)
        Chip(numbers, raised, colors.onPrimaryContainer)
        Chip(mode, colors.tertiaryContainer, colors.onTertiaryContainer)
    }
}

@Composable
private fun Chip(text: String, container: Color, content: Color) {
    Surface(shape = CircleShape, color = container, contentColor = content) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun Actions(
    onPlayClick: () -> Unit,
    onSettingsClick: () -> Unit,
    raised: Color,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ChunkyButton(
            onClick = onPlayClick,
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(4, progress),
        ) {
            Text(
                stringResource(R.string.home_play),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onSettingsClick,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = raised,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .staggeredEntrance(5, progress),
        ) {
            Text(stringResource(R.string.home_settings), style = MaterialTheme.typography.titleMedium)
        }
    }
}

// ------------------------------------------------------------------ previews

private val PreviewSettings = GameSettings(digits = 4, amount = 4, mode = GameMode.AdditionOnly)

@PreviewLightDark
@PreviewScreenSizes
@Composable
private fun HomeScreenPreview() {
    MentalArithmeticTheme {
        HomeScreen(settings = PreviewSettings, onPlayClick = {}, onSettingsClick = {}, animate = false)
    }
}

@PreviewFontScale
@Composable
private fun HomeScreenFontScalePreview() {
    MentalArithmeticTheme {
        HomeScreen(
            settings = PreviewSettings.copy(digits = 1, amount = 10, mode = GameMode.MayHaveNegative),
            onPlayClick = {},
            onSettingsClick = {},
            animate = false,
        )
    }
}
