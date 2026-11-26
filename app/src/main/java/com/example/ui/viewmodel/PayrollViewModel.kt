package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocalPreferences
import com.example.data.PayrollRepository
import com.example.domain.AppThemeStyle
import com.example.domain.BackupSnapshot
import com.example.domain.CaregiverSettings
import com.example.domain.JalaliCalendar
import com.example.domain.JalaliDate
import com.example.domain.JalaliYearMonth
import com.example.domain.MonthlyPayrollSummary
import com.example.domain.MonthlyTrendPoint
import com.example.domain.SalaryCalculator
import com.example.domain.ShiftRecord
import com.example.domain.ShiftStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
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
        val syncing: Boolean = false
    ) : PayrollUiState

    data class Error(val message: String) : PayrollUiState
}

class PayrollViewModel(
    private val repository: PayrollRepository,
    private val localPrefs: LocalPreferences,
    private val currentUserId: String,
    private val onSettingsSynced: (CaregiverSettings) -> Unit
) : ViewModel() {

    private val todayDate: JalaliDate = JalaliCalendar.today()
    private val _selectedMonth = MutableStateFlow(JalaliYearMonth(todayDate.year, todayDate.month))
    val selectedMonth: StateFlow<JalaliYearMonth> = _selectedMonth.asStateFlow()

    private val _isMutating = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var autoBackupAttemptedThisSession = false

    private val settingsFlow = repository.observeSettings(currentUserId)
    private val shiftsFlow = repository.observeAllShifts(currentUserId)
    private val backupsFlow = repository.observeBackups(currentUserId)

    val uiState: StateFlow<PayrollUiState> = combine(
        settingsFlow,
        shiftsFlow,
        backupsFlow,
        _selectedMonth,
        _isMutating
    ) { settings, shifts, backups, month, mutating ->
        onSettingsSynced(settings)
        val summary = SalaryCalculator.calculateMonthlySummary(month, settings, shifts)
        val trend = SalaryCalculator.calculateSixMonthTrend(month, settings, shifts)
        val todayShift = shifts.firstOrNull { it.dateKey == todayDate.dateKey }
        val daysToPayday = JalaliCalendar.daysUntilPayday(todayDate, settings.paydayDayOfMonth)

        maybeTriggerDailyAutoBackup(shifts.size, summary.netPayableSalary)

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
            syncing = mutating
        ) as PayrollUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing payroll streams", rootError)
            emit(PayrollUiState.Error(rootError.localizedMessage ?: "خطا در همگام‌سازی ابری داده‌ها"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = PayrollUiState.Loading
        )

    private fun maybeTriggerDailyAutoBackup(shiftCount: Int, netPayable: Long) {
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
                userId = currentUserId,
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
                userId = currentUserId,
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
        val month = ready.selectedMonth
        val maxDays = JalaliCalendar.daysInMonth(month.year, month.month)
        val clampedStart = startDay.coerceIn(1, maxDays)
        val targetCount = dayCount.coerceIn(1, 31)

        // Collect target dates starting from startDay within the month (and rolling into next month if needed)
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
                    userId = currentUserId,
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
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteShift(currentUserId, date.dateKey)
            _isMutating.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("ثبت روز ${date.formatPersianShort()} پاک شد.") },
                onFailure = { _messages.tryEmit("خطا در حذف ثبت روز.") }
            )
        }
    }

    fun updateSettings(updated: CaregiverSettings) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveSettings(currentUserId, updated)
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
        val cal = Calendar.getInstance()
        val timeText = JalaliCalendar.formatTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        val label = "پشتیبان دستی ${todayDate.formatPersianShort()} ساعت $timeText"
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createBackupSnapshot(
                userId = currentUserId,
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

    fun notifyMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    private companion object {
        const val TAG = "PayrollVM"
    }
}
