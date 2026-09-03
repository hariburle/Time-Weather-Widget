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
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BorderStyle
import com.example.data.model.ClockFontStyle
import com.example.data.model.PollenRiskLevel
import com.example.data.model.TapTarget
import com.example.data.model.TempFontWeight
import com.example.data.model.TemperatureUnit
import com.example.data.model.TimezoneCity
import com.example.data.model.WeatherInfo
import com.example.data.model.WidgetCustomization
import com.example.data.model.WidgetLayoutFormat
import com.example.util.TimeWeatherUtils
import java.time.Instant
import kotlin.math.cos
import kotlin.math.sin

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
    onTapClock: () -> Unit = {},
    onTapDate: () -> Unit = {},
    onRefresh: () -> Unit = {},
    isRefreshing: Boolean = false,
    onTapPollen: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (cities.isEmpty()) return

    // Find Primary City
    val primaryCity = cities.getOrNull(selectedCityIndex) ?: cities.firstOrNull { it.isCurrentLocation } ?: cities.first()
    val primaryWeather = weatherMap[primaryCity.id] ?: WeatherInfo()
    val secondaryCity = cities.firstOrNull { it.id != primaryCity.id }

    val isLightMode = widgetConfig.wallpaperPreset == 3
    val isSunset = widgetConfig.wallpaperPreset == 0
    val isNeon = widgetConfig.wallpaperPreset == 1
    val isAurora = widgetConfig.wallpaperPreset == 4
    val isCyber = widgetConfig.wallpaperPreset == 5

    val primaryTextColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFF0F172A)
        0 -> Color(0xFFFFF7ED)
        1 -> Color.White
        4 -> Color(0xFFECFDF5)
        5 -> Color(0xFFF0F9FF)
        else -> Color.White
    }
    val secondaryTextColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFF334155)
        0 -> Color(0xFFFDDCAB)
        1 -> Color(0xFFE9D5FF)
        4 -> Color(0xFFA7F3D0)
        5 -> Color(0xFFBAE6FD)
        else -> Color.White.copy(alpha = 0.85f)
    }
    val mutedTextColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFF64748B)
        0 -> Color(0xFFFDBA74).copy(alpha = 0.8f)
        1 -> Color(0xFFC084FC).copy(alpha = 0.8f)
        4 -> Color(0xFF6EE7B7).copy(alpha = 0.8f)
        5 -> Color(0xFF7DD3FC).copy(alpha = 0.8f)
        else -> Color.White.copy(alpha = 0.65f)
    }
    val opacityFraction = (widgetConfig.opacityPercent / 100f).coerceIn(0f, 1f)
    val dividerColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFFCBD5E1)
        0 -> Color(0xFFFB923C).copy(alpha = 0.25f)
        1 -> Color(0xFFA855F7).copy(alpha = 0.25f)
        4 -> Color(0xFF34D399).copy(alpha = 0.25f)
        5 -> Color(0xFF38BDF8).copy(alpha = 0.25f)
        else -> Color.White.copy(alpha = 0.15f)
    }
    val borderStrokeColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFF94A3B8)
        0 -> Color(0xFFFB923C)
        1 -> Color(0xFFA855F7)
        4 -> Color(0xFF34D399)
        5 -> Color(0xFF38BDF8)
        else -> Color.White
    }

    val cornerShape = RoundedCornerShape(widgetConfig.cornerRadiusDp.dp)

    val borderAlpha = when (widgetConfig.borderStyle) {
        BorderStyle.GLASS_BORDER -> if (isLightMode) 0.5f else if (isSunset || isNeon || isAurora || isCyber) 0.55f else 0.25f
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
                Color(0xFF4A1D24).copy(alpha = opacityFraction * 0.8f),
                Color(0xFF1F121C).copy(alpha = opacityFraction * 0.8f)
            )
        )
        1 -> Brush.verticalGradient(
            listOf(
                Color(0xFF2E1065).copy(alpha = opacityFraction * 0.8f),
                Color(0xFF0F172A).copy(alpha = opacityFraction * 0.8f)
            )
        )
        4 -> Brush.verticalGradient(
            listOf(
                Color(0xFF064E3B).copy(alpha = opacityFraction * 0.8f),
                Color(0xFF06231C).copy(alpha = opacityFraction * 0.8f)
            )
        )
        5 -> Brush.verticalGradient(
            listOf(
                Color(0xFF0C4A6E).copy(alpha = opacityFraction * 0.8f),
                Color(0xFF082F49).copy(alpha = opacityFraction * 0.8f)
            )
        )
        else -> null
    }

    val solidBgColor = when (widgetConfig.wallpaperPreset) {
        3 -> Color(0xFFF8FAFC).copy(alpha = opacityFraction * 0.9f)
        2 -> Color.Black.copy(alpha = opacityFraction * 0.9f)
        else -> Color(0xFF0F172A).copy(alpha = opacityFraction * 0.8f)
    }

    val tempWeight = when (widgetConfig.tempFontWeight) {
        TempFontWeight.BOLD -> FontWeight.Bold
        TempFontWeight.REGULAR -> FontWeight.Normal
        TempFontWeight.LIGHT -> FontWeight.Light
    }

    val clockFontFamily = when (widgetConfig.clockFontStyle) {
        ClockFontStyle.EDITORIAL_SERIF -> FontFamily.Serif
        ClockFontStyle.MONO_GRID -> FontFamily.Monospace
        ClockFontStyle.PIXEL_SANS -> FontFamily.SansSerif
        ClockFontStyle.ULTRA_LIGHT -> FontFamily.SansSerif
    }

    val clockFontWeight = when (widgetConfig.clockFontStyle) {
        ClockFontStyle.ULTRA_LIGHT -> FontWeight.ExtraLight
        ClockFontStyle.EDITORIAL_SERIF -> FontWeight.Normal
        ClockFontStyle.MONO_GRID -> FontWeight.SemiBold
        ClockFontStyle.PIXEL_SANS -> FontWeight.Light
    }

    val backgroundModifier = if (widgetConfig.borderStyle == BorderStyle.PURE_TRANSPARENT) {
        Modifier
    } else if (gradientBrush != null) {
        Modifier.background(brush = gradientBrush, shape = cornerShape)
    } else {
        Modifier.background(color = solidBgColor, shape = cornerShape)
    }

    val timeResult = TimeWeatherUtils.getFormattedTimeForZone(
        timezoneId = primaryCity.timezoneId,
        clockFormat = widgetConfig.clockFormat,
        currentInstant = currentInstant
    )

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
            .padding(
                if (widgetConfig.layoutFormat == WidgetLayoutFormat.INLINE_STRIP) {
                    androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                } else {
                    androidx.compose.foundation.layout.PaddingValues(16.dp)
                }
            )
            .testTag("minimalist_widget_card")
    ) {
        when (widgetConfig.layoutFormat) {
            WidgetLayoutFormat.EXPANDED_HERO -> {
                HeroWidgetLayout(
                    primaryCity = primaryCity,
                    primaryWeather = primaryWeather,
                    secondaryCity = secondaryCity,
                    weatherMap = weatherMap,
                    timeResult = timeResult,
                    widgetConfig = widgetConfig,
                    currentInstant = currentInstant,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    mutedTextColor = mutedTextColor,
                    dividerColor = dividerColor,
                    isLightMode = isLightMode,
                    clockFontFamily = clockFontFamily,
                    clockFontWeight = clockFontWeight,
                    tempWeight = tempWeight,
                    onToggleUnit = onToggleUnit,
                    onOpenDetails = onOpenDetails,
                    onTapClock = onTapClock,
                    onTapDate = onTapDate,
                    onRefresh = onRefresh,
                    isRefreshing = isRefreshing,
                    onTapPollen = onTapPollen
                )
            }
            WidgetLayoutFormat.INLINE_STRIP -> {
                InlineStripWidgetLayout(
                    primaryCity = primaryCity,
                    primaryWeather = primaryWeather,
                    timeResult = timeResult,
                    widgetConfig = widgetConfig,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    mutedTextColor = mutedTextColor,
                    dividerColor = dividerColor,
                    isLightMode = isLightMode,
                    clockFontFamily = clockFontFamily,
                    clockFontWeight = clockFontWeight,
                    tempWeight = tempWeight,
                    onToggleUnit = onToggleUnit,
                    onOpenDetails = onOpenDetails,
                    onTapClock = onTapClock,
                    onTapDate = onTapDate,
                    onTapPollen = onTapPollen,
                    onOpenSettings = onOpenSettings,
                    onRefresh = onRefresh,
                    isRefreshing = isRefreshing
                )
            }
            WidgetLayoutFormat.ANALOG_DIAL -> {
                AnalogDialWidgetLayout(
                    primaryCity = primaryCity,
                    primaryWeather = primaryWeather,
                    timeResult = timeResult,
                    widgetConfig = widgetConfig,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    mutedTextColor = mutedTextColor,
                    dividerColor = dividerColor,
                    isLightMode = isLightMode,
                    clockFontFamily = clockFontFamily,
                    clockFontWeight = clockFontWeight,
                    tempWeight = tempWeight,
                    onToggleUnit = onToggleUnit,
                    onOpenDetails = onOpenDetails,
                    onTapClock = onTapClock,
                    onTapDate = onTapDate,
                    onRefresh = onRefresh,
                    isRefreshing = isRefreshing
                )
            }
            WidgetLayoutFormat.FORECAST_3DAY -> {
                Forecast3DayWidgetLayout(
                    primaryCity = primaryCity,
                    primaryWeather = primaryWeather,
                    timeResult = timeResult,
                    widgetConfig = widgetConfig,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    mutedTextColor = mutedTextColor,
                    dividerColor = dividerColor,
                    isLightMode = isLightMode,
                    clockFontFamily = clockFontFamily,
                    clockFontWeight = clockFontWeight,
                    tempWeight = tempWeight,
                    onToggleUnit = onToggleUnit,
                    onOpenDetails = onOpenDetails,
                    onTapClock = onTapClock,
                    onRefresh = onRefresh,
                    isRefreshing = isRefreshing
                )
            }
            WidgetLayoutFormat.MULTI_CITY -> {
                MultiCityWidgetLayout(
                    primaryCity = primaryCity,
                    primaryWeather = primaryWeather,
                    secondaryCity = secondaryCity,
                    weatherMap = weatherMap,
                    timeResult = timeResult,
                    widgetConfig = widgetConfig,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    mutedTextColor = mutedTextColor,
                    dividerColor = dividerColor,
                    isLightMode = isLightMode,
                    clockFontFamily = clockFontFamily,
                    clockFontWeight = clockFontWeight,
                    tempWeight = tempWeight,
                    onToggleUnit = onToggleUnit,
                    onOpenDetails = onOpenDetails,
                    onRefresh = onRefresh,
                    isRefreshing = isRefreshing
                )
            }
        }
    }
}

// 1. EXPANDED HERO LAYOUT
@Composable
private fun HeroWidgetLayout(
    primaryCity: TimezoneCity,
    primaryWeather: WeatherInfo,
    secondaryCity: TimezoneCity?,
    weatherMap: Map<Long, WeatherInfo>,
    timeResult: TimeWeatherUtils.FormattedTimeResult,
    widgetConfig: WidgetCustomization,
    currentInstant: Instant,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    mutedTextColor: Color,
    dividerColor: Color,
    isLightMode: Boolean,
    clockFontFamily: FontFamily,
    clockFontWeight: FontWeight,
    tempWeight: FontWeight,
    onToggleUnit: () -> Unit,
    onOpenDetails: () -> Unit,
    onTapClock: () -> Unit,
    onTapDate: () -> Unit,
    onRefresh: () -> Unit,
    isRefreshing: Boolean,
    onTapPollen: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Header Row: City Pill & Action Buttons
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
                    .clickable { onOpenDetails() }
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
                            .clickable { onTapPollen() }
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
                        contentDescription = "Refresh weather",
                        tint = if (isRefreshing) Color(0xFF0284C7) else primaryTextColor.copy(alpha = 0.8f),
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer(rotationZ = rotationAnim)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Clock, Date, and Temperature
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onTapClock() }
                    .padding(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = timeResult.timeString,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 42.sp,
                            fontWeight = clockFontWeight,
                            letterSpacing = (-1).sp,
                            color = primaryTextColor,
                            fontFamily = clockFontFamily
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onTapDate() }
                ) {
                    Text(
                        text = timeResult.dateString,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = secondaryTextColor,
                            fontWeight = FontWeight.Normal
                        )
                    )
                }
            }

            // Weather and Temperature Pill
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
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

        // Complications Row (Sunset countdown, AQI, Precip)
        val showAnyComplication = widgetConfig.showSunCountdown || widgetConfig.showAqiPill || widgetConfig.showPrecipSummary
        if (showAnyComplication) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = if (isLightMode) 0.04f else 0.22f))
                    .clickable { onOpenDetails() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (widgetConfig.showSunCountdown) {
                    val sunText = TimeWeatherUtils.calculateSunCountdown(
                        primaryWeather.sunrise,
                        primaryWeather.sunset,
                        timeResult.localHour,
                        timeResult.localMinute
                    )
                    Text(
                        text = sunText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = secondaryTextColor,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }

                if (widgetConfig.showAqiPill) {
                    val (aqiLabel, aqiColorHex) = TimeWeatherUtils.getAqiStatus(primaryWeather.pollen.usAqi)
                    Text(
                        text = aqiLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isLightMode && aqiColorHex == 0xFF10B981) Color(0xFF047857) else Color(aqiColorHex),
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                if (widgetConfig.showPrecipSummary) {
                    val precipText = TimeWeatherUtils.getPrecipitationSummary(primaryWeather.hourlyForecasts)
                    Text(
                        text = precipText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = mutedTextColor,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }

        // Secondary Location Row
        if (secondaryCity != null) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = dividerColor,
                thickness = 1.dp
            )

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
                }
            }
        }
    }
}

// 2. INLINE STRIP LAYOUT ("At a Glance Strip" - Mirrors widget_pixel_horizontal_bar)
@Composable
private fun InlineStripWidgetLayout(
    primaryCity: TimezoneCity,
    primaryWeather: WeatherInfo,
    timeResult: TimeWeatherUtils.FormattedTimeResult,
    widgetConfig: WidgetCustomization,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    mutedTextColor: Color,
    dividerColor: Color,
    isLightMode: Boolean,
    clockFontFamily: FontFamily,
    clockFontWeight: FontWeight,
    tempWeight: FontWeight,
    onToggleUnit: () -> Unit,
    onOpenDetails: () -> Unit,
    onTapClock: () -> Unit,
    onTapDate: () -> Unit,
    onTapPollen: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onRefresh: () -> Unit,
    isRefreshing: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "refresh_strip_infinite")
    val rotationAnim by if (isRefreshing) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "refresh_strip_spin"
        )
    } else {
        androidx.compose.runtime.rememberUpdatedState(0f)
    }

    val pollenRiskColor = Color(primaryWeather.pollen.riskLevel.colorHex)

    val primaryCityNameWithPin = if (primaryCity.isCurrentLocation) "${primaryCity.name} 📍"
    else if (primaryCity.isHomeLocation) "${primaryCity.name} 🏠"
    else primaryCity.name

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Time & Date Block
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onTapClock() }
                .padding(2.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeResult.timeString,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        fontWeight = clockFontWeight,
                        color = primaryTextColor,
                        fontFamily = clockFontFamily
                    )
                )
                if (timeResult.amPmString.isNotEmpty()) {
                    Text(
                        text = " ${timeResult.amPmString}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = secondaryTextColor,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
                    )
                }
            }
            Text(
                text = timeResult.dateString,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    color = secondaryTextColor,
                    fontWeight = FontWeight.Normal
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onTapDate() }
            )
        }

        // Center Spacer / Vertical Divider
        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .width(1.dp)
                .height(24.dp)
                .background(dividerColor)
        )

        // Center Details: City & Condition (Row 1) + Pollen Status (Row 2)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 2.dp),
            verticalArrangement = Arrangement.Center
        ) {
            // Row 1: City & Weather Condition
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDetails() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = primaryCityNameWithPin,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = primaryTextColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(5.dp))
                Icon(
                    imageVector = TimeWeatherUtils.getWeatherIcon(primaryWeather.weatherCode, timeResult.isDaytime),
                    contentDescription = null,
                    tint = if (timeResult.isDaytime) Color(0xFFFBBF24) else Color(0xFF38BDF8),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = primaryWeather.weatherDescription,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        color = secondaryTextColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Row 2: Prominent Pollen Badge (Always Visible, Clickable to open Pollen Radar)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onTapPollen() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🌿 Pollen: ${primaryWeather.pollen.riskLevel.label}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isLightMode && primaryWeather.pollen.riskLevel.label.contains("Low", ignoreCase = true)) Color(0xFF047857) else pollenRiskColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (widgetConfig.showSunCountdown) {
                    val sunText = TimeWeatherUtils.calculateSunCountdown(
                        primaryWeather.sunrise,
                        primaryWeather.sunset,
                        timeResult.localHour,
                        timeResult.localMinute
                    )
                    Text(
                        text = " · 🌅 $sunText",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = secondaryTextColor,
                            fontSize = 10.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        // Right: Temperature Pill & Action Buttons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            // Temperature
            Text(
                text = TimeWeatherUtils.formatTemperature(
                    tempC = primaryWeather.temperatureCelsius,
                    tempF = primaryWeather.temperatureFahrenheit,
                    unit = widgetConfig.temperatureUnit
                ),
                style = MaterialTheme.typography.titleLarge.copy(
                    color = primaryTextColor,
                    fontWeight = tempWeight,
                    fontSize = 20.sp
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onToggleUnit() }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )

            Spacer(modifier = Modifier.width(4.dp))

            // Settings Button
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable { onOpenSettings() }
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Configure widget",
                    tint = secondaryTextColor,
                    modifier = Modifier.size(15.dp)
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            // Refresh Button
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable { onRefresh() }
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh weather",
                    tint = if (isRefreshing) Color(0xFF0284C7) else secondaryTextColor,
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer(rotationZ = rotationAnim)
                )
            }
        }
    }
}

// 3. ANALOG ROLEX DIAL LAYOUT (Square Format with all information inside circular dial)
@Composable
private fun AnalogDialWidgetLayout(
    primaryCity: TimezoneCity,
    primaryWeather: WeatherInfo,
    timeResult: TimeWeatherUtils.FormattedTimeResult,
    widgetConfig: WidgetCustomization,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    mutedTextColor: Color,
    dividerColor: Color,
    isLightMode: Boolean,
    clockFontFamily: FontFamily,
    clockFontWeight: FontWeight,
    tempWeight: FontWeight,
    onToggleUnit: () -> Unit,
    onOpenDetails: () -> Unit,
    onTapClock: () -> Unit,
    onTapDate: () -> Unit,
    onRefresh: () -> Unit,
    isRefreshing: Boolean
) {
    val dialTheme = widgetConfig.rolexDialTheme
    val dialGradient = when (dialTheme) {
        0 -> listOf(Color(0xFF064E3B), Color(0xFF022C22), Color(0xFF011812)) // Emerald Submariner
        1 -> listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF020617)) // Onyx Daytona
        2 -> listOf(Color(0xFF1E1B4B), Color(0xFF0F172A), Color(0xFF030712)) // Presidential Royal Blue
        3 -> listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0), Color(0xFFCBD5E1)) // Arctic Explorer
        4 -> listOf(Color(0xFF450A0A), Color(0xFF1C1917), Color(0xFF000000)) // Crimson Cosmograph
        else -> listOf(Color(0xFF064E3B), Color(0xFF022C22), Color(0xFF011812))
    }

    val isLightDial = dialTheme == 3
    val dialAccentGold = if (isLightDial) Color(0xFFB45309) else Color(0xFFFBBF24)
    val dialTextPrimary = if (isLightDial) Color(0xFF0F172A) else Color(0xFFFFFFFF)
    val dialTextSecondary = if (isLightDial) Color(0xFF475569) else Color(0xFFD1D5DB)
    val dialTextMuted = if (isLightDial) Color(0xFF64748B) else Color(0xFF9CA3AF)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        // Square Container with Round Rolex Bezel
        Box(
            modifier = Modifier
                .size(280.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(dialGradient))
                .border(4.dp, Brush.sweepGradient(listOf(Color(0xFFF59E0B), Color(0xFFFEF3C7), Color(0xFFD97706), Color(0xFFFEF3C7), Color(0xFFF59E0B))), CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                .shadow(12.dp, CircleShape)
                .clickable { onOpenDetails() }
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            // Analog Watch Hands and Dial Marks Canvas
            Canvas(modifier = Modifier.size(250.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f

                // Outer Minute Track Ring
                drawCircle(
                    color = dialAccentGold.copy(alpha = 0.4f),
                    radius = radius - 4.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx())
                )

                // 60-Minute Sub-ticks & 12 Major Hour Markers
                for (i in 0 until 60) {
                    val angle = Math.toRadians((i * 6 - 90).toDouble())
                    val isHour = i % 5 == 0
                    val isQuarter = i % 15 == 0
                    val tickLen = if (isQuarter) 10.dp.toPx() else if (isHour) 7.dp.toPx() else 3.dp.toPx()
                    val tickWidth = if (isQuarter) 3.dp.toPx() else if (isHour) 2.dp.toPx() else 0.8.dp.toPx()
                    val tickColor = if (isHour) dialAccentGold else dialAccentGold.copy(alpha = 0.4f)

                    val p1 = Offset(
                        center.x + (radius - 6.dp.toPx() - tickLen) * cos(angle).toFloat(),
                        center.y + (radius - 6.dp.toPx() - tickLen) * sin(angle).toFloat()
                    )
                    val p2 = Offset(
                        center.x + (radius - 6.dp.toPx()) * cos(angle).toFloat(),
                        center.y + (radius - 6.dp.toPx()) * sin(angle).toFloat()
                    )
                    drawLine(
                        color = tickColor,
                        start = p1,
                        end = p2,
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round
                    )
                }

                // Hour Hand (Luminescent Rolex Baton Hand)
                val hourAngle = Math.toRadians(((timeResult.localHour % 12 + timeResult.localMinute / 60f) * 30 - 90).toDouble())
                val hourHandLen = radius * 0.48f
                val hourEnd = Offset(
                    center.x + hourHandLen * cos(hourAngle).toFloat(),
                    center.y + hourHandLen * sin(hourAngle).toFloat()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = center,
                    end = hourEnd,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = dialAccentGold,
                    start = center,
                    end = hourEnd,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Minute Hand (Luminescent Rolex Needle Hand)
                val minuteAngle = Math.toRadians((timeResult.localMinute * 6 - 90).toDouble())
                val minuteHandLen = radius * 0.72f
                val minEnd = Offset(
                    center.x + minuteHandLen * cos(minuteAngle).toFloat(),
                    center.y + minuteHandLen * sin(minuteAngle).toFloat()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = center,
                    end = minEnd,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = dialAccentGold,
                    start = center,
                    end = minEnd,
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Sweeping Gold Center Cap
                drawCircle(color = dialAccentGold, radius = 4.5.dp.toPx())
                drawCircle(color = Color(0xFF0F172A), radius = 2.dp.toPx())
            }

            // Complications inside the circular dial
            Column(
                modifier = Modifier
                    .size(240.dp)
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top: Rolex Crown & City Label (12 o'clock)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onOpenDetails() }
                        .padding(top = 10.dp)
                ) {
                    Text(
                        text = "👑",
                        fontSize = 16.sp
                    )
                    Text(
                        text = (primaryCity.name).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            color = dialAccentGold,
                            letterSpacing = 1.5.sp,
                            fontSize = 12.sp
                        )
                    )
                    Text(
                        text = "OYSTER PERPETUAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = dialTextMuted,
                            letterSpacing = 1.sp,
                            fontSize = 8.sp
                        )
                    )
                }

                // Middle Row: Dual-Time Subdial (9 o'clock), Center Temp, and Date Window (3 o'clock)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Subdial (9 o'clock)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                            .border(1.dp, dialAccentGold.copy(alpha = 0.4f), CircleShape)
                            .clickable { onTapClock() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = timeResult.timeString,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = dialAccentGold,
                                fontSize = 9.sp,
                                fontFamily = clockFontFamily
                            )
                        )
                    }

                    // Center: Temperature & Weather Condition
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleUnit() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = TimeWeatherUtils.formatTemperature(
                                tempC = primaryWeather.temperatureCelsius,
                                tempF = primaryWeather.temperatureFahrenheit,
                                unit = widgetConfig.temperatureUnit
                            ),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = dialTextPrimary,
                                fontSize = 22.sp
                            )
                        )
                        val emoji = TimeWeatherUtils.getWeatherEmoji(primaryWeather.weatherCode, timeResult.isDaytime)
                        Text(
                            text = "$emoji ${primaryWeather.weatherDescription}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = dialTextSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.sp
                            ),
                            maxLines = 1
                        )
                    }

                    // Date Cyclops Window (3 o'clock)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White)
                            .border(1.5.dp, Color(0xFFCBD5E1), RoundedCornerShape(6.dp))
                            .clickable { onTapDate() }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = timeResult.dateString.takeLast(6).trim(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A),
                                fontSize = 10.sp
                            )
                        )
                    }
                }

                // Bottom: Chronometer & Pollen Badge (6 o'clock)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onTapDate() }
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "SUPERLATIVE CHRONOMETER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = dialAccentGold.copy(alpha = 0.9f),
                            letterSpacing = 0.8.sp,
                            fontSize = 7.5.sp
                        )
                    )
                    val pollenRisk = primaryWeather.pollen.riskLevel
                    Text(
                        text = "🌿 POLLEN: ${pollenRisk.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isLightDial) Color(0xFF047857) else Color(0xFF34D399),
                            fontSize = 8.sp
                        )
                    )
                }
            }
        }
    }
}

// 4. 3-DAY FORECAST MINI-BAR LAYOUT
@Composable
private fun Forecast3DayWidgetLayout(
    primaryCity: TimezoneCity,
    primaryWeather: WeatherInfo,
    timeResult: TimeWeatherUtils.FormattedTimeResult,
    widgetConfig: WidgetCustomization,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    mutedTextColor: Color,
    dividerColor: Color,
    isLightMode: Boolean,
    clockFontFamily: FontFamily,
    clockFontWeight: FontWeight,
    tempWeight: FontWeight,
    onToggleUnit: () -> Unit,
    onOpenDetails: () -> Unit,
    onTapClock: () -> Unit,
    onRefresh: () -> Unit,
    isRefreshing: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Top row with City & Clock
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onOpenDetails() }
            ) {
                Text(
                    text = primaryCity.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "· ${timeResult.timeString} ${timeResult.amPmString}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = secondaryTextColor,
                        fontFamily = clockFontFamily
                    )
                )
            }

            Text(
                text = TimeWeatherUtils.formatTemperature(
                    tempC = primaryWeather.temperatureCelsius,
                    tempF = primaryWeather.temperatureFahrenheit,
                    unit = widgetConfig.temperatureUnit
                ),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = primaryTextColor,
                    fontWeight = tempWeight
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onToggleUnit() }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3-Day Forecast Cards Row
        val days = primaryWeather.dailyForecasts.take(3)
        if (days.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                days.forEachIndexed { idx, day ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = if (isLightMode) 0.4f else 0.08f))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (idx == 0) "Today" else day.dayName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = secondaryTextColor
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Icon(
                            imageVector = TimeWeatherUtils.getWeatherIcon(day.weatherCode, true),
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val maxStr = TimeWeatherUtils.formatTempShort(day.maxTempC, day.maxTempF, widgetConfig.temperatureUnit)
                        val minStr = TimeWeatherUtils.formatTempShort(day.minTempC, day.minTempF, widgetConfig.temperatureUnit)
                        Text(
                            text = "$maxStr / $minStr",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = primaryTextColor,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

// 5. MULTI-CITY LIST LAYOUT
@Composable
private fun MultiCityWidgetLayout(
    primaryCity: TimezoneCity,
    primaryWeather: WeatherInfo,
    secondaryCity: TimezoneCity?,
    weatherMap: Map<Long, WeatherInfo>,
    timeResult: TimeWeatherUtils.FormattedTimeResult,
    widgetConfig: WidgetCustomization,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    mutedTextColor: Color,
    dividerColor: Color,
    isLightMode: Boolean,
    clockFontFamily: androidx.compose.ui.text.font.FontFamily,
    clockFontWeight: androidx.compose.ui.text.font.FontWeight,
    tempWeight: androidx.compose.ui.text.font.FontWeight,
    onToggleUnit: () -> Unit,
    onOpenDetails: () -> Unit,
    onRefresh: () -> Unit,
    isRefreshing: Boolean
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isHorizontal = maxWidth > maxHeight * 1.5f || maxHeight < 150.dp

        if (isHorizontal) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                // Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Multi-City Weather 🌍",
                        color = primaryTextColor,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = secondaryTextColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val cities = mutableListOf(primaryCity)
                if (secondaryCity != null) {
                    cities.add(secondaryCity)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cities.forEachIndexed { index, city ->
                        val weather = weatherMap[city.id] ?: primaryWeather
                        val localTime = TimeWeatherUtils.getFormattedTimeForZone(
                            timezoneId = city.timezoneId,
                            clockFormat = widgetConfig.clockFormat,
                            currentInstant = java.time.Instant.now()
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = if (isLightMode) 0.4f else 0.08f))
                                .clickable { onOpenDetails() }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (city.isCurrentLocation) "${city.name} 📍" else city.name,
                                color = primaryTextColor,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = localTime.timeString,
                                color = primaryTextColor,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = clockFontFamily)
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = localTime.offsetString,
                                color = mutedTextColor,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = TimeWeatherUtils.getWeatherEmoji(weather.weatherCode, weather.isDay),
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = TimeWeatherUtils.formatTemperature(
                                    tempC = weather.temperatureCelsius,
                                    tempF = weather.temperatureFahrenheit,
                                    unit = widgetConfig.temperatureUnit
                                ),
                                color = primaryTextColor,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = tempWeight, fontSize = 11.sp)
                            )
                        }
                    }
                }
            }
        } else {
            // Vertical Layout List (Android World Clock style)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                // Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Multi-City Weather 🌍",
                        color = primaryTextColor,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = secondaryTextColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Display up to 3 cities in preview for clean spacing
                val cities = mutableListOf(primaryCity)
                if (secondaryCity != null) {
                    cities.add(secondaryCity)
                }

                cities.forEachIndexed { index, city ->
                    val weather = weatherMap[city.id] ?: primaryWeather
                    val localTime = TimeWeatherUtils.getFormattedTimeForZone(
                        timezoneId = city.timezoneId,
                        clockFormat = widgetConfig.clockFormat,
                        currentInstant = Instant.now()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDetails() }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Column: City Name + Timezone Offset
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (city.isCurrentLocation) "${city.name} 📍" else city.name,
                                color = primaryTextColor,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = localTime.offsetString,
                                color = mutedTextColor,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }

                        // Right block: Weather Badge + Large Clock
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            // Weather condition: Emoji + Temp + Description
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = TimeWeatherUtils.getWeatherEmoji(weather.weatherCode, weather.isDay),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = TimeWeatherUtils.formatTemperature(
                                            tempC = weather.temperatureCelsius,
                                            tempF = weather.temperatureFahrenheit,
                                            unit = widgetConfig.temperatureUnit
                                        ),
                                        color = secondaryTextColor,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                    )
                                }
                                Text(
                                    text = weather.weatherDescription,
                                    color = mutedTextColor,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }

                            // Large Digital Clock Time
                            Row(
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = localTime.timeString,
                                    color = primaryTextColor,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = clockFontFamily,
                                        fontWeight = clockFontWeight,
                                        fontSize = 22.sp,
                                        letterSpacing = (-0.5).sp
                                    )
                                )
                                if (localTime.amPmString.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = localTime.amPmString,
                                        color = mutedTextColor,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = clockFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (index < cities.size - 1) {
                        HorizontalDivider(color = dividerColor.copy(alpha = 0.5f), thickness = 1.dp)
                    }
                }
            }
        }
    }
}
