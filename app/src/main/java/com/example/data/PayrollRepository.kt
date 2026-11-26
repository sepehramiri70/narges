package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.AppThemeStyle
import com.example.domain.BackupSnapshot
import com.example.domain.CaregiverSettings
import com.example.domain.FamilyInvite
import com.example.domain.FamilyMember
import com.example.domain.JalaliDate
import com.example.domain.ShiftRecord
import com.example.domain.ShiftStatus
import com.example.domain.WorkspaceLink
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
import java.security.SecureRandom

class PayrollRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val secureRandom = SecureRandom()

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("کاربر باید ابتدا وارد حساب گوگل شود.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("حساب کاربری تغییر کرده است.")
        }
        return uid
    }

    private fun normalizeInviteCode(raw: String): String {
        val english = raw
            .replace('۰', '0').replace('۱', '1').replace('۲', '2').replace('۳', '3').replace('۴', '4')
            .replace('۵', '5').replace('۶', '6').replace('۷', '7').replace('۸', '8').replace('۹', '9')
        return english.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
    }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(8) {
            repeat(8) {
                append(alphabet[secureRandom.nextInt(alphabet.length)])
            }
        }
    }

    fun observeWorkspaceLink(currentUserId: String): Flow<WorkspaceLink> = flow {
        val uid = requireUserId(currentUserId)
        val path = "users/$uid/workspace/active"
        emitAll(
            db.collection("users").document(uid)
                .collection("workspace").document("active")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            WorkspaceLink::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: WorkspaceLink(userId = uid, activeOwnerUid = uid)
                    } else {
                        WorkspaceLink(userId = uid, activeOwnerUid = uid)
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

    fun observeMyActiveInvite(currentUserId: String): Flow<FamilyInvite?> = flow {
        val uid = requireUserId(currentUserId)
        val path = "familyInvites"
        emitAll(
            db.collection("familyInvites")
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FamilyInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filter { it.active }
                        .maxByOrNull { it.updatedAt?.seconds ?: 0L }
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

    fun observeFamilyMembers(currentUserId: String): Flow<List<FamilyMember>> = flow {
        val uid = requireUserId(currentUserId)
        val path = "users/$uid/familyMembers"
        emitAll(
            db.collection("users").document(uid)
                .collection("familyMembers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FamilyMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.joinedAt?.seconds ?: 0L }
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

    fun observeSettings(workspaceOwnerUid: String): Flow<CaregiverSettings> = flow {
        val authUid = requireUserId()
        require(workspaceOwnerUid.isNotBlank())
        val path = "users/$workspaceOwnerUid/settings/profile"
        emitAll(
            db.collection("users").document(workspaceOwnerUid)
                .collection("settings").document("profile")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CaregiverSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: CaregiverSettings(userId = workspaceOwnerUid)
                    } else {
                        CaregiverSettings(userId = workspaceOwnerUid)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == authUid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllShifts(workspaceOwnerUid: String): Flow<List<ShiftRecord>> = flow {
        val authUid = requireUserId()
        require(workspaceOwnerUid.isNotBlank())
        val path = "users/$workspaceOwnerUid/shifts"
        emitAll(
            db.collection("users").document(workspaceOwnerUid)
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
                    if (ex != null && auth.currentUser?.uid == authUid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBackups(workspaceOwnerUid: String): Flow<List<BackupSnapshot>> = flow {
        val authUid = requireUserId()
        require(workspaceOwnerUid.isNotBlank())
        val path = "users/$workspaceOwnerUid/backups"
        emitAll(
            db.collection("users").document(workspaceOwnerUid)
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
                    if (ex != null && auth.currentUser?.uid == authUid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrRotateInviteCode(
        currentUserId: String,
        ownerName: String
    ): Result<String> {
        return try {
            val uid = requireUserId(currentUserId)
            val safeOwnerName = ownerName.trim().ifBlank { "صاحب حساب" }.take(60)

            // Disable any previously active invites owned by this user
            val existingInvites = db.collection("familyInvites")
                .whereEqualTo("ownerUid", uid)
                .get()
                .await()
            existingInvites.documents.forEach { doc ->
                if (doc.getBoolean("active") == true) {
                    doc.reference.update(
                        mapOf(
                            "active" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val newCode = generateInviteCode()
            val payload = mapOf<String, Any>(
                "ownerUid" to uid,
                "ownerName" to safeOwnerName,
                "inviteCode" to newCode,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("familyInvites").document(newCode).set(payload).await()
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "familyInvites")
            Result.failure(e)
        }
    }

    suspend fun deactivateInviteCode(
        currentUserId: String,
        inviteCode: String
    ): Result<Unit> {
        val code = normalizeInviteCode(inviteCode)
        val docPath = "familyInvites/$code"
        return try {
            requireUserId(currentUserId)
            require(code.length == 8) { "کد دعوت نامعتبر است." }
            db.collection("familyInvites").document(code)
                .update(
                    mapOf(
                        "active" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinFamilyByCode(
        currentUserId: String,
        memberName: String,
        rawCode: String
    ): Result<String> {
        val code = normalizeInviteCode(rawCode)
        if (code.length != 8) {
            return Result.failure(IllegalArgumentException("کد دعوت باید ۸ کاراکتر حروف انگلیسی و عدد باشد."))
        }
        return try {
            val uid = requireUserId(currentUserId)
            val inviteSnap = db.collection("familyInvites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("کد دعوت یافت نشد. لطفاً کد را دقیق بررسی کنید."))
            }
            val invite = inviteSnap.toObject(
                FamilyInvite::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalArgumentException("کد دعوت نامعتبر است."))

            if (!invite.active) {
                return Result.failure(IllegalArgumentException("این کد دعوت غیرفعال شده است. از صاحب حساب کد جدید بگیرید."))
            }
            if (invite.ownerUid == uid) {
                return Result.failure(IllegalArgumentException("این کد متعلق به حساب خودتان است."))
            }

            val safeMemberName = memberName.trim().ifBlank { "عضو خانواده" }.take(60)
            val safeOwnerName = invite.ownerName.trim().ifBlank { "خانواده" }.take(60)

            // 1. Register as approved member on owner's workspace (validated against active invite in Firestore rules)
            val memberRef = db.collection("users").document(invite.ownerUid)
                .collection("familyMembers").document(uid)
            val memberPayload = mapOf<String, Any>(
                "ownerUid" to invite.ownerUid,
                "memberUid" to uid,
                "memberName" to safeMemberName,
                "inviteCode" to code,
                "joinedAt" to FieldValue.serverTimestamp()
            )
            memberRef.set(memberPayload).await()

            // 2. Point current user's active workspace to ownerUid
            val linkRef = db.collection("users").document(uid)
                .collection("workspace").document("active")
            val linkPayload = mapOf<String, Any>(
                "userId" to uid,
                "activeOwnerUid" to invite.ownerUid,
                "ownerName" to safeOwnerName,
                "inviteCode" to code,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            linkRef.set(linkPayload).await()

            Result.success(safeOwnerName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "familyInvites/$code")
            Result.failure(e)
        }
    }

    suspend fun leaveSharedWorkspace(
        currentUserId: String,
        currentActiveOwnerUid: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId(currentUserId)
            // Switch active pointer back to own personal workspace first
            val linkRef = db.collection("users").document(uid)
                .collection("workspace").document("active")
            linkRef.set(
                mapOf<String, Any>(
                    "userId" to uid,
                    "activeOwnerUid" to uid,
                    "ownerName" to "",
                    "inviteCode" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Clean up membership record from the shared owner if applicable
            if (currentActiveOwnerUid.isNotBlank() && currentActiveOwnerUid != uid) {
                runCatching {
                    db.collection("users").document(currentActiveOwnerUid)
                        .collection("familyMembers").document(uid)
                        .delete()
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$currentUserId/workspace/active")
            Result.failure(e)
        }
    }

    suspend fun removeFamilyMember(
        ownerUid: String,
        memberUid: String
    ): Result<Unit> {
        val docPath = "users/$ownerUid/familyMembers/$memberUid"
        return try {
            val uid = requireUserId(ownerUid)
            require(memberUid.isNotBlank()) { "شناسه عضو نامعتبر است." }
            db.collection("users").document(uid)
                .collection("familyMembers").document(memberUid)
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

    suspend fun saveSettings(workspaceOwnerUid: String, settings: CaregiverSettings): Result<Unit> {
        val docPath = "users/$workspaceOwnerUid/settings/profile"
        return try {
            val authUid = requireUserId()
            require(workspaceOwnerUid.isNotBlank())
            val safeName = settings.caregiverName.trim().ifBlank { "نرگس" }.take(60)
            val safeSalary = settings.monthlyBaseSalary.coerceIn(0L, 10_000_000_000L)
            val safeMultiplier = settings.fridayMultiplier.coerceIn(1.0, 5.0)
            val safeCurrency = if (settings.currencyUnit == "ریال") "ریال" else "تومان"
            val safePayday = settings.paydayDayOfMonth.coerceIn(1, 30)
            val safeHour = settings.dailyReminderHour.coerceIn(0, 23)
            val safeMinute = settings.dailyReminderMinute.coerceIn(0, 59)
            val safeTheme = AppThemeStyle.fromRaw(settings.themeStyle).name

            val docRef = db.collection("users").document(workspaceOwnerUid)
                .collection("settings").document("profile")

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf<String, Any>(
                    "updatedByUid" to authUid,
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
                    "userId" to workspaceOwnerUid,
                    "updatedByUid" to authUid,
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
        workspaceOwnerUid: String,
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
        val docPath = "users/$workspaceOwnerUid/shifts/$shiftId"
        return try {
            val authUid = requireUserId()
            require(workspaceOwnerUid.isNotBlank())
            val safeBonus = bonusAmount.coerceIn(0L, 1_000_000_000L)
            val safePenalty = penaltyAmount.coerceIn(0L, 1_000_000_000L)
            val safeSubCost = substituteCost.coerceIn(0L, 1_000_000_000L)
            val safeSubName = substituteName.trim().take(60)
            val safeNote = note.trim().take(300)
            val safeCaregiver = caregiverName.trim().ifBlank { "نرگس" }.take(60)

            val docRef = db.collection("users").document(workspaceOwnerUid)
                .collection("shifts").document(shiftId)

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf<String, Any>(
                    "updatedByUid" to authUid,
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
                    "userId" to workspaceOwnerUid,
                    "updatedByUid" to authUid,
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

    suspend fun deleteShift(workspaceOwnerUid: String, dateKey: String): Result<Unit> {
        val docPath = "users/$workspaceOwnerUid/shifts/$dateKey"
        return try {
            requireUserId()
            require(workspaceOwnerUid.isNotBlank())
            require(dateKey.isNotBlank()) { "شناسه شیفت نامعتبر است." }
            db.collection("users").document(workspaceOwnerUid)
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
        workspaceOwnerUid: String,
        label: String,
        shiftCount: Int,
        totalNetPayable: Long,
        source: String
    ): Result<Unit> {
        val colPath = "users/$workspaceOwnerUid/backups"
        return try {
            val authUid = requireUserId()
            require(workspaceOwnerUid.isNotBlank())
            val safeLabel = label.trim().ifBlank { "پشتیبان ابری" }.take(80)
            val safeSource = if (source == "MANUAL") "MANUAL" else "AUTO"
            val docRef = db.collection("users").document(workspaceOwnerUid)
                .collection("backups").document()
            val payload = mapOf<String, Any>(
                "userId" to workspaceOwnerUid,
                "updatedByUid" to authUid,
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
