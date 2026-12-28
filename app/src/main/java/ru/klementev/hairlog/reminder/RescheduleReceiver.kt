package ru.klementev.hairlog.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Восстанавливает будущие напоминания после перезагрузки, обновления приложения или смены времени. */
class RescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> ReminderScheduler.rescheduleAll(context)
        }
    }
}
