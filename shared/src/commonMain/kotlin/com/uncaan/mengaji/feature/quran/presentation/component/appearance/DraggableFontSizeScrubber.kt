package com.uncaan.mengaji.feature.quran.presentation.component.appearance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uncaan.mengaji.core.domain.model.AppearanceSettings
import com.uncaan.mengaji.theme.LocalIsDarkTheme
import com.uncaan.mengaji.theme.MeNgajiTheme
import com.uncaan.mengaji.theme.PrimaryGreen
import com.uncaan.mengaji.theme.PrimaryGreenDark
import com.uncaan.mengaji.theme.SecondaryGold
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Tactile draggable Arabic font size scrubber with floating tooltip, haptic detents, and `A−` / `A+` steppers.
 *
 * Implements the CMP-703 interaction specification:
 * - Continuous drag & tap-to-seek across `18sp..36sp` (`DEFAULT = 24sp`).
 * - 5 visual & haptic detents (`XS 18sp`, `S 21sp`, `Default 24sp`, `L 30sp`, `XL 36sp`) triggering
 *   [HapticFeedbackType.TextHandleMove] as the thumb crosses each threshold.
 * - Animated thumb (`22.dp -> 26.dp`) with translucent Emerald halo and `3.dp` Gold ring (`#D4AF37`).
 * - Floating readout tooltip pill anchored directly above the thumb while dragging so the user's
 *   finger never occludes the active value.
 * - Flanking `A−` and `A+` accessible stepper buttons (`48.dp × 48.dp` touch target, `±2sp` step).
 * - Full accessibility semantics (`setProgress`, `stateDescription`) for TalkBack / VoiceOver.
 *
 * @param arabicFontSizeSp Active draft or committed Arabic font size in sp (`18f..36f`).
 * @param onValueChange Instant 60fps callback invoked during drag/tap/stepper updates.
 * @param onValueChangeFinished Persistence callback invoked on drag release, tap completion, or stepper tap.
 * @param onDragStateChanged Callback reporting whether the user is actively dragging the thumb.
 * @param modifier Layout modifier applied to the root column.
 * @see AppearanceSettings
 * @see LiveAyahPreviewCard
 */
@Composable
fun DraggableFontSizeScrubber(
    arabicFontSizeSp: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (Float) -> Unit,
    onDragStateChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val clampedValue = AppearanceSettings.clampArabicSp(arabicFontSizeSp)
    val tierLabel = AppearanceSettings.tierLabelForArabic(clampedValue)
    val readoutText = "${clampedValue.roundToInt()}sp · $tierLabel"

    var isDragging by remember { mutableStateOf(false) }
    var lastDetentTriggered by remember { mutableStateOf<Float?>(null) }
    var tooltipWidthPx by remember { mutableIntStateOf(0) }

    val latestValue by rememberUpdatedState(clampedValue)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    val latestOnDragStateChanged by rememberUpdatedState(onDragStateChanged)

    val minSp = AppearanceSettings.MIN_ARABIC_SP
    val maxSp = AppearanceSettings.MAX_ARABIC_SP
    val spanSp = maxSp - minSp
    val progress = ((clampedValue - minSp) / spanSp).coerceIn(0f, 1f)

    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 13.dp else 11.dp,
        label = "ScrubberThumbRadius"
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.16f else 0f,
        label = "ScrubberHaloAlpha"
    )

    val activeTrackColor = if (isDark) MaterialTheme.colorScheme.primary else PrimaryGreen
    val inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
    val haloColor = if (isDark) MaterialTheme.colorScheme.primary else PrimaryGreen

    fun checkAndTriggerDetentHaptic(candidateSp: Float) {
        val nearestDetent = AppearanceSettings.DETENT_VALUES_SP.firstOrNull { detent ->
            abs(candidateSp - detent) <= DETENT_SNAP_THRESHOLD_SP
        }
        if (nearestDetent != null && nearestDetent != lastDetentTriggered) {
            lastDetentTriggered = nearestDetent
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (nearestDetent == null) {
            lastDetentTriggered = null
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Section Header Row: Label + Active Readout Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Arabic Font Size",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isDark) PrimaryGreenDark else PrimaryGreen
            ) {
                Text(
                    text = readoutText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = if (isDark) SecondaryGold else Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Main Interactive Row: [A-] [Track + Floating Tooltip] [A+]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            // Decrease Stepper (A−) — 48.dp touch target
            FontStepperButton(
                label = "A",
                fontSizeSp = 13f,
                contentDesc = "Decrease Arabic font size",
                enabled = clampedValue > minSp,
                onClick = {
                    val next = AppearanceSettings.clampArabicSp(
                        clampedValue - AppearanceSettings.STEP_ARABIC_SP
                    )
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(next)
                    onValueChangeFinished(next)
                }
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Center Column: Floating Tooltip Overlay + Custom Tactile Track
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(82.dp)
            ) {
                val trackWidthPx = with(density) { maxWidth.toPx() }
                val horizontalPaddingPx = with(density) { 14.dp.toPx() }
                val usableWidthPx = (trackWidthPx - horizontalPaddingPx * 2f).coerceAtLeast(1f)
                val thumbCenterXPx = horizontalPaddingPx + (progress * usableWidthPx)

                fun xToSp(xPx: Float): Float {
                    val fraction = ((xPx - horizontalPaddingPx) / usableWidthPx).coerceIn(0f, 1f)
                    return AppearanceSettings.clampArabicSp(minSp + fraction * spanSp)
                }

                // Floating DragValueTooltip anchored directly above thumb
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val clampedTooltipX = (thumbCenterXPx - tooltipWidthPx / 2f)
                        .roundToInt()
                        .coerceIn(0, (trackWidthPx.roundToInt() - tooltipWidthPx).coerceAtLeast(0))

                    androidx.compose.animation.AnimatedVisibility(
                        visible = isDragging,
                        enter = fadeIn() + scaleIn(initialScale = 0.85f),
                        exit = fadeOut() + scaleOut(targetScale = 0.85f),
                        modifier = Modifier
                            .offset { IntOffset(x = clampedTooltipX, y = 0) }
                            .onSizeChanged { tooltipWidthPx = it.width }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrimaryGreen,
                            border = BorderStroke(1.5.dp, SecondaryGold),
                            shadowElevation = 4.dp
                        ) {
                            Text(
                                text = readoutText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Tactile Track & Animated Thumb Canvas (48.dp tall touch strip at bottom)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(48.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Arabic font size slider"
                            stateDescription = "${clampedValue.roundToInt()}sp, $tierLabel"
                            setProgress { targetProgress ->
                                val next = AppearanceSettings.clampArabicSp(
                                    minSp + targetProgress.coerceIn(0f, 1f) * spanSp
                                )
                                latestOnValueChange(next)
                                latestOnValueChangeFinished(next)
                                true
                            }
                        }
                        .pointerInput(usableWidthPx) {
                            detectTapGestures { tapOffset ->
                                val next = xToSp(tapOffset.x)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnValueChange(next)
                                latestOnValueChangeFinished(next)
                            }
                        }
                        .pointerInput(usableWidthPx) {
                            var activeDragSp = latestValue
                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    isDragging = true
                                    latestOnDragStateChanged(true)
                                    val next = xToSp(startOffset.x)
                                    activeDragSp = next
                                    checkAndTriggerDetentHaptic(next)
                                    latestOnValueChange(next)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val next = xToSp(change.position.x)
                                    activeDragSp = next
                                    checkAndTriggerDetentHaptic(next)
                                    latestOnValueChange(next)
                                },
                                onDragEnd = {
                                    isDragging = false
                                    latestOnDragStateChanged(false)
                                    latestOnValueChangeFinished(activeDragSp)
                                },
                                onDragCancel = {
                                    isDragging = false
                                    latestOnDragStateChanged(false)
                                    latestOnValueChangeFinished(activeDragSp)
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val centerY = size.height / 2f
                        val trackHeightPx = 6.dp.toPx()
                        val trackTop = centerY - trackHeightPx / 2f
                        val startX = horizontalPaddingPx
                        val endX = size.width - horizontalPaddingPx
                        val totalTrackWidth = (endX - startX).coerceAtLeast(1f)
                        val activeX = startX + progress * totalTrackWidth

                        // Inactive Track
                        drawRoundRect(
                            color = inactiveTrackColor,
                            topLeft = Offset(startX, trackTop),
                            size = Size(totalTrackWidth, trackHeightPx),
                            cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)
                        )

                        // Active Track
                        drawRoundRect(
                            color = activeTrackColor,
                            topLeft = Offset(startX, trackTop),
                            size = Size((activeX - startX).coerceAtLeast(0f), trackHeightPx),
                            cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)
                        )

                        // 5 Detent Dots
                        val detentDotRadius = 2.5.dp.toPx()
                        AppearanceSettings.DETENT_VALUES_SP.forEach { detentSp ->
                            val detentFraction = ((detentSp - minSp) / spanSp).coerceIn(0f, 1f)
                            val dotX = startX + detentFraction * totalTrackWidth
                            val isPassed = detentSp <= clampedValue + 0.01f
                            drawCircle(
                                color = if (isPassed) SecondaryGold else inactiveTrackColor.copy(alpha = 0.9f),
                                radius = detentDotRadius,
                                center = Offset(dotX, centerY)
                            )
                        }

                        // Translucent Emerald Halo during active drag
                        if (haloAlpha > 0f) {
                            drawCircle(
                                color = haloColor.copy(alpha = haloAlpha),
                                radius = 21.dp.toPx(),
                                center = Offset(activeX, centerY)
                            )
                        }

                        // White Thumb Core + 3.dp Gold Ring
                        val thumbRadiusPx = thumbRadius.toPx()
                        drawCircle(
                            color = Color.White,
                            radius = thumbRadiusPx,
                            center = Offset(activeX, centerY)
                        )
                        drawCircle(
                            color = SecondaryGold,
                            radius = thumbRadiusPx,
                            center = Offset(activeX, centerY),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Increase Stepper (A+) — 48.dp touch target
            FontStepperButton(
                label = "A",
                fontSizeSp = 21f,
                contentDesc = "Increase Arabic font size",
                enabled = clampedValue < maxSp,
                onClick = {
                    val next = AppearanceSettings.clampArabicSp(
                        clampedValue + AppearanceSettings.STEP_ARABIC_SP
                    )
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(next)
                    onValueChangeFinished(next)
                }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Bottom Detent Labels Row aligned directly beneath each detent dot on the track
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 56.dp)
                .height(18.dp)
        ) {
            val rowWidthPx = with(density) { maxWidth.toPx() }
            val padPx = with(density) { 14.dp.toPx() }
            val usablePx = (rowWidthPx - padPx * 2f).coerceAtLeast(1f)

            DETENT_SPECS.forEach { (detentSp, shortLabel, fullTier) ->
                val isCurrentTier = tierLabel == fullTier
                val fraction = ((detentSp - minSp) / spanSp).coerceIn(0f, 1f)
                val centerPx = padPx + fraction * usablePx
                var labelWidthPx by remember(shortLabel) { mutableIntStateOf(0) }
                val xOffset = (centerPx - labelWidthPx / 2f)
                    .roundToInt()
                    .coerceIn(0, (rowWidthPx.roundToInt() - labelWidthPx).coerceAtLeast(0))

                Text(
                    text = shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isCurrentTier) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp
                    ),
                    color = if (isCurrentTier) {
                        if (isDark) SecondaryGold else PrimaryGreen
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .offset { IntOffset(x = xOffset, y = 0) }
                        .onSizeChanged { labelWidthPx = it.width }
                )
            }
        }
    }
}

@Composable
private fun FontStepperButton(
    label: String,
    fontSizeSp: Float,
    contentDesc: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        isDark -> SecondaryGold
        else -> PrimaryGreen
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .size(48.dp)
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
            }
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSizeSp.sp
                ),
                color = contentColor
            )
        }
    }
}

private const val DETENT_SNAP_THRESHOLD_SP: Float = 0.4f

private val DETENT_SPECS: List<Triple<Float, String, String>> = listOf(
    Triple(18f, "XS", "Extra Small"),
    Triple(21f, "S", "Small"),
    Triple(24f, "Default", "Default"),
    Triple(30f, "L", "Large"),
    Triple(36f, "XL", "Extra Large")
)

@Preview
@Composable
private fun DraggableFontSizeScrubberLightPreview() {
    MeNgajiTheme(darkTheme = false) {
        Surface {
            DraggableFontSizeScrubber(
                arabicFontSizeSp = 24f,
                onValueChange = {},
                onValueChangeFinished = {},
                onDragStateChanged = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview
@Composable
private fun DraggableFontSizeScrubberDarkPreview() {
    MeNgajiTheme(darkTheme = true) {
        Surface {
            DraggableFontSizeScrubber(
                arabicFontSizeSp = 32f,
                onValueChange = {},
                onValueChangeFinished = {},
                onDragStateChanged = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
