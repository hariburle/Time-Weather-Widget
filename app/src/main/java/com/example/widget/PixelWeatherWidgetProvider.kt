package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.provider.AlarmClock
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.model.BorderStyle
import com.example.data.model.ClockFontStyle
import com.example.data.model.ClockFormat
import com.example.data.model.TapTarget
import com.example.data.model.TempFontWeight
import com.example.data.model.TemperatureUnit
import com.example.data.model.WidgetLayoutFormat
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

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_UPDATE_WIDGET,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_BOOT_COMPLETED -> {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val thisWidget = ComponentName(context, PixelWeatherWidgetProvider::class.java)
                val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
                for (id in allWidgetIds) {
                    updateAppWidget(context, appWidgetManager, id)
                }
            }
            ACTION_NEXT_SECONDARY -> {
                val sharedPrefs = context.getSharedPreferences("WidgetPrefs", Context.MODE_PRIVATE)
                val currentIndex = sharedPrefs.getInt("sec_index", 0)
                sharedPrefs.edit().putInt("sec_index", currentIndex + 1).apply()

                val appWidgetManager = AppWidgetManager.getInstance(context)
                val thisWidget = ComponentName(context, PixelWeatherWidgetProvider::class.java)
                val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
                for (id in allWidgetIds) {
                    updateAppWidget(context, appWidgetManager, id)
                }
            }
        }
    }

    companion object {
        const val ACTION_UPDATE_WIDGET = "com.example.widget.ACTION_UPDATE_WIDGET"
        const val ACTION_NEXT_SECONDARY = "com.example.widget.ACTION_NEXT_SECONDARY"

        fun formatTempCharSequence(tempText: String, weight: TempFontWeight): CharSequence {
            val spannable = SpannableString(tempText)
            when (weight) {
                TempFontWeight.BOLD -> {
                    spannable.setSpan(StyleSpan(Typeface.BOLD), 0, tempText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                TempFontWeight.REGULAR -> {
                    spannable.setSpan(StyleSpan(Typeface.NORMAL), 0, tempText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                TempFontWeight.LIGHT -> {
                    spannable.setSpan(TypefaceSpan("sans-serif-light"), 0, tempText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            return spannable
        }

        fun formatClockCharSequence(timeText: String, fontStyle: ClockFontStyle): CharSequence {
            val spannable = SpannableString(timeText)
            val span = when (fontStyle) {
                ClockFontStyle.EDITORIAL_SERIF -> TypefaceSpan("serif")
                ClockFontStyle.MONO_GRID -> TypefaceSpan("monospace")
                ClockFontStyle.ULTRA_LIGHT -> TypefaceSpan("sans-serif-thin")
                ClockFontStyle.PIXEL_SANS -> TypefaceSpan("sans-serif-light")
            }
            spannable.setSpan(span, 0, timeText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            return spannable
        }

        fun createTapPendingIntent(
            context: Context,
            target: TapTarget,
            appPendingIntent: PendingIntent,
            refreshPendingIntent: PendingIntent,
            requestCode: Int
        ): PendingIntent {
            return when (target) {
                TapTarget.OPEN_APP -> appPendingIntent
                TapTarget.REFRESH_DATA -> refreshPendingIntent
                TapTarget.SYSTEM_CLOCK -> {
                    try {
                        val clockIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        if (clockIntent.resolveActivity(context.packageManager) != null) {
                            PendingIntent.getActivity(
                                context,
                                requestCode,
                                clockIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                        } else {
                            appPendingIntent
                        }
                    } catch (_: Exception) {
                        appPendingIntent
                    }
                }
                TapTarget.SYSTEM_CALENDAR -> {
                    try {
                        val calendarIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_APP_CALENDAR)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        if (calendarIntent.resolveActivity(context.packageManager) != null) {
                            PendingIntent.getActivity(
                                context,
                                requestCode,
                                calendarIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                        } else {
                            appPendingIntent
                        }
                    } catch (_: Exception) {
                        appPendingIntent
                    }
                }
            }
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repository = WeatherRepository(context)
                    val database = AppDatabase.getDatabase(context)
                    val locations = database.locationDao().getAllLocationsList()
                    val configEntity = database.configDao().getWidgetConfigDirect()
                    val config = configEntity?.toDomain()

                    // Sizing measurements from launcher
                    val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                    val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                    val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)

                    // Theme Colors & Wallpaper presets
                    val preset = config?.wallpaperPreset ?: 0
                    val borderStyle = config?.borderStyle ?: BorderStyle.GLASS_BORDER
                    val bgRes = when (borderStyle) {
                        BorderStyle.PURE_TRANSPARENT -> R.drawable.bg_widget_pure_transparent
                        BorderStyle.BORDERLESS -> when (preset) {
                            0 -> R.drawable.bg_widget_borderless_preset_0
                            1 -> R.drawable.bg_widget_borderless_preset_1
                            2 -> R.drawable.bg_widget_borderless_preset_2
                            3 -> R.drawable.bg_widget_borderless_preset_3
                            4 -> R.drawable.bg_widget_borderless_preset_4
                            else -> R.drawable.bg_widget_borderless_preset_5
                        }
                        BorderStyle.GLASS_BORDER -> when (preset) {
                            0 -> R.drawable.bg_widget_glass_preset_0
                            1 -> R.drawable.bg_widget_glass_preset_1
                            2 -> R.drawable.bg_widget_glass_preset_2
                            3 -> R.drawable.bg_widget_glass_preset_3
                            4 -> R.drawable.bg_widget_glass_preset_4
                            else -> R.drawable.bg_widget_glass_preset_5
                        }
                    }
                    val primaryTextColor = when (preset) {
                        3 -> Color.parseColor("#FF0F172A")
                        0 -> Color.parseColor("#FFFFF7ED")
                        1 -> Color.parseColor("#FFFFFFFF")
                        4 -> Color.parseColor("#FFECFDF5")
                        5 -> Color.parseColor("#FFF0F9FF")
                        else -> Color.parseColor("#FFFFFFFF")
                    }
                    val secondaryTextColor = when (preset) {
                        3 -> Color.parseColor("#FF334155")
                        0 -> Color.parseColor("#FFFDDCAB")
                        1 -> Color.parseColor("#FFE9D5FF")
                        4 -> Color.parseColor("#FFA7F3D0")
                        5 -> Color.parseColor("#FFBAE6FD")
                        else -> Color.parseColor("#D9FFFFFF")
                    }
                    val mutedTextColor = when (preset) {
                        3 -> Color.parseColor("#FF64748B")
                        0 -> Color.parseColor("#CCFDBA74")
                        1 -> Color.parseColor("#B3C084FC")
                        4 -> Color.parseColor("#B36EE7B7")
                        5 -> Color.parseColor("#B37DD3FC")
                        else -> Color.parseColor("#8CFFFFFF")
                    }
                    val dividerColor = when (preset) {
                        3 -> Color.parseColor("#200F172A")
                        0 -> Color.parseColor("#33FB923C")
                        1 -> Color.parseColor("#40A855F7")
                        2 -> Color.parseColor("#26FFFFFF")
                        4 -> Color.parseColor("#3334D399")
                        5 -> Color.parseColor("#3338BDF8")
                        else -> Color.parseColor("#20FFFFFF")
                    }

                    val clockFormat = config?.clockFormat ?: ClockFormat.FORMAT_12H
                    val tempUnit = config?.temperatureUnit ?: TemperatureUnit.CELSIUS
                    val tempFontWeight = config?.tempFontWeight ?: TempFontWeight.BOLD
                    val clockFontStyle = config?.clockFontStyle ?: ClockFontStyle.PIXEL_SANS

                    // Primary City Data
                    val primaryCityEntity = locations.firstOrNull { it.isCurrentLocation }
                        ?: locations.firstOrNull()

                    val domainCity = primaryCityEntity?.toDomain()
                    val weather = domainCity?.let { repository.fetchWeatherAndPollen(it) }

                    val timeResult = if (domainCity != null) {
                        TimeWeatherUtils.getFormattedTimeForZone(
                            timezoneId = domainCity.timezoneId,
                            clockFormat = clockFormat,
                            currentInstant = Instant.now()
                        )
                    } else null

                    val tempStr = if (weather != null) {
                        TimeWeatherUtils.formatTemperature(
                            tempC = weather.temperatureCelsius,
                            tempF = weather.temperatureFahrenheit,
                            unit = tempUnit
                        )
                    } else "72°"
                    val styledTempStr = formatTempCharSequence(tempStr, tempFontWeight)

                    // Base App Intent
                    val appIntent = Intent(context, MainActivity::class.java)
                    val appPendingIntent = PendingIntent.getActivity(
                        context,
                        0,
                        appIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    // Manual Refresh Broadcast Intent
                    val refreshIntent = Intent(context, PixelWeatherWidgetProvider::class.java).apply {
                        action = ACTION_UPDATE_WIDGET
                    }
                    val refreshPendingIntent = PendingIntent.getBroadcast(
                        context,
                        1,
                        refreshIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    // Interactive Tap Action PendingIntents
                    val clockTapIntent = createTapPendingIntent(
                        context,
                        config?.tapClockAction ?: TapTarget.SYSTEM_CLOCK,
                        appPendingIntent,
                        refreshPendingIntent,
                        101
                    )
                    val dateTapIntent = createTapPendingIntent(
                        context,
                        config?.tapDateAction ?: TapTarget.SYSTEM_CALENDAR,
                        appPendingIntent,
                        refreshPendingIntent,
                        102
                    )
                    val weatherTapIntent = createTapPendingIntent(
                        context,
                        config?.tapWeatherAction ?: TapTarget.OPEN_APP,
                        appPendingIntent,
                        refreshPendingIntent,
                        103
                    )

                    // Form Factor Detection & Layout Preference
                    val isForceInline = config?.layoutFormat == WidgetLayoutFormat.INLINE_STRIP
                    val isVerticalPill = minWidth < 120 && !isForceInline
                    val isHorizontalBar = isForceInline || (!isVerticalPill && minHeight <= 90 && minWidth >= 220)
                    val isSquareCompact = !isVerticalPill && !isHorizontalBar && (minWidth < 220 || minHeight <= 105)

                    val layoutRes = when {
                        isVerticalPill -> R.layout.widget_pixel_vertical_pill
                        isHorizontalBar -> R.layout.widget_pixel_horizontal_bar
                        isSquareCompact -> R.layout.widget_pixel_square_compact
                        else -> R.layout.widget_pixel_time_weather
                    }

                    val views = RemoteViews(context.packageName, layoutRes)
                    views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)
                    views.setOnClickPendingIntent(R.id.widget_root, appPendingIntent)

                    val primaryCityNameWithPin = if (domainCity != null) "${domainCity.name} 📍" else "Local 📍"
                    val primaryTimeZoneId = domainCity?.timezoneId ?: java.util.TimeZone.getDefault().id
                    val primaryClockFormat12 = if (clockFormat == ClockFormat.FORMAT_12H) "h:mm a" else "HH:mm"
                    val primaryClockFormat24 = "HH:mm"
                    val primaryDateFormat = "EEE, MMM d"

                    when {
                        // 1. VERTICAL PILL
                        isVerticalPill -> {
                            val emoji = if (weather != null && timeResult != null) {
                                TimeWeatherUtils.getWeatherEmoji(weather.weatherCode, timeResult.isDaytime)
                            } else "☀️"

                            views.setTextViewText(R.id.widget_pill_emoji, emoji)
                            views.setTextViewText(R.id.widget_pill_temp, styledTempStr)

                            views.setString(R.id.widget_pill_time_clock, "setTimeZone", primaryTimeZoneId)
                            views.setCharSequence(R.id.widget_pill_time_clock, "setFormat12Hour", primaryClockFormat12)
                            views.setCharSequence(R.id.widget_pill_time_clock, "setFormat24Hour", primaryClockFormat24)
                            views.setTextColor(R.id.widget_pill_time_clock, secondaryTextColor)

                            views.setTextColor(R.id.widget_pill_temp, primaryTextColor)

                            views.setOnClickPendingIntent(R.id.widget_pill_time_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_pill_temp, weatherTapIntent)

                            if (minHeight >= 110) {
                                views.setViewVisibility(R.id.widget_pill_city, View.VISIBLE)
                                views.setTextViewText(R.id.widget_pill_city, primaryCityNameWithPin)
                                views.setTextColor(R.id.widget_pill_city, mutedTextColor)
                                views.setOnClickPendingIntent(R.id.widget_pill_city, weatherTapIntent)
                            } else {
                                views.setViewVisibility(R.id.widget_pill_city, View.GONE)
                            }

                            if (minHeight >= 120 && weather != null) {
                                views.setViewVisibility(R.id.widget_pill_condition, View.VISIBLE)
                                views.setTextViewText(R.id.widget_pill_condition, weather.weatherDescription)
                                views.setTextColor(R.id.widget_pill_condition, mutedTextColor)
                            } else {
                                views.setViewVisibility(R.id.widget_pill_condition, View.GONE)
                            }
                        }

                        // 2. HORIZONTAL GLANCE BAR
                        isHorizontalBar -> {
                            views.setOnClickPendingIntent(R.id.widget_bar_refresh_btn, refreshPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_bar_time_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_bar_date_clock, dateTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_bar_city, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_bar_temp, weatherTapIntent)

                            views.setString(R.id.widget_bar_time_clock, "setTimeZone", primaryTimeZoneId)
                            views.setCharSequence(R.id.widget_bar_time_clock, "setFormat12Hour", primaryClockFormat12)
                            views.setCharSequence(R.id.widget_bar_time_clock, "setFormat24Hour", primaryClockFormat24)

                            views.setString(R.id.widget_bar_date_clock, "setTimeZone", primaryTimeZoneId)
                            views.setCharSequence(R.id.widget_bar_date_clock, "setFormat12Hour", primaryDateFormat)
                            views.setCharSequence(R.id.widget_bar_date_clock, "setFormat24Hour", primaryDateFormat)

                            views.setTextViewText(R.id.widget_bar_city, primaryCityNameWithPin)

                            val emoji = if (weather != null && timeResult != null) {
                                TimeWeatherUtils.getWeatherEmoji(weather.weatherCode, timeResult.isDaytime)
                            } else "☀️"
                            val desc = weather?.weatherDescription ?: "Clear Sky"
                            val complicationInfo = if (weather != null && timeResult != null && config?.showSunCountdown == true) {
                                " · " + TimeWeatherUtils.calculateSunCountdown(weather.sunrise, weather.sunset, timeResult.localHour, timeResult.localMinute)
                            } else if (weather != null && config?.showPollenBadge == true) {
                                " · 🌿 ${weather.pollen.riskLevel.label}"
                            } else ""

                            views.setTextViewText(R.id.widget_bar_condition, "$emoji $desc$complicationInfo")
                            views.setTextViewText(R.id.widget_bar_temp, styledTempStr)

                            views.setTextColor(R.id.widget_bar_time_clock, primaryTextColor)
                            views.setTextColor(R.id.widget_bar_date_clock, secondaryTextColor)
                            views.setTextColor(R.id.widget_bar_city, primaryTextColor)
                            views.setTextColor(R.id.widget_bar_condition, secondaryTextColor)
                            views.setTextColor(R.id.widget_bar_temp, primaryTextColor)
                            views.setInt(R.id.widget_bar_v_divider, "setBackgroundColor", dividerColor)
                        }

                        // 3. SQUARE COMPACT
                        isSquareCompact -> {
                            views.setOnClickPendingIntent(R.id.widget_sq_refresh_btn, refreshPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_sq_time_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_sq_date_clock, dateTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_sq_city, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_sq_temp, weatherTapIntent)

                            views.setTextViewText(R.id.widget_sq_city, primaryCityNameWithPin)

                            if (config?.showPollenBadge == true && weather != null) {
                                views.setViewVisibility(R.id.widget_sq_pollen, View.VISIBLE)
                                views.setTextViewText(R.id.widget_sq_pollen, "🌿 ${weather.pollen.riskLevel.label}")
                                views.setTextColor(
                                    R.id.widget_sq_pollen,
                                    if (preset == 3) Color.parseColor("#FF047857") else weather.pollen.riskLevel.colorHex.toInt()
                                )
                            } else {
                                views.setViewVisibility(R.id.widget_sq_pollen, View.GONE)
                            }

                            views.setString(R.id.widget_sq_time_clock, "setTimeZone", primaryTimeZoneId)
                            views.setCharSequence(R.id.widget_sq_time_clock, "setFormat12Hour", primaryClockFormat12)
                            views.setCharSequence(R.id.widget_sq_time_clock, "setFormat24Hour", primaryClockFormat24)

                            views.setString(R.id.widget_sq_date_clock, "setTimeZone", primaryTimeZoneId)
                            views.setCharSequence(R.id.widget_sq_date_clock, "setFormat12Hour", primaryDateFormat)
                            views.setCharSequence(R.id.widget_sq_date_clock, "setFormat24Hour", primaryDateFormat)

                            views.setTextViewText(R.id.widget_sq_temp, styledTempStr)

                            val emoji = if (weather != null && timeResult != null) {
                                TimeWeatherUtils.getWeatherEmoji(weather.weatherCode, timeResult.isDaytime)
                            } else "☀️"
                            views.setTextViewText(R.id.widget_sq_condition, "$emoji ${weather?.weatherDescription ?: "Clear"}")

                            val secondaryLocations = locations.filter { !it.isCurrentLocation }
                            if (minHeight >= 110 && secondaryLocations.isNotEmpty()) {
                                views.setViewVisibility(R.id.widget_sq_divider, View.VISIBLE)
                                views.setInt(R.id.widget_sq_divider, "setBackgroundColor", dividerColor)
                                views.setViewVisibility(R.id.widget_sq_bottom_row, View.VISIBLE)

                                val secCity = secondaryLocations.first().toDomain()
                                val secWeather = repository.fetchWeatherAndPollen(secCity)

                                views.setTextViewText(R.id.widget_sq_sec_city, secCity.name)
                                views.setString(R.id.widget_sq_sec_clock, "setTimeZone", secCity.timezoneId)
                                views.setCharSequence(R.id.widget_sq_sec_clock, "setFormat12Hour", primaryClockFormat12)
                                views.setCharSequence(R.id.widget_sq_sec_clock, "setFormat24Hour", primaryClockFormat24)

                                val secTempStr = TimeWeatherUtils.formatTemperature(
                                    tempC = secWeather.temperatureCelsius,
                                    tempF = secWeather.temperatureFahrenheit,
                                    unit = tempUnit
                                )
                                views.setTextViewText(R.id.widget_sq_sec_temp, formatTempCharSequence(secTempStr, tempFontWeight))
                            } else {
                                views.setViewVisibility(R.id.widget_sq_divider, View.GONE)
                                views.setViewVisibility(R.id.widget_sq_bottom_row, View.GONE)
                            }

                            views.setTextColor(R.id.widget_sq_city, primaryTextColor)
                            views.setTextColor(R.id.widget_sq_time_clock, primaryTextColor)
                            views.setTextColor(R.id.widget_sq_temp, primaryTextColor)
                            views.setTextColor(R.id.widget_sq_date_clock, secondaryTextColor)
                            views.setTextColor(R.id.widget_sq_condition, mutedTextColor)
                            views.setTextColor(R.id.widget_sq_sec_city, secondaryTextColor)
                            views.setTextColor(R.id.widget_sq_sec_clock, mutedTextColor)
                            views.setTextColor(R.id.widget_sq_sec_temp, secondaryTextColor)
                        }

                        // 4. FULL EXPANDED WIDGET (Hero Card)
                        else -> {
                            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_time_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_date_clock, dateTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_city_text, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_temp_container, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_temp_text, weatherTapIntent)

                            views.setTextColor(R.id.widget_city_text, primaryTextColor)
                            views.setTextColor(R.id.widget_time_clock, primaryTextColor)
                            views.setTextColor(R.id.widget_date_clock, secondaryTextColor)
                            views.setTextColor(R.id.widget_temp_text, primaryTextColor)
                            views.setTextColor(R.id.widget_condition_text, mutedTextColor)
                            views.setTextColor(R.id.widget_high_low_text, secondaryTextColor)
                            views.setTextColor(R.id.widget_metrics_text, mutedTextColor)

                            views.setInt(R.id.widget_divider, "setBackgroundColor", dividerColor)

                            // Hide secondary rows by default
                            views.setViewVisibility(R.id.widget_secondary_container, View.GONE)
                            views.setViewVisibility(R.id.widget_secondary_divider_2, View.GONE)
                            views.setViewVisibility(R.id.widget_secondary_container_2, View.GONE)
                            views.setViewVisibility(R.id.widget_secondary_divider_3, View.GONE)
                            views.setViewVisibility(R.id.widget_secondary_container_3, View.GONE)
                            views.setViewVisibility(R.id.widget_secondary_divider_4, View.GONE)
                            views.setViewVisibility(R.id.widget_secondary_container_4, View.GONE)
                            views.setViewVisibility(R.id.widget_secondary_placeholder, View.GONE)

                            if (domainCity != null && weather != null && timeResult != null) {
                                views.setTextViewText(R.id.widget_city_text, primaryCityNameWithPin)

                                views.setString(R.id.widget_time_clock, "setTimeZone", primaryTimeZoneId)
                                views.setCharSequence(R.id.widget_time_clock, "setFormat12Hour", primaryClockFormat12)
                                views.setCharSequence(R.id.widget_time_clock, "setFormat24Hour", primaryClockFormat24)

                                views.setString(R.id.widget_date_clock, "setTimeZone", primaryTimeZoneId)
                                views.setCharSequence(R.id.widget_date_clock, "setFormat12Hour", primaryDateFormat)
                                views.setCharSequence(R.id.widget_date_clock, "setFormat24Hour", primaryDateFormat)

                                views.setTextViewText(R.id.widget_temp_text, styledTempStr)
                                views.setTextViewText(R.id.widget_condition_text, weather.weatherDescription)

                                if (config?.showPollenBadge == true) {
                                    views.setViewVisibility(R.id.widget_pollen_badge, View.VISIBLE)
                                    views.setTextViewText(R.id.widget_pollen_badge, "🌿 Pollen: ${weather.pollen.riskLevel.label}")
                                    views.setTextColor(
                                        R.id.widget_pollen_badge,
                                        if (preset == 3) Color.parseColor("#FF047857") else weather.pollen.riskLevel.colorHex.toInt()
                                    )
                                } else {
                                    views.setViewVisibility(R.id.widget_pollen_badge, View.GONE)
                                }

                                // Atmospheric Row (High/Low, Complications)
                                val highStr = TimeWeatherUtils.formatTempShort(weather.tempMaxCelsius, weather.tempMaxFahrenheit, tempUnit)
                                val lowStr = TimeWeatherUtils.formatTempShort(weather.tempMinCelsius, weather.tempMinFahrenheit, tempUnit)
                                views.setTextViewText(R.id.widget_high_low_text, "H: $highStr  L: $lowStr")

                                val windSpeedFormatted = if (tempUnit == TemperatureUnit.FAHRENHEIT) {
                                    "${Math.round(weather.windSpeedKmh * 0.621371f)} mph"
                                } else {
                                    "${Math.round(weather.windSpeedKmh)} km/h"
                                }

                                val complicationSummary = if (config?.showSunCountdown == true) {
                                    val sunStr = TimeWeatherUtils.calculateSunCountdown(weather.sunrise, weather.sunset, timeResult.localHour, timeResult.localMinute)
                                    "$sunStr · 💨 $windSpeedFormatted"
                                } else {
                                    "💧 ${weather.humidity}% · 💨 $windSpeedFormatted · UV ${Math.round(weather.uvIndex)}"
                                }

                                views.setTextViewText(R.id.widget_metrics_text, complicationSummary)

                                // Secondary Locations Block
                                val secondaryLocations = locations.filter { !it.isCurrentLocation }
                                if (secondaryLocations.isNotEmpty()) {
                                    val maxSecondaryRows = when {
                                        minHeight < 140 -> 1
                                        minHeight < 185 -> 2
                                        minHeight < 230 -> 3
                                        else -> 4
                                    }

                                    val rowsToShow = secondaryLocations.take(maxSecondaryRows)

                                    for (i in rowsToShow.indices) {
                                        val cityEntity = rowsToShow[i]
                                        val secondaryCity = cityEntity.toDomain()
                                        val secWeather = repository.fetchWeatherAndPollen(secondaryCity)
                                        val secTimeResult = TimeWeatherUtils.getFormattedTimeForZone(
                                            timezoneId = secondaryCity.timezoneId,
                                            clockFormat = clockFormat,
                                            currentInstant = Instant.now()
                                        )

                                        val containerId = when (i) {
                                            0 -> R.id.widget_secondary_container
                                            1 -> R.id.widget_secondary_container_2
                                            2 -> R.id.widget_secondary_container_3
                                            else -> R.id.widget_secondary_container_4
                                        }
                                        val cityTextId = when (i) {
                                            0 -> R.id.widget_secondary_city_text
                                            1 -> R.id.widget_secondary_city_text_2
                                            2 -> R.id.widget_secondary_city_text_3
                                            else -> R.id.widget_secondary_city_text_4
                                        }
                                        val clockTextId = when (i) {
                                            0 -> R.id.widget_secondary_clock
                                            1 -> R.id.widget_secondary_clock_2
                                            2 -> R.id.widget_secondary_clock_3
                                            else -> R.id.widget_secondary_clock_4
                                        }
                                        val offsetTextId = when (i) {
                                            0 -> R.id.widget_secondary_offset_text
                                            1 -> R.id.widget_secondary_offset_text_2
                                            2 -> R.id.widget_secondary_offset_text_3
                                            else -> R.id.widget_secondary_offset_text_4
                                        }
                                        val tempTextId = when (i) {
                                            0 -> R.id.widget_secondary_temp_text
                                            1 -> R.id.widget_secondary_temp_text_2
                                            2 -> R.id.widget_secondary_temp_text_3
                                            else -> R.id.widget_secondary_temp_text_4
                                        }
                                        val condTextId = when (i) {
                                            0 -> R.id.widget_secondary_condition_text
                                            1 -> R.id.widget_secondary_condition_text_2
                                            2 -> R.id.widget_secondary_condition_text_3
                                            else -> R.id.widget_secondary_condition_text_4
                                        }

                                        views.setViewVisibility(containerId, View.VISIBLE)

                                        if (i == 1) {
                                            views.setViewVisibility(R.id.widget_secondary_divider_2, View.VISIBLE)
                                            views.setInt(R.id.widget_secondary_divider_2, "setBackgroundColor", dividerColor)
                                        } else if (i == 2) {
                                            views.setViewVisibility(R.id.widget_secondary_divider_3, View.VISIBLE)
                                            views.setInt(R.id.widget_secondary_divider_3, "setBackgroundColor", dividerColor)
                                        } else if (i == 3) {
                                            views.setViewVisibility(R.id.widget_secondary_divider_4, View.VISIBLE)
                                            views.setInt(R.id.widget_secondary_divider_4, "setBackgroundColor", dividerColor)
                                        }

                                        views.setTextColor(cityTextId, secondaryTextColor)
                                        views.setTextColor(tempTextId, secondaryTextColor)
                                        views.setTextColor(clockTextId, mutedTextColor)
                                        views.setTextColor(offsetTextId, mutedTextColor)
                                        views.setTextColor(condTextId, mutedTextColor)

                                        views.setTextViewText(cityTextId, secondaryCity.name)

                                        views.setString(clockTextId, "setTimeZone", secondaryCity.timezoneId)
                                        views.setCharSequence(clockTextId, "setFormat12Hour", primaryClockFormat12)
                                        views.setCharSequence(clockTextId, "setFormat24Hour", primaryClockFormat24)

                                        val offsetPart = if (secTimeResult.offsetString.isNotEmpty() && secTimeResult.offsetString != "Local Time") {
                                            "(${secTimeResult.offsetString.replace(" ahead", "").replace(" behind", "")})"
                                        } else ""
                                        views.setTextViewText(offsetTextId, offsetPart)

                                        val secTempStr = TimeWeatherUtils.formatTemperature(
                                            tempC = secWeather.temperatureCelsius,
                                            tempF = secWeather.temperatureFahrenheit,
                                            unit = tempUnit
                                        )
                                        views.setTextViewText(tempTextId, formatTempCharSequence(secTempStr, tempFontWeight))
                                        views.setTextViewText(condTextId, secWeather.weatherDescription)
                                    }
                                } else {
                                    views.setViewVisibility(R.id.widget_secondary_placeholder, View.VISIBLE)
                                    views.setTextColor(R.id.widget_secondary_placeholder, mutedTextColor)
                                }
                            }
                        }
                    }

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (_: Exception) {
                    val fallbackViews = RemoteViews(context.packageName, R.layout.widget_pixel_time_weather)
                    appWidgetManager.updateAppWidget(appWidgetId, fallbackViews)
                }
            }
        }
    }
}
