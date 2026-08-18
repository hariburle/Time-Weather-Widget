package com.example

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.MainScreen
import com.example.ui.WeatherViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val weatherViewModel: WeatherViewModel by viewModels()

    private var targetSection by mutableStateOf<String?>(null)
    private var targetWidgetId by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
        val section = intent.getStringExtra("EXTRA_SECTION")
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
