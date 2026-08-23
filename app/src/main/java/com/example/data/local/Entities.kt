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
    val sensitivity: String = "HIGH",
    val locationScope: String = "BOTH",
    val alertHour: Int = 7,
    val alertMinute: Int = 30,
    val notifyAntihistamine: Boolean = true,
    val customMedicationNote: String = "Antihistamine (Zyrtec / Claritin / Allegra)",
    val lastNotifiedDate: String = "",
    val lastNotifiedLocation: String = "",
    val medicationTakenDate: String = ""
) {
    fun toDomain(todayDate: String = ""): com.example.data.model.AllergyAlertPreferences {
        return com.example.data.model.AllergyAlertPreferences(
            enabled = enabled,
            sensitivity = try { com.example.data.model.AllergySensitivity.valueOf(sensitivity) } catch (_: Exception) { com.example.data.model.AllergySensitivity.HIGH },
            locationScope = try { com.example.data.model.AllergyLocationScope.valueOf(locationScope) } catch (_: Exception) { com.example.data.model.AllergyLocationScope.BOTH },
            alertHour = alertHour,
            alertMinute = alertMinute,
            notifyAntihistamine = notifyAntihistamine,
            customMedicationNote = customMedicationNote,
            lastNotifiedDate = lastNotifiedDate,
            medicationTakenToday = medicationTakenDate.isNotEmpty() && medicationTakenDate == todayDate
        )
    }

    companion object {
        fun fromDomain(prefs: com.example.data.model.AllergyAlertPreferences, todayDate: String = ""): AllergyAlertEntity {
            return AllergyAlertEntity(
                id = 1,
                enabled = prefs.enabled,
                sensitivity = prefs.sensitivity.name,
                locationScope = prefs.locationScope.name,
                alertHour = prefs.alertHour,
                alertMinute = prefs.alertMinute,
                notifyAntihistamine = prefs.notifyAntihistamine,
                customMedicationNote = prefs.customMedicationNote,
                lastNotifiedDate = prefs.lastNotifiedDate,
                medicationTakenDate = if (prefs.medicationTakenToday && todayDate.isNotEmpty()) todayDate else ""
            )
        }
    }
}

