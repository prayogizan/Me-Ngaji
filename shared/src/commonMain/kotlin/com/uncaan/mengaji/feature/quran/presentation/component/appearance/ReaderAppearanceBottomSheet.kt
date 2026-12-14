package com.uncaan.mengaji.feature.quran.presentation.component.appearance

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uncaan.mengaji.core.domain.model.AppThemeMode
import com.uncaan.mengaji.core.domain.model.AppearanceSettings
import com.uncaan.mengaji.theme.LocalIsDarkTheme
import com.uncaan.mengaji.theme.MeNgajiTheme
import com.uncaan.mengaji.theme.PrimaryGreen
import com.uncaan.mengaji.theme.PrimaryGreenDark
import kotlin.math.roundToInt

/**
 * Modal bottom sheet presenting the unified **Display & Theme** reader appearance controls (CMP-703).
 *
 * Maintains local draft font-size state while the user drags [DraggableFontSizeScrubber] so
 * [LiveAyahPreviewCard] renders at 60fps without triggering disk writes or full-screen reader
 * recompositions on every drag pixel. Commits the final size on drag end, tap-to-seek, or stepper tap.
 *
 * @param isVisible Whether the bottom sheet is currently displayed.
 * @param appearanceSettings Current persisted [AppearanceSettings].
 * @param onFontSizeCommitted Callback invoked when the user finishes selecting a new Arabic font size.
 * @param onResetFontSize Callback invoked when the user taps the one-tap `Reset` button.
 * @param onSelectThemeMode Callback invoked immediately when the user selects Light, Dark, or System.
 * @param onDismiss Callback invoked when the user dismisses the bottom sheet.
 * @param modifier Layout modifier applied to the modal bottom sheet.
 * @see LiveAyahPreviewCard
 * @see DraggableFontSizeScrubber
 * @see ThemeModeSelectorRow
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderAppearanceBottomSheet(
    isVisible: Boolean,
    appearanceSettings: AppearanceSettings,
    onFontSizeCommitted: (Float) -> Unit,
    onResetFontSize: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        ReaderAppearanceSheetContent(
            appearanceSettings = appearanceSettings,
            onFontSizeCommitted = onFontSizeCommitted,
            onResetFontSize = onResetFontSize,
            onSelectThemeMode = onSelectThemeMode
        )
    }
}

/**
 * Stateless/previewable inner content of [ReaderAppearanceBottomSheet].
 *
 * @param appearanceSettings Current persisted [AppearanceSettings].
 * @param onFontSizeCommitted Callback invoked when the user commits a new Arabic font size.
 * @param onResetFontSize Callback invoked when the user taps `Reset`.
 * @param onSelectThemeMode Callback invoked when the user taps a theme mode card.
 * @param modifier Layout modifier applied to the content column.
 */
@Composable
fun ReaderAppearanceSheetContent(
    appearanceSettings: AppearanceSettings,
    onFontSizeCommitted: (Float) -> Unit,
    onResetFontSize: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    var draftArabicSp by remember(appearanceSettings.arabicFontSizeSp) {
        mutableFloatStateOf(appearanceSettings.arabicFontSizeSp)
    }
    var isDragging by remember { mutableStateOf(false) }

    val liveTranslationSp = AppearanceSettings.translationForArabic(draftArabicSp)
    val isDefaultSize = draftArabicSp.roundToInt() == AppearanceSettings.DEFAULT_ARABIC_SP.roundToInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        // Header Row: Title, Subtitle & Accessible Reset Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Display & Theme",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Customize reading comfort in real time",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Accessible Reset Button (>= 48.dp touch height)
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .semantics {
                        contentDescription = "Reset font size to default"
                        role = Role.Button
                    }
                    .clickable(enabled = !isDefaultSize) {
                        draftArabicSp = AppearanceSettings.DEFAULT_ARABIC_SP
                        onResetFontSize()
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) {
                        PrimaryGreenDark.copy(alpha = if (isDefaultSize) 0.4f else 0.9f)
                    } else {
                        PrimaryGreen.copy(alpha = if (isDefaultSize) 0.05f else 0.12f)
                    }
                ) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = if (isDefaultSize) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live Al-Fatihah 1:1 Preview Card
        LiveAyahPreviewCard(
            arabicFontSizeSp = draftArabicSp,
            translationFontSizeSp = liveTranslationSp,
            isDragging = isDragging
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Tactile Draggable Font Size Scrubber
        DraggableFontSizeScrubber(
            arabicFontSizeSp = draftArabicSp,
            onValueChange = { draftArabicSp = it },
            onValueChangeFinished = { committed -> onFontSizeCommitted(committed) },
            onDragStateChanged = { dragging -> isDragging = dragging }
        )

        Spacer(modifier = Modifier.height(16.dp))

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            thickness = 1.dp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 3-Way Theme Mode Selector (Light / Dark / System)
        ThemeModeSelectorRow(
            selectedMode = appearanceSettings.themeMode,
            onSelectMode = onSelectThemeMode
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Preview
@Composable
private fun ReaderAppearanceSheetContentLightPreview() {
    MeNgajiTheme(darkTheme = false) {
        Surface {
            ReaderAppearanceSheetContent(
                appearanceSettings = AppearanceSettings(),
                onFontSizeCommitted = {},
                onResetFontSize = {},
                onSelectThemeMode = {}
            )
        }
    }
}

@Preview
@Composable
private fun ReaderAppearanceSheetContentDarkPreview() {
    MeNgajiTheme(darkTheme = true) {
        Surface {
            ReaderAppearanceSheetContent(
                appearanceSettings = AppearanceSettings(
                    arabicFontSizeSp = 32f,
                    translationFontSizeSp = AppearanceSettings.translationForArabic(32f),
                    themeMode = AppThemeMode.DARK
                ),
                onFontSizeCommitted = {},
                onResetFontSize = {},
                onSelectThemeMode = {}
            )
        }
    }
}
