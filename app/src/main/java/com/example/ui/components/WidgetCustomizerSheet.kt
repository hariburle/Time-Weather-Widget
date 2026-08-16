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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BorderStyle
import com.example.data.model.ClockFontStyle
import com.example.data.model.ClockFormat
import com.example.data.model.TapTarget
import com.example.data.model.TempFontWeight
import com.example.data.model.TemperatureUnit
import com.example.data.model.WidgetCustomization
import com.example.data.model.WidgetLayoutFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetCustomizerSheet(
    config: WidgetCustomization,
    onConfigChanged: (WidgetCustomization) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF131B26),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        modifier = Modifier.testTag("widget_customizer_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Widgets,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Widget Studio & Customizer",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1. Widget Layout Formats
            SectionHeader(title = "WIDGET LAYOUT STYLE", icon = Icons.Filled.ViewAgenda)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetLayoutFormat.entries.forEach { format ->
                    val isSelected = config.layoutFormat == format
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) Color(0xFF0284C7).copy(alpha = 0.2f) else Color(0xFF1E293B))
                            .border(
                                1.dp,
                                if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onConfigChanged(config.copy(layoutFormat = format)) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = format.label,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color(0xFF38BDF8) else Color.White,
                                    fontSize = 15.sp
                                )
                            )
                            Text(
                                text = format.subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color(0xFF38BDF8) else Color.Transparent)
                                .border(
                                    2.dp,
                                    if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.3f),
                                    CircleShape
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Theme & Color Preset Selector
            SectionHeader(title = "COLOR THEME & ACCENT")
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UnitOptionChip(
                        title = "Sunset Glow",
                        isSelected = config.wallpaperPreset == 0,
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 0)) },
                        modifier = Modifier.weight(1f)
                    )
                    UnitOptionChip(
                        title = "Neon Dark",
                        isSelected = config.wallpaperPreset == 1,
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 1)) },
                        modifier = Modifier.weight(1f)
                    )
                    UnitOptionChip(
                        title = "OLED Black",
                        isSelected = config.wallpaperPreset == 2,
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 2)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UnitOptionChip(
                        title = "Frost Light",
                        isSelected = config.wallpaperPreset == 3,
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 3)) },
                        modifier = Modifier.weight(1f)
                    )
                    UnitOptionChip(
                        title = "Aurora Green",
                        isSelected = config.wallpaperPreset == 4,
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 4)) },
                        modifier = Modifier.weight(1f)
                    )
                    UnitOptionChip(
                        title = "Cyber Cyan",
                        isSelected = config.wallpaperPreset == 5,
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 5)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3. Custom Clock Typography
            SectionHeader(title = "CLOCK FONT TYPOGRAPHY")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClockFontStyle.entries.forEach { style ->
                    UnitOptionChip(
                        title = style.label,
                        isSelected = config.clockFontStyle == style,
                        onClick = { onConfigChanged(config.copy(clockFontStyle = style)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 4. Interactive Tap Actions
            SectionHeader(title = "INTERACTIVE TAP SHORTCUTS", icon = Icons.Filled.TouchApp)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TapActionConfigRow(
                    targetTitle = "Clock Tap Action",
                    currentTarget = config.tapClockAction,
                    onSelected = { onConfigChanged(config.copy(tapClockAction = it)) }
                )
                TapActionConfigRow(
                    targetTitle = "Date Tap Action",
                    currentTarget = config.tapDateAction,
                    onSelected = { onConfigChanged(config.copy(tapDateAction = it)) }
                )
                TapActionConfigRow(
                    targetTitle = "Weather Tap Action",
                    currentTarget = config.tapWeatherAction,
                    onSelected = { onConfigChanged(config.copy(tapWeatherAction = it)) }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 5. Widget Complications & Data Chips
            SectionHeader(title = "WIDGET COMPLICATIONS (DATA CHIPS)")
            Spacer(modifier = Modifier.height(6.dp))

            ToggleOptionRow(
                label = "Sunrise & Sunset Countdown",
                subtitle = "e.g., '🌅 Sunrise in 4h' or '🌇 Sunset in 2h'",
                checked = config.showSunCountdown,
                onCheckedChange = { onConfigChanged(config.copy(showSunCountdown = it)) }
            )

            ToggleOptionRow(
                label = "Air Quality Index (AQI) Pill",
                subtitle = "Live US AQI indicator with color alert",
                checked = config.showAqiPill,
                onCheckedChange = { onConfigChanged(config.copy(showAqiPill = it)) }
            )

            ToggleOptionRow(
                label = "Precipitation Forecast Pill",
                subtitle = "Rain likelihood and upcoming precipitation time",
                checked = config.showPrecipSummary,
                onCheckedChange = { onConfigChanged(config.copy(showPrecipSummary = it)) }
            )

            ToggleOptionRow(
                label = "Live Pollen Risk Badge",
                subtitle = "Tree, grass, weed allergen level banner",
                checked = config.showPollenBadge,
                onCheckedChange = { onConfigChanged(config.copy(showPollenBadge = it)) }
            )

            ToggleOptionRow(
                label = "Show Live Seconds",
                subtitle = "Pulsing ticker beside digital clock",
                checked = config.showSeconds,
                onCheckedChange = { onConfigChanged(config.copy(showSeconds = it)) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 6. Surface Opacity Slider
            SectionHeader(title = "SURFACE OPACITY (${config.opacityPercent}%)")
            Text(
                text = if (config.opacityPercent == 0) "Pure Minimalist Transparent" else "Frosted Acrylic Glass with adaptive gradient",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color.White.copy(alpha = 0.6f)
                )
            )
            Slider(
                value = config.opacityPercent.toFloat(),
                onValueChange = { onConfigChanged(config.copy(opacityPercent = it.toInt())) },
                valueRange = 0f..80f,
                steps = 7,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF38BDF8),
                    activeTrackColor = Color(0xFF38BDF8),
                    inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                ),
                modifier = Modifier.fillMaxWidth().testTag("transparency_slider")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 7. Temperature Units & Clock Format
            SectionHeader(title = "TEMPERATURE UNIT & FORMAT")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitOptionChip(
                    title = "Celsius (°C)",
                    isSelected = config.temperatureUnit == TemperatureUnit.CELSIUS,
                    onClick = { onConfigChanged(config.copy(temperatureUnit = TemperatureUnit.CELSIUS)) },
                    modifier = Modifier.weight(1f)
                )
                UnitOptionChip(
                    title = "Fahrenheit (°F)",
                    isSelected = config.temperatureUnit == TemperatureUnit.FAHRENHEIT,
                    onClick = { onConfigChanged(config.copy(temperatureUnit = TemperatureUnit.FAHRENHEIT)) },
                    modifier = Modifier.weight(1f)
                )
                UnitOptionChip(
                    title = "Dual (°C · °F)",
                    isSelected = config.temperatureUnit == TemperatureUnit.BOTH,
                    onClick = { onConfigChanged(config.copy(temperatureUnit = TemperatureUnit.BOTH)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitOptionChip(
                    title = "12-Hour (AM/PM)",
                    isSelected = config.clockFormat == ClockFormat.FORMAT_12H,
                    onClick = { onConfigChanged(config.copy(clockFormat = ClockFormat.FORMAT_12H)) },
                    modifier = Modifier.weight(1f)
                )
                UnitOptionChip(
                    title = "24-Hour (Military)",
                    isSelected = config.clockFormat == ClockFormat.FORMAT_24H,
                    onClick = { onConfigChanged(config.copy(clockFormat = ClockFormat.FORMAT_24H)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 8. Border Appearance Selector
            SectionHeader(title = "BORDER APPEARANCE")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitOptionChip(
                    title = "Glass Border",
                    isSelected = config.borderStyle == BorderStyle.GLASS_BORDER,
                    onClick = { onConfigChanged(config.copy(borderStyle = BorderStyle.GLASS_BORDER)) },
                    modifier = Modifier.weight(1f)
                )
                UnitOptionChip(
                    title = "Borderless",
                    isSelected = config.borderStyle == BorderStyle.BORDERLESS,
                    onClick = { onConfigChanged(config.copy(borderStyle = BorderStyle.BORDERLESS)) },
                    modifier = Modifier.weight(1f)
                )
                UnitOptionChip(
                    title = "Pure Floating",
                    isSelected = config.borderStyle == BorderStyle.PURE_TRANSPARENT,
                    onClick = { onConfigChanged(config.copy(borderStyle = BorderStyle.PURE_TRANSPARENT)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Homescreen Setup Helper
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1E293B))
                    .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Widgets,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add to Home Screen",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Touch & hold on your home screen -> Tap 'Widgets' -> Select 'Skyline Time & Weather' -> Place on home screen!",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.8f),
                            lineHeight = 18.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                color = Color(0xFF38BDF8),
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        )
    }
}

@Composable
private fun TapActionConfigRow(
    targetTitle: String,
    currentTarget: TapTarget,
    onSelected: (TapTarget) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E293B).copy(alpha = 0.6f))
            .padding(10.dp)
    ) {
        Text(
            text = targetTitle,
            style = MaterialTheme.typography.labelMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TapTarget.entries.forEach { target ->
                val isSel = currentTarget == target
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSel) Color(0xFF38BDF8).copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.2f))
                        .border(
                            1.dp,
                            if (isSel) Color(0xFF38BDF8) else Color.Transparent,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelected(target) }
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = target.label.split(" ").firstOrNull() ?: target.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isSel) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.7f),
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun UnitOptionChip(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) Color(0xFF38BDF8).copy(alpha = 0.2f) else Color(0xFF1E293B))
            .border(
                1.dp,
                if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.1f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.8f),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun ToggleOptionRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White.copy(alpha = 0.6f)
                )
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF38BDF8),
                uncheckedThumbColor = Color.White.copy(alpha = 0.6f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.15f)
            )
        )
    }
}
