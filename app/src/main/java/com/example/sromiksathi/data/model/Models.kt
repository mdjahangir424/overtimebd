package com.example.sromiksathi.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class AttendanceStatus(val labelBn: String, val labelEn: String) {
    PRESENT("উপস্থিত", "Present"),
    ABSENT("অনুপস্থিত", "Absent"),
    WEEKLY_HOLIDAY("সাপ্তাহিক ছুটি", "Weekly Holiday"),
    FESTIVAL_HOLIDAY("উৎসব ছুটি", "Festival Holiday"),
    LEAVE("ছুটি", "Leave");

    companion object {
        fun safeValueOf(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class PaymentStatus(val labelBn: String, val labelEn: String) {
    ESTIMATED("আনুমানিক", "Estimated"),
    UNPAID("বকেয়া", "Unpaid"),
    PARTIAL("আংশিক পরিশোধিত", "Partially Paid"),
    PAID("পরিশোধিত", "Paid");

    companion object {
        fun safeValueOf(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: ESTIMATED
    }
}

enum class ShopTxType(val labelBn: String, val labelEn: String) {
    PURCHASE("বাকি ক্রয়", "Credit Purchase"),
    PAYMENT("জমা / পরিশোধ", "Payment");

    companion object {
        fun safeValueOf(raw: String?): ShopTxType =
            entries.firstOrNull { it.name == raw } ?: PURCHASE
    }
}

enum class LoanType(val labelBn: String, val labelEn: String) {
    LENT("ধার দিয়েছি", "Money Lent"),
    BORROWED("ধার নিয়েছি", "Money Borrowed");

    companion object {
        fun safeValueOf(raw: String?): LoanType =
            entries.firstOrNull { it.name == raw } ?: LENT
    }
}

enum class LoanStatus(val labelBn: String, val labelEn: String) {
    OPEN("বাকি আছে", "Open"),
    PARTIAL("আংশিক পরিশোধ", "Partial"),
    SETTLED("পরিশোধিত", "Settled");

    companion object {
        fun safeValueOf(raw: String?): LoanStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class IncomeCategory(val labelBn: String, val labelEn: String) {
    SALARY("মাসিক বেতন", "Monthly Salary"),
    OVERTIME("ওভারটাইম আয়", "Overtime Income"),
    BONUS("বোনাস", "Bonus"),
    OTHER("অন্যান্য আয়", "Other Income");

    companion object {
        fun safeValueOf(raw: String?): IncomeCategory =
            entries.firstOrNull { it.name == raw } ?: SALARY
    }
}

enum class ExpenseCategory(val labelBn: String, val labelEn: String) {
    FOOD("খাবার ও বাজার", "Food"),
    RENT("বাড়ি ভাড়া", "House Rent"),
    TRANSPORT("যাতায়াত", "Transportation"),
    FAMILY("পরিবার খরচ", "Family Expenses"),
    SHOPPING("কেনাকাটা", "Shopping"),
    MEDICAL("চিকিৎসা", "Medical"),
    EDUCATION("শিক্ষা", "Education"),
    MOBILE("মোবাইল রিচার্জ", "Mobile Recharge"),
    OTHER("অন্যান্য খরচ", "Other Expenses");

    companion object {
        fun safeValueOf(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class WorkerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phoneNumber: String = "",
    val factoryName: String = "",
    val factoryLocation: String = "",
    val designation: String = "",
    val employeeId: String = "",
    val joiningDate: String = "",
    val salaryGrade: String = "Grade 4",
    val basicSalary: Double = 8000.0,
    val houseRentAllowance: Double = 4000.0,
    val medicalAllowance: Double = 750.0,
    val conveyanceAllowance: Double = 450.0,
    val foodAllowance: Double = 1250.0,
    val dearnessAllowance: Double = 0.0,
    val otherAllowance: Double = 0.0,
    val dailyOtLimitHours: Double = 2.0,
    val monthlyOtLimitHours: Double = 48.0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SalaryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val effectiveDate: String = "",
    val structureYear: String = "2026",
    val grade: String = "Grade 4",
    val basicSalary: Double = 0.0,
    val houseRentAllowance: Double = 0.0,
    val medicalAllowance: Double = 0.0,
    val conveyanceAllowance: Double = 0.0,
    val foodAllowance: Double = 0.0,
    val dearnessAllowance: Double = 0.0,
    val otherAllowance: Double = 0.0,
    val otHours: Double = 0.0,
    val otEarnings: Double = 0.0,
    val bonus: Double = 0.0,
    val deductions: Double = 0.0,
    val estimatedNetSalary: Double = 0.0,
    val actualSlipSalary: Double = 0.0,
    val paidAmount: Double = 0.0,
    val paymentStatus: String = PaymentStatus.ESTIMATED.name,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OvertimeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val monthKey: String = "",
    val hours: Int = 0,
    val minutes: Int = 0,
    val totalMinutes: Int = 0,
    val hourlyRate: Double = 0.0,
    val earnings: Double = 0.0,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val monthKey: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "",
    val shopkeeperName: String = "",
    val phoneNumber: String = "",
    val address: String = "",
    val openingBalance: Double = 0.0,
    val currentBalance: Double = 0.0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val txType: String = ShopTxType.PURCHASE.name,
    val date: String = "",
    val monthKey: String = "",
    val productName: String = "",
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingDelta: Double = 0.0,
    val notes: String = "",
    val auditTrail: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PersonalLoan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val loanType: String = LoanType.LENT.name,
    val personName: String = "",
    val phoneNumber: String = "",
    val principalAmount: Double = 0.0,
    val interestAmount: Double = 0.0,
    val repaidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val loanDate: String = "",
    val expectedReturnDate: String = "",
    val status: String = LoanStatus.OPEN.name,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoanTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val loanId: String = "",
    val loanType: String = LoanType.LENT.name,
    val personName: String = "",
    val amount: Double = 0.0,
    val date: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IncomeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = IncomeCategory.SALARY.name,
    val title: String = "",
    val amount: Double = 0.0,
    val date: String = "",
    val monthKey: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = ExpenseCategory.FOOD.name,
    val title: String = "",
    val amount: Double = 0.0,
    val date: String = "",
    val monthKey: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
