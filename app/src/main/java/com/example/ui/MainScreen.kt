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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
    initialSection: String? = null,
    initialWidgetId: Int? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val savedCities by viewModel.savedCities.collectAsStateWithLifecycle()
    val selectedCityIndex by viewModel.selectedCityIndex.collectAsStateWithLifecycle()
    val weatherMap by viewModel.weatherMap.collectAsStateWithLifecycle()
    val widgetConfig by viewModel.widgetConfig.collectAsStateWithLifecycle()
    val selectedConfigId by viewModel.selectedConfigId.collectAsStateWithLifecycle()
    val allWidgetConfigs by viewModel.allWidgetConfigs.collectAsStateWithLifecycle()
    val currentInstant by viewModel.currentInstant.collectAsStateWithLifecycle()
    val isLoadingWeather by viewModel.isLoadingWeather.collectAsStateWithLifecycle()
    val scrubbedHour by viewModel.timelineHourScrub.collectAsStateWithLifecycle()
    val wallpaperPreset by viewModel.selectedWallpaperPreset.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()

    var showSearchDialog by remember { mutableStateOf(false) }
    var showCustomizerSheet by remember { mutableStateOf(false) }
    var showAllergySettings by remember { mutableStateOf(false) }
    var selectedSectionTab by remember { mutableIntStateOf(0) } // 0 = Pollen & Weather, 1 = Timezone Travel

    // Android System Back Navigation Handlers (Hardware key / gesture)
    // Ensures pressing Back closes bottom sheets/dialogs without having to reach for the UI close buttons
    androidx.activity.compose.BackHandler(enabled = showCustomizerSheet) {
        showCustomizerSheet = false
    }
    androidx.activity.compose.BackHandler(enabled = showAllergySettings) {
        showAllergySettings = false
    }
    androidx.activity.compose.BackHandler(enabled = showSearchDialog) {
        showSearchDialog = false
    }

    val allergyPreferences by viewModel.allergyConfig.collectAsStateWithLifecycle()
    val allergySheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val activeWidgetIds by viewModel.activeWidgetIds.collectAsStateWithLifecycle()
    val activeWidgetIndex = activeWidgetIds.indexOf(selectedConfigId)

    val widgetSelectedCity = if (widgetConfig.assignedCityId == 0L) {
        savedCities.firstOrNull { it.isCurrentLocation } ?: savedCities.getOrNull(selectedCityIndex) ?: savedCities.firstOrNull()
    } else {
        savedCities.firstOrNull { it.id == widgetConfig.assignedCityId } ?: savedCities.firstOrNull()
    }
    val widgetCityName = widgetSelectedCity?.name ?: "Primary Location"

    val widgetDisplayLabel = when {
        widgetConfig.widgetNickname.isNotBlank() -> widgetConfig.widgetNickname
        activeWidgetIndex != -1 -> "Widget ${activeWidgetIndex + 1}: $widgetCityName"
        else -> "$widgetCityName (${widgetConfig.layoutFormat.label})"
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refreshActiveWidgetIds()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val pagerState = rememberPagerState(
        initialPage = if (selectedCityIndex in savedCities.indices) selectedCityIndex else 0,
        pageCount = { savedCities.size }
    )

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val handlePollenTap: () -> Unit = {
        selectedSectionTab = 0
        coroutineScope.launch {
            try {
                // Scroll to PollenRadarCard
                listState.animateScrollToItem(3)
            } catch (_: Exception) {}
        }
        android.widget.Toast.makeText(context, "Pollen details loaded: Alder, birch, grass & weed levels active.", android.widget.Toast.LENGTH_LONG).show()
    }

    androidx.compose.runtime.LaunchedEffect(initialSection, initialWidgetId, activeWidgetIds) {
        if (initialWidgetId != null && initialWidgetId > 0) {
            viewModel.selectWidgetConfig(initialWidgetId)
            if (initialSection == "customizer") {
                showCustomizerSheet = true
            } else if (initialSection == "pollen") {
                showCustomizerSheet = false
                handlePollenTap()
            } else {
                showCustomizerSheet = false
                selectedSectionTab = 0
            }
        } else {
            if ((selectedConfigId == 1 || !activeWidgetIds.contains(selectedConfigId)) && activeWidgetIds.isNotEmpty()) {
                viewModel.selectConfigId(activeWidgetIds.first())
            }
            if (initialSection == "customizer") {
                showCustomizerSheet = true
            } else if (initialSection == "pollen") {
                showCustomizerSheet = false
                handlePollenTap()
            } else {
                showCustomizerSheet = false
                selectedSectionTab = 0
            }
        }
    }

    val handleTapTarget: (com.example.data.model.TapTarget) -> Unit = { target ->
        android.widget.Toast.makeText(context, "Widget Tap Action: ${target.label} triggered!", android.widget.Toast.LENGTH_LONG).show()
        when (target) {
            com.example.data.model.TapTarget.OPEN_APP -> {
                selectedSectionTab = 0
            }
            com.example.data.model.TapTarget.REFRESH_DATA -> {
                viewModel.refreshWeather()
            }
            com.example.data.model.TapTarget.SYSTEM_CLOCK -> {
                try {
                    val intent = android.content.Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).apply {
                        flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    selectedSectionTab = 0
                }
            }
            com.example.data.model.TapTarget.SYSTEM_CALENDAR -> {
                try {
                    val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                        addCategory(android.content.Intent.CATEGORY_APP_CALENDAR)
                        flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    selectedSectionTab = 0
                }
            }
            com.example.data.model.TapTarget.TOGGLE_UNIT -> {
                viewModel.toggleTemperatureUnit()
            }
        }
    }

    // Sync VM selection to Pager page change
    LaunchedEffect(selectedCityIndex) {
        if (selectedCityIndex in savedCities.indices && pagerState.currentPage != selectedCityIndex) {
            pagerState.animateScrollToPage(selectedCityIndex)
        }
    }

    // Sync Pager page change to VM selection
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage in savedCities.indices && selectedCityIndex != pagerState.currentPage) {
            viewModel.selectCity(pagerState.currentPage)
        }
    }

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
                            text = "Skyline: Weather & Clock",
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
                        onClick = { showAllergySettings = true },
                        modifier = Modifier.testTag("top_allergy_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Spa,
                            contentDescription = "Seasonal Allergy & Pollen Alerts",
                            tint = Color(0xFF34D399)
                        )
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
                        onClick = {
                            viewModel.refreshActiveWidgetIds()
                            showCustomizerSheet = true
                        },
                        modifier = Modifier.testTag("customize_widget_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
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
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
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
                            text = "Live Preview — $widgetDisplayLabel",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        )

                        Text(
                            text = "Tap temp to switch °C/°F",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Sandbox Preview Container
                    val previewHeight = when (widgetConfig.layoutFormat) {
                        com.example.data.model.WidgetLayoutFormat.INLINE_STRIP -> 125.dp
                        else -> 240.dp
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(previewHeight)
                            .clip(RoundedCornerShape(32.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(32.dp))
                    ) {
                        // Wallpaper Background (Hardware-accelerated shader gradients)
                        when (wallpaperPreset) {
                            0 -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color(0xFFF59E0B),
                                                    Color(0xFFE11D48),
                                                    Color(0xFF4C1D95)
                                                )
                                            )
                                        )
                                )
                            }
                            1 -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color(0xFF3B82F6),
                                                    Color(0xFF6366F1),
                                                    Color(0xFF0F172A)
                                                )
                                            )
                                        )
                                )
                            }
                            2 -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFF000000))
                                )
                            }
                            3 -> {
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
                            4 -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF064E3B), Color(0xFF022C22))
                                            )
                                        )
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF0F172A), Color(0xFF082F49))
                                            )
                                        )
                                )
                            }
                        }

                        // The Live Minimalist / Glassmorphic Widget Card - Swipeable
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("widget_preview_pager"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            pageSpacing = 12.dp,
                            verticalAlignment = Alignment.CenterVertically
                        ) { page ->
                            MinimalistWidgetCard(
                                cities = savedCities,
                                selectedCityIndex = page,
                                onCitySelected = { viewModel.selectCity(it) },
                                weatherMap = weatherMap,
                                widgetConfig = widgetConfig,
                                currentInstant = currentInstant,
                                onToggleUnit = { viewModel.toggleTemperatureUnit() },
                                onOpenDetails = { handleTapTarget(widgetConfig.tapWeatherAction) },
                                onTapClock = { handleTapTarget(widgetConfig.tapClockAction) },
                                onTapDate = { handleTapTarget(widgetConfig.tapClockAction) },
                                onRefresh = { viewModel.refreshWeather() },
                                isRefreshing = isLoadingWeather,
                                onTapPollen = {
                                    if (widgetConfig.tapPollenAction == com.example.data.model.TapTarget.OPEN_APP) {
                                        handlePollenTap()
                                    } else {
                                        handleTapTarget(widgetConfig.tapPollenAction)
                                    }
                                },
                                onOpenSettings = { showCustomizerSheet = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }


                }
            }

            // 1b. Home Weather Banner (when away from home)
            val homeCity = savedCities.firstOrNull { it.isHomeLocation }
            val showHomeBanner = homeCity != null && activeCity != null && homeCity.id != activeCity.id
            if (showHomeBanner && homeCity != null) {
                val homeWeather = weatherMap[homeCity.id] ?: WeatherInfo()
                val tempStr = when (widgetConfig.temperatureUnit) {
                    com.example.data.model.TemperatureUnit.CELSIUS -> "${homeWeather.temperatureCelsius.toInt()}°C"
                    com.example.data.model.TemperatureUnit.FAHRENHEIT -> "${homeWeather.temperatureFahrenheit.toInt()}°F"
                    com.example.data.model.TemperatureUnit.BOTH -> "${homeWeather.temperatureCelsius.toInt()}°C / ${homeWeather.temperatureFahrenheit.toInt()}°F"
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF1E293B).copy(alpha = 0.6f))
                            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                            .clickable {
                                val index = savedCities.indexOfFirst { it.id == homeCity.id }
                                if (index != -1) {
                                    viewModel.selectCity(index)
                                }
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFBBF24).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Home,
                                    contentDescription = "Home",
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Home Location Weather",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF38BDF8),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = homeCity.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = homeWeather.weatherDescription,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = tempStr,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                            Text(
                                text = "Tap to view",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFF34D399)
                                )
                            )
                        }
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
                    com.example.ui.components.PollenRadarCard(
                        pollen = activeWeather.pollen,
                        cityName = activeCity?.name ?: "Current Location",
                        allergyPreferences = allergyPreferences,
                        onOpenAllergySettings = { showAllergySettings = true },
                        onMarkMedicationTaken = { viewModel.markMedicationTakenToday() }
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
                        weatherMap = weatherMap,
                        temperatureUnit = widgetConfig.temperatureUnit,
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
            onPinHome = { viewModel.pinHomeLocation(it) },
            onMoveCity = { from, to -> viewModel.moveCity(from, to) },
            onUseCurrentLocation = { requestLocationPermission() },
            onDismiss = { showSearchDialog = false }
        )
    }

    // Widget Customizer Bottom Sheet
    if (showCustomizerSheet) {
        // Auto-select the first active widget ID if we opened manually (initialWidgetId is null/invalid)
        // AND the selected config ID is still the default/placeholder (1) or not active
        androidx.compose.runtime.LaunchedEffect(showCustomizerSheet, activeWidgetIds) {
            if ((initialWidgetId == null || initialWidgetId <= 0) &&
                (selectedConfigId == 1 || !activeWidgetIds.contains(selectedConfigId)) &&
                activeWidgetIds.isNotEmpty()
            ) {
                viewModel.selectConfigId(activeWidgetIds.first())
            }
        }

        WidgetCustomizerSheet(
            config = widgetConfig,
            onConfigChanged = { viewModel.updateCustomization(it) },
            activeWidgetIds = activeWidgetIds,
            selectedConfigId = selectedConfigId,
            onSelectedConfigIdChanged = { viewModel.selectConfigId(it) },
            savedCities = savedCities,
            allWidgetConfigs = allWidgetConfigs,
            is1x1Widget = viewModel.isWidget1x1(selectedConfigId),
            onDismiss = { showCustomizerSheet = false }
        )
    }

    // Allergy Alert & Antihistamine Settings Bottom Sheet
    if (showAllergySettings) {
        com.example.ui.components.AllergySettingsDialog(
            preferences = allergyPreferences,
            onSavePreferences = { viewModel.updateAllergyPreferences(it) },
            onSendTestPollenNotification = { viewModel.testPollenNotification() },
            onSendTestMedicationNotification = { viewModel.testMedicationNotification() },
            onSendTestNotification = { viewModel.testAllergyNotification() },
            onDismiss = { showAllergySettings = false },
            sheetState = allergySheetState
        )
    }
}

@Composable
private fun WallpaperCard(
    label: String,
    brush: Brush,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) Color(0xFF38BDF8).copy(alpha = 0.2f) else Color(0xFF1E293B))
            .border(
                1.dp,
                if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.12f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(brush)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.8f),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                ),
                maxLines = 1
            )
        }
    }
}
