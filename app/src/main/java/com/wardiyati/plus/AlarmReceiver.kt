package com.wardiyati.plus

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.app.NotificationManager
import org.json.JSONObject

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val raw = intent.getStringExtra("event") ?: return
        val event = try { JSONObject(raw) } catch (_: Exception) { return }
        val id = event.optString("id", System.currentTimeMillis().toString())
        val kind = event.optString("kind", "normal")
        val mode = event.optString("mode", "both")
        val title = event.optString("title", "تنبيه من الورديات بلس")

        NativeAlarms.notify(context, id, title)
        if (mode != "notify") {
            val serviceIntent = Intent(context, AlarmAudioService::class.java)
                .putExtra("kind", kind)
                .putExtra("mode", mode)
                .putExtra("title", title)
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(serviceIntent)
                else context.startService(serviceIntent)
            } catch (_: Exception) { }
        }
        NativeAlarms.rescheduleRepeat(context, event)
    }
}

class StopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.stopService(Intent(context, AlarmAudioService::class.java))
        context.getSystemService(NotificationManager::class.java).cancelAll()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val saved = context.getSharedPreferences("native_schedule", Context.MODE_PRIVATE)
            .getString("events", "[]") ?: "[]"
        try {
            NativeAlarms.saveAndSchedule(context, org.json.JSONArray(saved))
        } catch (_: Exception) { }
    }
}
