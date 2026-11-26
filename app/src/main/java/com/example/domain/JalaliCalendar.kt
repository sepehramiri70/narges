package com.example.domain

import java.util.Calendar
import java.util.Locale

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<JalaliDate> {

    val dateKey: String
        get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    val yearMonth: String
        get() = String.format(Locale.US, "%04d-%02d", year, month)

    override fun compareTo(other: JalaliDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun formatPersianFull(): String {
        val dayName = JalaliCalendar.weekdayName(this)
        val monthName = JalaliCalendar.monthName(month)
        return "$dayName ${JalaliCalendar.toPersianDigits(day.toString())} $monthName ${JalaliCalendar.toPersianDigits(year.toString())}"
    }

    fun formatPersianShort(): String {
        return "${JalaliCalendar.toPersianDigits(year.toString())}/${JalaliCalendar.toPersianDigits(month.toString().padStart(2, '0'))}/${JalaliCalendar.toPersianDigits(day.toString().padStart(2, '0'))}"
    }
}

data class JalaliYearMonth(
    val year: Int,
    val month: Int
) : Comparable<JalaliYearMonth> {

    val key: String
        get() = String.format(Locale.US, "%04d-%02d", year, month)

    val monthName: String
        get() = JalaliCalendar.monthName(month)

    fun formatPersianTitle(): String {
        return "${monthName} ${JalaliCalendar.toPersianDigits(year.toString())}"
    }

    fun previousMonth(): JalaliYearMonth {
        return if (month == 1) JalaliYearMonth(year - 1, 12) else JalaliYearMonth(year, month - 1)
    }

    fun nextMonth(): JalaliYearMonth {
        return if (month == 12) JalaliYearMonth(year + 1, 1) else JalaliYearMonth(year, month + 1)
    }

    fun plusMonths(delta: Int): JalaliYearMonth {
        var totalMonths = (year * 12 + (month - 1)) + delta
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        return JalaliYearMonth(newYear, newMonth)
    }

    override fun compareTo(other: JalaliYearMonth): Int {
        if (year != other.year) return year.compareTo(other.year)
        return month.compareTo(other.month)
    }
}

/**
 * Exact Jalali (Solar Hijri / Shamsi) calendar utilities with Saturday-first week indexing.
 * Weekday index: 0 = Saturday (شنبه), 1 = Sunday (یکشنبه), ..., 5 = Thursday (پنج‌شنبه), 6 = Friday (جمعه).
 */
object JalaliCalendar {

    val MONTH_NAMES = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val WEEKDAY_NAMES = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه"
    )

    val WEEKDAY_SHORT_NAMES = listOf(
        "ش", "ی", "د", "س", "چ", "پ", "ج"
    )

    fun monthName(month: Int): String = MONTH_NAMES.getOrElse(month - 1) { "فروردین" }

    fun today(): JalaliDate {
        val cal = Calendar.getInstance()
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun isLeapJalaliYear(jy: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            jp = jm
        }
        var n = jy - jp
        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    fun daysInMonth(year: Int, month: Int): Int {
        return when {
            month in 1..6 -> 31
            month in 7..11 -> 30
            month == 12 -> if (isLeapJalaliYear(year)) 30 else 29
            else -> 30
        }
    }

    /**
     * Converts a Gregorian date (year, month 1..12, day 1..31) to JalaliDate.
     * Standard Borkowski / Kazimierz algorithm.
     */
    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    /**
     * Converts a JalaliDate to Gregorian Triple(year, month 1..12, day 1..31).
     */
    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jyAdj = jy + 1595
        var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val salA = intArrayOf(
            0, 31,
            if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28,
            31, 30, 31, 30, 31, 31, 30, 31, 30, 31
        )
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    /**
     * Returns Saturday-first weekday index: 0 = Saturday .. 6 = Friday.
     */
    fun dayOfWeekIndex(date: JalaliDate): Int {
        val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
        val cal = Calendar.getInstance()
        cal.set(gy, gm - 1, gd, 12, 0, 0)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun isFriday(date: JalaliDate): Boolean = dayOfWeekIndex(date) == 6

    fun weekdayName(date: JalaliDate): String = WEEKDAY_NAMES[dayOfWeekIndex(date)]

    fun allDatesInMonth(yearMonth: JalaliYearMonth): List<JalaliDate> {
        val count = daysInMonth(yearMonth.year, yearMonth.month)
        return (1..count).map { day -> JalaliDate(yearMonth.year, yearMonth.month, day) }
    }

    fun regularSatToThuDaysCount(yearMonth: JalaliYearMonth): Int {
        return allDatesInMonth(yearMonth).count { !isFriday(it) }
    }

    fun fridaysCount(yearMonth: JalaliYearMonth): Int {
        return allDatesInMonth(yearMonth).count { isFriday(it) }
    }

    fun daysUntilPayday(today: JalaliDate, paydayDayOfMonth: Int): Int {
        val maxDayThisMonth = daysInMonth(today.year, today.month)
        val clampedPayday = paydayDayOfMonth.coerceIn(1, maxDayThisMonth)
        return if (today.day <= clampedPayday) {
            clampedPayday - today.day
        } else {
            val remainingThisMonth = maxDayThisMonth - today.day
            val nextMonth = JalaliYearMonth(today.year, today.month).nextMonth()
            val clampedNextPayday = paydayDayOfMonth.coerceIn(1, daysInMonth(nextMonth.year, nextMonth.month))
            remainingThisMonth + clampedNextPayday
        }
    }

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    '0' -> '۰'
                    '1' -> '۱'
                    '2' -> '۲'
                    '3' -> '۳'
                    '4' -> '۴'
                    '5' -> '۵'
                    '6' -> '۶'
                    '7' -> '۷'
                    '8' -> '۸'
                    '9' -> '۹'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    '۰', '٠' -> '0'
                    '۱', '١' -> '1'
                    '۲', '٢' -> '2'
                    '۳', '٣' -> '3'
                    '۴', '٤' -> '4'
                    '۵', '٥' -> '5'
                    '۶', '٦' -> '6'
                    '۷', '٧' -> '7'
                    '۸', '٨' -> '8'
                    '۹', '٩' -> '9'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun formatMoney(amount: Long, currencyUnit: String = "تومان", showSign: Boolean = false): String {
        val absVal = kotlin.math.abs(amount)
        val formatted = String.format(Locale.US, "%,d", absVal)
        val persian = toPersianDigits(formatted)
        val prefix = when {
            amount < 0 -> "-"
            showSign && amount > 0 -> "+"
            else -> ""
        }
        return if (currencyUnit.isBlank()) "$prefix$persian" else "$prefix$persian $currencyUnit"
    }

    fun formatNumber(value: Long): String {
        return toPersianDigits(String.format(Locale.US, "%,d", value))
    }

    fun formatTime(hour: Int, minute: Int): String {
        val raw = String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        return toPersianDigits(raw)
    }
}
