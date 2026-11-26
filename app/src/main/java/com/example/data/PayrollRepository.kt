package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.AppThemeStyle
import com.example.domain.BackupSnapshot
import com.example.domain.CaregiverSettings
import com.example.domain.JalaliDate
import com.example.domain.ShiftRecord
import com.example.domain.ShiftStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PayrollRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("کاربر باید ابتدا وارد حساب گوگل شود.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("حساب کاربری تغییر کرده است.")
        }
        return uid
    }

    fun observeSettings(userId: String): Flow<CaregiverSettings> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/settings/profile"
        emitAll(
            db.collection("users").document(uid)
                .collection("settings").document("profile")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CaregiverSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: CaregiverSettings(userId = uid)
                    } else {
                        CaregiverSettings(userId = uid)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllShifts(userId: String): Flow<List<ShiftRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/shifts"
        emitAll(
            db.collection("users").document(uid)
                .collection("shifts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ShiftRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.dateKey }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBackups(userId: String): Flow<List<BackupSnapshot>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/backups"
        emitAll(
            db.collection("users").document(uid)
                .collection("backups")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BackupSnapshot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSettings(userId: String, settings: CaregiverSettings): Result<Unit> {
        val docPath = "users/$userId/settings/profile"
        return try {
            val uid = requireUserId(userId)
            val safeName = settings.caregiverName.trim().ifBlank { "نرگس" }.take(60)
            val safeSalary = settings.monthlyBaseSalary.coerceIn(0L, 10_000_000_000L)
            val safeMultiplier = settings.fridayMultiplier.coerceIn(1.0, 5.0)
            val safeCurrency = if (settings.currencyUnit == "ریال") "ریال" else "تومان"
            val safePayday = settings.paydayDayOfMonth.coerceIn(1, 30)
            val safeHour = settings.dailyReminderHour.coerceIn(0, 23)
            val safeMinute = settings.dailyReminderMinute.coerceIn(0, 59)
            val safeTheme = AppThemeStyle.fromRaw(settings.themeStyle).name

            val docRef = db.collection("users").document(uid)
                .collection("settings").document("profile")

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf<String, Any>(
                    "caregiverName" to safeName,
                    "monthlyBaseSalary" to safeSalary,
                    "fridayMultiplier" to safeMultiplier,
                    "currencyUnit" to safeCurrency,
                    "paydayDayOfMonth" to safePayday,
                    "dailyReminderEnabled" to settings.dailyReminderEnabled,
                    "dailyReminderHour" to safeHour,
                    "dailyReminderMinute" to safeMinute,
                    "paydayReminderEnabled" to settings.paydayReminderEnabled,
                    "themeStyle" to safeTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf<String, Any>(
                    "userId" to uid,
                    "caregiverName" to safeName,
                    "monthlyBaseSalary" to safeSalary,
                    "fridayMultiplier" to safeMultiplier,
                    "currencyUnit" to safeCurrency,
                    "paydayDayOfMonth" to safePayday,
                    "dailyReminderEnabled" to settings.dailyReminderEnabled,
                    "dailyReminderHour" to safeHour,
                    "dailyReminderMinute" to safeMinute,
                    "paydayReminderEnabled" to settings.paydayReminderEnabled,
                    "themeStyle" to safeTheme,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertShift(
        userId: String,
        date: JalaliDate,
        fridayShift: Boolean,
        status: ShiftStatus,
        bonusAmount: Long,
        penaltyAmount: Long,
        substituteCost: Long = 0L,
        substituteName: String = "",
        note: String,
        caregiverName: String
    ): Result<Unit> {
        val shiftId = date.dateKey
        val docPath = "users/$userId/shifts/$shiftId"
        return try {
            val uid = requireUserId(userId)
            val safeBonus = bonusAmount.coerceIn(0L, 1_000_000_000L)
            val safePenalty = penaltyAmount.coerceIn(0L, 1_000_000_000L)
            val safeSubCost = substituteCost.coerceIn(0L, 1_000_000_000L)
            val safeSubName = substituteName.trim().take(60)
            val safeNote = note.trim().take(300)
            val safeCaregiver = caregiverName.trim().ifBlank { "نرگس" }.take(60)

            val docRef = db.collection("users").document(uid)
                .collection("shifts").document(shiftId)

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf<String, Any>(
                    "status" to status.name,
                    "bonusAmount" to safeBonus,
                    "penaltyAmount" to safePenalty,
                    "substituteCost" to safeSubCost,
                    "substituteName" to safeSubName,
                    "note" to safeNote,
                    "caregiverName" to safeCaregiver,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf<String, Any>(
                    "userId" to uid,
                    "dateKey" to date.dateKey,
                    "yearMonth" to date.yearMonth,
                    "jalaliYear" to date.year,
                    "jalaliMonth" to date.month,
                    "jalaliDay" to date.day,
                    "fridayShift" to fridayShift,
                    "status" to status.name,
                    "bonusAmount" to safeBonus,
                    "penaltyAmount" to safePenalty,
                    "substituteCost" to safeSubCost,
                    "substituteName" to safeSubName,
                    "note" to safeNote,
                    "caregiverName" to safeCaregiver,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteShift(userId: String, dateKey: String): Result<Unit> {
        val docPath = "users/$userId/shifts/$dateKey"
        return try {
            val uid = requireUserId(userId)
            require(dateKey.isNotBlank()) { "شناسه شیفت نامعتبر است." }
            db.collection("users").document(uid)
                .collection("shifts").document(dateKey)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createBackupSnapshot(
        userId: String,
        label: String,
        shiftCount: Int,
        totalNetPayable: Long,
        source: String
    ): Result<Unit> {
        val colPath = "users/$userId/backups"
        return try {
            val uid = requireUserId(userId)
            val safeLabel = label.trim().ifBlank { "پشتیبان ابری" }.take(80)
            val safeSource = if (source == "MANUAL") "MANUAL" else "AUTO"
            val docRef = db.collection("users").document(uid)
                .collection("backups").document()
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "label" to safeLabel,
                "shiftCount" to shiftCount.coerceIn(0, 10_000),
                "totalNetPayable" to totalNetPayable.coerceIn(0L, 100_000_000_000L),
                "source" to safeSource,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }
}
