package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.PollenInfo
import com.example.data.model.TimezoneCity
import java.time.LocalDate

object PollenNotificationManager {

    const val CHANNEL_POLLEN_ID = "pollen_level_alerts"
    const val CHANNEL_MEDICATION_ID = "medication_reminders"
    const val NOTIFICATION_ID_POLLEN = 1001
    const val NOTIFICATION_ID_MEDICATION = 2001

    const val ACTION_MARK_MEDICATION_TAKEN = "com.example.ACTION_MARK_MEDICATION_TAKEN"
    const val ACTION_SNOOZE_MEDICATION = "com.example.ACTION_SNOOZE_MEDICATION"
    const val EXTRA_LOCATION_NAME = "extra_location_name"
    const val EXTRA_MEDICATION_NAME = "extra_medication_name"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Morning Pollen Level Alerts Channel
            val pollenChannelName = "Morning Pollen Forecast & Alerts"
            val pollenDescription = "Daily morning notifications regarding elevated pollen levels, dominant allergens, and AQI"
            val pollenChannel = NotificationChannel(CHANNEL_POLLEN_ID, pollenChannelName, NotificationManager.IMPORTANCE_HIGH).apply {
                description = pollenDescription
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(pollenChannel)

            // Medication Reminder Channel
            val medChannelName = "Daily Medication Reminders"
            val medDescription = "Scheduled reminders to take your daily antihistamine or prescribed allergy medication"
            val medChannel = NotificationChannel(CHANNEL_MEDICATION_ID, medChannelName, NotificationManager.IMPORTANCE_HIGH).apply {
                description = medDescription
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(medChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun generateAllergyAdvice(
        city: TimezoneCity,
        pollen: PollenInfo,
        customMedication: String = "Antihistamine"
    ): Pair<String, String> {
        val month = LocalDate.now().monthValue
        val isDallas = city.name.contains("Dallas", ignoreCase = true)
        val isHome = city.isHomeLocation

        val locationPrefix = if (isHome) "Home (${city.name})" else city.name

        // Seasonal intelligence
        val title: String
        val body: String

        if (isDallas && month in 8..10) {
            // Dallas September Fall Ragweed peak
            title = "🌿 High Fall Ragweed in $locationPrefix"
            body = "Ragweed is elevated (${pollen.ragweedPollen.toInt()} µg/m³). Peak pollen levels occur this morning. Keep windows closed."
        } else if (isDallas && (month == 1 || month == 2 || month == 12)) {
            // Dallas February Winter Mountain Cedar peak
            title = "🌲 High Winter Cedar in $locationPrefix"
            body = "Mountain Cedar tree pollen is surging (${pollen.treePollen.toInt()} µg/m³). Take precautions before morning outdoor exposure."
        } else {
            // General / Visiting location
            val dominant = pollen.dominantPollen
            title = "🌿 Morning Pollen: $dominant in $locationPrefix"
            body = "${pollen.riskLevel.label} allergy risk today ($dominant count is elevated). AQI is ${pollen.usAqi}."
        }

        return Pair(title, body)
    }

    /**
     * 1. Morning Pollen Level Notification
     * Alerts the user about today's pollen forecast, dominant allergens, and air quality.
     */
    fun showMorningPollenNotification(
        context: Context,
        city: TimezoneCity,
        pollen: PollenInfo,
        customMedication: String = "Antihistamine",
        isTest: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return

        createNotificationChannels(context)

        val (adviceTitle, body) = generateAllergyAdvice(city, pollen, customMedication)
        val finalTitle = if (isTest) "[Morning Pollen Test] $adviceTitle" else adviceTitle

        // Tap Intent -> Opens MainScreen to Pollen tab
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "pollen")
            putExtra("selected_city_id", city.id)
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            (city.id.toInt() * 10) + 1,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action: Mark Meds Taken
        val markTakenIntent = Intent(ACTION_MARK_MEDICATION_TAKEN).apply {
            setPackage(context.packageName)
            putExtra(EXTRA_LOCATION_NAME, city.name)
            putExtra(EXTRA_MEDICATION_NAME, customMedication)
        }
        val markTakenPendingIntent = PendingIntent.getBroadcast(
            context,
            2001,
            markTakenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bigText = "$body\n\n" +
                "📍 Location: ${city.name}\n" +
                "🍃 Dominant: ${pollen.dominantPollen} (Risk: ${pollen.riskLevel.label})\n" +
                "💨 Air Quality AQI: ${pollen.usAqi} (PM2.5: ${pollen.pm25})\n" +
                "🌲 Tree: ${pollen.treePollen.toInt()} µg/m³ | 🌾 Grass: ${pollen.grassPollen.toInt()} µg/m³ | 🍂 Ragweed: ${pollen.ragweedPollen.toInt()} µg/m³\n" +
                "💡 ${pollen.riskLevel.advice}"

        val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_POLLEN_ID)
            .setSmallIcon(R.drawable.ic_pollen_notification)
            .setContentTitle(finalTitle)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                R.drawable.ic_widget_refresh,
                "📊 View Pollen Radar",
                openAppPendingIntent
            )
            .addAction(
                R.drawable.ic_pollen_notification,
                "💊 Meds Taken",
                markTakenPendingIntent
            )

        try {
            NotificationManagerCompat.from(context).notify(
                NOTIFICATION_ID_POLLEN + city.id.toInt(),
                notificationBuilder.build()
            )
        } catch (_: SecurityException) {
            // Permission not granted
        }
    }

    /**
     * 2. Dedicated Medication Reminder Notification
     * Explicit reminder to take daily allergy meds / antihistamine.
     */
    fun showMedicationReminderNotification(
        context: Context,
        city: TimezoneCity,
        pollen: PollenInfo,
        customMedication: String = "Antihistamine",
        isTest: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return

        createNotificationChannels(context)

        val medicationLabel = customMedication.ifBlank { "Antihistamine" }
        val title = if (isTest) "[Med Reminder Test] 💊 Time to take your $medicationLabel" else "💊 Time to take your $medicationLabel"
        val body = "Daily medication reminder for ${city.name}. Protect yourself against ${pollen.dominantPollen.lowercase()} today."

        // Tap Intent -> Opens MainScreen
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "pollen")
            putExtra("selected_city_id", city.id)
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            3001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action: Mark Taken
        val markTakenIntent = Intent(ACTION_MARK_MEDICATION_TAKEN).apply {
            setPackage(context.packageName)
            putExtra(EXTRA_LOCATION_NAME, city.name)
            putExtra(EXTRA_MEDICATION_NAME, medicationLabel)
        }
        val markTakenPendingIntent = PendingIntent.getBroadcast(
            context,
            3002,
            markTakenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action: Snooze 30 min
        val snoozeIntent = Intent(ACTION_SNOOZE_MEDICATION).apply {
            setPackage(context.packageName)
            putExtra(EXTRA_LOCATION_NAME, city.name)
            putExtra(EXTRA_MEDICATION_NAME, medicationLabel)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            3003,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bigText = "💊 Daily Dose: $medicationLabel\n" +
                "📍 Location: ${city.name}\n" +
                "🍃 Today's Allergen Level: ${pollen.riskLevel.label} (${pollen.dominantPollen})\n\n" +
                "Taking your medication before morning pollen peaks helps block histamine receptors and prevent sneezing, congestion, & itchy eyes."

        val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_MEDICATION_ID)
            .setSmallIcon(R.drawable.ic_pollen_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                R.drawable.ic_pollen_notification,
                "✓ Mark as Taken",
                markTakenPendingIntent
            )
            .addAction(
                R.drawable.ic_widget_settings,
                "⏰ Snooze 30m",
                snoozePendingIntent
            )

        try {
            NotificationManagerCompat.from(context).notify(
                NOTIFICATION_ID_MEDICATION,
                notificationBuilder.build()
            )
        } catch (_: SecurityException) {
            // Permission not granted
        }
    }

    // Backwards-compatible alias for existing calls
    fun showPollenAlertNotification(
        context: Context,
        city: TimezoneCity,
        pollen: PollenInfo,
        customMedication: String = "Antihistamine",
        isTest: Boolean = false
    ) {
        showMorningPollenNotification(context, city, pollen, customMedication, isTest)
    }

    fun dismissMedicationNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_MEDICATION)
    }

    fun dismissPollenNotification(context: Context, cityId: Long = 0) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_POLLEN + cityId.toInt())
    }

    fun dismissNotification(context: Context, notificationId: Int = NOTIFICATION_ID_POLLEN) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    fun createNotificationChannel(context: Context) {
        createNotificationChannels(context)
    }
}
