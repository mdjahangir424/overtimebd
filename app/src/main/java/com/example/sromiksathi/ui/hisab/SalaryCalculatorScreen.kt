package com.example.sromiksathi.ui.hisab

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.example.sromiksathi.data.model.PaymentStatus
import com.example.sromiksathi.data.model.SalaryRecord
import com.example.sromiksathi.data.model.WorkerProfile
import com.example.sromiksathi.ui.components.MonthSelectorBar
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.ShopCreditBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalaryCalculatorScreen(
    monthKey: String,
    profile: WorkerProfile?,
    monthOtMinutes: Int,
    monthOtEarnings: Double,
    salaryRecords: List<SalaryRecord>,
    strings: AppStrings,
    language: AppLanguage,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveSalaryRecord: (SalaryRecord) -> Unit
) {
    val effectiveProfile = profile ?: WorkerProfile()
    val existingMonthRecord = salaryRecords.firstOrNull { it.monthKey == monthKey }

    val activeHouseRent = existingMonthRecord?.houseRentAllowance ?: effectiveProfile.houseRentAllowance
    val activeMedical = existingMonthRecord?.medicalAllowance ?: effectiveProfile.medicalAllowance
    val activeConveyance = existingMonthRecord?.conveyanceAllowance ?: effectiveProfile.conveyanceAllowance
    val activeFood = existingMonthRecord?.foodAllowance ?: effectiveProfile.foodAllowance
    val activeDearness = existingMonthRecord?.dearnessAllowance ?: effectiveProfile.dearnessAllowance
    val activeOther = existingMonthRecord?.otherAllowance ?: effectiveProfile.otherAllowance
    val activeGrade = existingMonthRecord?.grade?.ifBlank { effectiveProfile.salaryGrade } ?: effectiveProfile.salaryGrade
    val activeStructureYear = existingMonthRecord?.structureYear?.ifBlank {
        FinancialCalculators.inferWageStructureYear(monthKey)
    } ?: FinancialCalculators.inferWageStructureYear(monthKey)

    var basicStr by remember(monthKey, existingMonthRecord, effectiveProfile) {
        mutableStateOf(Formatters.formatEditableDecimal(existingMonthRecord?.basicSalary ?: effectiveProfile.basicSalary))
    }
    var bonusStr by remember(monthKey, existingMonthRecord) {
        mutableStateOf(Formatters.formatEditableDecimal(existingMonthRecord?.bonus ?: 0.0))
    }
    var deductionsStr by remember(monthKey, existingMonthRecord) {
        mutableStateOf(Formatters.formatEditableDecimal(existingMonthRecord?.deductions ?: 0.0))
    }
    var actualSlipStr by remember(monthKey, existingMonthRecord) {
        mutableStateOf(
            if ((existingMonthRecord?.actualSlipSalary ?: 0.0) > 0.0)
                Formatters.formatEditableDecimal(existingMonthRecord!!.actualSlipSalary)
            else ""
        )
    }
    var paidAmountStr by remember(monthKey, existingMonthRecord) {
        mutableStateOf(
            if ((existingMonthRecord?.paidAmount ?: 0.0) > 0.0)
                Formatters.formatEditableDecimal(existingMonthRecord!!.paidAmount)
            else "0"
        )
    }
    var paymentStatus by remember(monthKey, existingMonthRecord) {
        mutableStateOf(
            PaymentStatus.safeValueOf(existingMonthRecord?.paymentStatus)
        )
    }

    val basic = basicStr.toDoubleOrNull() ?: (existingMonthRecord?.basicSalary ?: effectiveProfile.basicSalary)
    val bonus = bonusStr.toDoubleOrNull() ?: 0.0
    val deductions = deductionsStr.toDoubleOrNull() ?: 0.0
    val actualSlip = actualSlipStr.toDoubleOrNull() ?: 0.0
    val paidAmount = paidAmountStr.toDoubleOrNull() ?: 0.0

    val estimatedNet = FinancialCalculators.calculateEstimatedMonthlySalary(
        basicSalary = basic,
        houseRentAllowance = activeHouseRent,
        medicalAllowance = activeMedical,
        conveyanceAllowance = activeConveyance,
        foodAllowance = activeFood,
        dearnessAllowance = activeDearness,
        otherAllowance = activeOther,
        otEarnings = monthOtEarnings,
        bonus = bonus,
        deductions = deductions
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.salaryCalcTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("salary_back_btn")) {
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

                // Breakdown Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (language == AppLanguage.BN) "স্বয়ংক্রিয় বেতন হিসাব" else "Automatic Salary Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            BreakdownRow(if (language == AppLanguage.BN) "মূল বেতন (Basic)" else "Basic Salary", basic, language)
                            BreakdownRow(if (language == AppLanguage.BN) "বাড়ি ভাড়া ভাতা" else "House Rent", activeHouseRent, language)
                            BreakdownRow(if (language == AppLanguage.BN) "চিকিৎসা + যাতায়াত + খাদ্য" else "Medical + Conveyance + Food", activeMedical + activeConveyance + activeFood, language)
                            BreakdownRow(if (language == AppLanguage.BN) "অন্যান্য / মহার্ঘ ভাতা" else "Other / Dearness", activeDearness + activeOther, language)
                            BreakdownRow(
                                if (language == AppLanguage.BN) "ওভারটাইম (${Formatters.formatHoursMinutes(monthOtMinutes, language)})" else "Overtime (${Formatters.formatHoursMinutes(monthOtMinutes, language)})",
                                monthOtEarnings,
                                language
                            )
                            BreakdownRow(if (language == AppLanguage.BN) "বোনাস (+)" else "Bonus (+)", bonus, language)
                            BreakdownRow(if (language == AppLanguage.BN) "কর্তন (-)" else "Deductions (-)", -deductions, language)
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (language == AppLanguage.BN) "আনুমানিক নিট বেতন" else "Estimated Net Salary",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = Formatters.formatTaka(estimatedNet, language),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = IncomeEmerald
                                )
                            }
                            if (actualSlip > 0.0) {
                                val diff = FinancialCalculators.round2(actualSlip - estimatedNet)
                                Text(
                                    text = if (language == AppLanguage.BN) "স্যালারি স্লিপের সাথে পার্থক্য: ${Formatters.formatTaka(diff, language)}"
                                    else "Difference vs Salary Slip: ${Formatters.formatTaka(diff, language)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ShopCreditBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Editable Fields & Payment Status
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = basicStr,
                                onValueChange = { basicStr = it },
                                label = { Text(if (language == AppLanguage.BN) "মূল বেতন (৳)" else "Basic Salary (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = bonusStr,
                                    onValueChange = { bonusStr = it },
                                    label = { Text(if (language == AppLanguage.BN) "বোনাস (৳)" else "Bonus (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = deductionsStr,
                                    onValueChange = { deductionsStr = it },
                                    label = { Text(if (language == AppLanguage.BN) "কর্তন (৳)" else "Deductions (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = actualSlipStr,
                                    onValueChange = { actualSlipStr = it },
                                    label = { Text(if (language == AppLanguage.BN) "স্লিপ অনুযায়ী বেতন" else "Actual Slip Amount") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = paidAmountStr,
                                    onValueChange = { paidAmountStr = it },
                                    label = { Text(if (language == AppLanguage.BN) "প্রাপ্ত টাকা" else "Paid Amount") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text(
                                text = if (language == AppLanguage.BN) "বেতন পরিশোধের অবস্থা" else "Payment Status",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PaymentStatus.entries.forEach { st ->
                                    FilterChip(
                                        selected = paymentStatus == st,
                                        onClick = { paymentStatus = st },
                                        label = {
                                            Text(
                                                text = if (language == AppLanguage.BN) st.labelBn else st.labelEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onSaveSalaryRecord(
                                        SalaryRecord(
                                            id = monthKey,
                                            monthKey = monthKey,
                                            effectiveDate = "01-${monthKey.split("-").reversed().joinToString("-")}",
                                            structureYear = activeStructureYear,
                                            grade = activeGrade,
                                            basicSalary = basic,
                                            houseRentAllowance = activeHouseRent,
                                            medicalAllowance = activeMedical,
                                            conveyanceAllowance = activeConveyance,
                                            foodAllowance = activeFood,
                                            dearnessAllowance = activeDearness,
                                            otherAllowance = activeOther,
                                            otHours = FinancialCalculators.round2(monthOtMinutes / 60.0),
                                            otEarnings = monthOtEarnings,
                                            bonus = bonus,
                                            deductions = deductions,
                                            estimatedNetSalary = estimatedNet,
                                            actualSlipSalary = actualSlip,
                                            paidAmount = paidAmount,
                                            paymentStatus = paymentStatus.name
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_salary_record_btn")
                            ) {
                                Text(strings.save)
                            }
                        }
                    }
                }

                // Historical Salary Records
                if (salaryRecords.isNotEmpty()) {
                    item {
                        Text(
                            text = if (language == AppLanguage.BN) "পূর্ববর্তী সংরক্ষিত বেতন ইতিহাস" else "Saved Salary History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(salaryRecords, key = { it.id }) { rec ->
                        val st = PaymentStatus.safeValueOf(rec.paymentStatus)
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = Formatters.formatMonthLabel(rec.monthKey, language),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${rec.grade} • ${if (language == AppLanguage.BN) st.labelBn else st.labelEn}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Formatters.formatTaka(rec.estimatedNetSalary, language),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = IncomeEmerald
                                    )
                                    if (rec.paidAmount > 0.0) {
                                        Text(
                                            text = "${if (language == AppLanguage.BN) "প্রাপ্ত" else "Paid"}: ${Formatters.formatTaka(rec.paidAmount, language)}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, amount: Double, language: AppLanguage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = Formatters.formatTaka(amount, language), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
