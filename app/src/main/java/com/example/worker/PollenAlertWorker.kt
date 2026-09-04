package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.model.AllergyLocationScope
import com.example.data.model.AllergySensitivity
import com.example.data.model.PollenRiskLevel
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

        val threshold = allergyConfig.sensitivity.minRiskLevel

        for (city in citiesToCheck) {
            try {
                val weather = repository.fetchWeatherAndPollen(city, forceRefresh = true)
                val pollen = weather.pollen

                val shouldNotify = isRiskElevated(pollen.riskLevel, threshold) ||
                        isDallasSeasonalPeak(city, pollen)

                val lastNotified = allergyConfigEntity.lastPollenNotifiedDate.ifEmpty { allergyConfigEntity.lastNotifiedDate }
                if (shouldNotify && lastNotified != todayDate) {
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

        return Result.success()
    }

    private fun isRiskElevated(risk: PollenRiskLevel, threshold: PollenRiskLevel): Boolean {
        return risk.ordinal >= threshold.ordinal
    }

    private fun isDallasSeasonalPeak(city: TimezoneCity, pollen: com.example.data.model.PollenInfo): Boolean {
        if (!city.name.contains("Dallas", ignoreCase = true)) return false
        val month = LocalDate.now().monthValue
        // September Ragweed or February Mountain Cedar spikes
        return (month in 8..10 && pollen.ragweedPollen > 20f) ||
                ((month == 1 || month == 2 || month == 12) && pollen.treePollen > 20f)
    }

    companion object {
        const val WORK_NAME = "daily_pollen_alert_worker"

        fun scheduleDailyCheck(context: Context, hour: Int = 7, minute: Int = 0) {
            val now = LocalDateTime.now()
            var targetTime = now.with(LocalTime.of(hour, minute, 0))
            if (now.isAfter(targetTime)) {
                targetTime = targetTime.plusDays(1)
            }

            val initialDelayMinutes = Duration.between(now, targetTime).toMinutes().coerceAtLeast(1)

            val workRequest = PeriodicWorkRequestBuilder<PollenAlertWorker>(
                24, TimeUnit.HOURS,
                15, TimeUnit.MINUTES // Flex interval
            )
                .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
