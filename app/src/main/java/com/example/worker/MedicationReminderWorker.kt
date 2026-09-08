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
                val medicationName = allergyConfig.customMedicationNote.ifBlank { "Antihistamine" }

                val lastNotified = allergyConfigEntity.lastMedicationNotifiedDate
                if (lastNotified != todayDate) {
                    PollenNotificationManager.showMedicationReminderNotification(
                        context = context,
                        city = primaryCity,
                        pollen = weather.pollen,
                        customMedication = medicationName
                    )

                    database.allergyDao().updateLastMedicationNotified(todayDate)
                }
            } catch (_: Exception) {
                // Ignore network errors
            }
        }

        // Re-anchor schedule for tomorrow to prevent WorkManager execution drift
        val medHour = if (allergyConfig.medicationHour > 0 || allergyConfig.medicationMinute > 0) allergyConfig.medicationHour else 8
        scheduleDailyCheck(context, medHour, allergyConfig.medicationMinute)

        return Result.success()
    }

    companion object {
        const val WORK_NAME = "daily_medication_reminder_worker"
        const val SNOOZE_WORK_NAME = "snooze_medication_reminder_worker"

        fun scheduleDailyCheck(context: Context, hour: Int = 8, minute: Int = 0) {
            val now = LocalDateTime.now()
            var targetTime = now.with(LocalTime.of(hour, minute, 0)).withNano(0)

            if (!now.isBefore(targetTime)) {
                targetTime = targetTime.plusDays(1)
            }

            val initialDelayMillis = Duration.between(now, targetTime).toMillis().coerceAtLeast(1000)

            val workRequest = PeriodicWorkRequestBuilder<MedicationReminderWorker>(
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
