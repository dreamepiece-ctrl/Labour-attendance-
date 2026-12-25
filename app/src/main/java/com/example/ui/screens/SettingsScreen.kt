package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FormatUtils
import com.example.data.model.MonthlyDaysBasis
import com.example.data.model.ThemeMode
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.theme.LocalAttendanceColors
import com.example.ui.viewmodel.RegisterUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: RegisterUiState,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onWeeklyDaysBasisChange: (Int) -> Unit,
    onMonthlyDaysBasisChange: (MonthlyDaysBasis) -> Unit,
    onWeeklyOffPaidChange: (Boolean) -> Unit,
    onHolidayPaidChange: (Boolean) -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onSaveExcel: () -> Unit,
    onShareExcel: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit
) {
    BackHandler(onBack = onBack)

    val settings = uiState.settings
    val attColors = LocalAttendanceColors.current
    var showRestoreWarning by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Backup") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Appearance
            item {
                SettingsSectionCard(title = "Appearance") {
                    Text("Theme", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Currency Symbol", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FormatUtils.CURRENCY_OPTIONS.forEach { sym ->
                            FilterChip(
                                selected = settings.currencySymbol == sym,
                                onClick = { onCurrencyChange(sym) },
                                label = { Text(sym.trim()) }
                            )
                        }
                    }
                }
            }

            // Payroll & Leave Policies
            item {
                SettingsSectionCard(title = "Salary & Leave Policies") {
                    Text("Weekly Salary Basis", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.weeklyDaysBasis == 6,
                            onClick = { onWeeklyDaysBasisChange(6) },
                            label = { Text("6 Days / Week") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = settings.weeklyDaysBasis == 7,
                            onClick = { onWeeklyDaysBasisChange(7) },
                            label = { Text("7 Days / Week") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Monthly Salary Calculation Basis", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MonthlyDaysBasis.entries.forEach { basis ->
                            FilterChip(
                                selected = settings.monthlyDaysBasis == basis,
                                onClick = { onMonthlyDaysBasisChange(basis) },
                                label = { Text("${basis.label} — ${basis.description}") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ToggleSettingRow(
                        title = "Paid Weekly Off (WO)",
                        subtitle = "Count weekly offs as payable working days",
                        checked = settings.weeklyOffPaid,
                        onCheckedChange = onWeeklyOffPaidChange
                    )
                    ToggleSettingRow(
                        title = "Paid Holidays (HD)",
                        subtitle = "Count holidays as payable working days",
                        checked = settings.holidayPaid,
                        onCheckedChange = onHolidayPaidChange
                    )
                }
            }

            // Export Reports
            item {
                SettingsSectionCard(title = "Export Reports (${uiState.selectedMonth.displayShort()})") {
                    Text(
                        text = "Generate complete monthly attendance register (1–${uiState.selectedMonth.lengthOfMonth()}) and salary settlement sheet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onSavePdf,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_save_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save PDF")
                        }
                        OutlinedButton(onClick = onSharePdf) {
                            Icon(Icons.Default.Share, contentDescription = "Share PDF", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onSaveExcel,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_save_excel_button")
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Excel (.xlsx)")
                        }
                        OutlinedButton(onClick = onShareExcel) {
                            Icon(Icons.Default.Share, contentDescription = "Share Excel", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share")
                        }
                    }
                }
            }

            // Local Backup & Restore
            item {
                SettingsSectionCard(title = "Data Backup & Restore") {
                    Text(
                        text = "Stored locally: ${uiState.workers.size} labourers • ${uiState.allAttendance.size} attendance entries • ${uiState.allPayments.size} payments",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onCreateBackup,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_backup_button")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Backup JSON")
                        }
                        OutlinedButton(
                            onClick = { showRestoreWarning = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_restore_button")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }

            // 100% Free Guarantee
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = attColors.present.bg,
                    border = BorderStroke(1.dp, attColors.present.fg.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = attColors.present.fg,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "100% Free & Offline",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = attColors.present.fg
                            )
                            Text(
                                text = "All records are saved automatically on this device. No subscriptions, no paid plans, no locked features, and no internet required.",
                                style = MaterialTheme.typography.bodySmall,
                                color = attColors.present.fg.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showRestoreWarning) {
        ConfirmDeleteDialog(
            title = "Restore from backup?",
            message = "Restoring a backup JSON file will replace all current workers, attendance, and payment records on this device.",
            confirmLabel = "Choose File",
            onDismiss = { showRestoreWarning = false },
            onConfirm = onRestoreBackup
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
