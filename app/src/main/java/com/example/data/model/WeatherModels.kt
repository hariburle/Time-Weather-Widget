package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT,
    BOTH
}

enum class ClockFormat {
    FORMAT_12H,
    FORMAT_24H
}

enum class TempFontWeight(val label: String) {
    BOLD("Bold"),
    REGULAR("Regular"),
    LIGHT("Light")
}

enum class BorderStyle(val label: String) {
    GLASS_BORDER("Glass Border"),
    BORDERLESS("Borderless"),
    PURE_TRANSPARENT("Pure Floating")
}

enum class WidgetLayoutFormat(val label: String, val subtitle: String) {
    EXPANDED_HERO("Hero Card", "Full dual-timezone & weather"),
    INLINE_STRIP("At a Glance Strip", "Horizontal bar with weather, pollen & time"),
    ANALOG_DIAL("Analog Clock & Dial", "Minimalist watch dial & temp"),
    FORECAST_3DAY("3-Day Forecast Bar", "Compact multi-day outlook"),
    MULTI_CITY("Multi-City List", "Weather for all locations of interest")
}

enum class ClockFontStyle(val label: String) {
    PIXEL_SANS("Pixel Sans"),
    EDITORIAL_SERIF("Editorial Serif"),
    MONO_GRID("Mono Grid"),
    ULTRA_LIGHT("Ultra-Light")
}

enum class TapTarget(val label: String, val subtitle: String) {
    OPEN_APP("Skyline Weather App", "Launch app overview"),
    SYSTEM_CLOCK("System Alarm & Clock", "Open clock & timer"),
    SYSTEM_CALENDAR("Google Calendar", "Open agenda & schedule"),
    REFRESH_DATA("Instant Refresh", "Sync live weather"),
    TOGGLE_UNIT("Toggle Temp Unit", "Switch °C = °F units")
}

enum class WidgetStyle {
    TRANSPARENT_MINIMAL,
    FROSTED_GLASS,
    MATERIAL_YOU,
    DARK_OLED
}

enum class PollenRiskLevel(val label: String, val colorHex: Long, val advice: String) {
    VERY_LOW("Very Low", 0xFF4CAF50, "Pollen counts are low. Great day for outdoor activities!"),
    LOW("Low", 0xFF8BC34A, "Only very sensitive individuals might experience mild symptoms."),
    MODERATE("Moderate", 0xFFFFB300, "Sensitive individuals may experience symptoms. Consider sunglasses outdoors."),
    HIGH("High", 0xFFFF7043, "Pollen is elevated. Keep windows closed during peak morning hours."),
    VERY_HIGH("Very High", 0xFFE53935, "High allergy risk! Limit prolonged outdoor exposure and take precautions.")
}

data class TimezoneCity(
    val id: Long = 0,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String, // e.g. "America/New_York"
    val isCurrentLocation: Boolean = false,
    val orderIndex: Int = 0,
    val isHomeLocation: Boolean = false
)

data class PollenInfo(
    val treePollen: Float = 0f,      // Alder, Birch
    val grassPollen: Float = 0f,     // Grass
    val weedPollen: Float = 0f,      // Mugwort, Olive
    val ragweedPollen: Float = 0f,   // Ragweed
    val usAqi: Int = 0,
    val pm25: Float = 0f,
    val riskLevel: PollenRiskLevel = PollenRiskLevel.LOW,
    val dominantPollen: String = "Grass"
)

data class WeatherInfo(
    val temperatureCelsius: Float = 20f,
    val temperatureFahrenheit: Float = 68f,
    val apparentTemperatureCelsius: Float = 20f,
    val apparentTemperatureFahrenheit: Float = 68f,
    val weatherCode: Int = 0,
    val weatherDescription: String = "Clear Sky",
    val isDay: Boolean = true,
    val humidity: Int = 50,
    val windSpeedKmh: Float = 10f,
    val uvIndex: Float = 3f,
    val tempMaxCelsius: Float = 24f,
    val tempMinCelsius: Float = 16f,
    val tempMaxFahrenheit: Float = 75f,
    val tempMinFahrenheit: Float = 61f,
    val sunrise: String = "06:00",
    val sunset: String = "20:00",
    val hourlyForecasts: List<HourlyForecast> = emptyList(),
    val dailyForecasts: List<DailyForecast> = emptyList(),
    val pollen: PollenInfo = PollenInfo()
)

data class HourlyForecast(
    val time: String, // "14:00"
    val tempCelsius: Float,
    val tempFahrenheit: Float,
    val weatherCode: Int,
    val precipitationProb: Int
)

data class DailyForecast(
    val dayName: String, // "Today", "Mon", "Tue"
    val weatherCode: Int,
    val weatherDescription: String,
    val maxTempC: Float,
    val minTempC: Float,
    val maxTempF: Float,
    val minTempF: Float
)

data class WidgetCustomization(
    val configId: Int = 1,
    val style: WidgetStyle = WidgetStyle.FROSTED_GLASS,
    val opacityPercent: Int = 35, // 0 to 80
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val clockFormat: ClockFormat = ClockFormat.FORMAT_12H,
    val tempFontWeight: TempFontWeight = TempFontWeight.BOLD,
    val borderStyle: BorderStyle = BorderStyle.GLASS_BORDER,
    val layoutFormat: WidgetLayoutFormat = WidgetLayoutFormat.EXPANDED_HERO,
    val clockFontStyle: ClockFontStyle = ClockFontStyle.PIXEL_SANS,
    val tapClockAction: TapTarget = TapTarget.OPEN_APP,
    val tapPollenAction: TapTarget = TapTarget.OPEN_APP,
    val tapWeatherAction: TapTarget = TapTarget.TOGGLE_UNIT,
    val showSeconds: Boolean = false,
    val showPollenBadge: Boolean = true,
    val showRelativeOffset: Boolean = true,
    val showWeatherDetails: Boolean = true,
    val showSunCountdown: Boolean = true,
    val showAqiPill: Boolean = true,
    val showPrecipSummary: Boolean = true,
    val cornerRadiusDp: Int = 24,
    val fontStyleName: String = "Pixel Modern",
    val wallpaperPreset: Int = 0, // 0 = Sunset, 1 = Neon, 2 = OLED, 3 = Frost, 4 = Aurora, 5 = Cyber
    val widgetNickname: String = "",
    val assignedCityId: Long = 0, // 0 = Primary/Current location, or specific city ID
    val rolexDialTheme: Int = 0 // 0 = Onyx & Gold, 1 = Emerald Green, 2 = Royal Navy, 3 = Platinum Silver
)

// API Data Classes
@JsonClass(generateAdapter = true)
data class OpenMeteoWeatherResponse(
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val current: CurrentWeatherUnits?,
    val hourly: HourlyWeatherDto?,
    val daily: DailyWeatherDto?
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherUnits(
    val temperature_2m: Float?,
    val apparent_temperature: Float?,
    val is_day: Int?,
    val weather_code: Int?,
    val relative_humidity_2m: Int?,
    val wind_speed_10m: Float?,
    val uv_index: Float?
)

@JsonClass(generateAdapter = true)
data class HourlyWeatherDto(
    val time: List<String>?,
    val temperature_2m: List<Float>?,
    val weather_code: List<Int>?,
    val precipitation_probability: List<Int>?
)

@JsonClass(generateAdapter = true)
data class DailyWeatherDto(
    val time: List<String>?,
    val weather_code: List<Int>?,
    val temperature_2m_max: List<Float>?,
    val temperature_2m_min: List<Float>?,
    val sunrise: List<String>?,
    val sunset: List<String>?
)

@JsonClass(generateAdapter = true)
data class OpenMeteoAirQualityResponse(
    val latitude: Double,
    val longitude: Double,
    val current: AirQualityCurrentDto?
)

@JsonClass(generateAdapter = true)
data class AirQualityCurrentDto(
    val us_aqi: Int?,
    val pm2_5: Float?,
    val pm10: Float?,
    val alder_pollen: Float?,
    val birch_pollen: Float?,
    val grass_pollen: Float?,
    val mugwort_pollen: Float?,
    val olive_pollen: Float?,
    val ragweed_pollen: Float?
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResultDto>?
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String?,
    val admin1: String?,
    val timezone: String?
)

enum class AllergySensitivity(
    val label: String,
    val minRiskLevel: PollenRiskLevel,
    val description: String
) {
    MODERATE("Moderate+ (Index 2+)", PollenRiskLevel.MODERATE, "Notifies on moderate, high, or peak seasonal spikes"),
    HIGH("High+ (Index 3+ - Recommended)", PollenRiskLevel.HIGH, "Notifies when pollen count is elevated or severe"),
    VERY_HIGH("Very High Only (Index 4+)", PollenRiskLevel.VERY_HIGH, "Notifies only on severe peak allergy days")
}

enum class AllergyLocationScope(
    val label: String,
    val subtitle: String
) {
    BOTH("Both Home & Current Location", "Checks wherever you are + your pinned home"),
    CURRENT_ONLY("Current Location", "Alerts based purely on your current GPS location"),
    HOME_ONLY("Pinned Home Location Only", "Alerts only for your pinned home city")
}

data class AllergyAlertPreferences(
    val enabled: Boolean = true, // Master / morning pollen alert toggle
    val pollenAlertEnabled: Boolean = true,
    val pollenAlertHour: Int = 7,
    val pollenAlertMinute: Int = 0,
    val medicationReminderEnabled: Boolean = true,
    val medicationHour: Int = 8,
    val medicationMinute: Int = 0,
    val medicationTiming: String = "MORNING", // "MORNING", "EVENING"
    val morningMedicationHour: Int = 8,
    val morningMedicationMinute: Int = 0,
    val eveningMedicationHour: Int = 20,
    val eveningMedicationMinute: Int = 0,
    val sensitivity: AllergySensitivity = AllergySensitivity.HIGH,
    val locationScope: AllergyLocationScope = AllergyLocationScope.BOTH,
    val customMedicationNote: String = "Antihistamine (Zyrtec / Claritin / Allegra)",
    val notifyAntihistamine: Boolean = true,
    val alertHour: Int = 7,
    val alertMinute: Int = 0,
    val lastNotifiedDate: String = "",
    val lastPollenNotifiedDate: String = "",
    val lastMedicationNotifiedDate: String = "",
    val medicationTakenToday: Boolean = false
)

