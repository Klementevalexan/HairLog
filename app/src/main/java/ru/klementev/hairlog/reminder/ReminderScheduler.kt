package ru.klementev.hairlog.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ru.klementev.hairlog.data.AppSettings
import ru.klementev.hairlog.data.HourWeather
import ru.klementev.hairlog.data.SettingsStore
import ru.klementev.hairlog.data.Visit
import ru.klementev.hairlog.data.VisitRepository
import ru.klementev.hairlog.ui.cardText
import ru.klementev.hairlog.ui.formatTime
import ru.klementev.hairlog.ui.weatherAt

object ReminderScheduler {

    const val CHANNEL_ID = "visit_reminder"
    const val EXTRA_VISIT_ID = "visit_id"
    const val EXTRA_TEXT = "text"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Напоминание о стрижке",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Напоминание о стрижке перед походом"
        }
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context, visitId: Int, atMillis: Long, text: String) {
        createChannel(context)
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val operation = pendingIntent(context, visitId, text)
        if (canScheduleExact(manager)) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, operation)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, operation)
        }
    }

    fun cancel(context: Context, visitId: Int) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.cancel(pendingIntent(context, visitId, ""))
    }

    fun reminderAt(dateMillis: Long, leadMinutes: Int): Long =
        dateMillis - leadMinutes * 60_000L

    fun reminderText(
        dateMillis: Long,
        weather: HourWeather? = null,
        leadMinutes: Int = 60
    ): String {
        val base = when (leadMinutes) {
            60 -> "Через час стрижка в ${formatTime(dateMillis)}"
            1440 -> "Завтра стрижка в ${formatTime(dateMillis)}"
            else -> "Скоро стрижка в ${formatTime(dateMillis)}"
        }
        return if (weather == null) base else "$base. Погода: ${weather.cardText()}"
    }

    /** Ставит (или снимает) напоминание для одной записи с учётом настроек. */
    fun scheduleVisit(
        context: Context,
        visit: Visit,
        settings: AppSettings,
        weather: Map<String, HourWeather>
    ) {
        val id = visit.id.toInt()
        cancel(context, id)
        val at = reminderAt(visit.dateMillis, settings.reminderLeadMinutes)
        if (at <= System.currentTimeMillis()) return
        val forecast = if (settings.weatherEnabled && settings.weatherInReminder) {
            weatherAt(weather, visit.dateMillis)
        } else {
            null
        }
        schedule(
            context,
            id,
            at,
            reminderText(visit.dateMillis, forecast, settings.reminderLeadMinutes)
        )
    }

    /** Заново ставит все будущие напоминания по записям из базы. */
    fun rescheduleAll(context: Context) {
        val settings = SettingsStore.load(context)
        val repository = VisitRepository(context)
        val visits = repository.all()
        val weather = if (settings.weatherEnabled && settings.weatherInReminder) {
            repository.weatherAll()
        } else {
            emptyMap()
        }
        for (visit in visits) {
            scheduleVisit(context, visit, settings, weather)
        }
    }

    private fun canScheduleExact(manager: AlarmManager): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    private fun pendingIntent(context: Context, visitId: Int, text: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_VISIT_ID, visitId)
            putExtra(EXTRA_TEXT, text)
        }
        return PendingIntent.getBroadcast(
            context,
            visitId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
