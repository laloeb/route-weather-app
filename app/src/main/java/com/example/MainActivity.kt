package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SettingsStore
import com.example.ui.RoadTripScreen
import com.example.ui.RoadTripViewModel
import com.example.ui.theme.RoadTripWeatherTheme
import org.osmdroid.config.Configuration
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: RoadTripViewModel by viewModels {
        RoadTripViewModel.Factory(SettingsStore(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure OSMDroid tile cache and user agent before inflating MapView
        val osmConfig = Configuration.getInstance()
        osmConfig.load(
            applicationContext,
            getSharedPreferences("osmdroid_prefs", MODE_PRIVATE)
        )
        osmConfig.userAgentValue = "RoadTripWeatherAndroid/1.0 ($packageName)"
        val tileCache = File(cacheDir, "osmdroid/tiles")
        if (!tileCache.exists()) tileCache.mkdirs()
        osmConfig.osmdroidBasePath = File(cacheDir, "osmdroid")
        osmConfig.osmdroidTileCache = tileCache

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            RoadTripWeatherTheme(themeMode = state.settings.themeMode) {
                RoadTripScreen(viewModel = viewModel)
            }
        }
    }
}
