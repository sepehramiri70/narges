package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocalPreferences
import com.example.data.PayrollRepository
import com.example.domain.AppThemeStyle
import com.example.domain.BackupSnapshot
import com.example.domain.CaregiverSettings
import com.example.domain.FamilyInvite
import com.example.domain.FamilyMember
import com.example.domain.JalaliCalendar
import com.example.domain.JalaliDate
import com.example.domain.JalaliYearMonth
import com.example.domain.MonthlyPayrollSummary
import com.example.domain.MonthlyTrendPoint
import com.example.domain.SalaryCalculator
import com.example.domain.ShiftRecord
import com.example.domain.ShiftStatus
import com.example.domain.WorkspaceLink
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface PayrollUiState {
    data object Loading : PayrollUiState
    data class Ready(
        val settings: CaregiverSettings,
        val selectedMonth: JalaliYearMonth,
        val today: JalaliDate,
        val todayShift: ShiftRecord?,
        val summary: MonthlyPayrollSummary,
        val sixMonthTrend: List<MonthlyTrendPoint>,
        val allShifts: List<ShiftRecord>,
        val backups: List<BackupSnapshot>,
        val daysUntilPayday: Int,
        val syncing: Boolean = false,
        val activeOwnerUid: String = "",
        val sharedWorkspaceActive: Boolean = false,
        val sharedOwnerName: String = "",
        val myActiveInviteCode: String? = null,
        val familyMembers: List<FamilyMember> = emptyList()
    ) : PayrollUiState

    data class Error(
        val message: String,
        val canLeaveSharedWorkspace: Boolean = false
    ) : PayrollUiState
}

private data class WorkspaceSnapshotBundle(
    val link: WorkspaceLink,
    val settings: CaregiverSettings,
    val shifts: List<ShiftRecord>,
    val backups: List<BackupSnapshot>
)

private data class FamilyMetaBundle(
    val myInvite: FamilyInvite?,
    val members: List<FamilyMember>
)

@OptIn(ExperimentalCoroutinesApi::class)
class PayrollViewModel(
    private val repository: PayrollRepository,
    private val localPrefs: LocalPreferences,
    private val currentUserId: String,
    private val currentUserDisplayName: String,
    private val onSettingsSynced: (CaregiverSettings) -> Unit
) : ViewModel() {

    private val todayDate: JalaliDate = JalaliCalendar.today()
    private val _selectedMonth = MutableStateFlow(JalaliYearMonth(todayDate.year, todayDate.month))
    val selectedMonth: StateFlow<JalaliYearMonth> = _selectedMonth.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    private val _retryTrigger = MutableStateFlow(0)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var autoBackupAttemptedThisSession = false
    private var lastKnownActiveOwnerUid: String = currentUserId

    private val workspaceBundleFlow = _retryTrigger.flatMapLatest {
        repository.observeWorkspaceLink(currentUserId).flatMapLatest { link ->
            val targetOwnerUid = link.activeOwnerUid.ifBlank { currentUserId }
            lastKnownActiveOwnerUid = targetOwnerUid
            combine(
                repository.observeSettings(targetOwnerUid),
                repository.observeAllShifts(targetOwnerUid),
                repository.observeBackups(targetOwnerUid)
            ) { settings, shifts, backups ->
                WorkspaceSnapshotBundle(
                    link = link,
                    settings = settings,
                    shifts = shifts,
                    backups = backups
                )
            }
        }
    }

    private val familyMetaFlow = combine(
        repository.observeMyActiveInvite(currentUserId).catch { emit(null) },
        repository.observeFamilyMembers(currentUserId).catch { emit(emptyList()) }
    ) { myInvite, members ->
        FamilyMetaBundle(myInvite = myInvite, members = members)
    }

    val uiState: StateFlow<PayrollUiState> = combine(
        workspaceBundleFlow,
        familyMetaFlow,
        _selectedMonth,
        _isMutating
    ) { bundle, familyMeta, month, mutating ->
        val settings = bundle.settings
        val shifts = bundle.shifts
        val backups = bundle.backups
        val activeOwnerUid = bundle.link.activeOwnerUid.ifBlank { currentUserId }
        val isShared = activeOwnerUid != currentUserId

        onSettingsSynced(settings)
        val summary = SalaryCalculator.calculateMonthlySummary(month, settings, shifts)
        val trend = SalaryCalculator.calculateSixMonthTrend(month, settings, shifts)
        val todayShift = shifts.firstOrNull { it.dateKey == todayDate.dateKey }
        val daysToPayday = JalaliCalendar.daysUntilPayday(todayDate, settings.paydayDayOfMonth)

        maybeTriggerDailyAutoBackup(activeOwnerUid, shifts.size, summary.netPayableSalary)

        PayrollUiState.Ready(
            settings = settings,
            selectedMonth = month,
            today = todayDate,
            todayShift = todayShift,
            summary = summary,
            sixMonthTrend = trend,
            allShifts = shifts,
            backups = backups,
            daysUntilPayday = daysToPayday,
            syncing = mutating,
            activeOwnerUid = activeOwnerUid,
            sharedWorkspaceActive = isShared,
            sharedOwnerName = bundle.link.ownerName.ifBlank { "خانواده" },
            myActiveInviteCode = familyMeta.myInvite?.inviteCode,
            familyMembers = familyMeta.members
        ) as PayrollUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing payroll streams", rootError)
            val wasShared = lastKnownActiveOwnerUid != currentUserId
            val userMsg = if (wasShared && firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                "دسترسی شما به فضای مشترک خانوادگی لغو شده است. می‌توانید به فضای شخصی خودتان برگردید."
            } else {
                rootError.localizedMessage ?: "خطا در همگام‌سازی ابری داده‌ها"
            }
            emit(
                PayrollUiState.Error(
                    message = userMsg,
                    canLeaveSharedWorkspace = wasShared
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = PayrollUiState.Loading
        )

    private fun activeWorkspaceOwnerUid(): String {
        val ready = uiState.value as? PayrollUiState.Ready
        return ready?.activeOwnerUid?.ifBlank { currentUserId } ?: lastKnownActiveOwnerUid
    }

    private fun maybeTriggerDailyAutoBackup(workspaceOwnerUid: String, shiftCount: Int, netPayable: Long) {
        if (autoBackupAttemptedThisSession || shiftCount == 0) return
        val lastBackupKey = localPrefs.getLastAutoBackupDateKey()
        if (lastBackupKey == todayDate.dateKey) {
            autoBackupAttemptedThisSession = true
            return
        }
        autoBackupAttemptedThisSession = true
        localPrefs.setLastAutoBackupDateKey(todayDate.dateKey)
        val cal = Calendar.getInstance()
        val timeText = JalaliCalendar.formatTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        val label = "پشتیبان خودکار ${todayDate.formatPersianShort()} ساعت $timeText"
        viewModelScope.launch {
            repository.createBackupSnapshot(
                workspaceOwnerUid = workspaceOwnerUid,
                label = label,
                shiftCount = shiftCount,
                totalNetPayable = netPayable,
                source = "AUTO"
            )
        }
    }

    fun selectPreviousMonth() {
        _selectedMonth.value = _selectedMonth.value.previousMonth()
    }

    fun selectNextMonth() {
        _selectedMonth.value = _selectedMonth.value.nextMonth()
    }

    fun selectMonth(yearMonth: JalaliYearMonth) {
        _selectedMonth.value = yearMonth
    }

    fun jumpToCurrentMonth() {
        _selectedMonth.value = JalaliYearMonth(todayDate.year, todayDate.month)
    }

    fun quickLogToday(status: ShiftStatus) {
        val ready = uiState.value as? PayrollUiState.Ready ?: return
        val existing = ready.todayShift
        saveShift(
            date = ready.today,
            status = status,
            bonusAmount = existing?.bonusAmount ?: 0L,
            penaltyAmount = existing?.penaltyAmount ?: 0L,
            substituteCost = if (status == ShiftStatus.PRESENT || status == ShiftStatus.OFF) 0L else existing?.substituteCost ?: 0L,
            substituteName = if (status == ShiftStatus.PRESENT || status == ShiftStatus.OFF) "" else existing?.substituteName ?: "",
            note = existing?.note ?: ""
        )
    }

    fun saveShift(
        date: JalaliDate,
        status: ShiftStatus,
        bonusAmount: Long,
        penaltyAmount: Long,
        substituteCost: Long = 0L,
        substituteName: String = "",
        note: String
    ) {
        val ready = uiState.value as? PayrollUiState.Ready ?: return
        val targetOwnerUid = activeWorkspaceOwnerUid()
        val isFri = JalaliCalendar.isFriday(date)
        val effectiveSubCost = if (status == ShiftStatus.UNPAID_LEAVE || status == ShiftStatus.ABSENT) {
            substituteCost.coerceAtLeast(0L)
        } else 0L
        val effectiveSubName = if (status == ShiftStatus.UNPAID_LEAVE || status == ShiftStatus.ABSENT) {
            substituteName
        } else ""

        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.upsertShift(
                workspaceOwnerUid = targetOwnerUid,
                date = date,
                fridayShift = isFri,
                status = status,
                bonusAmount = bonusAmount,
                penaltyAmount = penaltyAmount,
                substituteCost = effectiveSubCost,
                substituteName = effectiveSubName,
                note = note,
                caregiverName = ready.settings.caregiverName
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    val label = when {
                        isFri && status == ShiftStatus.PRESENT -> "شیفت جمعه (۱.۵×)"
                        effectiveSubCost > 0L -> "مرخصی با جایگزین (${JalaliCalendar.formatMoney(effectiveSubCost, ready.settings.currencyUnit)})"
                        else -> status.shortLabel
                    }
                    _messages.tryEmit("وضعیت ${date.formatPersianShort()} به «$label» ذخیره شد.")
                },
                onFailure = {
                    _messages.tryEmit("خطا در ذخیره شیفت. لطفاً دوباره تلاش کنید.")
                }
            )
        }
    }

    fun recordMultiDayLeave(
        startDay: Int,
        dayCount: Int,
        totalSubstituteCost: Long,
        substituteName: String,
        includeFridays: Boolean,
        note: String
    ) {
        val ready = uiState.value as? PayrollUiState.Ready ?: return
        val targetOwnerUid = activeWorkspaceOwnerUid()
        val month = ready.selectedMonth
        val maxDays = JalaliCalendar.daysInMonth(month.year, month.month)
        val clampedStart = startDay.coerceIn(1, maxDays)
        val targetCount = dayCount.coerceIn(1, 31)

        val dates = mutableListOf<JalaliDate>()
        var curYear = month.year
        var curMonth = month.month
        var curDay = clampedStart
        var safety = 0
        while (dates.size < targetCount && safety < 62) {
            safety++
            val candidate = JalaliDate(curYear, curMonth, curDay)
            if (includeFridays || !JalaliCalendar.isFriday(candidate)) {
                dates.add(candidate)
            }
            val dim = JalaliCalendar.daysInMonth(curYear, curMonth)
            if (curDay < dim) {
                curDay++
            } else {
                val nextYm = JalaliYearMonth(curYear, curMonth).nextMonth()
                curYear = nextYm.year
                curMonth = nextYm.month
                curDay = 1
            }
        }

        if (dates.isEmpty()) return

        val safeTotal = totalSubstituteCost.coerceAtLeast(0L)
        val perDay = safeTotal / dates.size
        val remainder = safeTotal % dates.size
        val cleanSubName = substituteName.trim().ifBlank { "پرستار جایگزین" }
        val cleanNote = note.trim().ifBlank {
            "مرخصی ${JalaliCalendar.toPersianDigits(dates.size.toString())} روزه • پرستار جایگزین: $cleanSubName"
        }

        viewModelScope.launch {
            _isMutating.value = true
            var allOk = true
            dates.forEachIndexed { idx, d ->
                val dayCost = perDay + if (idx == 0) remainder else 0L
                val res = repository.upsertShift(
                    workspaceOwnerUid = targetOwnerUid,
                    date = d,
                    fridayShift = JalaliCalendar.isFriday(d),
                    status = ShiftStatus.UNPAID_LEAVE,
                    bonusAmount = 0L,
                    penaltyAmount = 0L,
                    substituteCost = dayCost,
                    substituteName = cleanSubName,
                    note = cleanNote,
                    caregiverName = ready.settings.caregiverName
                )
                if (res.isFailure) allOk = false
            }
            _isMutating.value = false
            if (allOk) {
                _messages.tryEmit(
                    "مرخصی ${JalaliCalendar.toPersianDigits(dates.size.toString())} روزه ثبت شد و ${JalaliCalendar.formatMoney(safeTotal, ready.settings.currencyUnit)} هزینه جایگزین از حقوق کسر گردید."
                )
            } else {
                _messages.tryEmit("خطا در ثبت بخشی از روزهای مرخصی. لطفاً دوباره بررسی کنید.")
            }
        }
    }

    fun deleteShift(date: JalaliDate) {
        val targetOwnerUid = activeWorkspaceOwnerUid()
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteShift(targetOwnerUid, date.dateKey)
            _isMutating.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("ثبت روز ${date.formatPersianShort()} پاک شد.") },
                onFailure = { _messages.tryEmit("خطا در حذف ثبت روز.") }
            )
        }
    }

    fun updateSettings(updated: CaregiverSettings) {
        val targetOwnerUid = activeWorkspaceOwnerUid()
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveSettings(targetOwnerUid, updated)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    onSettingsSynced(updated)
                    _messages.tryEmit("تنظیمات ذخیره و در فضای ابری همگام‌سازی شد.")
                },
                onFailure = {
                    _messages.tryEmit("خطا در ذخیره تنظیمات.")
                }
            )
        }
    }

    fun updateTheme(themeStyle: AppThemeStyle) {
        localPrefs.setThemeStyle(themeStyle)
        val ready = uiState.value as? PayrollUiState.Ready ?: return
        updateSettings(ready.settings.copy(themeStyle = themeStyle.name))
    }

    fun createManualBackup() {
        val ready = uiState.value as? PayrollUiState.Ready ?: return
        val targetOwnerUid = activeWorkspaceOwnerUid()
        val cal = Calendar.getInstance()
        val timeText = JalaliCalendar.formatTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        val label = "پشتیبان دستی ${todayDate.formatPersianShort()} ساعت $timeText"
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createBackupSnapshot(
                workspaceOwnerUid = targetOwnerUid,
                label = label,
                shiftCount = ready.allShifts.size,
                totalNetPayable = ready.summary.netPayableSalary,
                source = "MANUAL"
            )
            _isMutating.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("نسخه پشتیبان ابری با موفقیت ثبت شد.") },
                onFailure = { _messages.tryEmit("خطا در ایجاد پشتیبان ابری.") }
            )
        }
    }

    // --- Family Sharing Actions ---

    fun createOrRotateInviteCode() {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createOrRotateInviteCode(
                currentUserId = currentUserId,
                ownerName = currentUserDisplayName
            )
            _isMutating.value = false
            result.fold(
                onSuccess = { code ->
                    _messages.tryEmit("کد دعوت خانوادگی ساخته شد: $code")
                },
                onFailure = {
                    _messages.tryEmit("خطا در ساخت کد دعوت. لطفاً دوباره تلاش کنید.")
                }
            )
        }
    }

    fun disableInviteCode(code: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deactivateInviteCode(currentUserId, code)
            _isMutating.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("کد دعوت غیرفعال شد.") },
                onFailure = { _messages.tryEmit("خطا در غیرفعال کردن کد دعوت.") }
            )
        }
    }

    fun joinFamilyWorkspace(rawCode: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.joinFamilyByCode(
                currentUserId = currentUserId,
                memberName = currentUserDisplayName,
                rawCode = rawCode
            )
            _isMutating.value = false
            result.fold(
                onSuccess = { ownerName ->
                    _messages.tryEmit("با موفقیت به فضای خانوادگی «$ownerName» متصل شدید!")
                },
                onFailure = { err ->
                    _messages.tryEmit(err.message ?: "خطا در اتصال با کد دعوت.")
                }
            )
        }
    }

    fun leaveSharedWorkspace() {
        val currentOwner = lastKnownActiveOwnerUid
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.leaveSharedWorkspace(
                currentUserId = currentUserId,
                currentActiveOwnerUid = currentOwner
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    lastKnownActiveOwnerUid = currentUserId
                    _retryTrigger.value += 1
                    _messages.tryEmit("به فضای شخصی خودتان برگشتید.")
                },
                onFailure = {
                    _messages.tryEmit("خطا در خروج از فضای مشترک.")
                }
            )
        }
    }

    fun removeFamilyMember(memberUid: String, memberName: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.removeFamilyMember(currentUserId, memberUid)
            _isMutating.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("دسترسی «$memberName» لغو شد.") },
                onFailure = { _messages.tryEmit("خطا در حذف عضو خانواده.") }
            )
        }
    }

    fun notifyMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    private companion object {
        const val TAG = "PayrollVM"
    }
}
