package com.example.sromiksathi.ui.hisab

import com.example.sromiksathi.ui.components.DatePickerField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.AppStrings
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.core.util.FinancialCalculators
import com.example.sromiksathi.data.model.OvertimeRecord
import com.example.sromiksathi.data.model.WorkerProfile
import com.example.sromiksathi.ui.components.EmptyStateCard
import com.example.sromiksathi.ui.components.MetricStatCard
import com.example.sromiksathi.ui.components.MonthSelectorBar
import com.example.sromiksathi.ui.reports.BarDatum
import com.example.sromiksathi.ui.reports.MonthlyOverviewBarChart
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.OvertimeGold
import com.example.ui.theme.ShopCreditBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OvertimeScreen(
    initialDate: String?,
    monthKey: String,
    profile: WorkerProfile?,
    overtimeRecords: List<OvertimeRecord>,
    overtimeLockedDates: Set<String>,
    strings: AppStrings,
    language: AppLanguage,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveOvertime: (existingId: String, date: String, hours: Int, minutes: Int, notes: String) -> Unit,
    onDeleteOvertime: (id: String) -> Unit
) {
    val effectiveProfile = profile ?: WorkerProfile()
    val hourlyRate = FinancialCalculators.calculateHourlyOtRate(
        effectiveProfile.basicSalary,
        effectiveProfile.dearnessAllowance
    )

    var editingId by remember { mutableStateOf("") }
    var dateInput by remember(initialDate) { mutableStateOf(initialDate ?: Formatters.todayDateStr()) }
    var hoursInput by remember { mutableStateOf("2") }
    var minutesInput by remember { mutableStateOf("0") }
    var notesInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<OvertimeRecord?>(null) }
    var showEntryDialog by remember { mutableStateOf(false) }

    val monthRecords = overtimeRecords.filter { it.monthKey == monthKey }
    val monthTotalMinutes = monthRecords.sumOf { it.totalMinutes }
    val monthTotalEarnings = monthRecords.sumOf { it.earnings }

    val parsedHours = (hoursInput.toIntOrNull() ?: 0).coerceIn(0, 24)
    val parsedMinutes = (minutesInput.toIntOrNull() ?: 0).coerceIn(0, 59)
    val previewMinutes = parsedHours * 60 + parsedMinutes
    val previewEarnings = FinancialCalculators.calculateOtEarnings(previewMinutes, hourlyRate)

    val exceedsDaily = (previewMinutes / 60.0) > effectiveProfile.dailyOtLimitHours
    val exceedsMonthly = (monthTotalMinutes / 60.0) > effectiveProfile.monthlyOtLimitHours

    // Weekly buckets for chart (Week 1..4)
    val weekTotals = IntArray(4)
    monthRecords.forEach { rec ->
        val day = rec.date.split("-").firstOrNull()?.toIntOrNull() ?: 1
        val weekIdx = ((day - 1) / 7).coerceIn(0, 3)
        weekTotals[weekIdx] += rec.totalMinutes
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.overtimeTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ot_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    MonthSelectorBar(
                        monthKey = monthKey,
                        language = language,
                        onPrevMonth = onPrevMonth,
                        onNextMonth = onNextMonth
                    )
                }

                // Labour Act OT Formula Info Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.otFormulaNote,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "${strings.otHourlyRate}: ${Formatters.formatTaka(FinancialCalculators.round2(hourlyRate), language)} " +
                                    "(Basic: ${Formatters.formatTaka(effectiveProfile.basicSalary, language)})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Monthly Totals
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatCard(
                            title = strings.totalOtHours,
                            value = Formatters.formatHoursMinutes(monthTotalMinutes, language),
                            icon = Icons.Default.AccessTimeFilled,
                            accentColor = OvertimeGold,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            title = strings.totalOtEarnings,
                            value = Formatters.formatTaka(monthTotalEarnings, language),
                            icon = Icons.Default.AccessTimeFilled,
                            accentColor = IncomeEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Limit Warning Banner (if exceeded)
                if (exceedsDaily || exceedsMonthly) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = "Warning", tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    if (exceedsDaily) {
                                        Text(strings.otDailyWarning, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    if (exceedsMonthly) {
                                        Text(strings.otMonthlyWarning, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Text(strings.otLegalDisclaimer, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                // Add overtime action; the entry form is shown only in a dialog.
                item {
                    val entryDate = initialDate?.takeIf { Formatters.isValidDdMmYyyy(it) } ?: Formatters.todayDateStr()
                    val entryDateExists = entryDate in overtimeLockedDates || overtimeRecords.any { it.date == entryDate }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                editingId = ""
                                dateInput = entryDate
                                hoursInput = "2"
                                minutesInput = "0"
                                notesInput = ""
                                validationError = ""
                                showEntryDialog = true
                            },
                            enabled = !entryDateExists,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("add_overtime_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                if (entryDateExists) {
                                    if (language == AppLanguage.BN) "এই তারিখের ওভারটাইম সংরক্ষিত" else "Overtime already saved for this date"
                                } else {
                                    if (language == AppLanguage.BN) "ওভারটাইম যোগ করুন" else "Add Overtime"
                                }
                            )
                        }
                        if (entryDateExists) {
                            Text(
                                text = if (language == AppLanguage.BN) {
                                    "এই তারিখে ওভারটাইম ইতোমধ্যে সংরক্ষণ করা হয়েছে। একই তারিখে আর যোগ করা যাবে না।"
                                } else {
                                    "An overtime entry already exists for this date. Only one entry is allowed per date."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Weekly Chart
                item {
                    MonthlyOverviewBarChart(
                        title = if (language == AppLanguage.BN) "সাপ্তাহিক ওভারটাইম (ঘণ্টা)" else "Weekly OT Breakdown (Hours)",
                        data = listOf(
                            BarDatum("সপ্তাহ ১", weekTotals[0] / 60.0, OvertimeGold),
                            BarDatum("সপ্তাহ ২", weekTotals[1] / 60.0, ShopCreditBlue),
                            BarDatum("সপ্তাহ ৩", weekTotals[2] / 60.0, IncomeEmerald),
                            BarDatum("সপ্তাহ ৪", weekTotals[3] / 60.0, OvertimeGold)
                        ),
                        language = language,
                        valueFormatter = { "${Formatters.formatNumber(it, language, 1)}h" }
                    )
                }

                // History List
                if (monthRecords.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.AccessTimeFilled,
                            message = if (language == AppLanguage.BN) "এই মাসে কোনো ওভারটাইম রেকর্ড নেই" else "No overtime entries this month"
                        )
                    }
                } else {
                    items(monthRecords, key = { it.id }) { rec ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${rec.date} • ${Formatters.formatHoursMinutes(rec.totalMinutes, language)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${Formatters.formatTaka(rec.earnings, language)} (${Formatters.formatTaka(rec.hourlyRate, language)}/ঘণ্টা)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IncomeEmerald,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (rec.notes.isNotBlank()) {
                                        Text(
                                            text = rec.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    editingId = rec.id
                                    dateInput = rec.date
                                    hoursInput = rec.hours.toString()
                                    minutesInput = rec.minutes.toString()
                                    notesInput = rec.notes
                                    validationError = ""
                                    showEntryDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { deleteCandidate = rec }) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showEntryDialog) {
        AlertDialog(
            onDismissRequest = {
                showEntryDialog = false
                validationError = ""
            },
            title = {
                Text(
                    text = if (editingId.isBlank()) {
                        if (language == AppLanguage.BN) "নতুন ওভারটাইম যোগ করুন" else "Add Daily Overtime"
                    } else {
                        if (language == AppLanguage.BN) "ওভারটাইম সম্পাদনা করুন" else "Edit Overtime"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DatePickerField(
                        value = dateInput,
                        onDateSelected = { dateInput = it; validationError = "" },
                        label = strings.dateLabel,
                        language = language,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ot_date_input"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = hoursInput,
                            onValueChange = { hoursInput = it.filter { c -> c.isDigit() }; validationError = "" },
                            label = { Text(strings.hoursLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("ot_hours_input")
                        )
                        OutlinedTextField(
                            value = minutesInput,
                            onValueChange = { minutesInput = it.filter { c -> c.isDigit() }; validationError = "" },
                            label = { Text(strings.minutesLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("ot_minutes_input")
                        )
                    }
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text(strings.notesOptional) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (validationError.isNotBlank()) {
                        Text(
                            text = validationError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        text = if (language == AppLanguage.BN) {
                            "আনুমানিক ওটি আয়: ${Formatters.formatTaka(previewEarnings, language)}"
                        } else {
                            "Estimated OT Pay: ${Formatters.formatTaka(previewEarnings, language)}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = IncomeEmerald
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmedDate = dateInput.trim()
                        val duplicateDate = overtimeRecords.any { it.date == trimmedDate && it.id != editingId }
                        when {
                            !Formatters.isValidDdMmYyyy(trimmedDate) -> {
                                validationError = if (language == AppLanguage.BN) {
                                    "সঠিক তারিখ দিন (DD-MM-YYYY)"
                                } else {
                                    "Enter a valid date (DD-MM-YYYY)"
                                }
                            }
                            editingId.isBlank() && duplicateDate -> {
                                validationError = if (language == AppLanguage.BN) {
                                    "এই তারিখে ওভারটাইম ইতোমধ্যে সংরক্ষণ করা হয়েছে।"
                                } else {
                                    "An overtime entry already exists for this date."
                                }
                            }
                            previewMinutes !in 1..1440 -> {
                                validationError = if (language == AppLanguage.BN) {
                                    "ওভারটাইম ১ মিনিট থেকে ২৪ ঘণ্টার মধ্যে হতে হবে।"
                                } else {
                                    "Overtime must be between 1 minute and 24 hours."
                                }
                            }
                            else -> {
                                validationError = ""
                                onSaveOvertime(editingId, trimmedDate, parsedHours, parsedMinutes, notesInput.trim())
                                editingId = ""
                                notesInput = ""
                                showEntryDialog = false
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("save_ot_button")
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showEntryDialog = false
                        editingId = ""
                        notesInput = ""
                        validationError = ""
                    }
                ) { Text(strings.cancel) }
            }
        )
    }

    deleteCandidate?.let { rec ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(strings.delete) },
            text = { Text("${rec.date} — ${strings.confirmDelete}") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteOvertime(rec.id)
                    deleteCandidate = null
                }) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text(strings.cancel) }
            }
        )
    }
}
