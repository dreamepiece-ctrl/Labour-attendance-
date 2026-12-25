package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppMonth
import com.example.data.model.FormatUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkerAvatar
import com.example.ui.theme.LedgerNumberStyle
import com.example.ui.theme.LocalAttendanceColors
import com.example.ui.viewmodel.RegisterUiState

@Composable
fun HomeScreen(
    uiState: RegisterUiState,
    onNavigateToAttendance: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToWorkers: () -> Unit,
    onNavigateToSalary: () -> Unit,
    onOpenWorkerDetail: (Long) -> Unit,
    onAddWorker: () -> Unit,
    onExportPdf: () -> Unit,
    onExportExcel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dash = uiState.dashboard
    val attColors = LocalAttendanceColors.current
    val sym = uiState.settings.currencySymbol
    val markedToday = (dash.totalLabourers - dash.unmarkedToday).coerceAtLeast(0)
    val progress = if (dash.totalLabourers > 0) markedToday.toFloat() / dash.totalLabourers.toFloat() else 0f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Today Attendance Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF0F3D5E),
                                Color(0xFF17557E),
                                Color(0xFF0D2F47)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = uiState.todayDate.displayWithWeekday(),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFBBD7EC)
                            )
                            Text(
                                text = "Today's Roll Call",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${dash.totalLabourers}",
                                    style = MaterialTheme.typography.titleSmall.merge(LedgerNumberStyle),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Mini KPI Row inside Hero
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroMiniStat("Present", dash.presentToday.toString(), Color(0xFF4ADE80), Modifier.weight(1f))
                        HeroMiniStat("Half Day", dash.halfDayToday.toString(), Color(0xFFFBBF24), Modifier.weight(1f))
                        HeroMiniStat("Absent", dash.absentToday.toString(), Color(0xFFF87171), Modifier.weight(1f))
                    }

                    if (dash.totalLabourers > 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$markedToday of ${dash.totalLabourers} marked today",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFD4E9F7)
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium.merge(LedgerNumberStyle),
                                    color = Color.White
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = Color(0xFFFBBF24),
                                trackColor = Color.White.copy(alpha = 0.2f)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onNavigateToAttendance,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF59E0B),
                                contentColor = Color(0xFF1F1200)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_mark_attendance_button")
                        ) {
                            Icon(Icons.Default.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Mark Attendance", maxLines = 1)
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAddWorker() }
                                .testTag("home_add_worker_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text("Add", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Unmarked Alert
        if (dash.unmarkedToday > 0 && dash.totalLabourers > 0) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onNavigateToAttendance() },
                    shape = MaterialTheme.shapes.medium,
                    color = attColors.halfDay.bg,
                    border = BorderStroke(1.dp, attColors.halfDay.fg.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = attColors.halfDay.fg,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${dash.unmarkedToday} labourer${if (dash.unmarkedToday == 1) "" else "s"} not marked yet today",
                            style = MaterialTheme.typography.titleSmall,
                            color = attColors.halfDay.fg,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = attColors.halfDay.fg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Monthly Payroll Overview Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${AppMonth.current().displayTitle()} Summary",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onNavigateToSalary) {
                    Text("View Salaries")
                }
            }
        }

        // KPI Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardKpiCard(
                        icon = Icons.Default.AccountBalanceWallet,
                        label = "Salary Payable",
                        value = FormatUtils.currency(dash.totalSalaryPayableMonth, sym),
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateToSalary,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        icon = Icons.Default.PendingActions,
                        label = "Pending Payments",
                        value = FormatUtils.currency(dash.totalPendingPaymentsMonth, sym),
                        accent = attColors.absent.fg,
                        onClick = onNavigateToSalary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardKpiCard(
                        icon = Icons.Default.Schedule,
                        label = "Overtime Hours",
                        value = FormatUtils.hours(dash.totalOtHoursMonth),
                        accent = attColors.overtime.fg,
                        onClick = onNavigateToRegister,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        icon = Icons.Default.CheckCircle,
                        label = "Total Paid",
                        value = FormatUtils.currency(dash.totalPaidMonth, sym),
                        accent = attColors.present.fg,
                        onClick = onNavigateToSalary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Tools Row
        item {
            Text(
                text = "Quick Tools",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(Icons.Default.GridOn, "Register", onNavigateToRegister, Modifier.weight(1f))
                QuickActionTile(Icons.Default.Groups, "Workers", onNavigateToWorkers, Modifier.weight(1f))
                QuickActionTile(Icons.Default.PictureAsPdf, "PDF", onExportPdf, Modifier.weight(1f))
                QuickActionTile(Icons.Default.TableChart, "Excel", onExportExcel, Modifier.weight(1f))
            }
        }

        // Empty State or Today's Worker Snapshot
        if (uiState.workers.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                EmptyStateCard(
                    icon = Icons.Default.Groups,
                    title = "No labourers added yet",
                    subtitle = "Add your team members with their daily, weekly, or monthly wages to start tracking attendance and automatic salaries offline.",
                    actionLabel = "Add First Labourer",
                    onAction = onAddWorker
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Team Snapshot",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onNavigateToWorkers) {
                        Text("See All (${uiState.workers.size})")
                    }
                }
            }

            items(uiState.workers.take(6), key = { it.id }) { worker ->
                val todayRec = uiState.todayAttendanceMap[worker.id]
                val summary = uiState.monthSummariesByWorkerId[worker.id]
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenWorkerDetail(worker.id) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WorkerAvatar(name = worker.name, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = worker.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(worker.parsedSalaryType.shortLabel)
                                    append(" • ")
                                    append(FormatUtils.currency(worker.wageAmount, sym))
                                    if (worker.role.isNotBlank()) {
                                        append(" • ")
                                        append(worker.role)
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (todayRec != null) {
                            val pal = attColors.forStatus(todayRec.parsedStatus)
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                StatusPill(
                                    text = todayRec.parsedStatus.shortLabel,
                                    fg = pal.fg,
                                    bg = pal.bg
                                )
                                if (todayRec.overtimeHours > 0) {
                                    Text(
                                        text = "+${FormatUtils.hours(todayRec.overtimeHours)} OT",
                                        style = MaterialTheme.typography.labelSmall.merge(LedgerNumberStyle),
                                        color = attColors.overtime.fg
                                    )
                                }
                            }
                        } else {
                            StatusPill(
                                text = "Unmarked",
                                fg = MaterialTheme.colorScheme.onSurfaceVariant,
                                bg = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Subtle free & offline badge at bottom
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.HourglassTop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Saved locally offline • 100% Free, no subscriptions",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.11f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD4E9F7),
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.merge(LedgerNumberStyle),
                color = Color.White
            )
        }
    }
}

@Composable
private fun DashboardKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.merge(LedgerNumberStyle),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
