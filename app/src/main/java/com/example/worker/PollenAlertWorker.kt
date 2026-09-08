package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.model.AllergyLocationScope
import com.example.data.model.TimezoneCity
import com.example.data.repository.WeatherRepository
import com.example.util.PollenNotificationManager
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class PollenAlertWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(context)
        val allergyConfigEntity = database.allergyDao().getAllergyConfigDirect()
        val allergyConfig = allergyConfigEntity?.toDomain() ?: return Result.success()

        if (!allergyConfig.pollenAlertEnabled && !allergyConfig.enabled) {
            return Result.success()
        }

        val repository = WeatherRepository(context)
        val savedLocations = database.locationDao().getAllLocationsList()
        if (savedLocations.isEmpty()) {
            return Result.success()
        }

        val todayDate = LocalDate.now().toString()
        val homeCity = savedLocations.firstOrNull { it.isHomeLocation }?.toDomain()
            ?: savedLocations.firstOrNull { it.name.contains("Dallas", ignoreCase = true) }?.toDomain()
        val currentCity = savedLocations.firstOrNull { it.isCurrentLocation }?.toDomain()
            ?: savedLocations.firstOrNull()?.toDomain()

        val citiesToCheck = mutableListOf<TimezoneCity>()

        when (allergyConfig.locationScope) {
            AllergyLocationScope.BOTH -> {
                homeCity?.let { citiesToCheck.add(it) }
                if (currentCity != null && currentCity.id != homeCity?.id) {
                    citiesToCheck.add(currentCity)
                }
            }
            AllergyLocationScope.HOME_ONLY -> {
                homeCity?.let { citiesToCheck.add(it) }
            }
            AllergyLocationScope.CURRENT_ONLY -> {
                currentCity?.let { citiesToCheck.add(it) }
            }
        }

        val lastNotified = allergyConfigEntity.lastPollenNotifiedDate.ifEmpty { allergyConfigEntity.lastNotifiedDate }

        for (city in citiesToCheck) {
            try {
                val weather = repository.fetchWeatherAndPollen(city, forceRefresh = true)
                val pollen = weather.pollen

                if (lastNotified != todayDate) {
                    PollenNotificationManager.showMorningPollenNotification(
                        context = context,
                        city = city,
                        pollen = pollen,
                        customMedication = allergyConfig.customMedicationNote
                    )

                    database.allergyDao().updateLastPollenNotified(todayDate, city.name)
                }
            } catch (_: Exception) {
                // Ignore network errors in background loop
            }
        }

        // Re-anchor schedule for tomorrow to prevent WorkManager execution drift
        scheduleDailyCheck(context, allergyConfig.pollenAlertHour, allergyConfig.pollenAlertMinute)

        return Result.success()
    }

    companion object {
        const val WORK_NAME = "daily_pollen_alert_worker"

        fun scheduleDailyCheck(context: Context, hour: Int = 7, minute: Int = 0) {
            val now = LocalDateTime.now()
            var targetTime = now.with(LocalTime.of(hour, minute, 0)).withNano(0)

            if (!now.isBefore(targetTime)) {
                targetTime = targetTime.plusDays(1)
            }

            val initialDelayMillis = Duration.between(now, targetTime).toMillis().coerceAtLeast(1000)

            val workRequest = PeriodicWorkRequestBuilder<PollenAlertWorker>(
                24, TimeUnit.HOURS,
                15, TimeUnit.MINUTES // Flex interval
            )
                .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                workRequest
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
