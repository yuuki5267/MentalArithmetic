package dev.groundshine.mentalarithmetic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.groundshine.mentalarithmetic.data.SharedPreferencesSettingsRepository
import dev.groundshine.mentalarithmetic.ui.game.FeedbackKind
import dev.groundshine.mentalarithmetic.ui.game.GameActions
import dev.groundshine.mentalarithmetic.ui.game.GameScreen
import dev.groundshine.mentalarithmetic.ui.game.GameViewModel
import dev.groundshine.mentalarithmetic.ui.game.arrayRes
import dev.groundshine.mentalarithmetic.ui.theme.MentalArithmeticTheme

/** Hosts the practice game. */
class GameActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels {
        GameViewModel.factory(
            repository = SharedPreferencesSettingsRepository(applicationContext),
            // The ViewModel picks message variants by index; it only needs to know how many exist.
            feedbackVariants = FeedbackKind.entries.associateWith { resources.getStringArray(it.arrayRes).size },
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MentalArithmeticTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val actions = remember {
                    GameActions(
                        onBack = ::finish,
                        onDigit = viewModel::onDigit,
                        onToggleSign = viewModel::onToggleSign,
                        onBackspace = viewModel::onBackspace,
                        onCheck = viewModel::onCheck,
                        onSkip = viewModel::onSkip,
                        onNext = viewModel::onNext,
                    )
                }
                GameScreen(state = state, actions = actions)
            }
        }
    }
}
