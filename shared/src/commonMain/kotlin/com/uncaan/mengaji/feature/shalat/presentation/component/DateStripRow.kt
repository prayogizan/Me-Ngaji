package com.uncaan.mengaji.feature.shalat.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uncaan.mengaji.feature.shalat.presentation.DateStripDay
import com.uncaan.mengaji.theme.PrimaryGreen
import com.uncaan.mengaji.theme.SecondaryGold
import kotlinx.datetime.LocalDate

/**
 * 7-day horizontal compact date selector with previous/next week navigation arrows.
 *
 * Allows instant inspection of past or upcoming days (such as tomorrow's Fajr or Friday Jumu'ah)
 * without disturbing today's active countdown hero banner.
 *
 * @param weekDays Ordered 7-day list (`Sun..Sat`).
 * @param onDateSelected Callback invoked when a day chip is tapped.
 * @param onShiftWeek Callback invoked with `-7` or `+7` when week arrows are tapped.
 * @param modifier Layout modifier applied to the strip container.
 */
@Composable
fun DateStripRow(
    weekDays: List<DateStripDay>,
    onDateSelected: (LocalDate) -> Unit,
    onShiftWeek: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            WeekArrowButton(
                symbol = "‹",
                description = "Previous week",
                onClick = { onShiftWeek(-7) }
            )

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                weekDays.forEach { day ->
                    DateStripChip(
                        day = day,
                        onClick = { onDateSelected(day.date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            WeekArrowButton(
                symbol = "›",
                description = "Next week",
                onClick = { onShiftWeek(7) }
            )
        }
    }
}

@Composable
private fun WeekArrowButton(
    symbol: String,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 36.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DateStripChip(
    day: DateStripDay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (day.isSelected) PrimaryGreen else Color.Transparent
    val weekdayColor = if (day.isSelected) {
        Color.White.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dayNumberColor = if (day.isSelected) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = day.dayShortName,
            style = MaterialTheme.typography.labelSmall,
            color = weekdayColor,
            maxLines = 1
        )
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = dayNumberColor,
            maxLines = 1
        )
        if (day.isToday) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (day.isSelected) SecondaryGold else PrimaryGreen)
            )
        }
    }
}
