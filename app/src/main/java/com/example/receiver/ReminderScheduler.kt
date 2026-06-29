package com.example.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.Task

object ReminderScheduler {
    fun scheduleReminder(context: Context, task: Task) {
        if (!task.isReminderEnabled || task.isCompleted) {
            cancelReminder(context, task.id)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()

        // 1. Exact reminder alarm
        if (task.dueDate > now) {
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra("TASK_ID", task.id)
                putExtra("TITLE", task.title)
                putExtra("DESC", task.description)
                putExtra("TYPE", "EXACT")
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                task.id * 2,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.dueDate, pendingIntent)
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, task.dueDate, pendingIntent)
                }
            } catch (e: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, task.dueDate, pendingIntent)
            }
        }

        // 2. 30 minutes before alarm
        val thirtyMinsBefore = task.dueDate - (30 * 60 * 1000)
        if (thirtyMinsBefore > now) {
            val intent30 = Intent(context, ReminderReceiver::class.java).apply {
                putExtra("TASK_ID", task.id)
                putExtra("TITLE", task.title)
                putExtra("DESC", task.description)
                putExtra("TYPE", "30_MIN")
            }
            val pendingIntent30 = PendingIntent.getBroadcast(
                context,
                task.id * 2 + 1,
                intent30,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, thirtyMinsBefore, pendingIntent30)
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, thirtyMinsBefore, pendingIntent30)
                }
            } catch (e: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, thirtyMinsBefore, pendingIntent30)
            }
        }
    }

    fun cancelReminder(context: Context, taskId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        
        val intent = Intent(context, ReminderReceiver::class.java)
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId * 2,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }

        val pendingIntent30 = PendingIntent.getBroadcast(
            context,
            taskId * 2 + 1,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent30 != null) {
            alarmManager.cancel(pendingIntent30)
            pendingIntent30.cancel()
        }
    }
}
