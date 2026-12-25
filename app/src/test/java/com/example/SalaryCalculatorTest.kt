package com.example

import com.example.data.local.AttendanceEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AppMonth
import com.example.data.model.AppSettings
import com.example.data.model.AttendanceStatus
import com.example.data.model.MonthlyDaysBasis
import com.example.data.model.PaidLeavePolicy
import com.example.data.model.PaymentType
import com.example.data.model.SalaryType
import com.example.domain.SalaryCalculator
import com.example.domain.SettlementStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class SalaryCalculatorTest {

    @Test
    fun dailySalary_calculatesPresentHalfDayPaidLeaveOvertimeAndAdvance() {
        val worker = WorkerEntity(
            id = 1L,
            name = "Ravi Kumar",
            salaryType = SalaryType.DAILY.name,
            wageAmount = 800.0,
            otHourlyRate = 120.0,
            previousPendingBalance = 500.0,
            paidLeavePolicy = PaidLeavePolicy.PAID.name
        )
        val month = AppMonth(2026, 12)
        val attendance = listOf(
            AttendanceEntity(1L, "2026-12-01", AttendanceStatus.PRESENT.name, 2.0),
            AttendanceEntity(1L, "2026-12-02", AttendanceStatus.PRESENT.name, 0.0),
            AttendanceEntity(1L, "2026-12-03", AttendanceStatus.HALF_DAY.name, 1.5),
            AttendanceEntity(1L, "2026-12-04", AttendanceStatus.ABSENT.name, 0.0),
            AttendanceEntity(1L, "2026-12-05", AttendanceStatus.PAID_LEAVE.name, 0.0),
            AttendanceEntity(1L, "2026-12-06", AttendanceStatus.UNPAID_LEAVE.name, 0.0)
        )
        val payments = listOf(
            PaymentEntity(1L, 1L, PaymentType.ADVANCE.name, 1000.0, "2026-12-05", "2026-12", isPaid = true),
            PaymentEntity(2L, 1L, PaymentType.SALARY.name, 1500.0, "2026-12-06", "2026-12", isPaid = true),
            PaymentEntity(3L, 1L, PaymentType.ADVANCE.name, 300.0, "2026-12-06", "2026-12", isPaid = false)
        )
        val summary = SalaryCalculator.calculateWorkerMonth(worker, month, attendance, payments, AppSettings())

        // Payable days = 2 (P) + 0.5 (H) + 1 (PL) = 3.5 days
        assertEquals(3.5, summary.payableDays, 0.001)
        assertEquals(2800.0, summary.baseEarnings, 0.001)
        // OT = 3.5h * 120 = 420
        assertEquals(420.0, summary.overtimeEarnings, 0.001)
        // Total earnings = 3220
        assertEquals(3220.0, summary.totalEarnings, 0.001)
        // Final payable = 3220 + 500 (prev) - 1000 (paid advance) = 2720
        assertEquals(2720.0, summary.finalPayableSalary, 0.001)
        // Remaining = 2720 - 1500 (paid salary) = 1220
        assertEquals(1220.0, summary.remainingBalance, 0.001)
        assertEquals(SettlementStatus.PARTIAL, summary.settlementStatus)
    }

    @Test
    fun weeklySalary_usesConfiguredDaysBasis() {
        val worker = WorkerEntity(
            id = 2L,
            name = "Imran Ali",
            salaryType = SalaryType.WEEKLY.name,
            wageAmount = 4200.0,
            otHourlyRate = 100.0
        )
        val month = AppMonth(2026, 12)
        val settings = AppSettings(weeklyDaysBasis = 6)
        val attendance = (1..6).map { d ->
            AttendanceEntity(2L, String.format("2026-12-%02d", d), AttendanceStatus.PRESENT.name)
        }
        val summary = SalaryCalculator.calculateWorkerMonth(worker, month, attendance, emptyList(), settings)
        assertEquals(700.0, summary.dailyEquivalentRate, 0.001)
        assertEquals(4200.0, summary.baseEarnings, 0.001)
    }

    @Test
    fun monthlySalary_carriesForwardPriorMonthBalance() {
        val worker = WorkerEntity(
            id = 3L,
            name = "Suresh Patel",
            salaryType = SalaryType.MONTHLY.name,
            wageAmount = 18000.0,
            otHourlyRate = 80.0
        )
        val settings = AppSettings(monthlyDaysBasis = MonthlyDaysBasis.FIXED_30)
        val attendance = listOf(
            // Nov: 10 present days = 6000 earned
            *(1..10).map { d ->
                AttendanceEntity(3L, String.format("2026-11-%02d", d), AttendanceStatus.PRESENT.name)
            }.toTypedArray(),
            // Dec: 5 present days = 3000 earned
            *(1..5).map { d ->
                AttendanceEntity(3L, String.format("2026-12-%02d", d), AttendanceStatus.PRESENT.name)
            }.toTypedArray()
        )
        val payments = listOf(
            PaymentEntity(1L, 3L, PaymentType.SALARY.name, 4000.0, "2026-11-30", "2026-11", isPaid = true)
        )
        val decSummary = SalaryCalculator.calculateWorkerMonth(worker, AppMonth(2026, 12), attendance, payments, settings)
        // Nov earned 6000 - paid 4000 = 2000 carried forward
        assertEquals(2000.0, decSummary.carriedFromPriorMonths, 0.001)
        assertEquals(3000.0, decSummary.baseEarnings, 0.001)
        assertEquals(5000.0, decSummary.finalPayableSalary, 0.001)
    }
}
