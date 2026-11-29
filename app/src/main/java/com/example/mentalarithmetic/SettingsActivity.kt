package com.example.mentalarithmetic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mentalarithmetic.data.SharedPreferencesSettingsRepository
import com.example.mentalarithmetic.ui.settings.SettingsScreen
import com.example.mentalarithmetic.ui.settings.SettingsViewModel
import com.example.mentalarithmetic.ui.theme.MentalArithmeticTheme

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
                    onModeSelect = viewModel::selectMode,
                )
            }
        }
    }
}
