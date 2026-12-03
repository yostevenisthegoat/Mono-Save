package com.example.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.MonoSaveDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MARK_DONE) return
        val reminderId = intent.getStringExtra(ReminderWorker.KEY_REMINDER_ID) ?: return
        NotificationManagerCompat.from(context).cancel(reminderId.hashCode())
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MonoSaveDatabase.getInstance(context).monoSaveDao().setReminderCompleted(reminderId, true)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_DONE = "com.aistudio.monosave.ACTION_MARK_REMINDER_DONE"
    }
}
