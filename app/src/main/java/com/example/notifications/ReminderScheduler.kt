package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.LocalPreferences
import com.example.domain.CaregiverSettings
import com.example.domain.JalaliCalendar
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_DAILY_SHIFT = "daily_shift_reminder"
    const val CHANNEL_PAYDAY = "payday_reminder"

    const val ACTION_DAILY_SHIFT = "com.example.caregiverpayroll.ACTION_DAILY_SHIFT"
    const val ACTION_PAYDAY_CHECK = "com.example.caregiverpayroll.ACTION_PAYDAY_CHECK"

    private const val REQ_DAILY_SHIFT = 1001
    private const val REQ_PAYDAY = 1002

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val dailyChannel = NotificationChannel(
                CHANNEL_DAILY_SHIFT,
                context.getString(R.string.daily_reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.daily_reminder_channel_desc)
            }
            val paydayChannel = NotificationChannel(
                CHANNEL_PAYDAY,
                context.getString(R.string.payday_reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.payday_reminder_channel_desc)
            }
            nm.createNotificationChannel(dailyChannel)
            nm.createNotificationChannel(paydayChannel)
        }
    }

    fun syncSchedules(context: Context, settings: CaregiverSettings) {
        val prefs = LocalPreferences(context)
        prefs.saveFromSettings(settings)
        ensureNotificationChannels(context)

        if (settings.dailyReminderEnabled) {
            scheduleDailyShiftReminder(context, settings.dailyReminderHour, settings.dailyReminderMinute)
        } else {
            cancelAlarm(context, ACTION_DAILY_SHIFT, REQ_DAILY_SHIFT)
        }

        if (settings.paydayReminderEnabled) {
            schedulePaydayCheckReminder(context)
        } else {
            cancelAlarm(context, ACTION_PAYDAY_CHECK, REQ_PAYDAY)
        }
    }

    fun syncSchedulesFromPrefs(context: Context) {
        val prefs = LocalPreferences(context)
        ensureNotificationChannels(context)
        if (prefs.isDailyReminderEnabled()) {
            scheduleDailyShiftReminder(context, prefs.getDailyReminderHour(), prefs.getDailyReminderMinute())
        }
        if (prefs.isPaydayReminderEnabled()) {
            schedulePaydayCheckReminder(context)
        }
    }

    fun scheduleDailyShiftReminder(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DAILY_SHIFT
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_DAILY_SHIFT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
    }

    fun schedulePaydayCheckReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_PAYDAY_CHECK
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_PAYDAY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
    }

    private fun cancelAlarm(context: Context, action: String, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply { this.action = action }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun showShiftReminderNotification(context: Context, caregiverName: String, isTest: Boolean = false) {
        ensureNotificationChannels(context)
        val today = JalaliCalendar.today()
        val isFriday = JalaliCalendar.isFriday(today)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) {
            "تست یادآور شیفت ($caregiverName)"
        } else if (isFriday) {
            "ثبت شیفت جمعه $caregiverName (۱.۵ برابر)"
        } else {
            "ثبت شیفت امروز $caregiverName"
        }

        val body = if (isFriday) {
            "امروز ${today.formatPersianFull()} است. آیا $caregiverName امروز ایستاده است؟ (محاسبه ۱.۵ برابری جمعه)"
        } else {
            "امروز ${today.formatPersianFull()} است. لطفاً حضور، غیبت یا مرخصی $caregiverName را ثبت کنید."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY_SHIFT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(if (isTest) 3099 else 3001, notification)
    }

    fun showPaydayNotification(context: Context, caregiverName: String, daysRemaining: Int) {
        ensureNotificationChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2002,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (daysRemaining == 0) {
            "موعد تسویه حقوق ماهانه $caregiverName"
        } else {
            "یادآور نزدیک شدن موعد حقوق $caregiverName"
        }

        val body = if (daysRemaining == 0) {
            "امروز روز ثبت و پرداخت حقوق $caregiverName است. گزارش اکسل و PDF ماهانه آماده بررسی است."
        } else {
            "${JalaliCalendar.toPersianDigits(daysRemaining.toString())} روز تا تاریخ تسویه حقوق $caregiverName باقی مانده است."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_PAYDAY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(3002, notification)
    }
}
