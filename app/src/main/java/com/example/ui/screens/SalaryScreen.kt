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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AppDate
import com.example.data.model.AppMonth
import com.example.data.model.FormatUtils
import com.example.data.model.PaymentType
import com.example.domain.SettlementStatus
import com.example.domain.WorkerMonthSummary
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthStepperBar
import com.example.ui.components.PaymentFormDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkerAvatar
import com.example.ui.theme.LedgerNumberStyle
import com.example.ui.theme.LocalAttendanceColors
import com.example.ui.viewmodel.RegisterUiState

private enum class SalaryFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    PAID("Paid")
}

@Composable
fun SalaryScreen(
    uiState: RegisterUiState,
    onStepMonth: (Int) -> Unit,
    onSavePayment: (Long, Long, PaymentType, Double, AppDate, AppMonth, Boolean, String) -> Unit,
    onTogglePaymentPaid: (PaymentEntity) -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    onOpenWorkerDetail: (Long) -> Unit,
    onAddWorker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sym = uiState.settings.currencySymbol
    val attColors = LocalAttendanceColors.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Salaries, 1 = Payments Log
    var filter by remember { mutableStateOf(SalaryFilter.ALL) }

    var dialogTarget by remember { mutableStateOf<Pair<WorkerEntity, PaymentType>?>(null) }
    var editingPayment by remember { mutableStateOf<PaymentEntity?>(null) }
    var deletingPayment by remember { mutableStateOf<PaymentEntity?>(null) }

    val workersById = remember(uiState.workers) { uiState.workers.associateBy { it.id } }

    val totalEarned = remember(uiState.monthSummaries) { uiState.monthSummaries.sumOf { it.totalEarnings } }
    val totalAdvances = remember(uiState.monthSummaries) { uiState.monthSummaries.sumOf { it.advanceDeductions } }
    val totalPaid = remember(uiState.monthSummaries) { uiState.monthSummaries.sumOf { it.salaryPaid } }
    val totalRemaining = remember(uiState.monthSummaries) { uiState.monthSummaries.sumOf { it.remainingBalance.coerceAtLeast(0.0) } }

    val filteredSummaries = remember(uiState.monthSummaries, filter) {
        when (filter) {
            SalaryFilter.ALL -> uiState.monthSummaries
            SalaryFilter.PENDING -> uiState.monthSummaries.filter { it.remainingBalance > 0.01 }
            SalaryFilter.PAID -> uiState.monthSummaries.filter { it.settlementStatus == SettlementStatus.SETTLED }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MonthStepperBar(
                month = uiState.selectedMonth,
                onPrevious = { onStepMonth(-1) },
                onNext = { onStepMonth(1) }
            )

            // Compact Totals Strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PayrollStat("Earned", FormatUtils.currency(totalEarned, sym), MaterialTheme.colorScheme.primary)
                    PayrollStat("Advances", FormatUtils.currency(totalAdvances, sym), attColors.overtime.fg)
                    PayrollStat("Paid", FormatUtils.currency(totalPaid, sym), attColors.present.fg)
                    PayrollStat("Pending", FormatUtils.currency(totalRemaining, sym), attColors.absent.fg)
                }
            }
        }

        PrimaryTabRow(
            selectedTabIndex = activeTab,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Salaries (${uiState.monthSummaries.size})") }
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("Payments (${uiState.monthPayments.size})") }
            )
        }

        if (activeTab == 0) {
            if (uiState.workers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.Groups,
                        title = "No labourers to pay yet",
                        subtitle = "Add labourers and mark attendance to automatically calculate Daily, Weekly, or Monthly salaries and overtime.",
                        actionLabel = "Add Labourer",
                        onAction = onAddWorker
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SalaryFilter.entries.forEach { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(f.label) }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredSummaries, key = { it.worker.id }) { summary ->
                        SalaryWorkerCard(
                            summary = summary,
                            currencySymbol = sym,
                            onPay = { dialogTarget = summary.worker to PaymentType.SALARY },
                            onAdvance = { dialogTarget = summary.worker to PaymentType.ADVANCE },
                            onOpenDetail = { onOpenWorkerDetail(summary.worker.id) }
                        )
                    }
                }
            }
        } else {
            if (uiState.monthPayments.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = "No payments in ${uiState.selectedMonth.displayShort()}",
                        subtitle = "Salary payouts and advance deductions recorded for this month will appear here. Tap any Paid/Unpaid chip to toggle its status."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.monthPayments, key = { it.id }) { payment ->
                        val wName = workersById[payment.workerId]?.name ?: "Unknown"
                        PaymentHistoryRow(
                            payment = payment,
                            workerName = wName,
                            currencySymbol = sym,
                            showWorkerName = true,
                            onTogglePaid = { onTogglePaymentPaid(payment) },
                            onEdit = { editingPayment = payment },
                            onDelete = { deletingPayment = payment }
                        )
                    }
                }
            }
        }
    }

    dialogTarget?.let { (worker, type) ->
        val summary = uiState.monthSummariesByWorkerId[worker.id]
        val suggested = if (type == PaymentType.SALARY) {
            (summary?.remainingBalance ?: 0.0).coerceAtLeast(0.0)
        } else 0.0
        PaymentFormDialog(
            worker = worker,
            defaultType = type,
            defaultAmount = suggested,
            defaultMonth = uiState.selectedMonth,
            currencySymbol = sym,
            onDismiss = { dialogTarget = null },
            onSave = { id, pType, amt, date, month, isPaid, note ->
                onSavePayment(id, worker.id, pType, amt, date, month, isPaid, note)
            }
        )
    }

    editingPayment?.let { payment ->
        val worker = workersById[payment.workerId]
        if (worker != null) {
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
        } else {
            editingPayment = null
        }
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
private fun PayrollStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.merge(LedgerNumberStyle),
            color = color,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SalaryWorkerCard(
    summary: WorkerMonthSummary,
    currencySymbol: String,
    onPay: () -> Unit,
    onAdvance: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val attColors = LocalAttendanceColors.current
    val (statusFg, statusBg) = when (summary.settlementStatus) {
        SettlementStatus.SETTLED -> attColors.present.fg to attColors.present.bg
        SettlementStatus.PARTIAL -> attColors.halfDay.fg to attColors.halfDay.bg
        SettlementStatus.UNPAID -> attColors.absent.fg to attColors.absent.bg
        SettlementStatus.NO_DUES -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onOpenDetail() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WorkerAvatar(name = summary.worker.name, size = 42.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.worker.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${FormatUtils.number(summary.payableDays)} payable days" +
                            if (summary.totalOtHours > 0) " • ${FormatUtils.hours(summary.totalOtHours)} OT" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(summary.settlementStatus.label, statusFg, statusBg)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniSalaryMetric("Earned", FormatUtils.currency(summary.totalEarnings, currencySymbol))
                MiniSalaryMetric("Prev Bal", FormatUtils.currency(summary.previousPendingBalance, currencySymbol))
                MiniSalaryMetric("Advance", FormatUtils.currency(summary.advanceDeductions, currencySymbol), attColors.overtime.fg)
                MiniSalaryMetric("Paid", FormatUtils.currency(summary.salaryPaid, currencySymbol), attColors.present.fg)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Balance Due",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.currency(summary.remainingBalance, currencySymbol),
                        style = MaterialTheme.typography.titleLarge.merge(LedgerNumberStyle),
                        color = if (summary.remainingBalance > 0.01) attColors.absent.fg else attColors.present.fg
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onAdvance,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("salary_advance_${summary.worker.id}")
                    ) {
                        Icon(Icons.Default.MoneyOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Advance", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onPay,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("salary_pay_${summary.worker.id}")
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pay", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniSalaryMetric(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge.merge(LedgerNumberStyle), color = color)
    }
}
