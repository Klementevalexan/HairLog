package ru.klementev.hairlog.data

/**
 * Прогноз погоды на конкретный час в локальном времени места похода.
 * date в формате yyyy-MM-dd, hour от 0 до 23.
 */
data class HourWeather(
    val date: String,
    val hour: Int,
    val tempC: Double,
    val precipProb: Int,
    val precipMm: Double,
    val code: Int,
    val updatedAt: Long
)

fun weatherKey(date: String, hour: Int): String = "$date#$hour"
