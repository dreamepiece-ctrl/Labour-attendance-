package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AttendanceEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AppDate
import com.example.data.model.AppMonth
import com.example.data.model.AttendanceStatus
import com.example.data.model.FormatUtils
import com.example.data.model.PaidLeavePolicy
import com.example.data.model.PaymentType
import com.example.data.model.SalaryType
import com.example.ui.theme.LedgerNumberStyle
import com.example.ui.theme.LocalAttendanceColors
import kotlin.math.abs

private val AvatarLightPalette = listOf(
    Color(0xFF0F3D5E) to Color(0xFFFFFFFF),
    Color(0xFF0F766E) to Color(0xFFFFFFFF),
    Color(0xFFB45309) to Color(0xFFFFFFFF),
    Color(0xFF4338CA) to Color(0xFFFFFFFF),
    Color(0xFFBE123C) to Color(0xFFFFFFFF),
    Color(0xFF15803D) to Color(0xFFFFFFFF)
)

@Composable
fun WorkerAvatar(
    name: String,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val pair = remember(name) {
        val index = abs(name.trim().lowercase().hashCode()) % AvatarLightPalette.size
        AvatarLightPalette[index]
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(pair.first),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = FormatUtils.initials(name),
            style = MaterialTheme.typography.titleSmall.copy(
                color = pair.second,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
fun MonthStepperBar(
    month: AppMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("prev_month_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_prev_month)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = month.displayTitle(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("next_month_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_next_month)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateStepperBar(
    selectedDate: AppDate,
    todayDate: AppDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPickDate: (AppDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("prev_day_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_prev_day)
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showPicker = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("date_picker_trigger"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = selectedDate.displayWithWeekday(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (selectedDate == todayDate) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("next_day_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_next_day)
                )
            }
        }
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate.toMillis())
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onPickDate(AppDate.fromMillis(it)) }
                        showPicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.testTag("empty_state_action_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttendanceEditBottomSheet(
    worker: WorkerEntity,
    date: AppDate,
    existing: AttendanceEntity?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (AttendanceStatus, Double, String) -> Unit,
    onClear: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val attColors = LocalAttendanceColors.current
    var selectedStatus by remember(existing) {
        mutableStateOf(existing?.parsedStatus ?: AttendanceStatus.PRESENT)
    }
    var otHours by remember(existing) {
        mutableDoubleStateOf(existing?.overtimeHours ?: 0.0)
    }
    var otText by remember(existing) {
        mutableStateOf(
            if ((existing?.overtimeHours ?: 0.0) > 0.0) FormatUtils.number(existing?.overtimeHours ?: 0.0) else ""
        )
    }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WorkerAvatar(name = worker.name, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(worker.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(date.displayWithWeekday(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (existing != null) {
                    IconButton(onClick = {
                        onClear()
                        onDismiss()
                    }) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Clear attendance",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text("Attendance Status", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AttendanceStatus.entries.forEach { status ->
                    val palette = attColors.forStatus(status)
                    val isSelected = selectedStatus == status
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedStatus = status },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) palette.fg else palette.bg,
                        border = BorderStroke(if (isSelected) 0.dp else 1.dp, palette.fg.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "${status.code} • ${status.shortLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White else palette.fg
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Overtime section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = attColors.overtime.fg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Overtime Hours", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = "Rate: ${FormatUtils.currency(worker.otHourlyRate, currencySymbol)}/hr",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (otHours - 0.5).coerceAtLeast(0.0)
                            otHours = next
                            otText = if (next > 0) FormatUtils.number(next) else ""
                        }
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease overtime")
                    }
                    OutlinedTextField(
                        value = otText,
                        onValueChange = { raw ->
                            if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                otText = raw
                                otHours = raw.toDoubleOrNull() ?: 0.0
                            }
                        },
                        label = { Text("Hours") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = LedgerNumberStyle.copy(textAlign = TextAlign.Center),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val next = (otHours + 0.5).coerceAtMost(24.0)
                            otHours = next
                            otText = FormatUtils.number(next)
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase overtime")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1.0, 2.0, 3.0, 4.0).forEach { preset ->
                        FilterChip(
                            selected = abs(otHours - preset) < 0.01,
                            onClick = {
                                otHours = preset
                                otText = FormatUtils.number(preset)
                            },
                            label = { Text("${FormatUtils.number(preset)}h") }
                        )
                    }
                    FilterChip(
                        selected = otHours == 0.0,
                        onClick = {
                            otHours = 0.0
                            otText = ""
                        },
                        label = { Text("0h") }
                    )
                }

                if (otHours > 0 && worker.otHourlyRate > 0) {
                    Text(
                        text = "OT Earning: ${FormatUtils.currency(otHours * worker.otHourlyRate, currencySymbol)}",
                        style = MaterialTheme.typography.labelLarge.merge(LedgerNumberStyle),
                        color = attColors.overtime.fg
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g., Site B concrete pour") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(selectedStatus, otHours, note)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("save_attendance_button")
                ) { Text("Save Attendance") }
            }
        }
    }
}

@Composable
fun WorkerFormDialog(
    existing: WorkerEntity?,
    currencySymbol: String,
    weeklyDaysBasis: Int,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        name: String,
        phone: String,
        role: String,
        salaryType: SalaryType,
        wageAmount: Double,
        otHourlyRate: Double,
        previousPending: Double,
        paidLeavePolicy: PaidLeavePolicy
    ) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var phone by remember(existing) { mutableStateOf(existing?.phone ?: "") }
    var role by remember(existing) { mutableStateOf(existing?.role ?: "") }
    var salaryType by remember(existing) { mutableStateOf(existing?.parsedSalaryType ?: SalaryType.DAILY) }
    var wageText by remember(existing) {
        mutableStateOf(if ((existing?.wageAmount ?: 0.0) > 0) FormatUtils.number(existing!!.wageAmount) else "")
    }
    var otRateText by remember(existing) {
        mutableStateOf(if ((existing?.otHourlyRate ?: 0.0) > 0) FormatUtils.number(existing!!.otHourlyRate) else "")
    }
    var otManuallyEdited by remember(existing) { mutableStateOf(existing != null) }
    var prevPendingText by remember(existing) {
        mutableStateOf(
            if (existing != null && abs(existing.previousPendingBalance) > 0.005)
                FormatUtils.number(existing.previousPendingBalance) else ""
        )
    }
    var paidLeavePolicy by remember(existing) {
        mutableStateOf(existing?.parsedPaidLeavePolicy ?: PaidLeavePolicy.PAID)
    }
    var nameError by remember { mutableStateOf(false) }
    var wageError by remember { mutableStateOf(false) }

    fun autoSuggestOtRate(wageStr: String, type: SalaryType) {
        if (otManuallyEdited) return
        val w = wageStr.toDoubleOrNull() ?: return
        val dailyEq = when (type) {
            SalaryType.DAILY -> w
            SalaryType.WEEKLY -> w / weeklyDaysBasis.coerceAtLeast(1)
            SalaryType.MONTHLY -> w / 30.0
        }
        otRateText = FormatUtils.number((dailyEq / 8.0))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Add Labourer" else "Edit Labourer")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    isError = nameError,
                    supportingText = if (nameError) {{ Text("Name is required") }} else null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("worker_phone_input")
                    )
                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text("Trade") },
                        placeholder = { Text("Mason") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.weight(0.9f)
                    )
                }

                Text("Salary Type", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SalaryType.entries.forEach { type ->
                        FilterChip(
                            selected = salaryType == type,
                            onClick = {
                                salaryType = type
                                autoSuggestOtRate(wageText, type)
                            },
                            label = { Text(type.shortLabel, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val wageLabel = when (salaryType) {
                    SalaryType.DAILY -> "Daily Wage ($currencySymbol) *"
                    SalaryType.WEEKLY -> "Weekly Wage ($currencySymbol) *"
                    SalaryType.MONTHLY -> "Monthly Salary ($currencySymbol) *"
                }
                OutlinedTextField(
                    value = wageText,
                    onValueChange = { raw ->
                        if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            wageText = raw
                            wageError = false
                            autoSuggestOtRate(raw, salaryType)
                        }
                    },
                    label = { Text(wageLabel) },
                    singleLine = true,
                    isError = wageError,
                    supportingText = if (wageError) {{ Text("Enter a valid wage amount") }} else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_wage_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = otRateText,
                        onValueChange = { raw ->
                            if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                otRateText = raw
                                otManuallyEdited = true
                            }
                        },
                        label = { Text("OT / Hour ($currencySymbol)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = prevPendingText,
                        onValueChange = { raw ->
                            if (raw.isEmpty() || raw.matches(Regex("^-?\\d*\\.?\\d{0,2}$"))) {
                                prevPendingText = raw
                            }
                        },
                        label = { Text("Opening Bal ($currencySymbol)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Paid Leave Policy", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaidLeavePolicy.entries.forEach { policy ->
                        FilterChip(
                            selected = paidLeavePolicy == policy,
                            onClick = { paidLeavePolicy = policy },
                            label = { Text(policy.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val wage = wageText.toDoubleOrNull() ?: 0.0
                    nameError = trimmedName.isEmpty()
                    wageError = wage <= 0.0
                    if (!nameError && !wageError) {
                        onSave(
                            existing?.id ?: 0L,
                            trimmedName,
                            phone,
                            role,
                            salaryType,
                            wage,
                            otRateText.toDoubleOrNull() ?: 0.0,
                            prevPendingText.toDoubleOrNull() ?: 0.0,
                            paidLeavePolicy
                        )
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_worker_button")
            ) {
                Text(if (existing == null) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentFormDialog(
    worker: WorkerEntity,
    defaultType: PaymentType,
    defaultAmount: Double,
    defaultMonth: AppMonth,
    existing: PaymentEntity? = null,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        type: PaymentType,
        amount: Double,
        date: AppDate,
        month: AppMonth,
        isPaid: Boolean,
        note: String
    ) -> Unit
) {
    var type by remember(existing, defaultType) { mutableStateOf(existing?.parsedType ?: defaultType) }
    var amountText by remember(existing, defaultAmount) {
        val seed = existing?.amount ?: defaultAmount.coerceAtLeast(0.0)
        mutableStateOf(if (seed > 0.01) FormatUtils.number(seed) else "")
    }
    var paymentDate by remember(existing) {
        mutableStateOf(existing?.date?.let { AppDate.parse(it) } ?: AppDate.today())
    }
    var isPaid by remember(existing) { mutableStateOf(existing?.isPaid ?: true) }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }

    val targetMonth = remember(existing, defaultMonth) {
        existing?.monthKey?.let { AppMonth.parse(it) } ?: defaultMonth
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    existing != null -> "Edit ${type.label}"
                    type == PaymentType.ADVANCE -> "Give Advance"
                    else -> "Record Salary Payment"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${worker.name} • For ${targetMonth.displayTitle()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == PaymentType.SALARY,
                        onClick = { type = PaymentType.SALARY },
                        label = { Text("Salary") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = type == PaymentType.ADVANCE,
                        onClick = { type = PaymentType.ADVANCE },
                        label = { Text("Advance") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amountText = raw
                            amountError = false
                        }
                    },
                    label = { Text("Amount ($currencySymbol) *") },
                    singleLine = true,
                    isError = amountError,
                    supportingText = if (amountError) {{ Text("Enter an amount greater than 0") }} else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = LedgerNumberStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Date: ${paymentDate.displayShort()}")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isPaid) "Status: Paid" else "Status: Unpaid", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = if (isPaid) "Counted in balance calculations" else "Saved as pending / unpaid",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = isPaid, onCheckedChange = { isPaid = it })
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Cash / UPI / Bank transfer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt <= 0.0) {
                        amountError = true
                    } else {
                        onSave(existing?.id ?: 0L, type, amt, paymentDate, targetMonth, isPaid, note)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_payment_button")
            ) {
                Text(if (existing == null) "Save" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = paymentDate.toMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { paymentDate = AppDate.fromMillis(it) }
                    showDatePicker = false
                }) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                )
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
