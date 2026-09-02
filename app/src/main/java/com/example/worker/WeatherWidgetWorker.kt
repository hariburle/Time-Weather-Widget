package com.example.worker

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.repository.WeatherRepository
import com.example.widget.PixelWeatherWidgetProvider
import java.util.concurrent.TimeUnit

class WeatherWidgetWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val repository = WeatherRepository(context)
            val database = AppDatabase.getDatabase(context)

            if (database.locationDao().getLocationCount() == 0) {
                repository.initializeDefaultDataIfEmpty()
            }

            val locations = database.locationDao().getAllLocationsList()
            if (locations.isNotEmpty()) {
                // Fetch fresh weather for all saved locations and persist to disk
                for (loc in locations) {
                    try {
                        repository.fetchWeatherAndPollen(loc.toDomain(), forceRefresh = true)
                    } catch (_: Exception) {}
                }
            }

            // Trigger update on all widget instances
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, PixelWeatherWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (id in allWidgetIds) {
                PixelWeatherWidgetProvider.updateAppWidget(context, appWidgetManager, id, forceRefresh = false)
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "pixel_weather_widget_sync"

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<WeatherWidgetWorker>(
                15, TimeUnit.MINUTES,
                5, TimeUnit.MINUTES // 5-minute flex window
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
