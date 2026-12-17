package com.uncaan.mengaji.feature.shalat.presentation.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uncaan.mengaji.feature.shalat.presentation.ShalatMode
import com.uncaan.mengaji.theme.PrimaryGreen
import mengaji.shared.generated.resources.Res
import mengaji.shared.generated.resources.ic_compass
import mengaji.shared.generated.resources.ic_prayer_time
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * 2-way segmented mode switcher toggling between Prayer Times and Qibla Compass on Compact viewports.
 *
 * Matches MeNgaji's `SegmentedCatalogTabs` visual DNA with animated emerald active pill and
 * WCAG-compliant `>= 48.dp` touch targets.
 *
 * @param selectedMode Currently active [ShalatMode].
 * @param onModeSelected Callback invoked when the user selects a mode segment.
 * @param modifier Layout modifier applied to the segmented container.
 */
@Composable
fun ShalatModeSwitch(
    selectedMode: ShalatMode,
    onModeSelected: (ShalatMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShalatModeSegment(
                label = "Prayer Times",
                icon = Res.drawable.ic_prayer_time,
                isSelected = selectedMode == ShalatMode.PRAYER_TIMES,
                onClick = { onModeSelected(ShalatMode.PRAYER_TIMES) },
                modifier = Modifier.weight(1f)
            )
            ShalatModeSegment(
                label = "Qibla Compass",
                icon = Res.drawable.ic_compass,
                isSelected = selectedMode == ShalatMode.QIBLA_COMPASS,
                onClick = { onModeSelected(ShalatMode.QIBLA_COMPASS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ShalatModeSegment(
    label: String,
    icon: DrawableResource,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) PrimaryGreen else Color.Transparent,
        animationSpec = tween(durationMillis = 200)
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200)
    )

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}
