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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import com.example.sromiksathi.data.model.LoanStatus
import com.example.sromiksathi.data.model.LoanTransaction
import com.example.sromiksathi.data.model.LoanType
import com.example.sromiksathi.data.model.PersonalLoan
import com.example.sromiksathi.ui.components.EmptyStateCard
import com.example.sromiksathi.ui.components.MetricStatCard
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LoanBorrowedOrange
import com.example.ui.theme.LoanLentTeal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoansScreen(
    loanType: LoanType,
    loans: List<PersonalLoan>,
    loanTransactions: List<LoanTransaction>,
    strings: AppStrings,
    language: AppLanguage,
    onBack: () -> Unit,
    onCreateLoan: (person: String, phone: String, principal: Double, interest: Double, date: String, expectedReturn: String, notes: String) -> Unit,
    onRecordRepayment: (loan: PersonalLoan, amount: Double, date: String, notes: String) -> Unit,
    onDeleteLoan: (loanId: String) -> Unit
) {
    val filteredLoans = loans.filter { it.loanType == loanType.name }
    val totalPrincipal = filteredLoans.sumOf { it.principalAmount }
    val totalRepaid = filteredLoans.sumOf { it.repaidAmount }
    val totalRemaining = filteredLoans.sumOf { it.remainingAmount }
    val accent = if (loanType == LoanType.LENT) LoanLentTeal else LoanBorrowedOrange
    val title = if (loanType == LoanType.LENT) strings.lentTitle else strings.borrowedTitle

    var showCreateDialog by remember { mutableStateOf(false) }
    var repayTarget by remember { mutableStateOf<PersonalLoan?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("loan_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("add_loan_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add loan")
            }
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
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricStatCard(
                            title = if (loanType == LoanType.LENT) "মোট ধার দিয়েছি" else "মোট ধার নিয়েছি",
                            value = Formatters.formatTaka(totalPrincipal, language),
                            icon = if (loanType == LoanType.LENT) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                            accentColor = accent,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            title = if (loanType == LoanType.LENT) "বাকি পাওনা" else "বাকি দেনা",
                            value = Formatters.formatTaka(totalRemaining, language),
                            subtitle = "আদায়/পরিশোধ: ${Formatters.formatTaka(totalRepaid, language)}",
                            icon = Icons.Default.ArrowDownward,
                            accentColor = IncomeEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (filteredLoans.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = if (loanType == LoanType.LENT) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                            message = if (language == AppLanguage.BN) "কোনো ধার-দেনা রেকর্ড নেই" else "No loan records yet"
                        )
                    }
                } else {
                    items(filteredLoans, key = { it.id }) { loan ->
                        val status = LoanStatus.safeValueOf(loan.status)
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = loan.personName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${loan.loanDate} • ফেরত তারিখ: ${loan.expectedReturnDate.ifBlank { "-" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accent.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = if (language == AppLanguage.BN) status.labelBn else status.labelEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("মোট: ${Formatters.formatTaka(loan.principalAmount + loan.interestAmount, language)}", style = MaterialTheme.typography.bodySmall)
                                    Text("পরিশোধ: ${Formatters.formatTaka(loan.repaidAmount, language)}", style = MaterialTheme.typography.bodySmall, color = IncomeEmerald)
                                    Text("বাকি: ${Formatters.formatTaka(loan.remainingAmount, language)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = accent)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { repayTarget = loan },
                                        enabled = loan.remainingAmount > 0.0,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Text(if (loanType == LoanType.LENT) "ফেরত যোগ" else "পরিশোধ যোগ")
                                    }
                                    IconButton(onClick = { onDeleteLoan(loan.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                val filteredTx = loanTransactions.filter { it.loanType == loanType.name }
                if (filteredTx.isNotEmpty()) {
                    item {
                        Text(
                            text = if (language == AppLanguage.BN) "পরিশোধের ইতিহাস" else "Repayment History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(filteredTx.take(25), key = { it.id }) { tx ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${tx.personName} (${tx.date})", style = MaterialTheme.typography.bodyMedium)
                                Text(Formatters.formatTaka(tx.amount, language), fontWeight = FontWeight.Bold, color = IncomeEmerald)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showCreateDialog) {
        var person by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var interest by remember { mutableStateOf("0") }
        var loanDate by remember { mutableStateOf(Formatters.todayDateStr()) }
        var returnDate by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var validationError by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (validationError.isNotBlank()) {
                        Text(validationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(value = person, onValueChange = { person = it; validationError = "" }, label = { Text(if (loanType == LoanType.LENT) "ব্যক্তির নাম*" else "দাতার নাম*") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("ফোন (ঐচ্ছিক)") }, singleLine = true)
                    OutlinedTextField(value = amount, onValueChange = { amount = it; validationError = "" }, label = { Text("আসল টাকা (৳)*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = interest, onValueChange = { interest = it }, label = { Text("সুদ/লাভ (ঐচ্ছিক, ডিফল্ট ০)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    DatePickerField(value = loanDate, onDateSelected = { loanDate = it; validationError = "" }, label = strings.dateLabel, language = language)
                    OutlinedTextField(value = returnDate, onValueChange = { returnDate = it; validationError = "" }, label = { Text("সম্ভাব্য ফেরত তারিখ") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesOptional) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = amount.toDoubleOrNull() ?: 0.0
                    val trimmedLoanDate = loanDate.trim()
                    val trimmedReturnDate = returnDate.trim()
                    when {
                        person.isBlank() || p <= 0.0 -> {
                            validationError = if (language == AppLanguage.BN) "নাম ও সঠিক আসল টাকা লিখুন।" else "Enter person name and valid principal."
                        }
                        !Formatters.isValidDdMmYyyy(trimmedLoanDate) -> {
                            validationError = if (language == AppLanguage.BN) "তারিখ DD-MM-YYYY ফরম্যাটে দিন।" else "Enter loan date as DD-MM-YYYY."
                        }
                        trimmedReturnDate.isNotBlank() && !Formatters.isValidDdMmYyyy(trimmedReturnDate) -> {
                            validationError = if (language == AppLanguage.BN) "ফেরত তারিখ DD-MM-YYYY ফরম্যাটে দিন।" else "Enter return date as DD-MM-YYYY."
                        }
                        else -> {
                            onCreateLoan(person.trim(), phone.trim(), p, (interest.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0), trimmedLoanDate, trimmedReturnDate, notes.trim())
                            showCreateDialog = false
                        }
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) } }
        )
    }

    repayTarget?.let { loan ->
        var amount by remember { mutableStateOf(Formatters.formatEditableDecimal(loan.remainingAmount.coerceAtLeast(0.0))) }
        var date by remember { mutableStateOf(Formatters.todayDateStr()) }
        var notes by remember { mutableStateOf("") }
        var validationError by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { repayTarget = null },
            title = { Text("${loan.personName} — পরিশোধ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (validationError.isNotBlank()) {
                        Text(validationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("বাকি আছে: ${Formatters.formatTaka(loan.remainingAmount, language)}", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = amount, onValueChange = { amount = it; validationError = "" }, label = { Text("টাকার পরিমাণ (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it; validationError = "" }, label = { Text(strings.dateLabel) }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesOptional) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val trimmedDate = date.trim()
                    when {
                        !Formatters.isValidDdMmYyyy(trimmedDate) -> {
                            validationError = if (language == AppLanguage.BN) "তারিখ DD-MM-YYYY ফরম্যাটে দিন।" else "Enter date as DD-MM-YYYY."
                        }
                        amt <= 0.0 -> {
                            validationError = if (language == AppLanguage.BN) "সঠিক পরিশোধের পরিমাণ লিখুন।" else "Enter a positive amount."
                        }
                        else -> {
                            onRecordRepayment(loan, amt.coerceAtMost(loan.remainingAmount), trimmedDate, notes.trim())
                            repayTarget = null
                        }
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { repayTarget = null }) { Text(strings.cancel) } }
        )
    }
}
