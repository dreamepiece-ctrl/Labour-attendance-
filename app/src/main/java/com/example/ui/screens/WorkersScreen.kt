package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AppDate
import com.example.data.model.AppMonth
import com.example.data.model.AttendanceStatus
import com.example.data.model.FormatUtils
import com.example.data.model.PaymentType
import com.example.data.model.SalaryType
import com.example.domain.SettlementStatus
import com.example.ui.components.AttendanceEditBottomSheet
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthStepperBar
import com.example.ui.components.PaymentFormDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkerAvatar
import com.example.ui.theme.LedgerNumberStyle
import com.example.ui.theme.LocalAttendanceColors
import com.example.ui.viewmodel.RegisterUiState
import kotlin.math.abs

@Composable
fun WorkersScreen(
    uiState: RegisterUiState,
    onAddWorker: () -> Unit,
    onOpenWorkerDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val attColors = LocalAttendanceColors.current
    val sym = uiState.settings.currencySymbol

    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<SalaryType?>(null) }

    val filtered = remember(uiState.workers, query, selectedFilter) {
        val q = query.trim().lowercase()
        uiState.workers.filter { w ->
            val matchesType = selectedFilter == null || w.parsedSalaryType == selectedFilter
            val matchesQuery = q.isEmpty() ||
                w.name.lowercase().contains(q) ||
                w.phone.contains(q) ||
                w.role.lowercase().contains(q)
            matchesType && matchesQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (uiState.workers.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name, trade or phone...") },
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workers_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = { selectedFilter = null },
                            label = { Text("All (${uiState.workers.size})") }
                        )
                    }
                    items(SalaryType.entries) { type ->
                        val count = uiState.workers.count { it.parsedSalaryType == type }
                        FilterChip(
                            selected = selectedFilter == type,
                            onClick = { selectedFilter = if (selectedFilter == type) null else type },
                            label = { Text("${type.shortLabel} ($count)") }
                        )
                    }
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
                    title = "No labourers added yet",
                    subtitle = "Tap + to add your labourers with their name, phone number, salary type (Daily, Weekly, or Monthly), and wage rate.",
                    actionLabel = "Add Labourer",
                    onAction = onAddWorker
                )
            }
        } else if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                EmptyStateCard(
                    icon = Icons.Default.Search,
                    title = "No matching labourers",
                    subtitle = "Try clearing your search or changing the salary type filter."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { worker ->
                    val summary = uiState.monthSummariesByWorkerId[worker.id]
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onOpenWorkerDetail(worker.id) }
                            .testTag("worker_card_${worker.id}"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WorkerAvatar(name = worker.name, size = 46.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = worker.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPill(
                                        text = worker.parsedSalaryType.shortLabel,
                                        fg = MaterialTheme.colorScheme.onPrimaryContainer,
                                        bg = MaterialTheme.colorScheme.primaryContainer
                                    )
                                    Text(
                                        text = FormatUtils.currency(worker.wageAmount, sym),
                                        style = MaterialTheme.typography.labelLarge.merge(LedgerNumberStyle),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (worker.role.isNotBlank()) {
                                        Text(
                                            text = "• ${worker.role}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (summary != null) {
                                    Text(
                                        text = "${uiState.selectedMonth.displayShort()}: ${FormatUtils.number(summary.payableDays)}d • Bal ${FormatUtils.currency(summary.remainingBalance, sym)}",
                                        style = MaterialTheme.typography.bodySmall.merge(LedgerNumberStyle),
                                        color = if (summary.remainingBalance > 0.01) attColors.absent.fg else attColors.present.fg
                                    )
                                }
                            }
                            if (worker.phone.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${worker.phone}"))
                                        runCatching { context.startActivity(intent) }
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Call,
                                        contentDescription = stringResource(R.string.cd_call_worker),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerDetailScreen(
    workerId: Long,
    uiState: RegisterUiState,
    onBack: () -> Unit,
    onStepMonth: (Int) -> Unit,
    onEditWorker: (WorkerEntity) -> Unit,
    onDeleteWorker: (WorkerEntity) -> Unit,
    onMarkAttendance: (Long, AppDate, AttendanceStatus, Double?, String?) -> Unit,
    onClearAttendance: (Long, AppDate) -> Unit,
    onSavePayment: (Long, Long, PaymentType, Double, AppDate, AppMonth, Boolean, String) -> Unit,
    onTogglePaymentPaid: (PaymentEntity) -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    val worker = uiState.workers.firstOrNull { it.id == workerId }
    if (worker == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TextButtonOrBack(onBack = onBack)
        }
        return
    }

    val summary = uiState.monthSummariesByWorkerId[worker.id]
    val workerPayments = remember(uiState.allPayments, worker.id) {
        uiState.allPayments.filter { it.workerId == worker.id }
    }
    val context = LocalContext.current
    val attColors = LocalAttendanceColors.current
    val sym = uiState.settings.currencySymbol

    var editingDate by remember { mutableStateOf<AppDate?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var paymentDialogType by remember { mutableStateOf<PaymentType?>(null) }
    var editingPayment by remember { mutableStateOf<PaymentEntity?>(null) }
    var deletingPayment by remember { mutableStateOf<PaymentEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(worker.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    if (worker.phone.isNotBlank()) {
                        IconButton(onClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${worker.phone}"))
                            runCatching { context.startActivity(intent) }
                        }) {
                            Icon(Icons.Default.Call, contentDescription = stringResource(R.string.cd_call_worker))
                        }
                    }
                    IconButton(onClick = { onEditWorker(worker) }, modifier = Modifier.testTag("detail_edit_worker_button")) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit_worker))
                    }
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("detail_delete_worker_button")) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_worker),
                            tint = MaterialTheme.colorScheme.error
                        )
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile Summary Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        WorkerAvatar(name = worker.name, size = 56.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(worker.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = buildString {
                                    append(worker.parsedSalaryType.label)
                                    append(" • ")
                                    append(FormatUtils.currency(worker.wageAmount, sym))
                                    if (worker.role.isNotBlank()) append(" • ${worker.role}")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "OT Rate: ${FormatUtils.currency(worker.otHourlyRate, sym)}/hr  •  Paid Leave: ${worker.parsedPaidLeavePolicy.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (worker.phone.isNotBlank()) {
                                Text(
                                    text = worker.phone,
                                    style = MaterialTheme.typography.labelLarge.merge(LedgerNumberStyle),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Month Stepper
            item {
                MonthStepperBar(
                    month = uiState.selectedMonth,
                    onPrevious = { onStepMonth(-1) },
                    onNext = { onStepMonth(1) }
                )
            }

            // Individual Monthly Attendance Calendar
            if (summary != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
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
                                Text("Attendance Calendar", style = MaterialTheme.typography.titleMedium)
                                Text("Tap any date to edit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = d,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (d == "Sun") attColors.absent.fg else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            val month = uiState.selectedMonth
                            val firstOffset = month.firstDayOfWeekIndex()
                            val totalDays = month.lengthOfMonth()
                            val weeks = ((firstOffset + totalDays + 6) / 7)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (w in 0 until weeks) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        for (col in 0 until 7) {
                                            val dayNum = (w * 7 + col) - firstOffset + 1
                                            if (dayNum in 1..totalDays) {
                                                val date = month.dateForDay(dayNum)
                                                val rec = summary.dailyRecords[dayNum]
                                                val isToday = date == uiState.todayDate
                                                val bg = if (rec != null) attColors.forStatus(rec.parsedStatus).bg else MaterialTheme.colorScheme.surfaceContainerLow
                                                val fg = if (rec != null) attColors.forStatus(rec.parsedStatus).fg else MaterialTheme.colorScheme.onSurface
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(bg)
                                                        .border(
                                                            width = if (isToday) 1.5.dp else 0.5.dp,
                                                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                            shape = RoundedCornerShape(8.dp)
                                                        )
                                                        .clickable { editingDate = date },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            text = dayNum.toString(),
                                                            style = MaterialTheme.typography.labelSmall.merge(LedgerNumberStyle),
                                                            color = fg
                                                        )
                                                        if (rec != null) {
                                                            Text(
                                                                text = rec.parsedStatus.code + if (rec.overtimeHours > 0) "+" else "",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    lineHeight = 10.sp
                                                                ),
                                                                color = fg
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Automatic Salary Breakdown Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Salary Breakdown", style = MaterialTheme.typography.titleMedium)
                                val (fg, bg) = when (summary.settlementStatus) {
                                    SettlementStatus.SETTLED -> attColors.present.fg to attColors.present.bg
                                    SettlementStatus.PARTIAL -> attColors.halfDay.fg to attColors.halfDay.bg
                                    SettlementStatus.UNPAID -> attColors.absent.fg to attColors.absent.bg
                                    SettlementStatus.NO_DUES -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
                                }
                                StatusPill(summary.settlementStatus.label, fg, bg)
                            }
                            Text(
                                text = summary.formulaExplanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            BreakdownRow("Full Days (${summary.fullDays})", FormatUtils.currency(summary.fullDayEarnings, sym))
                            if (summary.halfDays > 0) {
                                BreakdownRow("Half Days (${summary.halfDays} × 50%)", FormatUtils.currency(summary.halfDayEarnings, sym))
                            }
                            if (summary.paidLeaves > 0) {
                                BreakdownRow("Paid Leaves (${summary.paidLeaves})", FormatUtils.currency(summary.paidLeaveEarnings, sym))
                            }
                            if (summary.weeklyOffs + summary.holidays > 0) {
                                BreakdownRow(
                                    "WO / Holidays (${summary.weeklyOffs + summary.holidays})",
                                    FormatUtils.currency(summary.weeklyOffHolidayEarnings, sym)
                                )
                            }
                            if (summary.totalOtHours > 0) {
                                BreakdownRow(
                                    "Overtime (${FormatUtils.hours(summary.totalOtHours)} × ${FormatUtils.currency(worker.otHourlyRate, sym)})",
                                    FormatUtils.currency(summary.overtimeEarnings, sym),
                                    valueColor = attColors.overtime.fg
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            BreakdownRow("Total Earnings", FormatUtils.currency(summary.totalEarnings, sym), bold = true)
                            if (abs(summary.previousPendingBalance) > 0.01) {
                                BreakdownRow(
                                    "Previous Pending Balance",
                                    FormatUtils.currency(summary.previousPendingBalance, sym)
                                )
                            }
                            BreakdownRow(
                                "Advance Deductions",
                                "-${FormatUtils.currency(summary.advanceDeductions, sym)}",
                                valueColor = attColors.absent.fg
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            BreakdownRow("Final Payable Salary", FormatUtils.currency(summary.finalPayableSalary, sym), bold = true)
                            BreakdownRow(
                                "Salary Paid",
                                "-${FormatUtils.currency(summary.salaryPaid, sym)}",
                                valueColor = attColors.present.fg
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = if (summary.remainingBalance > 0.01) attColors.absent.bg else attColors.present.bg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Remaining Balance",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (summary.remainingBalance > 0.01) attColors.absent.fg else attColors.present.fg
                                    )
                                    Text(
                                        text = FormatUtils.currency(summary.remainingBalance, sym),
                                        style = MaterialTheme.typography.titleMedium.merge(LedgerNumberStyle),
                                        color = if (summary.remainingBalance > 0.01) attColors.absent.fg else attColors.present.fg
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { paymentDialogType = PaymentType.SALARY },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pay Salary")
                                }
                                OutlinedButton(
                                    onClick = { paymentDialogType = PaymentType.ADVANCE },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.MoneyOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Advance")
                                }
                            }
                        }
                    }
                }
            }

            // Payment & Advance History
            item {
                Text("Payment & Advance History", style = MaterialTheme.typography.titleMedium)
            }

            if (workerPayments.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = "No payments recorded",
                        subtitle = "Record salary payouts or advance deductions for ${worker.name}."
                    )
                }
            } else {
                items(workerPayments, key = { it.id }) { payment ->
                    PaymentHistoryRow(
                        payment = payment,
                        workerName = worker.name,
                        currencySymbol = sym,
                        onTogglePaid = { onTogglePaymentPaid(payment) },
                        onEdit = { editingPayment = payment },
                        onDelete = { deletingPayment = payment }
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    editingDate?.let { date ->
        val existing = uiState.allAttendance.firstOrNull {
            it.workerId == worker.id && it.date == date.toIsoString()
        }
        AttendanceEditBottomSheet(
            worker = worker,
            date = date,
            existing = existing,
            currencySymbol = sym,
            onDismiss = { editingDate = null },
            onSave = { status, ot, note -> onMarkAttendance(worker.id, date, status, ot, note) },
            onClear = { onClearAttendance(worker.id, date) }
        )
    }

    paymentDialogType?.let { type ->
        val suggested = if (type == PaymentType.SALARY) {
            (summary?.remainingBalance ?: 0.0).coerceAtLeast(0.0)
        } else 0.0
        PaymentFormDialog(
            worker = worker,
            defaultType = type,
            defaultAmount = suggested,
            defaultMonth = uiState.selectedMonth,
            currencySymbol = sym,
            onDismiss = { paymentDialogType = null },
            onSave = { id, pType, amt, date, month, isPaid, note ->
                onSavePayment(id, worker.id, pType, amt, date, month, isPaid, note)
            }
        )
    }

    editingPayment?.let { payment ->
        PaymentFormDialog(
            worker = worker,
            defaultType = payment.parsedType,
            defaultAmount = payment.amount,
            defaultMonth = AppMonth.parse(payment.monthKey) ?: uiState.selectedMonth,
            existing = payment,
            currencySymbol = sym,
            onDismiss = { editingPayment = null },
            onSave = { id, pType, amt, date, month, isPaid, note ->
                onSavePayment(id, worker.id, pType, amt, date, month, isPaid, note)
            }
        )
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "Delete ${worker.name}?",
            message = "This will permanently delete this labourer along with all their attendance and payment history.",
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                onDeleteWorker(worker)
                onBack()
            }
        )
    }

    deletingPayment?.let { p ->
        ConfirmDeleteDialog(
            title = "Delete payment record?",
            message = "Remove ${FormatUtils.currency(p.amount, sym)} ${p.parsedType.label.lowercase()} dated ${p.date}?",
            onDismiss = { deletingPayment = null },
            onConfirm = { onDeletePayment(p) }
        )
    }
}

@Composable
private fun TextButtonOrBack(onBack: () -> Unit) {
    androidx.compose.material3.TextButton(onClick = onBack) { Text("Back to Workers") }
}

@Composable
internal fun BreakdownRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium).merge(LedgerNumberStyle),
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
internal fun PaymentHistoryRow(
    payment: PaymentEntity,
    workerName: String,
    currencySymbol: String,
    showWorkerName: Boolean = false,
    onTogglePaid: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val attColors = LocalAttendanceColors.current
    val isAdvance = payment.parsedType == PaymentType.ADVANCE
    val badgeFg = if (payment.isPaid) attColors.present.fg else attColors.halfDay.fg
    val badgeBg = if (payment.isPaid) attColors.present.bg else attColors.halfDay.bg

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onEdit() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isAdvance) attColors.overtime.bg else MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isAdvance) Icons.Default.MoneyOff else Icons.Default.Payments,
                    contentDescription = null,
                    tint = if (isAdvance) attColors.overtime.fg else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (showWorkerName) "$workerName • ${if (isAdvance) "Advance" else "Salary"}"
                    else payment.parsedType.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(AppDate.parse(payment.date)?.displayShort() ?: payment.date)
                        if (payment.note.isNotBlank()) append(" • ${payment.note}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = FormatUtils.currency(payment.amount, currencySymbol),
                    style = MaterialTheme.typography.titleSmall.merge(LedgerNumberStyle),
                    color = if (isAdvance) attColors.overtime.fg else MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onTogglePaid() },
                    shape = RoundedCornerShape(6.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = if (payment.isPaid) "Paid" else "Unpaid",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Delete payment",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
