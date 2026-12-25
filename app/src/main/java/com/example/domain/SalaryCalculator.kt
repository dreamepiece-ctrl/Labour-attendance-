package com.example.domain

import com.example.data.local.AttendanceEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AppDate
import com.example.data.model.AppMonth
import com.example.data.model.AppSettings
import com.example.data.model.AttendanceStatus
import com.example.data.model.FormatUtils
import com.example.data.model.MonthlyDaysBasis
import com.example.data.model.PaidLeavePolicy
import com.example.data.model.PaymentType
import com.example.data.model.SalaryType
import kotlin.math.abs

enum class SettlementStatus(val label: String) {
    SETTLED("Paid"),
    PARTIAL("Partial"),
    UNPAID("Unpaid"),
    NO_DUES("No Dues")
}

data class WorkerMonthSummary(
    val worker: WorkerEntity,
    val month: AppMonth,
    val dailyRecords: Map<Int, AttendanceEntity>,
    val fullDays: Int,
    val halfDays: Int,
    val absentDays: Int,
    val paidLeaves: Int,
    val unpaidLeaves: Int,
    val weeklyOffs: Int,
    val holidays: Int,
    val totalOtHours: Double,
    val payableDays: Double,
    val dailyEquivalentRate: Double,
    val fullDayEarnings: Double,
    val halfDayEarnings: Double,
    val paidLeaveEarnings: Double,
    val weeklyOffHolidayEarnings: Double,
    val baseEarnings: Double,
    val overtimeEarnings: Double,
    val totalEarnings: Double,
    val previousPendingBalance: Double,
    val openingPendingBalance: Double,
    val carriedFromPriorMonths: Double,
    val advanceDeductions: Double,
    val unpaidAdvances: Double,
    val salaryPaid: Double,
    val salaryUnpaidRecorded: Double,
    val totalDeductions: Double,
    val finalPayableSalary: Double,
    val remainingBalance: Double,
    val formulaExplanation: String,
    val settlementStatus: SettlementStatus
)

data class DashboardSummary(
    val totalLabourers: Int,
    val presentToday: Int,
    val absentToday: Int,
    val halfDayToday: Int,
    val onLeaveOrOffToday: Int,
    val unmarkedToday: Int,
    val totalOtHoursMonth: Double,
    val totalSalaryPayableMonth: Double,
    val totalPendingPaymentsMonth: Double,
    val totalPaidMonth: Double,
    val totalAdvancesMonth: Double
)

object SalaryCalculator {

    fun calculateDailyEquivalent(
        worker: WorkerEntity,
        month: AppMonth,
        settings: AppSettings
    ): Double = when (worker.parsedSalaryType) {
        SalaryType.DAILY -> worker.wageAmount
        SalaryType.WEEKLY -> worker.wageAmount / settings.weeklyDaysBasis.coerceAtLeast(1)
        SalaryType.MONTHLY -> {
            val baseDays = monthlyBaseDays(month, settings.monthlyDaysBasis)
            worker.wageAmount / baseDays.coerceAtLeast(1)
        }
    }

    fun monthlyBaseDays(month: AppMonth, basis: MonthlyDaysBasis): Int = when (basis) {
        MonthlyDaysBasis.MONTH_DAYS -> month.lengthOfMonth()
        MonthlyDaysBasis.FIXED_30 -> 30
        MonthlyDaysBasis.FIXED_26 -> 26
    }

    private fun computeMonthCore(
        worker: WorkerEntity,
        month: AppMonth,
        records: List<AttendanceEntity>,
        settings: AppSettings
    ): CoreEarnings {
        var fullDays = 0
        var halfDays = 0
        var absentDays = 0
        var paidLeaves = 0
        var unpaidLeaves = 0
        var weeklyOffs = 0
        var holidays = 0
        var totalOtHours = 0.0

        val dailyMap = mutableMapOf<Int, AttendanceEntity>()
        for (record in records) {
            val parsedDate = AppDate.parse(record.date) ?: continue
            dailyMap[parsedDate.day] = record
            totalOtHours += record.overtimeHours.coerceAtLeast(0.0)
            when (record.parsedStatus) {
                AttendanceStatus.PRESENT -> fullDays++
                AttendanceStatus.HALF_DAY -> halfDays++
                AttendanceStatus.ABSENT -> absentDays++
                AttendanceStatus.PAID_LEAVE -> paidLeaves++
                AttendanceStatus.UNPAID_LEAVE -> unpaidLeaves++
                AttendanceStatus.WEEKLY_OFF -> weeklyOffs++
                AttendanceStatus.HOLIDAY -> holidays++
            }
        }

        val paidLeaveFactor = if (worker.parsedPaidLeavePolicy == PaidLeavePolicy.PAID) 1.0 else 0.0
        val woFactor = if (settings.weeklyOffPaid) 1.0 else 0.0
        val hdFactor = if (settings.holidayPaid) 1.0 else 0.0

        val payableDays = fullDays +
            (halfDays * 0.5) +
            (paidLeaves * paidLeaveFactor) +
            (weeklyOffs * woFactor) +
            (holidays * hdFactor)

        val dailyRate = calculateDailyEquivalent(worker, month, settings)
        val fullDayEarnings = fullDays * dailyRate
        val halfDayEarnings = halfDays * (dailyRate * 0.5)
        val paidLeaveEarnings = paidLeaves * (dailyRate * paidLeaveFactor)
        val woHolidayEarnings = ((weeklyOffs * woFactor) + (holidays * hdFactor)) * dailyRate
        val baseEarnings = fullDayEarnings + halfDayEarnings + paidLeaveEarnings + woHolidayEarnings
        val overtimeEarnings = totalOtHours * worker.otHourlyRate

        return CoreEarnings(
            dailyMap = dailyMap,
            fullDays = fullDays,
            halfDays = halfDays,
            absentDays = absentDays,
            paidLeaves = paidLeaves,
            unpaidLeaves = unpaidLeaves,
            weeklyOffs = weeklyOffs,
            holidays = holidays,
            totalOtHours = totalOtHours,
            payableDays = payableDays,
            dailyRate = dailyRate,
            fullDayEarnings = fullDayEarnings,
            halfDayEarnings = halfDayEarnings,
            paidLeaveEarnings = paidLeaveEarnings,
            woHolidayEarnings = woHolidayEarnings,
            baseEarnings = baseEarnings,
            overtimeEarnings = overtimeEarnings
        )
    }

    fun calculateWorkerMonth(
        worker: WorkerEntity,
        month: AppMonth,
        allAttendanceForWorker: List<AttendanceEntity>,
        allPaymentsForWorker: List<PaymentEntity>,
        settings: AppSettings
    ): WorkerMonthSummary {
        val monthKey = month.toMonthKey()
        val startIso = month.startDateIso()
        val endIso = month.endDateIso()

        val monthAttendance = allAttendanceForWorker.filter { it.date in startIso..endIso }
        val monthPayments = allPaymentsForWorker.filter { it.monthKey == monthKey }

        // Automatically carry forward unsettled balances from earlier months
        val priorMonthKeys = buildSet {
            allAttendanceForWorker.forEach {
                val key = it.date.take(7)
                if (key.length == 7 && key < monthKey) add(key)
            }
            allPaymentsForWorker.forEach {
                if (it.monthKey.length == 7 && it.monthKey < monthKey) add(it.monthKey)
            }
        }

        var carriedPrior = 0.0
        for (priorKey in priorMonthKeys) {
            val priorMonth = AppMonth.parse(priorKey) ?: continue
            val pStart = priorMonth.startDateIso()
            val pEnd = priorMonth.endDateIso()
            val pAtt = allAttendanceForWorker.filter { it.date in pStart..pEnd }
            val pPay = allPaymentsForWorker.filter { it.monthKey == priorKey }
            val pCore = computeMonthCore(worker, priorMonth, pAtt, settings)
            val pAdvancesPaid = pPay.filter { it.parsedType == PaymentType.ADVANCE && it.isPaid }.sumOf { it.amount }
            val pSalaryPaid = pPay.filter { it.parsedType == PaymentType.SALARY && it.isPaid }.sumOf { it.amount }
            carriedPrior += (pCore.baseEarnings + pCore.overtimeEarnings - pAdvancesPaid - pSalaryPaid)
        }

        val core = computeMonthCore(worker, month, monthAttendance, settings)
        val totalEarnings = core.baseEarnings + core.overtimeEarnings
        val openingPending = worker.previousPendingBalance
        val previousPendingTotal = openingPending + carriedPrior

        val advanceDeductions = monthPayments
            .filter { it.parsedType == PaymentType.ADVANCE && it.isPaid }
            .sumOf { it.amount }
        val unpaidAdvances = monthPayments
            .filter { it.parsedType == PaymentType.ADVANCE && !it.isPaid }
            .sumOf { it.amount }
        val salaryPaid = monthPayments
            .filter { it.parsedType == PaymentType.SALARY && it.isPaid }
            .sumOf { it.amount }
        val salaryUnpaidRecorded = monthPayments
            .filter { it.parsedType == PaymentType.SALARY && !it.isPaid }
            .sumOf { it.amount }

        val totalDeductions = advanceDeductions
        val finalPayable = (totalEarnings + previousPendingTotal) - totalDeductions
        val remaining = finalPayable - salaryPaid

        val formula = buildFormulaExplanation(worker, month, settings, core.dailyRate, core.payableDays)

        val status = when {
            finalPayable <= 0.01 && abs(remaining) <= 0.01 -> SettlementStatus.NO_DUES
            remaining <= 0.01 -> SettlementStatus.SETTLED
            salaryPaid > 0.01 -> SettlementStatus.PARTIAL
            else -> SettlementStatus.UNPAID
        }

        return WorkerMonthSummary(
            worker = worker,
            month = month,
            dailyRecords = core.dailyMap,
            fullDays = core.fullDays,
            halfDays = core.halfDays,
            absentDays = core.absentDays,
            paidLeaves = core.paidLeaves,
            unpaidLeaves = core.unpaidLeaves,
            weeklyOffs = core.weeklyOffs,
            holidays = core.holidays,
            totalOtHours = core.totalOtHours,
            payableDays = core.payableDays,
            dailyEquivalentRate = core.dailyRate,
            fullDayEarnings = core.fullDayEarnings,
            halfDayEarnings = core.halfDayEarnings,
            paidLeaveEarnings = core.paidLeaveEarnings,
            weeklyOffHolidayEarnings = core.woHolidayEarnings,
            baseEarnings = core.baseEarnings,
            overtimeEarnings = core.overtimeEarnings,
            totalEarnings = totalEarnings,
            previousPendingBalance = previousPendingTotal,
            openingPendingBalance = openingPending,
            carriedFromPriorMonths = carriedPrior,
            advanceDeductions = advanceDeductions,
            unpaidAdvances = unpaidAdvances,
            salaryPaid = salaryPaid,
            salaryUnpaidRecorded = salaryUnpaidRecorded,
            totalDeductions = totalDeductions,
            finalPayableSalary = finalPayable,
            remainingBalance = remaining,
            formulaExplanation = formula,
            settlementStatus = status
        )
    }

    private fun buildFormulaExplanation(
        worker: WorkerEntity,
        month: AppMonth,
        settings: AppSettings,
        dailyRate: Double,
        payableDays: Double
    ): String {
        val sym = settings.currencySymbol
        return when (worker.parsedSalaryType) {
            SalaryType.DAILY ->
                "${FormatUtils.currency(worker.wageAmount, sym)}/day × ${FormatUtils.number(payableDays)} payable days"
            SalaryType.WEEKLY -> {
                val weeks = payableDays / settings.weeklyDaysBasis.coerceAtLeast(1)
                "${FormatUtils.currency(worker.wageAmount, sym)} ÷ ${settings.weeklyDaysBasis}d = ${FormatUtils.currency(dailyRate, sym)}/day × ${FormatUtils.number(payableDays)}d (${FormatUtils.number(weeks)} wk)"
            }
            SalaryType.MONTHLY -> {
                val baseDays = monthlyBaseDays(month, settings.monthlyDaysBasis)
                "${FormatUtils.currency(worker.wageAmount, sym)} ÷ $baseDays days = ${FormatUtils.currency(dailyRate, sym)}/day × ${FormatUtils.number(payableDays)}d"
            }
        }
    }

    fun calculateDashboard(
        workers: List<WorkerEntity>,
        todayAttendance: Map<Long, AttendanceEntity>,
        monthSummaries: List<WorkerMonthSummary>
    ): DashboardSummary {
        var present = 0
        var absent = 0
        var halfDay = 0
        var leaveOrOff = 0
        var unmarked = 0

        for (w in workers) {
            val rec = todayAttendance[w.id]
            if (rec == null) {
                unmarked++
            } else {
                when (rec.parsedStatus) {
                    AttendanceStatus.PRESENT -> present++
                    AttendanceStatus.ABSENT -> absent++
                    AttendanceStatus.HALF_DAY -> halfDay++
                    AttendanceStatus.PAID_LEAVE,
                    AttendanceStatus.UNPAID_LEAVE,
                    AttendanceStatus.WEEKLY_OFF,
                    AttendanceStatus.HOLIDAY -> leaveOrOff++
                }
            }
        }

        return DashboardSummary(
            totalLabourers = workers.size,
            presentToday = present,
            absentToday = absent,
            halfDayToday = halfDay,
            onLeaveOrOffToday = leaveOrOff,
            unmarkedToday = unmarked,
            totalOtHoursMonth = monthSummaries.sumOf { it.totalOtHours },
            totalSalaryPayableMonth = monthSummaries.sumOf { it.finalPayableSalary },
            totalPendingPaymentsMonth = monthSummaries.sumOf { it.remainingBalance.coerceAtLeast(0.0) },
            totalPaidMonth = monthSummaries.sumOf { it.salaryPaid },
            totalAdvancesMonth = monthSummaries.sumOf { it.advanceDeductions }
        )
    }

    private data class CoreEarnings(
        val dailyMap: Map<Int, AttendanceEntity>,
        val fullDays: Int,
        val halfDays: Int,
        val absentDays: Int,
        val paidLeaves: Int,
        val unpaidLeaves: Int,
        val weeklyOffs: Int,
        val holidays: Int,
        val totalOtHours: Double,
        val payableDays: Double,
        val dailyRate: Double,
        val fullDayEarnings: Double,
        val halfDayEarnings: Double,
        val paidLeaveEarnings: Double,
        val woHolidayEarnings: Double,
        val baseEarnings: Double,
        val overtimeEarnings: Double
    )
}
