package com.example.data

import android.content.Context
import com.example.domain.AppThemeStyle
import com.example.domain.CaregiverSettings

class LocalPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("caregiver_payroll_prefs", Context.MODE_PRIVATE)

    fun saveFromSettings(settings: CaregiverSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeStyle)
            .putString(KEY_CAREGIVER_NAME, settings.caregiverName)
            .putBoolean(KEY_DAILY_ENABLED, settings.dailyReminderEnabled)
            .putInt(KEY_DAILY_HOUR, settings.dailyReminderHour)
            .putInt(KEY_DAILY_MINUTE, settings.dailyReminderMinute)
            .putBoolean(KEY_PAYDAY_ENABLED, settings.paydayReminderEnabled)
            .putInt(KEY_PAYDAY_DAY, settings.paydayDayOfMonth)
            .apply()
    }

    fun getThemeStyle(): AppThemeStyle {
        return AppThemeStyle.fromRaw(prefs.getString(KEY_THEME, AppThemeStyle.PERSIAN_TEAL_LIGHT.name))
    }

    fun setThemeStyle(style: AppThemeStyle) {
        prefs.edit().putString(KEY_THEME, style.name).apply()
    }

    fun getCaregiverName(): String = prefs.getString(KEY_CAREGIVER_NAME, "نرگس") ?: "نرگس"
    fun isDailyReminderEnabled(): Boolean = prefs.getBoolean(KEY_DAILY_ENABLED, true)
    fun getDailyReminderHour(): Int = prefs.getInt(KEY_DAILY_HOUR, 20)
    fun getDailyReminderMinute(): Int = prefs.getInt(KEY_DAILY_MINUTE, 0)
    fun isPaydayReminderEnabled(): Boolean = prefs.getBoolean(KEY_PAYDAY_ENABLED, true)
    fun getPaydayDayOfMonth(): Int = prefs.getInt(KEY_PAYDAY_DAY, 1)

    fun getLastAutoBackupDateKey(): String = prefs.getString(KEY_LAST_AUTO_BACKUP, "") ?: ""
    fun setLastAutoBackupDateKey(dateKey: String) {
        prefs.edit().putString(KEY_LAST_AUTO_BACKUP, dateKey).apply()
    }

    private companion object {
        const val KEY_THEME = "theme_style"
        const val KEY_CAREGIVER_NAME = "caregiver_name"
        const val KEY_DAILY_ENABLED = "daily_reminder_enabled"
        const val KEY_DAILY_HOUR = "daily_reminder_hour"
        const val KEY_DAILY_MINUTE = "daily_reminder_minute"
        const val KEY_PAYDAY_ENABLED = "payday_reminder_enabled"
        const val KEY_PAYDAY_DAY = "payday_day_of_month"
        const val KEY_LAST_AUTO_BACKUP = "last_auto_backup_date"
    }
}
