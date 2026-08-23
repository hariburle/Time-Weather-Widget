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
import com.example.data.model.PollenRiskLevel
import com.example.data.model.TimezoneCity
import java.time.LocalDate

object PollenNotificationManager {

    const val CHANNEL_ID = "pollen_allergy_alerts"
    const val NOTIFICATION_ID_POLLEN = 1001
    const val ACTION_MARK_MEDICATION_TAKEN = "com.example.ACTION_MARK_MEDICATION_TAKEN"
    const val EXTRA_LOCATION_NAME = "extra_location_name"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Pollen & Seasonal Allergy Alerts"
            val descriptionText = "Daily morning high pollen notifications and antihistamine reminders"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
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
            body = "Ragweed is elevated (${pollen.ragweedPollen.toInt()} µg/m³). Take your $customMedication before heading out to prevent sneezing & congestion."
        } else if (isDallas && (month == 1 || month == 2 || month == 12)) {
            // Dallas February Winter Mountain Cedar peak
            title = "🌲 High Winter Cedar in $locationPrefix"
            body = "Mountain Cedar tree pollen is surging (${pollen.treePollen.toInt()} µg/m³). Take your $customMedication and keep windows closed."
        } else {
            // General / Visiting location
            val dominant = pollen.dominantPollen
            title = "🌿 High $dominant in $locationPrefix"
            body = "${pollen.riskLevel.label} allergy risk today ($dominant count is elevated). Take your $customMedication to stay symptom-free!"
        }

        return Pair(title, body)
    }

    fun showPollenAlertNotification(
        context: Context,
        city: TimezoneCity,
        pollen: PollenInfo,
        customMedication: String = "Antihistamine",
        isTest: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return

        createNotificationChannel(context)

        val (title, body) = generateAllergyAdvice(city, pollen, customMedication)
        val finalTitle = if (isTest) "[Test Alert] $title" else title

        // Main Tap Intent -> Opens MainScreen to Pollen tab
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "pollen")
            putExtra("selected_city_id", city.id)
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            city.id.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action: Mark Meds Taken
        val markTakenIntent = Intent(ACTION_MARK_MEDICATION_TAKEN).apply {
            setPackage(context.packageName)
            putExtra(EXTRA_LOCATION_NAME, city.name)
        }
        val markTakenPendingIntent = PendingIntent.getBroadcast(
            context,
            2001,
            markTakenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pollen_notification)
            .setContentTitle(finalTitle)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$body\n\n📍 Location: ${city.name}\n🍃 Dominant: ${pollen.dominantPollen} (AQI ${pollen.usAqi})\n💊 Recommendation: Take your daily antihistamine dose early.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                R.drawable.ic_pollen_notification,
                "💊 Meds Taken",
                markTakenPendingIntent
            )
            .addAction(
                R.drawable.ic_widget_refresh,
                "📊 View Radar",
                openAppPendingIntent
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

    fun dismissNotification(context: Context, notificationId: Int = NOTIFICATION_ID_POLLEN) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
