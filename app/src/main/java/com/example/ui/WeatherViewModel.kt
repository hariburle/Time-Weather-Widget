package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.location.Geocoder
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.GeocodingResultDto
import com.example.data.model.TemperatureUnit
import com.example.data.model.WidgetLayoutFormat
import com.example.data.model.TimezoneCity
import com.example.data.model.WeatherInfo
import com.example.data.model.WidgetCustomization
import com.example.data.repository.WeatherRepository
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository(application)

    val savedCities: StateFlow<List<TimezoneCity>> = repository.savedLocations
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _selectedConfigId = MutableStateFlow(1)
    val selectedConfigId: StateFlow<Int> = _selectedConfigId.asStateFlow()

    private val _activeWidgetIds = MutableStateFlow<List<Int>>(emptyList())
    val activeWidgetIds: StateFlow<List<Int>> = _activeWidgetIds.asStateFlow()

    private val _widgetConfig = MutableStateFlow(WidgetCustomization())
    val widgetConfig: StateFlow<WidgetCustomization> = _widgetConfig.asStateFlow()

    val allWidgetConfigs: StateFlow<List<WidgetCustomization>> = repository.allWidgetConfigs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allergyConfig: StateFlow<com.example.data.model.AllergyAlertPreferences> = repository.allergyConfig
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.example.data.model.AllergyAlertPreferences())

    private val _selectedCityIndex = MutableStateFlow(0)
    val selectedCityIndex: StateFlow<Int> = _selectedCityIndex.asStateFlow()

    private val _weatherMap = MutableStateFlow<Map<Long, WeatherInfo>>(emptyMap())
    val weatherMap: StateFlow<Map<Long, WeatherInfo>> = _weatherMap.asStateFlow()

    private val _isLoadingWeather = MutableStateFlow(false)
    val isLoadingWeather: StateFlow<Boolean> = _isLoadingWeather.asStateFlow()

    private val _currentInstant = MutableStateFlow(Instant.now())
    val currentInstant: StateFlow<Instant> = _currentInstant.asStateFlow()

    // 0f to 24f for interactive timezone time travel scrubber (null when viewing real-time)
    private val _timelineHourScrub = MutableStateFlow<Float?>(null)
    val timelineHourScrub: StateFlow<Float?> = _timelineHourScrub.asStateFlow()

    // Wallpaper Sandbox: 0 = Scenic Sunset, 1 = Dark Neon, 2 = OLED Black, 3 = Pure Frost White
    private val _selectedWallpaperPreset = MutableStateFlow(0)
    val selectedWallpaperPreset: StateFlow<Int> = _selectedWallpaperPreset.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<GeocodingResultDto>>(emptyList())
    val searchResults: StateFlow<List<GeocodingResultDto>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDefaultDataIfEmpty()
        }

        // Live Seconds Ticker Coroutine
        viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                _currentInstant.value = Instant.now()
                delay(1000)
            }
        }

        // Reactively fetch weather when saved cities are loaded
        viewModelScope.launch {
            savedCities.collect { cities ->
                if (cities.isNotEmpty()) {
                    fetchAllWeather(cities)
                }
            }
        }

        // Reactively load widget config based on selected config ID
        viewModelScope.launch {
            _selectedConfigId.flatMapLatest { id ->
                repository.getWidgetConfigFlow(id)
            }.collect { config ->
                _widgetConfig.value = config
                _selectedWallpaperPreset.value = config.wallpaperPreset
            }
        }

        refreshActiveWidgetIds()
    }

    fun refreshActiveWidgetIds() {
        val ids = try {
            val appWidgetManager = android.appwidget.AppWidgetManager.getInstance(getApplication())
            val thisWidget = android.content.ComponentName(getApplication(), com.example.widget.PixelWeatherWidgetProvider::class.java)
            appWidgetManager.getAppWidgetIds(thisWidget).toList()
        } catch (_: Exception) {
            emptyList()
        }
        _activeWidgetIds.value = ids

        // Clean up orphan configs in Room DB that no longer exist on launcher
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.pruneOrphanWidgetConfigs(ids)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Keep selected config ID valid
        if (ids.isNotEmpty() && !ids.contains(_selectedConfigId.value)) {
            _selectedConfigId.value = ids.first()
        } else if (ids.isEmpty() && _selectedConfigId.value != 1) {
            _selectedConfigId.value = 1
        }
    }

    fun getActiveWidgetIds(): List<Int> {
        refreshActiveWidgetIds()
        return _activeWidgetIds.value
    }

    fun isWidget1x1(widgetId: Int): Boolean {
        return try {
            val appWidgetManager = android.appwidget.AppWidgetManager.getInstance(getApplication())
            val options = appWidgetManager.getAppWidgetOptions(widgetId)
            val minWidth = options.getInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val minHeight = options.getInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            minWidth > 0 && (minWidth < 130 || (minWidth < 150 && minHeight < 130))
        } catch (_: Exception) {
            false
        }
    }

    fun selectConfigId(id: Int) {
        _selectedConfigId.value = id
    }

    fun selectWidgetConfig(id: Int) {
        _selectedConfigId.value = id
    }

    suspend fun getWidgetCustomizationDirect(id: Int): WidgetCustomization {
        return repository.getWidgetConfigDirect(id)
    }

    fun selectCity(index: Int) {
        if (index in 0 until (savedCities.value.size)) {
            _selectedCityIndex.value = index
        }
    }

    fun toggleTemperatureUnit() {
        val current = widgetConfig.value.temperatureUnit
        val next = when (current) {
            TemperatureUnit.CELSIUS -> TemperatureUnit.FAHRENHEIT
            TemperatureUnit.FAHRENHEIT -> {
                if (widgetConfig.value.layoutFormat == WidgetLayoutFormat.EXPANDED_HERO) {
                    TemperatureUnit.BOTH
                } else {
                    TemperatureUnit.CELSIUS
                }
            }
            TemperatureUnit.BOTH -> TemperatureUnit.CELSIUS
        }
        updateCustomization(widgetConfig.value.copy(temperatureUnit = next))
    }

    fun updateCustomization(config: WidgetCustomization) {
        _widgetConfig.value = config
        _selectedWallpaperPreset.value = config.wallpaperPreset
        viewModelScope.launch {
            repository.saveConfigForId(_selectedConfigId.value, config)
        }
    }

    fun setTimelineHourScrub(hour: Float?) {
        _timelineHourScrub.value = hour
    }

    fun setWallpaperPreset(preset: Int) {
        _selectedWallpaperPreset.value = preset
        updateCustomization(widgetConfig.value.copy(wallpaperPreset = preset))
    }

    fun refreshWeather() {
        fetchAllWeather(savedCities.value, forceRefresh = true)
    }

    private fun fetchAllWeather(cities: List<TimezoneCity>, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLoadingWeather.value = true
            val updatedMap = _weatherMap.value.toMutableMap()
            for (city in cities) {
                val weather = repository.fetchWeatherAndPollen(city, forceRefresh = forceRefresh)
                updatedMap[city.id] = weather
            }
            _weatherMap.value = updatedMap
            _isLoadingWeather.value = false
            try {
                repository.triggerWidgetUpdate(forceRefresh = forceRefresh)
            } catch (_: Exception) {}
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.length < 2) {
            _searchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            _isSearching.value = true
            val results = repository.searchCities(query)
            _searchResults.value = results
            _isSearching.value = false
        }
    }

    fun addCityFromResult(dto: GeocodingResultDto) {
        viewModelScope.launch {
            val newCity = TimezoneCity(
                name = dto.name,
                country = dto.country ?: "",
                latitude = dto.latitude,
                longitude = dto.longitude,
                timezoneId = dto.timezone ?: TimeZone.getDefault().id,
                isCurrentLocation = false,
                orderIndex = savedCities.value.size
            )
            repository.addLocation(newCity)
            _searchQuery.value = ""
            _searchResults.value = emptyList()
        }
    }

    fun removeCity(cityId: Long) {
        viewModelScope.launch {
            repository.deleteLocation(cityId)
            if (_selectedCityIndex.value >= savedCities.value.size - 1 && _selectedCityIndex.value > 0) {
                _selectedCityIndex.value = _selectedCityIndex.value - 1
            }
        }
    }

    fun pinHomeLocation(cityId: Long) {
        viewModelScope.launch {
            repository.pinHomeLocation(cityId)
        }
    }

    fun updateAllergyPreferences(prefs: com.example.data.model.AllergyAlertPreferences) {
        viewModelScope.launch {
            repository.saveAllergyPreferences(prefs)
        }
    }

    fun markMedicationTakenToday() {
        viewModelScope.launch {
            repository.markMedicationTakenToday()
        }
    }

    fun testPollenNotification() {
        viewModelScope.launch {
            val currentCity = savedCities.value.getOrNull(_selectedCityIndex.value)
            repository.triggerTestPollenNotification(currentCity)
        }
    }

    fun testMedicationNotification() {
        viewModelScope.launch {
            val currentCity = savedCities.value.getOrNull(_selectedCityIndex.value)
            repository.triggerTestMedicationNotification(currentCity)
        }
    }

    fun testAllergyNotification() {
        viewModelScope.launch {
            val currentCity = savedCities.value.getOrNull(_selectedCityIndex.value)
            repository.triggerTestAllergyNotification(currentCity)
        }
    }

    fun moveCity(fromIndex: Int, toIndex: Int) {
        val currentList = savedCities.value.toMutableList()
        if (fromIndex in currentList.indices && toIndex in currentList.indices) {
            val selectedCityId = savedCities.value.getOrNull(_selectedCityIndex.value)?.id
            val city = currentList.removeAt(fromIndex)
            currentList.add(toIndex, city)
            
            if (selectedCityId != null) {
                val newSelectedIndex = currentList.indexOfFirst { it.id == selectedCityId }
                if (newSelectedIndex != -1) {
                    _selectedCityIndex.value = newSelectedIndex
                }
            }
            
            viewModelScope.launch {
                repository.updateLocationsOrder(currentList)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun detectCurrentLocation() {
        val context = getApplication<Application>().applicationContext
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

        viewModelScope.launch {
            _isLoadingWeather.value = true
            try {
                val cancellationToken = CancellationTokenSource()
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    cancellationToken.token
                ).addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        viewModelScope.launch(Dispatchers.IO) {
                            try {
                                val geocoder = Geocoder(context, Locale.getDefault())
                                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                                val cityName = addresses?.firstOrNull()?.locality
                                    ?: addresses?.firstOrNull()?.subAdminArea
                                    ?: "Current Location"
                                val countryName = addresses?.firstOrNull()?.countryName ?: ""
                                val tzId = TimeZone.getDefault().id

                                repository.updateCurrentLocation(
                                    name = cityName,
                                    country = countryName,
                                    lat = location.latitude,
                                    lon = location.longitude,
                                    tzId = tzId
                                )
                                withContext(Dispatchers.Main) {
                                    _selectedCityIndex.value = 0
                                }
                            } catch (_: Exception) {
                                // Fallback
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Ignore permission or service error
            } finally {
                _isLoadingWeather.value = false
            }
        }
    }
}
