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
import java.util.Locale

class PixelWeatherWidgetProvider : AppWidgetProvider() {

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = AppDatabase.getDatabase(context)
                for (id in appWidgetIds) {
                    database.configDao().deleteConfig(id)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        schedulePeriodicUpdates(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelPeriodicUpdates(context)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = AppDatabase.getDatabase(context)
                database.configDao().pruneOrphanConfigs(emptyList())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        schedulePeriodicUpdates(context)
        val allActiveIds = appWidgetManager.getAppWidgetIds(
            android.content.ComponentName(context, PixelWeatherWidgetProvider::class.java)
        ).toList()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = AppDatabase.getDatabase(context)
                database.configDao().pruneOrphanConfigs(allActiveIds)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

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
                val isTimezoneChanged = intent.action == Intent.ACTION_TIMEZONE_CHANGED
                val isRefreshAction = intent.data?.toString()?.contains("refresh") == true
                val shouldForce = isTimezoneChanged || isRefreshAction

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repository = WeatherRepository(context)
                        val database = AppDatabase.getDatabase(context)
                        if (database.locationDao().getLocationCount() == 0) {
                            repository.initializeDefaultDataIfEmpty()
                        }
                        if (shouldForce) {
                            repository.clearCache()
                        }
                        
                        if (isTimezoneChanged) {
                            val locationDao = database.locationDao()
                            val currentSystemTz = java.util.TimeZone.getDefault().id
                            
                            val currentLoc = locationDao.getAllLocationsList().firstOrNull { it.isCurrentLocation }
                            if (currentLoc != null && currentLoc.timezoneId != currentSystemTz) {
                                val updatedLoc = currentLoc.copy(timezoneId = currentSystemTz)
                                locationDao.insertLocation(updatedLoc)
                            }
                        }

                        val appWidgetManager = AppWidgetManager.getInstance(context)
                        val thisWidget = ComponentName(context, PixelWeatherWidgetProvider::class.java)
                        val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
                        for (id in allWidgetIds) {
                            updateAppWidget(context, appWidgetManager, id, forceRefresh = shouldForce)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        try {
                            pendingResult.finish()
                        } catch (_: Exception) {}
                    }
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
            ACTION_TOGGLE_TEMP -> {
                val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val database = AppDatabase.getDatabase(context)
                        val configDao = database.configDao()
                        
                        val targetId = if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && widgetId > 1) widgetId else 1
                        val currentConfig = configDao.getWidgetConfigDirect(targetId)?.toDomain()
                            ?: configDao.getWidgetConfigDirect(1)?.toDomain()?.copy(configId = targetId)
                            ?: com.example.data.model.WidgetCustomization(configId = targetId)
                        
                        val nextUnit = when (currentConfig.temperatureUnit) {
                            TemperatureUnit.CELSIUS -> TemperatureUnit.FAHRENHEIT
                            TemperatureUnit.FAHRENHEIT -> {
                                if (currentConfig.layoutFormat == com.example.data.model.WidgetLayoutFormat.EXPANDED_HERO) {
                                    TemperatureUnit.BOTH
                                } else {
                                    TemperatureUnit.CELSIUS
                                }
                            }
                            TemperatureUnit.BOTH -> TemperatureUnit.CELSIUS
                        }
                        val newConfig = currentConfig.copy(temperatureUnit = nextUnit)
                        configDao.saveWidgetConfig(com.example.data.local.WidgetConfigEntity.fromDomain(newConfig, configId = targetId))
 
                        val appWidgetManager = AppWidgetManager.getInstance(context)
                        val thisWidget = ComponentName(context, PixelWeatherWidgetProvider::class.java)
                        val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
                        for (id in allWidgetIds) {
                            updateAppWidget(context, appWidgetManager, id)
                        }

                        val updateIntent = Intent(ACTION_UPDATE_WIDGET)
                        context.sendBroadcast(updateIntent)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_UPDATE_WIDGET = "com.example.widget.ACTION_UPDATE_WIDGET"
        const val ACTION_NEXT_SECONDARY = "com.example.widget.ACTION_NEXT_SECONDARY"
        const val ACTION_TOGGLE_TEMP = "com.example.widget.ACTION_TOGGLE_TEMP"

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
                            val fallbackClock = Intent(Intent.ACTION_MAIN).apply {
                                addCategory("android.intent.category.APP_CLOCK")
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            if (fallbackClock.resolveActivity(context.packageManager) != null) {
                                PendingIntent.getActivity(
                                    context,
                                    requestCode,
                                    fallbackClock,
                                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                                )
                            } else {
                                appPendingIntent
                            }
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
                TapTarget.TOGGLE_UNIT -> {
                    val toggleIntent = Intent(context, PixelWeatherWidgetProvider::class.java).apply {
                        action = ACTION_TOGGLE_TEMP
                        putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, requestCode)
                        data = android.net.Uri.parse("pixelweather://widget/toggle/$requestCode")
                    }
                    PendingIntent.getBroadcast(
                        context,
                        requestCode,
                        toggleIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
            }
        }

        fun schedulePeriodicUpdates(context: Context) {
            try {
                // Schedule WorkManager periodic sync
                com.example.worker.WeatherWidgetWorker.schedulePeriodicSync(context)

                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
                val intent = Intent(context, PixelWeatherWidgetProvider::class.java).apply {
                    action = ACTION_UPDATE_WIDGET
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    8888,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setInexactRepeating(
                    android.app.AlarmManager.ELAPSED_REALTIME,
                    android.os.SystemClock.elapsedRealtime() + 30 * 60 * 1000,
                    30 * 60 * 1000,
                    pendingIntent
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun cancelPeriodicUpdates(context: Context) {
            try {
                com.example.worker.WeatherWidgetWorker.cancel(context)

                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
                val intent = Intent(context, PixelWeatherWidgetProvider::class.java).apply {
                    action = ACTION_UPDATE_WIDGET
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    8888,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pendingIntent != null) {
                    alarmManager.cancel(pendingIntent)
                    pendingIntent.cancel()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, forceRefresh: Boolean = false) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repository = WeatherRepository(context)
                    val database = AppDatabase.getDatabase(context)
                    var rawLocations = database.locationDao().getAllLocationsList()
                    if (rawLocations.isEmpty()) {
                        repository.initializeDefaultDataIfEmpty()
                        rawLocations = database.locationDao().getAllLocationsList()
                    }
                    val locations = rawLocations.sortedWith(
                        compareByDescending<com.example.data.local.SavedLocationEntity> { it.isCurrentLocation }
                            .thenByDescending { it.isHomeLocation }
                            .thenBy { it.orderIndex }
                            .thenBy { it.id }
                    )
                    var configEntity = database.configDao().getWidgetConfigDirect(appWidgetId)
                    if (configEntity == null) {
                        val defaultCustomization = com.example.data.model.WidgetCustomization(
                            configId = appWidgetId,
                            widgetNickname = "Widget #$appWidgetId"
                        )
                        configEntity = com.example.data.local.WidgetConfigEntity.fromDomain(defaultCustomization, configId = appWidgetId)
                        database.configDao().saveWidgetConfig(configEntity)
                    }
                    val config = configEntity.toDomain()

                    // Sizing measurements from launcher
                    val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                    val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                    val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
                    val is1x1Widget = minWidth < 130 || (minWidth < 150 && minHeight < 130)
                    val layoutFormat = config?.layoutFormat ?: WidgetLayoutFormat.EXPANDED_HERO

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
                    val rawTempUnit = config?.temperatureUnit ?: TemperatureUnit.CELSIUS
                    val tempUnit = if ((is1x1Widget || layoutFormat != WidgetLayoutFormat.EXPANDED_HERO) && rawTempUnit == TemperatureUnit.BOTH) {
                        TemperatureUnit.CELSIUS
                    } else {
                        rawTempUnit
                    }
                    val tempFontWeight = config?.tempFontWeight ?: TempFontWeight.BOLD
                    val clockFontStyle = config?.clockFontStyle ?: ClockFontStyle.PIXEL_SANS

                    // Primary City Data: Check if specific city is assigned to this widget
                    val assignedCity = if ((config?.assignedCityId ?: 0) > 0) {
                        locations.firstOrNull { it.id == config?.assignedCityId }
                    } else null
                    val primaryCityEntity = assignedCity
                        ?: locations.firstOrNull { it.isCurrentLocation }
                        ?: locations.firstOrNull()

                    val domainCity = primaryCityEntity?.toDomain()
                    val weather = domainCity?.let { repository.fetchWeatherAndPollen(it, forceRefresh = forceRefresh) }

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

                    // Base App Intent (Opening the app from this specific widget)
                    val appIntent = Intent(context, MainActivity::class.java).apply {
                        putExtra("EXTRA_SECTION", "main")
                        putExtra("EXTRA_WIDGET_ID", appWidgetId)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        data = android.net.Uri.parse("pixelweather://widget/app/$appWidgetId")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    val appPendingIntent = PendingIntent.getActivity(
                        context,
                        appWidgetId,
                        appIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    // Dedicated Specific Widget Config Intent
                    val settingsIntent = Intent(context, MainActivity::class.java).apply {
                        putExtra("EXTRA_SECTION", "customizer")
                        putExtra("EXTRA_WIDGET_ID", appWidgetId)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        data = android.net.Uri.parse("pixelweather://widget/settings/$appWidgetId")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    val settingsPendingIntent = PendingIntent.getActivity(
                        context,
                        10000 + appWidgetId,
                        settingsIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    // Manual Refresh Broadcast Intent
                    val refreshIntent = Intent(context, PixelWeatherWidgetProvider::class.java).apply {
                        action = ACTION_UPDATE_WIDGET
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        data = android.net.Uri.parse("pixelweather://widget/refresh/$appWidgetId")
                    }
                    val refreshPendingIntent = PendingIntent.getBroadcast(
                        context,
                        30000 + appWidgetId,
                        refreshIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    // Interactive Tap Action PendingIntents
                    val clockTapIntent = createTapPendingIntent(
                        context,
                        config?.tapClockAction ?: TapTarget.SYSTEM_CLOCK,
                        appPendingIntent,
                        refreshPendingIntent,
                        40000 + appWidgetId
                    )

                    val pollenAppIntent = Intent(context, MainActivity::class.java).apply {
                        putExtra("EXTRA_SECTION", "pollen")
                        putExtra("EXTRA_WIDGET_ID", appWidgetId)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        data = android.net.Uri.parse("pixelweather://widget/pollen/$appWidgetId")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    val pollenAppPendingIntent = PendingIntent.getActivity(
                        context,
                        20000 + appWidgetId,
                        pollenAppIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val pollenTapIntent = createTapPendingIntent(
                        context,
                        config?.tapPollenAction ?: TapTarget.OPEN_APP,
                        pollenAppPendingIntent,
                        refreshPendingIntent,
                        50000 + appWidgetId
                    )
                    val weatherTapIntent = createTapPendingIntent(
                        context,
                        config?.tapWeatherAction ?: TapTarget.OPEN_APP,
                        appPendingIntent,
                        refreshPendingIntent,
                        60000 + appWidgetId
                    )

                    // Form Factor & User Layout Format Setting

                    val layoutRes = when {
                        is1x1Widget -> R.layout.widget_pixel_vertical_pill
                        layoutFormat == WidgetLayoutFormat.ANALOG_DIAL -> R.layout.widget_pixel_analog_dial
                        layoutFormat == WidgetLayoutFormat.INLINE_STRIP -> R.layout.widget_pixel_horizontal_bar
                        layoutFormat == WidgetLayoutFormat.FORECAST_3DAY -> R.layout.widget_pixel_forecast_3day
                        layoutFormat == WidgetLayoutFormat.MULTI_CITY -> R.layout.widget_pixel_multi_city
                        layoutFormat == WidgetLayoutFormat.EXPANDED_HERO -> {
                            if (minWidth < 200) {
                                R.layout.widget_pixel_square_compact
                            } else {
                                R.layout.widget_pixel_time_weather
                            }
                        }
                        else -> R.layout.widget_pixel_time_weather
                    }

                    val views = RemoteViews(context.packageName, layoutRes)
                    views.setInt(R.id.widget_background_image, "setImageResource", bgRes)
                    
                    val opacityPercent = config?.opacityPercent ?: 35
                    val alphaValue = (opacityPercent * 255 / 100).coerceIn(0, 255)
                    views.setInt(R.id.widget_background_image, "setImageAlpha", alphaValue)

                    views.setOnClickPendingIntent(R.id.widget_root, appPendingIntent)

                    val primaryCityNameWithPin = if (domainCity != null) {
                        if (domainCity.isCurrentLocation) "${domainCity.name} 📍"
                        else if (domainCity.isHomeLocation) "${domainCity.name} 🏠"
                        else domainCity.name
                    } else "Local 📍"
                    val primaryTimeZoneId = domainCity?.timezoneId ?: java.util.TimeZone.getDefault().id
                    val primaryClockFormat12 = if (clockFormat == ClockFormat.FORMAT_12H) "h:mm a" else "HH:mm"
                    val primaryClockFormat24 = "HH:mm"
                    val primaryDateFormat = "EEE, MMM d"

                    when (layoutRes) {
                        // 0. ANALOG DIAL (Rolex Oyster Style)
                        R.layout.widget_pixel_analog_dial -> {
                            val dialTheme = config?.rolexDialTheme ?: 0
                            val dialBgRes = when (dialTheme) {
                                0 -> R.drawable.bg_rolex_dial_0 // Emerald Submariner
                                1 -> R.drawable.bg_rolex_dial_1 // Onyx Daytona
                                2 -> R.drawable.bg_rolex_dial_2 // Presidential Royal Blue
                                3 -> R.drawable.bg_rolex_dial_3 // Arctic Explorer
                                4 -> R.drawable.bg_rolex_dial_4 // Crimson Cosmograph
                                else -> R.drawable.bg_rolex_dial_0
                            }
                            views.setInt(R.id.widget_dial_bezel, "setBackgroundResource", dialBgRes)

                            val isLightDial = dialTheme == 3
                            val goldColor = if (isLightDial) android.graphics.Color.parseColor("#B45309") else android.graphics.Color.parseColor("#FDE047")
                            val tempColor = if (isLightDial) android.graphics.Color.parseColor("#0F172A") else android.graphics.Color.parseColor("#FFFFFF")
                            val condColor = if (isLightDial) android.graphics.Color.parseColor("#334155") else android.graphics.Color.parseColor("#CBD5E1")
                            val oysterColor = if (isLightDial) android.graphics.Color.parseColor("#64748B") else android.graphics.Color.parseColor("#94A3B8")
                            val pollenColor = if (isLightDial) android.graphics.Color.parseColor("#059669") else android.graphics.Color.parseColor("#34D399")

                            views.setTextColor(R.id.widget_city_text, goldColor)
                            views.setTextColor(R.id.widget_time_clock, goldColor)
                            views.setTextColor(R.id.widget_temp_text, tempColor)
                            views.setTextColor(R.id.widget_condition_text, condColor)
                            views.setTextColor(R.id.widget_oyster_label, oysterColor)
                            views.setTextColor(R.id.widget_pollen_badge, pollenColor)

                            views.setOnClickPendingIntent(R.id.widget_settings_btn, settingsPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_time_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_time_subdial, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_date_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_date_cyclops, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_pollen_badge, pollenTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_city_text, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_temp_text, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_condition_text, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_dial_bottom_block, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_analog_clock, clockTapIntent)

                            val cityNameUpper = (domainCity?.name ?: "LOCAL").uppercase(Locale.getDefault())
                            views.setTextViewText(R.id.widget_city_text, "$cityNameUpper 📍")

                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                views.setString(R.id.widget_analog_clock, "setTimeZone", primaryTimeZoneId)
                                val minDim = minOf(minWidth, minHeight)
                                val bezelSizeDp = (minDim - 12).coerceAtLeast(120)
                                views.setViewLayoutWidth(R.id.widget_dial_bezel, bezelSizeDp.toFloat(), android.util.TypedValue.COMPLEX_UNIT_DIP)
                                views.setViewLayoutHeight(R.id.widget_dial_bezel, bezelSizeDp.toFloat(), android.util.TypedValue.COMPLEX_UNIT_DIP)
                            }

                            views.setString(R.id.widget_time_clock, "setTimeZone", primaryTimeZoneId)
                            views.setCharSequence(R.id.widget_time_clock, "setFormat12Hour", primaryClockFormat12)
                            views.setCharSequence(R.id.widget_time_clock, "setFormat24Hour", primaryClockFormat24)

                            views.setString(R.id.widget_date_clock, "setTimeZone", primaryTimeZoneId)
                            views.setCharSequence(R.id.widget_date_clock, "setFormat12Hour", "d MMM")
                            views.setCharSequence(R.id.widget_date_clock, "setFormat24Hour", "d MMM")

                            views.setTextViewText(R.id.widget_temp_text, styledTempStr)
                            val emoji = if (weather != null && timeResult != null) {
                                TimeWeatherUtils.getWeatherEmoji(weather.weatherCode, timeResult.isDaytime)
                            } else "☀️"
                            val condText = weather?.weatherDescription ?: "Clear Sky"
                            views.setTextViewText(R.id.widget_condition_text, "$emoji $condText")
                            
                            val pollenLabel = if (weather != null) "🌿 Pollen: ${weather.pollen.riskLevel.label}" else "SUPERLATIVE CHRONOMETER"
                            views.setTextViewText(R.id.widget_pollen_badge, pollenLabel)
                        }

                        // 1. VERTICAL PILL
                        R.layout.widget_pixel_vertical_pill -> {
                            val emoji = if (weather != null && timeResult != null) {
                                TimeWeatherUtils.getWeatherEmoji(weather.weatherCode, timeResult.isDaytime)
                            } else "☀️"

                            views.setTextViewText(R.id.widget_pill_emoji, emoji)
                            views.setTextViewText(R.id.widget_pill_temp, styledTempStr)

                            views.setString(R.id.widget_pill_time_clock, "setTimeZone", primaryTimeZoneId)
                            views.setCharSequence(R.id.widget_pill_time_clock, "setFormat12Hour", primaryClockFormat12)
                            views.setCharSequence(R.id.widget_pill_time_clock, "setFormat24Hour", primaryClockFormat24)
                            views.setTextColor(R.id.widget_pill_time_clock, secondaryTextColor)

                            if (minHeight >= 95) {
                                views.setViewVisibility(R.id.widget_pill_time_clock, View.VISIBLE)
                            } else {
                                views.setViewVisibility(R.id.widget_pill_time_clock, View.GONE)
                            }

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
                        R.layout.widget_pixel_horizontal_bar -> {
                            views.setOnClickPendingIntent(R.id.widget_bar_settings_btn, settingsPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_bar_refresh_btn, refreshPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_bar_time_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_bar_date_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_bar_city, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_bar_condition, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_bar_pollen, pollenTapIntent)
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
                            views.setTextViewText(R.id.widget_bar_condition, "$emoji $desc")

                            // Pollen Information (Always visible & tap to open Pollen Radar)
                            val pollenLabel = if (weather != null) {
                                val riskLabel = weather.pollen.riskLevel.label
                                val extra = if (config?.showSunCountdown == true && timeResult != null) {
                                    " · 🌅 " + TimeWeatherUtils.calculateSunCountdown(weather.sunrise, weather.sunset, timeResult.localHour, timeResult.localMinute)
                                } else ""
                                "🌿 Pollen: $riskLabel$extra"
                            } else {
                                "🌿 Pollen: Syncing..."
                            }
                            views.setTextViewText(R.id.widget_bar_pollen, pollenLabel)

                            val pollenColor = if (preset == 3) {
                                android.graphics.Color.parseColor("#FF047857")
                            } else if (weather != null) {
                                weather.pollen.riskLevel.colorHex.toInt()
                            } else {
                                android.graphics.Color.parseColor("#34D399")
                            }
                            views.setTextColor(R.id.widget_bar_pollen, pollenColor)

                            views.setTextViewText(R.id.widget_bar_temp, styledTempStr)

                            views.setTextColor(R.id.widget_bar_time_clock, primaryTextColor)
                            views.setTextColor(R.id.widget_bar_date_clock, secondaryTextColor)
                            views.setTextColor(R.id.widget_bar_city, primaryTextColor)
                            views.setTextColor(R.id.widget_bar_condition, secondaryTextColor)
                            views.setTextColor(R.id.widget_bar_temp, primaryTextColor)
                            views.setInt(R.id.widget_bar_v_divider, "setBackgroundColor", dividerColor)
                        }

                        // 3. SQUARE COMPACT
                        R.layout.widget_pixel_square_compact -> {
                            views.setOnClickPendingIntent(R.id.widget_sq_settings_btn, settingsPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_sq_refresh_btn, refreshPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_sq_time_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_sq_date_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_sq_city, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_sq_temp, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_sq_pollen, pollenTapIntent)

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
                                val secWeather = repository.fetchWeatherAndPollen(secCity, forceRefresh = forceRefresh)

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

                        // 4. 3-DAY FORECAST
                        R.layout.widget_pixel_forecast_3day -> {
                            views.setOnClickPendingIntent(R.id.widget_f3_settings_btn, settingsPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_f3_refresh_btn, refreshPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_f3_time_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_f3_city, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_f3_temp, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_f3_day1_card, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_f3_day2_card, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_f3_day3_card, weatherTapIntent)

                            views.setTextViewText(R.id.widget_f3_city, primaryCityNameWithPin)
                            views.setString(R.id.widget_f3_time_clock, "setTimeZone", primaryTimeZoneId)
                            views.setCharSequence(R.id.widget_f3_time_clock, "setFormat12Hour", primaryClockFormat12)
                            views.setCharSequence(R.id.widget_f3_time_clock, "setFormat24Hour", primaryClockFormat24)

                            views.setTextViewText(R.id.widget_f3_temp, styledTempStr)

                            views.setTextColor(R.id.widget_f3_city, primaryTextColor)
                            views.setTextColor(R.id.widget_f3_dot, secondaryTextColor)
                            views.setTextColor(R.id.widget_f3_time_clock, secondaryTextColor)
                            views.setTextColor(R.id.widget_f3_temp, primaryTextColor)

                            val dailyList = weather?.dailyForecasts ?: emptyList()

                            // Day 1 (Today)
                            val day1 = dailyList.getOrNull(0)
                            val day1Emoji = if (day1 != null) TimeWeatherUtils.getWeatherEmoji(day1.weatherCode, true) else "☀️"
                            val day1Max = if (day1 != null) TimeWeatherUtils.formatTempShort(day1.maxTempC, day1.maxTempF, tempUnit) else "--"
                            val day1Min = if (day1 != null) TimeWeatherUtils.formatTempShort(day1.minTempC, day1.minTempF, tempUnit) else "--"
                            views.setTextViewText(R.id.widget_f3_day1_title, "Today")
                            views.setTextViewText(R.id.widget_f3_day1_icon, day1Emoji)
                            val day1TempsStr = if (tempUnit == TemperatureUnit.BOTH) "$day1Max\n$day1Min" else "$day1Max / $day1Min"
                            views.setTextViewText(R.id.widget_f3_day1_temps, day1TempsStr)
                            views.setTextColor(R.id.widget_f3_day1_title, secondaryTextColor)
                            views.setTextColor(R.id.widget_f3_day1_temps, primaryTextColor)

                            // Day 2
                            val day2 = dailyList.getOrNull(1)
                            val day2Title = day2?.dayName ?: "Day 2"
                            val day2Emoji = if (day2 != null) TimeWeatherUtils.getWeatherEmoji(day2.weatherCode, true) else "⛅"
                            val day2Max = if (day2 != null) TimeWeatherUtils.formatTempShort(day2.maxTempC, day2.maxTempF, tempUnit) else "--"
                            val day2Min = if (day2 != null) TimeWeatherUtils.formatTempShort(day2.minTempC, day2.minTempF, tempUnit) else "--"
                            views.setTextViewText(R.id.widget_f3_day2_title, day2Title)
                            views.setTextViewText(R.id.widget_f3_day2_icon, day2Emoji)
                            val day2TempsStr = if (tempUnit == TemperatureUnit.BOTH) "$day2Max\n$day2Min" else "$day2Max / $day2Min"
                            views.setTextViewText(R.id.widget_f3_day2_temps, day2TempsStr)
                            views.setTextColor(R.id.widget_f3_day2_title, secondaryTextColor)
                            views.setTextColor(R.id.widget_f3_day2_temps, primaryTextColor)

                            // Day 3
                            val day3 = dailyList.getOrNull(2)
                            val day3Title = day3?.dayName ?: "Day 3"
                            val day3Emoji = if (day3 != null) TimeWeatherUtils.getWeatherEmoji(day3.weatherCode, true) else "🌧️"
                            val day3Max = if (day3 != null) TimeWeatherUtils.formatTempShort(day3.maxTempC, day3.maxTempF, tempUnit) else "--"
                            val day3Min = if (day3 != null) TimeWeatherUtils.formatTempShort(day3.minTempC, day3.minTempF, tempUnit) else "--"
                            views.setTextViewText(R.id.widget_f3_day3_title, day3Title)
                            views.setTextViewText(R.id.widget_f3_day3_icon, day3Emoji)
                            val day3TempsStr = if (tempUnit == TemperatureUnit.BOTH) "$day3Max\n$day3Min" else "$day3Max / $day3Min"
                            views.setTextViewText(R.id.widget_f3_day3_temps, day3TempsStr)
                            views.setTextColor(R.id.widget_f3_day3_title, secondaryTextColor)
                            views.setTextColor(R.id.widget_f3_day3_temps, primaryTextColor)
                        }

                        // 4. MULTI-CITY LIST WIDGET
                        R.layout.widget_pixel_multi_city -> {
                            views.setOnClickPendingIntent(R.id.widget_mc_settings_btn, settingsPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_mc_refresh_btn, refreshPendingIntent)

                            views.setTextColor(R.id.widget_mc_title, primaryTextColor)

                            // Hide both containers and rows/cols initially
                            views.setViewVisibility(R.id.widget_mc_vertical_container, View.GONE)
                            views.setViewVisibility(R.id.widget_mc_horizontal_container, View.GONE)
                            views.setViewVisibility(R.id.widget_mc_placeholder, View.GONE)

                            if (locations.isEmpty()) {
                                views.setViewVisibility(R.id.widget_mc_vertical_container, View.VISIBLE)
                                views.setViewVisibility(R.id.widget_mc_placeholder, View.VISIBLE)
                                views.setTextColor(R.id.widget_mc_placeholder, mutedTextColor)
                            } else {
                                val isHorizontalLayout = minHeight < 110 || (minWidth >= minHeight * 1.5)

                                if (isHorizontalLayout) {
                                    views.setViewVisibility(R.id.widget_mc_horizontal_container, View.VISIBLE)

                                    // Hide all columns initially
                                    views.setViewVisibility(R.id.widget_mc_col_1, View.GONE)
                                    views.setViewVisibility(R.id.widget_mc_col_2, View.GONE)
                                    views.setViewVisibility(R.id.widget_mc_col_3, View.GONE)

                                    val citiesToShow = locations.take(3)
                                    for (i in citiesToShow.indices) {
                                        val cityEntity = citiesToShow[i]
                                        val city = cityEntity.toDomain()
                                        val cityWeather = repository.fetchWeatherAndPollen(city, forceRefresh = forceRefresh)
                                        val cityTime = TimeWeatherUtils.getFormattedTimeForZone(
                                            timezoneId = city.timezoneId,
                                            clockFormat = clockFormat,
                                            currentInstant = java.time.Instant.now()
                                        )

                                        val colId = when (i) {
                                            0 -> R.id.widget_mc_col_1
                                            1 -> R.id.widget_mc_col_2
                                            else -> R.id.widget_mc_col_3
                                        }
                                        val cityNameId = when (i) {
                                            0 -> R.id.widget_mc_col_city_1
                                            1 -> R.id.widget_mc_col_city_2
                                            else -> R.id.widget_mc_col_city_3
                                        }
                                        val timeClockId = when (i) {
                                            0 -> R.id.widget_mc_col_time_1
                                            1 -> R.id.widget_mc_col_time_2
                                            else -> R.id.widget_mc_col_time_3
                                        }
                                        val emojiId = when (i) {
                                            0 -> R.id.widget_mc_col_emoji_1
                                            1 -> R.id.widget_mc_col_emoji_2
                                            else -> R.id.widget_mc_col_emoji_3
                                        }
                                        val tempId = when (i) {
                                            0 -> R.id.widget_mc_col_temp_1
                                            1 -> R.id.widget_mc_col_temp_2
                                            else -> R.id.widget_mc_col_temp_3
                                        }

                                        views.setViewVisibility(colId, View.VISIBLE)

                                        val nameWithPin = if (city.isCurrentLocation) "${city.name} 📍" else if (city.isHomeLocation) "${city.name} 🏠" else city.name
                                        views.setTextViewText(cityNameId, nameWithPin)
                                        views.setTextColor(cityNameId, primaryTextColor)

                                        views.setTextViewText(timeClockId, cityTime.timeString)
                                        views.setTextColor(timeClockId, mutedTextColor)

                                        val emoji = TimeWeatherUtils.getWeatherEmoji(cityWeather.weatherCode, cityWeather.isDay)
                                        views.setTextViewText(emojiId, emoji)

                                        val tempStr = TimeWeatherUtils.formatTemperature(
                                            tempC = cityWeather.temperatureCelsius,
                                            tempF = cityWeather.temperatureFahrenheit,
                                            unit = tempUnit
                                        )
                                        views.setTextViewText(tempId, formatTempCharSequence(tempStr, tempFontWeight))
                                        views.setTextColor(tempId, primaryTextColor)

                                        val cityAppIntent = Intent(context, MainActivity::class.java).apply {
                                            putExtra("EXTRA_SECTION", "weather")
                                            putExtra("EXTRA_CITY_ID", city.id)
                                            data = android.net.Uri.parse("pixelweather://widget/city/$appWidgetId/${city.id}")
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                        }
                                        val cityPendingIntent = PendingIntent.getActivity(
                                            context,
                                            70000 + appWidgetId + city.id.toInt(),
                                            cityAppIntent,
                                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                                        )
                                        views.setOnClickPendingIntent(colId, cityPendingIntent)
                                    }
                                } else {
                                    views.setViewVisibility(R.id.widget_mc_vertical_container, View.VISIBLE)

                                    // Hide all rows initially
                                    views.setViewVisibility(R.id.widget_mc_row_1, View.GONE)
                                    views.setViewVisibility(R.id.widget_mc_divider_1, View.GONE)
                                    views.setViewVisibility(R.id.widget_mc_row_2, View.GONE)
                                    views.setViewVisibility(R.id.widget_mc_divider_2, View.GONE)
                                    views.setViewVisibility(R.id.widget_mc_row_3, View.GONE)
                                    views.setViewVisibility(R.id.widget_mc_divider_3, View.GONE)
                                    views.setViewVisibility(R.id.widget_mc_row_4, View.GONE)
                                    views.setViewVisibility(R.id.widget_mc_divider_4, View.GONE)
                                    views.setViewVisibility(R.id.widget_mc_row_5, View.GONE)

                                    val maxRows = when {
                                        minHeight < 110 -> 2
                                        minHeight < 150 -> 3
                                        minHeight < 200 -> 4
                                        else -> 5
                                    }
                                    val citiesToShow = locations.take(maxRows)

                                    for (i in citiesToShow.indices) {
                                        val cityEntity = citiesToShow[i]
                                        val city = cityEntity.toDomain()
                                        val cityWeather = repository.fetchWeatherAndPollen(city, forceRefresh = forceRefresh)
                                        val cityTime = TimeWeatherUtils.getFormattedTimeForZone(
                                            timezoneId = city.timezoneId,
                                            clockFormat = clockFormat,
                                            currentInstant = java.time.Instant.now()
                                        )

                                        val rowId = when (i) {
                                            0 -> R.id.widget_mc_row_1
                                            1 -> R.id.widget_mc_row_2
                                            2 -> R.id.widget_mc_row_3
                                            3 -> R.id.widget_mc_row_4
                                            else -> R.id.widget_mc_row_5
                                        }
                                        val dividerId = when (i) {
                                            0 -> R.id.widget_mc_divider_1
                                            1 -> R.id.widget_mc_divider_2
                                            2 -> R.id.widget_mc_divider_3
                                            3 -> R.id.widget_mc_divider_4
                                            else -> 0
                                        }
                                        val cityNameId = when (i) {
                                            0 -> R.id.widget_mc_city_1
                                            1 -> R.id.widget_mc_city_2
                                            2 -> R.id.widget_mc_city_3
                                            3 -> R.id.widget_mc_city_4
                                            else -> R.id.widget_mc_city_5
                                        }
                                        val timeClockId = when (i) {
                                            0 -> R.id.widget_mc_time_1
                                            1 -> R.id.widget_mc_time_2
                                            2 -> R.id.widget_mc_time_3
                                            3 -> R.id.widget_mc_time_4
                                            else -> R.id.widget_mc_time_5
                                        }
                                        val emojiId = when (i) {
                                            0 -> R.id.widget_mc_emoji_1
                                            1 -> R.id.widget_mc_emoji_2
                                            2 -> R.id.widget_mc_emoji_3
                                            3 -> R.id.widget_mc_emoji_4
                                            else -> R.id.widget_mc_emoji_5
                                        }
                                        val tempId = when (i) {
                                            0 -> R.id.widget_mc_temp_1
                                            1 -> R.id.widget_mc_temp_2
                                            2 -> R.id.widget_mc_temp_3
                                            3 -> R.id.widget_mc_temp_4
                                            else -> R.id.widget_mc_temp_5
                                        }

                                        views.setViewVisibility(rowId, View.VISIBLE)
                                        if (dividerId != 0 && i < citiesToShow.size - 1) {
                                            views.setViewVisibility(dividerId, View.VISIBLE)
                                            views.setInt(dividerId, "setBackgroundColor", dividerColor)
                                        }

                                        val nameWithPin = if (city.isCurrentLocation) "${city.name} 📍" else if (city.isHomeLocation) "${city.name} 🏠" else city.name
                                        views.setTextViewText(cityNameId, nameWithPin)
                                        views.setTextColor(cityNameId, primaryTextColor)

                                        val offsetId = when (i) {
                                            0 -> R.id.widget_mc_offset_1
                                            1 -> R.id.widget_mc_offset_2
                                            2 -> R.id.widget_mc_offset_3
                                            3 -> R.id.widget_mc_offset_4
                                            else -> R.id.widget_mc_offset_5
                                        }
                                        views.setTextViewText(offsetId, cityTime.offsetString)
                                        views.setTextColor(offsetId, mutedTextColor)

                                        views.setTextViewText(timeClockId, if (cityTime.amPmString.isNotEmpty()) "${cityTime.timeString} ${cityTime.amPmString}" else cityTime.timeString)
                                        views.setTextColor(timeClockId, primaryTextColor)

                                        val emoji = TimeWeatherUtils.getWeatherEmoji(cityWeather.weatherCode, cityWeather.isDay)
                                        views.setTextViewText(emojiId, emoji)

                                        val tempStr = TimeWeatherUtils.formatTemperature(
                                            tempC = cityWeather.temperatureCelsius,
                                            tempF = cityWeather.temperatureFahrenheit,
                                            unit = tempUnit
                                        )
                                        views.setTextViewText(tempId, formatTempCharSequence(tempStr, tempFontWeight))
                                        views.setTextColor(tempId, primaryTextColor)

                                        val cityAppIntent = Intent(context, MainActivity::class.java).apply {
                                            putExtra("EXTRA_SECTION", "weather")
                                            putExtra("EXTRA_CITY_ID", city.id)
                                            data = android.net.Uri.parse("pixelweather://widget/city/$appWidgetId/${city.id}")
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                        }
                                        val cityPendingIntent = PendingIntent.getActivity(
                                            context,
                                            70000 + appWidgetId + city.id.toInt(),
                                            cityAppIntent,
                                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                                        )
                                        views.setOnClickPendingIntent(rowId, cityPendingIntent)
                                    }
                                }
                            }
                        }

                        // 5. FULL EXPANDED WIDGET (Hero Card)
                        else -> {
                            views.setOnClickPendingIntent(R.id.widget_settings_btn, settingsPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)
                            views.setOnClickPendingIntent(R.id.widget_time_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_date_clock, clockTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_city_text, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_temp_container, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_temp_text, weatherTapIntent)
                            views.setOnClickPendingIntent(R.id.widget_pollen_badge, pollenTapIntent)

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
                                 views.setTextViewText(R.id.widget_humidity_text, "💧 Humidity: ${weather.humidity}%")
                                 views.setTextColor(R.id.widget_humidity_text, secondaryTextColor)

                                val windSpeedFormatted = if (tempUnit == TemperatureUnit.FAHRENHEIT) {
                                    "${Math.round(weather.windSpeedKmh * 0.621371f)} mph"
                                } else {
                                    "${Math.round(weather.windSpeedKmh)} km/h"
                                }

                                val complicationSummary = if (config?.showSunCountdown == true) {
                                    val sunStr = TimeWeatherUtils.calculateSunCountdown(weather.sunrise, weather.sunset, timeResult.localHour, timeResult.localMinute)
                                    "🌅 $sunStr  ·  💨 $windSpeedFormatted  ·  UV ${Math.round(weather.uvIndex)}"
                                } else {
                                    "💨 $windSpeedFormatted  ·  UV ${Math.round(weather.uvIndex)}"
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
                                        val secWeather = repository.fetchWeatherAndPollen(secondaryCity, forceRefresh = forceRefresh)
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
