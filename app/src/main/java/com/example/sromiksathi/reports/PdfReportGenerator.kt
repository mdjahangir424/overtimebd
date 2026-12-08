package com.example.sromiksathi.reports

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.sromiksathi.core.localization.AppLanguage
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.data.model.AttendanceRecord
import com.example.sromiksathi.data.model.AttendanceStatus
import com.example.sromiksathi.data.model.ExpenseCategory
import com.example.sromiksathi.data.model.ExpenseRecord
import com.example.sromiksathi.data.model.IncomeCategory
import com.example.sromiksathi.data.model.IncomeRecord
import com.example.sromiksathi.data.model.LoanStatus
import com.example.sromiksathi.data.model.LoanType
import com.example.sromiksathi.data.model.OvertimeRecord
import com.example.sromiksathi.data.model.PaymentStatus
import com.example.sromiksathi.data.model.PersonalLoan
import com.example.sromiksathi.data.model.SalaryRecord
import com.example.sromiksathi.data.model.ShopAccount
import com.example.sromiksathi.data.model.ShopTransaction
import com.example.sromiksathi.data.model.ShopTxType
import com.example.sromiksathi.data.model.WorkerProfile
import java.io.File
import java.io.FileOutputStream

enum class ReportType(val titleBn: String, val titleEn: String) {
    MONTHLY_SALARY("মাসিক বেতন রিপোর্ট", "Monthly Salary Report"),
    DAILY_OVERTIME("দৈনিক ওভারটাইম রিপোর্ট", "Daily Overtime Report"),
    ATTENDANCE("হাজিরা রিপোর্ট", "Attendance Report"),
    SHOP_CREDIT("দোকানের বাকি বিবরণী", "Shop Credit Statement"),
    MONEY_LENT("ধার দেওয়া (পাওনা) বিবরণী", "Money Lent Statement"),
    MONEY_BORROWED("ধার নেওয়া (দেনা) বিবরণী", "Money Borrowed Statement"),
    INCOME_EXPENSE("মাসিক আয় ও ব্যয় রিপোর্ট", "Monthly Income & Expense Report")
}

object PdfReportGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val PRIMARY = "#2563EB"
    private const val PRIMARY_DARK = "#1B3FA8"
    private const val TINT = "#EEF4FF"
    private const val LINE = "#E2E8F0"
    private const val INK = "#111827"
    private const val MUTED = "#5B6678"

    fun generateReportPdf(
        context: Context,
        reportType: ReportType,
        monthKey: String,
        language: AppLanguage,
        profile: WorkerProfile?,
        salaryRecord: SalaryRecord?,
        overtimeRecords: List<OvertimeRecord>,
        attendanceRecords: List<AttendanceRecord>,
        shops: List<ShopAccount>,
        shopTransactions: List<ShopTransaction>,
        loans: List<PersonalLoan>,
        incomes: List<IncomeRecord>,
        expenses: List<ExpenseRecord>
    ): Result<File> {
        return try {
            val bengaliTypeface: Typeface =
                ResourcesCompat.getFont(context, R.font.noto_sans_bengali) ?: Typeface.DEFAULT

            val pdf = PdfDocument()
            try {
                var pageNumber = 1
                var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                var page = pdf.startPage(pageInfo)
                var canvas = page.canvas

                val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, PAGE_WIDTH.toFloat(), 96f,
                        Color.parseColor("#4B8DFF"),
                        Color.parseColor(PRIMARY_DARK),
                        Shader.TileMode.CLAMP
                    )
                }
                val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(TINT) }
                val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(PRIMARY) }
                val dividerPaint = Paint().apply {
                    color = Color.parseColor(LINE)
                    strokeWidth = 1f,
                    style = Paint.Style.STROKE
                }
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 18f
                    typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
                }
                val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#EEF4FF")
                    textSize = 11f
                    typeface = bengaliTypeface
                }
                val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor(PRIMARY)
                    textSize = 13f
                    typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
                }
                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor(INK)
                    textSize = 11f
                    typeface = bengaliTypeface
                }
                val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor(INK)
                    textSize = 11.5f
                    typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
                }
                val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor(MUTED)
                    textSize = 9.5f
                    typeface = bengaliTypeface
                }

                val isBn = language == AppLanguage.BN

                // Draw the same blue-gradient brand header used by the Overtime BD website.
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, headerBgPaint)
                headerBgPaint.shader = null
                val reportTitle = if (isBn) reportType.titleBn else reportType.titleEn
                val appTitle = if (isBn) "Overtime BD — আর্থিক প্রতিবেদন" else "Overtime BD — Financial Report"
                canvas.drawText(appTitle, MARGIN, 34f, titlePaint)
                canvas.drawText(reportTitle, MARGIN, 58f, subHeaderPaint)
                val workerName = profile?.fullName?.ifBlank { if (isBn) "শ্রমিক" else "Worker" } ?: if (isBn) "শ্রমিক" else "Worker"
                val periodLabel = Formatters.formatMonthLabel(monthKey, language)
                val generatedLabel = Formatters.todayDateStr()
                canvas.drawText(
                    if (isBn) {
                        "নাম: $workerName | সময়কাল: $periodLabel | তারিখ: $generatedLabel"
                    } else {
                        "Worker: $workerName | Period: $periodLabel | Date: $generatedLabel"
                    },
                    MARGIN,
                    80f,
                    subHeaderPaint
                )

                var y = 118f
                val contentWidth = (PAGE_WIDTH - MARGIN * 2).toInt()

                fun ensureSpace(needed: Float) {
                    if (y + needed > PAGE_HEIGHT - 54f) {
                        canvas.drawText(
                            (if (isBn) "Overtime BD | পৃষ্ঠা ${Formatters.toBanglaDigits(pageNumber.toString())}" else "Overtime BD | Page $pageNumber"),
                            MARGIN,
                            PAGE_HEIGHT - 24f,
                            mutedPaint
                        )
                        pdf.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                        page = pdf.startPage(pageInfo)
                        canvas = page.canvas
                        headerBgPaint.shader = LinearGradient(
                            0f, 0f, PAGE_WIDTH.toFloat(), 54f,
                            Color.parseColor("#4B8DFF"),
                            Color.parseColor(PRIMARY_DARK),
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 54f, headerBgPaint)
                        headerBgPaint.shader = null
                        canvas.drawText(
                            if (isBn) "Overtime BD — ${reportType.titleBn}" else "Overtime BD — ${reportType.titleEn}",
                            MARGIN, 32f, titlePaint
                        )
                        y = 72f
                    }
                }

                fun drawWrappedLine(text: String, paint: TextPaint = bodyPaint, extraSpacing: Float = 6f) {
                    val layout = StaticLayout.Builder
                        .obtain(text, 0, text.length, paint, contentWidth - 20)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(2f, 1.05f)
                        .build()
                    val isSection = paint === sectionPaint
                    val isEmphasis = paint === boldBodyPaint
                    val verticalPadding = if (isSection || isEmphasis) 9f else 0f
                    val blockHeight = layout.height + verticalPadding * 2f
                    ensureSpace(blockHeight + extraSpacing)
                    if (isSection || isEmphasis) {
                        val bg = if (isSection) tintPaint else cardPaint
                        canvas.drawRoundRect(
                            MARGIN, y, PAGE_WIDTH - MARGIN, y + blockHeight,
                            9f, 9f, bg
                        )
                        if (isSection) {
                            canvas.drawRoundRect(MARGIN, y, MARGIN + 4f, y + blockHeight, 3f, 3f, accentPaint)
                        } else {
                            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + blockHeight, 9f, 9f, dividerPaint)
                        }
                    }
                    canvas.save()
                    canvas.translate(MARGIN + 10f, y + verticalPadding)
                    layout.draw(canvas)
                    canvas.restore()
                    y += blockHeight + extraSpacing
                }

                fun drawDivider() {
                    ensureSpace(12f)
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
                    y += 10f
                }

                // Build Report Body
                when (reportType) {
                    ReportType.MONTHLY_SALARY -> {
                        val rec = salaryRecord
                        drawWrappedLine(
                            if (isBn) "বেতন ও ভাতার বিবরণ" else "Salary & Allowance Breakdown",
                            sectionPaint
                        )
                        if (rec == null) {
                            drawWrappedLine(
                                if (isBn) "এই মাসের কোনো সংরক্ষিত বেতন রেকর্ড নেই।"
                                else "No saved salary record found for this month."
                            )
                        } else {
                            val status = PaymentStatus.safeValueOf(rec.paymentStatus)
                            drawWrappedLine(
                                if (isBn) "গ্রেড / কাঠামো: ${rec.grade} (${rec.structureYear}) | অবস্থা: ${status.labelBn}"
                                else "Grade / Structure: ${rec.grade} (${rec.structureYear}) | Status: ${status.labelEn}"
                            )
                            drawWrappedLine("${if (isBn) "মূল বেতন (Basic)" else "Basic Salary"}: ${Formatters.formatTaka(rec.basicSalary, language)}")
                            drawWrappedLine("${if (isBn) "বাড়ি ভাড়া ভাতা (House Rent)" else "House Rent Allowance"}: ${Formatters.formatTaka(rec.houseRentAllowance, language)}")
                            drawWrappedLine("${if (isBn) "চিকিৎসা ভাতা (Medical)" else "Medical Allowance"}: ${Formatters.formatTaka(rec.medicalAllowance, language)}")
                            drawWrappedLine("${if (isBn) "যাতায়াত ভাতা (Conveyance)" else "Conveyance Allowance"}: ${Formatters.formatTaka(rec.conveyanceAllowance, language)}")
                            drawWrappedLine("${if (isBn) "খাদ্য ভাতা (Food)" else "Food Allowance"}: ${Formatters.formatTaka(rec.foodAllowance, language)}")
                            drawWrappedLine("${if (isBn) "মহার্ঘ/অন্যান্য ভাতা" else "Dearness / Other Allowance"}: ${Formatters.formatTaka(rec.dearnessAllowance + rec.otherAllowance, language)}")
                            drawWrappedLine(
                                if (isBn) "ওভারটাইম: ${Formatters.formatNumber(rec.otHours, language)} ঘণ্টা = ${Formatters.formatTaka(rec.otEarnings, language)}"
                                else "Overtime: ${Formatters.formatNumber(rec.otHours, language)} hrs = ${Formatters.formatTaka(rec.otEarnings, language)}"
                            )
                            drawWrappedLine(
                                if (isBn) "বোনাস: ${Formatters.formatTaka(rec.bonus, language)} | কর্তন: ${Formatters.formatTaka(rec.deductions, language)}"
                                else "Bonus: ${Formatters.formatTaka(rec.bonus, language)} | Deductions: ${Formatters.formatTaka(rec.deductions, language)}"
                            )
                            drawDivider()
                            drawWrappedLine("${if (isBn) "আনুমানিক নিট বেতন" else "Estimated Net Salary"}: ${Formatters.formatTaka(rec.estimatedNetSalary, language)}", boldBodyPaint)
                            drawWrappedLine("${if (isBn) "স্যালারি স্লিপ অনুযায়ী বেতন" else "Actual Salary Slip Amount"}: ${Formatters.formatTaka(rec.actualSlipSalary, language)}", boldBodyPaint)
                            drawWrappedLine("${if (isBn) "প্রাপ্ত / পরিশোধিত টাকা" else "Paid / Received Amount"}: ${Formatters.formatTaka(rec.paidAmount, language)}", boldBodyPaint)
                        }
                    }

                    ReportType.DAILY_OVERTIME -> {
                        val monthlyOt = overtimeRecords.filter { it.monthKey == monthKey }
                        val totalMin = monthlyOt.sumOf { it.totalMinutes }
                        val totalEarn = monthlyOt.sumOf { it.earnings }
                        drawWrappedLine(if (isBn) "দৈনিক ওভারটাইম তালিকা ($periodLabel)" else "Daily Overtime Log ($periodLabel)", sectionPaint)
                        if (monthlyOt.isEmpty()) {
                            drawWrappedLine(if (isBn) "এই মাসে কোনো ওভারটাইম এন্ট্রি পাওয়া যায়নি।" else "No overtime entries found for this month.")
                        } else {
                            monthlyOt.forEach { ot ->
                                drawWrappedLine(
                                    if (isBn) {
                                        "${ot.date}  |  ${Formatters.formatHoursMinutes(ot.totalMinutes, language)}  |  হার: ${Formatters.formatTaka(ot.hourlyRate, language)}/ঘণ্টা  |  আয়: ${Formatters.formatTaka(ot.earnings, language)}" +
                                            if (ot.notes.isNotBlank()) " (${ot.notes})" else ""
                                    } else {
                                        "${ot.date}  |  ${Formatters.formatHoursMinutes(ot.totalMinutes, language)}  |  Rate: ${Formatters.formatTaka(ot.hourlyRate, language)}/hr  |  Earnings: ${Formatters.formatTaka(ot.earnings, language)}" +
                                            if (ot.notes.isNotBlank()) " (${ot.notes})" else ""
                                    }
                                )
                            }
                            drawDivider()
                            drawWrappedLine(
                                if (isBn) "মোট ওভারটাইম: ${Formatters.formatHoursMinutes(totalMin, language)} | মোট ওটি আয়: ${Formatters.formatTaka(totalEarn, language)}"
                                else "Total Overtime: ${Formatters.formatHoursMinutes(totalMin, language)} | Total OT Earnings: ${Formatters.formatTaka(totalEarn, language)}",
                                boldBodyPaint
                            )
                        }
                    }

                    ReportType.ATTENDANCE -> {
                        val monthlyAtt = attendanceRecords.filter { it.monthKey == monthKey }
                        drawWrappedLine(if (isBn) "মাসিক হাজিরা সারাংশ ($periodLabel)" else "Monthly Attendance Summary ($periodLabel)", sectionPaint)
                        AttendanceStatus.entries.forEach { st ->
                            val count = monthlyAtt.count { AttendanceStatus.safeValueOf(it.status) == st }
                            val lbl = if (isBn) st.labelBn else st.labelEn
                            val unit = if (isBn) "দিন" else "days"
                            drawWrappedLine("$lbl: ${Formatters.formatNumber(count.toDouble(), language, 0)} $unit")
                        }
                        drawDivider()
                        monthlyAtt.forEach { rec ->
                            val st = AttendanceStatus.safeValueOf(rec.status)
                            val lbl = if (isBn) st.labelBn else st.labelEn
                            drawWrappedLine("${rec.date} — $lbl" + if (rec.notes.isNotBlank()) " (${rec.notes})" else "")
                        }
                    }

                    ReportType.SHOP_CREDIT -> {
                        val totalDue = shops.sumOf { it.currentBalance.coerceAtLeast(0.0) }
                        drawWrappedLine(if (isBn) "দোকান ভিত্তিক বাকি হিসাব" else "Shop Credit Balances", sectionPaint)
                        shops.forEach { shop ->
                            val safeBal = shop.currentBalance.coerceAtLeast(0.0)
                            drawWrappedLine(
                                if (isBn) "${shop.shopName} (${shop.shopkeeperName}): বর্তমান বাকি ${Formatters.formatTaka(safeBal, language)}"
                                else "${shop.shopName} (${shop.shopkeeperName}): Current Due ${Formatters.formatTaka(safeBal, language)}",
                                boldBodyPaint
                            )
                        }
                        drawDivider()
                        drawWrappedLine(if (isBn) "লেনদেন বিবরণী" else "Transaction History", sectionPaint)
                        shopTransactions.take(80).forEach { tx ->
                            val kind = if (tx.txType == ShopTxType.PURCHASE.name) {
                                if (isBn) "ক্রয়" else "Purchase"
                            } else {
                                if (isBn) "পরিশোধ" else "Payment"
                            }
                            drawWrappedLine(
                                if (isBn) "${tx.date} | ${tx.shopName} | $kind: ${tx.productName} | মোট: ${Formatters.formatTaka(tx.totalAmount, language)} | জমা: ${Formatters.formatTaka(tx.paidAmount, language)}"
                                else "${tx.date} | ${tx.shopName} | $kind: ${tx.productName} | Total: ${Formatters.formatTaka(tx.totalAmount, language)} | Paid: ${Formatters.formatTaka(tx.paidAmount, language)}"
                            )
                        }
                        drawDivider()
                        drawWrappedLine("${if (isBn) "সর্বমোট দোকানের বাকি" else "Total Shop Credit Due"}: ${Formatters.formatTaka(totalDue, language)}", boldBodyPaint)
                    }

                    ReportType.MONEY_LENT -> {
                        val lent = loans.filter { it.loanType == LoanType.LENT.name }
                        drawWrappedLine(if (isBn) "ধার দেওয়া (পাওনা) বিবরণী" else "Money Lent (Receivable) Statement", sectionPaint)
                        lent.forEach { l ->
                            val st = LoanStatus.safeValueOf(l.status)
                            drawWrappedLine(
                                if (isBn) "${l.personName} | তারিখ: ${l.loanDate} | আসল: ${Formatters.formatTaka(l.principalAmount, language)} | ফেরত: ${Formatters.formatTaka(l.repaidAmount, language)} | বাকি: ${Formatters.formatTaka(l.remainingAmount, language)} (${st.labelBn})"
                                else "${l.personName} | Date: ${l.loanDate} | Principal: ${Formatters.formatTaka(l.principalAmount, language)} | Repaid: ${Formatters.formatTaka(l.repaidAmount, language)} | Remaining: ${Formatters.formatTaka(l.remainingAmount, language)} (${st.labelEn})"
                            )
                        }
                        drawDivider()
                        drawWrappedLine("${if (isBn) "মোট পাওনা বাকি" else "Total Receivable Remaining"}: ${Formatters.formatTaka(lent.sumOf { it.remainingAmount }, language)}", boldBodyPaint)
                    }

                    ReportType.MONEY_BORROWED -> {
                        val borrowed = loans.filter { it.loanType == LoanType.BORROWED.name }
                        drawWrappedLine(if (isBn) "ধার নেওয়া (দেনা) বিবরণী" else "Money Borrowed (Liability) Statement", sectionPaint)
                        borrowed.forEach { l ->
                            val st = LoanStatus.safeValueOf(l.status)
                            drawWrappedLine(
                                if (isBn) "${l.personName} | তারিখ: ${l.loanDate} | আসল: ${Formatters.formatTaka(l.principalAmount, language)} | পরিশোধ: ${Formatters.formatTaka(l.repaidAmount, language)} | দেনা বাকি: ${Formatters.formatTaka(l.remainingAmount, language)} (${st.labelBn})"
                                else "${l.personName} | Date: ${l.loanDate} | Principal: ${Formatters.formatTaka(l.principalAmount, language)} | Repaid: ${Formatters.formatTaka(l.repaidAmount, language)} | Remaining Due: ${Formatters.formatTaka(l.remainingAmount, language)} (${st.labelEn})"
                            )
                        }
                        drawDivider()
                        drawWrappedLine("${if (isBn) "মোট দেনা বাকি" else "Total Debt Remaining"}: ${Formatters.formatTaka(borrowed.sumOf { it.remainingAmount }, language)}", boldBodyPaint)
                    }

                    ReportType.INCOME_EXPENSE -> {
                        val mInc = incomes.filter { it.monthKey == monthKey }
                        val mExp = expenses.filter { it.monthKey == monthKey }
                        drawWrappedLine(if (isBn) "আয় তালিকা ($periodLabel)" else "Income List ($periodLabel)", sectionPaint)
                        mInc.forEach { inc ->
                            val cat = IncomeCategory.safeValueOf(inc.category)
                            drawWrappedLine("${inc.date} | ${if (isBn) cat.labelBn else cat.labelEn} — ${inc.title}: ${Formatters.formatTaka(inc.amount, language)}")
                        }
                        drawDivider()
                        drawWrappedLine(if (isBn) "ব্যয় তালিকা ($periodLabel)" else "Expense List ($periodLabel)", sectionPaint)
                        mExp.forEach { exp ->
                            val cat = ExpenseCategory.safeValueOf(exp.category)
                            drawWrappedLine("${exp.date} | ${if (isBn) cat.labelBn else cat.labelEn} — ${exp.title}: ${Formatters.formatTaka(exp.amount, language)}")
                        }
                        drawDivider()
                        val totInc = mInc.sumOf { it.amount }
                        val totExp = mExp.sumOf { it.amount }
                        drawWrappedLine(
                            if (isBn) "মোট আয়: ${Formatters.formatTaka(totInc, language)} | মোট খরচ: ${Formatters.formatTaka(totExp, language)} | উদ্বৃত্ত: ${Formatters.formatTaka(totInc - totExp, language)}"
                            else "Total Income: ${Formatters.formatTaka(totInc, language)} | Total Expenses: ${Formatters.formatTaka(totExp, language)} | Net: ${Formatters.formatTaka(totInc - totExp, language)}",
                            boldBodyPaint
                        )
                    }
                }

                drawDivider()
                drawWrappedLine(
                    if (isBn) {
                        "দ্রষ্টব্য: এটি Overtime BD অ্যাপে সংরক্ষিত ব্যক্তিগত হিসাব প্রতিবেদন। এটি কোনো সরকারি বা অফিসিয়াল আইনি নথি নয়।"
                    } else {
                        "Note: Personal record report generated by Overtime BD. Not an official government or legal compliance document."
                    },
                    mutedPaint
                )

                canvas.drawText(if (isBn) "Overtime BD | পৃষ্ঠা ${Formatters.toBanglaDigits(pageNumber.toString())}" else "Overtime BD | Page $pageNumber", MARGIN, PAGE_HEIGHT - 24f, mutedPaint)
                pdf.finishPage(page)

                val outDir = File(context.cacheDir, "reports").apply { mkdirs() }
                val file = File(outDir, "overtime_bd_${reportType.name.lowercase()}_$monthKey.pdf")
                FileOutputStream(file).use { pdf.writeTo(it) }
                Result.success(file)
            } finally {
                pdf.close()
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
