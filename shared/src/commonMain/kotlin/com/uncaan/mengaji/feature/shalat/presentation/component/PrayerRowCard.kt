package com.uncaan.mengaji.feature.shalat.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uncaan.mengaji.feature.shalat.domain.model.AlertType
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerTimeEntry
import com.uncaan.mengaji.theme.PrimaryGreen
import com.uncaan.mengaji.theme.PrimaryGreenLight
import com.uncaan.mengaji.theme.SecondaryGold
import com.uncaan.mengaji.theme.getQuranArabicTextStyle
import mengaji.shared.generated.resources.Res
import mengaji.shared.generated.resources.ic_adhan_bell
import mengaji.shared.generated.resources.ic_notification_active
import org.jetbrains.compose.resources.painterResource

/**
 * Renders an obligatory daily prayer row (`Fajr`, `Dhuhr`, `Asr`, `Maghrib`, `Isha`) across
 * three distinct semantic visual states:
 * - **Passed:** Muted tint with tappable green check-in badge (`Prayed` toggle).
 * - **Next / Active:** `1.5.dp` Gold border (`#D4AF37`), warm cream (`#FFFBEB` Light / `#0A2E24` Dark)
 *   container, `NEXT` gold pill badge, and solid emerald filled Adhan bell button.
 * - **Upcoming:** Crisp surface card with outlined Adhan bell button.
 *
 * @param entry Computed [PrayerTimeEntry] domain data.
 * @param nextPrayerRelativeLabel Relative time label shown under the active `NEXT` row.
 * @param onToggleCheckIn Invoked when the user taps the leading check-in badge on a prayer.
 * @param onBellClick Invoked when the user taps the trailing Adhan alert icon button.
 * @param modifier Layout modifier applied to the row card.
 */
@Composable
fun PrayerRowCard(
    entry: PrayerTimeEntry,
    nextPrayerRelativeLabel: String,
    onToggleCheckIn: () -> Unit,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    val containerColor = when {
        entry.isNext -> if (isDark) Color(0xFF0A2E24) else Color(0xFFFFFBEB)
        entry.isPassed -> MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.85f)
        else -> MaterialTheme.colorScheme.surface
    }

    val borderStroke = when {
        entry.isNext -> BorderStroke(1.5.dp, SecondaryGold)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    }

    val titleColor = when {
        entry.isPassed && !entry.isNext -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    val timeColor = when {
        entry.isNext -> if (isDark) SecondaryGold else PrimaryGreen
        entry.isPassed -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    val subLabel = when {
        entry.isNext && nextPrayerRelativeLabel.isNotBlank() ->
            "$nextPrayerRelativeLabel • ${entry.alertConfig.alertType.displayName}"
        entry.isCheckedIn -> "Prayed • ${entry.alertConfig.alertType.displayName}"
        entry.isPassed -> "Passed • ${entry.alertConfig.alertType.displayName}"
        else -> entry.alertConfig.summaryLabel()
    }

    val rowSemantics = "${entry.type.displayName} at ${entry.formattedTime}, $subLabel"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = borderStroke,
        shadowElevation = if (entry.isNext) 2.dp else 0.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = rowSemantics }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Leading Status / Check-In Badge (48dp touch target)
            val badgeBg = when {
                entry.isNext -> SecondaryGold
                entry.isCheckedIn -> PrimaryGreen.copy(alpha = 0.16f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg)
                    .clickable(onClick = onToggleCheckIn)
                    .semantics {
                        contentDescription = if (entry.isCheckedIn) {
                            "Unmark ${entry.type.displayName} as prayed"
                        } else {
                            "Mark ${entry.type.displayName} as prayed"
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        entry.isCheckedIn -> "✓"
                        entry.isNext -> "☀"
                        else -> "◌"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        entry.isNext -> Color(0xFF1A1C1E)
                        entry.isCheckedIn -> if (isDark) PrimaryGreenLight else PrimaryGreen
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            // Center Metadata: English + Arabic Name + NEXT Badge + Status Sub-label
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = entry.type.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = titleColor
                    )

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = entry.type.arabicName,
                            style = getQuranArabicTextStyle().copy(
                                fontSize = 18.sp,
                                lineHeight = 24.sp
                            ),
                            color = if (entry.isNext) {
                                if (isDark) SecondaryGold else PrimaryGreen
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    if (entry.isNext) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SecondaryGold
                        ) {
                            Text(
                                text = "NEXT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFF1A1C1E),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (entry.isNext) {
                        if (isDark) PrimaryGreenLight else PrimaryGreen
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
            }

            // Exact Time
            Text(
                text = entry.formattedTime,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = timeColor
            )

            // Trailing Adhan Bell Button (48dp touch target)
            val isMuted = entry.alertConfig.alertType == AlertType.SILENT
            val bellBg = when {
                entry.isNext && !isMuted -> PrimaryGreen
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            }
            val bellTint = when {
                entry.isNext && !isMuted -> Color.White
                isMuted -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                else -> if (isDark) PrimaryGreenLight else PrimaryGreen
            }
            val bellIcon = if (entry.alertConfig.alertType == AlertType.FULL_ADHAN) {
                Res.drawable.ic_notification_active
            } else {
                Res.drawable.ic_adhan_bell
            }

            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bellBg)
                    .clickable(onClick = onBellClick)
                    .semantics {
                        contentDescription = "Configure ${entry.type.displayName} alert"
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(bellIcon),
                    contentDescription = null,
                    tint = bellTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
