package dev.groundshine.mentalarithmetic.ui.game

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.groundshine.mentalarithmetic.R
import dev.groundshine.mentalarithmetic.data.PlayMode
import dev.groundshine.mentalarithmetic.data.Question
import dev.groundshine.mentalarithmetic.ui.components.ChunkyButton
import dev.groundshine.mentalarithmetic.ui.components.MINUS
import dev.groundshine.mentalarithmetic.ui.components.QuestionColumn
import dev.groundshine.mentalarithmetic.ui.motion.rememberReducedMotion
import dev.groundshine.mentalarithmetic.ui.theme.MentalArithmeticTheme
import dev.groundshine.mentalarithmetic.ui.theme.playfulBackground
import dev.groundshine.mentalarithmetic.ui.theme.playfulRaised
import dev.groundshine.mentalarithmetic.ui.theme.streakColors
import dev.groundshine.mentalarithmetic.ui.theme.tabularNumbers

/** Every action the game screen can report. Grouped so the screen's signature stays readable. */
data class GameActions(
    val onBack: () -> Unit = {},
    val onDigit: (Int) -> Unit = {},
    val onToggleSign: () -> Unit = {},
    val onBackspace: () -> Unit = {},
    val onCheck: () -> Unit = {},
    val onSkip: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onPlayAgain: () -> Unit = {},
)

/**
 * Game screen for every [PlayMode]. Stateless: renders [state] and forwards input to [actions].
 * Also accepts a hardware keyboard (digits, "-", Backspace, Enter), e.g. on Chromebooks or the
 * emulator.
 *
 * @param animate shake/bounce feedback; off in tests and when the user disabled animations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    state: GameUiState,
    actions: GameActions,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val background = MaterialTheme.colorScheme.playfulBackground
    val ready = state as? GameUiState.Ready
    val round = ready?.round
    val mode = ready?.mode ?: PlayMode.Practice
    val focusRequester = remember { FocusRequester() }

    Scaffold(
        modifier = modifier
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event -> round != null && event.type == KeyEventType.KeyDown && handleKey(event, round, actions) },
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(mode.titleRes), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (round != null) {
                        Hearts(round.chancesLeft)
                        Spacer(Modifier.width(12.dp))
                        if (mode.savesBestScore) {
                            CounterChip(stringResource(R.string.game_score, round.score))
                        } else {
                            CounterChip(stringResource(R.string.game_streak, round.streak))
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background),
            )
        },
    ) { innerPadding ->
        if (round == null) return@Scaffold
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val wide = maxWidth > maxHeight && maxWidth >= 600.dp
            val short = maxHeight < 480.dp
            val best = ready.best // non-null here: round came from it
            if (round.phase == RoundPhase.GameOver) {
                // The keypad has nothing left to do: the summary takes its place.
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        QuestionPanel(round, animate, compact = short, modifier = Modifier.weight(1f).fillMaxHeight())
                        GameOverPanel(round, best, animate, compact = short, actions, Modifier.width(360.dp).fillMaxHeight())
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        QuestionPanel(round, animate, compact = false, modifier = Modifier.weight(1f).fillMaxWidth())
                        GameOverPanel(round, best, animate, compact = false, actions, Modifier.fillMaxWidth())
                    }
                }
            } else if (wide) {
                // Landscape / tablets: question and Check/Next on the left, keypad on the right.
                // (Keys can't shrink below Material's 48dp touch target, so the action button
                // moves out of the keypad column to fit short landscape screens.)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuestionPanel(round, animate, compact = short, modifier = Modifier.weight(1f).fillMaxWidth())
                        ActionArea(round, actions, height = 48.dp)
                    }
                    Keypad(
                        enabled = round.isPlaying,
                        actions = actions,
                        keyHeight = 48.dp,
                        gap = 6.dp,
                        modifier = Modifier.width(360.dp).fillMaxHeight(),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuestionPanel(round, animate, compact = false, modifier = Modifier.weight(1f).fillMaxWidth())
                    Spacer(Modifier.height(4.dp))
                    Keypad(enabled = round.isPlaying, actions = actions, keyHeight = 52.dp, gap = 8.dp)
                    Spacer(Modifier.height(4.dp))
                    ActionArea(round, actions, height = 56.dp)
                }
            }
        }
    }
}

private fun handleKey(event: KeyEvent, round: RoundState, actions: GameActions): Boolean {
    val char = event.utf16CodePoint.toChar()
    when {
        char.isDigit() -> actions.onDigit(char.digitToInt())
        char == '-' -> actions.onToggleSign()
        event.key == Key.Backspace -> actions.onBackspace()
        event.key == Key.Enter || event.key == Key.NumPadEnter -> when (round.phase) {
            RoundPhase.Playing -> actions.onCheck()
            RoundPhase.Correct, RoundPhase.Revealed -> actions.onNext()
            RoundPhase.GameOver -> actions.onPlayAgain()
        }
        else -> return false
    }
    return true
}

@get:StringRes
private val PlayMode.titleRes: Int
    get() = when (this) {
        PlayMode.Practice -> R.string.game_title_practice
        PlayMode.HighScore -> R.string.game_title_high_score
    }

@Composable
private fun Hearts(chancesLeft: Int) {
    val description = pluralStringResource(R.plurals.game_chances_left, chancesLeft, chancesLeft)
    Row(Modifier.clearAndSetSemantics { contentDescription = description }) {
        repeat(RoundState.MAX_CHANCES) { index ->
            val full = index < chancesLeft
            Icon(
                painter = painterResource(if (full) R.drawable.ic_heart else R.drawable.ic_heart_outline),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** Streak (Practice) or score (High Score) in the top bar. */
@Composable
private fun CounterChip(text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** The vertical sum, the answer line and the feedback message. */
@Composable
private fun QuestionPanel(round: RoundState, animate: Boolean, compact: Boolean, modifier: Modifier = Modifier) {
    val motion = animate && !rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme

    // Shake on every new wrong answer; bounce when the round turns Correct. The initial values are
    // remembered so restoring a saved round (rotation, process death) doesn't replay them.
    val shake = remember { Animatable(0f) }
    val initialWrong = remember { round.wrongAttempts }
    LaunchedEffect(round.wrongAttempts) {
        if (round.wrongAttempts == initialWrong) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.Reject)
        if (motion) {
            shake.animateTo(0f, keyframes {
                durationMillis = 400
                -18f at 50; 16f at 120; -12f at 190; 8f at 260; -4f at 330
            })
        }
    }
    val bounce = remember { Animatable(1f) }
    val initialPhase = remember { round.phase }
    LaunchedEffect(round.phase) {
        if (round.phase != RoundPhase.Correct || initialPhase == RoundPhase.Correct) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        if (motion) {
            bounce.snapTo(1.25f)
            bounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
    }

    // When the sum is taller than the panel, keep the answer line in view as it changes.
    val scroll = rememberScrollState()
    LaunchedEffect(round.input, round.phase) { scroll.animateScrollTo(scroll.maxValue) }

    Surface(shape = RoundedCornerShape(28.dp), color = colors.playfulRaised, modifier = modifier) {
        Column(
            modifier = Modifier
                .verticalScroll(scroll)
                .padding(if (compact) 16.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val numberStyle = numberStyleFor(round.question.numbers.size, compact)
            // Width of the widest row, so the rule under the sum matches it.
            Column(Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.End) {
                QuestionColumn(round.question, style = numberStyle)
                Surface(color = colors.onSurface, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(3.dp)) {}
                AnswerLine(
                    round = round,
                    style = numberStyle,
                    modifier = Modifier.graphicsLayer {
                        translationX = shake.value * density
                        scaleX = bounce.value
                        scaleY = bounce.value
                        transformOrigin = TransformOrigin(1f, 0.5f)
                    },
                )
            }
            Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
            FeedbackMessage(round)
        }
    }
}

/** Larger digits for short questions, smaller for long ones; the panel scrolls if still too tall. */
@Composable
private fun numberStyleFor(rows: Int, compact: Boolean): TextStyle {
    val type = MaterialTheme.typography
    val styles = if (compact) listOf(type.headlineMedium, type.headlineSmall, type.titleLarge)
    else listOf(type.displaySmall, type.headlineLarge, type.headlineMedium)
    return when {
        rows <= 4 -> styles[0]
        rows <= 7 -> styles[1]
        else -> styles[2]
    }.tabularNumbers()
}

@Composable
private fun AnswerLine(round: RoundState, style: TextStyle, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (text, color) = when (round.phase) {
        RoundPhase.Revealed, RoundPhase.GameOver -> round.question.answer.toString().replace("-", MINUS) to colors.tertiary
        RoundPhase.Correct -> round.input.replace("-", MINUS) to StreakTier.of(round.streak).color
        RoundPhase.Playing -> round.input.replace("-", MINUS).ifEmpty { "?" } to
            if (round.input.isEmpty()) colors.outline else colors.onSurface
    }
    val description = when (round.phase) {
        RoundPhase.Revealed, RoundPhase.GameOver -> stringResource(R.string.game_answer_was, text)
        RoundPhase.Playing, RoundPhase.Correct -> stringResource(R.string.game_your_answer) + ", " +
            round.input.ifEmpty { stringResource(R.string.game_no_answer_yet) }
    }
    Text(
        text = text,
        style = style,
        fontWeight = FontWeight.ExtraBold,
        color = color,
        modifier = modifier.semantics {
            contentDescription = description
            liveRegion = LiveRegionMode.Polite
        },
    )
}

@Composable
private fun FeedbackMessage(round: RoundState) {
    val feedback = round.feedback ?: return
    val messages = stringArrayResource(feedback.kind.arrayRes)
    val message = messages[feedback.variant.coerceIn(messages.indices)]
    val color = when (feedback.kind) {
        FeedbackKind.Correct, FeedbackKind.CorrectGreat, FeedbackKind.CorrectAmazing ->
            (StreakTier.of(feedback.kind) ?: StreakTier.Good).color
        FeedbackKind.Wrong, FeedbackKind.OutOfChances -> MaterialTheme.colorScheme.tertiary
        FeedbackKind.Skipped -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = message,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
    )
}

/** The theme colour of a correct answer in this tier (answer digits and compliment). */
private val StreakTier.color: Color
    @Composable
    @ReadOnlyComposable
    get() = when (this) {
        StreakTier.Good -> MaterialTheme.streakColors.good
        StreakTier.Great -> MaterialTheme.streakColors.great
        StreakTier.Amazing -> MaterialTheme.streakColors.amazing
    }

@get:ArrayRes
internal val FeedbackKind.arrayRes: Int
    get() = when (this) {
        FeedbackKind.Correct -> R.array.feedback_correct
        FeedbackKind.CorrectGreat -> R.array.feedback_correct_great
        FeedbackKind.CorrectAmazing -> R.array.feedback_correct_amazing
        FeedbackKind.Wrong -> R.array.feedback_wrong
        FeedbackKind.OutOfChances -> R.array.feedback_out_of_chances
        FeedbackKind.Skipped -> R.array.feedback_skipped
    }

/** Check (with Skip) while playing, or Next once the round is over. */
@Composable
private fun ActionArea(round: RoundState, actions: GameActions, height: Dp, modifier: Modifier = Modifier) {
    if (round.isPlaying) {
        Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = actions.onSkip, modifier = Modifier.height(height)) {
                Text(stringResource(R.string.game_skip), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(8.dp))
            ChunkyButton(onClick = actions.onCheck, enabled = round.canCheck, minHeight = height, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.game_check), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    } else {
        ChunkyButton(onClick = actions.onNext, minHeight = height, modifier = modifier.fillMaxWidth()) {
            Text(stringResource(R.string.game_next), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

/** End of a High Score run: result, best, and the way back in (or out). */
@Composable
private fun GameOverPanel(
    round: RoundState,
    best: Int,
    animate: Boolean,
    compact: Boolean,
    actions: GameActions,
    modifier: Modifier = Modifier,
) {
    val motion = animate && !rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme

    // "New best!" arrives a moment after Game Over (once the save confirms it): pop the title then.
    // Remembered initial value, so a restored screen (rotation) doesn't replay it.
    val pop = remember { Animatable(1f) }
    val initialNewBest = remember { round.isNewBest }
    LaunchedEffect(round.isNewBest) {
        if (!round.isNewBest || initialNewBest) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        if (motion) {
            pop.snapTo(1.4f)
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
    }

    val type = MaterialTheme.typography
    val buttonHeight = if (compact) 48.dp else 56.dp
    val playAgain = @Composable { buttonModifier: Modifier ->
        ChunkyButton(onClick = actions.onPlayAgain, minHeight = buttonHeight, contentPadding = 12.dp, modifier = buttonModifier) {
            Text(stringResource(R.string.game_play_again), style = type.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
    val home = @Composable { buttonModifier: Modifier ->
        OutlinedButton(
            onClick = actions.onBack,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, colors.outlineVariant),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onPrimaryContainer),
            modifier = buttonModifier.heightIn(min = buttonHeight),
        ) {
            Text(stringResource(R.string.game_home), style = type.titleMedium, maxLines = 1)
        }
    }

    Surface(shape = RoundedCornerShape(28.dp), color = colors.playfulRaised, modifier = modifier) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(if (compact) 16.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Text(
                text = stringResource(if (round.isNewBest) R.string.game_new_best else R.string.game_over),
                style = if (compact) type.headlineSmall else type.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (round.isNewBest) colors.tertiary else colors.onPrimaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .semantics { liveRegion = LiveRegionMode.Assertive },
            )
            Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
            Text(
                text = stringResource(R.string.game_over_your_score),
                style = type.labelLarge,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = round.score.toString(),
                style = (if (compact) type.displaySmall else type.displayMedium).tabularNumbers(),
                fontWeight = FontWeight.ExtraBold,
                color = colors.primary,
            )
            Text(
                // The saved best can lag the save by a moment; never show a best below this run.
                text = stringResource(R.string.game_over_best, maxOf(best, round.score)),
                style = type.titleMedium,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
            if (compact) {
                // Short landscape screens: side by side, so both stay visible without scrolling.
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    home(Modifier.weight(1f))
                    playAgain(Modifier.weight(1.4f))
                }
            } else {
                playAgain(Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                home(Modifier.fillMaxWidth())
            }
        }
    }
}

private val KEY_EDGE = 4.dp

private val KeyRows = listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"), listOf("±", "0", "⌫"))

@Composable
private fun Keypad(enabled: Boolean, actions: GameActions, keyHeight: Dp, gap: Dp, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val signLabel = stringResource(R.string.game_key_sign)
    val deleteLabel = stringResource(R.string.game_key_delete)
    Column(modifier = modifier.widthIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically)) {
        KeyRows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val isDigit = key.single().isDigit()
                    ChunkyButton(
                        onClick = {
                            when (key) {
                                "±" -> actions.onToggleSign()
                                "⌫" -> actions.onBackspace()
                                else -> actions.onDigit(key.toInt())
                            }
                        },
                        enabled = enabled,
                        containerColor = if (isDigit) colors.playfulRaised else colors.secondaryContainer,
                        contentColor = if (isDigit) colors.onPrimaryContainer else colors.onSecondaryContainer,
                        depth = KEY_EDGE,
                        shape = RoundedCornerShape(16.dp),
                        minHeight = keyHeight,
                        contentPadding = 0.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        when (key) {
                            "⌫" -> Icon(
                                painter = painterResource(R.drawable.ic_backspace),
                                contentDescription = deleteLabel,
                            )
                            "±" -> Text(
                                text = key,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clearAndSetSemantics { contentDescription = signLabel },
                            )
                            else -> Text(
                                text = key,
                                style = MaterialTheme.typography.headlineSmall.tabularNumbers(),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ previews

private val PreviewQuestion = Question(listOf(4821, 1093, -560), 5354)

@PreviewLightDark
@Composable
private fun GamePlayingPreview() {
    MentalArithmeticTheme {
        GameScreen(
            state = GameUiState.Ready(
                RoundState(PreviewQuestion, input = "53", chancesLeft = 2, streak = 3, feedback = Feedback(FeedbackKind.Wrong, 0)),
            ),
            actions = GameActions(),
            animate = false,
        )
    }
}

private class StreakTierProvider : PreviewParameterProvider<StreakTier> {
    override val values = StreakTier.entries.asSequence()
}

/** One correct answer per streak tier, light and dark: the colours side by side. */
@PreviewLightDark
@Composable
private fun GameCorrectPreview(@PreviewParameter(StreakTierProvider::class) tier: StreakTier) {
    MentalArithmeticTheme {
        GameScreen(
            state = GameUiState.Ready(
                RoundState(
                    PreviewQuestion,
                    input = "5354",
                    phase = RoundPhase.Correct,
                    streak = tier.minStreak,
                    feedback = Feedback(tier.feedbackKind, 0),
                ),
            ),
            actions = GameActions(),
            animate = false,
        )
    }
}

@Preview(name = "Landscape", device = "spec:width=891dp,height=411dp")
@Composable
private fun GameLandscapePreview() {
    MentalArithmeticTheme {
        GameScreen(
            state = GameUiState.Ready(
                RoundState(PreviewQuestion, chancesLeft = 0, phase = RoundPhase.Revealed, feedback = Feedback(FeedbackKind.OutOfChances, 0)),
            ),
            actions = GameActions(),
            animate = false,
        )
    }
}

@PreviewLightDark
@Composable
private fun GameHighScorePlayingPreview() {
    MentalArithmeticTheme {
        GameScreen(
            state = GameUiState.Ready(
                RoundState(PreviewQuestion, input = "53", chancesLeft = 1, score = 7, feedback = Feedback(FeedbackKind.Wrong, 0)),
                mode = PlayMode.HighScore,
                best = 12,
            ),
            actions = GameActions(),
            animate = false,
        )
    }
}

@PreviewLightDark
@Composable
private fun GameOverNewBestPreview() {
    MentalArithmeticTheme {
        GameScreen(
            state = GameUiState.Ready(
                RoundState(PreviewQuestion, chancesLeft = 0, phase = RoundPhase.GameOver, score = 15, isNewBest = true),
                mode = PlayMode.HighScore,
                best = 15,
            ),
            actions = GameActions(),
            animate = false,
        )
    }
}

@Preview(name = "Game over, landscape", device = "spec:width=891dp,height=411dp")
@Composable
private fun GameOverLandscapePreview() {
    MentalArithmeticTheme {
        GameScreen(
            state = GameUiState.Ready(
                RoundState(PreviewQuestion, chancesLeft = 0, phase = RoundPhase.GameOver, score = 4),
                mode = PlayMode.HighScore,
                best = 12,
            ),
            actions = GameActions(),
            animate = false,
        )
    }
}
