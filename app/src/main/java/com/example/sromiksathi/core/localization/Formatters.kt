package com.example.sromiksathi.core.localization

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Formatters {
    val dhakaTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatTaka(amount: Double, language: AppLanguage = AppLanguage.BN): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val df = DecimalFormat("#,##0.##", symbols)
        val formatted = df.format(amount)
        return if (language == AppLanguage.BN) {
            "৳${toBanglaDigits(formatted)}"
        } else {
            "৳$formatted"
        }
    }

    fun formatNumber(value: Double, language: AppLanguage = AppLanguage.BN, decimals: Int = 2): String {
        val pattern = if (decimals <= 0) "#,##0" else "#,##0." + "#".repeat(decimals)
        val df = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US))
        val formatted = df.format(value)
        return if (language == AppLanguage.BN) toBanglaDigits(formatted) else formatted
    }

    fun formatHoursMinutes(totalMinutes: Int, language: AppLanguage = AppLanguage.BN): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return if (language == AppLanguage.BN) {
            "${toBanglaDigits(h.toString())} ঘণ্টা ${toBanglaDigits(m.toString())} মি."
        } else {
            "${h}h ${m}m"
        }
    }

    fun todayDateStr(): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { timeZone = dhakaTimeZone }
        return sdf.format(Date())
    }

    fun currentMonthKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = dhakaTimeZone }
        return sdf.format(Date())
    }

    fun dateToDocId(dateDdMmYyyy: String): String {
        // Converts DD-MM-YYYY -> YYYY-MM-DD for safe sorting and valid Firestore IDs
        val parts = dateDdMmYyyy.split("-")
        val raw = if (parts.size == 3 && parts[2].length == 4) {
            "${parts[2]}-${parts[1]}-${parts[0]}"
        } else {
            dateDdMmYyyy.replace("/", "-")
        }
        return raw.replace(Regex("""[^a-zA-Z0-9_\-]"""), "_").take(128).ifBlank { "unknown" }
    }

    fun dateToMonthKey(dateDdMmYyyy: String): String {
        val parts = dateDdMmYyyy.split("-")
        if (parts.size == 3 && isValidDdMmYyyy(dateDdMmYyyy)) {
            return "${parts[2]}-${parts[1]}"
        }
        return currentMonthKey()
    }

    fun isValidMonthKey(monthKey: String): Boolean {
        return Regex("""^\d{4}-(0[1-9]|1[0-2])$""").matches(monthKey)
    }

    fun formatEditableDecimal(value: Double): String {
        if (!value.isFinite()) return "0"
        val bd = java.math.BigDecimal.valueOf(value)
            .setScale(2, java.math.RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return bd.toPlainString()
    }

    fun formatMonthLabel(monthKey: String, language: AppLanguage): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val year = parts[0]
        val monthNum = parts[1].toIntOrNull() ?: return monthKey
        val bnMonths = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val enMonths = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val idx = (monthNum - 1).coerceIn(0, 11)
        return if (language == AppLanguage.BN) {
            "${bnMonths[idx]} ${toBanglaDigits(year)}"
        } else {
            "${enMonths[idx]} $year"
        }
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val parts = monthKey.split("-")
        val cal = Calendar.getInstance(dhakaTimeZone)
        if (parts.size == 2) {
            val year = parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR)
            val month = (parts[1].toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
            cal.set(year, month, 1)
        }
        cal.add(Calendar.MONTH, deltaMonths)
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = dhakaTimeZone }
        return sdf.format(cal.time)
    }

    fun dhakaCalendarForMonth(monthKey: String): Calendar {
        val parts = monthKey.split("-")
        val cal = Calendar.getInstance(dhakaTimeZone)
        if (parts.size == 2) {
            val year = parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR)
            val month = (parts[1].toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
            cal.set(year, month, 1, 0, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
        }
        return cal
    }

    fun isValidDdMmYyyy(dateStr: String): Boolean {
        if (!Regex("""^\d{2}-\d{2}-\d{4}$""").matches(dateStr)) return false
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply {
            timeZone = dhakaTimeZone
            isLenient = false
        }
        return try {
            sdf.parse(dateStr) != null
        } catch (_: Exception) {
            false
        }
    }
}
