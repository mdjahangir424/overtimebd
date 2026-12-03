package com.example.sromiksathi.data.repository

import android.content.Context
import com.example.R
import com.example.sromiksathi.core.localization.Formatters
import com.example.sromiksathi.core.util.OperationType
import com.example.sromiksathi.core.util.WageBoardDefaults
import com.example.sromiksathi.core.util.WageGradeSpec
import com.example.sromiksathi.core.util.WageStructureSpec
import com.example.sromiksathi.core.util.handleFirestoreError
import com.example.sromiksathi.data.model.AttendanceRecord
import com.example.sromiksathi.data.model.AttendanceStatus
import com.example.sromiksathi.data.model.OvertimeRecord
import com.example.sromiksathi.data.model.SalaryRecord
import com.example.sromiksathi.data.model.WorkerProfile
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

class WorkerRepository(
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

    fun observeProfile(userId: String): Flow<WorkerProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(WorkerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(profile: WorkerProfile, existsInDb: Boolean): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid)
        val cleanName = profile.fullName.trim().take(100).ifBlank { auth.currentUser?.displayName ?: "গার্মেন্টস কর্মী" }
        val cleanJoinDate = profile.joiningDate.trim().take(20)
        if (cleanJoinDate.isNotBlank() && !Formatters.isValidDdMmYyyy(cleanJoinDate)) {
            return Result.failure(IllegalArgumentException("যোগদানের তারিখ সঠিক DD-MM-YYYY ফরম্যাটে দিন।"))
        }
        fun clampMoney(v: Double): Double = com.example.sromiksathi.core.util.FinancialCalculators.round2(
            com.example.sromiksathi.core.util.FinancialCalculators.sanitizeNonNegative(v)
        )
        return try {
            if (!existsInDb) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "phoneNumber" to profile.phoneNumber.trim().take(25),
                    "factoryName" to profile.factoryName.trim().take(120),
                    "factoryLocation" to profile.factoryLocation.trim().take(120),
                    "designation" to profile.designation.trim().take(80),
                    "employeeId" to profile.employeeId.trim().take(40),
                    "joiningDate" to cleanJoinDate,
                    "salaryGrade" to profile.salaryGrade.trim().take(40),
                    "basicSalary" to clampMoney(profile.basicSalary),
                    "houseRentAllowance" to clampMoney(profile.houseRentAllowance),
                    "medicalAllowance" to clampMoney(profile.medicalAllowance),
                    "conveyanceAllowance" to clampMoney(profile.conveyanceAllowance),
                    "foodAllowance" to clampMoney(profile.foodAllowance),
                    "dearnessAllowance" to clampMoney(profile.dearnessAllowance),
                    "otherAllowance" to clampMoney(profile.otherAllowance),
                    "dailyOtLimitHours" to (profile.dailyOtLimitHours.takeIf { it.isFinite() }?.coerceIn(0.0, 24.0) ?: 2.0),
                    "monthlyOtLimitHours" to (profile.monthlyOtLimitHours.takeIf { it.isFinite() }?.coerceIn(0.0, 744.0) ?: 48.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "fullName" to cleanName,
                    "phoneNumber" to profile.phoneNumber.trim().take(25),
                    "factoryName" to profile.factoryName.trim().take(120),
                    "factoryLocation" to profile.factoryLocation.trim().take(120),
                    "designation" to profile.designation.trim().take(80),
                    "employeeId" to profile.employeeId.trim().take(40),
                    "joiningDate" to cleanJoinDate,
                    "salaryGrade" to profile.salaryGrade.trim().take(40),
                    "basicSalary" to clampMoney(profile.basicSalary),
                    "houseRentAllowance" to clampMoney(profile.houseRentAllowance),
                    "medicalAllowance" to clampMoney(profile.medicalAllowance),
                    "conveyanceAllowance" to clampMoney(profile.conveyanceAllowance),
                    "foodAllowance" to clampMoney(profile.foodAllowance),
                    "dearnessAllowance" to clampMoney(profile.dearnessAllowance),
                    "otherAllowance" to clampMoney(profile.otherAllowance),
                    "dailyOtLimitHours" to (profile.dailyOtLimitHours.takeIf { it.isFinite() }?.coerceIn(0.0, 24.0) ?: 2.0),
                    "monthlyOtLimitHours" to (profile.monthlyOtLimitHours.takeIf { it.isFinite() }?.coerceIn(0.0, 744.0) ?: 48.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existsInDb) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- SALARY HISTORY ---
    fun observeSalaryRecords(userId: String): Flow<List<SalaryRecord>> = flow {
        val path = "users/$userId/salary_records"
        emitAll(
            db.collection("users").document(userId).collection("salary_records")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SalaryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.monthKey }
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

    suspend fun saveSalaryRecord(record: SalaryRecord): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!Formatters.isValidMonthKey(record.monthKey) || !Formatters.isValidDdMmYyyy(record.effectiveDate)) {
            return Result.failure(IllegalArgumentException("মাস বা কার্যকর তারিখ সঠিক নয়।"))
        }
        val docId = record.id.ifBlank { record.monthKey }
        val docRef = db.collection("users").document(uid).collection("salary_records").document(docId)
        fun clampMoney(v: Double): Double = com.example.sromiksathi.core.util.FinancialCalculators.round2(
            com.example.sromiksathi.core.util.FinancialCalculators.sanitizeNonNegative(v)
        )
        return try {
            db.runTransaction { tx ->
            if (!tx.get(docRef).exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "monthKey" to record.monthKey,
                    "effectiveDate" to record.effectiveDate,
                    "structureYear" to record.structureYear.trim().take(20),
                    "grade" to record.grade.trim().take(40),
                    "basicSalary" to clampMoney(record.basicSalary),
                    "houseRentAllowance" to clampMoney(record.houseRentAllowance),
                    "medicalAllowance" to clampMoney(record.medicalAllowance),
                    "conveyanceAllowance" to clampMoney(record.conveyanceAllowance),
                    "foodAllowance" to clampMoney(record.foodAllowance),
                    "dearnessAllowance" to clampMoney(record.dearnessAllowance),
                    "otherAllowance" to clampMoney(record.otherAllowance),
                    "otHours" to clampMoney(record.otHours),
                    "otEarnings" to clampMoney(record.otEarnings),
                    "bonus" to clampMoney(record.bonus),
                    "deductions" to clampMoney(record.deductions),
                    "estimatedNetSalary" to clampMoney(record.estimatedNetSalary),
                    "actualSlipSalary" to clampMoney(record.actualSlipSalary),
                    "paidAmount" to clampMoney(record.paidAmount),
                    "paymentStatus" to record.paymentStatus,
                    "notes" to record.notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(docRef, payload)
            } else {
                val updates = mapOf(
                    "monthKey" to record.monthKey,
                    "effectiveDate" to record.effectiveDate,
                    "structureYear" to record.structureYear.trim().take(20),
                    "grade" to record.grade.trim().take(40),
                    "basicSalary" to clampMoney(record.basicSalary),
                    "houseRentAllowance" to clampMoney(record.houseRentAllowance),
                    "medicalAllowance" to clampMoney(record.medicalAllowance),
                    "conveyanceAllowance" to clampMoney(record.conveyanceAllowance),
                    "foodAllowance" to clampMoney(record.foodAllowance),
                    "dearnessAllowance" to clampMoney(record.dearnessAllowance),
                    "otherAllowance" to clampMoney(record.otherAllowance),
                    "otHours" to clampMoney(record.otHours),
                    "otEarnings" to clampMoney(record.otEarnings),
                    "bonus" to clampMoney(record.bonus),
                    "deductions" to clampMoney(record.deductions),
                    "estimatedNetSalary" to clampMoney(record.estimatedNetSalary),
                    "actualSlipSalary" to clampMoney(record.actualSlipSalary),
                    "paidAmount" to clampMoney(record.paidAmount),
                    "paymentStatus" to record.paymentStatus,
                    "notes" to record.notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(docRef, updates)
            }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- OVERTIME ---
    fun observeOvertimeRecords(userId: String): Flow<List<OvertimeRecord>> = flow {
        val path = "users/$userId/overtime_records"
        emitAll(
            db.collection("users").document(userId).collection("overtime_records")
                .snapshots()
                .map { snap ->
                    snap.toObjects(OvertimeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { Formatters.dateToDocId(it.date) }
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

    suspend fun saveOvertime(record: OvertimeRecord): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!Formatters.isValidDdMmYyyy(record.date)) {
            return Result.failure(IllegalArgumentException("সঠিক তারিখ (DD-MM-YYYY) লিখুন।"))
        }
        val rawTotal = (record.hours.coerceAtLeast(0).toLong() * 60L + record.minutes.coerceAtLeast(0).toLong())
        if (rawTotal <= 0L || rawTotal > 1440L) {
            return Result.failure(IllegalArgumentException("ওভারটাইম সময় ১ মিনিট থেকে ২৪ ঘণ্টার মধ্যে হতে হবে।"))
        }
        val totalMin = rawTotal.toInt()
        val safeRate = com.example.sromiksathi.core.util.FinancialCalculators.round2(
            com.example.sromiksathi.core.util.FinancialCalculators.sanitizeNonNegative(record.hourlyRate)
        )
        val safeEarnings = com.example.sromiksathi.core.util.FinancialCalculators.round2(
            com.example.sromiksathi.core.util.FinancialCalculators.sanitizeNonNegative(record.earnings)
        )
        val docRef = if (record.id.isNotBlank()) {
            db.collection("users").document(uid).collection("overtime_records").document(record.id)
        } else {
            db.collection("users").document(uid).collection("overtime_records").document()
        }
        return try {
            if (record.id.isBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "date" to record.date,
                    "monthKey" to Formatters.dateToMonthKey(record.date),
                    "hours" to (totalMin / 60),
                    "minutes" to (totalMin % 60),
                    "totalMinutes" to totalMin,
                    "hourlyRate" to safeRate,
                    "earnings" to safeEarnings,
                    "notes" to record.notes.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "date" to record.date,
                    "monthKey" to Formatters.dateToMonthKey(record.date),
                    "hours" to (totalMin / 60),
                    "minutes" to (totalMin % 60),
                    "totalMinutes" to totalMin,
                    "hourlyRate" to safeRate,
                    "earnings" to safeEarnings,
                    "notes" to record.notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteOvertime(recordId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("overtime_records").document(recordId)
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

    // --- ATTENDANCE ---
    fun observeAttendanceRecords(userId: String): Flow<List<AttendanceRecord>> = flow {
        val path = "users/$userId/attendance_records"
        emitAll(
            db.collection("users").document(userId).collection("attendance_records")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { Formatters.dateToDocId(it.date) }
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

    suspend fun saveAttendance(date: String, status: AttendanceStatus, notes: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!Formatters.isValidDdMmYyyy(date)) {
            return Result.failure(IllegalArgumentException("সঠিক তারিখ (DD-MM-YYYY) নির্বাচন করুন।"))
        }
        val docId = Formatters.dateToDocId(date)
        val docRef = db.collection("users").document(uid).collection("attendance_records").document(docId)
        return try {
            db.runTransaction { tx ->
            if (!tx.get(docRef).exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "date" to date,
                    "monthKey" to Formatters.dateToMonthKey(date),
                    "status" to status.name,
                    "notes" to notes.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(docRef, payload)
            } else {
                val updates = mapOf(
                    "date" to date,
                    "monthKey" to Formatters.dateToMonthKey(date),
                    "status" to status.name,
                    "notes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(docRef, updates)
            }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAttendance(docId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("users").document(uid).collection("attendance_records").document(docId)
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

    // --- REMOTE CONFIG WAGE STRUCTURES (with built-in 2026 & 2023 fallback) ---
    @Suppress("UNCHECKED_CAST")
    suspend fun fetchWageStructures(): List<WageStructureSpec> {
        return try {
            val snap = db.collection("app_config").document("salary_structures").get().await()
            if (!snap.exists()) return WageBoardDefaults.allDefaultStructures
            val rawList = snap.get("structures") as? List<Map<String, Any?>> ?: return WageBoardDefaults.allDefaultStructures
            val parsed = rawList.mapNotNull { map ->
                val id = map["id"] as? String ?: return@mapNotNull null
                val year = map["yearLabel"] as? String ?: ""
                val gradesRaw = map["grades"] as? List<Map<String, Any?>> ?: emptyList()
                val grades = gradesRaw.mapNotNull { g ->
                    WageGradeSpec(
                        gradeCode = g["gradeCode"] as? String ?: return@mapNotNull null,
                        titleBn = g["titleBn"] as? String ?: "",
                        titleEn = g["titleEn"] as? String ?: "",
                        announcedGross = (g["announcedGross"] as? Number)?.toDouble() ?: 0.0,
                        noteBn = g["noteBn"] as? String ?: "",
                        noteEn = g["noteEn"] as? String ?: ""
                    )
                }
                WageStructureSpec(
                    id = id,
                    yearLabel = year,
                    announcedDate = map["announcedDate"] as? String ?: "",
                    effectiveDate = map["effectiveDate"] as? String ?: "",
                    verificationStatus = map["verificationStatus"] as? String ?: "",
                    statusLabelBn = map["statusLabelBn"] as? String ?: "",
                    statusLabelEn = map["statusLabelEn"] as? String ?: "",
                    grades = grades
                )
            }
            parsed.ifEmpty { WageBoardDefaults.allDefaultStructures }
        } catch (_: Exception) {
            WageBoardDefaults.allDefaultStructures
        }
    }
}
