package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.BorderStyle
import com.example.data.model.ClockFormat
import com.example.data.model.TempFontWeight
import com.example.data.model.TemperatureUnit
import com.example.data.model.TimezoneCity
import com.example.data.model.WidgetCustomization
import com.example.data.model.WidgetStyle

@Entity(tableName = "saved_locations")
data class SavedLocationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
    val isCurrentLocation: Boolean = false,
    val orderIndex: Int = 0,
    val isHomeLocation: Boolean = false
) {
    fun toDomain(): TimezoneCity {
        return TimezoneCity(
            id = id,
            name = name,
            country = country,
            latitude = latitude,
            longitude = longitude,
            timezoneId = timezoneId,
            isCurrentLocation = isCurrentLocation,
            orderIndex = orderIndex,
            isHomeLocation = isHomeLocation
        )
    }

    companion object {
        fun fromDomain(city: TimezoneCity): SavedLocationEntity {
            return SavedLocationEntity(
                id = city.id,
                name = city.name,
                country = city.country,
                latitude = city.latitude,
                longitude = city.longitude,
                timezoneId = city.timezoneId,
                isCurrentLocation = city.isCurrentLocation,
                orderIndex = city.orderIndex,
                isHomeLocation = city.isHomeLocation
            )
        }
    }
}

@Entity(tableName = "widget_config")
data class WidgetConfigEntity(
    @PrimaryKey
    val configId: Int = 1,
    val style: String = WidgetStyle.FROSTED_GLASS.name,
    val opacityPercent: Int = 35,
    val temperatureUnit: String = TemperatureUnit.CELSIUS.name,
    val clockFormat: String = ClockFormat.FORMAT_12H.name,
    val tempFontWeight: String = TempFontWeight.BOLD.name,
    val borderStyle: String = BorderStyle.GLASS_BORDER.name,
    val layoutFormat: String = "EXPANDED_HERO",
    val clockFontStyle: String = "PIXEL_SANS",
    val tapClockAction: String = "OPEN_APP",
    val tapPollenAction: String = "OPEN_APP",
    val tapWeatherAction: String = "OPEN_APP",
    val showSeconds: Boolean = false,
    val showPollenBadge: Boolean = true,
    val showRelativeOffset: Boolean = true,
    val showWeatherDetails: Boolean = true,
    val showSunCountdown: Boolean = true,
    val showAqiPill: Boolean = true,
    val showPrecipSummary: Boolean = true,
    val cornerRadiusDp: Int = 28,
    val fontStyleName: String = "Pixel Modern",
    val wallpaperPreset: Int = 0,
    val widgetNickname: String = "",
    val assignedCityId: Long = 0,
    val rolexDialTheme: Int = 0
) {
    fun toDomain(): WidgetCustomization {
        return WidgetCustomization(
            configId = configId,
            style = try { WidgetStyle.valueOf(style) } catch (_: Exception) { WidgetStyle.FROSTED_GLASS },
            opacityPercent = opacityPercent,
            temperatureUnit = try { TemperatureUnit.valueOf(temperatureUnit) } catch (_: Exception) { TemperatureUnit.CELSIUS },
            clockFormat = try { ClockFormat.valueOf(clockFormat) } catch (_: Exception) { ClockFormat.FORMAT_12H },
            tempFontWeight = try { TempFontWeight.valueOf(tempFontWeight) } catch (_: Exception) { TempFontWeight.BOLD },
            borderStyle = try { BorderStyle.valueOf(borderStyle) } catch (_: Exception) { BorderStyle.GLASS_BORDER },
            layoutFormat = try { com.example.data.model.WidgetLayoutFormat.valueOf(layoutFormat) } catch (_: Exception) { com.example.data.model.WidgetLayoutFormat.EXPANDED_HERO },
            clockFontStyle = try { com.example.data.model.ClockFontStyle.valueOf(clockFontStyle) } catch (_: Exception) { com.example.data.model.ClockFontStyle.PIXEL_SANS },
            tapClockAction = try { com.example.data.model.TapTarget.valueOf(tapClockAction) } catch (_: Exception) { com.example.data.model.TapTarget.OPEN_APP },
            tapPollenAction = try { com.example.data.model.TapTarget.valueOf(tapPollenAction) } catch (_: Exception) { com.example.data.model.TapTarget.OPEN_APP },
            tapWeatherAction = try { com.example.data.model.TapTarget.valueOf(tapWeatherAction) } catch (_: Exception) { com.example.data.model.TapTarget.OPEN_APP },
            showSeconds = showSeconds,
            showPollenBadge = showPollenBadge,
            showRelativeOffset = showRelativeOffset,
            showWeatherDetails = showWeatherDetails,
            showSunCountdown = showSunCountdown,
            showAqiPill = showAqiPill,
            showPrecipSummary = showPrecipSummary,
            cornerRadiusDp = cornerRadiusDp,
            fontStyleName = fontStyleName,
            wallpaperPreset = wallpaperPreset,
            widgetNickname = widgetNickname,
            assignedCityId = assignedCityId,
            rolexDialTheme = rolexDialTheme
        )
    }

    companion object {
        fun fromDomain(customization: WidgetCustomization, configId: Int = customization.configId): WidgetConfigEntity {
            return WidgetConfigEntity(
                configId = configId,
                style = customization.style.name,
                opacityPercent = customization.opacityPercent,
                temperatureUnit = customization.temperatureUnit.name,
                clockFormat = customization.clockFormat.name,
                tempFontWeight = customization.tempFontWeight.name,
                borderStyle = customization.borderStyle.name,
                layoutFormat = customization.layoutFormat.name,
                clockFontStyle = customization.clockFontStyle.name,
                tapClockAction = customization.tapClockAction.name,
                tapPollenAction = customization.tapPollenAction.name,
                tapWeatherAction = customization.tapWeatherAction.name,
                showSeconds = customization.showSeconds,
                showPollenBadge = customization.showPollenBadge,
                showRelativeOffset = customization.showRelativeOffset,
                showWeatherDetails = customization.showWeatherDetails,
                showSunCountdown = customization.showSunCountdown,
                showAqiPill = customization.showAqiPill,
                showPrecipSummary = customization.showPrecipSummary,
                cornerRadiusDp = customization.cornerRadiusDp,
                fontStyleName = customization.fontStyleName,
                wallpaperPreset = customization.wallpaperPreset,
                widgetNickname = customization.widgetNickname,
                assignedCityId = customization.assignedCityId,
                rolexDialTheme = customization.rolexDialTheme
            )
        }
    }
}

@Entity(tableName = "allergy_alert_config")
data class AllergyAlertEntity(
    @PrimaryKey
    val id: Int = 1,
    val enabled: Boolean = true,
    val pollenAlertEnabled: Boolean = true,
    val pollenAlertHour: Int = 7,
    val pollenAlertMinute: Int = 0,
    val medicationReminderEnabled: Boolean = true,
    val medicationHour: Int = 8,
    val medicationMinute: Int = 0,
    val medicationTiming: String = "MORNING",
    val morningMedicationHour: Int = 8,
    val morningMedicationMinute: Int = 0,
    val eveningMedicationHour: Int = 20,
    val eveningMedicationMinute: Int = 0,
    val sensitivity: String = "HIGH",
    val locationScope: String = "BOTH",
    val customMedicationNote: String = "Antihistamine (Zyrtec / Claritin / Allegra)",
    val notifyAntihistamine: Boolean = true,
    val alertHour: Int = 7,
    val alertMinute: Int = 0,
    val lastNotifiedDate: String = "",
    val lastPollenNotifiedDate: String = "",
    val lastMedicationNotifiedDate: String = "",
    val lastNotifiedLocation: String = "",
    val medicationTakenDate: String = ""
) {
    fun toDomain(todayDate: String = ""): com.example.data.model.AllergyAlertPreferences {
        return com.example.data.model.AllergyAlertPreferences(
            enabled = enabled,
            pollenAlertEnabled = pollenAlertEnabled,
            pollenAlertHour = pollenAlertHour,
            pollenAlertMinute = pollenAlertMinute,
            medicationReminderEnabled = medicationReminderEnabled,
            medicationHour = medicationHour,
            medicationMinute = medicationMinute,
            medicationTiming = medicationTiming,
            morningMedicationHour = if (morningMedicationHour != 0) morningMedicationHour else if (medicationTiming == "MORNING") medicationHour else 8,
            morningMedicationMinute = morningMedicationMinute,
            eveningMedicationHour = if (eveningMedicationHour != 0) eveningMedicationHour else if (medicationTiming == "EVENING") medicationHour else 20,
            eveningMedicationMinute = eveningMedicationMinute,
            sensitivity = try { com.example.data.model.AllergySensitivity.valueOf(sensitivity) } catch (_: Exception) { com.example.data.model.AllergySensitivity.HIGH },
            locationScope = try { com.example.data.model.AllergyLocationScope.valueOf(locationScope) } catch (_: Exception) { com.example.data.model.AllergyLocationScope.BOTH },
            customMedicationNote = customMedicationNote,
            notifyAntihistamine = notifyAntihistamine,
            alertHour = alertHour,
            alertMinute = alertMinute,
            lastNotifiedDate = lastNotifiedDate,
            lastPollenNotifiedDate = if (lastPollenNotifiedDate.isNotEmpty()) lastPollenNotifiedDate else lastNotifiedDate,
            lastMedicationNotifiedDate = lastMedicationNotifiedDate,
            medicationTakenToday = medicationTakenDate.isNotEmpty() && medicationTakenDate == todayDate
        )
    }

    companion object {
        fun fromDomain(prefs: com.example.data.model.AllergyAlertPreferences, todayDate: String = ""): AllergyAlertEntity {
            return AllergyAlertEntity(
                id = 1,
                enabled = prefs.enabled,
                pollenAlertEnabled = prefs.pollenAlertEnabled,
                pollenAlertHour = prefs.pollenAlertHour,
                pollenAlertMinute = prefs.pollenAlertMinute,
                medicationReminderEnabled = prefs.medicationReminderEnabled,
                medicationHour = prefs.medicationHour,
                medicationMinute = prefs.medicationMinute,
                medicationTiming = prefs.medicationTiming,
                morningMedicationHour = prefs.morningMedicationHour,
                morningMedicationMinute = prefs.morningMedicationMinute,
                eveningMedicationHour = prefs.eveningMedicationHour,
                eveningMedicationMinute = prefs.eveningMedicationMinute,
                sensitivity = prefs.sensitivity.name,
                locationScope = prefs.locationScope.name,
                customMedicationNote = prefs.customMedicationNote,
                notifyAntihistamine = prefs.notifyAntihistamine,
                alertHour = prefs.pollenAlertHour,
                alertMinute = prefs.pollenAlertMinute,
                lastNotifiedDate = prefs.lastNotifiedDate,
                lastPollenNotifiedDate = prefs.lastPollenNotifiedDate.ifEmpty { prefs.lastNotifiedDate },
                lastMedicationNotifiedDate = prefs.lastMedicationNotifiedDate,
                medicationTakenDate = if (prefs.medicationTakenToday && todayDate.isNotEmpty()) todayDate else ""
            )
        }
    }
}

@Entity(tableName = "cached_weather")
data class CachedWeatherEntity(
    @PrimaryKey
    val locationKey: String, // "${latitude},${longitude}"
    val temperatureCelsius: Float,
    val temperatureFahrenheit: Float,
    val apparentTemperatureCelsius: Float,
    val apparentTemperatureFahrenheit: Float,
    val weatherCode: Int,
    val weatherDescription: String,
    val isDay: Boolean,
    val humidity: Int,
    val windSpeedKmh: Float,
    val uvIndex: Float,
    val tempMaxCelsius: Float,
    val tempMinCelsius: Float,
    val tempMaxFahrenheit: Float,
    val tempMinFahrenheit: Float,
    val sunrise: String,
    val sunset: String,
    val treePollen: Float,
    val grassPollen: Float,
    val weedPollen: Float,
    val ragweedPollen: Float,
    val usAqi: Int,
    val pm25: Float,
    val pollenRiskLevel: String,
    val dominantPollen: String,
    val lastUpdatedMillis: Long
) {
    fun toDomain(): com.example.data.model.WeatherInfo {
        val risk = try {
            com.example.data.model.PollenRiskLevel.valueOf(pollenRiskLevel)
        } catch (_: Exception) {
            com.example.data.model.PollenRiskLevel.LOW
        }
        val pollen = com.example.data.model.PollenInfo(
            treePollen = treePollen,
            grassPollen = grassPollen,
            weedPollen = weedPollen,
            ragweedPollen = ragweedPollen,
            usAqi = usAqi,
            pm25 = pm25,
            riskLevel = risk,
            dominantPollen = dominantPollen
        )
        return com.example.data.model.WeatherInfo(
            temperatureCelsius = temperatureCelsius,
            temperatureFahrenheit = temperatureFahrenheit,
            apparentTemperatureCelsius = apparentTemperatureCelsius,
            apparentTemperatureFahrenheit = apparentTemperatureFahrenheit,
            weatherCode = weatherCode,
            weatherDescription = weatherDescription,
            isDay = isDay,
            humidity = humidity,
            windSpeedKmh = windSpeedKmh,
            uvIndex = uvIndex,
            tempMaxCelsius = tempMaxCelsius,
            tempMinCelsius = tempMinCelsius,
            tempMaxFahrenheit = tempMaxFahrenheit,
            tempMinFahrenheit = tempMinFahrenheit,
            sunrise = sunrise,
            sunset = sunset,
            pollen = pollen
        )
    }

    companion object {
        fun fromDomain(key: String, info: com.example.data.model.WeatherInfo, updatedMillis: Long = System.currentTimeMillis()): CachedWeatherEntity {
            return CachedWeatherEntity(
                locationKey = key,
                temperatureCelsius = info.temperatureCelsius,
                temperatureFahrenheit = info.temperatureFahrenheit,
                apparentTemperatureCelsius = info.apparentTemperatureCelsius,
                apparentTemperatureFahrenheit = info.apparentTemperatureFahrenheit,
                weatherCode = info.weatherCode,
                weatherDescription = info.weatherDescription,
                isDay = info.isDay,
                humidity = info.humidity,
                windSpeedKmh = info.windSpeedKmh,
                uvIndex = info.uvIndex,
                tempMaxCelsius = info.tempMaxCelsius,
                tempMinCelsius = info.tempMinCelsius,
                tempMaxFahrenheit = info.tempMaxFahrenheit,
                tempMinFahrenheit = info.tempMinFahrenheit,
                sunrise = info.sunrise,
                sunset = info.sunset,
                treePollen = info.pollen.treePollen,
                grassPollen = info.pollen.grassPollen,
                weedPollen = info.pollen.weedPollen,
                ragweedPollen = info.pollen.ragweedPollen,
                usAqi = info.pollen.usAqi,
                pm25 = info.pollen.pm25,
                pollenRiskLevel = info.pollen.riskLevel.name,
                dominantPollen = info.pollen.dominantPollen,
                lastUpdatedMillis = updatedMillis
            )
        }
    }
}


