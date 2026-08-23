package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.data.local.AppDatabase
import com.example.util.PollenNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class PollenActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == PollenNotificationManager.ACTION_MARK_MEDICATION_TAKEN) {
            val locationName = intent.getStringExtra(PollenNotificationManager.EXTRA_LOCATION_NAME) ?: "Today"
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
                "💊 Antihistamine logged for $locationName! Stay healthy.",
                Toast.LENGTH_LONG
            ).show()

            // Dismiss the notification
            PollenNotificationManager.dismissNotification(context)
        }
    }
}
