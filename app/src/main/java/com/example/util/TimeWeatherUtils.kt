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

        // Calculate offset in hours relative to user's system timezone with decimal support
        val targetOffsetSec = targetZoned.offset.totalSeconds
        val localOffsetSec = localZoned.offset.totalSeconds
        val diffHours = (targetOffsetSec - localOffsetSec) / 3600.0
        val isWhole = Math.abs(diffHours - Math.round(diffHours)) < 0.01

        val dayRelative = when {
            targetZoned.toLocalDate().isEqual(localZoned.toLocalDate()) -> "Today"
            targetZoned.toLocalDate().isBefore(localZoned.toLocalDate()) -> "Yesterday"
            else -> "Tomorrow"
        }

        val offsetString = when {
            timezoneId == ZoneId.systemDefault().id || Math.abs(diffHours) < 0.01 -> "Local Time"
            diffHours > 0 -> {
                val formattedStr = if (isWhole) "${Math.round(diffHours)}" else String.format(Locale.US, "%.1f", diffHours)
                "$dayRelative, +${formattedStr}h"
            }
            else -> {
                val formattedStr = if (isWhole) "${Math.round(Math.abs(diffHours))}" else String.format(Locale.US, "%.1f", Math.abs(diffHours))
                "$dayRelative, -${formattedStr}h"
            }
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
            TemperatureUnit.BOTH -> "${Math.round(tempC)}°C = ${Math.round(tempF)}°F"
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
            TemperatureUnit.BOTH -> "${Math.round(tempC)}° = ${Math.round(tempF)}°"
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

    fun getWeatherEmoji(weatherCode: Int, isDay: Boolean = true): String {
        return when (weatherCode) {
            0, 1 -> if (isDay) "☀️" else "🌙"
            2, 3 -> if (isDay) "⛅" else "☁️"
            45, 48 -> "🌫️"
            51, 53, 55, 56, 57 -> "🌦️"
            61, 63, 65, 80, 81, 82 -> "🌧️"
            66, 67, 71, 73, 75, 77, 85, 86 -> "❄️"
            95, 96, 99 -> "⛈️"
            else -> if (isDay) "☀️" else "🌙"
        }
    }

    fun calculateSunCountdown(sunrise: String, sunset: String, localHour: Int, localMinute: Int): String {
        try {
            val currentTotalMinutes = localHour * 60 + localMinute

            fun parseTimeToMinutes(timeStr: String): Int {
                val cleanTime = if (timeStr.contains("T")) timeStr.substringAfter("T") else timeStr
                val parts = cleanTime.split(":")
                val h = parts[0].toIntOrNull() ?: 6
                val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                return h * 60 + m
            }

            val sunriseMinutes = parseTimeToMinutes(sunrise)
            val sunsetMinutes = parseTimeToMinutes(sunset)

            return when {
                currentTotalMinutes < sunriseMinutes -> {
                    val diff = sunriseMinutes - currentTotalMinutes
                    val h = diff / 60
                    val m = diff % 60
                    if (h > 0) "🌅 Sunrise in ${h}h ${m}m" else "🌅 Sunrise in ${m}m"
                }
                currentTotalMinutes < sunsetMinutes -> {
                    val diff = sunsetMinutes - currentTotalMinutes
                    val h = diff / 60
                    val m = diff % 60
                    if (h > 0) "🌇 Sunset in ${h}h ${m}m" else "🌇 Sunset in ${m}m"
                }
                else -> {
                    val diff = (24 * 60 - currentTotalMinutes) + sunriseMinutes
                    val h = diff / 60
                    val m = diff % 60
                    if (h > 0) "🌅 Sunrise in ${h}h ${m}m" else "🌅 Sunrise in ${m}m"
                }
            }
        } catch (_: Exception) {
            return "🌇 Sunset ~8:00 PM"
        }
    }

    fun getPrecipitationSummary(hourly: List<com.example.data.model.HourlyForecast>): String {
        if (hourly.isEmpty()) return "Dry today · 0%"
        val nextHours = hourly.take(6)
        val rainHour = nextHours.firstOrNull { it.precipitationProb >= 35 }
        return if (rainHour != null) {
            val cleanTime = if (rainHour.time.contains("T")) rainHour.time.substringAfter("T") else rainHour.time
            "🌧️ Rain ~${cleanTime} (${rainHour.precipitationProb}%)"
        } else {
            val maxProb = nextHours.maxOfOrNull { it.precipitationProb } ?: 0
            if (maxProb > 10) "💧 ${maxProb}% precip chance" else "☀️ Low precip (<10%)"
        }
    }

    fun getAqiStatus(usAqi: Int): Pair<String, Long> {
        return when {
            usAqi <= 50 -> "AQI $usAqi · Good" to 0xFF10B981
            usAqi <= 100 -> "AQI $usAqi · Moderate" to 0xFFFBBF24
            usAqi <= 150 -> "AQI $usAqi · Sensitive" to 0xFFFB923C
            usAqi <= 200 -> "AQI $usAqi · Unhealthy" to 0xFFEF4444
            else -> "AQI $usAqi · Hazardous" to 0xFF881337
        }
    }
}
