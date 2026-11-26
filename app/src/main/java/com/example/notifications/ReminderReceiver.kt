package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.LocalPreferences
import com.example.domain.JalaliCalendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = LocalPreferences(context)
        val caregiverName = prefs.getCaregiverName()

        when (intent.action) {
            ReminderScheduler.ACTION_DAILY_SHIFT -> {
                if (prefs.isDailyReminderEnabled()) {
                    ReminderScheduler.showShiftReminderNotification(context, caregiverName)
                    ReminderScheduler.scheduleDailyShiftReminder(
                        context,
                        prefs.getDailyReminderHour(),
                        prefs.getDailyReminderMinute()
                    )
                }
            }
            ReminderScheduler.ACTION_PAYDAY_CHECK -> {
                if (prefs.isPaydayReminderEnabled()) {
                    val today = JalaliCalendar.today()
                    val daysRemaining = JalaliCalendar.daysUntilPayday(today, prefs.getPaydayDayOfMonth())
                    if (daysRemaining == 0 || daysRemaining == 2) {
                        ReminderScheduler.showPaydayNotification(context, caregiverName, daysRemaining)
                    }
                    ReminderScheduler.schedulePaydayCheckReminder(context)
                }
            }
        }
    }
}
