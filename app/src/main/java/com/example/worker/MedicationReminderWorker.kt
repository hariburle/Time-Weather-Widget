package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.repository.WeatherRepository
import com.example.util.PollenNotificationManager
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class MedicationReminderWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(context)
        val todayDate = LocalDate.now().toString()
        val allergyConfigEntity = database.allergyDao().getAllergyConfigDirect()
        val allergyConfig = allergyConfigEntity?.toDomain(todayDate) ?: return Result.success()

        // If medication reminder is disabled or already taken today, do not notify
        if (!allergyConfig.medicationReminderEnabled && !allergyConfig.notifyAntihistamine) {
            return Result.success()
        }

        if (allergyConfig.medicationTakenToday) {
            return Result.success()
        }

        val repository = WeatherRepository(context)
        val savedLocations = database.locationDao().getAllLocationsList()
        val primaryCity = savedLocations.firstOrNull { it.isCurrentLocation }?.toDomain()
            ?: savedLocations.firstOrNull { it.isHomeLocation }?.toDomain()
            ?: savedLocations.firstOrNull()?.toDomain()

        if (primaryCity != null) {
            try {
                val weather = repository.fetchWeatherAndPollen(primaryCity, forceRefresh = false)

                // USER REQUIREMENT: Only remind when pollen risk is above (or equal to) the configured threshold
                val threshold = allergyConfig.sensitivity.minRiskLevel
                val pollenRisk = weather.pollen.riskLevel
                if (pollenRisk.ordinal < threshold.ordinal) {
                    // Pollen level is below configured threshold, so do not remind of medication!
                    return Result.success()
                }

                val medicationName = allergyConfig.customMedicationNote.ifBlank { "Antihistamine" }

                PollenNotificationManager.showMedicationReminderNotification(
                    context = context,
                    city = primaryCity,
                    pollen = weather.pollen,
                    customMedication = medicationName
                )

                database.allergyDao().updateLastMedicationNotified(todayDate)
            } catch (_: Exception) {
                // Ignore network errors
            }
        }

        return Result.success()
    }

    companion object {
        const val WORK_NAME = "daily_medication_reminder_worker"
        const val SNOOZE_WORK_NAME = "snooze_medication_reminder_worker"

        fun scheduleDailyCheck(context: Context, hour: Int = 8, minute: Int = 0) {
            val now = LocalDateTime.now()
            var targetTime = now.with(LocalTime.of(hour, minute, 0))
            if (now.isAfter(targetTime)) {
                targetTime = targetTime.plusDays(1)
            }

            val initialDelayMinutes = Duration.between(now, targetTime).toMinutes().coerceAtLeast(1)

            val workRequest = PeriodicWorkRequestBuilder<MedicationReminderWorker>(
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

        fun scheduleSnooze(context: Context, minutes: Long = 30) {
            val workRequest = OneTimeWorkRequestBuilder<MedicationReminderWorker>()
                .setInitialDelay(minutes, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                SNOOZE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            WorkManager.getInstance(context).cancelUniqueWork(SNOOZE_WORK_NAME)
        }
    }
}
