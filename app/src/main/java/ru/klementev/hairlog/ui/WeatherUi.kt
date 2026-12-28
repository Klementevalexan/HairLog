package ru.klementev.hairlog.ui

import ru.klementev.hairlog.data.HourWeather
import ru.klementev.hairlog.data.weatherKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Погода на ближайший час к указанному моменту (для 19:30 берётся прогноз на 19:00). */
fun weatherAt(weather: Map<String, HourWeather>, millis: Long): HourWeather? {
    if (weather.isEmpty()) return null
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    val hour = calendarOf(millis).get(java.util.Calendar.HOUR_OF_DAY)
    return weather[weatherKey(date, hour)]
}

fun formatTemp(tempC: Double): String {
    val value = tempC.roundToInt()
    return if (value > 0) "+$value\u00B0" else "$value\u00B0"
}

private fun formatMm(mm: Double): String =
    if (mm >= 10.0) String.format(Locale.US, "%.0f", mm)
    else String.format(Locale.US, "%.1f", mm).trimEnd('0').trimEnd('.')

fun weatherDescription(code: Int): String = when (code) {
    0 -> "Ясно"
    1 -> "Почти ясно"
    2 -> "Переменная облачность"
    3 -> "Пасмурно"
    45, 48 -> "Туман"
    51, 53, 55 -> "Морось"
    56, 57 -> "Ледяная морось"
    61 -> "Небольшой дождь"
    63 -> "Дождь"
    65 -> "Сильный дождь"
    66, 67 -> "Ледяной дождь"
    71, 73, 75, 77 -> "Снег"
    80, 81, 82 -> "Ливни"
    85, 86 -> "Снегопады"
    95 -> "Гроза"
    96, 99 -> "Гроза с градом"
    else -> "Облачно"
}

fun weatherEmoji(code: Int): String = when (code) {
    0 -> "\u2600\uFE0F"
    1 -> "\uD83C\uDF24\uFE0F"
    2 -> "\u26C5"
    3 -> "\u2601\uFE0F"
    45, 48 -> "\uD83C\uDF2B\uFE0F"
    51, 53, 55, 56, 57, 61 -> "\uD83C\uDF26\uFE0F"
    63, 65, 66, 67, 80, 81, 82 -> "\uD83C\uDF27\uFE0F"
    71, 73, 75, 77 -> "\u2744\uFE0F"
    85, 86 -> "\uD83C\uDF28\uFE0F"
    95, 96, 99 -> "\u26C8\uFE0F"
    else -> "\u2601\uFE0F"
}

fun HourWeather.precipText(): String {
    val hasMm = precipMm >= 0.05
    val hasProb = precipProb >= 5
    return when {
        hasMm && hasProb -> "осадки ${formatMm(precipMm)} мм ($precipProb%)"
        hasMm -> "осадки ${formatMm(precipMm)} мм"
        hasProb -> "осадки $precipProb%"
        else -> "без осадков"
    }
}

/** Полная строка для карточки, списка и уведомления: «🌧️ дождь, +2°, осадки 1.2 мм (70%)». */
fun HourWeather.cardText(): String {
    val desc = weatherDescription(code).replaceFirstChar { it.lowercase() }
    return "${weatherEmoji(code)} $desc, ${formatTemp(tempC)}, ${precipText()}"
}

/** Короткая строка для календаря: «🌧️ +2°». */
fun HourWeather.tinyText(): String = "${weatherEmoji(code)} ${formatTemp(tempC)}"
