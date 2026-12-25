package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.WorkerEntity
import com.example.data.model.AppDate
import com.example.data.model.AppMonth
import com.example.data.model.AppSettings
import com.example.data.model.AttendanceStatus
import com.example.data.model.MonthlyDaysBasis
import com.example.data.model.PaidLeavePolicy
import com.example.data.model.PaymentType
import com.example.data.model.SalaryType
import com.example.data.model.ThemeMode
import com.example.data.repository.RegisterRepository
import com.example.domain.DashboardSummary
import com.example.domain.SalaryCalculator
import com.example.domain.WorkerMonthSummary
import com.example.export.ReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RegisterUiState(
    val isLoading: Boolean = true,
    val workers: List<WorkerEntity> = emptyList(),
    val allAttendance: List<AttendanceEntity> = emptyList(),
    val allPayments: List<PaymentEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val selectedDate: AppDate = AppDate.today(),
    val selectedMonth: AppMonth = AppMonth.current(),
    val todayDate: AppDate = AppDate.today(),
    val dateAttendanceMap: Map<Long, AttendanceEntity> = emptyMap(),
    val todayAttendanceMap: Map<Long, AttendanceEntity> = emptyMap(),
    val monthSummaries: List<WorkerMonthSummary> = emptyList(),
    val monthSummariesByWorkerId: Map<Long, WorkerMonthSummary> = emptyMap(),
    val dashboard: DashboardSummary = DashboardSummary(
        totalLabourers = 0,
        presentToday = 0,
        absentToday = 0,
        halfDayToday = 0,
        onLeaveOrOffToday = 0,
        unmarkedToday = 0,
        totalOtHoursMonth = 0.0,
        totalSalaryPayableMonth = 0.0,
        totalPendingPaymentsMonth = 0.0,
        totalPaidMonth = 0.0,
        totalAdvancesMonth = 0.0
    ),
    val selectedWorkerPayments: List<PaymentEntity> = emptyList(),
    val monthPayments: List<PaymentEntity> = emptyList()
)

class RegisterViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    private val repository = RegisterRepository(database, settingsStore)

    private val _selectedDate = MutableStateFlow(AppDate.today())
    private val _selectedMonth = MutableStateFlow(AppMonth.current())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<RegisterUiState> = combine(
        repository.workersFlow,
        repository.attendanceFlow,
        repository.paymentsFlow,
        repository.settingsFlow,
        _selectedDate,
        _selectedMonth
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val workers = args[0] as List<WorkerEntity>
        @Suppress("UNCHECKED_CAST")
        val allAttendance = args[1] as List<AttendanceEntity>
        @Suppress("UNCHECKED_CAST")
        val allPayments = args[2] as List<PaymentEntity>
        val settings = args[3] as AppSettings
        val selectedDate = args[4] as AppDate
        val selectedMonth = args[5] as AppMonth

        val today = AppDate.today()
        val todayIso = today.toIsoString()
        val selectedIso = selectedDate.toIsoString()
        val monthKey = selectedMonth.toMonthKey()

        val attendanceByWorker = allAttendance.groupBy { it.workerId }
        val paymentsByWorker = allPayments.groupBy { it.workerId }

        val dateAttendanceMap = allAttendance
            .filter { it.date == selectedIso }
            .associateBy { it.workerId }

        val todayAttendanceMap = allAttendance
            .filter { it.date == todayIso }
            .associateBy { it.workerId }

        val summaries = workers.map { worker ->
            SalaryCalculator.calculateWorkerMonth(
                worker = worker,
                month = selectedMonth,
                allAttendanceForWorker = attendanceByWorker[worker.id].orEmpty(),
                allPaymentsForWorker = paymentsByWorker[worker.id].orEmpty(),
                settings = settings
            )
        }

        // Dashboard uses current month for monthly KPIs so it always reflects active payroll accurately
        val currentMonth = AppMonth.current()
        val currentMonthSummaries = if (currentMonth == selectedMonth) {
            summaries
        } else {
            workers.map { worker ->
                SalaryCalculator.calculateWorkerMonth(
                    worker = worker,
                    month = currentMonth,
                    allAttendanceForWorker = attendanceByWorker[worker.id].orEmpty(),
                    allPaymentsForWorker = paymentsByWorker[worker.id].orEmpty(),
                    settings = settings
                )
            }
        }

        val dashboard = SalaryCalculator.calculateDashboard(
            workers = workers,
            todayAttendance = todayAttendanceMap,
            monthSummaries = currentMonthSummaries
        )

        RegisterUiState(
            isLoading = false,
            workers = workers,
            allAttendance = allAttendance,
            allPayments = allPayments,
            settings = settings,
            selectedDate = selectedDate,
            selectedMonth = selectedMonth,
            todayDate = today,
            dateAttendanceMap = dateAttendanceMap,
            todayAttendanceMap = todayAttendanceMap,
            monthSummaries = summaries,
            monthSummariesByWorkerId = summaries.associateBy { it.worker.id },
            dashboard = dashboard,
            monthPayments = allPayments.filter { it.monthKey == monthKey }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RegisterUiState(isLoading = true)
    )

    // Date & Month Navigation
    fun selectDate(date: AppDate) {
        _selectedDate.value = date
        if (date.toAppMonth() != _selectedMonth.value) {
            _selectedMonth.value = date.toAppMonth()
        }
    }

    fun stepDate(days: Int) {
        selectDate(_selectedDate.value.plusDays(days))
    }

    fun selectMonth(month: AppMonth) {
        _selectedMonth.value = month
    }

    fun stepMonth(delta: Int) {
        _selectedMonth.value = _selectedMonth.value.plusMonths(delta)
    }

    // Worker CRUD
    fun saveWorker(
        id: Long = 0L,
        name: String,
        phone: String,
        role: String,
        salaryType: SalaryType,
        wageAmount: Double,
        otHourlyRate: Double,
        previousPendingBalance: Double,
        paidLeavePolicy: PaidLeavePolicy
    ) {
        viewModelScope.launch {
            val worker = WorkerEntity(
                id = id,
                name = name.trim(),
                phone = phone.trim(),
                role = role.trim(),
                salaryType = salaryType.name,
                wageAmount = wageAmount.coerceAtLeast(0.0),
                otHourlyRate = otHourlyRate.coerceAtLeast(0.0),
                previousPendingBalance = previousPendingBalance,
                paidLeavePolicy = paidLeavePolicy.name
            )
            repository.saveWorker(worker)
            emitMessage(if (id == 0L) "Added ${worker.name}" else "Updated ${worker.name}")
        }
    }

    fun deleteWorker(worker: WorkerEntity) {
        viewModelScope.launch {
            repository.deleteWorker(worker.id)
            emitMessage("Removed ${worker.name}")
        }
    }

    // Attendance Marking
    fun markAttendance(
        workerId: Long,
        date: AppDate,
        status: AttendanceStatus,
        overtimeHours: Double? = null,
        note: String? = null
    ) {
        viewModelScope.launch {
            val iso = date.toIsoString()
            val existing = uiState.value.allAttendance.firstOrNull { it.workerId == workerId && it.date == iso }
            val ot = overtimeHours ?: existing?.overtimeHours ?: 0.0
            val finalNote = note ?: existing?.note ?: ""
            repository.markAttendance(workerId, iso, status, ot, finalNote)
        }
    }

    fun updateOvertime(workerId: Long, date: AppDate, overtimeHours: Double) {
        viewModelScope.launch {
            repository.updateOvertime(workerId, date.toIsoString(), overtimeHours)
        }
    }

    fun clearAttendance(workerId: Long, date: AppDate) {
        viewModelScope.launch {
            repository.clearAttendance(workerId, date.toIsoString())
        }
    }

    fun markAllPresentForSelectedDate() {
        viewModelScope.launch {
            val state = uiState.value
            if (state.workers.isEmpty()) return@launch
            repository.markAllPresent(
                workerIds = state.workers.map { it.id },
                dateIso = state.selectedDate.toIsoString(),
                existingByWorker = state.dateAttendanceMap
            )
            emitMessage("Marked all ${state.workers.size} labourers Present")
        }
    }

    // Payments & Advances
    fun savePayment(
        id: Long = 0L,
        workerId: Long,
        type: PaymentType,
        amount: Double,
        date: AppDate,
        month: AppMonth,
        isPaid: Boolean,
        note: String
    ) {
        viewModelScope.launch {
            repository.savePayment(
                PaymentEntity(
                    id = id,
                    workerId = workerId,
                    type = type.name,
                    amount = amount.coerceAtLeast(0.0),
                    date = date.toIsoString(),
                    monthKey = month.toMonthKey(),
                    isPaid = isPaid,
                    note = note.trim()
                )
            )
            val label = if (type == PaymentType.ADVANCE) "Advance" else "Payment"
            emitMessage(if (id == 0L) "$label recorded" else "$label updated")
        }
    }

    fun togglePaymentPaidStatus(payment: PaymentEntity) {
        viewModelScope.launch {
            val newStatus = !payment.isPaid
            repository.setPaymentPaidStatus(payment.id, newStatus)
            emitMessage(if (newStatus) "Marked as Paid" else "Marked as Unpaid")
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch {
            repository.deletePayment(payment.id)
            emitMessage("Payment record deleted")
        }
    }

    // Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun toggleLightDark(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch { repository.setCurrencySymbol(symbol) }
    }

    fun setWeeklyDaysBasis(days: Int) {
        viewModelScope.launch { repository.setWeeklyDaysBasis(days) }
    }

    fun setMonthlyDaysBasis(basis: MonthlyDaysBasis) {
        viewModelScope.launch { repository.setMonthlyDaysBasis(basis) }
    }

    fun setWeeklyOffPaid(paid: Boolean) {
        viewModelScope.launch { repository.setWeeklyOffPaid(paid) }
    }

    fun setHolidayPaid(paid: Boolean) {
        viewModelScope.launch { repository.setHolidayPaid(paid) }
    }

    // Exports & Backup
    fun exportPdfToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val state = uiState.value
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        ReportExporter.generatePdf(out, state.selectedMonth, state.monthSummaries, state.settings)
                    } ?: error("Could not open destination file")
                }
            }.onSuccess {
                emitMessage("PDF report saved for ${state.selectedMonth.displayShort()}")
            }.onFailure {
                emitMessage("PDF export failed: ${it.message ?: "Unknown error"}")
            }
        }
    }

    fun sharePdf(context: Context) {
        viewModelScope.launch {
            val state = uiState.value
            val fileName = "Labour_Register_${state.selectedMonth.toMonthKey()}.pdf"
            runCatching {
                withContext(Dispatchers.IO) {
                    ReportExporter.shareFile(context, fileName, "application/pdf") { out ->
                        ReportExporter.generatePdf(out, state.selectedMonth, state.monthSummaries, state.settings)
                    }
                }
            }.onFailure {
                emitMessage("Could not share PDF: ${it.message ?: "Unknown error"}")
            }
        }
    }

    fun exportExcelToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val state = uiState.value
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        ReportExporter.generateExcelXlsx(out, state.selectedMonth, state.monthSummaries, state.settings)
                    } ?: error("Could not open destination file")
                }
            }.onSuccess {
                emitMessage("Excel report (.xlsx) saved for ${state.selectedMonth.displayShort()}")
            }.onFailure {
                emitMessage("Excel export failed: ${it.message ?: "Unknown error"}")
            }
        }
    }

    fun shareExcel(context: Context) {
        viewModelScope.launch {
            val state = uiState.value
            val fileName = "Labour_Register_${state.selectedMonth.toMonthKey()}.xlsx"
            runCatching {
                withContext(Dispatchers.IO) {
                    ReportExporter.shareFile(
                        context,
                        fileName,
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    ) { out ->
                        ReportExporter.generateExcelXlsx(out, state.selectedMonth, state.monthSummaries, state.settings)
                    }
                }
            }.onFailure {
                emitMessage("Could not share Excel: ${it.message ?: "Unknown error"}")
            }
        }
    }

    fun saveBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = repository.createBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open backup destination")
                }
            }.onSuccess {
                emitMessage("Backup saved successfully")
            }.onFailure {
                emitMessage("Backup failed: ${it.message ?: "Unknown error"}")
            }
        }
    }

    fun restoreBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Could not read backup file")
                }
                repository.restoreFromBackupJson(json).getOrThrow()
            }.onSuccess { stats ->
                emitMessage("Restored ${stats.workerCount} workers, ${stats.attendanceCount} attendance & ${stats.paymentCount} payments")
            }.onFailure {
                emitMessage("Restore failed: ${it.message ?: "Invalid file"}")
            }
        }
    }

    private fun emitMessage(message: String) {
        _messages.tryEmit(message)
    }
}
