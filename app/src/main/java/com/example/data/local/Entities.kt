package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AttendanceStatus
import com.example.data.model.PaidLeavePolicy
import com.example.data.model.PaymentType
import com.example.data.model.SalaryType

@Entity(tableName = "workers")
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val role: String = "",
    val salaryType: String = SalaryType.DAILY.name,
    val wageAmount: Double = 0.0,
    val otHourlyRate: Double = 0.0,
    val previousPendingBalance: Double = 0.0,
    val paidLeavePolicy: String = PaidLeavePolicy.PAID.name,
    val createdAt: Long = System.currentTimeMillis()
) {
    val parsedSalaryType: SalaryType
        get() = runCatching { SalaryType.valueOf(salaryType) }.getOrDefault(SalaryType.DAILY)

    val parsedPaidLeavePolicy: PaidLeavePolicy
        get() = runCatching { PaidLeavePolicy.valueOf(paidLeavePolicy) }.getOrDefault(PaidLeavePolicy.PAID)
}

@Entity(
    tableName = "attendance",
    primaryKeys = ["workerId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["workerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["date"]),
        Index(value = ["workerId"])
    ]
)
data class AttendanceEntity(
    val workerId: Long,
    val date: String, // YYYY-MM-DD
    val status: String,
    val overtimeHours: Double = 0.0,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val parsedStatus: AttendanceStatus
        get() = runCatching { AttendanceStatus.valueOf(status) }.getOrDefault(AttendanceStatus.PRESENT)
}

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["workerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["workerId"]),
        Index(value = ["monthKey"]),
        Index(value = ["date"])
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workerId: Long,
    val type: String = PaymentType.SALARY.name,
    val amount: Double,
    val date: String,     // YYYY-MM-DD
    val monthKey: String, // YYYY-MM
    val isPaid: Boolean = true,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val parsedType: PaymentType
        get() = runCatching { PaymentType.valueOf(type) }.getOrDefault(PaymentType.SALARY)
}
