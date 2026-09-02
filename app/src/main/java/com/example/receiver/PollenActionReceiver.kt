package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.data.local.AppDatabase
import com.example.util.PollenNotificationManager
import com.example.worker.MedicationReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class PollenActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            PollenNotificationManager.ACTION_MARK_MEDICATION_TAKEN -> {
                val medName = intent.getStringExtra(PollenNotificationManager.EXTRA_MEDICATION_NAME) ?: "Medication"
                val todayDate = LocalDate.now().toString()

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = AppDatabase.getDatabase(context)
                        db.allergyDao().updateMedicationTakenDate(todayDate)
                    } finally {
                        pendingResult.finish()
                    }
                }

                Toast.makeText(
                    context,
                    "💊 $medName logged as taken! Stay symptom-free today.",
                    Toast.LENGTH_LONG
                ).show()

                // Dismiss medication notification
                PollenNotificationManager.dismissMedicationNotification(context)
            }

            PollenNotificationManager.ACTION_SNOOZE_MEDICATION -> {
                PollenNotificationManager.dismissMedicationNotification(context)
                MedicationReminderWorker.scheduleSnooze(context, minutes = 30)

                Toast.makeText(
                    context,
                    "⏰ Medication reminder snoozed for 30 minutes.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}

