package com.example.sromiksathi.ui.profile

import com.example.sromiksathi.core.util.WageBoardDefaults
import com.example.sromiksathi.ui.components.DatePickerField
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.sromiksathi.core.datastore.SettingsRepository
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.AppStrings
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.core.util.FinancialCalculators
import com.example.sromiksathi.core.util.WageStructureSpec
import com.example.sromiksathi.data.model.WorkerProfile

@Composable
fun SalaryInfoDialog(
    profile: WorkerProfile,
    language: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onEditProfile: () -> Unit,
    onViewWageStructures: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    val hourlyOt = FinancialCalculators.calculateHourlyOtRate(
        basicSalary = profile.basicSalary,
        dearnessOrInterimAllowance = profile.dearnessAllowance
    )
    val grossBase = FinancialCalculators.calculateEstimatedMonthlySalary(
        basicSalary = profile.basicSalary,
        houseRentAllowance = profile.houseRentAllowance,
        medicalAllowance = profile.medicalAllowance,
        conveyanceAllowance = profile.conveyanceAllowance,
        foodAllowance = profile.foodAllowance,
        dearnessAllowance = profile.dearnessAllowance,
        otherAllowance = profile.otherAllowance,
        otEarnings = 0.0
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isBn) "বেতন ও ভাতা তথ্য" else "Salary & Allowance Info",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SalaryRow(if (isBn) "বেতন গ্রেড" else "Salary Grade", localizeSalaryGrade(profile.salaryGrade, language))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SalaryRow(if (isBn) "মূল বেতন" else "Basic Salary", Formatters.formatTaka(profile.basicSalary, language))
                SalaryRow(if (isBn) "বাড়ি ভাড়া ভাতা" else "House Rent", Formatters.formatTaka(profile.houseRentAllowance, language))
                SalaryRow(if (isBn) "চিকিৎসা ভাতা" else "Medical", Formatters.formatTaka(profile.medicalAllowance, language))
                SalaryRow(if (isBn) "যাতায়াত ভাতা" else "Conveyance", Formatters.formatTaka(profile.conveyanceAllowance, language))
                SalaryRow(if (isBn) "খাদ্য ভাতা" else "Food", Formatters.formatTaka(profile.foodAllowance, language))
                if (profile.dearnessAllowance > 0.0) {
                    SalaryRow(if (isBn) "মহার্ঘ / অন্তর্বর্তী ভাতা" else "Dearness", Formatters.formatTaka(profile.dearnessAllowance, language))
                }
                if (profile.otherAllowance > 0.0) {
                    SalaryRow(if (isBn) "অন্যান্য ভাতা" else "Other", Formatters.formatTaka(profile.otherAllowance, language))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SalaryRow(if (isBn) "মোট নির্ধারিত বেতন" else "Gross Base Salary", Formatters.formatTaka(grossBase, language), highlight = true)
                SalaryRow(if (isBn) "ঘণ্টাপ্রতি ওটি হার (২০৮ সূত্র)" else "Hourly OT Rate (/208×2)", Formatters.formatTaka(hourlyOt, language), highlight = true)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onViewWageStructures()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBn) "২০২৬ ও ২০২৩ মজুরি কাঠামো দেখুন" else "View 2026 & 2023 Wage Structures")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onEditProfile()
                }
            ) {
                Text(if (isBn) "সম্পাদনা করুন" else strings.edit)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বন্ধ করুন" else strings.cancel)
            }
        }
    )
}

@Composable
private fun SalaryRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
fun ProfileEditorDialog(
    initial: WorkerProfile,
    strings: AppStrings,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (WorkerProfile) -> Unit
) {
    var fullName by remember { mutableStateOf(initial.fullName) }
    var phone by remember { mutableStateOf(initial.phoneNumber) }
    var factoryName by remember { mutableStateOf(initial.factoryName) }
    var factoryLoc by remember { mutableStateOf(initial.factoryLocation) }
    var designation by remember { mutableStateOf(initial.designation) }
    var empId by remember { mutableStateOf(initial.employeeId) }
    var joiningDate by remember { mutableStateOf(initial.joiningDate) }
    var grade by remember { mutableStateOf(initial.salaryGrade) }
    var basic by remember { mutableStateOf(Formatters.formatEditableDecimal(initial.basicSalary)) }
    var houseRent by remember { mutableStateOf(Formatters.formatEditableDecimal(initial.houseRentAllowance)) }
    var medical by remember { mutableStateOf(Formatters.formatEditableDecimal(initial.medicalAllowance)) }
    var conveyance by remember { mutableStateOf(Formatters.formatEditableDecimal(initial.conveyanceAllowance)) }
    var food by remember { mutableStateOf(Formatters.formatEditableDecimal(initial.foodAllowance)) }
    var dearness by remember { mutableStateOf(Formatters.formatEditableDecimal(initial.dearnessAllowance)) }
    var other by remember { mutableStateOf(Formatters.formatEditableDecimal(initial.otherAllowance)) }
    var validationError by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editProfile) },
        text = {
            LazyColumn(
                modifier = Modifier.height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (validationError.isNotBlank()) {
                    item {
                        Text(
                            text = validationError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                item { OutlinedTextField(value = fullName, onValueChange = { fullName = it; validationError = "" }, label = { Text("পূর্ণ নাম*") }, singleLine = true) }
                item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("মোবাইল নম্বর") }, singleLine = true) }
                item { OutlinedTextField(value = factoryName, onValueChange = { factoryName = it }, label = { Text("কারখানার নাম (ঐচ্ছিক)") }, singleLine = true) }
                item { OutlinedTextField(value = factoryLoc, onValueChange = { factoryLoc = it }, label = { Text("কারখানার অবস্থান") }, singleLine = true) }
                item { OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("পদবি (যেমন: অপারেটর)") }, singleLine = true) }
                item { OutlinedTextField(value = empId, onValueChange = { empId = it }, label = { Text("আইডি নম্বর (ঐচ্ছিক)") }, singleLine = true) }
                item { DatePickerField(value = joiningDate, onDateSelected = { joiningDate = it; validationError = "" }, label = "যোগদানের তারিখ (DD-MM-YYYY)", language = language) }
                item {
                    Column {
                        Text("২০২৬ গেজেট: গ্রেড বাছলে ন্যূনতম হার বসবে। আপনার বেতন বেশি হলে স্লিপ অনুযায়ী লিখুন।", style = MaterialTheme.typography.bodySmall)
                        WageBoardDefaults.structure2026.grades.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { g ->
                                    FilterChip(
                                        selected = grade == g.gradeCode,
                                        onClick = {
                                            grade = g.gradeCode
                                            basic = Formatters.formatEditableDecimal(g.basic)
                                            houseRent = Formatters.formatEditableDecimal(g.houseRent)
                                            medical = Formatters.formatEditableDecimal(g.medical)
                                            conveyance = Formatters.formatEditableDecimal(g.conveyance)
                                            food = Formatters.formatEditableDecimal(g.food)
                                            validationError = ""
                                        },
                                        label = { Text(g.titleBn) }
                                    )
                                }
                            }
                        }
                    }
                }
                item { OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("বেতন গ্রেড (Grade 1-4 / Custom)") }, singleLine = true) }
                item { OutlinedTextField(value = basic, onValueChange = { basic = it; validationError = "" }, label = { Text("মূল বেতন (Basic ৳)*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true) }
                item { OutlinedTextField(value = houseRent, onValueChange = { houseRent = it }, label = { Text("বাড়ি ভাড়া ভাতা (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true) }
                item { OutlinedTextField(value = medical, onValueChange = { medical = it }, label = { Text("চিকিৎসা ভাতা (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true) }
                item { OutlinedTextField(value = conveyance, onValueChange = { conveyance = it }, label = { Text("যাতায়াত ভাতা (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true) }
                item { OutlinedTextField(value = food, onValueChange = { food = it }, label = { Text("খাদ্য ভাতা (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true) }
                item { OutlinedTextField(value = dearness, onValueChange = { dearness = it }, label = { Text("মহার্ঘ / অন্তর্বর্তী ভাতা (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true) }
                item { OutlinedTextField(value = other, onValueChange = { other = it }, label = { Text("অন্যান্য ভাতা (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val trimmedName = fullName.trim()
                val trimmedJoin = joiningDate.trim()
                val parsedBasic = basic.toDoubleOrNull()
                when {
                    trimmedName.isBlank() -> validationError = "অনুগ্রহ করে আপনার পূর্ণ নাম লিখুন।"
                    trimmedJoin.isNotBlank() && !Formatters.isValidDdMmYyyy(trimmedJoin) ->
                        validationError = "যোগদানের তারিখ DD-MM-YYYY ফরম্যাটে দিন।"
                    parsedBasic == null || parsedBasic < 0.0 ->
                        validationError = "সঠিক মূল বেতন (৳) লিখুন।"
                    else -> {
                        onSave(
                            initial.copy(
                                fullName = trimmedName,
                                phoneNumber = phone.trim(),
                                factoryName = factoryName.trim(),
                                factoryLocation = factoryLoc.trim(),
                                designation = designation.trim(),
                                employeeId = empId.trim(),
                                joiningDate = trimmedJoin,
                                salaryGrade = grade.trim(),
                                basicSalary = parsedBasic,
                                houseRentAllowance = (houseRent.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                medicalAllowance = (medical.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                conveyanceAllowance = (conveyance.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                foodAllowance = (food.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                dearnessAllowance = (dearness.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                otherAllowance = (other.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            )
                        )
                    }
                }
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
fun WageStructuresDialog(
    structures: List<WageStructureSpec>,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (language == AppLanguage.BN) "মজুরি কাঠামো (২০২৬ ও ২০২৩)" else "RMG Wage Structures") },
        text = {
            LazyColumn(
                modifier = Modifier.height(360.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(structures.size) { idx ->
                    val s = structures[idx]
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${s.yearLabel} • কার্যকর: ${s.effectiveDate}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (language == AppLanguage.BN) s.statusLabelBn else s.statusLabelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            s.grades.forEach { g ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(if (language == AppLanguage.BN) g.titleBn else g.titleEn, style = MaterialTheme.typography.bodyMedium)
                                    Text(Formatters.formatTaka(g.announcedGross, language), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(if (language == AppLanguage.BN) "বন্ধ করুন" else "Close") } }
    )
}

@Composable
fun AppLockPinDialog(
    hasExistingPin: Boolean,
    storedPinHash: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isBn) {
                    if (hasExistingPin) "অ্যাপ লক পিন পরিবর্তন / বন্ধ" else "৪ সংখ্যার অ্যাপ লক পিন"
                } else {
                    if (hasExistingPin) "Manage App Lock PIN" else "Set 4-Digit App Lock PIN"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isBn) "অ্যাপ খোলার সময় নিরাপত্তা হিসেবে ৪-৬ সংখ্যার পিন ব্যবহার করা হবে।"
                    else "Enter a 4–6 digit PIN to protect opening your ledger.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (hasExistingPin) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { currentPin = it; error = "" } },
                        label = { Text(if (isBn) "বর্তমান পিন" else "Current PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newPin = it; error = "" } },
                    label = { Text(if (isBn) "নতুন পিন (৪-৬ সংখ্যা)" else "New PIN (4–6 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPin = it; error = "" } },
                    label = { Text(if (isBn) "পুনরায় নতুন পিন লিখুন" else "Confirm PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                if (hasExistingPin) {
                    OutlinedButton(
                        onClick = {
                            if (!SettingsRepository.verifyPin(currentPin, storedPinHash)) {
                                error = if (isBn) "বর্তমান পিন সঠিক নয়।" else "Current PIN is incorrect."
                            } else {
                                onSavePin("")
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isBn) "অ্যাপ লক বন্ধ করুন" else "Disable App Lock", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        hasExistingPin && !SettingsRepository.verifyPin(currentPin, storedPinHash) ->
                            error = if (isBn) "বর্তমান পিন সঠিক নয়।" else "Current PIN is incorrect."
                        newPin.length < 4 ->
                            error = if (isBn) "কমপক্ষে ৪ সংখ্যার পিন দিন।" else "Enter at least 4 digits."
                        newPin != confirmPin ->
                            error = if (isBn) "দুইবার দেওয়া পিন মিলেনি।" else "PIN confirmation does not match."
                        else -> {
                            onSavePin(newPin)
                            onDismiss()
                        }
                    }
                }
            ) {
                Text(if (isBn) "সংরক্ষণ করুন" else "Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        }
    )
}

@Composable
fun HelpSupportDialog(
    context: Context,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "সাহায্য ও যোগাযোগ" else "Help & Support", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isBn) {
                        "• ওভারটাইম হিসাব: (মূল বেতন + মহার্ঘ ভাতা) ÷ ২০৮ × ২ ঘণ্টাপ্রতি হার অনুযায়ী গণনা করা হয়।\n" +
                            "• বেতন ও মজুরি কাঠামো: ২০২৬ সালের ঘোষিত হার যাচাইয়ের অপেক্ষায় চিহ্নিত আছে এবং আপনি নিজের স্যালারি স্লিপ অনুযায়ী পরিবর্তন করতে পারবেন।\n" +
                            "• নিরাপদ ব্যাকআপ: রিপোর্ট ট্যাব থেকে যেকোনো সময় JSON ব্যাকআপ ও বাংলা PDF ডাউনলোড করতে পারবেন।"
                    } else {
                        "• Overtime formula: (Basic + Dearness) / 208 × 2 hourly rate.\n" +
                            "• Wage structure: Announced 2026 rates are marked pending gazette verification; you can always enter your actual salary slip.\n" +
                            "• Backup: Export JSON backups and Bengali PDF reports anytime from the Reports tab."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        launchSupportEmail(
                            context = context,
                            subject = "Overtime BD Support (v${BuildConfig.VERSION_NAME})",
                            body = ""
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBn) "সাপোর্টে ইমেইল পাঠান" else "Email Support")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বন্ধ করুন" else "Close")
            }
        }
    )
}

@Composable
fun FeedbackDialog(
    context: Context,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSentMessage: (String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    val categories = if (isBn) listOf("পরামর্শ", "সমস্যা", "বেতন/হিসাব") else listOf("Suggestion", "Bug", "Salary/Ledger")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var message by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "মতামত জানান" else "Send Feedback", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it; error = "" },
                    label = { Text(if (isBn) "আপনার মতামত লিখুন" else "Write your feedback") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = message.trim()
                    if (trimmed.isBlank()) {
                        error = if (isBn) "অনুগ্রহ করে কিছু লিখুন।" else "Please enter a message."
                    } else {
                        val launched = launchSupportEmail(
                            context = context,
                            subject = "Overtime BD [$selectedCategory] v${BuildConfig.VERSION_NAME}",
                            body = trimmed
                        )
                        onDismiss()
                        onSentMessage(
                            if (launched) {
                                if (isBn) "ইমেইল অ্যাপে আপনার মতামত খোলা হয়েছে।" else "Opened email composer."
                            } else {
                                if (isBn) "ইমেইল অ্যাপ পাওয়া যায়নি; mdjahangiralam2528@gmail.com-এ পাঠাতে পারেন।" else "No email app found."
                            }
                        )
                    }
                }
            ) {
                Text(if (isBn) "পাঠান" else "Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        }
    )
}

@Composable
fun AppLockGateScreen(
    storedPinHash: String,
    language: AppLanguage,
    biometricEnabled: Boolean = false,
    onBiometricUnlock: ((String) -> Unit) -> Unit = {},
    onUnlocked: () -> Unit,
    onSignOut: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "App Lock",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = if (isBn) "Overtime BD লক করা আছে" else "Overtime BD Locked",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isBn) "প্রবেশ করতে আপনার গোপন পিন দিন" else "Enter your PIN to continue",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { input ->
                            if (input.length <= 6 && input.all(Char::isDigit)) {
                                pin = input
                                error = ""
                                if (SettingsRepository.verifyPin(input, storedPinHash)) {
                                    onUnlocked()
                                }
                            }
                        },
                        label = { Text(if (isBn) "পিন" else "PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_lock_pin_input")
                    )
                    if (error.isNotBlank()) {
                        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (biometricEnabled) {
                        OutlinedButton(
                            onClick = { onBiometricUnlock { error = it } },
                            modifier = Modifier.fillMaxWidth().testTag("app_lock_biometric_btn")
                        ) {
                            Text(if (isBn) "ফিঙ্গারপ্রিন্ট দিয়ে আনলক" else "Unlock with fingerprint")
                        }
                    }
                    Button(
                        onClick = {
                            if (SettingsRepository.verifyPin(pin, storedPinHash)) {
                                onUnlocked()
                            } else {
                                error = if (isBn) "পিন সঠিক নয়, আবার চেষ্টা করুন।" else "Incorrect PIN, please try again."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("app_lock_unlock_btn")
                    ) {
                        Text(if (isBn) "আনলক করুন" else "Unlock")
                    }
                    TextButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isBn) "লগ আউট" else "Sign Out")
                    }
                }
            }
        }
    }
}

fun launchSupportEmail(context: Context, subject: String, body: String): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:mdjahangiralam2528@gmail.com")
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

fun launchPlayStoreRating(context: Context): Boolean {
    val pkg = context.packageName
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
    return try {
        context.startActivity(marketIntent)
        true
    } catch (_: Exception) {
        try {
            context.startActivity(webIntent)
            true
        } catch (_: Exception) {
            false
        }
    }
}

fun localizeSalaryGrade(rawGrade: String, language: AppLanguage): String {
    val trimmed = rawGrade.trim()
    if (trimmed.isBlank()) return if (language == AppLanguage.BN) "নির্ধারিত নয়" else "Not set"
    if (language != AppLanguage.BN) return trimmed
    val match = Regex("""^Grade\s*(\d+)$""", RegexOption.IGNORE_CASE).find(trimmed)
    return if (match != null) {
        "গ্রেড ${Formatters.toBanglaDigits(match.groupValues[1])}"
    } else {
        Formatters.toBanglaDigits(trimmed)
    }
}
