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
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.example.sromiksathi.data.model.ShopAccount
import com.example.sromiksathi.data.model.ShopTransaction
import com.example.sromiksathi.data.model.ShopTxType
import com.example.sromiksathi.ui.components.EmptyStateCard
import com.example.sromiksathi.ui.components.MetricStatCard
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.ShopCreditBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopCreditScreen(
    shops: List<ShopAccount>,
    transactions: List<ShopTransaction>,
    strings: AppStrings,
    language: AppLanguage,
    onBack: () -> Unit,
    onCreateShop: (name: String, keeper: String, phone: String, address: String, opening: Double) -> Unit,
    onRecordPurchase: (shop: ShopAccount, date: String, product: String, qty: Double, unitPrice: Double, total: Double, paid: Double, notes: String) -> Unit,
    onRecordPayment: (shop: ShopAccount, date: String, paid: Double, notes: String) -> Unit,
    onUpdateShop: (shop: ShopAccount, name: String, keeper: String, phone: String, address: String) -> Unit,
    onDeleteShop: (shopId: String) -> Unit,
    onDeleteTransaction: (transaction: ShopTransaction) -> Unit
) {
    var showAddShopDialog by remember { mutableStateOf(false) }
    var purchaseTargetShop by remember { mutableStateOf<ShopAccount?>(null) }
    var paymentTargetShop by remember { mutableStateOf<ShopAccount?>(null) }
    var editTargetShop by remember { mutableStateOf<ShopAccount?>(null) }
    var deleteTargetShop by remember { mutableStateOf<ShopAccount?>(null) }
    var deleteTargetTransaction by remember { mutableStateOf<ShopTransaction?>(null) }

    val totalBalance = shops.sumOf { it.currentBalance.coerceAtLeast(0.0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.shopCreditTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("shop_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddShopDialog = true },
                modifier = Modifier.testTag("add_shop_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add shop")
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
                    MetricStatCard(
                        title = strings.totalShopCredit,
                        value = Formatters.formatTaka(totalBalance, language),
                        subtitle = if (language == AppLanguage.BN) "${shops.size} টি দোকান" else "${shops.size} Shops",
                        icon = Icons.Default.Storefront,
                        accentColor = ShopCreditBlue
                    )
                }

                if (shops.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Storefront,
                            message = if (language == AppLanguage.BN) "দোকান যোগ করতে নিচের '+' বাটনে চাপ দিন" else "Tap '+' below to add a shop account"
                        )
                    }
                } else {
                    items(shops, key = { it.id }) { shop ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = shop.shopName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (shop.shopkeeperName.isNotBlank()) {
                                            Text(
                                                text = shop.shopkeeperName + if (shop.phoneNumber.isNotBlank()) " • ${shop.phoneNumber}" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = Formatters.formatTaka(shop.currentBalance, language),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (shop.currentBalance > 0) ExpenseCoral else IncomeEmerald
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { editTargetShop = shop }) {
                                        Text(if (language == AppLanguage.BN) "এডিট" else "Edit")
                                    }
                                    TextButton(onClick = { deleteTargetShop = shop }) {
                                        Text(
                                            if (language == AppLanguage.BN) "দোকান ডিলিট" else "Delete shop",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { purchaseTargetShop = shop },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("shop_purchase_btn_${shop.id}")
                                    ) {
                                        Text(if (language == AppLanguage.BN) "বাকি ক্রয়" else "Purchase")
                                    }
                                    OutlinedButton(
                                        onClick = { paymentTargetShop = shop },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("shop_payment_btn_${shop.id}")
                                    ) {
                                        Text(if (language == AppLanguage.BN) "জমা দিন" else "Pay")
                                    }
                                }
                            }
                        }
                    }
                }

                if (transactions.isNotEmpty()) {
                    item {
                        Text(
                            text = if (language == AppLanguage.BN) "দোকান লেনদেনের ইতিহাস" else "Shop Transaction History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(transactions.take(30), key = { it.id }) { tx ->
                        val isPurchase = tx.txType == ShopTxType.PURCHASE.name
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${tx.shopName} — ${tx.productName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${tx.date} • ${if (isPurchase) "মোট: ${Formatters.formatTaka(tx.totalAmount, language)} | জমা: ${Formatters.formatTaka(tx.paidAmount, language)}" else "পরিশোধিত: ${Formatters.formatTaka(tx.paidAmount, language)}"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = (if (tx.remainingDelta >= 0) "+" else "") + Formatters.formatTaka(tx.remainingDelta, language),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (tx.remainingDelta > 0) ExpenseCoral else IncomeEmerald
                                    )
                                    TextButton(onClick = { deleteTargetTransaction = tx }) {
                                        Text(
                                            if (language == AppLanguage.BN) "ডিলিট" else "Delete",
                                            color = MaterialTheme.colorScheme.error
                                        )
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

    if (showAddShopDialog) {
        var name by remember { mutableStateOf("") }
        var keeper by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var opening by remember { mutableStateOf("0") }
        var validationError by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddShopDialog = false },
            title = { Text(if (language == AppLanguage.BN) "নতুন দোকান যোগ করুন" else "Add Shop Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (validationError.isNotBlank()) {
                        Text(validationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it; validationError = "" }, label = { Text("দোকানের নাম*") }, singleLine = true)
                    OutlinedTextField(value = keeper, onValueChange = { keeper = it }, label = { Text("দোকানদারের নাম") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("ফোন নম্বর (ঐচ্ছিক)") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা (ঐচ্ছিক)") }, singleLine = true)
                    OutlinedTextField(value = opening, onValueChange = { opening = it }, label = { Text("পূর্বের বাকি (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isBlank()) {
                        validationError = if (language == AppLanguage.BN) "দোকানের নাম লিখুন।" else "Shop name is required."
                    } else {
                        onCreateShop(trimmedName, keeper.trim(), phone.trim(), address.trim(), (opening.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))
                        showAddShopDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddShopDialog = false }) { Text(strings.cancel) } }
        )
    }

    editTargetShop?.let { shop ->
        var name by remember(shop.id) { mutableStateOf(shop.shopName) }
        var keeper by remember(shop.id) { mutableStateOf(shop.shopkeeperName) }
        var phone by remember(shop.id) { mutableStateOf(shop.phoneNumber) }
        var address by remember(shop.id) { mutableStateOf(shop.address) }
        var validationError by remember(shop.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { editTargetShop = null },
            title = { Text(if (language == AppLanguage.BN) "দোকানের তথ্য এডিট" else "Edit shop details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (validationError.isNotBlank()) {
                        Text(validationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it; validationError = "" }, label = { Text(if (language == AppLanguage.BN) "দোকানের নাম*" else "Shop name*") }, singleLine = true)
                    OutlinedTextField(value = keeper, onValueChange = { keeper = it }, label = { Text(if (language == AppLanguage.BN) "দোকানদারের নাম" else "Shopkeeper name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (language == AppLanguage.BN) "ফোন নম্বর" else "Phone number") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(if (language == AppLanguage.BN) "ঠিকানা" else "Address") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) {
                        validationError = if (language == AppLanguage.BN) "দোকানের নাম লিখুন।" else "Shop name is required."
                    } else {
                        onUpdateShop(shop, name.trim(), keeper.trim(), phone.trim(), address.trim())
                        editTargetShop = null
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { editTargetShop = null }) { Text(strings.cancel) } }
        )
    }

    deleteTargetShop?.let { shop ->
        AlertDialog(
            onDismissRequest = { deleteTargetShop = null },
            title = { Text(if (language == AppLanguage.BN) "দোকান ও সব হিসাব ডিলিট করবেন?" else "Delete shop and all records?") },
            text = {
                Text(
                    if (language == AppLanguage.BN)
                        "“${shop.shopName}” দোকান এবং এর সব বাকি ক্রয়, পরিশোধ ও লেনদেনের ইতিহাস স্থায়ীভাবে মুছে যাবে। এই কাজ ফিরিয়ে আনা যাবে না।"
                    else
                        "“${shop.shopName}” and all its purchases, payments, and transaction history will be permanently deleted. This cannot be undone."
                )
            },
            confirmButton = {
                Button(onClick = { onDeleteShop(shop.id); deleteTargetShop = null }) {
                    Text(if (language == AppLanguage.BN) "হ্যাঁ, সব ডিলিট করুন" else "Delete everything")
                }
            },
            dismissButton = { TextButton(onClick = { deleteTargetShop = null }) { Text(strings.cancel) } }
        )
    }

    deleteTargetTransaction?.let { tx ->
        AlertDialog(
            onDismissRequest = { deleteTargetTransaction = null },
            title = { Text(if (language == AppLanguage.BN) "লেনদেন ডিলিট করবেন?" else "Delete transaction?") },
            text = {
                Text(
                    if (language == AppLanguage.BN)
                        "এই লেনদেনটি মুছে দিয়ে দোকানের বর্তমান বাকি আবার হিসাব করা হবে।"
                    else
                        "This transaction will be deleted and the shop's current balance will be recalculated."
                )
            },
            confirmButton = {
                Button(onClick = { onDeleteTransaction(tx); deleteTargetTransaction = null }) {
                    Text(if (language == AppLanguage.BN) "ডিলিট" else "Delete")
                }
            },
            dismissButton = { TextButton(onClick = { deleteTargetTransaction = null }) { Text(strings.cancel) } }
        )
    }

    purchaseTargetShop?.let { shop ->
        var date by remember { mutableStateOf(Formatters.todayDateStr()) }
        var product by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("1") }
        var unitPrice by remember { mutableStateOf("") }
        var paid by remember { mutableStateOf("0") }
        var notes by remember { mutableStateOf("") }
        var validationError by remember { mutableStateOf("") }
        val parsedQty = (qty.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0)
        val parsedUnit = (unitPrice.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val parsedPaid = (paid.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val total = FinancialCalculators.round2(parsedQty * parsedUnit)
        val delta = FinancialCalculators.calculateShopPurchaseDelta(total, parsedPaid)
        AlertDialog(
            onDismissRequest = { purchaseTargetShop = null },
            title = { Text("${shop.shopName} — বাকি ক্রয়") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (validationError.isNotBlank()) {
                        Text(validationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    DatePickerField(value = date, onDateSelected = { date = it; validationError = "" }, label = strings.dateLabel, language = language)
                    OutlinedTextField(value = product, onValueChange = { product = it; validationError = "" }, label = { Text("পণ্যের নাম (যেমন: চাল ও তেল)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qty, onValueChange = { qty = it; validationError = "" }, label = { Text("পরিমাণ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = unitPrice, onValueChange = { unitPrice = it; validationError = "" }, label = { Text("দর (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = paid, onValueChange = { paid = it; validationError = "" }, label = { Text("নগদ পরিশোধ (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesOptional) }, singleLine = true)
                    Text("মোট: ${Formatters.formatTaka(total, language)} | নতুন বাকি: ${Formatters.formatTaka(delta, language)}", fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val trimmedDate = date.trim()
                    when {
                        !Formatters.isValidDdMmYyyy(trimmedDate) -> {
                            validationError = if (language == AppLanguage.BN) "তারিখ DD-MM-YYYY ফরম্যাটে দিন।" else "Enter date as DD-MM-YYYY."
                        }
                        product.isBlank() || total <= 0.0 -> {
                            validationError = if (language == AppLanguage.BN) "পণ্যের নাম ও সঠিক মূল্য লিখুন।" else "Enter product name and valid price."
                        }
                        else -> {
                            onRecordPurchase(shop, trimmedDate, product.trim(), parsedQty, parsedUnit, total, parsedPaid.coerceAtMost(total), notes.trim())
                            purchaseTargetShop = null
                        }
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { purchaseTargetShop = null }) { Text(strings.cancel) } }
        )
    }

    paymentTargetShop?.let { shop ->
        var date by remember { mutableStateOf(Formatters.todayDateStr()) }
        var amount by remember { mutableStateOf(Formatters.formatEditableDecimal(shop.currentBalance.coerceAtLeast(0.0))) }
        var notes by remember { mutableStateOf("") }
        var validationError by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { paymentTargetShop = null },
            title = { Text("${shop.shopName} — বাকি পরিশোধ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (validationError.isNotBlank()) {
                        Text(validationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("বর্তমান বাকি: ${Formatters.formatTaka(shop.currentBalance, language)}", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = date, onValueChange = { date = it; validationError = "" }, label = { Text(strings.dateLabel) }, singleLine = true)
                    OutlinedTextField(value = amount, onValueChange = { amount = it; validationError = "" }, label = { Text("জমা পরিমাণ (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesOptional) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val trimmedDate = date.trim()
                    val pay = amount.toDoubleOrNull() ?: 0.0
                    when {
                        !Formatters.isValidDdMmYyyy(trimmedDate) -> {
                            validationError = if (language == AppLanguage.BN) "তারিখ DD-MM-YYYY ফরম্যাটে দিন।" else "Enter date as DD-MM-YYYY."
                        }
                        shop.currentBalance <= 0.0 -> {
                            validationError = if (language == AppLanguage.BN) "এই দোকানে কোনো বকেয়া নেই।" else "No outstanding balance to pay."
                        }
                        pay <= 0.0 -> {
                            validationError = if (language == AppLanguage.BN) "সঠিক জমার পরিমাণ লিখুন।" else "Enter a positive payment amount."
                        }
                        else -> {
                            onRecordPayment(shop, trimmedDate, pay.coerceAtMost(shop.currentBalance), notes.trim())
                            paymentTargetShop = null
                        }
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { paymentTargetShop = null }) { Text(strings.cancel) } }
        )
    }
}
