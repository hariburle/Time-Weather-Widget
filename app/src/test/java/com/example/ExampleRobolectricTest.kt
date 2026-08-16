package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ClockFormat
import com.example.data.model.TemperatureUnit
import com.example.util.TimeWeatherUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Skyline Time & Weather", appName)
  }

  @Test
  fun `test temperature formatting`() {
    val celsiusStr = TimeWeatherUtils.formatTemperature(20f, 68f, TemperatureUnit.CELSIUS)
    val fahrenheitStr = TimeWeatherUtils.formatTemperature(20f, 68f, TemperatureUnit.FAHRENHEIT)
    val bothStr = TimeWeatherUtils.formatTemperature(20f, 68f, TemperatureUnit.BOTH)

    assertEquals("20°C", celsiusStr)
    assertEquals("68°F", fahrenheitStr)
    assertEquals("20°C · 68°F", bothStr)
  }

  @Test
  fun `test timezone time formatting`() {
    val timeResult = TimeWeatherUtils.getFormattedTimeForZone(
      timezoneId = "UTC",
      clockFormat = ClockFormat.FORMAT_24H,
      currentInstant = Instant.parse("2026-08-15T12:30:00Z")
    )
    assertEquals("12:30", timeResult.timeString)
  }
}
