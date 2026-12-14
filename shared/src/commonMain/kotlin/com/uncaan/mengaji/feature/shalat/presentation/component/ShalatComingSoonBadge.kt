package com.uncaan.mengaji.feature.shalat.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uncaan.mengaji.theme.LocalIsDarkTheme
import com.uncaan.mengaji.theme.SecondaryGold
import com.uncaan.mengaji.theme.SecondaryGoldLight
import com.uncaan.mengaji.theme.TextPrimaryLight

/**
 * Status badge displaying the "Coming Soon" tag.
 *
 * Styled as an Islamic gold-tinted pill surface with rounded borders to indicate upcoming
 * feature readiness.
 *
 * @param modifier The layout modifier applied to the badge.
 */
@Composable
fun ShalatComingSoonBadge(
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) SecondaryGold.copy(alpha = 0.18f) else SecondaryGoldLight.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, SecondaryGold),
        modifier = modifier
    ) {
        Text(
            text = "Coming Soon",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (isDark) SecondaryGold else TextPrimaryLight,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
