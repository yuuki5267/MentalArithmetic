package com.example.mentalarithmetic.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.mentalarithmetic.R
import com.example.mentalarithmetic.data.GameMode
import com.example.mentalarithmetic.data.GameSettings
import com.example.mentalarithmetic.data.QuestionGenerator
import com.example.mentalarithmetic.ui.components.ChunkyButton
import com.example.mentalarithmetic.ui.descriptionRes
import com.example.mentalarithmetic.ui.labelRes
import com.example.mentalarithmetic.ui.symbol
import com.example.mentalarithmetic.ui.theme.MentalArithmeticTheme
import com.example.mentalarithmetic.ui.theme.playfulBackground
import com.example.mentalarithmetic.ui.theme.playfulRaised
import com.example.mentalarithmetic.ui.theme.tabularNumbers
import kotlin.math.absoluteValue
import kotlin.random.Random

/**
 * Settings screen. Stateless: renders [state] and reports intents; every change is saved by the
 * caller immediately, so there's no Save button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onDigitsChange: (delta: Int) -> Unit,
    onAmountChange: (delta: Int) -> Unit,
    onModeSelect: (GameMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.playfulBackground
    Scaffold(
        modifier = modifier,
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background),
            )
        },
    ) { innerPadding ->
        if (state is SettingsUiState.Ready) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Section(R.string.settings_digits) {
                        Stepper(
                            value = state.settings.digits,
                            label = stringResource(R.string.settings_digits),
                            canDecrease = state.canDecreaseDigits,
                            canIncrease = state.canIncreaseDigits,
                            onChange = onDigitsChange,
                        )
                    }
                    Section(R.string.settings_amount) {
                        Stepper(
                            value = state.settings.amount,
                            label = stringResource(R.string.settings_amount),
                            canDecrease = state.canDecreaseAmount,
                            canIncrease = state.canIncreaseAmount,
                            onChange = onAmountChange,
                        )
                    }
                    Section(R.string.settings_mode) {
                        ModeDropdown(selected = state.settings.mode, onSelect = onModeSelect)
                    }
                    Section(R.string.settings_preview) {
                        QuestionPreview(state.settings)
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.playfulRaised,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

/** − value + control. Can't go out of range, so no validation is needed anywhere. */
@Composable
private fun Stepper(
    value: Int,
    label: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onChange: (delta: Int) -> Unit,
) {
    val decrease = stringResource(R.string.settings_decrease, label)
    val increase = stringResource(R.string.settings_increase, label)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        StepButton("−", decrease, canDecrease) { onChange(-1) }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.displayMedium.tabularNumbers(),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                // TalkBack announces the new value after each tap.
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    stateDescription = value.toString()
                },
        )
        StepButton("+", increase, canIncrease) { onChange(+1) }
    }
}

@Composable
private fun StepButton(glyph: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    ChunkyButton(
        onClick = onClick,
        enabled = enabled,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = CircleShape,
        minHeight = 60.dp,
        contentPadding = 0.dp,
        modifier = Modifier.size(width = 64.dp, height = 65.dp),
    ) {
        // Described on the content, so it merges into the clickable (and enabled/disabled) node;
        // the bare "−"/"+" glyph is replaced by a spoken label.
        Text(
            text = glyph,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        )
    }
}

/** Exposed dropdown generated from [GameMode.entries]: new modes appear without UI changes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeDropdown(selected: GameMode, onSelect: (GameMode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = stringResource(selected.labelRes),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            leadingIcon = { ModeSymbol(selected) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            supportingText = { Text(stringResource(selected.descriptionRes)) },
            shape = RoundedCornerShape(16.dp),
            // The page's pastel, set into the raised card: reads as a field in light and dark.
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.playfulBackground,
                unfocusedContainerColor = colors.playfulBackground,
            ),
            textStyle = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            GameMode.entries.forEach { mode ->
                DropdownMenuItem(
                    enabled = mode.isAvailable,
                    leadingIcon = { ModeSymbol(mode, enabled = mode.isAvailable) },
                    text = {
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Text(stringResource(mode.labelRes), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = stringResource(mode.descriptionRes),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    },
                    trailingIcon = {
                        when {
                            !mode.isAvailable -> ComingSoonBadge()
                            mode == selected -> Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                        }
                    },
                    onClick = {
                        onSelect(mode)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun ModeSymbol(mode: GameMode, enabled: Boolean = true) {
    Text(
        text = mode.symbol,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        // Same 38% alpha Material uses for disabled content.
        color = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.38f),
        textAlign = TextAlign.Center,
        modifier = Modifier.width(28.dp),
    )
}

@Composable
private fun ComingSoonBadge() {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
        Text(
            text = stringResource(R.string.settings_coming_soon),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/**
 * A sample question for the current settings, written out like the game shows it. Seeded by the
 * settings, so it stays stable across recompositions and changes only when a setting changes.
 */
@Composable
private fun QuestionPreview(settings: GameSettings) {
    val question = remember(settings) {
        // Seed from the values (an enum's hashCode differs per process), so the same settings
        // always show the same sample, even after the app restarts.
        val seed = (settings.digits * 31 + settings.amount) * 31 + settings.mode.ordinal
        QuestionGenerator.generate(settings, Random(seed))
    }
    val numberStyle = MaterialTheme.typography.headlineSmall.tabularNumbers()
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
    ) {
        question.numbers.forEachIndexed { index, number ->
            val sign = when {
                index == 0 -> if (number < 0) "−" else ""
                number < 0 -> "− "
                else -> "+ "
            }
            Text(
                text = sign + number.absoluteValue,
                style = numberStyle,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
        }
        Surface(color = colors.onSurface, modifier = Modifier.width(140.dp).height(2.dp)) {}
        Text(text = "?", style = numberStyle, fontWeight = FontWeight.Bold, color = colors.tertiary)
    }
}

// ------------------------------------------------------------------ previews

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    MentalArithmeticTheme {
        SettingsScreen(
            state = SettingsUiState.Ready(GameSettings(digits = 3, amount = 4, mode = GameMode.MayHaveNegative)),
            onBack = {}, onDigitsChange = {}, onAmountChange = {}, onModeSelect = {},
        )
    }
}

@PreviewFontScale
@Composable
private fun SettingsScreenLimitsPreview() {
    MentalArithmeticTheme {
        SettingsScreen(
            state = SettingsUiState.Ready(GameSettings(digits = 1, amount = 10, mode = GameMode.Subtraction)),
            onBack = {}, onDigitsChange = {}, onAmountChange = {}, onModeSelect = {},
        )
    }
}
