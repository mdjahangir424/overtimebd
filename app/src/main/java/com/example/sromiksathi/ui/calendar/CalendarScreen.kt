package com.example.sromiksathi.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.AppStrings
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.data.model.AttendanceRecord
import com.example.sromiksathi.data.model.AttendanceStatus
import com.example.sromiksathi.data.model.OvertimeRecord
import com.example.sromiksathi.ui.components.MonthSelectorBar
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.FestivalPurple
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.OvertimeGold
import com.example.ui.theme.ShopCreditBlue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarScreen(
    monthKey: String,
    attendanceRecords: List<AttendanceRecord>,
    overtimeRecords: List<OvertimeRecord>,
    strings: AppStrings,
    language: AppLanguage,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveAttendance: (date: String, status: AttendanceStatus, notes: String) -> Unit,
    onOpenOvertimeForDate: (date: String) -> Unit
) {
    val monthCal = remember(monthKey) { Formatters.dhakaCalendarForMonth(monthKey) }
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = monthCal.get(Calendar.DAY_OF_WEEK) // 1 = Sun .. 7 = Sat
    val leadingBlanks = (firstDayOfWeek - Calendar.SUNDAY).coerceAtLeast(0)

    var selectedDate by remember(monthKey) {
        val today = Formatters.todayDateStr()
        mutableStateOf(
            if (Formatters.dateToMonthKey(today) == monthKey) today
            else "01-${monthKey.split("-").reversed().joinToString("-")}"
        )
    }

    val monthAttendance = attendanceRecords.filter { it.monthKey == monthKey }
    val attendanceByDate = monthAttendance.associateBy { it.date }
    val overtimeByDate = overtimeRecords.filter { it.monthKey == monthKey }.groupBy { it.date }

    val selectedAtt = attendanceByDate[selectedDate]
    val selectedOtList = overtimeByDate[selectedDate].orEmpty()

    var editStatus by remember(selectedDate, selectedAtt) {
        mutableStateOf(
            if (selectedAtt != null) AttendanceStatus.safeValueOf(selectedAtt.status)
            else AttendanceStatus.PRESENT
        )
    }
    var editNotes by remember(selectedDate, selectedAtt) {
        mutableStateOf(selectedAtt?.notes ?: "")
    }

    val sdf = remember {
        SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { timeZone = Formatters.dhakaTimeZone }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                MonthSelectorBar(
                    monthKey = monthKey,
                    language = language,
                    onPrevMonth = onPrevMonth,
                    onNextMonth = onNextMonth
                )
            }

            // Monthly Attendance Summary Chips
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (language == AppLanguage.BN) "মাসিক হাজিরা সারাংশ" else "Monthly Attendance Summary",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AttendanceStatus.entries.forEach { st ->
                                val count = monthAttendance.count { AttendanceStatus.safeValueOf(it.status) == st }
                                val color = statusColor(st)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.BN) Formatters.toBanglaDigits(count.toString()) else count.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                    Text(
                                        text = if (language == AppLanguage.BN) st.labelBn else st.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Calendar Grid Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        val dayNames = if (language == AppLanguage.BN) {
                            listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
                        } else {
                            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            dayNames.forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    color = if (d == "শুক্র" || d == "Fri") ShopCreditBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        val totalCells = leadingBlanks + daysInMonth
                        val rows = (totalCells + 6) / 7
                        for (row in 0 until rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val cellIdx = row * 7 + col
                                    val dayNum = cellIdx - leadingBlanks + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val c = (monthCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayNum) }
                                        val dateStr = sdf.format(c.time)
                                        val att = attendanceByDate[dateStr]
                                        val otMins = overtimeByDate[dateStr]?.sumOf { it.totalMinutes } ?: 0
                                        val isSelected = selectedDate == dateStr
                                        val stColor = att?.let { statusColor(AttendanceStatus.safeValueOf(it.status)) }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    stColor?.copy(alpha = 0.16f)
                                                        ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                                )
                                                .then(
                                                    if (isSelected) Modifier.border(
                                                        2.dp,
                                                        MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(10.dp)
                                                    ) else Modifier
                                                )
                                                .clickable { selectedDate = dateStr }
                                                .testTag("calendar_day_$dayNum"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = if (language == AppLanguage.BN) Formatters.toBanglaDigits(dayNum.toString()) else dayNum.toString(),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = if (isSelected || att != null) FontWeight.Bold else FontWeight.Normal,
                                                    color = stColor ?: MaterialTheme.colorScheme.onSurface
                                                )
                                                if (otMins > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(OvertimeGold)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }

            // Selected Day Editor Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (language == AppLanguage.BN) "তারিখ: ${Formatters.toBanglaDigits(selectedDate)}"
                                else "Date: $selectedDate",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val dayOtMin = selectedOtList.sumOf { it.totalMinutes }
                            if (dayOtMin > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = OvertimeGold.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTimeFilled,
                                            contentDescription = "OT",
                                            tint = OvertimeGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = Formatters.formatHoursMinutes(dayOtMin, language),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OvertimeGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Attendance Status Chips (wrapped in two clean rows)
                        val row1 = listOf(AttendanceStatus.PRESENT, AttendanceStatus.ABSENT, AttendanceStatus.LEAVE)
                        val row2 = listOf(AttendanceStatus.WEEKLY_HOLIDAY, AttendanceStatus.FESTIVAL_HOLIDAY)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row1.forEach { st ->
                                val selected = editStatus == st
                                val color = statusColor(st)
                                FilterChip(
                                    selected = selected,
                                    onClick = { editStatus = st },
                                    label = {
                                        Text(
                                            text = if (language == AppLanguage.BN) st.labelBn else st.labelEn,
                                            maxLines = 1
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = color.copy(alpha = 0.2f),
                                        selectedLabelColor = color
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row2.forEach { st ->
                                val selected = editStatus == st
                                val color = statusColor(st)
                                FilterChip(
                                    selected = selected,
                                    onClick = { editStatus = st },
                                    label = {
                                        Text(
                                            text = if (language == AppLanguage.BN) st.labelBn else st.labelEn,
                                            maxLines = 1
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = color.copy(alpha = 0.2f),
                                        selectedLabelColor = color
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = editNotes,
                            onValueChange = { editNotes = it },
                            label = { Text(strings.notesOptional) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onSaveAttendance(selectedDate, editStatus, editNotes) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_attendance_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = strings.save, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.save)
                            }
                            OutlinedButton(
                                onClick = { onOpenOvertimeForDate(selectedDate) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("calendar_add_ot_button")
                            ) {
                                Icon(Icons.Default.AccessTimeFilled, contentDescription = strings.actionAddOt, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.actionAddOt)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

private fun statusColor(status: AttendanceStatus): Color = when (status) {
    AttendanceStatus.PRESENT -> IncomeEmerald
    AttendanceStatus.ABSENT -> ExpenseCoral
    AttendanceStatus.WEEKLY_HOLIDAY -> ShopCreditBlue
    AttendanceStatus.FESTIVAL_HOLIDAY -> FestivalPurple
    AttendanceStatus.LEAVE -> OvertimeGold
}
