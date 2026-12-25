package com.example.data.model

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

enum class SalaryType(val label: String, val shortLabel: String) {
    DAILY("Daily Salary", "Daily"),
    WEEKLY("Weekly Salary", "Weekly"),
    MONTHLY("Monthly Salary", "Monthly")
}

enum class PaidLeavePolicy(val label: String, val description: String) {
    PAID("Paid", "Paid leaves count as payable days"),
    UNPAID("Unpaid", "Paid leaves do not add to payable days")
}

enum class AttendanceStatus(
    val code: String,
    val label: String,
    val shortLabel: String,
    val dayValue: Double
) {
    PRESENT("P", "Present (Full Day)", "Present", 1.0),
    HALF_DAY("H", "Half Day", "Half Day", 0.5),
    ABSENT("A", "Absent", "Absent", 0.0),
    PAID_LEAVE("PL", "Paid Leave", "Paid Leave", 1.0),
    UNPAID_LEAVE("UL", "Unpaid Leave", "Unpaid Leave", 0.0),
    WEEKLY_OFF("WO", "Weekly Off", "Weekly Off", 1.0),
    HOLIDAY("HD", "Holiday", "Holiday", 1.0)
}

enum class PaymentType(val label: String) {
    SALARY("Salary Payment"),
    ADVANCE("Advance Deduction")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class MonthlyDaysBasis(val label: String, val description: String) {
    MONTH_DAYS("Calendar Days", "Actual days in the month (28–31)"),
    FIXED_30("Fixed 30 Days", "Always divide monthly wage by 30"),
    FIXED_26("Fixed 26 Days", "Divide monthly wage by 26 working days")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currencySymbol: String = "₹",
    val weeklyDaysBasis: Int = 6,
    val monthlyDaysBasis: MonthlyDaysBasis = MonthlyDaysBasis.MONTH_DAYS,
    val weeklyOffPaid: Boolean = true,
    val holidayPaid: Boolean = true
)

/**
 * Lightweight API-24-safe date value backed by YYYY-MM-DD strings.
 */
data class AppDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<AppDate> {

    fun toIsoString(): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun toAppMonth(): AppMonth = AppMonth(year, month)

    fun plusDays(days: Int): AppDate {
        val cal = toCalendar()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return fromCalendar(cal)
    }

    fun dayOfWeekShort(): String {
        val cal = toCalendar()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "Sun"
            Calendar.MONDAY -> "Mon"
            Calendar.TUESDAY -> "Tue"
            Calendar.WEDNESDAY -> "Wed"
            Calendar.THURSDAY -> "Thu"
            Calendar.FRIDAY -> "Fri"
            Calendar.SATURDAY -> "Sat"
            else -> ""
        }
    }

    fun dayOfWeekInitial(): String = dayOfWeekShort().take(1)

    fun isSunday(): Boolean = toCalendar().get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY

    fun isWeekend(): Boolean {
        val dow = toCalendar().get(Calendar.DAY_OF_WEEK)
        return dow == Calendar.SUNDAY
    }

    fun displayShort(): String {
        val monthShort = AppMonth.shortMonthName(month)
        return "$day $monthShort $year"
    }

    fun displayWithWeekday(): String = "${dayOfWeekShort()}, $day ${AppMonth.shortMonthName(month)} $year"

    fun toMillis(): Long = toCalendar().timeInMillis

    private fun toCalendar(): Calendar = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day)
        set(Calendar.HOUR_OF_DAY, 12)
    }

    override fun compareTo(other: AppDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    companion object {
        fun today(): AppDate = fromCalendar(Calendar.getInstance())

        fun fromCalendar(cal: Calendar): AppDate = AppDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )

        fun fromMillis(millis: Long): AppDate {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return fromCalendar(cal)
        }

        fun parse(iso: String): AppDate? {
            val parts = iso.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..31) return null
            return AppDate(y, m, d)
        }
    }
}

data class AppMonth(
    val year: Int,
    val month: Int // 1..12
) : Comparable<AppMonth> {

    fun toMonthKey(): String = String.format(Locale.US, "%04d-%02d", year, month)

    fun plusMonths(delta: Int): AppMonth {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        return AppMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun lengthOfMonth(): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** 0 = Sunday, 1 = Monday, ..., 6 = Saturday */
    fun firstDayOfWeekIndex(): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - 1
    }

    fun dateForDay(day: Int): AppDate = AppDate(year, month, day)

    fun startDateIso(): String = AppDate(year, month, 1).toIsoString()

    fun endDateIso(): String = AppDate(year, month, lengthOfMonth()).toIsoString()

    fun displayTitle(): String = "${fullMonthName(month)} $year"

    fun displayShort(): String = "${shortMonthName(month)} $year"

    override fun compareTo(other: AppMonth): Int {
        if (year != other.year) return year.compareTo(other.year)
        return month.compareTo(other.month)
    }

    companion object {
        private val SHORT_NAMES = arrayOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        private val FULL_NAMES = arrayOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )

        fun shortMonthName(month: Int): String = SHORT_NAMES.getOrElse(month - 1) { "" }
        fun fullMonthName(month: Int): String = FULL_NAMES.getOrElse(month - 1) { "" }

        fun current(): AppMonth {
            val today = AppDate.today()
            return AppMonth(today.year, today.month)
        }

        fun parse(key: String): AppMonth? {
            val parts = key.trim().split("-")
            if (parts.size != 2) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            if (m !in 1..12) return null
            return AppMonth(y, m)
        }
    }
}

object FormatUtils {
    fun currency(amount: Double, symbol: String): String {
        val sign = if (amount < -0.004) "-" else ""
        val absValue = abs(amount)
        val formatted = if (absValue % 1.0 < 0.005 || absValue % 1.0 > 0.995) {
            String.format(Locale.US, "%,.0f", absValue)
        } else {
            String.format(Locale.US, "%,.2f", absValue)
        }
        return "$sign$symbol$formatted"
    }

    fun number(value: Double): String {
        val absValue = abs(value)
        val sign = if (value < -0.004) "-" else ""
        return if (absValue % 1.0 < 0.005 || absValue % 1.0 > 0.995) {
            String.format(Locale.US, "%s%.0f", sign, absValue)
        } else if ((absValue * 10.0) % 1.0 < 0.05) {
            String.format(Locale.US, "%s%.1f", sign, absValue)
        } else {
            String.format(Locale.US, "%s%.2f", sign, absValue)
        }
    }

    fun hours(hours: Double): String {
        return "${number(hours)}h"
    }

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
            else -> "${parts[0].first()}${parts.last().first()}".uppercase(Locale.US)
        }
    }

    val CURRENCY_OPTIONS = listOf("₹", "$", "£", "€", "AED ", "Rs ", "BDT ", "PKR ")
}
