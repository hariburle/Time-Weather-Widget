package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClockFormat
import com.example.data.model.TemperatureUnit
import com.example.data.model.TimezoneCity
import com.example.data.model.WeatherInfo
import com.example.data.repository.WeatherRepository
import com.example.util.TimeWeatherUtils
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun TimezoneScrubber(
    cities: List<TimezoneCity>,
    currentInstant: Instant,
    scrubbedHour: Float?,
    clockFormat: ClockFormat,
    weatherMap: Map<Long, WeatherInfo>,
    temperatureUnit: TemperatureUnit,
    onScrubHourChanged: (Float?) -> Unit,
    modifier: Modifier = Modifier
) {
    val localZoned = ZonedDateTime.ofInstant(currentInstant, ZoneId.systemDefault())
    val currentLocalHourFloat = localZoned.hour + (localZoned.minute / 60f)
    val activeSliderValue = scrubbedHour ?: currentLocalHourFloat

    // Calculate synthetic instant based on slider hour
    val effectiveInstant = if (scrubbedHour != null) {
        val targetHour = scrubbedHour.toInt().coerceIn(0, 23)
        val targetMinute = ((scrubbedHour - targetHour) * 60).toInt().coerceIn(0, 59)
        localZoned.withHour(targetHour).withMinute(targetMinute).withSecond(0).toInstant()
    } else {
        currentInstant
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF131B26))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            .padding(18.dp)
            .testTag("timezone_scrubber_card")
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF38BDF8).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = "Timezone Travel",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Global Timezone Scrubber",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = "Drag slider to plan meetings across cities",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    )
                }
            }

            if (scrubbedHour != null) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF38BDF8).copy(alpha = 0.2f))
                        .clickable { onScrubHourChanged(null) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = "Live time",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Live",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Selected Hour Preview Label
        val hourInt = activeSliderValue.toInt()
        val minuteInt = ((activeSliderValue - hourInt) * 60).toInt().coerceIn(0, 59)
        val amPm = if (hourInt >= 12) "PM" else "AM"
        val displayHour12 = when {
            hourInt == 0 -> 12
            hourInt > 12 -> hourInt - 12
            else -> hourInt
        }
        val time24 = String.format("%02d:%02d", hourInt, minuteInt)
        val time12 = String.format("%d:%02d %s", displayHour12, minuteInt, amPm)

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Selected Timeline Position:",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color.White.copy(alpha = 0.5f),
                    fontWeight = FontWeight.Medium
                )
            )
            Text(
                text = "$time24 ($time12)",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Time Slider
        Slider(
            value = activeSliderValue,
            onValueChange = { onScrubHourChanged(it) },
            valueRange = 0f..23.99f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF38BDF8),
                activeTrackColor = Color(0xFF38BDF8),
                inactiveTrackColor = Color.White.copy(alpha = 0.12f)
            ),
            modifier = Modifier.fillMaxWidth().testTag("time_scrubber_slider")
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Multi-City Comparison Rows
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            cities.forEach { city ->
                val timeResult = TimeWeatherUtils.getFormattedTimeForZone(
                    timezoneId = city.timezoneId,
                    clockFormat = clockFormat,
                    currentInstant = effectiveInstant
                )

                val weatherInfo = weatherMap[city.id]
                val localHour = timeResult.localHour
                
                val hourlyForecast = weatherInfo?.hourlyForecasts?.find { forecast ->
                    val forecastHour = forecast.time.substringBefore(":").toIntOrNull() ?: -1
                    forecastHour == localHour
                }

                val tempC = hourlyForecast?.tempCelsius ?: weatherInfo?.temperatureCelsius ?: 21f
                val tempF = hourlyForecast?.tempFahrenheit ?: weatherInfo?.temperatureFahrenheit ?: 70f
                val desc = if (hourlyForecast != null) {
                    WeatherRepository.getWeatherDescription(hourlyForecast.weatherCode)
                } else {
                    weatherInfo?.weatherDescription ?: "Fair"
                }
                
                val weatherCode = hourlyForecast?.weatherCode ?: weatherInfo?.weatherCode ?: 1
                val iconVector = TimeWeatherUtils.getWeatherIcon(weatherCode, isDay = timeResult.isDaytime)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E293B))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = if (timeResult.isDaytime) Color(0xFFFBBF24) else Color(0xFFA78BFA),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = city.name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = "${timeResult.offsetString}  ·  ${timeResult.dateString}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${timeResult.timeString} ${timeResult.amPmString}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        )
                        if (weatherInfo != null) {
                            val tempStr = TimeWeatherUtils.formatTemperature(
                                tempC = tempC,
                                tempF = tempF,
                                unit = temperatureUnit
                            )
                            Text(
                                text = "$tempStr  ·  $desc",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
