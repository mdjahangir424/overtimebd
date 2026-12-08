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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.sromiksathi.data.model.ExpenseCategory
import com.example.sromiksathi.data.model.ExpenseRecord
import com.example.sromiksathi.data.model.IncomeCategory
import com.example.sromiksathi.data.model.IncomeRecord
import com.example.sromiksathi.ui.components.EmptyStateCard
import com.example.sromiksathi.ui.components.MonthSelectorBar
import com.example.sromiksathi.ui.reports.BarDatum
import com.example.sromiksathi.ui.reports.ExpenseBreakdownDonutChart
import com.example.sromiksathi.ui.reports.chartColorPalette
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomeExpenseScreen(
    initialTab: Int, // 0 = Income, 1 = Expense
    monthKey: String,
    incomes: List<IncomeRecord>,
    expenses: List<ExpenseRecord>,
    strings: AppStrings,
    language: AppLanguage,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveIncome: (id: String, category: IncomeCategory, title: String, amount: Double, date: String, notes: String) -> Unit,
    onDeleteIncome: (id: String) -> Unit,
    onSaveExpense: (id: String, category: ExpenseCategory, title: String, amount: Double, date: String, notes: String) -> Unit,
    onDeleteExpense: (id: String) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteIncomeTarget by remember { mutableStateOf<IncomeRecord?>(null) }
    var deleteExpenseTarget by remember { mutableStateOf<ExpenseRecord?>(null) }

    val monthIncomes = incomes.filter { it.monthKey == monthKey }
    val monthExpenses = expenses.filter { it.monthKey == monthKey }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (selectedTab == 0) strings.incomeTitle else strings.expenseTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("inc_exp_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_inc_exp_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.add)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.widthIn(max = 640.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.incomeTitle, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.expenseTitle, fontWeight = FontWeight.Bold) }
                )
            }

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

                if (selectedTab == 0) {
                    if (monthIncomes.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.AddCard,
                                message = if (language == AppLanguage.BN) "এই মাসে কোনো আয় যোগ করা হয়নি" else "No income recorded this month"
                            )
                        }
                    } else {
                        items(monthIncomes, key = { it.id }) { inc ->
                            val cat = IncomeCategory.safeValueOf(inc.category)
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${if (language == AppLanguage.BN) cat.labelBn else cat.labelEn} • ${inc.date}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "+${Formatters.formatTaka(inc.amount, language)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = IncomeEmerald
                                    )
                                    IconButton(onClick = { deleteIncomeTarget = inc }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        val slices = ExpenseCategory.entries.mapIndexed { index, cat ->
                            val sum = monthExpenses
                                .filter { ExpenseCategory.safeValueOf(it.category) == cat }
                                .sumOf { it.amount }
                            BarDatum(
                                label = if (language == AppLanguage.BN) cat.labelBn else cat.labelEn,
                                value = sum,
                                color = chartColorPalette[index % chartColorPalette.size]
                            )
                        }
                        ExpenseBreakdownDonutChart(
                            title = if (language == AppLanguage.BN) "খাতভিত্তিক খরচ চার্ট" else "Expense Breakdown",
                            slices = slices,
                            language = language
                        )
                    }

                    if (monthExpenses.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.ShoppingCart,
                                message = if (language == AppLanguage.BN) "এই মাসে কোনো খরচ যোগ করা হয়নি" else "No expenses recorded this month"
                            )
                        }
                    } else {
                        items(monthExpenses, key = { it.id }) { exp ->
                            val cat = ExpenseCategory.safeValueOf(exp.category)
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${if (language == AppLanguage.BN) cat.labelBn else cat.labelEn} • ${exp.date}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "-${Formatters.formatTaka(exp.amount, language)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ExpenseCoral
                                    )
                                    IconButton(onClick = { deleteExpenseTarget = exp }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(Formatters.todayDateStr()) }
        var notes by remember { mutableStateOf("") }
        var incCat by remember { mutableStateOf(IncomeCategory.SALARY) }
        var expCat by remember { mutableStateOf(ExpenseCategory.FOOD) }
        var validationError by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (selectedTab == 0) strings.actionAddIncome else strings.actionAddExpense) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (validationError.isNotBlank()) {
                        Text(validationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (selectedTab == 0) {
                            items(IncomeCategory.entries) { cat ->
                                FilterChip(
                                    selected = incCat == cat,
                                    onClick = { incCat = cat },
                                    label = { Text(if (language == AppLanguage.BN) cat.labelBn else cat.labelEn) }
                                )
                            }
                        } else {
                            items(ExpenseCategory.entries) { cat ->
                                FilterChip(
                                    selected = expCat == cat,
                                    onClick = { expCat = cat },
                                    label = { Text(if (language == AppLanguage.BN) cat.labelBn else cat.labelEn) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it; validationError = "" }, label = { Text("বিবরণ / শিরোনাম*") }, singleLine = true)
                    OutlinedTextField(value = amount, onValueChange = { amount = it; validationError = "" }, label = { Text(strings.amountLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    DatePickerField(value = date, onDateSelected = { date = it; validationError = "" }, label = strings.dateLabel, language = language)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesOptional) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val trimmedDate = date.trim()
                    when {
                        title.isBlank() || amt <= 0.0 -> {
                            validationError = if (language == AppLanguage.BN) "বিবরণ ও সঠিক টাকা লিখুন।" else "Enter title and valid amount."
                        }
                        !Formatters.isValidDdMmYyyy(trimmedDate) -> {
                            validationError = if (language == AppLanguage.BN) "তারিখ DD-MM-YYYY ফরম্যাটে দিন।" else "Enter date as DD-MM-YYYY."
                        }
                        else -> {
                            if (selectedTab == 0) {
                                onSaveIncome("", incCat, title.trim(), amt, trimmedDate, notes.trim())
                            } else {
                                onSaveExpense("", expCat, title.trim(), amt, trimmedDate, notes.trim())
                            }
                            showAddDialog = false
                        }
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) } }
        )
    }

    deleteIncomeTarget?.let { inc ->
        AlertDialog(
            onDismissRequest = { deleteIncomeTarget = null },
            title = { Text(strings.delete) },
            text = { Text("${inc.title} — ${strings.confirmDelete}") },
            confirmButton = {
                TextButton(onClick = { onDeleteIncome(inc.id); deleteIncomeTarget = null }) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteIncomeTarget = null }) { Text(strings.cancel) } }
        )
    }

    deleteExpenseTarget?.let { exp ->
        AlertDialog(
            onDismissRequest = { deleteExpenseTarget = null },
            title = { Text(strings.delete) },
            text = { Text("${exp.title} — ${strings.confirmDelete}") },
            confirmButton = {
                TextButton(onClick = { onDeleteExpense(exp.id); deleteExpenseTarget = null }) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteExpenseTarget = null }) { Text(strings.cancel) } }
        )
    }
}
