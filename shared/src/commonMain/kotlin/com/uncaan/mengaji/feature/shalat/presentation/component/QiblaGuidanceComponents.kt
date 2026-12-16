package com.uncaan.mengaji.feature.shalat.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uncaan.mengaji.feature.shalat.domain.model.QiblaTelemetry
import com.uncaan.mengaji.feature.shalat.domain.model.QiblaTurnDirection
import com.uncaan.mengaji.feature.shalat.domain.model.SensorAccuracy
import com.uncaan.mengaji.feature.shalat.domain.model.UserLocation
import com.uncaan.mengaji.theme.PrimaryGreen
import com.uncaan.mengaji.theme.PrimaryGreenLight
import com.uncaan.mengaji.theme.SecondaryGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val AlignedGreen = Color(0xFF16A34A)
private val WarningAmber = Color(0xFFF59E0B)

/**
 * Top directional status banner informing the user whether they are aligned with Qibla
 * (`<= ±3°`) or should turn left/right by the exact angular delta.
 *
 * @param telemetry Current [QiblaTelemetry].
 * @param modifier Layout modifier.
 */
@Composable
fun QiblaAlignmentBanner(
    telemetry: QiblaTelemetry,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val isAligned = telemetry.isAligned
    val absDeg = abs(telemetry.signedDeviationDeg).roundToInt()

    val text = when (telemetry.turnDirection) {
        QiblaTurnDirection.ALIGNED -> "✓  Aligned with Qibla • Face Forward"
        QiblaTurnDirection.TURN_LEFT -> "↶  Turn ${absDeg}° Left toward Qibla"
        QiblaTurnDirection.TURN_RIGHT -> "↷  Turn ${absDeg}° Right toward Qibla"
    }

    val containerColor = when {
        isAligned -> if (isDark) Color(0xFF0A2E20) else Color(0xFFECFDF5)
        else -> if (isDark) Color(0xFF2B2009) else Color(0xFFFFFBEB)
    }
    val borderColor = if (isAligned) AlignedGreen else WarningAmber
    val textColor = when {
        isAligned -> if (isDark) Color(0xFF4ADE80) else PrimaryGreen
        else -> if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier.semantics { contentDescription = text }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

/**
 * Non-blocking magnetic interference alert card surfaced when magnetometer accuracy drops
 * (`LOW` / `UNRELIABLE`), offering a figure-8 calibration prompt and 1-tap `Use Map Line` fallback.
 *
 * Matches Figma Screen 04 (`node-id=5-127`).
 *
 * @param onRecalibrateClick Opens the interactive figure-8 calibration guide dialog.
 * @param onUseMapLineClick Switches Qibla display mode to [com.uncaan.mengaji.feature.shalat.presentation.QiblaDisplayMode.MAP_LINE].
 * @param modifier Layout modifier.
 */
@Composable
fun QiblaCalibrationBanner(
    onRecalibrateClick: () -> Unit,
    onUseMapLineClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF1F1C14) else Color(0xFFFFFBEB),
        border = BorderStroke(1.2.dp, WarningAmber),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FigureEightIcon(modifier = Modifier.size(width = 48.dp, height = 28.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Magnetic Interference Detected",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
                    )
                    Text(
                        text = "Move phone in a figure-8 motion away from metal or magnetic cases.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRecalibrateClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                ) {
                    Text(
                        text = "Recalibrate Now",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = onUseMapLineClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                ) {
                    Text(
                        text = "Use Map Line",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

/**
 * Interactive figure-8 (`∞`) compass calibration walkthrough dialog.
 *
 * @param onDismiss Dismisses the dialog.
 */
@Composable
fun QiblaCalibrationDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Calibrate Compass Sensor",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FigureEightIcon(modifier = Modifier.size(width = 88.dp, height = 44.dp))
                Text(
                    text = "Hold your device flat and trace a smooth figure-8 (∞) pattern in the air 3 times, tilting the screen gently as you move. Step away from steel desks, speakers, or magnetic phone cases.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = PrimaryGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * Pure Compose offline geodesic bearing visualizer serving as the `Map Line` fallback when
 * indoor magnetic interference degrades accuracy or when the device lacks magnetometer hardware.
 *
 * @param location Active [UserLocation].
 * @param telemetry Computed [QiblaTelemetry] containing exact Great Circle bearing and distance.
 * @param modifier Layout modifier.
 */
@Composable
fun QiblaMapLineView(
    location: UserLocation,
    telemetry: QiblaTelemetry,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isDark) Color(0xFF0E211B) else Color(0xFFF0FDF4),
        border = BorderStroke(1.2.dp, SecondaryGold.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val gridColor = PrimaryGreen.copy(alpha = 0.14f)

                // Subtle geodesic coordinate grid
                val step = 36.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }

                // Compute bearing vector from center toward Kaaba marker
                val rad = (telemetry.qiblaBearingDeg - 90.0) * PI / 180.0
                val lineLength = size.minDimension * 0.36f
                val kaabaPoint = Offset(
                    center.x + (lineLength * cos(rad)).toFloat(),
                    center.y + (lineLength * sin(rad)).toFloat()
                )

                // Dashed golden geodesic line
                drawLine(
                    color = SecondaryGold,
                    start = center,
                    end = kaabaPoint,
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )

                // User origin pin
                drawCircle(color = PrimaryGreen, radius = 9.dp.toPx(), center = center)
                drawCircle(color = Color.White, radius = 4.dp.toPx(), center = center)

                // Kaaba destination point
                drawCircle(color = Color(0xFF1A1C1E), radius = 12.dp.toPx(), center = kaabaPoint)
                drawCircle(
                    color = SecondaryGold,
                    radius = 12.dp.toPx(),
                    center = kaabaPoint,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Top-left North reference pill
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = "↑ True North (0°)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Bottom bearing & distance readout
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            ) {
                Text(
                    text = "${location.cityName}  →  Kaaba ${formatOneDecimal(telemetry.qiblaBearingDeg)}° ${telemetry.compassCardinal}  •  ${formatKm(telemetry.distanceToKaabaKm)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) SecondaryGold else PrimaryGreen,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

/**
 * Geospatial trust card displaying user city, coordinates, True-North bearing, Haversine distance
 * to Kaaba, live sensor accuracy indicator, GPS refresh button, and calibration shortcut.
 *
 * Matches Figma Screen 02 (`node-id=3-209`).
 *
 * @param location Active [UserLocation].
 * @param telemetry Active [QiblaTelemetry].
 * @param onRefreshGpsClick Triggers a fresh GPS lookup.
 * @param onCalibrateClick Opens the figure-8 calibration guide dialog.
 * @param modifier Layout modifier.
 */
@Composable
fun GeospatialTrustCard(
    location: UserLocation,
    telemetry: QiblaTelemetry,
    onRefreshGpsClick: () -> Unit,
    onCalibrateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val latDir = if (location.latitude >= 0) "N" else "S"
    val lngDir = if (location.longitude >= 0) "E" else "W"
    val coordsLabel = "${formatFourDecimals(abs(location.latitude))}° $latDir, ${formatFourDecimals(abs(location.longitude))}° $lngDir • True North"

    val accuracyColor = when (telemetry.accuracy) {
        SensorAccuracy.HIGH -> AlignedGreen
        SensorAccuracy.MEDIUM -> PrimaryGreenLight
        SensorAccuracy.LOW, SensorAccuracy.UNRELIABLE -> WarningAmber
        SensorAccuracy.UNAVAILABLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📍 ${location.fullLabel}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = coordsLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        .clickable(onClick = onRefreshGpsClick)
                        .semantics { contentDescription = "Refresh GPS location" }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "↻",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) PrimaryGreenLight else PrimaryGreen
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Qibla Bearing",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatOneDecimal(telemetry.qiblaBearingDeg)}° ${telemetry.compassCardinal}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) SecondaryGold else PrimaryGreen
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Distance to Kaaba",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatKm(telemetry.distanceToKaabaKm),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Compass Sensor",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "● ${telemetry.accuracy.label}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accuracyColor,
                        maxLines = 1
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCalibrateClick)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Compass drifting? Calibrate with figure-8 (∞)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FigureEightIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cy = size.height / 2f
        val leftCx = size.width * 0.28f
        val rightCx = size.width * 0.72f
        val r = size.height * 0.36f

        val path = Path().apply {
            moveTo(leftCx, cy - r)
            cubicTo(leftCx - r * 1.4f, cy - r, leftCx - r * 1.4f, cy + r, leftCx, cy + r)
            cubicTo(leftCx + r * 0.9f, cy + r, rightCx - r * 0.9f, cy - r, rightCx, cy - r)
            cubicTo(rightCx + r * 1.4f, cy - r, rightCx + r * 1.4f, cy + r, rightCx, cy + r)
            cubicTo(rightCx - r * 0.9f, cy + r, leftCx + r * 0.9f, cy - r, leftCx, cy - r)
        }

        drawPath(
            path = path,
            color = WarningAmber,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        )
    }
}

internal fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    return "${tenths / 10}.${abs(tenths % 10)}"
}

internal fun formatFourDecimals(value: Double): String {
    val scaled = (value * 10000.0).roundToInt()
    val whole = scaled / 10000
    val frac = abs(scaled % 10000).toString().padStart(4, '0')
    return "$whole.$frac"
}

internal fun formatKm(distanceKm: Double): String {
    val rounded = distanceKm.roundToInt().toString()
    val withCommas = buildString {
        rounded.reversed().forEachIndexed { idx, ch ->
            if (idx > 0 && idx % 3 == 0) append(',')
            append(ch)
        }
    }.reversed()
    return "$withCommas km"
}
