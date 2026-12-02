package dev.groundshine.mentalarithmetic

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.groundshine.mentalarithmetic.ui.home.HomeScreen
import dev.groundshine.mentalarithmetic.ui.theme.MentalArithmeticTheme

/** Launcher activity hosting the Compose main menu. */
class MainActivity : ComponentActivity() {

    // One instance per process, owned by AppContainer.
    private val settingsRepository get() = appContainer.settingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        // Transparent system bars with icon colours that follow light/dark mode; Scaffold insets
        // keep content clear of them.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MentalArithmeticTheme {
                // Collects only while the activity is at least STARTED, so returning from
                // Settings re-reads the latest values.
                val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)

                HomeScreen(
                    settings = settings,
                    onPlayClick = { startActivity(Intent(this, GameActivity::class.java)) },
                    onSettingsClick = { startActivity(Intent(this, SettingsActivity::class.java)) },
                )
            }
        }
    }
}
