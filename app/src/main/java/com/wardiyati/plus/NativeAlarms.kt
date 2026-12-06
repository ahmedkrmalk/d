package com.wardiyati.plus

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

object NativeAlarms {
    private const val PREF = "native_schedule"
    private const val EVENTS = "events"
    const val CHANNEL = "wardiyati_alerts"
    const val PLAY_CHANNEL = "wardiyati_audio"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "تنبيهات الورديات", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "تنبيهات الوردية والبريك والصلاة"
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(PLAY_CHANNEL, "صوت التنبيهات", NotificationManager.IMPORTANCE_LOW).apply {
                setSound(null, null)
                enableVibration(false)
            }
        )
    }

    fun saveAndSchedule(context: Context, events: JSONArray) {
        val preferences = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val previous = try {
            JSONArray(preferences.getString(EVENTS, "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
        for (index in 0 until previous.length()) {
            previous.optJSONObject(index)?.let { alarmManager.cancel(pendingIntent(context, it)) }
        }
        preferences.edit().putString(EVENTS, events.toString()).apply()
        for (index in 0 until events.length()) {
            events.optJSONObject(index)?.let { scheduleOne(context, alarmManager, it) }
        }
    }

    private fun pendingIntent(context: Context, item: JSONObject): PendingIntent {
        val id = item.optString("id", "event")
        val intent = Intent(context, AlarmReceiver::class.java)
            .setData(Uri.parse("wardiyati://alarm/${Uri.encode(id)}"))
            .putExtra("event", item.toString())
        return PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleOne(context: Context, manager: AlarmManager, item: JSONObject) {
        val triggerAt = item.optLong("at", 0L)
        if (triggerAt <= System.currentTimeMillis()) return
        val operation = pendingIntent(context, item)
        try {
            if (Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            } else if (Build.VERSION.SDK_INT >= 23) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            } else {
                @Suppress("DEPRECATION")
                manager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
        }
    }

    fun rescheduleRepeat(context: Context, item: JSONObject) {
        val repeatMs = item.optLong("repeatMs", 0L)
        if (repeatMs <= 0L) return
        val next = JSONObject(item.toString())
        var nextAt = System.currentTimeMillis() + repeatMs
        val windows = item.optJSONArray("windows")
        if (windows != null) {
            var windowIndex = item.optInt("windowIndex", 0)
            var found = false
            while (windowIndex < windows.length()) {
                val window = windows.optJSONObject(windowIndex) ?: break
                val start = window.optLong("start")
                val end = window.optLong("end")
                if (nextAt < start) {
                    nextAt = start
                    found = true
                    break
                }
                if (nextAt < end) {
                    found = true
                    break
                }
                windowIndex++
                if (windowIndex < windows.length()) {
                    nextAt = maxOf(nextAt, windows.optJSONObject(windowIndex)?.optLong("start") ?: Long.MAX_VALUE)
                }
            }
            if (!found) return
            next.put("windowIndex", windowIndex)
        }
        next.put("at", nextAt)
        scheduleOne(context, context.getSystemService(AlarmManager::class.java), next)
    }

    fun notify(context: Context, id: String, message: String) {
        createChannels(context)
        val stopIntent = Intent(context, StopReceiver::class.java)
        val stopPending = PendingIntent.getBroadcast(
            context, id.hashCode(), stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(context, CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("الورديات بلس")
            .setContentText(message)
            .setStyle(Notification.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .addAction(android.R.drawable.ic_media_pause, "إيقاف الرنين", stopPending)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(id.hashCode(), notification)
    }
}
