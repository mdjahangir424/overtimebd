package com.example.sromiksathi.core.util

import com.example.sromiksathi.data.model.IncomeCategory
import com.example.sromiksathi.data.model.IncomeRecord
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.max

data class WageGradeSpec(
    val gradeCode: String,
    val titleBn: String,
    val titleEn: String,
    val announcedGross: Double,
    val noteBn: String,
    val noteEn: String,
    val basic: Double = 0.0,
    val houseRent: Double = 0.0,
    val medical: Double = 0.0,
    val conveyance: Double = 0.0,
    val food: Double = 0.0
)

data class WageStructureSpec(
    val id: String,
    val yearLabel: String,
    val announcedDate: String,
    val effectiveDate: String,
    val verificationStatus: String,
    val statusLabelBn: String,
    val statusLabelEn: String,
    val grades: List<WageGradeSpec>
)

object WageBoardDefaults {
    // Final gazette issued 29 December 2026, effective 1 December 2026
    val structure2026 = WageStructureSpec(
        id = "rmg_2026",
        yearLabel = "2026",
        announcedDate = "29-12-2026",
        effectiveDate = "01-12-2026",
        verificationStatus = "OFFICIAL_GAZETTE",
        statusLabelBn = "সরকারি গেজেট অনুযায়ী (কার্যকর ০১-১২-২০২৬)",
        statusLabelEn = "Official gazette (effective 01-12-2026)",
        grades = listOf(
            WageGradeSpec("Grade 1", "গ্রেড ১", "Grade 1", 21500.0, "গেজেট অনুযায়ী ন্যূনতম মজুরি", "Gazetted minimum wage", 12180.0, 6090.0, 1000.0, 730.0, 1500.0),
            WageGradeSpec("Grade 2", "গ্রেড ২", "Grade 2", 20000.0, "গেজেট অনুযায়ী ন্যূনতম মজুরি", "Gazetted minimum wage", 11180.0, 5590.0, 1000.0, 730.0, 1500.0),
            WageGradeSpec("Grade 3", "গ্রেড ৩", "Grade 3", 19202.0, "গেজেট অনুযায়ী ন্যূনতম মজুরি", "Gazetted minimum wage", 10648.0, 5324.0, 1000.0, 730.0, 1500.0),
            WageGradeSpec("Grade 4", "গ্রেড ৪", "Grade 4", 17000.0, "গেজেট অনুযায়ী ন্যূনতম মজুরি", "Gazetted minimum wage", 9180.0, 4590.0, 1000.0, 730.0, 1500.0)
        )
    )

    // Historical 2023 Minimum Wage Structure (effective 1 December 2023) for historical comparison
    val structure2023 = WageStructureSpec(
        id = "rmg_2023",
        yearLabel = "2023",
        announcedDate = "07-11-2023",
        effectiveDate = "01-12-2023",
        verificationStatus = "HISTORICAL_GAZETTE",
        statusLabelBn = "পূর্ববর্তী ২০২৩ মজুরি কাঠামো (ঐতিহাসিক)",
        statusLabelEn = "Previous 2023 Salary Structure (Historical)",
        grades = listOf(
            WageGradeSpec("Grade 1", "গ্রেড ১", "Grade 1", 14750.0, "২০২৩ কাঠামোর মোট মজুরি", "2023 historical minimum gross"),
            WageGradeSpec("Grade 2", "গ্রেড ২", "Grade 2", 14150.0, "২০২৩ কাঠামোর মোট মজুরি", "2023 historical minimum gross"),
            WageGradeSpec("Grade 3", "গ্রেড ৩", "Grade 3", 13550.0, "২০২৩ কাঠামোর মোট মজুরি", "2023 historical minimum gross"),
            WageGradeSpec("Grade 4", "গ্রেড ৪", "Grade 4", 12500.0, "২০২৩ কাঠামোর মোট মজুরি", "2023 historical minimum gross")
        )
    )

    val allDefaultStructures = listOf(structure2026, structure2023)
}

object FinancialCalculators {
    const val LABOUR_ACT_MONTHLY_HOURS = 208.0
    const val LABOUR_ACT_OT_MULTIPLIER = 2.0
    const val MAX_MONETARY_VALUE = 100_000_000.0

    fun sanitizeNonNegative(value: Double, maxLimit: Double = MAX_MONETARY_VALUE): Double {
        if (!value.isFinite()) return 0.0
        return value.coerceIn(0.0, maxLimit)
    }

    /**
     * Infers which RMG Wage Board timeline applies to a monthKey ("YYYY-MM")
     * without inventing Basic/Allowance splits:
     * - 2026-12 and later -> "2026" (gazetted, effective 01-12-2026)
     * - Before 2026-12 -> "2023" (historical 2023 structure)
     */
    fun inferWageStructureYear(monthKey: String): String {
        return if (Regex("""^\d{4}-(0[1-9]|1[0-2])$""").matches(monthKey) && monthKey >= "2026-12") {
            "2026"
        } else {
            "2023"
        }
    }

    /**
     * Bangladesh Labour Act Overtime Formula:
     * Hourly OT Rate = (Basic Salary + Applicable Dearness Allowance + Applicable Ad-hoc/Interim Wage) / 208 * 2
     * House rent, medical, conveyance, and food allowances are excluded unless legally applicable.
     */
    fun calculateHourlyOtRate(
        basicSalary: Double,
        dearnessOrInterimAllowance: Double = 0.0
    ): Double {
        val otBase = sanitizeNonNegative(basicSalary) + sanitizeNonNegative(dearnessOrInterimAllowance)
        if (otBase <= 0.0) return 0.0
        return (otBase / LABOUR_ACT_MONTHLY_HOURS) * LABOUR_ACT_OT_MULTIPLIER
    }

    fun calculateOtEarnings(
        totalMinutes: Int,
        hourlyRate: Double
    ): Double {
        if (totalMinutes <= 0 || !hourlyRate.isFinite() || hourlyRate <= 0.0) return 0.0
        val safeMinutes = totalMinutes.coerceIn(0, 24 * 60 * 31)
        val safeRate = sanitizeNonNegative(hourlyRate)
        val hours = safeMinutes / 60.0
        return round2(hours * safeRate).coerceAtMost(MAX_MONETARY_VALUE)
    }

    /**
     * Estimated Monthly Salary =
     * Basic Salary + Applicable Allowances + Calculated OT + Applicable Bonus - Recorded Deductions
     */
    fun calculateEstimatedMonthlySalary(
        basicSalary: Double,
        houseRentAllowance: Double,
        medicalAllowance: Double,
        conveyanceAllowance: Double,
        foodAllowance: Double,
        dearnessAllowance: Double,
        otherAllowance: Double,
        otEarnings: Double,
        bonus: Double = 0.0,
        deductions: Double = 0.0
    ): Double {
        val gross = sanitizeNonNegative(basicSalary) +
            sanitizeNonNegative(houseRentAllowance) +
            sanitizeNonNegative(medicalAllowance) +
            sanitizeNonNegative(conveyanceAllowance) +
            sanitizeNonNegative(foodAllowance) +
            sanitizeNonNegative(dearnessAllowance) +
            sanitizeNonNegative(otherAllowance) +
            sanitizeNonNegative(otEarnings) +
            sanitizeNonNegative(bonus) -
            sanitizeNonNegative(deductions)
        return round2(max(0.0, gross)).coerceAtMost(MAX_MONETARY_VALUE)
    }

    /**
     * Shop credit purchase delta: totalPurchase - min(paidAtPurchase, totalPurchase).
     * Never allows purchase overpayment to drive shop credit negative.
     * Note: Later payment transactions reduce currentBalance without counting as a second expense.
     */
    fun calculateShopPurchaseDelta(totalAmount: Double, paidAmount: Double): Double {
        val safeTotal = round2(sanitizeNonNegative(totalAmount))
        val safePaid = round2(sanitizeNonNegative(paidAmount)).coerceAtMost(safeTotal)
        return round2(max(0.0, safeTotal - safePaid))
    }

    fun calculateNextShopBalance(currentBalance: Double, delta: Double): Double {
        val safeCurrent = sanitizeNonNegative(currentBalance)
        val safeDelta = if (delta.isFinite()) delta.coerceIn(-MAX_MONETARY_VALUE, MAX_MONETARY_VALUE) else 0.0
        return round2(max(0.0, safeCurrent + safeDelta)).coerceAtMost(MAX_MONETARY_VALUE)
    }

    /**
     * Caps shop credit repayment at currentBalance so shop balance never drops below zero
     * and the recorded transaction amount matches the actual balance reduction.
     * Returns (effectivePayment, remainingDelta, nextBalance).
     */
    fun calculateCappedShopPayment(
        currentBalance: Double,
        requestedPayment: Double
    ): Triple<Double, Double, Double> {
        val safeBalance = round2(sanitizeNonNegative(currentBalance))
        val safeRequested = round2(sanitizeNonNegative(requestedPayment))
        val effectivePay = round2(safeRequested.coerceAtMost(safeBalance))
        val delta = if (effectivePay > 0.0) -effectivePay else 0.0
        val nextBalance = round2(max(0.0, safeBalance - effectivePay))
        return Triple(effectivePay, delta, nextBalance)
    }

    /**
     * Calculates the exact portion of a requested loan repayment that applies against remaining due,
     * ensuring loan_transactions.amount matches the actual reduction in remainingAmount.
     */
    fun calculateCappedLoanRepayment(
        principalAmount: Double,
        explicitInterestAmount: Double,
        previousRepaid: Double,
        requestedRepayment: Double
    ): Double {
        val totalDue = round2(sanitizeNonNegative(principalAmount) + sanitizeNonNegative(explicitInterestAmount))
        val safePrev = round2(sanitizeNonNegative(previousRepaid)).coerceAtMost(totalDue)
        val remaining = round2(max(0.0, totalDue - safePrev))
        val safeRequested = round2(sanitizeNonNegative(requestedRepayment))
        return round2(safeRequested.coerceAtMost(remaining))
    }

    /**
     * Personal loan repayment update. Never adds interest automatically; uses explicit interestAmount.
     */
    fun calculateLoanUpdate(
        principalAmount: Double,
        explicitInterestAmount: Double,
        previousRepaid: Double,
        newRepayment: Double
    ): Triple<Double, Double, String> {
        val totalDue = round2(sanitizeNonNegative(principalAmount) + sanitizeNonNegative(explicitInterestAmount))
        val safePrev = round2(sanitizeNonNegative(previousRepaid))
        val safeNew = round2(sanitizeNonNegative(newRepayment))
        val totalRepaid = round2((safePrev + safeNew).coerceAtMost(totalDue))
        val remaining = round2(max(0.0, totalDue - totalRepaid))
        val status = when {
            remaining <= 0.0 -> "SETTLED"
            totalRepaid > 0.0 -> "PARTIAL"
            else -> "OPEN"
        }
        return Triple(totalRepaid, remaining, status)
    }

    /**
     * Computes monthly available balance without double-counting salary/OT or discarding salary
     * when a minor BONUS/OTHER income entry is added:
     * - If an explicit SALARY row exists in monthIncomes, total recorded monthIncomes is the cashflow base.
     * - Otherwise, estimatedSalary (which already includes basic + allowances + OT) is combined with
     *   non-overlapping BONUS/OTHER income entries.
     */
    fun calculateEstimatedAvailableBalance(
        estimatedSalary: Double,
        monthIncomes: List<IncomeRecord>,
        monthExpenseTotal: Double
    ): Double {
        val hasLoggedSalary = monthIncomes.any { it.category == IncomeCategory.SALARY.name }
        val baseIncome = if (hasLoggedSalary) {
            monthIncomes.sumOf { sanitizeNonNegative(it.amount) }
        } else {
            val nonOverlappingExtras = monthIncomes
                .filter { it.category == IncomeCategory.BONUS.name || it.category == IncomeCategory.OTHER.name }
                .sumOf { sanitizeNonNegative(it.amount) }
            sanitizeNonNegative(estimatedSalary) + nonOverlappingExtras
        }
        return round2(baseIncome - sanitizeNonNegative(monthExpenseTotal))
    }

    fun round2(value: Double): Double {
        if (!value.isFinite()) return 0.0
        val clamped = value.coerceIn(-MAX_MONETARY_VALUE * 10, MAX_MONETARY_VALUE * 10)
        return BigDecimal.valueOf(clamped)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()
    }
}
