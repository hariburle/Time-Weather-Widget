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
    val orderIndex: Int = 0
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
            orderIndex = orderIndex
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
                orderIndex = city.orderIndex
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
    val tapClockAction: String = "SYSTEM_CLOCK",
    val tapDateAction: String = "SYSTEM_CALENDAR",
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
    val wallpaperPreset: Int = 0
) {
    fun toDomain(): WidgetCustomization {
        return WidgetCustomization(
            style = try { WidgetStyle.valueOf(style) } catch (_: Exception) { WidgetStyle.FROSTED_GLASS },
            opacityPercent = opacityPercent,
            temperatureUnit = try { TemperatureUnit.valueOf(temperatureUnit) } catch (_: Exception) { TemperatureUnit.CELSIUS },
            clockFormat = try { ClockFormat.valueOf(clockFormat) } catch (_: Exception) { ClockFormat.FORMAT_12H },
            tempFontWeight = try { TempFontWeight.valueOf(tempFontWeight) } catch (_: Exception) { TempFontWeight.BOLD },
            borderStyle = try { BorderStyle.valueOf(borderStyle) } catch (_: Exception) { BorderStyle.GLASS_BORDER },
            layoutFormat = try { com.example.data.model.WidgetLayoutFormat.valueOf(layoutFormat) } catch (_: Exception) { com.example.data.model.WidgetLayoutFormat.EXPANDED_HERO },
            clockFontStyle = try { com.example.data.model.ClockFontStyle.valueOf(clockFontStyle) } catch (_: Exception) { com.example.data.model.ClockFontStyle.PIXEL_SANS },
            tapClockAction = try { com.example.data.model.TapTarget.valueOf(tapClockAction) } catch (_: Exception) { com.example.data.model.TapTarget.SYSTEM_CLOCK },
            tapDateAction = try { com.example.data.model.TapTarget.valueOf(tapDateAction) } catch (_: Exception) { com.example.data.model.TapTarget.SYSTEM_CALENDAR },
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
            wallpaperPreset = wallpaperPreset
        )
    }

    companion object {
        fun fromDomain(customization: WidgetCustomization): WidgetConfigEntity {
            return WidgetConfigEntity(
                configId = 1,
                style = customization.style.name,
                opacityPercent = customization.opacityPercent,
                temperatureUnit = customization.temperatureUnit.name,
                clockFormat = customization.clockFormat.name,
                tempFontWeight = customization.tempFontWeight.name,
                borderStyle = customization.borderStyle.name,
                layoutFormat = customization.layoutFormat.name,
                clockFontStyle = customization.clockFontStyle.name,
                tapClockAction = customization.tapClockAction.name,
                tapDateAction = customization.tapDateAction.name,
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
                wallpaperPreset = customization.wallpaperPreset
            )
        }
    }
}
