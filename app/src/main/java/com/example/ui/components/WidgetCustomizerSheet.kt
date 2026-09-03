package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BorderStyle
import com.example.data.model.ClockFontStyle
import com.example.data.model.ClockFormat
import com.example.data.model.TapTarget
import com.example.data.model.TempFontWeight
import com.example.data.model.TemperatureUnit
import com.example.data.model.TimezoneCity
import com.example.data.model.WidgetCustomization
import com.example.data.model.WidgetLayoutFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetCustomizerSheet(
    config: WidgetCustomization,
    onConfigChanged: (WidgetCustomization) -> Unit,
    activeWidgetIds: List<Int>,
    selectedConfigId: Int,
    onSelectedConfigIdChanged: (Int) -> Unit,
    savedCities: List<TimezoneCity> = emptyList(),
    allWidgetConfigs: List<WidgetCustomization> = emptyList(),
    is1x1Widget: Boolean = false,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current

    LaunchedEffect(is1x1Widget, config.temperatureUnit) {
        if (is1x1Widget && config.temperatureUnit == TemperatureUnit.BOTH) {
            onConfigChanged(config.copy(temperatureUnit = TemperatureUnit.CELSIUS))
        }
    }

    // Android System Back Button (Hardware / Gesture)
    androidx.activity.compose.BackHandler(enabled = true) {
        onDismiss()
    }
    
    val activeConfigsMap = remember(allWidgetConfigs) { allWidgetConfigs.associateBy { it.configId } }

    val visibleWidgetIds = remember(activeWidgetIds, activeConfigsMap, selectedConfigId) {
        activeWidgetIds.filter { id -> id == selectedConfigId || activeConfigsMap.containsKey(id) }
    }

    val selectedCity = if (config.assignedCityId == 0L) {
        savedCities.firstOrNull { it.isCurrentLocation } ?: savedCities.firstOrNull()
    } else {
        savedCities.firstOrNull { it.id == config.assignedCityId } ?: savedCities.firstOrNull()
    }
    val currentCityName = selectedCity?.name ?: "Primary Location"
    val activeIndex = visibleWidgetIds.indexOf(selectedConfigId)
    val currentWidgetDisplayName = when {
        config.widgetNickname.isNotBlank() -> config.widgetNickname
        activeIndex != -1 -> "Widget ${activeIndex + 1}: $currentCityName"
        else -> "$currentCityName (${config.layoutFormat.label})"
    }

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
            val hasWidgets = activeWidgetIds.isNotEmpty()

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (hasWidgets) Icons.Filled.Widgets else Icons.Filled.Settings,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasWidgets) "Widget Studio & Customizer" else "Global App Settings",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                    }
                    Text(
                        text = if (hasWidgets) "Configuring: $currentWidgetDisplayName" else "Configure units, clock formats, and theme accents",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.SemiBold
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

            if (hasWidgets) {
                // Widget Instance Selector Row (Always displayed when widgets are active on launcher)
                if (visibleWidgetIds.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    SectionHeader(title = "ACTIVE WIDGET INSTANCES", icon = Icons.Filled.Widgets)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleWidgetIds.forEachIndexed { index, id ->
                            val isSelected = selectedConfigId == id
                            val widgetConfigForId = activeConfigsMap[id] ?: WidgetCustomization(configId = id)
                            
                            // Look up the city name for this specific widget configuration
                            val city = if (widgetConfigForId.assignedCityId == 0L) {
                                savedCities.firstOrNull { it.isCurrentLocation } ?: savedCities.firstOrNull()
                            } else {
                                savedCities.firstOrNull { it.id == widgetConfigForId.assignedCityId }
                            }
                            val cityName = city?.name ?: "Primary Location"

                            val labelText = if (widgetConfigForId.widgetNickname.isNotBlank()) {
                                widgetConfigForId.widgetNickname
                            } else {
                                "Widget ${index + 1}: $cityName"
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) Color(0xFF0284C7).copy(alpha = 0.25f) else Color(0xFF1E293B))
                                    .border(
                                        1.dp,
                                        if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectedConfigIdChanged(id) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color(0xFF38BDF8) else Color(0xFF10B981))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = labelText,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color(0xFF38BDF8) else Color.White,
                                                fontSize = 13.sp
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = "${widgetConfigForId.layoutFormat.label} (#$id)",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = if (isSelected) Color(0xFF38BDF8).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.5f),
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Widget Nickname / Label Section
                SectionHeader(title = "WIDGET NICKNAME / LABEL", icon = Icons.Filled.Edit)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = config.widgetNickname,
                    onValueChange = { onConfigChanged(config.copy(widgetNickname = it)) },
                    placeholder = {
                        Text(
                            text = if (activeIndex != -1) "e.g. Widget ${activeIndex + 1}: $currentCityName" else "e.g. Home Screen Weather",
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 14.sp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF38BDF8),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                        focusedContainerColor = Color(0xFF1E293B),
                        unfocusedContainerColor = Color(0xFF1E293B)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Assigned Location Selection Section with Dropdown
                SectionHeader(title = "ASSIGNED LOCATION", icon = Icons.Filled.Public)
                Spacer(modifier = Modifier.height(8.dp))

                var expandedLocationDropdown by remember { mutableStateOf(false) }
                val selectedCity = if (config.assignedCityId == 0L) {
                    null
                } else {
                    savedCities.firstOrNull { it.id == config.assignedCityId }
                }
                val selectedLocationLabel = selectedCity?.name ?: "📍 Auto (Current City)"

                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E293B))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .clickable { expandedLocationDropdown = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedLocationLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = "Expand Location Options",
                                tint = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = expandedLocationDropdown,
                        onDismissRequest = { expandedLocationDropdown = false },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .background(Color(0xFF1E293B))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "📍 Auto (Current City)",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                )
                            },
                            onClick = {
                                onConfigChanged(config.copy(assignedCityId = 0L))
                                expandedLocationDropdown = false
                            }
                        )
                        savedCities.forEach { city ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        city.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = Color.White)
                                    )
                                },
                                onClick = {
                                    onConfigChanged(config.copy(assignedCityId = city.id))
                                    expandedLocationDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 1. Widget Layout Formats
                SectionHeader(title = "WIDGET LAYOUT STYLE", icon = Icons.Filled.ViewAgenda)
                Spacer(modifier = Modifier.height(8.dp))
                if (is1x1Widget) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0284C7).copy(alpha = 0.15f))
                            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "1x1 Compact Pill Layout",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF38BDF8),
                                        fontSize = 15.sp
                                    )
                                )
                                Text(
                                    text = "1x1 launcher widgets automatically use the compact vertical weather layout. Analog dial, 3-day forecast, and at a glance strips are not supported on 1x1.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                )
                            }
                        }
                    }
                } else {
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
                                    .clickable {
                                        var newConfig = config.copy(layoutFormat = format)
                                        if (format != WidgetLayoutFormat.EXPANDED_HERO && newConfig.temperatureUnit == TemperatureUnit.BOTH) {
                                            newConfig = newConfig.copy(temperatureUnit = TemperatureUnit.CELSIUS)
                                        }
                                        onConfigChanged(newConfig)
                                    }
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
                }

                // Rolex Specific Dial Themes when ANALOG_DIAL is chosen
                if (!is1x1Widget && config.layoutFormat == WidgetLayoutFormat.ANALOG_DIAL) {
                    Spacer(modifier = Modifier.height(16.dp))
                    SectionHeader(title = "ROLEX OYSTER DIAL THEME", icon = Icons.Filled.Watch)
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val rolexThemes = listOf(
                            Triple(0, "Emerald Submariner", listOf(Color(0xFF064E3B), Color(0xFF022C22), Color(0xFFFBBF24))),
                            Triple(1, "Onyx Daytona", listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFFE2E8F0))),
                            Triple(2, "Presidential Royal", listOf(Color(0xFF1E1B4B), Color(0xFF0F172A), Color(0xFFF472B6))),
                            Triple(3, "Arctic Explorer", listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0), Color(0xFF334155))),
                            Triple(4, "Crimson Cosmograph", listOf(Color(0xFF450A0A), Color(0xFF1C1917), Color(0xFFFBBF24)))
                        )

                        rolexThemes.forEach { (themeId, themeName, palette) ->
                            val isThemeSelected = config.rolexDialTheme == themeId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isThemeSelected) Color(0xFF0284C7).copy(alpha = 0.2f) else Color(0xFF1E293B))
                                    .border(1.dp, if (isThemeSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                    .clickable { onConfigChanged(config.copy(rolexDialTheme = themeId)) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Brush.radialGradient(palette.take(2)))
                                            .border(1.5.dp, palette[2], CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = themeName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (isThemeSelected) Color(0xFF38BDF8) else Color.White,
                                            fontSize = 14.sp
                                        )
                                    )
                                }
                                if (isThemeSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Surface Opacity Slider (nested with Layout Style)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1E293B))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Surface Opacity",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        )
                        Text(
                            text = "${config.opacityPercent}%",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8)
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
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
                    Text(
                        text = if (config.opacityPercent == 0) "Pure Minimalist Transparent" else "Frosted Acrylic Glass with adaptive gradient",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 10.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // 2. Theme & Color Preset Selector
            SectionHeader(title = "COLOR THEME & ACCENT")
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColorPresetChip(
                        title = "Sunset Glow",
                        isSelected = config.wallpaperPreset == 0,
                        colors = listOf(Color(0xFFF97316), Color(0xFFEA580C)),
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 0)) },
                        modifier = Modifier.weight(1f)
                    )
                    ColorPresetChip(
                        title = "Neon Dark",
                        isSelected = config.wallpaperPreset == 1,
                        colors = listOf(Color(0xFF8B5CF6), Color(0xFF4C1D95)),
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 1)) },
                        modifier = Modifier.weight(1f)
                    )
                    ColorPresetChip(
                        title = "OLED Black",
                        isSelected = config.wallpaperPreset == 2,
                        colors = listOf(Color.Black),
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 2)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColorPresetChip(
                        title = "Frost Light",
                        isSelected = config.wallpaperPreset == 3,
                        colors = listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8)),
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 3)) },
                        modifier = Modifier.weight(1f)
                    )
                    ColorPresetChip(
                        title = "Aurora Green",
                        isSelected = config.wallpaperPreset == 4,
                        colors = listOf(Color(0xFF10B981), Color(0xFF064E3B)),
                        onClick = { onConfigChanged(config.copy(wallpaperPreset = 4)) },
                        modifier = Modifier.weight(1f)
                    )
                    ColorPresetChip(
                        title = "Cyber Cyan",
                        isSelected = config.wallpaperPreset == 5,
                        colors = listOf(Color(0xFF38BDF8), Color(0xFF0369A1)),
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
                    val fontFamily = when (style) {
                        ClockFontStyle.EDITORIAL_SERIF -> FontFamily.Serif
                        ClockFontStyle.MONO_GRID -> FontFamily.Monospace
                        ClockFontStyle.PIXEL_SANS -> FontFamily.SansSerif
                        ClockFontStyle.ULTRA_LIGHT -> FontFamily.SansSerif
                    }
                    val fontWeight = when (style) {
                        ClockFontStyle.ULTRA_LIGHT -> FontWeight.ExtraLight
                        ClockFontStyle.EDITORIAL_SERIF -> FontWeight.Normal
                        ClockFontStyle.MONO_GRID -> FontWeight.SemiBold
                        ClockFontStyle.PIXEL_SANS -> FontWeight.Light
                    }
                    UnitOptionChip(
                        title = style.label,
                        isSelected = config.clockFontStyle == style,
                        onClick = { onConfigChanged(config.copy(clockFontStyle = style)) },
                        fontFamily = fontFamily,
                        fontWeight = fontWeight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (hasWidgets) {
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
                        targetTitle = "Pollen Tap Action",
                        currentTarget = config.tapPollenAction,
                        onSelected = { onConfigChanged(config.copy(tapPollenAction = it)) }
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
            }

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
                val isDualEnabled = config.layoutFormat == WidgetLayoutFormat.EXPANDED_HERO && !is1x1Widget
                UnitOptionChip(
                    title = "Dual (°C = °F)",
                    isSelected = config.temperatureUnit == TemperatureUnit.BOTH,
                    onClick = { onConfigChanged(config.copy(temperatureUnit = TemperatureUnit.BOTH)) },
                    modifier = Modifier.weight(1f),
                    enabled = isDualEnabled
                )
            }

            if (config.layoutFormat != WidgetLayoutFormat.EXPANDED_HERO || is1x1Widget) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (is1x1Widget) "Dual unit format is not supported on 1x1 size." else "Dual unit format is only supported on Hero Card layout.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 11.sp
                    ),
                    modifier = Modifier.padding(horizontal = 4.dp)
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

            if (hasWidgets) {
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
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) Color(0xFF38BDF8).copy(alpha = 0.2f)
                else if (!enabled) Color(0xFF1E293B).copy(alpha = 0.5f)
                else Color(0xFF1E293B)
            )
            .border(
                1.dp,
                if (isSelected) Color(0xFF38BDF8)
                else if (!enabled) Color.White.copy(alpha = 0.03f)
                else Color.White.copy(alpha = 0.1f),
                RoundedCornerShape(12.dp)
            )
            .then(
                if (enabled) Modifier.clickable { onClick() } else Modifier
            )
            .padding(vertical = 10.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isSelected) Color(0xFF38BDF8)
                        else if (!enabled) Color.White.copy(alpha = 0.3f)
                        else Color.White.copy(alpha = 0.8f),
                fontWeight = fontWeight ?: (if (isSelected) FontWeight.Bold else FontWeight.Normal),
                fontFamily = fontFamily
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

@Composable
private fun ColorPresetChip(
    title: String,
    isSelected: Boolean,
    colors: List<Color>,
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(
                        if (colors.size > 1) {
                            Brush.sweepGradient(colors)
                        } else {
                            Brush.verticalGradient(listOf(colors.first(), colors.first()))
                        }
                    )
                    .border(0.5.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            )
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
}

