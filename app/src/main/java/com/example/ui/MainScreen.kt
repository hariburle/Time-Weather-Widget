package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.PollenInfo
import com.example.data.model.WeatherInfo
import com.example.ui.components.CitySearchDialog
import com.example.ui.components.DailyForecastSection
import com.example.ui.components.HourlyForecastSection
import com.example.ui.components.MinimalistWidgetCard
import com.example.ui.components.PollenRadarCard
import com.example.ui.components.TimezoneScrubber
import com.example.ui.components.WidgetCustomizerSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: WeatherViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val savedCities by viewModel.savedCities.collectAsStateWithLifecycle()
    val selectedCityIndex by viewModel.selectedCityIndex.collectAsStateWithLifecycle()
    val weatherMap by viewModel.weatherMap.collectAsStateWithLifecycle()
    val widgetConfig by viewModel.widgetConfig.collectAsStateWithLifecycle()
    val currentInstant by viewModel.currentInstant.collectAsStateWithLifecycle()
    val isLoadingWeather by viewModel.isLoadingWeather.collectAsStateWithLifecycle()
    val scrubbedHour by viewModel.timelineHourScrub.collectAsStateWithLifecycle()
    val wallpaperPreset by viewModel.selectedWallpaperPreset.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()

    var showSearchDialog by remember { mutableStateOf(false) }
    var showCustomizerSheet by remember { mutableStateOf(false) }
    var selectedSectionTab by remember { mutableIntStateOf(0) } // 0 = Pollen & Weather, 1 = Timezone Travel

    // Location Permission Launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.detectCurrentLocation()
        }
    }

    val requestLocationPermission = {
        val fineLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarseLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fineLocation == PackageManager.PERMISSION_GRANTED || coarseLocation == PackageManager.PERMISSION_GRANTED) {
            viewModel.detectCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    val activeCity = savedCities.getOrNull(selectedCityIndex) ?: savedCities.firstOrNull()
    val activeWeather = if (activeCity != null) weatherMap[activeCity.id] ?: WeatherInfo() else WeatherInfo()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFF0B0F17),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF34D399))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pixel Widget & Glance",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                    }
                },
                actions = {
                    if (isLoadingWeather) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(20.dp)
                                .padding(end = 6.dp),
                            color = Color(0xFF38BDF8),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = { viewModel.refreshWeather() }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh weather",
                                tint = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    IconButton(
                        onClick = { showSearchDialog = true },
                        modifier = Modifier.testTag("manage_timezones_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Public,
                            contentDescription = "Manage timezones",
                            tint = Color(0xFF38BDF8)
                        )
                    }

                    IconButton(
                        onClick = { showCustomizerSheet = true },
                        modifier = Modifier.testTag("customize_widget_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Customize widget",
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0B0F17)
                ),
                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCustomizerSheet = true },
                containerColor = Color(0xFF38BDF8),
                contentColor = Color(0xFF0F172A),
                shape = CircleShape,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("fab_customize")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Customize",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Hero Live Widget Preview with Wallpaper Sandbox
            item {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE WIDGET PREVIEW (SWIPE TO CHANGE TIMEZONE)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        )

                        Text(
                            text = "Tap temp for °C/°F",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Sandbox Preview Container
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(32.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(32.dp))
                    ) {
                        // Wallpaper Background
                        when (wallpaperPreset) {
                            0 -> {
                                Image(
                                    painter = painterResource(id = R.drawable.img_wallpaper_scenic),
                                    contentDescription = "Scenic Sunset Wallpaper",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            1 -> {
                                Image(
                                    painter = painterResource(id = R.drawable.img_wallpaper_dark),
                                    contentDescription = "Dark Neon Wallpaper",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            2 -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFF000000))
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))
                                            )
                                        )
                                )
                            }
                        }

                        // The Live Minimalist / Glassmorphic Widget Card
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            MinimalistWidgetCard(
                                cities = savedCities,
                                selectedCityIndex = selectedCityIndex,
                                onCitySelected = { viewModel.selectCity(it) },
                                weatherMap = weatherMap,
                                widgetConfig = widgetConfig,
                                currentInstant = currentInstant,
                                onToggleUnit = { viewModel.toggleTemperatureUnit() },
                                onOpenDetails = { selectedSectionTab = 0 },
                                onRefresh = { viewModel.refreshWeather() },
                                isRefreshing = isLoadingWeather
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Wallpaper Switcher Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Wallpaper:",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.6f))
                        )
                        WallpaperChip(
                            label = "Sunset",
                            isSelected = wallpaperPreset == 0,
                            onClick = { viewModel.setWallpaperPreset(0) }
                        )
                        WallpaperChip(
                            label = "Neon Dark",
                            isSelected = wallpaperPreset == 1,
                            onClick = { viewModel.setWallpaperPreset(1) }
                        )
                        WallpaperChip(
                            label = "OLED Black",
                            isSelected = wallpaperPreset == 2,
                            onClick = { viewModel.setWallpaperPreset(2) }
                        )
                        WallpaperChip(
                            label = "Frost Light",
                            isSelected = wallpaperPreset == 3,
                            onClick = { viewModel.setWallpaperPreset(3) }
                        )
                    }
                }
            }

            // 2. Navigation Tab Pill Row (Pollen & Forecast vs Timezone Scrubber)
            item {
                TabRow(
                    selectedTabIndex = selectedSectionTab,
                    containerColor = Color(0xFF131B26),
                    contentColor = Color(0xFF38BDF8),
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedSectionTab]),
                            color = Color(0xFF38BDF8),
                            height = 3.dp
                        )
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Tab(
                        selected = selectedSectionTab == 0,
                        onClick = { selectedSectionTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Spa, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pollen & Forecast", fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                    Tab(
                        selected = selectedSectionTab == 1,
                        onClick = { selectedSectionTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Timezone Scrubber", fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                }
            }

            // 3. Tab Content
            if (selectedSectionTab == 0) {
                // Pollen Radar
                item {
                    PollenRadarCard(
                        pollen = activeWeather.pollen,
                        cityName = activeCity?.name ?: "Current Location"
                    )
                }

                // Hourly Forecast
                item {
                    HourlyForecastSection(
                        hourlyForecasts = activeWeather.hourlyForecasts,
                        unit = widgetConfig.temperatureUnit
                    )
                }

                // 7-Day Forecast Outlook
                item {
                    DailyForecastSection(
                        dailyForecasts = activeWeather.dailyForecasts,
                        unit = widgetConfig.temperatureUnit
                    )
                }
            } else {
                // Interactive Global Timezone Travel Scrubber
                item {
                    TimezoneScrubber(
                        cities = savedCities,
                        currentInstant = currentInstant,
                        scrubbedHour = scrubbedHour,
                        clockFormat = widgetConfig.clockFormat,
                        onScrubHourChanged = { viewModel.setTimelineHourScrub(it) }
                    )
                }
            }

            // Bottom Spacing for FAB
            item {
                Spacer(modifier = Modifier.height(60.dp))
            }
        }
    }

    // City Search & Management Dialog
    if (showSearchDialog) {
        CitySearchDialog(
            searchQuery = searchQuery,
            onQueryChanged = { viewModel.onSearchQueryChanged(it) },
            searchResults = searchResults,
            isSearching = isSearching,
            savedCities = savedCities,
            onCitySelected = { viewModel.addCityFromResult(it) },
            onDeleteCity = { viewModel.removeCity(it) },
            onUseCurrentLocation = { requestLocationPermission() },
            onDismiss = { showSearchDialog = false }
        )
    }

    // Widget Customizer Bottom Sheet
    if (showCustomizerSheet) {
        WidgetCustomizerSheet(
            config = widgetConfig,
            onConfigChanged = { viewModel.updateCustomization(it) },
            onDismiss = { showCustomizerSheet = false }
        )
    }
}

@Composable
private fun WallpaperChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) Color(0xFF38BDF8) else Color(0xFF1E293B))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isSelected) Color(0xFF0F172A) else Color.White.copy(alpha = 0.8f),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        )
    }
}
