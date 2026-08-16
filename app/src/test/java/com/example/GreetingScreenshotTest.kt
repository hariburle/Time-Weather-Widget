package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.model.ClockFormat
import com.example.data.model.PollenInfo
import com.example.data.model.PollenRiskLevel
import com.example.data.model.TemperatureUnit
import com.example.data.model.TimezoneCity
import com.example.data.model.WeatherInfo
import com.example.data.model.WidgetCustomization
import com.example.ui.components.MinimalistWidgetCard
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun widget_screenshot() {
    val sampleCities = listOf(
      TimezoneCity(
        id = 1,
        name = "San Francisco",
        country = "United States",
        latitude = 37.7749,
        longitude = -122.4194,
        timezoneId = "America/Los_Angeles",
        isCurrentLocation = true
      )
    )
    val sampleWeather = mapOf(
      1L to WeatherInfo(
        temperatureCelsius = 22f,
        temperatureFahrenheit = 72f,
        weatherCode = 1,
        weatherDescription = "Mainly Clear",
        isDay = true,
        pollen = PollenInfo(riskLevel = PollenRiskLevel.LOW)
      )
    )

    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        MinimalistWidgetCard(
          cities = sampleCities,
          selectedCityIndex = 0,
          onCitySelected = {},
          weatherMap = sampleWeather,
          widgetConfig = WidgetCustomization(),
          currentInstant = Instant.parse("2026-08-15T18:00:00Z"),
          onToggleUnit = {},
          onOpenDetails = {}
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
