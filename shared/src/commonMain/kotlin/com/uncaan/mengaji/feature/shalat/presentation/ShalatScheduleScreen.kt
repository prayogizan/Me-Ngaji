package com.uncaan.mengaji.feature.shalat.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uncaan.mengaji.core.ui.FOLDABLE_HINGE_GUTTER
import com.uncaan.mengaji.core.ui.LocalWindowWidthClass
import com.uncaan.mengaji.core.ui.MeNgajiWindowWidthClass
import com.uncaan.mengaji.feature.shalat.domain.model.PrayerType
import com.uncaan.mengaji.feature.shalat.presentation.component.AdhanPreferencesBottomSheet
import com.uncaan.mengaji.feature.shalat.presentation.component.CalculationMethodBottomSheet
import com.uncaan.mengaji.feature.shalat.presentation.component.DateStripRow
import com.uncaan.mengaji.feature.shalat.presentation.component.LocationPickerBottomSheet
import com.uncaan.mengaji.feature.shalat.presentation.component.NextPrayerHeroCard
import com.uncaan.mengaji.feature.shalat.presentation.component.PrayerRowCard
import com.uncaan.mengaji.feature.shalat.presentation.component.QiblaCalibrationDialog
import com.uncaan.mengaji.feature.shalat.presentation.component.QiblaCompassPane
import com.uncaan.mengaji.feature.shalat.presentation.component.ShalatModeSwitch
import com.uncaan.mengaji.feature.shalat.presentation.component.SunriseDividerRow
import com.uncaan.mengaji.theme.PrimaryGreen
import org.koin.compose.viewmodel.koinViewModel

/**
 * Stateful entry-point composable for the Daily Shalat Schedule & Qibla Compass tab.
 *
 * Resolves [ShalatViewModel] via Koin, collects [ShalatUiState] with lifecycle awareness,
 * manages Snackbar feedback and modal bottom sheets, and delegates visual layout to
 * [ShalatScheduleContent] with CMP-606 adaptive window classification.
 *
 * @param settingsTrigger Monotonically increasing counter incremented when the host top bar's
 *                        Settings gear button is tapped on Compact viewports.
 * @param modifier Layout modifier applied to the root container.
 * @param viewModel Injected [ShalatViewModel].
 */
@Composable
fun ShalatScheduleScreen(
    settingsTrigger: Int = 0,
    modifier: Modifier = Modifier,
    viewModel: ShalatViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(settingsTrigger) {
        if (settingsTrigger > 0) {
            viewModel.onAction(ShalatUiAction.OpenCalculationPicker)
        }
    }

    LaunchedEffect(uiState.userMessage) {
        val message = uiState.userMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message = message)
            viewModel.onAction(ShalatUiAction.UserMessageShown)
        }
    }

    ShalatScheduleContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )
}

/**
 * Stateless adaptive content composable for the Daily Shalat Schedule & Qibla Compass feature.
 *
 * Adapts layout automatically via [LocalWindowWidthClass]:
 * - **Compact (`< 600.dp`):** Single-pane vertical scroll with 2-way [ShalatModeSwitch]
 *   toggling between Prayer Times and Qibla Compass.
 * - **Medium (`600..839.dp`) & Expanded (`>= 840.dp`):** Simultaneous Master-Detail split-pane
 *   separated by [FOLDABLE_HINGE_GUTTER] (`16.dp`) showing Prayer Times on the left and the live
 *   Qibla Compass card on the right (matching Figma Screen 05 `node-id=5-216`).
 *
 * @param uiState Current immutable [ShalatUiState].
 * @param onAction UDF action callback.
 * @param snackbarHostState Snackbar host for transient user feedback.
 * @param modifier Layout modifier.
 */
@Composable
fun ShalatScheduleContent(
    uiState: ShalatUiState,
    onAction: (ShalatUiAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val windowWidthClass = LocalWindowWidthClass.current
    val isSplitPane = windowWidthClass != MeNgajiWindowWidthClass.COMPACT

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isSplitPane) {
            ShalatSplitPaneLayout(
                uiState = uiState,
                onAction = onAction,
                isExpanded = windowWidthClass == MeNgajiWindowWidthClass.EXPANDED
            )
        } else {
            ShalatCompactLayout(
                uiState = uiState,
                onAction = onAction
            )
        }

        // Feedback Snackbar Host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            snackbar = { snackbarData ->
                Snackbar(
                    snackbarData = snackbarData,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        )
    }

    // Modal Bottom Sheets & Dialogs
    val activeAlertPrayer = uiState.activeAlertSheetPrayer
    if (activeAlertPrayer != null) {
        val prayerTime = uiState.displayedSchedule?.prayers
            ?.firstOrNull { it.type == activeAlertPrayer }
            ?.formattedTime
            .orEmpty()
        AdhanPreferencesBottomSheet(
            prayerType = activeAlertPrayer,
            formattedTime = "$prayerTime ${uiState.location.timeZoneLabel}".trim(),
            settings = uiState.settings,
            isPreviewPlaying = uiState.isPreviewAudioPlaying,
            onTogglePreview = { reciter -> onAction(ShalatUiAction.ToggleMuadzinPreview(reciter)) },
            onOpenCalculationPicker = { onAction(ShalatUiAction.OpenCalculationPicker) },
            onSave = { config, reciter ->
                onAction(ShalatUiAction.SavePrayerPreferences(activeAlertPrayer, config, reciter))
            },
            onDismiss = { onAction(ShalatUiAction.DismissAlertSheet) }
        )
    }

    if (uiState.showCalculationPickerSheet) {
        CalculationMethodBottomSheet(
            settings = uiState.settings,
            onSave = { method, asr, highLat, hijriOffset ->
                onAction(ShalatUiAction.UpdateCalculationSettings(method, asr, highLat, hijriOffset))
            },
            onDismiss = { onAction(ShalatUiAction.DismissCalculationPicker) }
        )
    }

    if (uiState.showLocationPickerSheet) {
        LocationPickerBottomSheet(
            currentLocation = uiState.location,
            searchQuery = uiState.locationSearchQuery,
            cities = uiState.filteredCities,
            isRefreshingGps = uiState.isRefreshingLocation,
            locationPermissionDenied = uiState.locationPermissionDenied,
            onSearchQueryChange = { onAction(ShalatUiAction.SearchCity(it)) },
            onRefreshGpsClick = { onAction(ShalatUiAction.RefreshGpsLocation) },
            onCitySelected = { onAction(ShalatUiAction.SelectManualCity(it)) },
            onDismiss = { onAction(ShalatUiAction.DismissLocationPicker) }
        )
    }

    if (uiState.showCalibrationGuide) {
        QiblaCalibrationDialog(
            onDismiss = { onAction(ShalatUiAction.SetCalibrationGuideVisible(false)) }
        )
    }

    if (uiState.notificationPermissionRationale != null) {
        AlertDialog(
            onDismissRequest = { onAction(ShalatUiAction.DismissNotificationRationale) },
            title = { Text("Enable Adhan Notifications") },
            text = {
                Text(
                    "Allow notification permission in system settings so MeNgaji can deliver timely Adhan and pre-prayer preparation alerts."
                )
            },
            confirmButton = {
                TextButton(onClick = { onAction(ShalatUiAction.OpenSystemNotificationSettings) }) {
                    Text("Open Settings", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(ShalatUiAction.DismissNotificationRationale) }) {
                    Text("Not Now")
                }
            }
        )
    }
}

@Composable
private fun ShalatCompactLayout(
    uiState: ShalatUiState,
    onAction: (ShalatUiAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ShalatModeSwitch(
            selectedMode = uiState.selectedMode,
            onModeSelected = { onAction(ShalatUiAction.SelectMode(it)) }
        )

        when (uiState.selectedMode) {
            ShalatMode.PRAYER_TIMES -> {
                PrayerScheduleColumn(
                    uiState = uiState,
                    onAction = onAction,
                    compactForSplitPane = false
                )
            }
            ShalatMode.QIBLA_COMPASS -> {
                uiState.qiblaTelemetry?.let { telemetry ->
                    QiblaCompassPane(
                        location = uiState.location,
                        telemetry = telemetry,
                        displayMode = uiState.qiblaDisplayMode,
                        isCompassHardwareAvailable = uiState.isCompassHardwareAvailable,
                        calculationMethodLabel = uiState.settings.calculationMethod.displayName,
                        isSplitPane = false,
                        onAction = onAction
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ShalatSplitPaneLayout(
    uiState: ShalatUiState,
    onAction: (ShalatUiAction) -> Unit,
    isExpanded: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Left Master Column: Header + Hero + Date Strip + 5 Daily Prayers
        Column(
            modifier = Modifier
                .weight(if (isExpanded) 0.52f else 0.54f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Shalat Schedule",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    uiState.todaySchedule?.let { schedule ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = schedule.hijriDate.formatted(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = PrimaryGreen,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .clickable { onAction(ShalatUiAction.OpenCalculationPicker) }
                            .semantics { contentDescription = "Calculation and Fiqh settings" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "⚙", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            PrayerScheduleColumn(
                uiState = uiState,
                onAction = onAction,
                compactForSplitPane = true
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Foldable Hinge-Safe Gutter (16.dp)
        Spacer(modifier = Modifier.width(FOLDABLE_HINGE_GUTTER))

        // Right Detail Column: Elevated Live Qibla Compass Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier
                .weight(if (isExpanded) 0.48f else 0.46f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Qibla Compass",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    uiState.qiblaTelemetry?.let { telemetry ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PrimaryGreen.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "● ${telemetry.accuracy.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PrimaryGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                uiState.qiblaTelemetry?.let { telemetry ->
                    QiblaCompassPane(
                        location = uiState.location,
                        telemetry = telemetry,
                        displayMode = uiState.qiblaDisplayMode,
                        isCompassHardwareAvailable = uiState.isCompassHardwareAvailable,
                        calculationMethodLabel = uiState.settings.calculationMethod.displayName,
                        isSplitPane = true,
                        onAction = onAction
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerScheduleColumn(
    uiState: ShalatUiState,
    onAction: (ShalatUiAction) -> Unit,
    compactForSplitPane: Boolean
) {
    uiState.todaySchedule?.let { today ->
        NextPrayerHeroCard(
            schedule = today,
            countdownFormatted = uiState.countdownFormatted,
            checkedInCount = uiState.checkedInCountToday,
            qiblaTelemetry = uiState.qiblaTelemetry,
            compactForSplitPane = compactForSplitPane,
            onLocationClick = { onAction(ShalatUiAction.OpenLocationPicker) },
            onQiblaCtaClick = { onAction(ShalatUiAction.SelectMode(ShalatMode.QIBLA_COMPASS)) }
        )
    }

    if (uiState.weekDays.isNotEmpty()) {
        DateStripRow(
            weekDays = uiState.weekDays,
            onDateSelected = { onAction(ShalatUiAction.SelectDate(it)) },
            onShiftWeek = { onAction(ShalatUiAction.ShiftWeek(it)) }
        )
    }

    uiState.displayedSchedule?.prayers?.forEach { entry ->
        if (entry.type == PrayerType.SUNRISE) {
            SunriseDividerRow(formattedTime = entry.formattedTime)
        } else {
            PrayerRowCard(
                entry = entry,
                nextPrayerRelativeLabel = uiState.nextPrayerRelativeLabel,
                onToggleCheckIn = { onAction(ShalatUiAction.TogglePrayerCheckIn(entry.type)) },
                onBellClick = { onAction(ShalatUiAction.OpenAlertSheet(entry.type)) }
            )
        }
    }
}
