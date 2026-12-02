package dev.groundshine.mentalarithmetic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.groundshine.mentalarithmetic.data.SharedPreferencesSettingsRepository
import dev.groundshine.mentalarithmetic.ui.settings.SettingsScreen
import dev.groundshine.mentalarithmetic.ui.settings.SettingsViewModel
import dev.groundshine.mentalarithmetic.ui.theme.MentalArithmeticTheme

/** Hosts the Compose Settings screen. */
class SettingsActivity : ComponentActivity() {

    // Survives rotation; created once per screen instance. Manual factory until DI (step 6).
    private val viewModel: SettingsViewModel by viewModels {
        SettingsViewModel.factory(SharedPreferencesSettingsRepository(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MentalArithmeticTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                SettingsScreen(
                    state = state,
                    onBack = ::finish,
                    onDigitsChange = viewModel::changeDigits,
                    onAmountChange = viewModel::changeAmount,
                    onOperationSelect = viewModel::selectOperation,
                )
            }
        }
    }
}
