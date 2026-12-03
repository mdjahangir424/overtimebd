package com.example.sromiksathi.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.R
import com.example.sromiksathi.core.datastore.AppSettings
import com.example.sromiksathi.core.localization.AppLanguage
import java.util.Calendar

/**
 * Schedules the recurring reminders the user can switch on in Settings.
 *
 * Uses inexact, doze-friendly alarms (no special permission needed). Every alarm is
 * one-shot: when it fires, [ReminderReceiver] shows the notification and plans the next one.
 */
object ReminderPlanner {

    enum class Kind(val requestCode: Int, val notificationId: Int) {
        DAILY_OT(3001, 3101),
        SALARY(3002, 3102),
        DUES(3003, 3103)
    }

    private const val DAILY_OT_HOUR = 20 // 8:00 PM, matches the text shown in Settings
    private const val SALARY_HOUR = 9
    private const val DUES_HOUR = 10
    private const val DUES_WEEKDAY = Calendar.FRIDAY

    /** Makes the scheduled alarms match [settings]: schedules enabled ones, cancels the rest. */
    fun sync(context: Context, settings: AppSettings) {
        val app = context.applicationContext
        val bn = settings.language == AppLanguage.BN
        val title = app.getString(R.string.app_name)

        apply(app, Kind.DAILY_OT, settings.dailyOtReminderEnabled, settings.salaryPaymentDay, title,
            if (bn) "আজকের ওভারটাইম লিখে রাখতে ভুলবেন না।" else "Don't forget to log today's overtime.")
        apply(app, Kind.SALARY, settings.salaryReminderEnabled, settings.salaryPaymentDay, title,
            if (bn) "বেতনের দিন এসেছে। এ মাসের বেতন ও হিসাব মিলিয়ে নিন।" else "It's salary day. Check this month's pay and ledger.")
        apply(app, Kind.DUES, settings.shopDueReminderEnabled || settings.loanDueReminderEnabled,
            settings.salaryPaymentDay, title,
            if (bn) "দোকানের বাকি ও ধার-দেনার হিসাব দেখে নিন।" else "Review your shop dues and loans.")
    }

    /** Called by the receiver after a reminder fired, to plan the following occurrence. */
    fun scheduleNext(context: Context, kind: Kind, salaryDay: Int, title: String, body: String) {
        schedule(context.applicationContext, kind, salaryDay, title, body)
    }

    private fun apply(
        context: Context,
        kind: Kind,
        enabled: Boolean,
        salaryDay: Int,
        title: String,
        body: String
    ) {
        if (enabled) schedule(context, kind, salaryDay, title, body) else cancel(context, kind)
    }

    private fun schedule(context: Context, kind: Kind, salaryDay: Int, title: String, body: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = nextTriggerMillis(kind, salaryDay, System.currentTimeMillis())
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_KIND, kind.name)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
            putExtra(ReminderReceiver.EXTRA_SALARY_DAY, salaryDay)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            kind.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } catch (_: SecurityException) {
            // Alarm could not be scheduled on this device; reminders simply stay off.
        }
    }

    private fun cancel(context: Context, kind: Kind) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            kind.requestCode,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /** Next time [kind] should fire, strictly after [nowMillis], in the device's time zone. */
    internal fun nextTriggerMillis(kind: Kind, salaryDay: Int, nowMillis: Long): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return when (kind) {
            Kind.DAILY_OT -> {
                val c = atHour(now, DAILY_OT_HOUR)
                if (c.timeInMillis <= nowMillis) c.add(Calendar.DAY_OF_YEAR, 1)
                c.timeInMillis
            }
            Kind.SALARY -> {
                val c = salaryDate(now, salaryDay)
                if (c.timeInMillis <= nowMillis) {
                    val next = (now.clone() as Calendar).apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, 1)
                    }
                    return salaryDate(next, salaryDay).timeInMillis
                }
                c.timeInMillis
            }
            Kind.DUES -> {
                val c = atHour(now, DUES_HOUR)
                val daysAhead = (DUES_WEEKDAY - c.get(Calendar.DAY_OF_WEEK) + 7) % 7
                c.add(Calendar.DAY_OF_YEAR, daysAhead)
                if (c.timeInMillis <= nowMillis) c.add(Calendar.DAY_OF_YEAR, 7)
                c.timeInMillis
            }
        }
    }

    private fun atHour(base: Calendar, hour: Int): Calendar =
        (base.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    /** [day] of the month of [base] at salary hour, clamped to the month's length. */
    private fun salaryDate(base: Calendar, day: Int): Calendar {
        val c = atHour(base, SALARY_HOUR)
        val lastDay = c.getActualMaximum(Calendar.DAY_OF_MONTH)
        c.set(Calendar.DAY_OF_MONTH, day.coerceIn(1, lastDay))
        return c
    }
}
