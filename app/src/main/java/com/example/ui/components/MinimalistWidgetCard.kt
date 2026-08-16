package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BorderStyle
import com.example.data.model.PollenRiskLevel
import com.example.data.model.TempFontWeight
import com.example.data.model.TemperatureUnit
import com.example.data.model.TimezoneCity
import com.example.data.model.WeatherInfo
import com.example.data.model.WidgetCustomization
import com.example.util.TimeWeatherUtils
import java.time.Instant

@Composable
fun MinimalistWidgetCard(
    cities: List<TimezoneCity>,
    selectedCityIndex: Int,
    onCitySelected: (Int) -> Unit,
    weatherMap: Map<Long, WeatherInfo>,
    widgetConfig: WidgetCustomization,
    currentInstant: Instant,
    onToggleUnit: () -> Unit,
    onOpenDetails: () -> Unit,
    onRefresh: () -> Unit = {},
    isRefreshing: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (cities.isEmpty()) return

    // Find Primary City using selectedCityIndex, falling back to current location or first in list
    val primaryCity = cities.getOrNull(selectedCityIndex) ?: cities.firstOrNull { it.isCurrentLocation } ?: cities.first()
    val primaryWeather = weatherMap[primaryCity.id] ?: WeatherInfo()

    // Find Secondary City (first other city in the list to enable dual timezone comparison)
    val secondaryCity = cities.firstOrNull { it.id != primaryCity.id }

    // Read theme details from custom preset
    val isLightMode = widgetConfig.wallpaperPreset == 3
    val isSunset = widgetConfig.wallpaperPreset == 0
    val isNeon = widgetConfig.wallpaperPreset == 1

    val primaryTextColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFF0F172A)
        0 -> Color(0xFFFFF7ED)
        1 -> Color.White
        else -> Color.White
    }
    val secondaryTextColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFF334155)
        0 -> Color(0xFFFDDCAB)
        1 -> Color(0xFFE9D5FF)
        else -> Color.White.copy(alpha = 0.85f)
    }
    val mutedTextColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFF64748B)
        0 -> Color(0xFFFDBA74).copy(alpha = 0.8f)
        1 -> Color(0xFFC084FC).copy(alpha = 0.8f)
        else -> Color.White.copy(alpha = 0.65f)
    }
    val opacityFraction = (widgetConfig.opacityPercent / 100f).coerceIn(0f, 1f)
    val dividerColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFFCBD5E1)
        0 -> Color(0xFFFB923C).copy(alpha = 0.25f)
        1 -> Color(0xFFA855F7).copy(alpha = 0.25f)
        else -> Color.White.copy(alpha = 0.15f)
    }
    val borderStrokeColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFF94A3B8)
        0 -> Color(0xFFFB923C)
        1 -> Color(0xFFA855F7)
        else -> Color.White
    }

    val cornerShape = RoundedCornerShape(widgetConfig.cornerRadiusDp.dp)

    val borderAlpha = when (widgetConfig.borderStyle) {
        BorderStyle.GLASS_BORDER -> if (isLightMode) 0.5f else if (isSunset || isNeon) 0.55f else 0.25f
        BorderStyle.BORDERLESS -> 0f
        BorderStyle.PURE_TRANSPARENT -> 0f
    }
    val shadowElevation = when (widgetConfig.borderStyle) {
        BorderStyle.PURE_TRANSPARENT -> 0.dp
        else -> 16.dp
    }

    val gradientBrush: Brush? = when (widgetConfig.wallpaperPreset) {
        0 -> Brush.verticalGradient(
            listOf(
                Color(0xFF4A1D24).copy(alpha = opacityFraction),
                Color(0xFF1F121C).copy(alpha = opacityFraction)
            )
        )
        1 -> Brush.verticalGradient(
            listOf(
                Color(0xFF2E1065).copy(alpha = opacityFraction),
                Color(0xFF0F172A).copy(alpha = opacityFraction)
            )
        )
        else -> null
    }

    val solidBgColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFFF8FAFC).copy(alpha = opacityFraction)
        2 -> Color.Black.copy(alpha = opacityFraction)
        else -> Color(0xFF0F172A).copy(alpha = opacityFraction)
    }

    val tempWeight = when (widgetConfig.tempFontWeight) {
        TempFontWeight.BOLD -> FontWeight.Bold
        TempFontWeight.REGULAR -> FontWeight.Normal
        TempFontWeight.LIGHT -> FontWeight.Light
    }

    val backgroundModifier = if (widgetConfig.borderStyle == BorderStyle.PURE_TRANSPARENT) {
        Modifier
    } else if (gradientBrush != null) {
        Modifier.background(brush = gradientBrush, shape = cornerShape)
    } else {
        Modifier.background(color = solidBgColor, shape = cornerShape)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(shadowElevation, cornerShape, ambientColor = Color.Black.copy(alpha = 0.4f))
            .clip(cornerShape)
            .then(backgroundModifier)
            .border(
                1.dp,
                if (borderAlpha > 0f) borderStrokeColor.copy(alpha = borderAlpha) else Color.Transparent,
                cornerShape
            )
            .padding(16.dp)
            .testTag("minimalist_widget_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            
            // ================== PRIMARY LOCATION SECTION ==================
            val timeResult = TimeWeatherUtils.getFormattedTimeForZone(
                timezoneId = primaryCity.timezoneId,
                clockFormat = widgetConfig.clockFormat,
                currentInstant = currentInstant
            )

            // Primary Header Row: Location, Offset Chip, Day/Night icon, Refresh button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (isLightMode) 0.4f else 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "Current location",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = primaryCity.name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            letterSpacing = 0.3.sp
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (widgetConfig.showPollenBadge) {
                        val risk = primaryWeather.pollen.riskLevel
                        val riskColor = if (isLightMode && risk == PollenRiskLevel.VERY_LOW) Color(0xFF047857) else Color(risk.colorHex)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = if (isLightMode) 0.08f else 0.35f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(riskColor)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Pollen: ${risk.label}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = riskColor,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Icon(
                        imageVector = if (timeResult.isDaytime) Icons.Filled.WbSunny else Icons.Filled.NightsStay,
                        contentDescription = if (timeResult.isDaytime) "Day" else "Night",
                        tint = if (timeResult.isDaytime) Color(0xFFFBBF24) else Color(0xFFA78BFA),
                        modifier = Modifier.size(18.dp)
                    )

                    // Spinning Refresh Indicator
                    val infiniteTransition = rememberInfiniteTransition(label = "refresh_infinite")
                    val rotationAnim by if (isRefreshing) {
                        infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "refresh_spin"
                        )
                    } else {
                        androidx.compose.runtime.rememberUpdatedState(0f)
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (isLightMode) 0.5f else 0.12f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = primaryTextColor, bounded = true)
                            ) {
                                onRefresh()
                            }
                            .padding(5.dp)
                            .testTag("widget_refresh_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh weather and pollen",
                            tint = if (isRefreshing) Color(0xFF0284C7) else primaryTextColor.copy(alpha = 0.8f),
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer(rotationZ = rotationAnim)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary Clock, Date, and Temperature
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = timeResult.timeString,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = (-1).sp,
                                color = primaryTextColor,
                                fontFamily = when (widgetConfig.fontStyleName) {
                                    "Minimal Mono" -> FontFamily.Monospace
                                    "Editorial Serif" -> FontFamily.Serif
                                    else -> FontFamily.Default
                                }
                            ),
                            modifier = Modifier.testTag("widget_clock_text")
                        )

                        if (widgetConfig.showSeconds) {
                            Text(
                                text = ":${timeResult.secondsString}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color(0xFF0284C7),
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
                            )
                        }

                        if (timeResult.amPmString.isNotEmpty()) {
                            Text(
                                text = " ${timeResult.amPmString}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = secondaryTextColor.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = timeResult.dateString,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = secondaryTextColor,
                            fontWeight = FontWeight.Normal
                        )
                    )
                }

                // Weather and Temperature Pill (Interactive units toggle)
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = if (isLightMode) 0.5f else 0.08f))
                        .clickable { onToggleUnit() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("temp_unit_toggle_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Icon(
                            imageVector = TimeWeatherUtils.getWeatherIcon(primaryWeather.weatherCode, timeResult.isDaytime),
                            contentDescription = primaryWeather.weatherDescription,
                            tint = if (timeResult.isDaytime) Color(0xFFFBBF24) else Color(0xFF38BDF8),
                            modifier = Modifier.size(22.dp)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        AnimatedContent(
                            targetState = widgetConfig.temperatureUnit,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "temp_transition"
                        ) { unit ->
                            Text(
                                text = TimeWeatherUtils.formatTemperature(
                                    tempC = primaryWeather.temperatureCelsius,
                                    tempF = primaryWeather.temperatureFahrenheit,
                                    unit = unit
                                ),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = primaryTextColor,
                                    fontWeight = tempWeight,
                                    letterSpacing = (-0.5).sp
                                )
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = primaryWeather.weatherDescription,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = secondaryTextColor
                            )
                        )
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "Tap to switch units",
                            tint = Color(0xFF38BDF8).copy(alpha = 0.8f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // Primary Location Pollen & Telemetry indicators
            if (widgetConfig.showPollenBadge || widgetConfig.showWeatherDetails) {
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = if (isLightMode) 0.04f else 0.22f))
                        .clickable { onOpenDetails() }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (widgetConfig.showPollenBadge) {
                        val risk = primaryWeather.pollen.riskLevel
                        val riskColor = if (isLightMode && risk == PollenRiskLevel.VERY_LOW) Color(0xFF047857) else Color(risk.colorHex)

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(riskColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pollen: ${risk.label}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = riskColor,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = " · ${primaryWeather.pollen.dominantPollen}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = mutedTextColor
                                )
                            )
                        }
                    }

                    if (widgetConfig.showWeatherDetails) {
                        Text(
                            text = "H: ${primaryWeather.humidity}% · W: ${Math.round(primaryWeather.windSpeedKmh)}km/h",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = secondaryTextColor,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }

            // ================== COHESIVE DIVIDER ==================
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = dividerColor,
                thickness = 1.dp
            )

            // ================== SECONDARY TIMEZONE SECTION ==================
            if (secondaryCity != null) {
                val secondaryWeather = weatherMap[secondaryCity.id] ?: WeatherInfo()
                val secTimeResult = TimeWeatherUtils.getFormattedTimeForZone(
                    timezoneId = secondaryCity.timezoneId,
                    clockFormat = widgetConfig.clockFormat,
                    currentInstant = currentInstant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = if (isLightMode) 0.4f else 0.06f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = secondaryCity.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = primaryTextColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = secTimeResult.offsetString,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isLightMode) Color(0xFF0284C7) else Color(0xFF38BDF8),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${secTimeResult.timeString} ${secTimeResult.amPmString}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = mutedTextColor
                                )
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = TimeWeatherUtils.getWeatherIcon(secondaryWeather.weatherCode, secTimeResult.isDaytime),
                            contentDescription = secondaryWeather.weatherDescription,
                            tint = if (secTimeResult.isDaytime) Color(0xFFFBBF24) else Color(0xFF38BDF8),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = TimeWeatherUtils.formatTemperature(
                                tempC = secondaryWeather.temperatureCelsius,
                                tempF = secondaryWeather.temperatureFahrenheit,
                                unit = widgetConfig.temperatureUnit
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = primaryTextColor,
                                fontWeight = tempWeight,
                                fontSize = 14.sp
                            )
                        )
                        Text(
                            text = secondaryWeather.weatherDescription,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = mutedTextColor
                            )
                        )
                    }
                }
            } else {
                // Secondary placeholder instruction banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ Add secondary city below to show dual-timezone weather",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = mutedTextColor,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}
