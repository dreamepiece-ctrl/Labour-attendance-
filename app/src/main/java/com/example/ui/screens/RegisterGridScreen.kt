package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WorkerEntity
import com.example.data.model.AppDate
import com.example.data.model.AttendanceStatus
import com.example.data.model.FormatUtils
import com.example.domain.WorkerMonthSummary
import com.example.ui.components.AttendanceEditBottomSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthStepperBar
import com.example.ui.theme.LedgerNumberStyle
import com.example.ui.theme.LocalAttendanceColors
import com.example.ui.viewmodel.RegisterUiState

private val NAME_COL_WIDTH = 122.dp
private val DAY_COL_WIDTH = 42.dp
private val SUMMARY_COL_WIDTH = 48.dp
private val ROW_HEIGHT = 48.dp
private val HEADER_HEIGHT = 46.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterGridScreen(
    uiState: RegisterUiState,
    onStepMonth: (Int) -> Unit,
    onMarkAttendance: (Long, AppDate, AttendanceStatus, Double?, String?) -> Unit,
    onClearAttendance: (Long, AppDate) -> Unit,
    onExportPdf: () -> Unit,
    onExportExcel: () -> Unit,
    onAddWorker: () -> Unit,
    onOpenWorkerDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val month = uiState.selectedMonth
    val daysInMonth = month.lengthOfMonth()
    val horizontalScroll = rememberScrollState()
    val attColors = LocalAttendanceColors.current

    var showSummaryOnly by remember { mutableStateOf(false) }
    var editingCell by remember { mutableStateOf<Pair<WorkerEntity, AppDate>?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MonthStepperBar(
                month = month,
                onPrevious = { onStepMonth(-1) },
                onNext = { onStepMonth(1) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showSummaryOnly,
                    onClick = { showSummaryOnly = false },
                    label = { Text("1–$daysInMonth Grid") },
                    leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = showSummaryOnly,
                    onClick = { showSummaryOnly = true },
                    label = { Text("Totals") },
                    leadingIcon = { Icon(Icons.Default.Summarize, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = onExportPdf,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("register_export_pdf_button")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onExportExcel,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("register_export_excel_button")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = "Export Excel", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("XLS", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (uiState.workers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                EmptyStateCard(
                    icon = Icons.Default.Groups,
                    title = "Attendance register is empty",
                    subtitle = "Add labourers to generate your monthly 1–$daysInMonth muster roll with automatic totals and PDF/Excel export.",
                    actionLabel = "Add Labourer",
                    onAction = onAddWorker
                )
            }
        } else if (showSummaryOnly) {
            // Compact Monthly Summary Cards
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.monthSummaries, key = { it.worker.id }) { summary ->
                    RegisterSummaryCard(
                        summary = summary,
                        currencySymbol = uiState.settings.currencySymbol,
                        onClick = { onOpenWorkerDetail(summary.worker.id) }
                    )
                }
            }
        } else {
            // Frozen-Left Matrix Register
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HEADER_HEIGHT)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(NAME_COL_WIDTH)
                                .height(HEADER_HEIGHT)
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "Labourer",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(horizontalScroll)
                        ) {
                            for (day in 1..daysInMonth) {
                                val d = month.dateForDay(day)
                                val isToday = d == uiState.todayDate
                                Box(
                                    modifier = Modifier
                                        .width(DAY_COL_WIDTH)
                                        .height(HEADER_HEIGHT)
                                        .background(
                                            if (isToday) Color(0xFFF59E0B).copy(alpha = 0.28f)
                                            else Color.Transparent
                                        )
                                        .border(0.5.dp, Color.White.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = day.toString(),
                                            style = MaterialTheme.typography.labelMedium.merge(LedgerNumberStyle),
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = d.dayOfWeekInitial(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (d.isSunday()) Color(0xFFFCD34D) else Color.White.copy(alpha = 0.72f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            listOf("P", "H", "A", "PL", "UL", "OT(h)", "Days").forEach { label ->
                                Box(
                                    modifier = Modifier
                                        .width(SUMMARY_COL_WIDTH)
                                        .height(HEADER_HEIGHT)
                                        .background(Color.Black.copy(alpha = 0.18f))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Matrix Body Rows
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(uiState.monthSummaries, key = { it.worker.id }) { summary ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(ROW_HEIGHT)
                            ) {
                                // Frozen worker name
                                Box(
                                    modifier = Modifier
                                        .width(NAME_COL_WIDTH)
                                        .height(ROW_HEIGHT)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                        .clickable { onOpenWorkerDetail(summary.worker.id) }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Column {
                                        Text(
                                            text = summary.worker.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${FormatUtils.number(summary.payableDays)}d • ${FormatUtils.hours(summary.totalOtHours)}",
                                            style = MaterialTheme.typography.labelSmall.merge(LedgerNumberStyle),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }

                                // Scrollable days + summary columns
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(horizontalScroll)
                                ) {
                                    for (day in 1..daysInMonth) {
                                        val d = month.dateForDay(day)
                                        val rec = summary.dailyRecords[day]
                                        val bgColor = when {
                                            rec != null -> attColors.forStatus(rec.parsedStatus).bg
                                            d.isSunday() -> attColors.sundayTint
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                        val fgColor = if (rec != null) attColors.forStatus(rec.parsedStatus).fg else MaterialTheme.colorScheme.outline

                                        Box(
                                            modifier = Modifier
                                                .width(DAY_COL_WIDTH)
                                                .height(ROW_HEIGHT)
                                                .background(bgColor)
                                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                                .clickable { editingCell = summary.worker to d },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (rec != null) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = rec.parsedStatus.code,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            color = fgColor
                                                        ),
                                                        maxLines = 1
                                                    )
                                                    if (rec.overtimeHours > 0) {
                                                        Text(
                                                            text = "+${FormatUtils.number(rec.overtimeHours)}",
                                                            style = MaterialTheme.typography.labelSmall.merge(LedgerNumberStyle).copy(
                                                                fontSize = 9.sp,
                                                                lineHeight = 10.sp
                                                            ),
                                                            color = attColors.overtime.fg,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Summary totals
                                    val summaryVals = listOf(
                                        summary.fullDays.toString() to attColors.present.fg,
                                        summary.halfDays.toString() to attColors.halfDay.fg,
                                        summary.absentDays.toString() to attColors.absent.fg,
                                        summary.paidLeaves.toString() to attColors.paidLeave.fg,
                                        summary.unpaidLeaves.toString() to attColors.unpaidLeave.fg,
                                        FormatUtils.number(summary.totalOtHours) to attColors.overtime.fg,
                                        FormatUtils.number(summary.payableDays) to MaterialTheme.colorScheme.primary
                                    )
                                    summaryVals.forEachIndexed { idx, (value, color) ->
                                        Box(
                                            modifier = Modifier
                                                .width(SUMMARY_COL_WIDTH)
                                                .height(ROW_HEIGHT)
                                                .background(
                                                    if (idx == summaryVals.lastIndex)
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                                )
                                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.labelMedium.merge(LedgerNumberStyle),
                                                color = color,
                                                fontWeight = if (idx == summaryVals.lastIndex) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legend Strip
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AttendanceStatus.entries.forEach { st ->
                    val pal = attColors.forStatus(st)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = pal.bg
                    ) {
                        Text(
                            text = "${st.code}=${st.shortLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = pal.fg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(6.dp), color = attColors.overtime.bg) {
                    Text(
                        text = "+# = OT hrs",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = attColors.overtime.fg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }

    editingCell?.let { (worker, date) ->
        val existing = uiState.allAttendance.firstOrNull {
            it.workerId == worker.id && it.date == date.toIsoString()
        }
        AttendanceEditBottomSheet(
            worker = worker,
            date = date,
            existing = existing,
            currencySymbol = uiState.settings.currencySymbol,
            onDismiss = { editingCell = null },
            onSave = { status, ot, note ->
                onMarkAttendance(worker.id, date, status, ot, note)
            },
            onClear = {
                onClearAttendance(worker.id, date)
            }
        )
    }
}

@Composable
private fun RegisterSummaryCard(
    summary: WorkerMonthSummary,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val attColors = LocalAttendanceColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(summary.worker.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${summary.worker.parsedSalaryType.shortLabel} • ${FormatUtils.currency(summary.worker.wageAmount, currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${FormatUtils.number(summary.payableDays)} days",
                        style = MaterialTheme.typography.titleMedium.merge(LedgerNumberStyle),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Payable Days",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniCount("Full", summary.fullDays.toString(), attColors.present.fg)
                MiniCount("Half", summary.halfDays.toString(), attColors.halfDay.fg)
                MiniCount("Absent", summary.absentDays.toString(), attColors.absent.fg)
                MiniCount("Paid L.", summary.paidLeaves.toString(), attColors.paidLeave.fg)
                MiniCount("Unpaid L.", summary.unpaidLeaves.toString(), attColors.unpaidLeave.fg)
                MiniCount("OT", FormatUtils.hours(summary.totalOtHours), attColors.overtime.fg)
            }
        }
    }
}

@Composable
private fun MiniCount(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.merge(LedgerNumberStyle),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
