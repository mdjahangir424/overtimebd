package com.example.sromiksathi.data.repository

import android.content.Context
import com.example.R
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.core.util.FinancialCalculators
import com.example.sromiksathi.core.util.OperationType
import com.example.sromiksathi.core.util.handleFirestoreError
import com.example.sromiksathi.data.model.ExpenseCategory
import com.example.sromiksathi.data.model.ExpenseRecord
import com.example.sromiksathi.data.model.IncomeCategory
import com.example.sromiksathi.data.model.IncomeRecord
import com.example.sromiksathi.data.model.LoanTransaction
import com.example.sromiksathi.data.model.LoanType
import com.example.sromiksathi.data.model.PersonalLoan
import com.example.sromiksathi.data.model.ShopAccount
import com.example.sromiksathi.data.model.ShopTransaction
import com.example.sromiksathi.data.model.ShopTxType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class LedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun <T> observeCollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>,
        sorter: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        val path = "users/$userId/$collectionName"
        emitAll(
            db.collection("users").document(userId).collection(collectionName)
                .snapshots()
                .map { snap ->
                    sorter(snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- SHOPS ---
    fun observeShops(userId: String): Flow<List<ShopAccount>> =
        observeCollection(userId, "shops", ShopAccount::class.java) { list ->
            list.sortedByDescending { it.currentBalance }
        }

    fun observeShopTransactions(userId: String): Flow<List<ShopTransaction>> =
        observeCollection(userId, "shop_transactions", ShopTransaction::class.java) { list ->
            list.sortedByDescending { Formatters.dateToDocId(it.date) }
        }

    private fun clampMoney(value: Double, minValue: Double = 0.0): Double =
        FinancialCalculators.round2(
            FinancialCalculators.sanitizeNonNegative(value).coerceAtLeast(minValue)
        )

    suspend fun createShop(
        shopName: String,
        shopkeeperName: String,
        phoneNumber: String,
        address: String,
        openingBalance: Double
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (shopName.isBlank()) {
            return Result.failure(IllegalArgumentException("দোকানের নাম লিখুন।"))
        }
        val docRef = db.collection("users").document(uid).collection("shops").document()
        val cleanOpening = clampMoney(openingBalance)
        return try {
            val payload = mapOf(
                "userId" to uid,
                "shopName" to shopName.trim().take(100),
                "shopkeeperName" to shopkeeperName.trim().take(100),
                "phoneNumber" to phoneNumber.trim().take(25),
                "address" to address.trim().take(200),
                "openingBalance" to cleanOpening,
                "currentBalance" to cleanOpening,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordShopPurchase(
        shop: ShopAccount,
        date: String,
        productName: String,
        quantity: Double,
        unitPrice: Double,
        totalAmount: Double,
        paidAmount: Double,
        notes: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!Formatters.isValidDdMmYyyy(date)) {
            return Result.failure(IllegalArgumentException("সঠিক তারিখ (DD-MM-YYYY) লিখুন।"))
        }
        if (productName.isBlank() || !totalAmount.isFinite() || totalAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("পণ্যের নাম ও সঠিক মূল্য লিখুন।"))
        }
        val shopRef = db.collection("users").document(uid).collection("shops").document(shop.id)
        val txRef = db.collection("users").document(uid).collection("shop_transactions").document()
        val cleanTotal = clampMoney(totalAmount, minValue = 0.01)
        val cleanPaid = clampMoney(paidAmount).coerceAtMost(cleanTotal)
        val delta = FinancialCalculators.calculateShopPurchaseDelta(cleanTotal, cleanPaid)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(shopRef)
                val curBal = snap.getDouble("currentBalance") ?: shop.currentBalance
                val nextBal = FinancialCalculators.calculateNextShopBalance(curBal, delta)
                tx.update(shopRef, mapOf("currentBalance" to nextBal, "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "shopId" to shop.id,
                        "shopName" to shop.shopName.take(100),
                        "txType" to ShopTxType.PURCHASE.name,
                        "date" to date,
                        "monthKey" to Formatters.dateToMonthKey(date),
                        "productName" to productName.trim().take(150),
                        "quantity" to clampMoney(quantity),
                        "unitPrice" to clampMoney(unitPrice),
                        "totalAmount" to cleanTotal,
                        "paidAmount" to cleanPaid,
                        "remainingDelta" to delta,
                        "notes" to notes.trim().take(500),
                        "auditTrail" to "Created purchase: total=$cleanTotal, paid=$cleanPaid",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, txRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordShopPayment(
        shop: ShopAccount,
        date: String,
        paymentAmount: Double,
        notes: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!Formatters.isValidDdMmYyyy(date)) {
            return Result.failure(IllegalArgumentException("সঠিক তারিখ (DD-MM-YYYY) লিখুন।"))
        }
        if (!paymentAmount.isFinite() || paymentAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("সঠিক পরিশোধের পরিমাণ লিখুন।"))
        }
        val shopRef = db.collection("users").document(uid).collection("shops").document(shop.id)
        val txRef = db.collection("users").document(uid).collection("shop_transactions").document()
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(shopRef)
                val curBal = snap.getDouble("currentBalance") ?: shop.currentBalance
                val (effectivePay, delta, nextBal) = FinancialCalculators.calculateCappedShopPayment(
                    currentBalance = curBal,
                    requestedPayment = paymentAmount
                )
                if (effectivePay <= 0.0) {
                    throw IllegalStateException("এই দোকানে কোনো বাকি নেই।")
                }
                tx.update(shopRef, mapOf("currentBalance" to nextBal, "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "shopId" to shop.id,
                        "shopName" to shop.shopName.take(100),
                        "txType" to ShopTxType.PAYMENT.name,
                        "date" to date,
                        "monthKey" to Formatters.dateToMonthKey(date),
                        "productName" to "বাকি পরিশোধ / Payment",
                        "quantity" to 1.0,
                        "unitPrice" to effectivePay,
                        "totalAmount" to 0.0,
                        "paidAmount" to effectivePay,
                        "remainingDelta" to delta,
                        "notes" to notes.trim().take(500),
                        "auditTrail" to "Payment recorded: $effectivePay",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, txRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateShop(
        shop: ShopAccount,
        name: String,
        keeper: String,
        phone: String,
        address: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (name.isBlank()) return Result.failure(IllegalArgumentException("দোকানের নাম লিখুন।"))
        val root = db.collection("users").document(uid)
        val shopRef = root.collection("shops").document(shop.id)
        return try {
            val txSnapshot = root.collection("shop_transactions")
                .whereEqualTo("shopId", shop.id)
                .get()
                .await()
            val safeName = name.trim().take(100)
            shopRef.update(
                mapOf(
                    "shopName" to safeName,
                    "shopkeeperName" to keeper.trim().take(100),
                    "phoneNumber" to phone.trim().take(25),
                    "address" to address.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Keep historical transaction labels consistent with the edited shop name.
            txSnapshot.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(doc.reference, mapOf("shopName" to safeName, "updatedAt" to FieldValue.serverTimestamp()))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, shopRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteShop(shopId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val root = db.collection("users").document(uid)
        val shopRef = root.collection("shops").document(shopId)
        return try {
            val txSnapshot = root.collection("shop_transactions")
                .whereEqualTo("shopId", shopId)
                .get()
                .await()
            txSnapshot.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            shopRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, shopRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteShopTransaction(transaction: ShopTransaction): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val root = db.collection("users").document(uid)
        val shopRef = root.collection("shops").document(transaction.shopId)
        val txRef = root.collection("shop_transactions").document(transaction.id)
        return try {
            // Firestore Android Transaction.get() accepts DocumentReference, not Query.
            // Read the shop's ledger entries first, then atomically delete the selected
            // entry and update the shop balance after verifying both documents.
            val ledgerSnapshot = root.collection("shop_transactions")
                .whereEqualTo("shopId", transaction.shopId)
                .get()
                .await()
            val remainingDelta = ledgerSnapshot.documents
                .filter { it.id != transaction.id }
                .sumOf { it.getDouble("remainingDelta") ?: 0.0 }

            db.runTransaction { tr ->
                val shopSnapshot = tr.get(shopRef)
                val txSnapshot = tr.get(txRef)
                if (!txSnapshot.exists()) return@runTransaction
                val openingBalance = shopSnapshot.getDouble("openingBalance") ?: 0.0
                tr.delete(txRef)
                if (shopSnapshot.exists()) {
                    tr.update(
                        shopRef,
                        mapOf(
                            "currentBalance" to clampMoney(openingBalance + remainingDelta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, txRef.path)
            Result.failure(e)
        }
    }

    // --- PERSONAL LOANS ---
    fun observeLoans(userId: String): Flow<List<PersonalLoan>> =
        observeCollection(userId, "personal_loans", PersonalLoan::class.java) { list ->
            list.sortedByDescending { it.remainingAmount }
        }

    fun observeLoanTransactions(userId: String): Flow<List<LoanTransaction>> =
        observeCollection(userId, "loan_transactions", LoanTransaction::class.java) { list ->
            list.sortedByDescending { Formatters.dateToDocId(it.date) }
        }

    suspend fun createLoan(
        loanType: LoanType,
        personName: String,
        phoneNumber: String,
        principalAmount: Double,
        explicitInterestAmount: Double,
        loanDate: String,
        expectedReturnDate: String,
        notes: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!Formatters.isValidDdMmYyyy(loanDate)) {
            return Result.failure(IllegalArgumentException("সঠিক তারিখ (DD-MM-YYYY) লিখুন।"))
        }
        val cleanReturn = expectedReturnDate.trim().take(20)
        if (cleanReturn.isNotBlank() && !Formatters.isValidDdMmYyyy(cleanReturn)) {
            return Result.failure(IllegalArgumentException("ফেরতের তারিখ সঠিক DD-MM-YYYY ফরম্যাটে দিন।"))
        }
        if (personName.isBlank() || !principalAmount.isFinite() || principalAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("ব্যক্তির নাম ও আসল টাকা লিখুন।"))
        }
        val docRef = db.collection("users").document(uid).collection("personal_loans").document()
        val principal = clampMoney(principalAmount, minValue = 0.01)
        val interest = clampMoney(explicitInterestAmount)
        val remaining = FinancialCalculators.round2((principal + interest).coerceAtMost(FinancialCalculators.MAX_MONETARY_VALUE))
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "loanType" to loanType.name,
                    "personName" to personName.trim().take(100),
                    "phoneNumber" to phoneNumber.trim().take(25),
                    "principalAmount" to principal,
                    "interestAmount" to interest,
                    "repaidAmount" to 0.0,
                    "remainingAmount" to remaining,
                    "loanDate" to loanDate,
                    "expectedReturnDate" to cleanReturn,
                    "status" to "OPEN",
                    "notes" to notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordLoanRepayment(
        loan: PersonalLoan,
        repaymentAmount: Double,
        date: String,
        notes: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!Formatters.isValidDdMmYyyy(date)) {
            return Result.failure(IllegalArgumentException("সঠিক তারিখ (DD-MM-YYYY) লিখুন।"))
        }
        if (!repaymentAmount.isFinite() || repaymentAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("সঠিক পরিশোধের পরিমাণ লিখুন।"))
        }
        val loanRef = db.collection("users").document(uid).collection("personal_loans").document(loan.id)
        val txRef = db.collection("users").document(uid).collection("loan_transactions").document()
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(loanRef)
                val principal = snap.getDouble("principalAmount") ?: loan.principalAmount
                val interest = snap.getDouble("interestAmount") ?: loan.interestAmount
                val prevRepaid = snap.getDouble("repaidAmount") ?: loan.repaidAmount
                val effectiveAmount = FinancialCalculators.calculateCappedLoanRepayment(
                    principalAmount = principal,
                    explicitInterestAmount = interest,
                    previousRepaid = prevRepaid,
                    requestedRepayment = repaymentAmount
                )
                if (effectiveAmount <= 0.0) {
                    throw IllegalStateException("এই ঋণ ইতোমধ্যে সম্পূর্ণ পরিশোধিত হয়েছে।")
                }
                val (newRepaid, newRemaining, newStatus) = FinancialCalculators.calculateLoanUpdate(
                    principalAmount = principal,
                    explicitInterestAmount = interest,
                    previousRepaid = prevRepaid,
                    newRepayment = effectiveAmount
                )
                tx.update(
                    loanRef,
                    mapOf(
                        "repaidAmount" to newRepaid,
                        "remainingAmount" to newRemaining,
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "loanId" to loan.id,
                        "loanType" to loan.loanType,
                        "personName" to loan.personName.take(100),
                        "amount" to effectiveAmount,
                        "date" to date,
                        "notes" to notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, txRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLoan(loanId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val userRef = db.collection("users").document(uid)
        val loanRef = userRef.collection("personal_loans").document(loanId)
        return try {
            val childTx = userRef.collection("loan_transactions")
                .whereEqualTo("loanId", loanId)
                .get()
                .await()
            val allRefs = childTx.documents.map { it.reference } + loanRef
            for (chunk in allRefs.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, loanRef.path)
            Result.failure(e)
        }
    }

    // --- INCOME ---
    fun observeIncomeRecords(userId: String): Flow<List<IncomeRecord>> =
        observeCollection(userId, "income_records", IncomeRecord::class.java) { list ->
            list.sortedByDescending { Formatters.dateToDocId(it.date) }
        }

    suspend fun saveIncome(
        id: String = "",
        category: IncomeCategory,
        title: String,
        amount: Double,
        date: String,
        notes: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!Formatters.isValidDdMmYyyy(date)) {
            return Result.failure(IllegalArgumentException("সঠিক তারিখ (DD-MM-YYYY) লিখুন।"))
        }
        if (title.isBlank() || !amount.isFinite() || amount <= 0.0) {
            return Result.failure(IllegalArgumentException("বিবরণ ও সঠিক টাকার পরিমাণ লিখুন।"))
        }
        val safeAmount = clampMoney(amount, minValue = 0.01)
        val docRef = if (id.isNotBlank()) {
            db.collection("users").document(uid).collection("income_records").document(id)
        } else {
            db.collection("users").document(uid).collection("income_records").document()
        }
        return try {
            if (id.isBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.name,
                        "title" to title.trim().take(120),
                        "amount" to safeAmount,
                        "date" to date,
                        "monthKey" to Formatters.dateToMonthKey(date),
                        "notes" to notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "category" to category.name,
                        "title" to title.trim().take(120),
                        "amount" to safeAmount,
                        "date" to date,
                        "monthKey" to Formatters.dateToMonthKey(date),
                        "notes" to notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteIncome(id: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("income_records").document(id)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- EXPENSE ---
    fun observeExpenseRecords(userId: String): Flow<List<ExpenseRecord>> =
        observeCollection(userId, "expense_records", ExpenseRecord::class.java) { list ->
            list.sortedByDescending { Formatters.dateToDocId(it.date) }
        }

    suspend fun saveExpense(
        id: String = "",
        category: ExpenseCategory,
        title: String,
        amount: Double,
        date: String,
        notes: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!Formatters.isValidDdMmYyyy(date)) {
            return Result.failure(IllegalArgumentException("সঠিক তারিখ (DD-MM-YYYY) লিখুন।"))
        }
        if (title.isBlank() || !amount.isFinite() || amount <= 0.0) {
            return Result.failure(IllegalArgumentException("বিবরণ ও সঠিক টাকার পরিমাণ লিখুন।"))
        }
        val safeAmount = clampMoney(amount, minValue = 0.01)
        val docRef = if (id.isNotBlank()) {
            db.collection("users").document(uid).collection("expense_records").document(id)
        } else {
            db.collection("users").document(uid).collection("expense_records").document()
        }
        return try {
            if (id.isBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.name,
                        "title" to title.trim().take(120),
                        "amount" to safeAmount,
                        "date" to date,
                        "monthKey" to Formatters.dateToMonthKey(date),
                        "notes" to notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "category" to category.name,
                        "title" to title.trim().take(120),
                        "amount" to safeAmount,
                        "date" to date,
                        "monthKey" to Formatters.dateToMonthKey(date),
                        "notes" to notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(id: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("expense_records").document(id)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
