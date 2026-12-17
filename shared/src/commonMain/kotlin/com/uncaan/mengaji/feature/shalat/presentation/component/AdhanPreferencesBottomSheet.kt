package com.uncaan.mengaji.feature.shalat.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uncaan.mengaji.feature.shalat.domain.model.AlertType
import com.uncaan.mengaji.feature.shalat.domain.model.MuadzinReciter
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerAlertConfig
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.domain.model.ShalatSettings
import com.uncaan.mengaji.theme.PrimaryGreen
import com.uncaan.mengaji.theme.SecondaryGold
import mengaji.shared.generated.resources.Res
import mengaji.shared.generated.resources.ic_adhan_bell
import mengaji.shared.generated.resources.ic_close
import mengaji.shared.generated.resources.ic_notification_active
import mengaji.shared.generated.resources.ic_pause
import mengaji.shared.generated.resources.ic_play_arrow
import org.jetbrains.compose.resources.painterResource

/**
 * Material 3 modal bottom sheet (`28.dp` top radius) allowing per-prayer customization of
 * Alert Type (`Full Adhan`, `Gentle Chime`, `Silent`), Pre-Prayer Preparation Chime
 * (`Off`, `5`, `10`, `15`, `30 min`), Muadzin Reciter with inline audio preview, and quick
 * access to Calculation & Fiqh Standards.
 *
 * Matches Figma Screen 03 (`node-id=3-321`).
 *
 * @param prayerType Prayer being configured.
 * @param formattedTime Formatted local time of [prayerType] (e.g., `"15:24 WIB"`).
 * @param settings Current persisted [ShalatSettings].
 * @param isPreviewPlaying `true` while an audio preview is playing via `AudioPlayer`.
 * @param onTogglePreview Invoked to play/stop inline Muadzin audio preview.
 * @param onOpenCalculationPicker Opens [CalculationMethodBottomSheet].
 * @param onSave Invoked with updated [PrayerAlertConfig] and [MuadzinReciter].
 * @param onDismiss Dismisses the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhanPreferencesBottomSheet(
    prayerType: PrayerType,
    formattedTime: String,
    settings: ShalatSettings,
    isPreviewPlaying: Boolean,
    onTogglePreview: (MuadzinReciter) -> Unit,
    onOpenCalculationPicker: () -> Unit,
    onSave: (PrayerAlertConfig, MuadzinReciter) -> Unit,
    onDismiss: () -> Unit
) {
    val initialConfig = settings.alertFor(prayerType)
    var selectedAlertType by remember(prayerType, initialConfig) { mutableStateOf(initialConfig.alertType) }
    var selectedPreMinutes by remember(prayerType, initialConfig) { mutableIntStateOf(initialConfig.prePrayerMinutes) }
    var selectedMuadzin by remember(settings.selectedMuadzin) { mutableStateOf(settings.selectedMuadzin) }
    var expandReciters by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${prayerType.displayName} Notification",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$formattedTime • Customize alert & calculation",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .clickable(onClick = onDismiss)
                        .semantics { contentDescription = "Close preferences" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_close),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Alert Type 3-Way Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Alert Type",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AlertType.entries.forEach { type ->
                        val isSelected = selectedAlertType == type
                        val iconRes = when (type) {
                            AlertType.FULL_ADHAN -> Res.drawable.ic_notification_active
                            AlertType.GENTLE_CHIME -> Res.drawable.ic_adhan_bell
                            AlertType.SILENT -> Res.drawable.ic_adhan_bell
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 76.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedAlertType = type }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(iconRes),
                                    contentDescription = null,
                                    tint = when {
                                        isSelected -> SecondaryGold
                                        type == AlertType.SILENT -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = type.displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Pre-Prayer Preparation Chime Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pre-Prayer Preparation Chime",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrayerAlertConfig.ALLOWED_PRE_PRAYER_MINUTES.forEach { minutes ->
                        val isSelected = selectedPreMinutes == minutes
                        val label = if (minutes == 0) "Off" else "$minutes min"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) SecondaryGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) SecondaryGold else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedPreMinutes = minutes }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Muadzin Reciter Selector with inline preview
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Adhan Reciter (Muadzin)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandReciters = !expandReciters }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(PrimaryGreen)
                                .clickable { onTogglePreview(selectedMuadzin) }
                                .semantics {
                                    contentDescription = if (isPreviewPlaying) "Stop Adhan preview" else "Play Adhan preview"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(if (isPreviewPlaying) Res.drawable.ic_pause else Res.drawable.ic_play_arrow),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedMuadzin.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${selectedMuadzin.styleLabel} • Tap play to preview (${selectedMuadzin.durationLabel})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = if (expandReciters) "▾" else "›",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (expandReciters) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MuadzinReciter.entries.forEach { reciter ->
                            val isChosen = reciter == selectedMuadzin
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isChosen) PrimaryGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isChosen) PrimaryGreen else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedMuadzin = reciter
                                        expandReciters = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = reciter.displayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isChosen) PrimaryGreen else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${reciter.styleLabel} (${reciter.durationLabel})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isChosen) {
                                        Text("✓", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Calculation & Fiqh Standard Row
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Calculation & Fiqh Standard",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenCalculationPicker)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.calculationMethod.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${settings.calculationMethod.angleSummary} • Asr: ${settings.asrMethod.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "›",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Primary Save Preferences CTA
            Button(
                onClick = {
                    onSave(
                        PrayerAlertConfig(
                            alertType = selectedAlertType,
                            prePrayerMinutes = selectedPreMinutes
                        ),
                        selectedMuadzin
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
            ) {
                Text(
                    text = "Save Preferences",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
