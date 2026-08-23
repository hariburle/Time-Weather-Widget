package com.example.data.repository

import android.content.Context
import com.example.data.api.ApiClient
import com.example.data.local.AppDatabase
import com.example.data.local.AllergyAlertEntity
import com.example.data.local.SavedLocationEntity
import com.example.data.local.WidgetConfigEntity
import com.example.data.model.DailyForecast
import com.example.data.model.GeocodingResultDto
import com.example.data.model.HourlyForecast
import com.example.data.model.PollenInfo
import com.example.data.model.PollenRiskLevel
import com.example.data.model.TimezoneCity
import com.example.data.model.WeatherInfo
import com.example.data.model.WidgetCustomization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class WeatherRepository(private val context: Context) {
    private val database = AppDatabase.getDatabase(context)
    private val locationDao = database.locationDao()
    private val configDao = database.configDao()
    private val allergyDao = database.allergyDao()
    private val weatherApi = ApiClient.weatherService
    private val airQualityApi = ApiClient.airQualityService
    private val geocodingApi = ApiClient.geocodingService

    // In-memory cache for fast instant rendering and battery optimization
    private val weatherCache = mutableMapOf<String, WeatherInfo>()
    private val cacheTimestamps = mutableMapOf<String, Long>()
    private val CACHE_TTL_MILLIS = 15 * 60 * 1000L // 15 minutes TTL to save battery & network

    val savedLocations: Flow<List<TimezoneCity>> = locationDao.getAllLocations().map { list ->
        list.map { it.toDomain() }
    }

    val widgetConfig: Flow<WidgetCustomization> = configDao.getWidgetConfig(1).map { entity ->
        entity?.toDomain() ?: WidgetCustomization()
    }

    val allergyConfig: Flow<com.example.data.model.AllergyAlertPreferences> = allergyDao.getAllergyConfigFlow().map { entity ->
        val today = java.time.LocalDate.now().toString()
        entity?.toDomain(today) ?: com.example.data.model.AllergyAlertPreferences()
    }

    val allWidgetConfigs: Flow<List<WidgetCustomization>> = configDao.getAllConfigsFlow().map { list ->
        list.map { it.toDomain() }
    }

    fun getWidgetConfigFlow(configId: Int): Flow<WidgetCustomization> {
        return configDao.getWidgetConfig(configId).map { entity ->
            entity?.toDomain() ?: configDao.getWidgetConfigDirect(1)?.toDomain() ?: WidgetCustomization()
        }
    }

    suspend fun getWidgetConfigDirect(configId: Int): WidgetCustomization {
        return configDao.getWidgetConfigDirect(configId)?.toDomain() ?: WidgetCustomization()
    }

    suspend fun initializeDefaultDataIfEmpty() = withContext(Dispatchers.IO) {
        val count = locationDao.getLocationCount()
        if (count == 0) {
            val defaultCities = listOf(
                SavedLocationEntity(
                    name = "San Francisco",
                    country = "United States",
                    latitude = 37.7749,
                    longitude = -122.4194,
                    timezoneId = "America/Los_Angeles",
                    isCurrentLocation = true,
                    orderIndex = 0
                ),
                SavedLocationEntity(
                    name = "Dallas",
                    country = "United States",
                    latitude = 32.7767,
                    longitude = -96.7970,
                    timezoneId = "America/Chicago",
                    isCurrentLocation = false,
                    isHomeLocation = true,
                    orderIndex = 1
                ),
                SavedLocationEntity(
                    name = "London",
                    country = "United Kingdom",
                    latitude = 51.5074,
                    longitude = -0.1278,
                    timezoneId = "Europe/London",
                    isCurrentLocation = false,
                    orderIndex = 2
                ),
                SavedLocationEntity(
                    name = "Tokyo",
                    country = "Japan",
                    latitude = 35.6762,
                    longitude = 139.6503,
                    timezoneId = "Asia/Tokyo",
                    isCurrentLocation = false,
                    orderIndex = 3
                )
            )
            locationDao.insertLocations(defaultCities)
            configDao.saveWidgetConfig(WidgetConfigEntity.fromDomain(WidgetCustomization()))
            allergyDao.saveAllergyConfig(AllergyAlertEntity())
            com.example.worker.PollenAlertWorker.scheduleDailyCheck(context, 7, 30)
        }
    }

    suspend fun saveAllergyPreferences(prefs: com.example.data.model.AllergyAlertPreferences) = withContext(Dispatchers.IO) {
        val today = java.time.LocalDate.now().toString()
        allergyDao.saveAllergyConfig(AllergyAlertEntity.fromDomain(prefs, today))
        if (prefs.enabled) {
            com.example.worker.PollenAlertWorker.scheduleDailyCheck(context, prefs.alertHour, prefs.alertMinute)
        } else {
            com.example.worker.PollenAlertWorker.cancel(context)
        }
    }

    suspend fun markMedicationTakenToday() = withContext(Dispatchers.IO) {
        val today = java.time.LocalDate.now().toString()
        allergyDao.updateMedicationTakenDate(today)
    }

    suspend fun triggerTestAllergyNotification(targetCity: TimezoneCity? = null) = withContext(Dispatchers.IO) {
        val all = locationDao.getAllLocationsList()
        val city = targetCity ?: all.firstOrNull { it.isHomeLocation }?.toDomain()
            ?: all.firstOrNull { it.name.contains("Dallas", ignoreCase = true) }?.toDomain()
            ?: all.firstOrNull()?.toDomain()

        if (city != null) {
            val weather = fetchWeatherAndPollen(city, forceRefresh = true)
            val allergyConfigEntity = allergyDao.getAllergyConfigDirect()
            val medicationNote = allergyConfigEntity?.customMedicationNote ?: "Antihistamine (Zyrtec / Claritin / Allegra)"
            com.example.util.PollenNotificationManager.showPollenAlertNotification(
                context = context,
                city = city,
                pollen = weather.pollen,
                customMedication = medicationNote,
                isTest = true
            )
        }
    }

    private fun triggerWidgetUpdate() {
        try {
            val appWidgetManager = android.appwidget.AppWidgetManager.getInstance(context)
            val thisWidget = android.content.ComponentName(context, com.example.widget.PixelWeatherWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (id in allWidgetIds) {
                com.example.widget.PixelWeatherWidgetProvider.updateAppWidget(context, appWidgetManager, id)
            }
        } catch (e: Exception) {
            try {
                val intent = android.content.Intent(context, com.example.widget.PixelWeatherWidgetProvider::class.java).apply {
                    action = com.example.widget.PixelWeatherWidgetProvider.ACTION_UPDATE_WIDGET
                }
                context.sendBroadcast(intent)
            } catch (_: Exception) {}
        }
    }

    suspend fun saveConfig(customization: WidgetCustomization) = saveConfigForId(1, customization)

    suspend fun saveConfigForId(configId: Int, customization: WidgetCustomization) = withContext(Dispatchers.IO) {
        configDao.saveWidgetConfig(WidgetConfigEntity.fromDomain(customization, configId = configId))
        triggerWidgetUpdate()
    }

    suspend fun deleteWidgetConfig(configId: Int) = withContext(Dispatchers.IO) {
        configDao.deleteConfig(configId)
    }

    suspend fun pruneOrphanWidgetConfigs(activeIds: List<Int>) = withContext(Dispatchers.IO) {
        if (activeIds.isEmpty()) {
            configDao.deleteAllConfigsExceptDefault()
        } else {
            configDao.pruneOrphanConfigs(activeIds)
        }
    }

    suspend fun addLocation(city: TimezoneCity) = withContext(Dispatchers.IO) {
        val entity = SavedLocationEntity.fromDomain(city)
        locationDao.insertLocation(entity)
        triggerWidgetUpdate()
    }

    suspend fun pinHomeLocation(cityId: Long) = withContext(Dispatchers.IO) {
        val all = locationDao.getAllLocationsList()
        val updated = all.map {
            it.copy(isHomeLocation = (it.id == cityId))
        }
        locationDao.insertLocations(updated)
        triggerWidgetUpdate()
    }

    suspend fun deleteLocation(id: Long) = withContext(Dispatchers.IO) {
        locationDao.deleteLocationById(id)
        triggerWidgetUpdate()
    }

    suspend fun updateLocationsOrder(orderedCities: List<TimezoneCity>) = withContext(Dispatchers.IO) {
        val entities = orderedCities.mapIndexed { index, city ->
            SavedLocationEntity.fromDomain(city.copy(orderIndex = index))
        }
        locationDao.insertLocations(entities)
        triggerWidgetUpdate()
    }

    suspend fun updateCurrentLocation(name: String, country: String, lat: Double, lon: Double, tzId: String) = withContext(Dispatchers.IO) {
        locationDao.deleteCurrentLocation()
        val current = SavedLocationEntity(
            name = name,
            country = country,
            latitude = lat,
            longitude = lon,
            timezoneId = tzId,
            isCurrentLocation = true,
            orderIndex = -1 // Always pin at front
        )
        locationDao.insertLocation(current)
        triggerWidgetUpdate()
    }

    suspend fun searchCities(query: String): List<GeocodingResultDto> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val response = geocodingApi.searchCity(query.trim())
            response.results ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchWeatherAndPollen(city: TimezoneCity, forceRefresh: Boolean = false): WeatherInfo = withContext(Dispatchers.IO) {
        val cacheKey = "${city.latitude},${city.longitude}"
        val now = System.currentTimeMillis()
        val lastFetch = cacheTimestamps[cacheKey] ?: 0L

        // Return valid cached data if within TTL and not forcing refresh (saves cellular radio battery)
        if (!forceRefresh && (now - lastFetch < CACHE_TTL_MILLIS) && weatherCache.containsKey(cacheKey)) {
            return@withContext weatherCache[cacheKey]!!
        }

        try {
            val weatherResponse = weatherApi.getWeatherForecast(
                latitude = city.latitude,
                longitude = city.longitude,
                timezone = city.timezoneId
            )
            val airQualityResponse = try {
                airQualityApi.getAirQualityAndPollen(
                    latitude = city.latitude,
                    longitude = city.longitude,
                    timezone = city.timezoneId
                )
            } catch (_: Exception) {
                null
            }

            val current = weatherResponse.current
            val tempC = current?.temperature_2m ?: 20f
            val tempF = cToF(tempC)
            val feelsLikeC = current?.apparent_temperature ?: tempC
            val feelsLikeF = cToF(feelsLikeC)
            val weatherCode = current?.weather_code ?: 0
            val isDay = (current?.is_day ?: 1) == 1
            val humidity = current?.relative_humidity_2m ?: 50
            val windSpeed = current?.wind_speed_10m ?: 8f
            val uvIndex = current?.uv_index ?: 3f

            val daily = weatherResponse.daily
            val tempMaxC = daily?.temperature_2m_max?.firstOrNull() ?: (tempC + 4f)
            val tempMinC = daily?.temperature_2m_min?.firstOrNull() ?: (tempC - 4f)
            val sunrise = daily?.sunrise?.firstOrNull()?.substringAfter("T") ?: "06:00"
            val sunset = daily?.sunset?.firstOrNull()?.substringAfter("T") ?: "20:00"

            // Parse hourly forecasts (next 12 hours)
            val hourlyList = mutableListOf<HourlyForecast>()
            weatherResponse.hourly?.let { h ->
                val times = h.time ?: emptyList()
                val temps = h.temperature_2m ?: emptyList()
                val codes = h.weather_code ?: emptyList()
                val probs = h.precipitation_probability ?: emptyList()

                val nowHour = try {
                    LocalDateTime.now().hour
                } catch (_: Exception) { 0 }

                for (i in 0 until minOf(12, times.size)) {
                    val rawTime = times.getOrNull(i + nowHour) ?: times.getOrNull(i) ?: ""
                    val formattedTime = if (rawTime.contains("T")) {
                        rawTime.substringAfter("T").take(5)
                    } else {
                        "$i:00"
                    }
                    val tC = temps.getOrNull(i + nowHour) ?: temps.getOrNull(i) ?: tempC
                    val cCode = codes.getOrNull(i + nowHour) ?: codes.getOrNull(i) ?: weatherCode
                    val prob = probs.getOrNull(i + nowHour) ?: probs.getOrNull(i) ?: 0
                    hourlyList.add(
                        HourlyForecast(
                            time = formattedTime,
                            tempCelsius = tC,
                            tempFahrenheit = cToF(tC),
                            weatherCode = cCode,
                            precipitationProb = prob
                        )
                    )
                }
            }

            // Parse daily forecasts
            val dailyList = mutableListOf<DailyForecast>()
            daily?.let { d ->
                val times = d.time ?: emptyList()
                val codes = d.weather_code ?: emptyList()
                val maxs = d.temperature_2m_max ?: emptyList()
                val mins = d.temperature_2m_min ?: emptyList()

                for (i in 0 until minOf(7, times.size)) {
                    val dateStr = times.getOrNull(i) ?: ""
                    val dayLabel = try {
                        if (i == 0) "Today"
                        else {
                            val parsedDate = LocalDate.parse(dateStr)
                            parsedDate.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
                        }
                    } catch (_: Exception) {
                        "Day ${i + 1}"
                    }
                    val code = codes.getOrNull(i) ?: 0
                    val maxC = maxs.getOrNull(i) ?: tempMaxC
                    val minC = mins.getOrNull(i) ?: tempMinC
                    dailyList.add(
                        DailyForecast(
                            dayName = dayLabel,
                            weatherCode = code,
                            weatherDescription = getWeatherDescription(code),
                            maxTempC = maxC,
                            minTempC = minC,
                            maxTempF = cToF(maxC),
                            minTempF = cToF(minC)
                        )
                    )
                }
            }

            // Parse pollen & air quality
            val aqCurrent = airQualityResponse?.current
            val treePollen = ((aqCurrent?.alder_pollen ?: 0f) + (aqCurrent?.birch_pollen ?: 0f))
            val grassPollen = aqCurrent?.grass_pollen ?: 0f
            val weedPollen = ((aqCurrent?.mugwort_pollen ?: 0f) + (aqCurrent?.olive_pollen ?: 0f))
            val ragweedPollen = aqCurrent?.ragweed_pollen ?: 0f
            val usAqi = aqCurrent?.us_aqi ?: 35
            val pm25 = aqCurrent?.pm2_5 ?: 8.5f

            val maxPollenVal = maxOf(treePollen, grassPollen, weedPollen, ragweedPollen)
            val risk = when {
                maxPollenVal > 60f || usAqi > 150 -> PollenRiskLevel.VERY_HIGH
                maxPollenVal > 35f || usAqi > 100 -> PollenRiskLevel.HIGH
                maxPollenVal > 15f || usAqi > 50 -> PollenRiskLevel.MODERATE
                maxPollenVal > 5f -> PollenRiskLevel.LOW
                else -> PollenRiskLevel.VERY_LOW
            }

            val dominant = when {
                treePollen >= grassPollen && treePollen >= weedPollen && treePollen >= ragweedPollen -> "Tree Pollen"
                grassPollen >= weedPollen && grassPollen >= ragweedPollen -> "Grass Pollen"
                ragweedPollen >= weedPollen -> "Ragweed Pollen"
                else -> "Weed Pollen"
            }

            val pollenInfo = PollenInfo(
                treePollen = treePollen,
                grassPollen = grassPollen,
                weedPollen = weedPollen,
                ragweedPollen = ragweedPollen,
                usAqi = usAqi,
                pm25 = pm25,
                riskLevel = risk,
                dominantPollen = dominant
            )

            val result = WeatherInfo(
                temperatureCelsius = tempC,
                temperatureFahrenheit = tempF,
                apparentTemperatureCelsius = feelsLikeC,
                apparentTemperatureFahrenheit = feelsLikeF,
                weatherCode = weatherCode,
                weatherDescription = getWeatherDescription(weatherCode),
                isDay = isDay,
                humidity = humidity,
                windSpeedKmh = windSpeed,
                uvIndex = uvIndex,
                tempMaxCelsius = tempMaxC,
                tempMinCelsius = tempMinC,
                tempMaxFahrenheit = cToF(tempMaxC),
                tempMinFahrenheit = cToF(tempMinC),
                sunrise = sunrise,
                sunset = sunset,
                hourlyForecasts = hourlyList,
                dailyForecasts = dailyList,
                pollen = pollenInfo
            )
            weatherCache[cacheKey] = result
            cacheTimestamps[cacheKey] = now
            result
        } catch (_: Exception) {
            // Return cached or fallback data
            weatherCache[cacheKey] ?: createDefaultWeather()
        }
    }

    private fun cToF(c: Float): Float = (c * 9f / 5f) + 32f

    private fun createDefaultWeather(): WeatherInfo {
        return WeatherInfo(
            temperatureCelsius = 21f,
            temperatureFahrenheit = 70f,
            apparentTemperatureCelsius = 21f,
            apparentTemperatureFahrenheit = 70f,
            weatherCode = 1,
            weatherDescription = "Mainly Clear",
            isDay = true,
            humidity = 55,
            windSpeedKmh = 12f,
            uvIndex = 4f,
            tempMaxCelsius = 24f,
            tempMinCelsius = 15f,
            tempMaxFahrenheit = 75f,
            tempMinFahrenheit = 59f,
            sunrise = "06:22",
            sunset = "20:14",
            pollen = PollenInfo(
                treePollen = 12f,
                grassPollen = 18f,
                weedPollen = 6f,
                ragweedPollen = 2f,
                usAqi = 42,
                pm25 = 9.8f,
                riskLevel = PollenRiskLevel.MODERATE,
                dominantPollen = "Grass Pollen"
            )
        )
    }

    companion object {
        fun getWeatherDescription(code: Int): String {
            return when (code) {
                0 -> "Clear Sky"
                1 -> "Mainly Clear"
                2 -> "Partly Cloudy"
                3 -> "Overcast"
                45, 48 -> "Foggy"
                51, 53, 55 -> "Drizzle"
                56, 57 -> "Freezing Drizzle"
                61, 63, 65 -> "Rain Showers"
                66, 67 -> "Freezing Rain"
                71, 73, 75 -> "Snow Fall"
                77 -> "Snow Grains"
                80, 81, 82 -> "Heavy Rain"
                85, 86 -> "Snow Showers"
                95 -> "Thunderstorm"
                96, 99 -> "Thunderstorm with Hail"
                else -> "Fair"
            }
        }
    }
}
