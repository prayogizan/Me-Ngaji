package com.uncaan.mengaji.feature.shalat.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.uncaan.mengaji.feature.shalat.domain.model.QiblaTelemetry
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import com.uncaan.mengaji.feature.shalat.presentation.QiblaDisplayMode
import com.uncaan.mengaji.feature.shalat.presentation.ShalatUiAction
import com.uncaan.mengaji.theme.PrimaryGreen
import com.uncaan.mengaji.theme.SecondaryGold

/**
 * Lifecycle-safe Qibla Compass pane managing magnetometer registration (`ON_RESUME` / `ON_PAUSE`),
 * one-shot alignment haptic pulse (`±3°`), magnetic interference calibration UX, and `Compass` /
 * `Map Line` fallback toggling.
 *
 * Reusable across both Compact single-pane mode and Medium/Expanded split-pane right pane.
 *
 * @param location Active [UserLocation].
 * @param telemetry Current [QiblaTelemetry].
 * @param displayMode Active [QiblaDisplayMode] (`COMPASS` or `MAP_LINE`).
 * @param isCompassHardwareAvailable Whether magnetometer hardware exists on device.
 * @param calculationMethodLabel Active calculation method label shown in split-pane summary.
 * @param isSplitPane `true` when rendered inside the tablet/foldable right-hand detail card.
 * @param onAction UDF action dispatcher.
 * @param modifier Layout modifier.
 */
@Composable
fun QiblaCompassPane(
    location: UserLocation,
    telemetry: QiblaTelemetry,
    displayMode: QiblaDisplayMode,
    isCompassHardwareAvailable: Boolean,
    calculationMethodLabel: String,
    isSplitPane: Boolean = false,
    onAction: (ShalatUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    // Lifecycle-bound sensor activation (zero battery drain when paused or navigating away)
    LifecycleResumeEffect(displayMode, isCompassHardwareAvailable) {
        val shouldListen = isCompassHardwareAvailable && displayMode == QiblaDisplayMode.COMPASS
        onAction(ShalatUiAction.SetCompassActive(shouldListen))
        onPauseOrDispose {
            onAction(ShalatUiAction.SetCompassActive(false))
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onAction(ShalatUiAction.SetCompassActive(false))
        }
    }

    // One-shot haptic pulse strictly on rising edge of alignment lock
    val haptic = LocalHapticFeedback.current
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(telemetry.isAligned) {
        if (!wasAligned && telemetry.isAligned && displayMode == QiblaDisplayMode.COMPASS) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = telemetry.isAligned
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!isCompassHardwareAvailable) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SecondaryGold.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No magnetometer sensor detected on this device. Showing offline Map Line bearing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (displayMode == QiblaDisplayMode.COMPASS) {
            QiblaAlignmentBanner(telemetry = telemetry)

            QiblaCompassDial(
                telemetry = telemetry,
                dialSize = if (isSplitPane) 236.dp else 268.dp
            )
        } else {
            QiblaMapLineView(
                location = location,
                telemetry = telemetry
            )
        }

        // Compass | Map Line Mode Toggle Pill
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QiblaSubModeChip(
                    label = "🧭 Compass",
                    selected = displayMode == QiblaDisplayMode.COMPASS,
                    enabled = isCompassHardwareAvailable,
                    onClick = { onAction(ShalatUiAction.SelectQiblaDisplayMode(QiblaDisplayMode.COMPASS)) }
                )
                QiblaSubModeChip(
                    label = "🗺 Map Line",
                    selected = displayMode == QiblaDisplayMode.MAP_LINE,
                    enabled = true,
                    onClick = { onAction(ShalatUiAction.SelectQiblaDisplayMode(QiblaDisplayMode.MAP_LINE)) }
                )
            }
        }

        // Non-blocking calibration warning when accuracy degrades
        if (telemetry.accuracy.needsCalibration && displayMode == QiblaDisplayMode.COMPASS) {
            QiblaCalibrationBanner(
                onRecalibrateClick = { onAction(ShalatUiAction.SetCalibrationGuideVisible(true)) },
                onUseMapLineClick = { onAction(ShalatUiAction.SelectQiblaDisplayMode(QiblaDisplayMode.MAP_LINE)) }
            )
        }

        if (isSplitPane) {
            // Compact summary table matching Figma Screen 05 (node-id=5-216)
            SplitPaneGeospatialSummary(
                location = location,
                telemetry = telemetry,
                calculationMethodLabel = calculationMethodLabel
            )
        } else {
            GeospatialTrustCard(
                location = location,
                telemetry = telemetry,
                onRefreshGpsClick = { onAction(ShalatUiAction.RefreshGpsLocation) },
                onCalibrateClick = { onAction(ShalatUiAction.SetCalibrationGuideVisible(true)) }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun QiblaSubModeChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) PrimaryGreen else Color.Transparent
    val textColor = when {
        selected -> Color.White
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 38.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = textColor
        )
    }
}

@Composable
private fun SplitPaneGeospatialSummary(
    location: UserLocation,
    telemetry: QiblaTelemetry,
    calculationMethodLabel: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryMetricRow("Location", location.fullLabel)
            SummaryMetricRow(
                "Qibla Bearing",
                "${formatOneDecimal(telemetry.qiblaBearingDeg)}° ${telemetry.compassCardinal}",
                highlight = true
            )
            SummaryMetricRow("Distance to Kaaba", formatKm(telemetry.distanceToKaabaKm))
            SummaryMetricRow("Calculation", calculationMethodLabel)
        }
    }
}

@Composable
private fun SummaryMetricRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (highlight) PrimaryGreen else MaterialTheme.colorScheme.onSurface
        )
    }
}
