package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.model.ClockFormat
import com.example.data.model.TemperatureUnit
import com.example.data.repository.WeatherRepository
import com.example.util.TimeWeatherUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant

class PixelWeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_WIDGET) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, PixelWeatherWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (id in allWidgetIds) {
                updateAppWidget(context, appWidgetManager, id)
            }
        }
    }

    companion object {
        const val ACTION_UPDATE_WIDGET = "com.example.widget.ACTION_UPDATE_WIDGET"

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_pixel_time_weather)

            // Open MainActivity on tap
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            // Manual Refresh broadcast on refresh button tap
            val refreshIntent = Intent(context, PixelWeatherWidgetProvider::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repository = WeatherRepository(context)
                    val database = AppDatabase.getDatabase(context)
                    val locations = database.locationDao().getAllLocationsList()
                    val configEntity = database.configDao().getWidgetConfigDirect()
                    val config = configEntity?.toDomain()

                    // Theme Colors & Wallpaper presets
                    val preset = config?.wallpaperPreset ?: 0
                    val bgColor = when (preset) {
                        0 -> android.graphics.Color.parseColor("#99111827")
                        1 -> android.graphics.Color.parseColor("#AA0F172A")
                        2 -> android.graphics.Color.parseColor("#FF000000")
                        else -> android.graphics.Color.parseColor("#D8F3F4F6")
                    }
                    val primaryTextColor = when (preset) {
                        3 -> android.graphics.Color.parseColor("#FF1E293B")
                        else -> android.graphics.Color.parseColor("#FFFFFFFF")
                    }
                    val secondaryTextColor = when (preset) {
                        3 -> android.graphics.Color.parseColor("#CC1E293B")
                        else -> android.graphics.Color.parseColor("#CCFFFFFF")
                    }
                    val mutedTextColor = when (preset) {
                        3 -> android.graphics.Color.parseColor("#801E293B")
                        else -> android.graphics.Color.parseColor("#80FFFFFF")
                    }
                    val dividerColor = when (preset) {
                        3 -> android.graphics.Color.parseColor("#201E293B")
                        2 -> android.graphics.Color.parseColor("#33FFFFFF")
                        else -> android.graphics.Color.parseColor("#20FFFFFF")
                    }

                    views.setInt(R.id.widget_root, "setBackgroundColor", bgColor)
                    views.setTextColor(R.id.widget_city_text, primaryTextColor)
                    views.setTextColor(R.id.widget_time_text, primaryTextColor)
                    views.setTextColor(R.id.widget_date_text, secondaryTextColor)
                    views.setTextColor(R.id.widget_temp_text, primaryTextColor)
                    views.setTextColor(R.id.widget_condition_text, mutedTextColor)
                    views.setInt(R.id.widget_divider, "setBackgroundColor", dividerColor)

                    views.setTextColor(R.id.widget_secondary_city_text, secondaryTextColor)
                    views.setTextColor(R.id.widget_secondary_temp_text, secondaryTextColor)
                    views.setTextColor(R.id.widget_secondary_placeholder, mutedTextColor)
                    views.setTextColor(R.id.widget_secondary_time_text, mutedTextColor)
                    views.setTextColor(R.id.widget_secondary_condition_text, mutedTextColor)

                    val clockFormat = config?.clockFormat ?: ClockFormat.FORMAT_12H
                    val tempUnit = config?.temperatureUnit ?: TemperatureUnit.CELSIUS

                    // Primary Location (Current Location)
                    val primaryCityEntity = locations.firstOrNull { it.isCurrentLocation }
                        ?: locations.firstOrNull()

                    if (primaryCityEntity != null) {
                        val domainCity = primaryCityEntity.toDomain()
                        val weather = repository.fetchWeatherAndPollen(domainCity)

                        val timeResult = TimeWeatherUtils.getFormattedTimeForZone(
                            timezoneId = domainCity.timezoneId,
                            clockFormat = clockFormat,
                            currentInstant = Instant.now()
                        )

                        views.setTextViewText(R.id.widget_city_text, domainCity.name)
                        views.setTextViewText(R.id.widget_offset_text, if (config?.showRelativeOffset == true) timeResult.offsetString else "")
                        views.setTextViewText(R.id.widget_time_text, timeResult.timeString + if (timeResult.amPmString.isNotEmpty() && clockFormat == ClockFormat.FORMAT_12H) " ${timeResult.amPmString}" else "")
                        views.setTextViewText(R.id.widget_date_text, timeResult.dateString)

                        val tempStr = TimeWeatherUtils.formatTemperature(
                            tempC = weather.temperatureCelsius,
                            tempF = weather.temperatureFahrenheit,
                            unit = tempUnit
                        )
                        views.setTextViewText(R.id.widget_temp_text, tempStr)
                        views.setTextViewText(R.id.widget_condition_text, weather.weatherDescription)

                        if (config?.showPollenBadge == true) {
                            views.setViewVisibility(R.id.widget_pollen_badge, android.view.View.VISIBLE)
                            val pollen = weather.pollen
                            views.setTextViewText(R.id.widget_pollen_badge, "🌿 Pollen: ${pollen.riskLevel.label}")
                            views.setTextColor(R.id.widget_pollen_badge, if (preset == 3) android.graphics.Color.parseColor("#FF047857") else pollen.riskLevel.colorHex.toInt())
                        } else {
                            views.setViewVisibility(R.id.widget_pollen_badge, android.view.View.GONE)
                        }
                    }

                    // Secondary Location (Custom interest location)
                    val secondaryCityEntity = locations.firstOrNull { !it.isCurrentLocation }
                    if (secondaryCityEntity != null) {
                        val secondaryCity = secondaryCityEntity.toDomain()
                        val secWeather = repository.fetchWeatherAndPollen(secondaryCity)
                        val secTimeResult = TimeWeatherUtils.getFormattedTimeForZone(
                            timezoneId = secondaryCity.timezoneId,
                            clockFormat = clockFormat,
                            currentInstant = Instant.now()
                        )

                        views.setViewVisibility(R.id.widget_secondary_container, android.view.View.VISIBLE)
                        views.setViewVisibility(R.id.widget_secondary_placeholder, android.view.View.GONE)

                        views.setTextViewText(R.id.widget_secondary_city_text, secondaryCity.name)
                        views.setTextViewText(R.id.widget_secondary_time_text, secTimeResult.timeString + if (secTimeResult.amPmString.isNotEmpty() && clockFormat == ClockFormat.FORMAT_12H) " ${secTimeResult.amPmString}" else "")

                        val secTempStr = TimeWeatherUtils.formatTemperature(
                            tempC = secWeather.temperatureCelsius,
                            tempF = secWeather.temperatureFahrenheit,
                            unit = tempUnit
                        )
                        views.setTextViewText(R.id.widget_secondary_temp_text, secTempStr)
                        views.setTextViewText(R.id.widget_secondary_condition_text, secWeather.weatherDescription)
                    } else {
                        views.setViewVisibility(R.id.widget_secondary_container, android.view.View.GONE)
                        views.setViewVisibility(R.id.widget_secondary_placeholder, android.view.View.VISIBLE)
                    }

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (_: Exception) {
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }
    }
}
