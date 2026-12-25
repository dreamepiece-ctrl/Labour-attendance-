package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.WorkerEntity
import com.example.data.model.AppSettings
import com.example.data.model.AttendanceStatus
import com.example.data.model.MonthlyDaysBasis
import com.example.data.model.PaidLeavePolicy
import com.example.data.model.PaymentType
import com.example.data.model.SalaryType
import com.example.data.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupStats(
    val workerCount: Int,
    val attendanceCount: Int,
    val paymentCount: Int
)

class RegisterRepository(
    private val database: AppDatabase,
    private val settingsDataStore: SettingsDataStore
) {
    private val workerDao = database.workerDao()
    private val attendanceDao = database.attendanceDao()
    private val paymentDao = database.paymentDao()

    val workersFlow: Flow<List<WorkerEntity>> = workerDao.observeAll()
    val attendanceFlow: Flow<List<AttendanceEntity>> = attendanceDao.observeAll()
    val paymentsFlow: Flow<List<PaymentEntity>> = paymentDao.observeAll()
    val settingsFlow: Flow<AppSettings> = settingsDataStore.settingsFlow

    // Workers
    suspend fun saveWorker(worker: WorkerEntity): Long = withContext(Dispatchers.IO) {
        if (worker.id == 0L) workerDao.insert(worker)
        else {
            workerDao.update(worker)
            worker.id
        }
    }

    suspend fun deleteWorker(workerId: Long) = withContext(Dispatchers.IO) {
        workerDao.deleteById(workerId)
    }

    // Attendance
    suspend fun markAttendance(
        workerId: Long,
        dateIso: String,
        status: AttendanceStatus,
        overtimeHours: Double,
        note: String = ""
    ) = withContext(Dispatchers.IO) {
        attendanceDao.upsert(
            AttendanceEntity(
                workerId = workerId,
                date = dateIso,
                status = status.name,
                overtimeHours = overtimeHours.coerceAtLeast(0.0),
                note = note.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateOvertime(
        workerId: Long,
        dateIso: String,
        overtimeHours: Double
    ) = withContext(Dispatchers.IO) {
        val existing = attendanceDao.getForWorkerDate(workerId, dateIso)
        val status = existing?.status ?: AttendanceStatus.PRESENT.name
        val note = existing?.note ?: ""
        attendanceDao.upsert(
            AttendanceEntity(
                workerId = workerId,
                date = dateIso,
                status = status,
                overtimeHours = overtimeHours.coerceAtLeast(0.0),
                note = note,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearAttendance(workerId: Long, dateIso: String) = withContext(Dispatchers.IO) {
        attendanceDao.delete(workerId, dateIso)
    }

    suspend fun markAllPresent(workerIds: List<Long>, dateIso: String, existingByWorker: Map<Long, AttendanceEntity>) =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val records = workerIds.map { id ->
                val existing = existingByWorker[id]
                AttendanceEntity(
                    workerId = id,
                    date = dateIso,
                    status = AttendanceStatus.PRESENT.name,
                    overtimeHours = existing?.overtimeHours ?: 0.0,
                    note = existing?.note ?: "",
                    updatedAt = now
                )
            }
            attendanceDao.upsertAll(records)
        }

    // Payments
    suspend fun savePayment(payment: PaymentEntity): Long = withContext(Dispatchers.IO) {
        if (payment.id == 0L) paymentDao.insert(payment)
        else {
            paymentDao.update(payment)
            payment.id
        }
    }

    suspend fun setPaymentPaidStatus(paymentId: Long, isPaid: Boolean) = withContext(Dispatchers.IO) {
        paymentDao.updatePaidStatus(paymentId, isPaid)
    }

    suspend fun deletePayment(paymentId: Long) = withContext(Dispatchers.IO) {
        paymentDao.deleteById(paymentId)
    }

    // Settings
    suspend fun setThemeMode(mode: ThemeMode) = settingsDataStore.setThemeMode(mode)
    suspend fun setCurrencySymbol(symbol: String) = settingsDataStore.setCurrencySymbol(symbol)
    suspend fun setWeeklyDaysBasis(days: Int) = settingsDataStore.setWeeklyDaysBasis(days)
    suspend fun setMonthlyDaysBasis(basis: MonthlyDaysBasis) = settingsDataStore.setMonthlyDaysBasis(basis)
    suspend fun setWeeklyOffPaid(paid: Boolean) = settingsDataStore.setWeeklyOffPaid(paid)
    suspend fun setHolidayPaid(paid: Boolean) = settingsDataStore.setHolidayPaid(paid)

    // Backup & Restore JSON
    suspend fun createBackupJson(): String = withContext(Dispatchers.IO) {
        val workers = workerDao.getAll()
        val attendance = attendanceDao.getAll()
        val payments = paymentDao.getAll()
        val settings = settingsDataStore.getCurrent()

        val root = JSONObject().apply {
            put("app", "LabourRegister")
            put("schemaVersion", 1)
            put("exportedAt", System.currentTimeMillis())

            put("settings", JSONObject().apply {
                put("themeMode", settings.themeMode.name)
                put("currencySymbol", settings.currencySymbol)
                put("weeklyDaysBasis", settings.weeklyDaysBasis)
                put("monthlyDaysBasis", settings.monthlyDaysBasis.name)
                put("weeklyOffPaid", settings.weeklyOffPaid)
                put("holidayPaid", settings.holidayPaid)
            })

            put("workers", JSONArray().apply {
                workers.forEach { w ->
                    put(JSONObject().apply {
                        put("id", w.id)
                        put("name", w.name)
                        put("phone", w.phone)
                        put("role", w.role)
                        put("salaryType", w.salaryType)
                        put("wageAmount", w.wageAmount)
                        put("otHourlyRate", w.otHourlyRate)
                        put("previousPendingBalance", w.previousPendingBalance)
                        put("paidLeavePolicy", w.paidLeavePolicy)
                        put("createdAt", w.createdAt)
                    })
                }
            })

            put("attendance", JSONArray().apply {
                attendance.forEach { a ->
                    put(JSONObject().apply {
                        put("workerId", a.workerId)
                        put("date", a.date)
                        put("status", a.status)
                        put("overtimeHours", a.overtimeHours)
                        put("note", a.note)
                        put("updatedAt", a.updatedAt)
                    })
                }
            })

            put("payments", JSONArray().apply {
                payments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("workerId", p.workerId)
                        put("type", p.type)
                        put("amount", p.amount)
                        put("date", p.date)
                        put("monthKey", p.monthKey)
                        put("isPaid", p.isPaid)
                        put("note", p.note)
                        put("createdAt", p.createdAt)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun restoreFromBackupJson(json: String): Result<BackupStats> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(json)
            require(root.has("workers") && root.has("attendance") && root.has("payments")) {
                "Invalid backup file format."
            }

            val workersJson = root.getJSONArray("workers")
            val workers = mutableListOf<WorkerEntity>()
            val validWorkerIds = mutableSetOf<Long>()
            for (i in 0 until workersJson.length()) {
                val obj = workersJson.getJSONObject(i)
                val id = obj.getLong("id")
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val salaryType = obj.optString("salaryType", SalaryType.DAILY.name).let {
                    if (SalaryType.entries.any { e -> e.name == it }) it else SalaryType.DAILY.name
                }
                val policy = obj.optString("paidLeavePolicy", PaidLeavePolicy.PAID.name).let {
                    if (PaidLeavePolicy.entries.any { e -> e.name == it }) it else PaidLeavePolicy.PAID.name
                }
                validWorkerIds.add(id)
                workers.add(
                    WorkerEntity(
                        id = id,
                        name = name,
                        phone = obj.optString("phone"),
                        role = obj.optString("role"),
                        salaryType = salaryType,
                        wageAmount = obj.optDouble("wageAmount", 0.0).coerceAtLeast(0.0),
                        otHourlyRate = obj.optDouble("otHourlyRate", 0.0).coerceAtLeast(0.0),
                        previousPendingBalance = obj.optDouble("previousPendingBalance", 0.0),
                        paidLeavePolicy = policy,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val attendanceJson = root.getJSONArray("attendance")
            val attendance = mutableListOf<AttendanceEntity>()
            for (i in 0 until attendanceJson.length()) {
                val obj = attendanceJson.getJSONObject(i)
                val workerId = obj.getLong("workerId")
                if (workerId !in validWorkerIds) continue
                val status = obj.optString("status", AttendanceStatus.PRESENT.name).let {
                    if (AttendanceStatus.entries.any { e -> e.name == it }) it else AttendanceStatus.PRESENT.name
                }
                val date = obj.optString("date").trim()
                if (date.length != 10) continue
                attendance.add(
                    AttendanceEntity(
                        workerId = workerId,
                        date = date,
                        status = status,
                        overtimeHours = obj.optDouble("overtimeHours", 0.0).coerceAtLeast(0.0),
                        note = obj.optString("note"),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            val paymentsJson = root.getJSONArray("payments")
            val payments = mutableListOf<PaymentEntity>()
            for (i in 0 until paymentsJson.length()) {
                val obj = paymentsJson.getJSONObject(i)
                val workerId = obj.getLong("workerId")
                if (workerId !in validWorkerIds) continue
                val type = obj.optString("type", PaymentType.SALARY.name).let {
                    if (PaymentType.entries.any { e -> e.name == it }) it else PaymentType.SALARY.name
                }
                payments.add(
                    PaymentEntity(
                        id = obj.optLong("id", 0L),
                        workerId = workerId,
                        type = type,
                        amount = obj.optDouble("amount", 0.0).coerceAtLeast(0.0),
                        date = obj.optString("date"),
                        monthKey = obj.optString("monthKey"),
                        isPaid = obj.optBoolean("isPaid", true),
                        note = obj.optString("note"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            database.withTransaction {
                paymentDao.deleteAll()
                attendanceDao.deleteAll()
                workerDao.deleteAll()
                workerDao.insertAll(workers)
                attendanceDao.upsertAll(attendance)
                paymentDao.insertAll(payments)
            }

            root.optJSONObject("settings")?.let { s ->
                settingsDataStore.update(
                    AppSettings(
                        themeMode = s.optString("themeMode").let { m ->
                            runCatching { ThemeMode.valueOf(m) }.getOrDefault(ThemeMode.SYSTEM)
                        },
                        currencySymbol = s.optString("currencySymbol", "₹").ifEmpty { "₹" },
                        weeklyDaysBasis = s.optInt("weeklyDaysBasis", 6).let { if (it == 7) 7 else 6 },
                        monthlyDaysBasis = s.optString("monthlyDaysBasis").let { b ->
                            runCatching { MonthlyDaysBasis.valueOf(b) }.getOrDefault(MonthlyDaysBasis.MONTH_DAYS)
                        },
                        weeklyOffPaid = s.optBoolean("weeklyOffPaid", true),
                        holidayPaid = s.optBoolean("holidayPaid", true)
                    )
                )
            }

            BackupStats(
                workerCount = workers.size,
                attendanceCount = attendance.size,
                paymentCount = payments.size
            )
        }
    }
}
