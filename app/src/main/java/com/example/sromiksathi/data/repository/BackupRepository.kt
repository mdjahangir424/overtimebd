package com.example.sromiksathi.data.repository

import android.content.Context
import com.example.R
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.core.util.FinancialCalculators
import com.example.sromiksathi.core.util.OperationType
import com.example.sromiksathi.core.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

data class RestoreSummary(
    val restoredCount: Int,
    val updatedCount: Int,
    val skippedCount: Int
)

data class ParsedBackupCollection(
    val collection: String,
    val docs: List<Pair<String, Map<String, Any>>>
)

data class ParsedBackupPayload(
    val profile: Map<String, Any>?,
    val collections: List<ParsedBackupCollection>,
    val skippedCount: Int
)

object BackupJsonCodec {
    // Dependency-safe order so parent docs (shops, personal_loans) exist before child transactions.
    val orderedSubcollections = listOf(
        "salary_records",
        "overtime_records",
        "attendance_records",
        "shops",
        "shop_transactions",
        "personal_loans",
        "loan_transactions",
        "income_records",
        "expense_records",
        "notification_history",
        "notifications"
    )

    private val validDocIdRegex = Regex("""^[a-zA-Z0-9_\-]{1,128}$""")

    fun sanitizeDocId(raw: String, fallbackPrefix: String, index: Int): String {
        val cleaned = raw.trim().replace(Regex("""[^a-zA-Z0-9_\-]"""), "_").take(128)
        return if (validDocIdRegex.matches(cleaned)) cleaned else "${fallbackPrefix}_$index"
    }

    /** Reads the `{"__type":"timestamp","seconds":..,"nanoseconds":..}` form written by export. */
    private fun parseTimestamp(value: Any?): Timestamp? {
        val m = value as? Map<*, *> ?: return null
        if (m["__type"] != "timestamp") return null
        val seconds = (m["seconds"] as? Number)?.toLong() ?: return null
        val nanos = (m["nanoseconds"] as? Number)?.toInt() ?: 0
        val nowSeconds = System.currentTimeMillis() / 1000
        // Firestore rules require createdAt <= request.time, so reject future or negative values.
        if (seconds < 0 || seconds > nowSeconds || nanos !in 0..999_999_999) return null
        return Timestamp(seconds, nanos)
    }

    private fun toSerializableValue(value: Any?): Any? {
        return when (value) {
            null -> null
            is Timestamp -> linkedMapOf(
                "__type" to "timestamp",
                "seconds" to value.seconds,
                "nanoseconds" to value.nanoseconds
            )
            is Map<*, *> -> {
                val out = linkedMapOf<String, Any?>()
                value.forEach { (k, v) ->
                    if (k != null) out[k.toString()] = toSerializableValue(v)
                }
                out
            }
            is Iterable<*> -> value.map { toSerializableValue(it) }
            is Double -> if (value.isFinite()) value else 0.0
            is Float -> if (value.isFinite()) value.toDouble() else 0.0
            is Number, is Boolean, is String -> value
            else -> value.toString()
        }
    }

    fun buildExportJson(
        uid: String,
        exportedAt: String,
        profileData: Map<String, Any>?,
        collectionDocs: Map<String, List<Pair<String, Map<String, Any>>>>
    ): String {
        val root = linkedMapOf<String, Any?>(
            "app" to "Overtime BD",
            "schemaVersion" to 2,
            "exportedAt" to exportedAt,
            "userId" to uid
        )
        if (profileData != null) {
            root["profile"] = toSerializableValue(profileData)
        }
        for (sub in orderedSubcollections) {
            val entries = collectionDocs[sub].orEmpty()
            val arr = entries.map { (docId, data) ->
                val obj = linkedMapOf<String, Any?>()
                data.forEach { (k, v) -> obj[k] = toSerializableValue(v) }
                obj["docId"] = docId
                obj
            }
            root[sub] = arr
        }
        return encodeJsonValue(root, indent = 0)
    }

    private fun encodeJsonValue(value: Any?, indent: Int): String {
        return when (value) {
            null -> "null"
            is Boolean -> if (value) "true" else "false"
            is Int, is Long -> value.toString()
            is Number -> {
                val d = value.toDouble()
                if (!d.isFinite()) "0" else d.toString()
            }
            is String -> escapeJsonString(value)
            is Map<*, *> -> {
                if (value.isEmpty()) "{}"
                else {
                    val pad = " ".repeat(indent + 2)
                    val endPad = " ".repeat(indent)
                    val entries = value.entries.joinToString(",\n") { (k, v) ->
                        "$pad${escapeJsonString(k.toString())}: ${encodeJsonValue(v, indent + 2)}"
                    }
                    "{\n$entries\n$endPad}"
                }
            }
            is List<*> -> {
                if (value.isEmpty()) "[]"
                else {
                    val pad = " ".repeat(indent + 2)
                    val endPad = " ".repeat(indent)
                    val items = value.joinToString(",\n") { item ->
                        "$pad${encodeJsonValue(item, indent + 2)}"
                    }
                    "[\n$items\n$endPad]"
                }
            }
            else -> escapeJsonString(value.toString())
        }
    }

    private fun escapeJsonString(s: String): String {
        val sb = StringBuilder(s.length + 2)
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append(String.format(java.util.Locale.US, "\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseRootObject(): Map<String, Any?> {
            skipWhitespace()
            val v = parseValue()
            skipWhitespace()
            if (pos != src.length) throw IllegalArgumentException("অবৈধ JSON ফরম্যাট।")
            @Suppress("UNCHECKED_CAST")
            return v as? Map<String, Any?> ?: throw IllegalArgumentException("অবৈধ JSON অবজেক্ট।")
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("অপ্রত্যাশিত JSON সমাপ্তি।")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expectLiteral("true"); true }
                'f' -> { expectLiteral("false"); false }
                'n' -> { expectLiteral("null"); null }
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("অবৈধ JSON অক্ষর: ${src[pos]}")
            }
        }

        private fun expectLiteral(lit: String) {
            if (!src.startsWith(lit, pos)) throw IllegalArgumentException("অবৈধ JSON টোকেন।")
            pos += lit.length
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // skip '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (pos >= src.length || src[pos] != '"') throw IllegalArgumentException("JSON কী প্রত্যাশিত।")
                val key = parseString()
                skipWhitespace()
                if (pos >= src.length || src[pos] != ':') throw IllegalArgumentException("':' প্রত্যাশিত।")
                pos++
                map[key] = parseValue()
                skipWhitespace()
                if (pos >= src.length) throw IllegalArgumentException("অসম্পূর্ণ JSON অবজেক্ট।")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> { pos++; return map }
                    else -> throw IllegalArgumentException("',' বা '}' প্রত্যাশিত।")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // skip '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                if (pos >= src.length) throw IllegalArgumentException("অসম্পূর্ণ JSON অ্যারে।")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> { pos++; return list }
                    else -> throw IllegalArgumentException("',' বা ']' প্রত্যাশিত।")
                }
            }
        }

        private fun parseString(): String {
            pos++ // skip opening quote
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("অবৈধ স্ট্রিং এস্কেপ।")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("অবৈধ ইউনিকোড এস্কেপ।")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("অবৈধ এস্কেপ: \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("অসম্পূর্ণ স্ট্রিং।")
        }

        private fun parseNumber(): Number {
            val start = pos
            var isFloat = false
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val raw = src.substring(start, pos)
            return if (isFloat) {
                raw.toDoubleOrNull() ?: throw IllegalArgumentException("অবৈধ সংখ্যা: $raw")
            } else {
                raw.toLongOrNull() ?: raw.toDoubleOrNull() ?: throw IllegalArgumentException("অবৈধ সংখ্যা: $raw")
            }
        }
    }

    private val profileAllowedKeys = setOf(
        "userId", "fullName", "phoneNumber", "factoryName", "factoryLocation",
        "designation", "employeeId", "joiningDate", "salaryGrade", "basicSalary",
        "houseRentAllowance", "medicalAllowance", "conveyanceAllowance",
        "foodAllowance", "dearnessAllowance", "otherAllowance",
        "dailyOtLimitHours", "monthlyOtLimitHours"
    )

    private fun clampNonNeg(value: Any?): Double {
        val raw = (value as? Number)?.toDouble() ?: 0.0
        return FinancialCalculators.round2(FinancialCalculators.sanitizeNonNegative(raw))
    }

    private fun clampSignedDelta(value: Any?): Double {
        val raw = (value as? Number)?.toDouble() ?: 0.0
        if (!raw.isFinite()) return 0.0
        return FinancialCalculators.round2(
            raw.coerceIn(-FinancialCalculators.MAX_MONETARY_VALUE, FinancialCalculators.MAX_MONETARY_VALUE)
        )
    }

    private fun sanitizeStrField(map: MutableMap<String, Any>, key: String, maxLen: Int) {
        val v = map[key] as? String
        if (v == null) {
            map.remove(key)
        } else {
            map[key] = v.trim().take(maxLen)
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun parseBackupForRestore(jsonText: String, targetUid: String): ParsedBackupPayload {
        val root = JsonParser(jsonText).parseRootObject()
        val appName = root["app"] as? String ?: ""
        if (appName !in setOf("Overtime BD", "Sromik Sathi")) {
            throw IllegalArgumentException("অবৈধ ব্যাকআপ ফাইল: Overtime BD ব্যাকআপ নয়।")
        }

        var skipped = 0
        val profileObj = root["profile"] as? Map<String, Any?>
        val profileMap = profileObj?.let { obj ->
            val raw = sanitizeDocumentMap(obj, targetUid)
            val filtered = raw.filterKeys { it in profileAllowedKeys }.toMutableMap()
            val name = (filtered["fullName"] as? String)?.trim().orEmpty()
            if (name.isBlank()) {
                null
            } else {
                filtered["fullName"] = name.take(100)
                sanitizeStrField(filtered, "phoneNumber", 25)
                sanitizeStrField(filtered, "factoryName", 120)
                sanitizeStrField(filtered, "factoryLocation", 120)
                sanitizeStrField(filtered, "designation", 80)
                sanitizeStrField(filtered, "employeeId", 40)
                sanitizeStrField(filtered, "joiningDate", 20)
                sanitizeStrField(filtered, "salaryGrade", 40)
                filtered["basicSalary"] = clampNonNeg(filtered["basicSalary"])
                listOf(
                    "houseRentAllowance", "medicalAllowance", "conveyanceAllowance",
                    "foodAllowance", "dearnessAllowance", "otherAllowance",
                    "dailyOtLimitHours", "monthlyOtLimitHours"
                ).forEach { k ->
                    if (k in filtered) filtered[k] = clampNonNeg(filtered[k])
                }
                parseTimestamp(obj["createdAt"])?.let { filtered["createdAt"] = it }
                filtered
            }
        }

        val parsedCollections = mutableListOf<ParsedBackupCollection>()
        for (sub in orderedSubcollections) {
            val arr = root[sub] as? List<*> ?: continue
            val seenIds = mutableSetOf<String>()
            val docs = mutableListOf<Pair<String, Map<String, Any>>>()
            for (i in arr.indices) {
                val obj = arr[i] as? Map<String, Any?>
                if (obj == null) {
                    skipped++
                    continue
                }
                val rawDocId = (obj["docId"] as? String) ?: (obj["id"] as? String) ?: ""
                val mk = obj["monthKey"] as? String ?: ""
                val dt = obj["date"] as? String ?: ""
                val derivedId = when {
                    rawDocId.isNotBlank() -> sanitizeDocId(rawDocId, sub, i)
                    sub == "salary_records" && Formatters.isValidMonthKey(mk) -> mk
                    sub == "attendance_records" && Formatters.isValidDdMmYyyy(dt) -> Formatters.dateToDocId(dt)
                    else -> "${sub}_$i"
                }
                if (!seenIds.add(derivedId)) {
                    skipped++
                    continue
                }
                val sanitized = sanitizeCollectionDoc(sub, obj, targetUid)
                if (sanitized != null) {
                    val withCreated = parseTimestamp(obj["createdAt"])
                        ?.let { sanitized + ("createdAt" to it) } ?: sanitized
                    docs.add(derivedId to withCreated)
                } else {
                    skipped++
                }
            }
            parsedCollections.add(ParsedBackupCollection(sub, docs))
        }
        return ParsedBackupPayload(profile = profileMap, collections = parsedCollections, skippedCount = skipped)
    }

    private fun sanitizeDocumentMap(obj: Map<String, Any?>, targetUid: String): MutableMap<String, Any> {
        val map = mutableMapOf<String, Any>()
        obj.forEach { (key, value) ->
            if (key == "docId" || key == "id" || key == "createdAt" || key == "updatedAt") return@forEach
            if (value == null) return@forEach
            when (value) {
                is Number -> {
                    val d = value.toDouble()
                    if (key == "timestamp") {
                        // Notification timestamps are epoch milliseconds, not monetary values.
                        // Keep the full value instead of clamping it to the financial amount limit.
                        if (d.isFinite() && d >= 0.0) {
                            map[key] = d.toLong()
                        }
                    } else if (d.isFinite()) {
                        val bounded = d.coerceIn(-FinancialCalculators.MAX_MONETARY_VALUE, FinancialCalculators.MAX_MONETARY_VALUE)
                        map[key] = if (value is Int || value is Long) {
                            bounded.toLong()
                        } else {
                            FinancialCalculators.round2(bounded)
                        }
                    }
                }
                is Boolean, is String -> map[key] = value
                is Map<*, *> -> {
                    if (value["__type"] == "timestamp") {
                        return@forEach
                    }
                }
            }
        }
        map["userId"] = targetUid
        return map
    }

    private fun sanitizeCollectionDoc(
        collection: String,
        obj: Map<String, Any?>,
        targetUid: String
    ): Map<String, Any>? {
        val map = sanitizeDocumentMap(obj, targetUid)
        return when (collection) {
            "overtime_records" -> {
                val date = (map["date"] as? String)?.trim() ?: return null
                if (!Formatters.isValidDdMmYyyy(date)) return null
                val hours = (map["hours"] as? Number)?.toInt() ?: 0
                val minutes = (map["minutes"] as? Number)?.toInt() ?: 0
                val totalMin = (hours * 60 + minutes).coerceIn(1, 1440)
                val out = mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "date" to date,
                    "monthKey" to Formatters.dateToMonthKey(date),
                    "hours" to totalMin / 60,
                    "minutes" to totalMin % 60,
                    "totalMinutes" to totalMin,
                    "hourlyRate" to clampNonNeg(map["hourlyRate"]),
                    "earnings" to clampNonNeg(map["earnings"])
                )
                val notes = (map["notes"] as? String)?.trim()
                if (!notes.isNullOrEmpty()) out["notes"] = notes.take(300)
                out
            }
            "attendance_records" -> {
                val date = (map["date"] as? String)?.trim() ?: return null
                if (!Formatters.isValidDdMmYyyy(date)) return null
                val rawStatus = (map["status"] as? String)?.trim() ?: "PRESENT"
                val validStatus = if (rawStatus in setOf("PRESENT", "ABSENT", "WEEKLY_HOLIDAY", "FESTIVAL_HOLIDAY", "LEAVE")) rawStatus else "PRESENT"
                val out = mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "date" to date,
                    "monthKey" to Formatters.dateToMonthKey(date),
                    "status" to validStatus
                )
                val notes = (map["notes"] as? String)?.trim()
                if (!notes.isNullOrEmpty()) out["notes"] = notes.take(300)
                out
            }
            "salary_records" -> {
                val monthKey = (map["monthKey"] as? String)?.trim() ?: return null
                val eff = (map["effectiveDate"] as? String)?.trim() ?: return null
                if (!Formatters.isValidMonthKey(monthKey) || !Formatters.isValidDdMmYyyy(eff)) return null
                val rawStatus = (map["paymentStatus"] as? String)?.trim() ?: "ESTIMATED"
                val validStatus = if (rawStatus in setOf("ESTIMATED", "UNPAID", "PARTIAL", "PAID")) rawStatus else "ESTIMATED"
                val out = mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "monthKey" to monthKey,
                    "effectiveDate" to eff,
                    "basicSalary" to clampNonNeg(map["basicSalary"]),
                    "estimatedNetSalary" to clampNonNeg(map["estimatedNetSalary"]),
                    "paymentStatus" to validStatus
                )
                listOf(
                    "houseRentAllowance", "medicalAllowance", "conveyanceAllowance",
                    "foodAllowance", "dearnessAllowance", "otherAllowance",
                    "otHours", "otEarnings", "bonus", "deductions",
                    "actualSlipSalary", "paidAmount"
                ).forEach { k ->
                    if (k in map) out[k] = clampNonNeg(map[k])
                }
                (map["structureYear"] as? String)?.trim()?.take(20)?.let { out["structureYear"] = it }
                (map["grade"] as? String)?.trim()?.take(40)?.let { out["grade"] = it }
                (map["notes"] as? String)?.trim()?.take(500)?.let { out["notes"] = it }
                out
            }
            "shops" -> {
                val name = (map["shopName"] as? String)?.trim().orEmpty()
                if (name.isBlank()) return null
                val out = mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "shopName" to name.take(100),
                    "openingBalance" to clampNonNeg(map["openingBalance"]),
                    "currentBalance" to clampNonNeg(map["currentBalance"])
                )
                (map["shopkeeperName"] as? String)?.trim()?.take(100)?.let { out["shopkeeperName"] = it }
                (map["phoneNumber"] as? String)?.trim()?.take(25)?.let { out["phoneNumber"] = it }
                (map["address"] as? String)?.trim()?.take(200)?.let { out["address"] = it }
                out
            }
            "shop_transactions" -> {
                val date = (map["date"] as? String)?.trim() ?: return null
                val shopId = (map["shopId"] as? String)?.trim() ?: return null
                val shopName = (map["shopName"] as? String)?.trim().orEmpty()
                if (!Formatters.isValidDdMmYyyy(date) || !validDocIdRegex.matches(shopId) || shopName.isBlank()) return null
                val rawTxType = (map["txType"] as? String)?.trim() ?: "PURCHASE"
                val txType = if (rawTxType in setOf("PURCHASE", "PAYMENT")) rawTxType else "PURCHASE"
                val totalAmount = clampNonNeg(map["totalAmount"])
                val paidAmount = clampNonNeg(map["paidAmount"])
                val safePaid = if (txType == "PURCHASE") paidAmount.coerceAtMost(totalAmount) else paidAmount
                val safeDelta = if (txType == "PURCHASE") {
                    FinancialCalculators.calculateShopPurchaseDelta(totalAmount, safePaid)
                } else {
                    clampSignedDelta(map["remainingDelta"]).coerceAtMost(0.0)
                }
                val out = mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "shopId" to shopId,
                    "shopName" to shopName.take(100),
                    "txType" to txType,
                    "date" to date,
                    "monthKey" to Formatters.dateToMonthKey(date),
                    "totalAmount" to totalAmount,
                    "paidAmount" to safePaid,
                    "remainingDelta" to safeDelta
                )
                (map["productName"] as? String)?.trim()?.take(150)?.let { out["productName"] = it }
                if ("quantity" in map) out["quantity"] = clampNonNeg(map["quantity"])
                if ("unitPrice" in map) out["unitPrice"] = clampNonNeg(map["unitPrice"])
                (map["notes"] as? String)?.trim()?.take(500)?.let { out["notes"] = it }
                (map["auditTrail"] as? String)?.trim()?.take(1000)?.let { out["auditTrail"] = it }
                out
            }
            "personal_loans" -> {
                val date = (map["loanDate"] as? String)?.trim() ?: return null
                val person = (map["personName"] as? String)?.trim().orEmpty()
                val principal = clampNonNeg(map["principalAmount"])
                if (!Formatters.isValidDdMmYyyy(date) || person.isBlank() || principal <= 0.0) return null
                val interest = clampNonNeg(map["interestAmount"])
                val totalDue = FinancialCalculators.round2((principal + interest).coerceAtMost(FinancialCalculators.MAX_MONETARY_VALUE))
                val repaid = clampNonNeg(map["repaidAmount"]).coerceAtMost(totalDue)
                val (recalcRepaid, recalcRemaining, recalcStatus) = FinancialCalculators.calculateLoanUpdate(
                    principalAmount = principal,
                    explicitInterestAmount = interest,
                    previousRepaid = repaid,
                    newRepayment = 0.0
                )
                val rawType = (map["loanType"] as? String)?.trim() ?: "LENT"
                val loanType = if (rawType in setOf("LENT", "BORROWED")) rawType else "LENT"
                val out = mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "loanType" to loanType,
                    "personName" to person.take(100),
                    "principalAmount" to principal,
                    "interestAmount" to interest,
                    "repaidAmount" to recalcRepaid,
                    "remainingAmount" to recalcRemaining,
                    "loanDate" to date,
                    "status" to recalcStatus
                )
                (map["phoneNumber"] as? String)?.trim()?.take(25)?.let { out["phoneNumber"] = it }
                (map["expectedReturnDate"] as? String)?.trim()?.take(20)?.let { ret ->
                    if (ret.isBlank() || Formatters.isValidDdMmYyyy(ret)) out["expectedReturnDate"] = ret
                }
                (map["notes"] as? String)?.trim()?.take(500)?.let { out["notes"] = it }
                out
            }
            "loan_transactions" -> {
                val date = (map["date"] as? String)?.trim() ?: return null
                val loanId = (map["loanId"] as? String)?.trim() ?: return null
                val person = (map["personName"] as? String)?.trim().orEmpty()
                val amount = clampNonNeg(map["amount"])
                if (!Formatters.isValidDdMmYyyy(date) || !validDocIdRegex.matches(loanId) || person.isBlank() || amount <= 0.0) return null
                val rawType = (map["loanType"] as? String)?.trim() ?: "LENT"
                val loanType = if (rawType in setOf("LENT", "BORROWED")) rawType else "LENT"
                val out = mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "loanId" to loanId,
                    "loanType" to loanType,
                    "personName" to person.take(100),
                    "amount" to amount,
                    "date" to date
                )
                (map["notes"] as? String)?.trim()?.take(300)?.let { out["notes"] = it }
                out
            }
            "income_records" -> {
                val date = (map["date"] as? String)?.trim() ?: return null
                val title = (map["title"] as? String)?.trim().orEmpty()
                val amount = clampNonNeg(map["amount"])
                if (!Formatters.isValidDdMmYyyy(date) || title.isBlank() || amount <= 0.0) return null
                val rawCat = (map["category"] as? String)?.trim() ?: "OTHER"
                val cat = if (rawCat in setOf("SALARY", "OVERTIME", "BONUS", "OTHER")) rawCat else "OTHER"
                val out = mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "category" to cat,
                    "title" to title.take(120),
                    "amount" to amount,
                    "date" to date,
                    "monthKey" to Formatters.dateToMonthKey(date)
                )
                (map["notes"] as? String)?.trim()?.take(300)?.let { out["notes"] = it }
                out
            }
            "expense_records" -> {
                val date = (map["date"] as? String)?.trim() ?: return null
                val title = (map["title"] as? String)?.trim().orEmpty()
                val amount = clampNonNeg(map["amount"])
                if (!Formatters.isValidDdMmYyyy(date) || title.isBlank() || amount <= 0.0) return null
                val rawCat = (map["category"] as? String)?.trim() ?: "OTHER"
                val validCats = setOf("FOOD", "RENT", "TRANSPORT", "FAMILY", "SHOPPING", "MEDICAL", "EDUCATION", "MOBILE", "OTHER")
                val cat = if (rawCat in validCats) rawCat else "OTHER"
                val out = mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "category" to cat,
                    "title" to title.take(120),
                    "amount" to amount,
                    "date" to date,
                    "monthKey" to Formatters.dateToMonthKey(date)
                )
                (map["notes"] as? String)?.trim()?.take(300)?.let { out["notes"] = it }
                out
            }
            "notification_history" -> {
                val title = (map["title"] as? String)?.trim().orEmpty()
                val body = (map["body"] as? String)?.trim().orEmpty()
                val kind = (map["kind"] as? String)?.trim().orEmpty()
                val timestamp = (map["timestamp"] as? Number)?.toLong() ?: return null
                if (title.isBlank() || kind.isBlank() || timestamp < 0L) return null
                mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "title" to title.take(150),
                    "body" to body.take(1000),
                    "kind" to kind.take(60),
                    "timestamp" to timestamp,
                    "isRead" to ((map["isRead"] as? Boolean) ?: false)
                )
            }
            "notifications" -> {
                val reminderType = (map["reminderType"] as? String)?.trim().orEmpty()
                val title = (map["title"] as? String)?.trim().orEmpty()
                if (reminderType.isBlank() || title.isBlank()) return null
                val out = mutableMapOf<String, Any>(
                    "userId" to targetUid,
                    "reminderType" to reminderType.take(60),
                    "title" to title.take(150),
                    "enabled" to ((map["enabled"] as? Boolean) ?: true)
                )
                (map["scheduledDate"] as? String)?.trim()?.take(20)?.let { out["scheduledDate"] = it }
                out
            }
            else -> null
        }
    }
}

class BackupRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val subcollections = BackupJsonCodec.orderedSubcollections

    suspend fun exportAllUserDataJson(context: Context): Result<File> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val userSnap = db.collection("users").document(uid).get().await()
            val profileData = if (userSnap.exists()) userSnap.data else null
            val colDocs = mutableMapOf<String, List<Pair<String, Map<String, Any>>>>()
            for (sub in subcollections) {
                val docs = db.collection("users").document(uid).collection(sub).get().await()
                colDocs[sub] = docs.documents.map { d -> d.id to (d.data ?: emptyMap()) }
            }
            val root = BackupJsonCodec.buildExportJson(
                uid = uid,
                exportedAt = Formatters.todayDateStr(),
                profileData = profileData,
                collectionDocs = colDocs
            )
            val backupsDir = File(context.cacheDir, "backups").apply { mkdirs() }
            val file = File(backupsDir, "overtime_bd_backup_${Formatters.todayDateStr()}.json")
            file.writeText(root)
            Result.success(file)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun restoreUserDataFromJson(jsonText: String): Result<RestoreSummary> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val parsed = BackupJsonCodec.parseBackupForRestore(jsonText, uid)
            var restored = 0
            var updated = 0
            var skipped = parsed.skippedCount

            // 1. Restore user profile idempotently
            parsed.profile?.let { profileMap ->
                val userRef = db.collection("users").document(uid)
                val existingProfile = userRef.get().await()
                if (existingProfile.exists()) {
                    val updateMap = profileMap.toMutableMap().apply {
                        remove("userId")
                        remove("createdAt")
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    userRef.update(updateMap).await()
                    updated++
                } else if ((profileMap["fullName"] as? String)?.isNotBlank() == true) {
                    val createMap = profileMap.toMutableMap().apply {
                        put("createdAt", profileMap["createdAt"] ?: FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    userRef.set(createMap).await()
                    restored++
                } else {
                    skipped++
                }
            }

            // 2. Restore collections in parent-before-child order using deterministic docId
            for (col in parsed.collections) {
                if (col.docs.isEmpty()) continue
                val colRef = db.collection("users").document(uid).collection(col.collection)
                val existingIds = colRef.get().await().documents.map { it.id }.toSet()

                for (chunk in col.docs.chunked(400)) {
                    val batch = db.batch()
                    for ((docId, data) in chunk) {
                        val docRef = colRef.document(docId)
                        if (docId in existingIds) {
                            val updateMap = data.toMutableMap().apply {
                                remove("userId")
                                remove("createdAt")
                                if (col.collection == "shop_transactions") remove("shopId")
                                if (col.collection == "loan_transactions") remove("loanId")
                                if (col.collection == "personal_loans") remove("loanType")
                                put("updatedAt", FieldValue.serverTimestamp())
                            }
                            batch.update(docRef, updateMap)
                            updated++
                        } else {
                            val createMap = data.toMutableMap().apply {
                                put("createdAt", data["createdAt"] ?: FieldValue.serverTimestamp())
                                put("updatedAt", FieldValue.serverTimestamp())
                            }
                            batch.set(docRef, createMap)
                            restored++
                        }
                    }
                    batch.commit().await()
                }
            }

            Result.success(RestoreSummary(restoredCount = restored, updatedCount = updated, skippedCount = skipped))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserDataAndAccount(): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = user.uid

        // Fail fast before deleting Firestore records if session is older than 4 minutes
        val lastSignInMs = user.metadata?.lastSignInTimestamp ?: 0L
        if (lastSignInMs > 0L && (System.currentTimeMillis() - lastSignInMs) > 4 * 60_000L) {
            return Result.failure(
                IllegalStateException("নিরাপত্তার জন্য অ্যাকাউন্ট মুছতে অনুগ্রহ করে আবার লগইন করুন। (Recent login required)")
            )
        }

        // Keep an in-memory rollback snapshot in case user.delete() fails server-side
        val profileBackup = mutableMapOf<String, Any>()
        val subcollectionBackups = mutableMapOf<String, List<Pair<String, Map<String, Any>>>>()

        return try {
            val userDocRef = db.collection("users").document(uid)
            val profileSnap = userDocRef.get().await()
            if (profileSnap.exists()) {
                profileSnap.data?.let { profileBackup.putAll(it) }
            }
            for (sub in subcollections) {
                val snap = userDocRef.collection(sub).get().await()
                subcollectionBackups[sub] = snap.documents.mapNotNull { doc ->
                    doc.data?.let { doc.id to it }
                }
            }

            // Delete child collections before parent docs (matches delete rules)
            for (sub in subcollections.reversed()) {
                val colRef = userDocRef.collection(sub)
                val snap = colRef.get().await()
                for (chunk in snap.documents.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            if (profileBackup.isNotEmpty()) {
                userDocRef.delete().await()
            }

            try {
                user.delete().await()
            } catch (authEx: Exception) {
                // Rollback deleted Firestore data if Firebase Auth rejected user.delete()
                if (profileBackup.isNotEmpty()) {
                    userDocRef.set(profileBackup).await()
                }
                for (sub in subcollections) {
                    val entries = subcollectionBackups[sub].orEmpty()
                    for (chunk in entries.chunked(400)) {
                        val batch = db.batch()
                        chunk.forEach { (id, data) ->
                            batch.set(userDocRef.collection(sub).document(id), data)
                        }
                        batch.commit().await()
                    }
                }
                throw if (authEx is FirebaseAuthRecentLoginRequiredException) {
                    IllegalStateException("নিরাপত্তার জন্য অ্যাকাউন্ট মুছতে অনুগ্রহ করে সাইন আউট করে পুনরায় লগইন করুন।", authEx)
                } else {
                    authEx
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
