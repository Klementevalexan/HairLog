package ru.klementev.hairlog.ui

import ru.klementev.hairlog.data.AppSettings
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val RU = Locale("ru", "RU")

const val DAY_MILLIS = 24L * 60L * 60L * 1000L
const val HOUR_MILLIS = 60L * 60L * 1000L

fun formatDateTime(millis: Long): String =
    SimpleDateFormat("d MMMM yyyy, HH:mm", RU).format(Date(millis))

fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMMM yyyy", RU).format(Date(millis))

fun formatTime(millis: Long): String =
    SimpleDateFormat("HH:mm", RU).format(Date(millis))

fun formatWeekdayDate(millis: Long): String =
    SimpleDateFormat("EEEE, d MMMM", RU).format(Date(millis))

fun formatShortDay(millis: Long): String =
    SimpleDateFormat("d", RU).format(Date(millis))

fun formatShortMonth(millis: Long): String =
    SimpleDateFormat("MMM", RU).format(Date(millis)).replace(".", "")

fun formatMoney(value: Int): String =
    NumberFormat.getIntegerInstance(RU).format(value) + " \u20BD"

fun daysWord(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "день"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "дня"
    else -> "дней"
}

fun formatDays(value: Int): String = "$value ${daysWord(value)}"

fun pluralVisits(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "$count поход"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "$count похода"
    else -> "$count походов"
}

fun calendarOf(millis: Long): Calendar = Calendar.getInstance().apply { timeInMillis = millis }

fun daysUntil(millis: Long): Int {
    val today = calendarOf(System.currentTimeMillis()).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val target = calendarOf(millis).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return Math.round((target.timeInMillis - today.timeInMillis).toDouble() / DAY_MILLIS).toInt()
}

fun whenText(millis: Long): String {
    val days = daysUntil(millis)
    return when {
        days == 0 -> "сегодня"
        days == 1 -> "завтра"
        days > 1 -> "через $days ${daysWord(days)}"
        days == -1 -> "вчера"
        else -> "${-days} ${daysWord(-days)} назад"
    }
}

fun formatClock(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)

fun weekdayShort(weekday: Int): String = when (weekday) {
    Calendar.MONDAY -> "Пн"
    Calendar.TUESDAY -> "Вт"
    Calendar.WEDNESDAY -> "Ср"
    Calendar.THURSDAY -> "Чт"
    Calendar.FRIDAY -> "Пт"
    Calendar.SATURDAY -> "Сб"
    else -> "Вс"
}

fun weekdayName(weekday: Int): String = when (weekday) {
    Calendar.MONDAY -> "понедельник"
    Calendar.TUESDAY -> "вторник"
    Calendar.WEDNESDAY -> "среда"
    Calendar.THURSDAY -> "четверг"
    Calendar.FRIDAY -> "пятница"
    Calendar.SATURDAY -> "суббота"
    else -> "воскресенье"
}

fun weekdayDative(weekday: Int): String = when (weekday) {
    Calendar.MONDAY -> "понедельникам"
    Calendar.TUESDAY -> "вторникам"
    Calendar.WEDNESDAY -> "средам"
    Calendar.THURSDAY -> "четвергам"
    Calendar.FRIDAY -> "пятницам"
    Calendar.SATURDAY -> "субботам"
    else -> "воскресеньям"
}

fun periodPhrase(days: Int): String = when (days) {
    7 -> "раз в неделю"
    14 -> "раз в две недели"
    21 -> "раз в три недели"
    28 -> "раз в четыре недели"
    else -> "раз в ${formatDays(days)}"
}

/** Фраза для настройки напоминания: «час», «30 минут», «2 часа», «день». */
fun leadText(minutes: Int): String = when (minutes) {
    15 -> "15 минут"
    30 -> "30 минут"
    60 -> "час"
    120 -> "2 часа"
    1440 -> "день"
    else -> "$minutes ${minutesWord(minutes)}"
}

private fun minutesWord(minutes: Int): String {
    val lastTwo = minutes % 100
    val last = minutes % 10
    return when {
        lastTwo in 11..14 -> "минут"
        last == 1 -> "минуту"
        last in 2..4 -> "минуты"
        else -> "минут"
    }
}

/** Ближайший момент с выбранным днём недели и временем (может быть чуть в прошлом). */
fun nearestOnSchedule(millis: Long, settings: AppSettings): Long {
    val calendar = calendarOf(millis)
    calendar.set(Calendar.HOUR_OF_DAY, settings.hour)
    calendar.set(Calendar.MINUTE, settings.minute)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val shift = (settings.weekday - calendar.get(Calendar.DAY_OF_WEEK) + 7) % 7
    calendar.add(Calendar.DAY_OF_YEAR, if (shift > 3) shift - 7 else shift)
    return calendar.timeInMillis
}

fun nextOnSchedule(now: Long, settings: AppSettings): Long {
    var next = nearestOnSchedule(now, settings)
    while (next <= now) {
        val calendar = calendarOf(next)
        calendar.add(Calendar.DAY_OF_YEAR, 7)
        next = calendar.timeInMillis
    }
    return next
}

/** Ожидаемый следующий поход: последний плюс период из настроек, ближайший день недели и время. */
fun predictedNextVisit(lastVisitMillis: Long?, settings: AppSettings): Long {
    val base = lastVisitMillis?.plus(settings.periodDays * DAY_MILLIS)
        ?: return nextOnSchedule(System.currentTimeMillis(), settings)
    return nearestOnSchedule(base, settings)
}
