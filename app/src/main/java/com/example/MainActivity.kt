package com.example

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.example.ui.MainScreen
import com.example.ui.WeatherViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.util.PollenNotificationManager

class MainActivity : ComponentActivity() {
    private val weatherViewModel: WeatherViewModel by viewModels()

    private var targetSection by mutableStateOf<String?>(null)
    private var targetWidgetId by mutableStateOf<Int?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Create notification channels
        PollenNotificationManager.createNotificationChannels(this)

        // Schedule periodic background widget sync
        com.example.worker.WeatherWidgetWorker.schedulePeriodicSync(this)

        // Request POST_NOTIFICATIONS on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        extractIntentExtras(intent)

        setContent {
            MyApplicationTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0B0F17)
                ) {
                    MainScreen(
                        viewModel = weatherViewModel,
                        initialSection = targetSection,
                        initialWidgetId = targetWidgetId
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIntentExtras(intent)
    }

    private fun extractIntentExtras(intent: Intent?) {
        if (intent == null) return
        val section = intent.getStringExtra("EXTRA_SECTION") ?: intent.getStringExtra("navigate_to")
        val widgetId = intent.getIntExtra("EXTRA_WIDGET_ID", -1).let {
            if (it != -1) it else intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        }
        if (section != null) targetSection = section
        if (widgetId > 0) {
            targetWidgetId = widgetId
            weatherViewModel.selectWidgetConfig(widgetId)
        }
    }
}
