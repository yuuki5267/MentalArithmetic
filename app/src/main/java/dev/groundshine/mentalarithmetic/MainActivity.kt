package dev.groundshine.mentalarithmetic

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.groundshine.mentalarithmetic.data.PlayMode
import dev.groundshine.mentalarithmetic.ui.home.HomeScreen
import dev.groundshine.mentalarithmetic.ui.home.HomeViewModel
import dev.groundshine.mentalarithmetic.ui.theme.MentalArithmeticTheme

/** Launcher activity hosting the Compose main menu. */
class MainActivity : ComponentActivity() {

    private val viewModel: HomeViewModel by viewModels {
        HomeViewModel.factory(appContainer.settingsRepository, appContainer.bestScoreRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Transparent system bars with icon colours that follow light/dark mode; Scaffold insets
        // keep content clear of them.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MentalArithmeticTheme {
                // Collects only while the activity is at least STARTED; DataStore flows push every
                // change, so a new best or a settings change shows up on return.
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                HomeScreen(
                    settings = state?.settings,
                    bestScore = state?.bestScore,
                    onPracticeClick = { startActivity(GameActivity.intent(this, PlayMode.Practice)) },
                    onHighScoreClick = { startActivity(GameActivity.intent(this, PlayMode.HighScore)) },
                    onSettingsClick = { startActivity(Intent(this, SettingsActivity::class.java)) },
                )
            }
        }
    }
}
