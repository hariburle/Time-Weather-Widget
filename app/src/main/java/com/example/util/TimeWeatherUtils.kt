package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.ClockFormat
import com.example.data.model.TemperatureUnit
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeWeatherUtils {

    data class FormattedTimeResult(
        val timeString: String,      // "10:42" or "22:42"
        val secondsString: String,   // "35"
        val amPmString: String,      // "AM" or "PM" or "" (for 24h)
        val dateString: String,      // "Sat, Aug 15"
        val offsetString: String,    // "+8h ahead" or "Local" or "-3h behind"
        val isDaytime: Boolean,
        val localHour: Int,
        val localMinute: Int
    )

    fun getFormattedTimeForZone(
        timezoneId: String,
        clockFormat: ClockFormat,
        currentInstant: Instant = Instant.now()
    ): FormattedTimeResult {
        val targetZone = try {
            ZoneId.of(timezoneId)
        } catch (_: Exception) {
            ZoneId.systemDefault()
        }

        val targetZoned = ZonedDateTime.ofInstant(currentInstant, targetZone)
        val localZoned = ZonedDateTime.ofInstant(currentInstant, ZoneId.systemDefault())

        // Calculate offset in hours relative to user's system timezone
        val targetOffsetSec = targetZoned.offset.totalSeconds
        val localOffsetSec = localZoned.offset.totalSeconds
        val diffHours = (targetOffsetSec - localOffsetSec) / 3600

        val offsetString = when {
            timezoneId == ZoneId.systemDefault().id || diffHours == 0 -> "Local Time"
            diffHours > 0 -> "+${diffHours}h ahead"
            else -> "${diffHours}h behind"
        }

        val hour24 = targetZoned.hour
        val minute = targetZoned.minute
        val seconds = targetZoned.second

        val (timeString, amPm) = when (clockFormat) {
            ClockFormat.FORMAT_24H -> {
                String.format(Locale.getDefault(), "%02d:%02d", hour24, minute) to ""
            }
            ClockFormat.FORMAT_12H -> {
                val hour12 = when {
                    hour24 == 0 -> 12
                    hour24 > 12 -> hour24 - 12
                    else -> hour24
                }
                val amPmStr = if (hour24 >= 12) "PM" else "AM"
                String.format(Locale.getDefault(), "%d:%02d", hour12, minute) to amPmStr
            }
        }

        val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
        val dateString = targetZoned.format(dateFormatter)

        val isDaytime = hour24 in 6..19

        return FormattedTimeResult(
            timeString = timeString,
            secondsString = String.format(Locale.getDefault(), "%02d", seconds),
            amPmString = amPm,
            dateString = dateString,
            offsetString = offsetString,
            isDaytime = isDaytime,
            localHour = hour24,
            localMinute = minute
        )
    }

    fun formatTemperature(
        tempC: Float,
        tempF: Float,
        unit: TemperatureUnit
    ): String {
        return when (unit) {
            TemperatureUnit.CELSIUS -> "${Math.round(tempC)}°C"
            TemperatureUnit.FAHRENHEIT -> "${Math.round(tempF)}°F"
            TemperatureUnit.BOTH -> "${Math.round(tempC)}°C · ${Math.round(tempF)}°F"
        }
    }

    fun formatTempShort(
        tempC: Float,
        tempF: Float,
        unit: TemperatureUnit
    ): String {
        return when (unit) {
            TemperatureUnit.CELSIUS -> "${Math.round(tempC)}°"
            TemperatureUnit.FAHRENHEIT -> "${Math.round(tempF)}°"
            TemperatureUnit.BOTH -> "${Math.round(tempC)}° / ${Math.round(tempF)}°"
        }
    }

    fun getWeatherIcon(weatherCode: Int, isDay: Boolean = true): ImageVector {
        return when (weatherCode) {
            0, 1 -> if (isDay) Icons.Filled.WbSunny else Icons.Filled.NightsStay
            2, 3 -> Icons.Filled.Cloud
            45, 48 -> Icons.Filled.Air
            51, 53, 55, 56, 57 -> Icons.Filled.Grain
            61, 63, 65, 80, 81, 82 -> Icons.Filled.WaterDrop
            66, 67, 71, 73, 75, 77, 85, 86 -> Icons.Outlined.AcUnit
            95, 96, 99 -> Icons.Filled.Thunderstorm
            else -> if (isDay) Icons.Filled.WbSunny else Icons.Filled.NightsStay
        }
    }
}
