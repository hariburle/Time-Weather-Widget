package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Coronavirus
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AllergyAlertPreferences
import com.example.data.model.PollenInfo
import com.example.data.model.PollenRiskLevel
import java.time.LocalDate

@Composable
fun PollenRadarCard(
    pollen: PollenInfo,
    cityName: String,
    allergyPreferences: AllergyAlertPreferences = AllergyAlertPreferences(),
    onOpenAllergySettings: () -> Unit = {},
    onMarkMedicationTaken: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val risk = pollen.riskLevel
    val riskColor = Color(risk.colorHex)
    val isDallas = cityName.contains("Dallas", ignoreCase = true)
    val month = LocalDate.now().monthValue

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF131B26))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            .padding(18.dp)
            .testTag("pollen_radar_card")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF34D399).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Spa,
                        contentDescription = "Pollen Radar",
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Pollen & Bio-Air Radar",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = "Real-time allergens in $cityName",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Allergy Settings Icon Button
                IconButton(
                    onClick = onOpenAllergySettings,
                    modifier = Modifier.size(36.dp).testTag("open_allergy_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = "Allergy Notification Settings",
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Severity Chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(riskColor.copy(alpha = 0.18f))
                        .border(1.dp, riskColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = risk.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = riskColor,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Health Advice Box (Guidance)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1E293B))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.HealthAndSafety,
                contentDescription = "Health guidance",
                tint = riskColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = risk.advice,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color.White.copy(alpha = 0.85f),
                    lineHeight = 16.sp
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Allergen Breakdown Meters
        PollenMeterRow(
            label = "Tree Pollen (Birch / Alder)",
            icon = Icons.Filled.Park,
            value = pollen.treePollen,
            maxScale = 80f,
            accentColor = Color(0xFF4ADE80)
        )

        Spacer(modifier = Modifier.height(10.dp))

        PollenMeterRow(
            label = "Grass Pollen",
            icon = Icons.Filled.Grass,
            value = pollen.grassPollen,
            maxScale = 50f,
            accentColor = Color(0xFFFACC15)
        )

        Spacer(modifier = Modifier.height(10.dp))

        PollenMeterRow(
            label = "Weed & Ragweed",
            icon = Icons.Filled.Coronavirus,
            value = pollen.weedPollen + pollen.ragweedPollen,
            maxScale = 40f,
            accentColor = Color(0xFFFB7185)
        )

        Spacer(modifier = Modifier.height(10.dp))

        PollenMeterRow(
            label = "Air Quality (US AQI: ${pollen.usAqi}, PM2.5: ${pollen.pm25})",
            icon = Icons.Filled.Air,
            value = pollen.usAqi.toFloat(),
            maxScale = 150f,
            accentColor = Color(0xFF38BDF8)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Seasonal Health & Antihistamine Advice Card (Alert & Config)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1E293B))
                .border(1.dp, Color(0xFF34D399).copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Medication,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isDallas && month in 8..10 -> "Dallas September Ragweed Peak"
                                isDallas && (month == 1 || month == 2 || month == 12) -> "Dallas February Cedar Peak"
                                isDallas -> "Dallas Allergy Seasonal Watch"
                                else -> "$cityName Allergy Guidance"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34D399)
                            )
                        )
                    }

                    if (allergyPreferences.enabled) {
                        Text(
                            text = "🔔 Alerts ON",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White.copy(alpha = 0.6f),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val adviceText = when {
                    isDallas && month in 8..10 ->
                        "Fall Ragweed is active in Dallas. Take your ${allergyPreferences.customMedicationNote} early to block histamine release."
                    isDallas && (month == 1 || month == 2 || month == 12) ->
                        "Winter Mountain Cedar pollen is surging. Consider your ${allergyPreferences.customMedicationNote} before outdoor errands."
                    risk == PollenRiskLevel.HIGH || risk == PollenRiskLevel.VERY_HIGH ->
                        "High ${pollen.dominantPollen} detected. Taking ${allergyPreferences.customMedicationNote} is recommended today."
                    else ->
                        "Pollen is currently manageable in $cityName. Low allergy impact expected today."
                }

                Text(
                    text = adviceText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White.copy(alpha = 0.85f),
                        lineHeight = 17.sp
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Antihistamine Taken Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (allergyPreferences.medicationTakenToday) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Antihistamine Taken Today",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFF34D399),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    } else {
                        Button(
                            onClick = onMarkMedicationTaken,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF10B981).copy(alpha = 0.85f),
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("mark_medication_taken_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Medication,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Mark Meds Taken Today",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenAllergySettings,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("configure_allergy_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White.copy(alpha = 0.8f)
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = "Alert Settings",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PollenMeterRow(
    label: String,
    icon: ImageVector,
    value: Float,
    maxScale: Float,
    accentColor: Color
) {
    val progress = (value / maxScale).coerceIn(0.05f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 800),
        label = "progress"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Text(
                text = when {
                    value <= 0.1f -> "None"
                    value <= (maxScale * 0.15f) -> "Low"
                    value <= (maxScale * 0.45f) -> "Moderate"
                    value <= (maxScale * 0.75f) -> "High"
                    else -> "Very High"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = accentColor,
            trackColor = Color.White.copy(alpha = 0.08f)
        )
    }
}
