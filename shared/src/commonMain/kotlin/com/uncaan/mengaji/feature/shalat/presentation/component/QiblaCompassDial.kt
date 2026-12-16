package com.uncaan.mengaji.feature.shalat.presentation.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uncaan.mengaji.feature.shalat.domain.model.QiblaTelemetry
import com.uncaan.mengaji.theme.SecondaryGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val CompassEmeraldFace = Color(0xFF044736)
private val CompassDarkFace = Color(0xFF0A2A21)
private val CompassStarTint = Color(0xFF1A5E4B)
private val CompassAlignedGreen = Color(0xFF22C55E)
private val CompassAmber = Color(0xFFF59E0B)

/**
 * 60fps Custom Compose [Canvas] Qibla compass rose featuring Islamic 8-point *Rub el Hizb*
 * geometry, wrap-safe continuous dial rotation, fixed top heading chevron, golden Qibla ray
 * with Kaaba monument marker, unaligned turn arc, and live digital heading readout.
 *
 * Matches Figma Screens 02 (`node-id=3-209`) and 04 (`node-id=5-127`).
 *
 * @param telemetry Live [QiblaTelemetry] snapshot.
 * @param dialSize Diameter of the square compass canvas. Defaults to `268.dp`.
 * @param modifier Layout modifier applied to the compass container.
 */
@Composable
fun QiblaCompassDial(
    telemetry: QiblaTelemetry,
    dialSize: Dp = 268.dp,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    // Track continuous unwrapped dial rotation so crossing 359° <-> 0° never spins backward
    var continuousHeading by remember { mutableFloatStateOf(telemetry.deviceHeadingDeg) }
    LaunchedEffect(telemetry.deviceHeadingDeg) {
        val currentMod = ((continuousHeading % 360f) + 360f) % 360f
        var delta = telemetry.deviceHeadingDeg - currentMod
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        continuousHeading += delta
    }

    val animatedHeading by animateFloatAsState(
        targetValue = continuousHeading,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

    val headingRounded = ((telemetry.deviceHeadingDeg.roundToInt() % 360) + 360) % 360
    val absOff = abs(telemetry.signedDeviationDeg).roundToInt()
    val a11yDescription = if (telemetry.isAligned) {
        "Qibla compass aligned at ${telemetry.qiblaBearingDeg.roundToInt()} degrees ${telemetry.compassCardinal}"
    } else {
        "Compass heading $headingRounded degrees, $absOff degrees off Qibla"
    }

    Box(
        modifier = modifier
            .size(dialSize)
            .aspectRatio(1f)
            .semantics { contentDescription = a11yDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension * 0.45f
            val innerFaceRadius = outerRadius * 0.87f
            val centerHubRadius = outerRadius * 0.34f

            val outerRingColor = if (telemetry.isAligned) SecondaryGold else Color(0xFF2D3A35)
            val faceColor = if (isDark) CompassDarkFace else CompassEmeraldFace

            // 1. Subtle outer halo & bezel ring
            drawCircle(
                color = if (telemetry.isAligned) {
                    SecondaryGold.copy(alpha = 0.14f)
                } else {
                    Color.Gray.copy(alpha = if (isDark) 0.12f else 0.08f)
                },
                radius = outerRadius * 1.07f,
                center = center
            )
            drawCircle(
                color = outerRingColor,
                radius = outerRadius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )

            // 2. Emerald inner compass face
            drawCircle(
                color = faceColor,
                radius = innerFaceRadius,
                center = center
            )

            // 3. Rotating North-referenced compass rose (Rub el Hizb + dashed degree ring + N marker)
            rotate(degrees = -animatedHeading, pivot = center) {
                drawRubElHizbStar(
                    center = center,
                    radius = innerFaceRadius * 0.78f,
                    fillColor = CompassStarTint.copy(alpha = 0.55f),
                    strokeColor = SecondaryGold.copy(alpha = 0.32f)
                )

                drawCircle(
                    color = SecondaryGold.copy(alpha = 0.45f),
                    radius = innerFaceRadius * 0.88f,
                    center = center,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f)
                    )
                )

                // Cardinal ticks (N, E, S, W)
                for (angle in listOf(0f, 90f, 180f, 270f)) {
                    rotate(degrees = angle, pivot = center) {
                        val isNorth = angle == 0f
                        drawLine(
                            color = if (isNorth) SecondaryGold else SecondaryGold.copy(alpha = 0.6f),
                            start = Offset(center.x, center.y - innerFaceRadius * 0.96f),
                            end = Offset(center.x, center.y - innerFaceRadius * 0.84f),
                            strokeWidth = if (isNorth) 3.dp.toPx() else 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // North indicator dot at 0°
                val northCenter = Offset(center.x, center.y - innerFaceRadius * 0.76f)
                drawCircle(
                    color = CompassEmeraldFace,
                    radius = 11.dp.toPx(),
                    center = northCenter
                )
                drawCircle(
                    color = SecondaryGold,
                    radius = 11.dp.toPx(),
                    center = northCenter,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // 4. Unaligned amber guidance arc from top chevron toward Qibla marker
            val qiblaRelativeAngle = telemetry.qiblaBearingDeg.toFloat() - animatedHeading
            val normalizedDelta = ((qiblaRelativeAngle + 540f) % 360f) - 180f
            if (!telemetry.isAligned && abs(normalizedDelta) > 3f) {
                val arcRadius = outerRadius * 0.94f
                drawArc(
                    color = CompassAmber,
                    startAngle = -90f,
                    sweepAngle = normalizedDelta,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 5. Golden Qibla Ray + Kaaba Monument Badge rotated to Qibla relative to phone top
            rotate(degrees = qiblaRelativeAngle, pivot = center) {
                val rayColor = if (telemetry.isAligned) SecondaryGold else CompassAmber
                drawLine(
                    color = rayColor,
                    start = Offset(center.x, center.y - centerHubRadius),
                    end = Offset(center.x, center.y - innerFaceRadius * 0.92f),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Arrowhead at tip of ray
                val tipY = center.y - innerFaceRadius * 0.94f
                val arrowPath = Path().apply {
                    moveTo(center.x, tipY)
                    lineTo(center.x - 7.dp.toPx(), tipY + 12.dp.toPx())
                    lineTo(center.x + 7.dp.toPx(), tipY + 12.dp.toPx())
                    close()
                }
                drawPath(arrowPath, color = rayColor)

                // Kaaba Monument Badge on outer rim
                val kaabaSize = 24.dp.toPx()
                val kaabaTopLeft = Offset(
                    center.x - kaabaSize / 2f,
                    center.y - outerRadius - kaabaSize * 0.35f
                )
                drawRoundRect(
                    color = Color(0xFF1A1C1E),
                    topLeft = kaabaTopLeft,
                    size = Size(kaabaSize, kaabaSize),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                drawRoundRect(
                    color = rayColor,
                    topLeft = kaabaTopLeft,
                    size = Size(kaabaSize, kaabaSize),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Gold Kiswah band across Kaaba icon
                drawLine(
                    color = SecondaryGold,
                    start = Offset(kaabaTopLeft.x + 3.dp.toPx(), kaabaTopLeft.y + kaabaSize * 0.32f),
                    end = Offset(kaabaTopLeft.x + kaabaSize - 3.dp.toPx(), kaabaTopLeft.y + kaabaSize * 0.32f),
                    strokeWidth = 2.2.dp.toPx()
                )
            }

            // 6. Fixed Top Device-Heading Chevron
            val chevronY = center.y - outerRadius - 12.dp.toPx()
            val chevronPath = Path().apply {
                moveTo(center.x, chevronY)
                lineTo(center.x - 6.dp.toPx(), chevronY + 10.dp.toPx())
                lineTo(center.x + 6.dp.toPx(), chevronY + 10.dp.toPx())
                close()
            }
            drawPath(
                path = chevronPath,
                color = if (telemetry.isAligned) SecondaryGold else Color.White.copy(alpha = 0.85f)
            )

            // 7. Center Digital Readout Hub
            drawCircle(
                color = if (isDark) Color(0xFF0E1D18) else Color(0xFF033528),
                radius = centerHubRadius,
                center = center
            )
            drawCircle(
                color = if (telemetry.isAligned) SecondaryGold else CompassAmber,
                radius = centerHubRadius,
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        // Center Digital Readout Text
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${headingRounded}°",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp
                ),
                color = Color.White
            )
            Text(
                text = telemetry.compassCardinal,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.85f)
            )
            Text(
                text = "${absOff}° off",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (telemetry.isAligned) CompassAlignedGreen else CompassAmber
            )
        }
    }
}

private fun DrawScope.drawRubElHizbStar(
    center: Offset,
    radius: Float,
    fillColor: Color,
    strokeColor: Color
) {
    val points = 16
    val innerRadius = radius * 0.62f
    val path = Path()
    for (i in 0 until points) {
        val r = if (i % 2 == 0) radius else innerRadius
        val angleRad = (i * 360.0 / points - 90.0) * PI / 180.0
        val x = center.x + (r * cos(angleRad)).toFloat()
        val y = center.y + (r * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = fillColor)
    drawPath(path = path, color = strokeColor, style = Stroke(width = 1.dp.toPx()))
}
