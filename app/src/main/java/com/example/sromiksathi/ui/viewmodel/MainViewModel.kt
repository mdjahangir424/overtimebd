package com.example.sromiksathi.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sromiksathi.core.datastore.AppSettings
import com.example.sromiksathi.core.datastore.SettingsRepository
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.core.util.FinancialCalculators
import com.example.sromiksathi.core.util.WageBoardDefaults
import com.example.sromiksathi.core.util.WageStructureSpec
import com.example.sromiksathi.data.model.AttendanceRecord
import com.example.sromiksathi.data.model.AttendanceStatus
import com.example.sromiksathi.data.model.ExpenseCategory
import com.example.sromiksathi.data.model.ExpenseRecord
import com.example.sromiksathi.data.model.IncomeCategory
import com.example.sromiksathi.data.model.IncomeRecord
import com.example.sromiksathi.data.model.LoanTransaction
import com.example.sromiksathi.data.model.LoanType
import com.example.sromiksathi.data.model.OvertimeRecord
import com.example.sromiksathi.data.model.PaymentStatus
import com.example.sromiksathi.data.model.PersonalLoan
import com.example.sromiksathi.data.model.SalaryRecord
import com.example.sromiksathi.data.model.ShopAccount
import com.example.sromiksathi.data.model.ShopTransaction
import com.example.sromiksathi.data.model.WorkerProfile
import com.example.sromiksathi.data.repository.BackupRepository
import com.example.sromiksathi.data.repository.LedgerRepository
import com.example.sromiksathi.data.repository.WorkerRepository
import com.example.sromiksathi.reports.PdfReportGenerator
import com.example.sromiksathi.reports.ReportType
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlin.math.max
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardSummary(
    val selectedMonthKey: String,
    val profile: WorkerProfile?,
    val profileExistsInDb: Boolean,
    val hourlyOtRate: Double,
    val monthOtMinutes: Int,
    val monthOtEarnings: Double,
    val estimatedMonthlySalary: Double,
    val confirmedPaidSalary: Double,
    val savedSalaryRecord: SalaryRecord?,
    val monthIncomeTotal: Double,
    val monthExpenseTotal: Double,
    val totalShopCreditDue: Double,
    val totalMoneyLentOutstanding: Double,
    val totalMoneyBorrowedOutstanding: Double,
    val estimatedAvailableBalance: Double
)

data class MainDataBundle(
    val profile: WorkerProfile?,
    val salaryRecords: List<SalaryRecord>,
    val overtimeRecords: List<OvertimeRecord>,
    val overtimeLockedDates: Set<String>,
    val attendanceRecords: List<AttendanceRecord>,
    val shops: List<ShopAccount>,
    val shopTransactions: List<ShopTransaction>,
    val loans: List<PersonalLoan>,
    val loanTransactions: List<LoanTransaction>,
    val incomes: List<IncomeRecord>,
    val expenses: List<ExpenseRecord>
)

class MainViewModel(
    private val currentUserId: String,
    private val workerRepo: WorkerRepository,
    private val ledgerRepo: LedgerRepository,
    private val backupRepo: BackupRepository,
    private val settingsRepo: SettingsRepository
) : ViewModel() {

    private val _selectedMonthKey = MutableStateFlow(Formatters.currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _wageStructures = MutableStateFlow(WageBoardDefaults.allDefaultStructures)
    val wageStructures: StateFlow<List<WageStructureSpec>> = _wageStructures.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    private val coreWorkerFlow = combine(
        workerRepo.observeProfile(currentUserId),
        workerRepo.observeSalaryRecords(currentUserId),
        workerRepo.observeOvertimeRecords(currentUserId),
        workerRepo.observeOvertimeDateLocks(currentUserId),
        workerRepo.observeAttendanceRecords(currentUserId)
    ) { profile, salaries, ot, otLocks, att ->
        listOf(profile, salaries, ot, otLocks, att)
    }

    private val ledgerPart1Flow = combine(
        ledgerRepo.observeShops(currentUserId),
        ledgerRepo.observeShopTransactions(currentUserId),
        ledgerRepo.observeLoans(currentUserId),
        ledgerRepo.observeLoanTransactions(currentUserId)
    ) { shops, shopTx, loans, loanTx ->
        listOf(shops, shopTx, loans, loanTx)
    }

    private val ledgerPart2Flow = combine(
        ledgerRepo.observeIncomeRecords(currentUserId),
        ledgerRepo.observeExpenseRecords(currentUserId)
    ) { incomes, expenses ->
        incomes to expenses
    }

    @Suppress("UNCHECKED_CAST")
    val dataState: StateFlow<UiState<MainDataBundle>> = combine(
        coreWorkerFlow,
        ledgerPart1Flow,
        ledgerPart2Flow
    ) { core, l1, l2 ->
        val bundle = MainDataBundle(
            profile = core[0] as WorkerProfile?,
            salaryRecords = core[1] as List<SalaryRecord>,
            overtimeRecords = core[2] as List<OvertimeRecord>,
            overtimeLockedDates = core[3] as Set<String>,
            attendanceRecords = core[4] as List<AttendanceRecord>,
            shops = l1[0] as List<ShopAccount>,
            shopTransactions = l1[1] as List<ShopTransaction>,
            loans = l1[2] as List<PersonalLoan>,
            loanTransactions = l1[3] as List<LoanTransaction>,
            incomes = l2.first,
            expenses = l2.second
        )
        UiState.Success(bundle) as UiState<MainDataBundle>
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        emit(UiState.Error(root.localizedMessage ?: "তথ্য লোড করতে সমস্যা হয়েছে।"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    init {
        viewModelScope.launch {
            _wageStructures.value = workerRepo.fetchWageStructures()
        }
    }

    fun shiftMonth(delta: Int) {
        _selectedMonthKey.value = Formatters.shiftMonthKey(_selectedMonthKey.value, delta)
    }

    fun selectMonth(monthKey: String) {
        _selectedMonthKey.value = monthKey
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun computeDashboardSummary(bundle: MainDataBundle, monthKey: String): DashboardSummary {
        val profile = bundle.profile
        val effectiveProfile = profile ?: WorkerProfile()
        val hourlyOt = FinancialCalculators.calculateHourlyOtRate(
            basicSalary = effectiveProfile.basicSalary,
            dearnessOrInterimAllowance = effectiveProfile.dearnessAllowance
        )
        val monthOts = bundle.overtimeRecords.filter { it.monthKey == monthKey }
        val monthOtMinutes = monthOts.sumOf { it.totalMinutes }
        val monthOtEarnings = monthOts.sumOf { it.earnings }

        val savedSalary = bundle.salaryRecords.firstOrNull { it.monthKey == monthKey }
        // A saved salary record froze the OT earnings at save time. Swap that frozen OT for the
        // current month's OT so later OT additions/edits/deletions still reach the dashboard.
        val estimatedSalary = savedSalary?.let {
            FinancialCalculators.round2(
                max(0.0, it.estimatedNetSalary - it.otEarnings + monthOtEarnings)
            )
        } ?: FinancialCalculators.calculateEstimatedMonthlySalary(
                basicSalary = effectiveProfile.basicSalary,
                houseRentAllowance = effectiveProfile.houseRentAllowance,
                medicalAllowance = effectiveProfile.medicalAllowance,
                conveyanceAllowance = effectiveProfile.conveyanceAllowance,
                foodAllowance = effectiveProfile.foodAllowance,
                dearnessAllowance = effectiveProfile.dearnessAllowance,
                otherAllowance = effectiveProfile.otherAllowance,
                otEarnings = monthOtEarnings
            )

        val monthIncomesList = bundle.incomes.filter { it.monthKey == monthKey }
        val monthIncome = monthIncomesList.sumOf { it.amount }
        val monthExpense = bundle.expenses.filter { it.monthKey == monthKey }.sumOf { it.amount }
        val totalShopDue = bundle.shops.sumOf { it.currentBalance.coerceAtLeast(0.0) }
        val lentOut = bundle.loans.filter { it.loanType == LoanType.LENT.name }.sumOf { it.remainingAmount }
        val borrowedOut = bundle.loans.filter { it.loanType == LoanType.BORROWED.name }.sumOf { it.remainingAmount }

        val availableBalance = FinancialCalculators.calculateEstimatedAvailableBalance(
            estimatedSalary = estimatedSalary,
            monthIncomes = monthIncomesList,
            monthExpenseTotal = monthExpense
        )

        return DashboardSummary(
            selectedMonthKey = monthKey,
            profile = profile,
            profileExistsInDb = profile != null,
            hourlyOtRate = hourlyOt,
            monthOtMinutes = monthOtMinutes,
            monthOtEarnings = FinancialCalculators.round2(monthOtEarnings),
            estimatedMonthlySalary = estimatedSalary,
            confirmedPaidSalary = savedSalary?.paidAmount ?: 0.0,
            savedSalaryRecord = savedSalary,
            monthIncomeTotal = FinancialCalculators.round2(monthIncome),
            monthExpenseTotal = FinancialCalculators.round2(monthExpense),
            totalShopCreditDue = FinancialCalculators.round2(totalShopDue),
            totalMoneyLentOutstanding = FinancialCalculators.round2(lentOut),
            totalMoneyBorrowedOutstanding = FinancialCalculators.round2(borrowedOut),
            estimatedAvailableBalance = availableBalance
        )
    }

    // --- SETTINGS ---
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepo.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun updateReminderSettings(
        dailyOt: Boolean,
        salary: Boolean,
        shopDue: Boolean,
        loanDue: Boolean,
        showAmountsOnLockScreen: Boolean
    ) {
        viewModelScope.launch {
            settingsRepo.updateReminderSettings(dailyOt, salary, shopDue, loanDue, showAmountsOnLockScreen)
            _snackbarMessage.value = if (settings.value.language == AppLanguage.BN) {
                "রিমাইন্ডার সেটিংস সংরক্ষিত হয়েছে।"
            } else {
                "Reminder settings saved."
            }
        }
    }

    fun setAppLockPin(pin: String) {
        viewModelScope.launch {
            settingsRepo.setAppLockPin(pin)
            _snackbarMessage.value = if (pin.isBlank()) {
                if (settings.value.language == AppLanguage.BN) "অ্যাপ লক বন্ধ করা হয়েছে।" else "App lock disabled."
            } else {
                if (settings.value.language == AppLanguage.BN) "অ্যাপ লক পিন সেট করা হয়েছে।" else "App lock PIN enabled."
            }
        }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setBiometricUnlockEnabled(enabled) }
    }

    fun setAutoLockTimeout(seconds: Int) {
        viewModelScope.launch { settingsRepo.setAutoLockTimeout(seconds) }
    }

    fun setFontSizePreference(size: com.example.sromiksathi.core.datastore.FontSizePreference) {
        viewModelScope.launch { settingsRepo.setFontSizePreference(size) }
    }

    fun setFinancialPreferences(salaryPaymentDay: Int, monthStartDay: Int) {
        viewModelScope.launch { settingsRepo.setFinancialPreferences(salaryPaymentDay, monthStartDay) }
    }

    fun setNotificationDeliveryPreferences(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        viewModelScope.launch { settingsRepo.setNotificationDeliveryPreferences(soundEnabled, vibrationEnabled) }
    }

    fun saveEmergencyContact(name: String, relation: String, phone: String) {
        viewModelScope.launch {
            settingsRepo.saveEmergencyContact(name, relation, phone)
            settingsRepo.appendAccountActivity("Emergency contact updated")
            postMessage(if (settings.value.language == AppLanguage.BN) "জরুরি যোগাযোগের তথ্য সংরক্ষিত হয়েছে।" else "Emergency contact saved.")
        }
    }

    fun recordAccountActivity(event: String) {
        viewModelScope.launch { settingsRepo.appendAccountActivity(event) }
    }

    // --- MUTATIONS ---
    fun saveProfile(profile: WorkerProfile, existsInDb: Boolean) {
        viewModelScope.launch {
            workerRepo.saveProfile(profile, existsInDb)
                .onSuccess { _snackbarMessage.value = "প্রোফাইল সংরক্ষিত হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "সংরক্ষণ ব্যর্থ হয়েছে।" }
        }
    }

    fun saveSalaryRecord(record: SalaryRecord) {
        viewModelScope.launch {
            workerRepo.saveSalaryRecord(record)
                .onSuccess { _snackbarMessage.value = "মাসিক বেতন হিসাব সংরক্ষিত হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "সংরক্ষণ ব্যর্থ হয়েছে।" }
        }
    }

    fun saveOvertime(
        existingId: String,
        date: String,
        hours: Int,
        minutes: Int,
        profile: WorkerProfile?,
        notes: String
    ) {
        viewModelScope.launch {
            if (!Formatters.isValidDdMmYyyy(date)) {
                _snackbarMessage.value = "সঠিক তারিখ (DD-MM-YYYY) লিখুন।"
                return@launch
            }
            val totalMin = hours * 60 + minutes
            if (totalMin <= 0 || totalMin > 1440) {
                _snackbarMessage.value = "সঠিক ওভারটাইম সময় লিখুন (১ মিনিট - ২৪ ঘণ্টা)।"
                return@launch
            }
            // Only one overtime record is allowed for each calendar date.
            // Editing the existing record is allowed, but creating a second one is not.
            val currentData = (dataState.value as? UiState.Success)?.data
            val sameDateRecords = currentData?.overtimeRecords
                ?.filter { it.date == date && it.id != existingId }
                .orEmpty()
            val dateAlreadyLocked = date in (currentData?.overtimeLockedDates ?: emptySet()) &&
                currentData?.overtimeRecords?.any { it.id == existingId && it.date == date } != true
            if (sameDateRecords.isNotEmpty() || dateAlreadyLocked) {
                _snackbarMessage.value = "এই তারিখে ওভারটাইম ইতোমধ্যে সংরক্ষণ করা হয়েছে।"
                return@launch
            }
            val p = profile ?: WorkerProfile()
            // Editing an existing record keeps its original hourly rate so a later pay change
            // does not silently rewrite old earnings. New records use the current profile rate.
            val existingRate = if (existingId.isNotBlank()) {
                (dataState.value as? UiState.Success)?.data?.overtimeRecords
                    ?.firstOrNull { it.id == existingId }?.hourlyRate?.takeIf { it > 0.0 }
            } else null
            val rate = existingRate
                ?: FinancialCalculators.calculateHourlyOtRate(p.basicSalary, p.dearnessAllowance)
            val earnings = FinancialCalculators.calculateOtEarnings(totalMin, rate)
            val rec = OvertimeRecord(
                id = existingId,
                date = date,
                monthKey = Formatters.dateToMonthKey(date),
                hours = totalMin / 60,
                minutes = totalMin % 60,
                totalMinutes = totalMin,
                hourlyRate = FinancialCalculators.round2(rate),
                earnings = earnings,
                notes = notes
            )
            workerRepo.saveOvertime(rec)
                .onSuccess { _snackbarMessage.value = "ওভারটাইম সংরক্ষিত হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "সংরক্ষণ ব্যর্থ হয়েছে।" }
        }
    }

    fun deleteOvertime(id: String) {
        viewModelScope.launch {
            workerRepo.deleteOvertime(id)
                .onSuccess { _snackbarMessage.value = "ওভারটাইম মুছে ফেলা হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "মুছতে ব্যর্থ হয়েছে।" }
        }
    }

    fun saveAttendance(date: String, status: AttendanceStatus, notes: String) {
        viewModelScope.launch {
            workerRepo.saveAttendance(date, status, notes)
                .onSuccess { _snackbarMessage.value = "হাজিরা সংরক্ষিত হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "সংরক্ষণ ব্যর্থ হয়েছে।" }
        }
    }

    fun createShop(name: String, keeper: String, phone: String, address: String, opening: Double) {
        viewModelScope.launch {
            if (name.isBlank()) {
                _snackbarMessage.value = "দোকানের নাম লিখুন।"
                return@launch
            }
            ledgerRepo.createShop(name, keeper, phone, address, opening)
                .onSuccess { _snackbarMessage.value = "দোকান যুক্ত হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ব্যর্থ হয়েছে।" }
        }
    }

    fun updateShop(shop: ShopAccount, name: String, keeper: String, phone: String, address: String) {
        viewModelScope.launch {
            ledgerRepo.updateShop(shop, name, keeper, phone, address)
                .onSuccess { _snackbarMessage.value = "দোকানের তথ্য আপডেট হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "আপডেট ব্যর্থ হয়েছে।" }
        }
    }

    fun deleteShop(shopId: String) {
        viewModelScope.launch {
            ledgerRepo.deleteShop(shopId)
                .onSuccess { _snackbarMessage.value = "দোকান ও সব লেনদেন মুছে ফেলা হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ডিলিট ব্যর্থ হয়েছে।" }
        }
    }

    fun deleteShopTransaction(transaction: ShopTransaction) {
        viewModelScope.launch {
            ledgerRepo.deleteShopTransaction(transaction)
                .onSuccess { _snackbarMessage.value = "লেনদেন মুছে বাকি পুনরায় হিসাব করা হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ডিলিট ব্যর্থ হয়েছে।" }
        }
    }

    fun recordShopPurchase(
        shop: ShopAccount,
        date: String,
        product: String,
        qty: Double,
        unitPrice: Double,
        total: Double,
        paid: Double,
        notes: String
    ) {
        viewModelScope.launch {
            ledgerRepo.recordShopPurchase(shop, date, product, qty, unitPrice, total, paid, notes)
                .onSuccess { _snackbarMessage.value = "দোকানের বাকি হিসাব যুক্ত হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ব্যর্থ হয়েছে।" }
        }
    }

    fun recordShopPayment(shop: ShopAccount, date: String, paid: Double, notes: String) {
        viewModelScope.launch {
            ledgerRepo.recordShopPayment(shop, date, paid, notes)
                .onSuccess { _snackbarMessage.value = "দোকানের জমা পরিশোধ হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ব্যর্থ হয়েছে।" }
        }
    }

    fun createLoan(
        type: LoanType,
        personName: String,
        phone: String,
        principal: Double,
        explicitInterest: Double,
        loanDate: String,
        expectedReturnDate: String,
        notes: String
    ) {
        viewModelScope.launch {
            if (personName.isBlank() || principal <= 0.0) {
                _snackbarMessage.value = "নাম এবং সঠিক টাকার পরিমাণ লিখুন।"
                return@launch
            }
            ledgerRepo.createLoan(type, personName, phone, principal, explicitInterest, loanDate, expectedReturnDate, notes)
                .onSuccess { _snackbarMessage.value = "ধার-দেনা রেকর্ড সংরক্ষিত হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ব্যর্থ হয়েছে।" }
        }
    }

    fun recordLoanRepayment(loan: PersonalLoan, amount: Double, date: String, notes: String) {
        viewModelScope.launch {
            if (amount <= 0.0) return@launch
            ledgerRepo.recordLoanRepayment(loan, amount, date, notes)
                .onSuccess { _snackbarMessage.value = "পরিশোধ হিসাব যুক্ত হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ব্যর্থ হয়েছে।" }
        }
    }

    fun deleteLoan(loanId: String) {
        viewModelScope.launch {
            ledgerRepo.deleteLoan(loanId)
                .onSuccess { _snackbarMessage.value = "রেকর্ড মুছে ফেলা হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ব্যর্থ হয়েছে।" }
        }
    }

    fun saveIncome(id: String, category: IncomeCategory, title: String, amount: Double, date: String, notes: String) {
        viewModelScope.launch {
            if (title.isBlank() || amount <= 0.0) {
                _snackbarMessage.value = "বিবরণ ও সঠিক টাকার পরিমাণ দিন।"
                return@launch
            }
            ledgerRepo.saveIncome(id, category, title, amount, date, notes)
                .onSuccess { _snackbarMessage.value = "আয় সংরক্ষিত হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ব্যর্থ হয়েছে।" }
        }
    }

    fun deleteIncome(id: String) {
        viewModelScope.launch {
            ledgerRepo.deleteIncome(id)
                .onSuccess { _snackbarMessage.value = "আয় মুছে ফেলা হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ব্যর্থ হয়েছে।" }
        }
    }

    fun saveExpense(id: String, category: ExpenseCategory, title: String, amount: Double, date: String, notes: String) {
        viewModelScope.launch {
            if (title.isBlank() || amount <= 0.0) {
                _snackbarMessage.value = "বিবরণ ও সঠিক টাকার পরিমাণ দিন।"
                return@launch
            }
            ledgerRepo.saveExpense(id, category, title, amount, date, notes)
                .onSuccess { _snackbarMessage.value = "খরচ সংরক্ষিত হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ব্যর্থ হয়েছে।" }
        }
    }

    fun deleteExpense(id: String) {
        viewModelScope.launch {
            ledgerRepo.deleteExpense(id)
                .onSuccess { _snackbarMessage.value = "খরচ মুছে ফেলা হয়েছে।" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ব্যর্থ হয়েছে।" }
        }
    }

    fun generatePdf(
        context: Context,
        reportType: ReportType,
        bundle: MainDataBundle,
        onReady: (File) -> Unit
    ) {
        viewModelScope.launch {
            val monthKey = _selectedMonthKey.value
            val lang = settings.value.language
            val salaryRec = bundle.salaryRecords.firstOrNull { it.monthKey == monthKey }
                ?: run {
                    val summary = computeDashboardSummary(bundle, monthKey)
                    val p = bundle.profile ?: WorkerProfile()
                    SalaryRecord(
                        monthKey = monthKey,
                        effectiveDate = "01-${monthKey.split("-").reversed().joinToString("-")}",
                        structureYear = FinancialCalculators.inferWageStructureYear(monthKey),
                        grade = p.salaryGrade,
                        basicSalary = p.basicSalary,
                        houseRentAllowance = p.houseRentAllowance,
                        medicalAllowance = p.medicalAllowance,
                        conveyanceAllowance = p.conveyanceAllowance,
                        foodAllowance = p.foodAllowance,
                        dearnessAllowance = p.dearnessAllowance,
                        otherAllowance = p.otherAllowance,
                        otHours = summary.monthOtMinutes / 60.0,
                        otEarnings = summary.monthOtEarnings,
                        estimatedNetSalary = summary.estimatedMonthlySalary,
                        paymentStatus = PaymentStatus.ESTIMATED.name
                    )
                }
            val result = PdfReportGenerator.generateReportPdf(
                context = context,
                reportType = reportType,
                monthKey = monthKey,
                language = lang,
                profile = bundle.profile,
                salaryRecord = salaryRec,
                overtimeRecords = bundle.overtimeRecords,
                attendanceRecords = bundle.attendanceRecords,
                shops = bundle.shops,
                shopTransactions = bundle.shopTransactions,
                loans = bundle.loans,
                incomes = bundle.incomes,
                expenses = bundle.expenses
            )
            result.onSuccess { onReady(it) }
                .onFailure { _snackbarMessage.value = "পিডিএফ তৈরি করতে সমস্যা হয়েছে: ${it.localizedMessage}" }
        }
    }

    fun exportBackupJson(context: Context, onReady: (File) -> Unit) {
        viewModelScope.launch {
            backupRepo.exportAllUserDataJson(context)
                .onSuccess { onReady(it) }
                .onFailure { _snackbarMessage.value = "ব্যাকআপ তৈরি করতে ব্যর্থ হয়েছে।" }
        }
    }

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            backupRepo.restoreUserDataFromJson(jsonText)
                .onSuccess { sum ->
                    _snackbarMessage.value = if (settings.value.language == AppLanguage.BN) {
                        "ব্যাকআপ পুনরুদ্ধার সম্পন্ন: নতুন ${sum.restoredCount}টি, আপডেট ${sum.updatedCount}টি।"
                    } else {
                        "Backup restored: ${sum.restoredCount} added, ${sum.updatedCount} updated."
                    }
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "ব্যাকআপ পুনরুদ্ধার ব্যর্থ হয়েছে।"
                }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            backupRepo.deleteAllUserDataAndAccount()
                .onSuccess {
                    _snackbarMessage.value = "আপনার অ্যাকাউন্ট ও সকল তথ্য মুছে ফেলা হয়েছে।"
                    onDeleted()
                }
                .onFailure {
                    _snackbarMessage.value = "অ্যাকাউন্ট মুছতে পুনরায় লগইন প্রয়োজন হতে পারে: ${it.localizedMessage}"
                }
        }
    }
}
