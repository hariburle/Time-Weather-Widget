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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.data.model.ClockFormat
import com.example.data.model.TempFontWeight
import com.example.data.model.TemperatureUnit
import com.example.data.model.WidgetCustomization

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
                .padding(bottom = 32.dp)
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
                        text = "Widget Customizer",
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

            Spacer(modifier = Modifier.height(14.dp))

            // Theme & Color Preset Selector
            Text(
                text = "THEME & COLOR ACCENT",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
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
                UnitOptionChip(
                    title = "Frost Light",
                    isSelected = config.wallpaperPreset == 3,
                    onClick = { onConfigChanged(config.copy(wallpaperPreset = 3)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 1. Transparency & Glassmorphism Slider
            Text(
                text = "SURFACE OPACITY (${config.opacityPercent}%)",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = if (config.opacityPercent == 0) "Pure Minimalist Transparent (Floating glyphs)" else "Frosted Acrylic Glass with subtle borders",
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

            // 2. Temperature Unit Selector (Celsius, Fahrenheit, Both)
            Text(
                text = "TEMPERATURE DISPLAY UNIT",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold
                )
            )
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

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Clock Format (12h vs 24h)
            Text(
                text = "CLOCK TIME FORMAT",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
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

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Typography Style
            Text(
                text = "CLOCK FONT STYLE",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitOptionChip(
                    title = "Modern Sans",
                    isSelected = config.fontStyleName == "Modern Sans" || config.fontStyleName == "Pixel Modern",
                    onClick = { onConfigChanged(config.copy(fontStyleName = "Modern Sans")) },
                    modifier = Modifier.weight(1f)
                )
                UnitOptionChip(
                    title = "Minimal Mono",
                    isSelected = config.fontStyleName == "Minimal Mono",
                    onClick = { onConfigChanged(config.copy(fontStyleName = "Minimal Mono")) },
                    modifier = Modifier.weight(1f)
                )
                UnitOptionChip(
                    title = "Editorial Serif",
                    isSelected = config.fontStyleName == "Editorial Serif",
                    onClick = { onConfigChanged(config.copy(fontStyleName = "Editorial Serif")) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Border Appearance Selector
            Text(
                text = "BORDER APPEARANCE & OUTLINE",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold
                )
            )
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

            Spacer(modifier = Modifier.height(18.dp))

            // 6. Temperature Font Weight Selector
            Text(
                text = "TEMPERATURE FONT WEIGHT",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitOptionChip(
                    title = "Bold",
                    isSelected = config.tempFontWeight == TempFontWeight.BOLD,
                    onClick = { onConfigChanged(config.copy(tempFontWeight = TempFontWeight.BOLD)) },
                    modifier = Modifier.weight(1f)
                )
                UnitOptionChip(
                    title = "Regular",
                    isSelected = config.tempFontWeight == TempFontWeight.REGULAR,
                    onClick = { onConfigChanged(config.copy(tempFontWeight = TempFontWeight.REGULAR)) },
                    modifier = Modifier.weight(1f)
                )
                UnitOptionChip(
                    title = "Light",
                    isSelected = config.tempFontWeight == TempFontWeight.LIGHT,
                    onClick = { onConfigChanged(config.copy(tempFontWeight = TempFontWeight.LIGHT)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 7. Element Toggles
            Text(
                text = "DATA DENSITY & TOGGLES",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(6.dp))

            ToggleOptionRow(
                label = "Show Live Pollen Risk Badge",
                subtitle = "Displays current allergen level on widget",
                checked = config.showPollenBadge,
                onCheckedChange = { onConfigChanged(config.copy(showPollenBadge = it)) }
            )

            ToggleOptionRow(
                label = "Show Relative Time Offset",
                subtitle = "Displays '+8h ahead' or 'Local'",
                checked = config.showRelativeOffset,
                onCheckedChange = { onConfigChanged(config.copy(showRelativeOffset = it)) }
            )

            ToggleOptionRow(
                label = "Show Live Seconds",
                subtitle = "Subtle pulsing ticker beside clock",
                checked = config.showSeconds,
                onCheckedChange = { onConfigChanged(config.copy(showSeconds = it)) }
            )

            ToggleOptionRow(
                label = "Show Humidity & Wind Telemetry",
                subtitle = "Extra weather indicators in footer",
                checked = config.showWeatherDetails,
                onCheckedChange = { onConfigChanged(config.copy(showWeatherDetails = it)) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Home Screen Widget Setup Banner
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
                        text = "Touch & hold on your home screen -> Tap 'Widgets' -> Search 'Skyline Time & Weather' -> Drag to home screen!",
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
            .padding(vertical = 10.dp, horizontal = 6.dp),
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
