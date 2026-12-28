package ru.klementev.hairlog.ui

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

/** Тот же момент, но сдвинутый на ближайший вторник в 19:30. */
fun nearestTuesday1930(millis: Long): Long {
    val calendar = calendarOf(millis)
    calendar.set(Calendar.HOUR_OF_DAY, 19)
    calendar.set(Calendar.MINUTE, 30)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val shift = (Calendar.TUESDAY - calendar.get(Calendar.DAY_OF_WEEK) + 7) % 7
    calendar.add(Calendar.DAY_OF_YEAR, if (shift > 3) shift - 7 else shift)
    return calendar.timeInMillis
}

fun nextTuesday1930(): Long {
    val now = System.currentTimeMillis()
    var next = nearestTuesday1930(now)
    while (next <= now) {
        val calendar = calendarOf(next)
        calendar.add(Calendar.DAY_OF_YEAR, 7)
        next = calendar.timeInMillis
    }
    return next
}

/** Ожидаемый следующий поход: последний плюс две недели, по вторникам в 19:30. */
fun predictedNextVisit(lastVisitMillis: Long?): Long {
    val base = lastVisitMillis?.plus(14 * DAY_MILLIS) ?: return nextTuesday1930()
    return nearestTuesday1930(base)
}
