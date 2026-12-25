package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AttendanceEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AppDate
import com.example.data.model.AttendanceStatus
import com.example.data.model.FormatUtils
import com.example.ui.components.AttendanceEditBottomSheet
import com.example.ui.components.DateStepperBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkerAvatar
import com.example.ui.theme.LedgerNumberStyle
import com.example.ui.theme.LocalAttendanceColors
import com.example.ui.viewmodel.RegisterUiState

@Composable
fun AttendanceScreen(
    uiState: RegisterUiState,
    onStepDate: (Int) -> Unit,
    onPickDate: (AppDate) -> Unit,
    onMarkAttendance: (Long, AppDate, AttendanceStatus, Double?, String?) -> Unit,
    onClearAttendance: (Long, AppDate) -> Unit,
    onMarkAllPresent: () -> Unit,
    onAddWorker: () -> Unit,
    onOpenWorkerDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val attColors = LocalAttendanceColors.current
    var query by remember { mutableStateOf("") }
    var editingWorker by remember { mutableStateOf<WorkerEntity?>(null) }

    val filteredWorkers = remember(uiState.workers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) uiState.workers
        else uiState.workers.filter {
            it.name.lowercase().contains(q) || it.role.lowercase().contains(q)
        }
    }

    // Selected date tally
    val presentCount = uiState.dateAttendanceMap.values.count { it.parsedStatus == AttendanceStatus.PRESENT }
    val halfCount = uiState.dateAttendanceMap.values.count { it.parsedStatus == AttendanceStatus.HALF_DAY }
    val absentCount = uiState.dateAttendanceMap.values.count { it.parsedStatus == AttendanceStatus.ABSENT }
    val otherCount = uiState.dateAttendanceMap.values.count {
        it.parsedStatus != AttendanceStatus.PRESENT &&
            it.parsedStatus != AttendanceStatus.HALF_DAY &&
            it.parsedStatus != AttendanceStatus.ABSENT
    }
    val unmarkedCount = (uiState.workers.size - uiState.dateAttendanceMap.size).coerceAtLeast(0)

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DateStepperBar(
                selectedDate = uiState.selectedDate,
                todayDate = uiState.todayDate,
                onPrevious = { onStepDate(-1) },
                onNext = { onStepDate(1) },
                onPickDate = onPickDate
            )

            if (uiState.workers.isNotEmpty()) {
                // Live tally + Mark All Present
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill("P:$presentCount", attColors.present.fg, attColors.present.bg)
                    StatusPill("H:$halfCount", attColors.halfDay.fg, attColors.halfDay.bg)
                    StatusPill("A:$absentCount", attColors.absent.fg, attColors.absent.bg)
                    if (otherCount > 0) {
                        StatusPill("L:$otherCount", attColors.paidLeave.fg, attColors.paidLeave.bg)
                    }
                    if (unmarkedCount > 0) {
                        StatusPill("?:$unmarkedCount", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                    }
                    Spacer(Modifier.weight(1f))
                    FilledTonalButton(
                        onClick = onMarkAllPresent,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mark_all_present_button")
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("All P", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (uiState.workers.size >= 6) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search labourer...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_clear_search))
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                    title = "Add labourers to mark attendance",
                    subtitle = "Once you add your workers, mark Present, Half Day, Absent, Leave, Holiday, or Overtime in a single tap.",
                    actionLabel = "Add Labourer",
                    onAction = onAddWorker
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredWorkers, key = { it.id }) { worker ->
                    val record = uiState.dateAttendanceMap[worker.id]
                    val monthSummary = uiState.monthSummariesByWorkerId[worker.id]
                    AttendanceWorkerCard(
                        worker = worker,
                        record = record,
                        monthDaysTally = monthSummary?.let {
                            "${it.fullDays}P · ${it.halfDays}H · ${it.absentDays}A" +
                                if (it.totalOtHours > 0) " · ${FormatUtils.hours(it.totalOtHours)}" else ""
                        } ?: "",
                        currencySymbol = uiState.settings.currencySymbol,
                        onTapStatus = { status ->
                            onMarkAttendance(worker.id, uiState.selectedDate, status, null, null)
                        },
                        onOpenMore = { editingWorker = worker },
                        onOpenWorker = { onOpenWorkerDetail(worker.id) }
                    )
                }
            }
        }
    }

    editingWorker?.let { worker ->
        AttendanceEditBottomSheet(
            worker = worker,
            date = uiState.selectedDate,
            existing = uiState.dateAttendanceMap[worker.id],
            currencySymbol = uiState.settings.currencySymbol,
            onDismiss = { editingWorker = null },
            onSave = { status, ot, note ->
                onMarkAttendance(worker.id, uiState.selectedDate, status, ot, note)
            },
            onClear = {
                onClearAttendance(worker.id, uiState.selectedDate)
            }
        )
    }
}

@Composable
private fun AttendanceWorkerCard(
    worker: WorkerEntity,
    record: AttendanceEntity?,
    monthDaysTally: String,
    currencySymbol: String,
    onTapStatus: (AttendanceStatus) -> Unit,
    onOpenMore: () -> Unit,
    onOpenWorker: () -> Unit
) {
    val attColors = LocalAttendanceColors.current
    val currentStatus = record?.parsedStatus
    val otHours = record?.overtimeHours ?: 0.0

    val borderColor = if (currentStatus != null) {
        attColors.forStatus(currentStatus).fg.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenWorker() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WorkerAvatar(name = worker.name, size = 38.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = worker.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${FormatUtils.currency(worker.wageAmount, currencySymbol)}/${worker.parsedSalaryType.shortLabel.lowercase()}" +
                                if (monthDaysTally.isNotEmpty()) "  •  $monthDaysTally" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (currentStatus != null && currentStatus !in listOf(
                        AttendanceStatus.PRESENT,
                        AttendanceStatus.HALF_DAY,
                        AttendanceStatus.ABSENT
                    )
                ) {
                    val pal = attColors.forStatus(currentStatus)
                    StatusPill(text = currentStatus.code, fg = pal.fg, bg = pal.bg)
                }
                IconButton(
                    onClick = onOpenMore,
                    modifier = Modifier.testTag("more_attendance_${worker.id}")
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More status and overtime options")
                }
            }

            // One-tap status row: P, H, A, +OT
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickStatusButton(
                    label = "P",
                    sublabel = "Present",
                    selected = currentStatus == AttendanceStatus.PRESENT,
                    fg = attColors.present.fg,
                    bg = attColors.present.bg,
                    onClick = { onTapStatus(AttendanceStatus.PRESENT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mark_p_${worker.id}")
                )
                QuickStatusButton(
                    label = "H",
                    sublabel = "Half",
                    selected = currentStatus == AttendanceStatus.HALF_DAY,
                    fg = attColors.halfDay.fg,
                    bg = attColors.halfDay.bg,
                    onClick = { onTapStatus(AttendanceStatus.HALF_DAY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mark_h_${worker.id}")
                )
                QuickStatusButton(
                    label = "A",
                    sublabel = "Absent",
                    selected = currentStatus == AttendanceStatus.ABSENT,
                    fg = attColors.absent.fg,
                    bg = attColors.absent.bg,
                    onClick = { onTapStatus(AttendanceStatus.ABSENT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mark_a_${worker.id}")
                )
                // Direct OT button
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenMore() }
                        .testTag("mark_ot_${worker.id}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (otHours > 0) attColors.overtime.fg else attColors.overtime.bg,
                    border = BorderStroke(
                        if (otHours > 0) 0.dp else 1.dp,
                        attColors.overtime.fg.copy(alpha = 0.25f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(
                                Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (otHours > 0) Color.White else attColors.overtime.fg,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (otHours > 0) FormatUtils.hours(otHours) else "OT",
                                style = MaterialTheme.typography.labelLarge.merge(LedgerNumberStyle),
                                color = if (otHours > 0) Color.White else attColors.overtime.fg,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = if (otHours > 0) "Edit" else "Leave/OT",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (otHours > 0) Color.White.copy(alpha = 0.9f) else attColors.overtime.fg.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatusButton(
    label: String,
    sublabel: String,
    selected: Boolean,
    fg: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) fg else bg,
        border = BorderStroke(if (selected) 0.dp else 1.dp, fg.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) Color.White else fg,
                maxLines = 1
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color.White.copy(alpha = 0.9f) else fg.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}
