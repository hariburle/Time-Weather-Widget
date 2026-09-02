package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AllergyAlertPreferences
import com.example.data.model.AllergyLocationScope
import com.example.data.model.AllergySensitivity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AllergySettingsDialog(
    preferences: AllergyAlertPreferences,
    onSavePreferences: (AllergyAlertPreferences) -> Unit,
    onSendTestPollenNotification: () -> Unit = {},
    onSendTestMedicationNotification: () -> Unit = {},
    onSendTestNotification: () -> Unit = {},
    onDismiss: () -> Unit,
    sheetState: SheetState
) {
    var pollenEnabled by remember(preferences) { mutableStateOf(preferences.pollenAlertEnabled || preferences.enabled) }
    var pollenHour by remember(preferences) { mutableStateOf(preferences.pollenAlertHour) }
    var pollenMinute by remember(preferences) { mutableStateOf(preferences.pollenAlertMinute) }
    var sensitivity by remember(preferences) { mutableStateOf(preferences.sensitivity) }
    var locationScope by remember(preferences) { mutableStateOf(preferences.locationScope) }

    var medicationEnabled by remember(preferences) { mutableStateOf(preferences.medicationReminderEnabled || preferences.notifyAntihistamine) }
    var medicationTiming by remember(preferences) { mutableStateOf(preferences.medicationTiming) }
    var morningMedHour by remember(preferences) {
        mutableStateOf(
            if (preferences.morningMedicationHour > 0) preferences.morningMedicationHour
            else if (preferences.medicationTiming == "MORNING") preferences.medicationHour
            else 8
        )
    }
    var morningMedMinute by remember(preferences) {
        mutableStateOf(
            if (preferences.medicationTiming == "MORNING") preferences.medicationMinute
            else preferences.morningMedicationMinute
        )
    }
    var eveningMedHour by remember(preferences) {
        mutableStateOf(
            if (preferences.eveningMedicationHour > 0) preferences.eveningMedicationHour
            else if (preferences.medicationTiming == "EVENING") preferences.medicationHour
            else 20
        )
    }
    var eveningMedMinute by remember(preferences) {
        mutableStateOf(
            if (preferences.medicationTiming == "EVENING") preferences.medicationMinute
            else preferences.eveningMedicationMinute
        )
    }
    var customMedicationNote by remember(preferences) { mutableStateOf(preferences.customMedicationNote) }

    var testPollenSent by remember { mutableStateOf(false) }
    var testMedSent by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0F172A),
        contentColor = Color.White,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .verticalScroll(rememberScrollState())
                .testTag("allergy_settings_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Spa,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Pollen & Medication Alerts",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "Morning pollen forecast & daily medication reminders",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_allergy_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Seasonal Alert Intelligence Banner (Dallas Sep/Feb + Travel)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1E293B))
                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(20.dp).padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Smart Pollen & Medication Intelligence",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34D399)
                            )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "• Morning Pollen Alert: Sent early to check allergen levels before going outside\n• Medication Reminder: Prompts you at your chosen dose time with quick 'Meds Taken' tracking\n• Seasonal Peak Intelligence: Highlights fall ragweed and winter cedar surges",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.85f),
                                lineHeight = 18.sp
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ==========================================
            // SECTION 1: MORNING POLLEN LEVEL NOTIFICATION
            // ==========================================
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.WbSunny,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "1. MORNING POLLEN LEVEL NOTIFICATION",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24),
                        letterSpacing = 1.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1E293B))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Morning Pollen Forecast Alert",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "Notifies you each morning about today's pollen risk & AQI",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        )
                    }

                    Switch(
                        checked = pollenEnabled,
                        onCheckedChange = { pollenEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF10B981),
                            uncheckedThumbColor = Color.White.copy(alpha = 0.6f),
                            uncheckedTrackColor = Color(0xFF334155)
                        ),
                        modifier = Modifier.testTag("pollen_alert_toggle")
                    )
                }

                if (pollenEnabled) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "MORNING NOTIFICATION TIME",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val morningTimes = listOf(
                        Pair(6, 0) to "06:00 AM",
                        Pair(6, 30) to "06:30 AM",
                        Pair(7, 0) to "07:00 AM",
                        Pair(7, 30) to "07:30 AM",
                        Pair(8, 0) to "08:00 AM",
                        Pair(8, 30) to "08:30 AM"
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        morningTimes.forEach { (timePair, label) ->
                            val isSelected = (pollenHour == timePair.first && pollenMinute == timePair.second)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) Color(0xFF10B981) else Color(0xFF334155))
                                    .clickable {
                                        pollenHour = timePair.first
                                        pollenMinute = timePair.second
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = if (isSelected) Color.Black else Color.White,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Location Scope
                    Text(
                        text = "LOCATION SCOPE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    AllergyLocationScope.entries.forEach { scope ->
                        val isSelected = (locationScope == scope)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { locationScope = scope }
                                .background(if (isSelected) Color(0xFF334155) else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { locationScope = scope },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = Color(0xFF10B981),
                                    unselectedColor = Color.White.copy(alpha = 0.4f)
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = scope.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.White
                                    )
                                )
                                Text(
                                    text = scope.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color.White.copy(alpha = 0.55f)
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Sensitivity Threshold
                    Text(
                        text = "ALERT SENSITIVITY THRESHOLD",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    AllergySensitivity.entries.forEach { sens ->
                        val isSelected = (sensitivity == sens)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { sensitivity = sens }
                                .background(if (isSelected) Color(0xFF334155) else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { sensitivity = sens },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = Color(0xFF10B981),
                                    unselectedColor = Color.White.copy(alpha = 0.4f)
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = sens.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.White
                                    )
                                )
                                Text(
                                    text = sens.description,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color.White.copy(alpha = 0.55f)
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Test Pollen Alert button
                    OutlinedButton(
                        onClick = {
                            onSendTestPollenNotification()
                            onSendTestNotification()
                            testPollenSent = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("send_test_pollen_notification_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF34D399)
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (testPollenSent) "✓ Morning Pollen Alert Sent!" else "Test Morning Pollen Alert",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ==========================================
            // SECTION 2: MEDICATION REMINDER NOTIFICATION
            // ==========================================
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Medication,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "2. DAILY MEDICATION REMINDER NOTIFICATION",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        letterSpacing = 1.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1E293B))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Medication Reminder",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "Separate alert with quick 'Meds Taken' and Snooze actions",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        )
                    }

                    Switch(
                        checked = medicationEnabled,
                        onCheckedChange = { medicationEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF38BDF8),
                            uncheckedThumbColor = Color.White.copy(alpha = 0.6f),
                            uncheckedTrackColor = Color(0xFF334155)
                        ),
                        modifier = Modifier.testTag("medication_reminder_toggle")
                    )
                }

                if (medicationEnabled) {
                    Spacer(modifier = Modifier.height(14.dp))

                    // Schedule Segment (Morning vs Evening)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F172A))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val schedules = listOf("MORNING" to "Morning Dose", "EVENING" to "Evening Dose")
                        schedules.forEach { (timing, label) ->
                            val isSelected = (medicationTiming == timing)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Color(0xFF38BDF8) else Color.Transparent)
                                    .clickable {
                                        medicationTiming = timing
                                    }
                                    .testTag("medication_schedule_${timing.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (isSelected) Color.Black else Color.White,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (medicationTiming == "MORNING") "MORNING REMINDER TIME" else "EVENING REMINDER TIME",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val medTimes = if (medicationTiming == "MORNING") {
                        listOf(
                            Pair(7, 0) to "07:00 AM",
                            Pair(7, 30) to "07:30 AM",
                            Pair(8, 0) to "08:00 AM",
                            Pair(8, 30) to "08:30 AM",
                            Pair(9, 0) to "09:00 AM",
                            Pair(9, 30) to "09:30 AM"
                        )
                    } else {
                        listOf(
                            Pair(18, 30) to "06:30 PM",
                            Pair(19, 0) to "07:00 PM",
                            Pair(19, 30) to "07:30 PM",
                            Pair(20, 0) to "08:00 PM",
                            Pair(20, 30) to "08:30 PM",
                            Pair(21, 0) to "09:00 PM"
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        medTimes.forEach { (timePair, label) ->
                            val isSelected = if (medicationTiming == "MORNING") {
                                morningMedHour == timePair.first && morningMedMinute == timePair.second
                            } else {
                                eveningMedHour == timePair.first && eveningMedMinute == timePair.second
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) Color(0xFF38BDF8) else Color(0xFF334155))
                                    .clickable {
                                        if (medicationTiming == "MORNING") {
                                            morningMedHour = timePair.first
                                            morningMedMinute = timePair.second
                                        } else {
                                            eveningMedHour = timePair.first
                                            eveningMedMinute = timePair.second
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = if (isSelected) Color.Black else Color.White,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "MEDICATION NAME / NOTE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = customMedicationNote,
                        onValueChange = { customMedicationNote = it },
                        label = { Text("Antihistamine or Medication Name", color = Color.White.copy(alpha = 0.6f)) },
                        placeholder = { Text("e.g. Zyrtec / Claritin / Allegra / Flonase", color = Color.White.copy(alpha = 0.3f)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Medication,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("medication_note_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF0F172A),
                            unfocusedContainerColor = Color(0xFF0F172A)
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Test Medication Reminder button
                    OutlinedButton(
                        onClick = {
                            onSendTestMedicationNotification()
                            testMedSent = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("send_test_medication_notification_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF38BDF8)
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Alarm,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (testMedSent) "✓ Medication Reminder Sent!" else "Test Medication Reminder",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Save Button
            Button(
                onClick = {
                    val activeMedHour = if (medicationTiming == "MORNING") morningMedHour else eveningMedHour
                    val activeMedMinute = if (medicationTiming == "MORNING") morningMedMinute else eveningMedMinute

                    onSavePreferences(
                        AllergyAlertPreferences(
                            enabled = pollenEnabled,
                            pollenAlertEnabled = pollenEnabled,
                            pollenAlertHour = pollenHour,
                            pollenAlertMinute = pollenMinute,
                            medicationReminderEnabled = medicationEnabled,
                            medicationHour = activeMedHour,
                            medicationMinute = activeMedMinute,
                            medicationTiming = medicationTiming,
                            morningMedicationHour = morningMedHour,
                            morningMedicationMinute = morningMedMinute,
                            eveningMedicationHour = eveningMedHour,
                            eveningMedicationMinute = eveningMedMinute,
                            sensitivity = sensitivity,
                            locationScope = locationScope,
                            notifyAntihistamine = medicationEnabled,
                            customMedicationNote = customMedicationNote.ifBlank { "Antihistamine" },
                            alertHour = pollenHour,
                            alertMinute = pollenMinute
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_allergy_preferences_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF10B981),
                    contentColor = Color.Black
                )
            ) {
                Icon(imageVector = Icons.Filled.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Notification Settings", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

