package com.example

import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.core.util.FinancialCalculators
import com.example.sromiksathi.core.util.WageBoardDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialCalculatorsTest {

    @Test
    fun `overtime hourly rate and 30 hours earnings match Bangladesh Labour Act example`() {
        // Example from spec: Basic = 8,000, Additional = 0 -> Hourly OT ~= 76.92, 30h OT ~= 2,307.69
        val hourlyRate = FinancialCalculators.calculateHourlyOtRate(basicSalary = 8000.0, dearnessOrInterimAllowance = 0.0)
        assertEquals(76.9230769, hourlyRate, 0.001)

        val thirtyHoursEarnings = FinancialCalculators.calculateOtEarnings(totalMinutes = 30 * 60, hourlyRate = hourlyRate)
        assertEquals(2307.69, thirtyHoursEarnings, 0.01)
    }

    @Test
    fun `overtime formula includes dearness allowance but excludes house rent and medical`() {
        val hourly = FinancialCalculators.calculateHourlyOtRate(basicSalary = 8000.0, dearnessOrInterimAllowance = 2400.0)
        // (8000 + 2400) / 208 * 2 = 100.0
        assertEquals(100.0, hourly, 0.001)
    }

    @Test
    fun `estimated monthly salary formula computes net correctly`() {
        val net = FinancialCalculators.calculateEstimatedMonthlySalary(
            basicSalary = 8000.0,
            houseRentAllowance = 4000.0,
            medicalAllowance = 750.0,
            conveyanceAllowance = 450.0,
            foodAllowance = 1250.0,
            dearnessAllowance = 0.0,
            otherAllowance = 0.0,
            otEarnings = 2307.69,
            bonus = 1000.0,
            deductions = 250.0
        )
        assertEquals(17507.69, net, 0.01)
    }

    @Test
    fun `shop credit purchase delta and balance follow Rahim Store example`() {
        val delta = FinancialCalculators.calculateShopPurchaseDelta(totalAmount = 500.0, paidAmount = 100.0)
        assertEquals(400.0, delta, 0.001)
        val newBalance = FinancialCalculators.calculateNextShopBalance(currentBalance = 200.0, delta = delta)
        assertEquals(600.0, newBalance, 0.001)
    }

    @Test
    fun `personal loan update supports partial repayment without automatic interest`() {
        val (repaid, remaining, status) = FinancialCalculators.calculateLoanUpdate(
            principalAmount = 2000.0,
            explicitInterestAmount = 0.0,
            previousRepaid = 500.0,
            newRepayment = 700.0
        )
        assertEquals(1200.0, repaid, 0.001)
        assertEquals(800.0, remaining, 0.001)
        assertEquals("PARTIAL", status)
    }

    @Test
    fun `2026 wage board announced gross figures match spec`() {
        val g = WageBoardDefaults.structure2026.grades.associateBy { it.gradeCode }
        assertEquals(21500.0, g["Grade 1"]!!.announcedGross, 0.01)
        assertEquals(20000.0, g["Grade 2"]!!.announcedGross, 0.01)
        assertEquals(19200.0, g["Grade 3"]!!.announcedGross, 0.01)
        assertEquals(17000.0, g["Grade 4"]!!.announcedGross, 0.01)
        assertEquals("01-12-2026", WageBoardDefaults.structure2026.effectiveDate)
    }

    @Test
    fun `date and taka formatting use DD-MM-YYYY and Bengali digits`() {
        assertTrue(Formatters.isValidDdMmYyyy("25-11-2026"))
        assertEquals("2026-11", Formatters.dateToMonthKey("25-11-2026"))
        assertEquals("৳৮,০০০", Formatters.formatTaka(8000.0, AppLanguage.BN))
        assertEquals("2026-11-25", Formatters.dateToDocId("25-11-2026"))
        assertEquals(false, Formatters.isValidDdMmYyyy("31-02-2026"))
        assertEquals(false, Formatters.isValidDdMmYyyy("2026-11-25"))
        assertEquals("12500.5", Formatters.formatEditableDecimal(12500.50))
        assertEquals("8000", Formatters.formatEditableDecimal(8000.0))
    }

    @Test
    fun `half up rounding and extreme or invalid numeric inputs are safe`() {
        assertEquals(1.01, FinancialCalculators.round2(1.005), 0.0001)
        assertEquals(2.68, FinancialCalculators.round2(2.675), 0.0001)
        assertEquals(0.0, FinancialCalculators.round2(Double.NaN), 0.0001)
        assertEquals(0.0, FinancialCalculators.round2(Double.POSITIVE_INFINITY), 0.0001)
        assertEquals(0.0, FinancialCalculators.calculateHourlyOtRate(-5000.0, Double.NaN), 0.0001)
        assertEquals(0.0, FinancialCalculators.calculateOtEarnings(-30, 100.0), 0.0001)

        val capped = FinancialCalculators.calculateEstimatedMonthlySalary(
            basicSalary = 1e15,
            houseRentAllowance = 1e15,
            medicalAllowance = 0.0,
            conveyanceAllowance = 0.0,
            foodAllowance = 0.0,
            dearnessAllowance = 0.0,
            otherAllowance = 0.0,
            otEarnings = 0.0
        )
        assertEquals(FinancialCalculators.MAX_MONETARY_VALUE, capped, 0.01)
    }

    @Test
    fun `shop overpayment on purchase and payment never produces negative balance`() {
        // Paid more than purchase price should yield 0 credit delta, never negative
        val delta = FinancialCalculators.calculateShopPurchaseDelta(totalAmount = 500.0, paidAmount = 700.0)
        assertEquals(0.0, delta, 0.001)

        // Payment larger than current balance caps effective payment & transaction amount at currentBalance
        val (effectivePay, remDelta, nextBal) = FinancialCalculators.calculateCappedShopPayment(
            currentBalance = 350.50,
            requestedPayment = 500.0
        )
        assertEquals(350.50, effectivePay, 0.001)
        assertEquals(-350.50, remDelta, 0.001)
        assertEquals(0.0, nextBal, 0.001)
    }

    @Test
    fun `loan overpayment caps transaction amount and transitions cleanly to SETTLED`() {
        val cappedRepay = FinancialCalculators.calculateCappedLoanRepayment(
            principalAmount = 1000.0,
            explicitInterestAmount = 0.0,
            previousRepaid = 600.0,
            requestedRepayment = 700.0
        )
        assertEquals(400.0, cappedRepay, 0.001)

        val (repaid, remaining, status) = FinancialCalculators.calculateLoanUpdate(
            principalAmount = 1000.0,
            explicitInterestAmount = 0.0,
            previousRepaid = 600.0,
            newRepayment = cappedRepay
        )
        assertEquals(1000.0, repaid, 0.001)
        assertEquals(0.0, remaining, 0.001)
        assertEquals("SETTLED", status)
    }

    @Test
    fun `estimated available balance avoids double counting salary and keeps bonus additive`() {
        val bonusRecord = com.example.sromiksathi.data.model.IncomeRecord(
            id = "i1",
            category = com.example.sromiksathi.data.model.IncomeCategory.BONUS.name,
            title = "Attendance Bonus",
            amount = 750.0,
            date = "25-11-2026",
            monthKey = "2026-11"
        )
        // Without explicit SALARY log: estimatedSalary (17000) + BONUS (750) - expenses (5000) = 12750
        val withoutSalaryLog = FinancialCalculators.calculateEstimatedAvailableBalance(
            estimatedSalary = 17000.0,
            monthIncomes = listOf(bonusRecord),
            monthExpenseTotal = 5000.0
        )
        assertEquals(12750.0, withoutSalaryLog, 0.01)

        // With explicit SALARY log: uses logged cashflow (17200 + 750) - expenses (5000) = 12950 without doubling
        val salaryRecord = com.example.sromiksathi.data.model.IncomeRecord(
            id = "i2",
            category = com.example.sromiksathi.data.model.IncomeCategory.SALARY.name,
            title = "Monthly Salary",
            amount = 17200.0,
            date = "28-11-2026",
            monthKey = "2026-11"
        )
        val withSalaryLog = FinancialCalculators.calculateEstimatedAvailableBalance(
            estimatedSalary = 17000.0,
            monthIncomes = listOf(salaryRecord, bonusRecord),
            monthExpenseTotal = 5000.0
        )
        assertEquals(12950.0, withSalaryLog, 0.01)
    }

    @Test
    fun `wage structure year stays 2023 before December 2026 and preserves verification flag`() {
        assertEquals("2023", FinancialCalculators.inferWageStructureYear("2026-11"))
        assertEquals("2023", FinancialCalculators.inferWageStructureYear("2024-05"))
        assertEquals("2026", FinancialCalculators.inferWageStructureYear("2026-12"))
        assertEquals("2026", FinancialCalculators.inferWageStructureYear("2027-01"))
        assertEquals("ANNOUNCED_PENDING_VERIFICATION", WageBoardDefaults.structure2026.verificationStatus)
        assertEquals("HISTORICAL_GAZETTE", WageBoardDefaults.structure2023.verificationStatus)
    }
}

