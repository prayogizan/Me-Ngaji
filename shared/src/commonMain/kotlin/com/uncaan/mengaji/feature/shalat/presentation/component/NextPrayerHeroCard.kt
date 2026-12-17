package com.uncaan.mengaji.feature.shalat.presentation.component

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uncaan.mengaji.feature.shalat.domain.model.DailyPrayerSchedule
import com.uncaan.mengaji.feature.shalat.domain.model.QiblaTelemetry
import com.uncaan.mengaji.theme.SecondaryGold
import com.uncaan.mengaji.theme.SecondaryGoldLight
import com.uncaan.mengaji.theme.getQuranArabicTextStyle
import mengaji.shared.generated.resources.Res
import mengaji.shared.generated.resources.ic_compass
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

private val HeroEmeraldStart = Color(0xFF044736)
private val HeroEmeraldEnd = Color(0xFF065F46)
private val HeroDarkPill = Color(0xFF033528)

/**
 * High-contrast Islamic Emerald & Gold Hero Card displaying the immediate next prayer,
 * live `HH:MM:SS` countdown, Hijri + Gregorian date, elapsed window progress bar,
 * 1-tap Qibla CTA, and daily prayer check-in tally.
 *
 * Matches Figma Screen 01 (`node-id=3-22`) and Adaptive Split-Pane (`node-id=5-216`).
 *
 * @param schedule Active today's [DailyPrayerSchedule].
 * @param countdownFormatted Live `HH:MM:SS` countdown string.
 * @param checkedInCount Number of obligatory prayers prayed today (`0..5`).
 * @param qiblaTelemetry Optional Qibla telemetry for the 1-tap bearing CTA pill.
 * @param compactForSplitPane When `true`, hides the Qibla CTA pill because Qibla is already visible side-by-side.
 * @param onLocationClick Invoked when the user taps the city location chip.
 * @param onQiblaCtaClick Invoked when the user taps the `Qibla 295° WNW →` CTA pill.
 * @param modifier Layout modifier applied to the hero container.
 */
@Composable
fun NextPrayerHeroCard(
    schedule: DailyPrayerSchedule,
    countdownFormatted: String,
    checkedInCount: Int,
    qiblaTelemetry: QiblaTelemetry?,
    compactForSplitPane: Boolean = false,
    onLocationClick: () -> Unit,
    onQiblaCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nextPrayer = schedule.nextPrayer
    val prevPrayer = schedule.previousPrayer
    val elapsedPercent = (schedule.elapsedWindowFraction * 100f).roundToInt().coerceIn(0, 100)
    val tzLabel = schedule.location.timeZoneLabel

    val cardA11y = buildString {
        append("Next prayer ")
        append(nextPrayer?.type?.displayName ?: "")
        append(" at ")
        append(nextPrayer?.formattedTime ?: "")
        append(" in ")
        append(countdownFormatted)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(HeroEmeraldStart, HeroEmeraldEnd)))
            .semantics { contentDescription = cardA11y }
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Gold Countdown Pill + Tappable Location Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SecondaryGold
                ) {
                    Text(
                        text = "NEXT PRAYER • IN $countdownFormatted",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp
                        ),
                        color = Color(0xFF1A1C1E),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = HeroDarkPill,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onLocationClick)
                ) {
                    Text(
                        text = "📍 ${schedule.location.shortLabel} ▾",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        maxLines = 1
                    )
                }
            }

            // Middle Row: Prayer Name + Time on left, RTL Arabic Calligraphy on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = nextPrayer?.type?.displayName ?: "Fajr",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${nextPrayer?.formattedTime ?: "--:--"} $tzLabel",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = SecondaryGoldLight,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Text(
                        text = "${schedule.hijriDate.formatted()} • ${schedule.gregorianLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = nextPrayer?.type?.arabicName ?: "الفجر",
                        style = getQuranArabicTextStyle().copy(
                            fontSize = 30.sp,
                            lineHeight = 40.sp
                        ),
                        color = SecondaryGoldLight
                    )
                }
            }

            // Elapsed Window Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { schedule.elapsedWindowFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = SecondaryGold,
                    trackColor = Color.White.copy(alpha = 0.22f),
                    strokeCap = StrokeCap.Round
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = prevPrayer?.let { "${it.type.displayName} ${it.formattedTime}" } ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = "$elapsedPercent% elapsed • ${nextPrayer?.type?.displayName ?: ""} ${nextPrayer?.formattedTime ?: ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryGoldLight
                    )
                }
            }

            // Bottom Action Row: 1-Tap Qibla CTA + Non-Guilt Prayed Today Counter
            if (!compactForSplitPane) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bearingText = qiblaTelemetry?.let {
                        "Qibla ${it.qiblaBearingDeg.roundToInt()}° ${it.compassCardinal} →"
                    } ?: "Qibla Compass →"

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SecondaryGold,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onQiblaCtaClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_compass),
                                contentDescription = null,
                                tint = Color(0xFF1A1C1E),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = bearingText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1A1C1E)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = HeroDarkPill
                    ) {
                        Text(
                            text = "✓ $checkedInCount/5 Prayed Today",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
