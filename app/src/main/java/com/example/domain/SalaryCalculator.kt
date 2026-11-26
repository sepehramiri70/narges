package com.example.domain

import kotlin.math.roundToLong

object SalaryCalculator {

    fun calculateMonthlySummary(
        yearMonth: JalaliYearMonth,
        settings: CaregiverSettings,
        allShifts: List<ShiftRecord>
    ): MonthlyPayrollSummary {
        val monthDates = JalaliCalendar.allDatesInMonth(yearMonth)
        val regularDaysCount = monthDates.count { !JalaliCalendar.isFriday(it) }.coerceAtLeast(1)
        val fridaysCount = monthDates.count { JalaliCalendar.isFriday(it) }

        val dailyWageExact = settings.monthlyBaseSalary.toDouble() / regularDaysCount.toDouble()
        val dailyWageRounded = dailyWageExact.roundToLong()
        val fridayWageExact = dailyWageExact * settings.fridayMultiplier
        val fridayWageRounded = fridayWageExact.roundToLong()

        val shiftsByKey = allShifts
            .filter { it.yearMonth == yearMonth.key }
            .associateBy { it.dateKey }

        var presentRegular = 0
        var leaveWithSubstitute = 0
        var absentWithoutSub = 0
        var unloggedRegular = 0
        var fridayWorked = 0
        var substituteDeductions = 0L
        var standardAbsenceDays = 0
        var totalBonuses = 0L
        var totalPenalties = 0L

        val breakdowns = monthDates.map { date ->
            val isFri = JalaliCalendar.isFriday(date)
            val record = shiftsByKey[date.dateKey]
            val status = record?.resolvedStatus() ?: ShiftStatus.OFF
            val bonus = (record?.bonusAmount ?: 0L).coerceAtLeast(0L)
            val penalty = (record?.penaltyAmount ?: 0L).coerceAtLeast(0L)
            val subCost = (record?.substituteCost ?: 0L).coerceAtLeast(0L)
            val subName = record?.substituteName ?: ""

            totalBonuses += bonus
            totalPenalties += penalty

            val pay: Long
            val deduction: Long
            val appliedSubCost: Long

            if (isFri) {
                when (status) {
                    ShiftStatus.PRESENT -> {
                        fridayWorked++
                        pay = fridayWageRounded
                        deduction = 0L
                        appliedSubCost = 0L
                    }
                    ShiftStatus.UNPAID_LEAVE, ShiftStatus.PAID_LEAVE -> {
                        pay = 0L
                        if (subCost > 0L) {
                            leaveWithSubstitute++
                            substituteDeductions += subCost
                            deduction = subCost
                            appliedSubCost = subCost
                        } else {
                            deduction = 0L
                            appliedSubCost = 0L
                        }
                    }
                    ShiftStatus.ABSENT, ShiftStatus.OFF -> {
                        pay = 0L
                        deduction = 0L
                        appliedSubCost = 0L
                    }
                }
            } else {
                when (status) {
                    ShiftStatus.PRESENT -> {
                        presentRegular++
                        pay = dailyWageRounded
                        deduction = 0L
                        appliedSubCost = 0L
                    }
                    // Leave with substitute caregiver: deducts the entered substitute caregiver cost,
                    // or falls back to 1x standard daily wage if left blank.
                    ShiftStatus.UNPAID_LEAVE, ShiftStatus.PAID_LEAVE -> {
                        pay = 0L
                        if (subCost > 0L) {
                            leaveWithSubstitute++
                            substituteDeductions += subCost
                            deduction = subCost
                            appliedSubCost = subCost
                        } else {
                            absentWithoutSub++
                            standardAbsenceDays++
                            deduction = dailyWageRounded
                            appliedSubCost = 0L
                        }
                    }
                    // Absence (deduct from salary): strictly deducts only that 1 day's regular daily wage;
                    // never adds or deducts any substitute caregiver amount.
                    ShiftStatus.ABSENT -> {
                        pay = 0L
                        absentWithoutSub++
                        standardAbsenceDays++
                        deduction = dailyWageRounded
                        appliedSubCost = 0L
                    }
                    ShiftStatus.OFF -> {
                        unloggedRegular++
                        pay = 0L
                        deduction = 0L
                        appliedSubCost = 0L
                    }
                }
            }

            DailyWageBreakdown(
                date = date,
                isFriday = isFri,
                record = record,
                status = status,
                baseOrOvertimePay = pay,
                deduction = deduction,
                substituteCost = appliedSubCost,
                substituteName = if (status == ShiftStatus.ABSENT) "" else subName,
                bonus = bonus,
                penalty = penalty,
                netDayImpact = pay - deduction + bonus - penalty
            )
        }

        val absenceDeductions = (standardAbsenceDays * dailyWageExact).roundToLong()
        val totalLeaveAndAbsenceDeductions = substituteDeductions + absenceDeductions
        val fridayOvertimePay = (fridayWorked * fridayWageExact).roundToLong()

        val rawNetPayable = settings.monthlyBaseSalary -
            totalLeaveAndAbsenceDeductions +
            fridayOvertimePay +
            totalBonuses -
            totalPenalties
        val netPayable = rawNetPayable.coerceAtLeast(0L)

        val earnedLogged = (presentRegular * dailyWageExact).roundToLong() +
            fridayOvertimePay +
            totalBonuses -
            totalPenalties

        return MonthlyPayrollSummary(
            yearMonth = yearMonth,
            caregiverName = settings.caregiverName.ifBlank { "نرگس" },
            currencyUnit = settings.currencyUnit,
            monthlyBaseSalary = settings.monthlyBaseSalary,
            fridayMultiplier = settings.fridayMultiplier,
            regularWorkingDaysInMonth = regularDaysCount,
            fridaysInMonth = fridaysCount,
            dailyWage = dailyWageRounded,
            fridayDailyWage = fridayWageRounded,
            presentRegularDays = presentRegular,
            leaveWithSubstituteDays = leaveWithSubstitute,
            absentDays = absentWithoutSub,
            unloggedRegularDays = unloggedRegular,
            fridayWorkedDays = fridayWorked,
            substituteDeductions = substituteDeductions,
            absenceDeductions = absenceDeductions,
            totalLeaveAndAbsenceDeductions = totalLeaveAndAbsenceDeductions,
            fridayOvertimePay = fridayOvertimePay,
            totalBonuses = totalBonuses,
            totalPenalties = totalPenalties,
            netPayableSalary = netPayable,
            earnedSoFarLoggedOnly = earnedLogged.coerceAtLeast(0L),
            dailyBreakdowns = breakdowns
        )
    }

    fun calculateSixMonthTrend(
        anchorMonth: JalaliYearMonth,
        settings: CaregiverSettings,
        allShifts: List<ShiftRecord>
    ): List<MonthlyTrendPoint> {
        return (-5..0).map { offset ->
            val ym = anchorMonth.plusMonths(offset)
            val summary = calculateMonthlySummary(ym, settings, allShifts)
            val logged = summary.presentRegularDays + summary.leaveWithSubstituteDays +
                summary.absentDays + summary.fridayWorkedDays
            MonthlyTrendPoint(
                yearMonth = ym,
                netPayable = if (logged > 0 || ym == anchorMonth) summary.netPayableSalary else 0L,
                fridayPay = summary.fridayOvertimePay,
                deductions = summary.totalLeaveAndAbsenceDeductions + summary.totalPenalties,
                loggedDaysCount = logged
            )
        }
    }
}
