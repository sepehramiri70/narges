package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ShiftStatus(val persianLabel: String, val shortLabel: String) {
    PRESENT("حاضر (شیفت کامل)", "حاضر"),
    ABSENT("غایب (کسر از حقوق)", "غایب"),
    PAID_LEAVE("مرخصی (بدون حقوق)", "مرخصی"),
    UNPAID_LEAVE("مرخصی (پرستار جایگزین)", "مرخصی"),
    OFF("تعطیل / ثبت‌نشده", "تعطیل");

    companion object {
        fun fromRaw(raw: String?): ShiftStatus {
            return entries.firstOrNull { it.name == raw } ?: OFF
        }
    }
}

enum class AppThemeStyle(
    val persianTitle: String,
    val darkTheme: Boolean
) {
    PERSIAN_TEAL_LIGHT("فیروزه‌ای کلاسیک (روشن)", false),
    PERSIAN_TEAL_DARK("فیروزه‌ای شب (تاریک)", true),
    WARM_SAND_LIGHT("شنی و طلایی (روشن)", false),
    MIDNIGHT_GOLD_DARK("شب طلایی (تاریک)", true),
    EMERALD_SAGE_LIGHT("زمردی آرام (روشن)", false),
    AMOLED_NOIR_DARK("مشکی خالص (تاریک)", true);

    companion object {
        fun fromRaw(raw: String?): AppThemeStyle {
            return entries.firstOrNull { it.name == raw } ?: PERSIAN_TEAL_LIGHT
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CaregiverSettings(
    @DocumentId val id: String = "profile",
    val userId: String = "",
    val updatedByUid: String = "",
    val caregiverName: String = "نرگس",
    val monthlyBaseSalary: Long = 15_000_000L,
    val fridayMultiplier: Double = 1.5,
    val currencyUnit: String = "تومان",
    val paydayDayOfMonth: Int = 1,
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 0,
    val paydayReminderEnabled: Boolean = true,
    val themeStyle: String = AppThemeStyle.PERSIAN_TEAL_LIGHT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTheme(): AppThemeStyle = AppThemeStyle.fromRaw(themeStyle)
}

@Keep
@IgnoreExtraProperties
data class ShiftRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val updatedByUid: String = "",
    val dateKey: String = "",
    val yearMonth: String = "",
    val jalaliYear: Int = 1405,
    val jalaliMonth: Int = 1,
    val jalaliDay: Int = 1,
    val fridayShift: Boolean = false,
    val status: String = ShiftStatus.OFF.name,
    val bonusAmount: Long = 0L,
    val penaltyAmount: Long = 0L,
    val substituteCost: Long = 0L,
    val substituteName: String = "",
    val note: String = "",
    val caregiverName: String = "نرگس",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): ShiftStatus = ShiftStatus.fromRaw(status)

    fun toJalaliDate(): JalaliDate = JalaliDate(jalaliYear, jalaliMonth, jalaliDay)
}

@Keep
@IgnoreExtraProperties
data class BackupSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val updatedByUid: String = "",
    val label: String = "",
    val shiftCount: Long = 0L,
    val totalNetPayable: Long = 0L,
    val source: String = "AUTO",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceLink(
    @DocumentId val id: String = "active",
    val userId: String = "",
    val activeOwnerUid: String = "",
    val ownerName: String = "",
    val inviteCode: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyInvite(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val inviteCode: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUid: String = "",
    val memberName: String = "",
    val inviteCode: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null
)

data class DailyWageBreakdown(
    val date: JalaliDate,
    val isFriday: Boolean,
    val record: ShiftRecord?,
    val status: ShiftStatus,
    val baseOrOvertimePay: Long,
    val deduction: Long,
    val substituteCost: Long,
    val substituteName: String,
    val bonus: Long,
    val penalty: Long,
    val netDayImpact: Long
)

data class MonthlyPayrollSummary(
    val yearMonth: JalaliYearMonth,
    val caregiverName: String,
    val currencyUnit: String,
    val monthlyBaseSalary: Long,
    val fridayMultiplier: Double,
    val regularWorkingDaysInMonth: Int,
    val fridaysInMonth: Int,
    val dailyWage: Long,
    val fridayDailyWage: Long,
    val presentRegularDays: Int,
    val leaveWithSubstituteDays: Int,
    val absentDays: Int,
    val unloggedRegularDays: Int,
    val fridayWorkedDays: Int,
    val substituteDeductions: Long,
    val absenceDeductions: Long,
    val totalLeaveAndAbsenceDeductions: Long,
    val fridayOvertimePay: Long,
    val totalBonuses: Long,
    val totalPenalties: Long,
    val netPayableSalary: Long,
    val earnedSoFarLoggedOnly: Long,
    val dailyBreakdowns: List<DailyWageBreakdown>
)

data class MonthlyTrendPoint(
    val yearMonth: JalaliYearMonth,
    val netPayable: Long,
    val fridayPay: Long,
    val deductions: Long,
    val loggedDaysCount: Int
)
