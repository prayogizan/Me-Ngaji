package com.uncaan.mengaji.feature.quran.presentation.component.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uncaan.mengaji.core.domain.model.AppThemeMode
import com.uncaan.mengaji.theme.BackgroundDark
import com.uncaan.mengaji.theme.LocalIsDarkTheme
import com.uncaan.mengaji.theme.MeNgajiTheme
import com.uncaan.mengaji.theme.MushafInkDark
import com.uncaan.mengaji.theme.MushafPaperDark
import com.uncaan.mengaji.theme.MushafPaperLight
import com.uncaan.mengaji.theme.PrimaryGreen
import com.uncaan.mengaji.theme.SecondaryGold

/**
 * Three-way visual theme selector row for [AppThemeMode.LIGHT], [AppThemeMode.DARK], and [AppThemeMode.SYSTEM].
 *
 * Displays three equal-weight miniature preview cards that immediately apply the chosen theme
 * across the entire MeNgaji app. Active cards highlight with a `2.dp` Emerald/Gold border and
 * a circular Gold checkmark badge.
 *
 * @param selectedMode Currently active [AppThemeMode].
 * @param onSelectMode Callback invoked immediately when the user taps a theme card.
 * @param modifier Layout modifier applied to the root column.
 * @see AppThemeMode
 * @see ReaderAppearanceBottomSheet
 */
@Composable
fun ThemeModeSelectorRow(
    selectedMode: AppThemeMode,
    onSelectMode: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Appearance Theme",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Applies across app",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemePreviewCard(
                mode = AppThemeMode.LIGHT,
                label = "Light",
                isSelected = selectedMode == AppThemeMode.LIGHT,
                onClick = { onSelectMode(AppThemeMode.LIGHT) },
                modifier = Modifier.weight(1f)
            )
            ThemePreviewCard(
                mode = AppThemeMode.DARK,
                label = "Dark",
                isSelected = selectedMode == AppThemeMode.DARK,
                onClick = { onSelectMode(AppThemeMode.DARK) },
                modifier = Modifier.weight(1f)
            )
            ThemePreviewCard(
                mode = AppThemeMode.SYSTEM,
                label = "System",
                isSelected = selectedMode == AppThemeMode.SYSTEM,
                onClick = { onSelectMode(AppThemeMode.SYSTEM) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ThemePreviewCard(
    mode: AppThemeMode,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val activeBorderColor = if (isDark) SecondaryGold else PrimaryGreen
    val cardBackground = when {
        isSelected && isDark -> MushafPaperDark.copy(alpha = 0.6f)
        isSelected -> PrimaryGreen.copy(alpha = 0.08f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val border = if (isSelected) {
        BorderStroke(2.dp, activeBorderColor)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        modifier = modifier
            .height(94.dp)
            .semantics {
                contentDescription = "$label theme"
                role = Role.RadioButton
                selected = isSelected
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = cardBackground,
        border = border
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Miniature UI Skeleton Preview + Optional Checkmark Badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                MiniatureThemeSkeleton(
                    mode = mode,
                    modifier = Modifier.fillMaxSize()
                )

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(SecondaryGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✓",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            ),
                            color = Color(0xFF121413)
                        )
                    }
                }
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp
                ),
                color = if (isSelected) {
                    if (isDark) SecondaryGold else PrimaryGreen
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun MiniatureThemeSkeleton(
    mode: AppThemeMode,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    when (mode) {
        AppThemeMode.LIGHT -> {
            Column(
                modifier = modifier
                    .clip(shape)
                    .background(MushafPaperLight)
                    .border(0.5.dp, Color(0xFFD5DDD8), shape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .background(PrimaryGreen)
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(PrimaryGreen.copy(alpha = 0.7f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(SecondaryGold)
                    )
                }
            }
        }
        AppThemeMode.DARK -> {
            Column(
                modifier = modifier
                    .clip(shape)
                    .background(BackgroundDark)
                    .border(0.5.dp, Color(0xFF38403C), shape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .background(MushafPaperDark)
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MushafInkDark.copy(alpha = 0.85f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(SecondaryGold)
                    )
                }
            }
        }
        AppThemeMode.SYSTEM -> {
            Row(
                modifier = modifier
                    .clip(shape)
                    .border(0.5.dp, Color(0xFF8C9690), shape)
            ) {
                // Left Light Half
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MushafPaperLight)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .background(PrimaryGreen)
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 10.dp)
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(PrimaryGreen.copy(alpha = 0.7f))
                    )
                }
                // Right Dark Half
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(BackgroundDark)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .background(MushafPaperDark)
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 10.dp)
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MushafInkDark.copy(alpha = 0.85f))
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun ThemeModeSelectorRowLightPreview() {
    MeNgajiTheme(darkTheme = false) {
        Surface {
            ThemeModeSelectorRow(
                selectedMode = AppThemeMode.LIGHT,
                onSelectMode = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview
@Composable
private fun ThemeModeSelectorRowDarkPreview() {
    MeNgajiTheme(darkTheme = true) {
        Surface {
            ThemeModeSelectorRow(
                selectedMode = AppThemeMode.DARK,
                onSelectMode = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
