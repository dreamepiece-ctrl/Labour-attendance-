package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.AttendanceStatus

// Brand Colors — Digital Field Ledger
val NavyPrimaryLight = Color(0xFF0F3D5E)
val NavyOnPrimaryLight = Color(0xFFFFFFFF)
val NavyContainerLight = Color(0xFFD6E6F2)
val NavyOnContainerLight = Color(0xFF072338)

val AmberSecondaryLight = Color(0xFFD97706)
val AmberOnSecondaryLight = Color(0xFFFFFFFF)
val AmberContainerLight = Color(0xFFFEF3C7)
val AmberOnContainerLight = Color(0xFF78350F)

val TealTertiaryLight = Color(0xFF0F766E)
val TealOnTertiaryLight = Color(0xFFFFFFFF)
val TealContainerLight = Color(0xFFCCFBF1)
val TealOnContainerLight = Color(0xFF134E4A)

val BackgroundLight = Color(0xFFF6F8FB)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFEDF1F7)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF1F5F9)
val SurfaceContainerLight = Color(0xFFE9EEF5)
val SurfaceContainerHighLight = Color(0xFFE2E8F0)
val OnSurfaceLight = Color(0xFF0F172A)
val OnSurfaceVariantLight = Color(0xFF475569)
val OutlineLight = Color(0xFF94A3B8)
val OutlineVariantLight = Color(0xFFE2E8F0)
val ErrorLight = Color(0xFFB91C1C)
val ErrorContainerLight = Color(0xFFFEE2E2)
val OnErrorContainerLight = Color(0xFF7F1D1D)

// Dark Mode Colors — Graphite Ledger
val NavyPrimaryDark = Color(0xFF7BB8E2)
val NavyOnPrimaryDark = Color(0xFF06253A)
val NavyContainerDark = Color(0xFF163A55)
val NavyOnContainerDark = Color(0xFFD4E9F7)

val AmberSecondaryDark = Color(0xFFFBBF24)
val AmberOnSecondaryDark = Color(0xFF451A03)
val AmberContainerDark = Color(0xFF4D2B07)
val AmberOnContainerDark = Color(0xFFFDE68A)

val TealTertiaryDark = Color(0xFF5EEAD4)
val TealOnTertiaryDark = Color(0xFF042F2E)
val TealContainerDark = Color(0xFF134E4A)
val TealOnContainerDark = Color(0xFFCCFBF1)

val BackgroundDark = Color(0xFF0F141A)
val SurfaceDark = Color(0xFF171F28)
val SurfaceVariantDark = Color(0xFF202A36)
val SurfaceContainerLowestDark = Color(0xFF0B0F14)
val SurfaceContainerLowDark = Color(0xFF141B23)
val SurfaceContainerDark = Color(0xFF1A232D)
val SurfaceContainerHighDark = Color(0xFF222D3A)
val OnSurfaceDark = Color(0xFFE6EDF5)
val OnSurfaceVariantDark = Color(0xFF94A3B8)
val OutlineDark = Color(0xFF475569)
val OutlineVariantDark = Color(0xFF2A3544)
val ErrorDark = Color(0xFFF87171)
val ErrorContainerDark = Color(0xFF4C1414)
val OnErrorContainerDark = Color(0xFFFECACA)

@Immutable
data class StatusPalette(
    val fg: Color,
    val bg: Color
)

@Immutable
data class AttendanceColors(
    val present: StatusPalette,
    val halfDay: StatusPalette,
    val absent: StatusPalette,
    val paidLeave: StatusPalette,
    val unpaidLeave: StatusPalette,
    val weeklyOff: StatusPalette,
    val holiday: StatusPalette,
    val overtime: StatusPalette,
    val sundayTint: Color
) {
    fun forStatus(status: AttendanceStatus): StatusPalette = when (status) {
        AttendanceStatus.PRESENT -> present
        AttendanceStatus.HALF_DAY -> halfDay
        AttendanceStatus.ABSENT -> absent
        AttendanceStatus.PAID_LEAVE -> paidLeave
        AttendanceStatus.UNPAID_LEAVE -> unpaidLeave
        AttendanceStatus.WEEKLY_OFF -> weeklyOff
        AttendanceStatus.HOLIDAY -> holiday
    }
}

val LightAttendanceColors = AttendanceColors(
    present = StatusPalette(fg = Color(0xFF15803D), bg = Color(0xFFDCFCE7)),
    halfDay = StatusPalette(fg = Color(0xFFB45309), bg = Color(0xFFFEF3C7)),
    absent = StatusPalette(fg = Color(0xFFB91C1C), bg = Color(0xFFFEE2E2)),
    paidLeave = StatusPalette(fg = Color(0xFF0F766E), bg = Color(0xFFCCFBF1)),
    unpaidLeave = StatusPalette(fg = Color(0xFF7E22CE), bg = Color(0xFFF3E8FF)),
    weeklyOff = StatusPalette(fg = Color(0xFF475569), bg = Color(0xFFE2E8F0)),
    holiday = StatusPalette(fg = Color(0xFF1D4ED8), bg = Color(0xFFDBEAFE)),
    overtime = StatusPalette(fg = Color(0xFFC2410C), bg = Color(0xFFFFEDD5)),
    sundayTint = Color(0xFFF1F5F9)
)

val DarkAttendanceColors = AttendanceColors(
    present = StatusPalette(fg = Color(0xFF4ADE80), bg = Color(0xFF133322)),
    halfDay = StatusPalette(fg = Color(0xFFFBBF24), bg = Color(0xFF3E2B0C)),
    absent = StatusPalette(fg = Color(0xFFF87171), bg = Color(0xFF42161A)),
    paidLeave = StatusPalette(fg = Color(0xFF2DD4BF), bg = Color(0xFF0D3331)),
    unpaidLeave = StatusPalette(fg = Color(0xFFC084FC), bg = Color(0xFF311B47)),
    weeklyOff = StatusPalette(fg = Color(0xFFCBD5E1), bg = Color(0xFF273240)),
    holiday = StatusPalette(fg = Color(0xFF60A5FA), bg = Color(0xFF15294A)),
    overtime = StatusPalette(fg = Color(0xFFFB923C), bg = Color(0xFF43210B)),
    sundayTint = Color(0xFF1B2430)
)

val LocalAttendanceColors = staticCompositionLocalOf { LightAttendanceColors }
