package ru.klementev.hairlog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.klementev.hairlog.data.AppSettings
import ru.klementev.hairlog.data.HourWeather
import ru.klementev.hairlog.data.Visit
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val RU_CAL = Locale("ru", "RU")
private val WEEKDAYS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

private fun dayKey(calendar: Calendar): Int =
    calendar.get(Calendar.YEAR) * 10000 +
        (calendar.get(Calendar.MONTH) + 1) * 100 +
        calendar.get(Calendar.DAY_OF_MONTH)

private fun startOfDay(millis: Long): Long = calendarOf(millis).apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** Даты по расписанию с шагом периода вокруг дня последнего похода. */
private fun predictionsAround(
    lastVisitMillis: Long?,
    from: Long,
    to: Long,
    settings: AppSettings,
    now: Long
): List<Long> {
    val anchor: Long = if (lastVisitMillis != null) {
        nearestOnSchedule(lastVisitMillis + settings.periodDays * DAY_MILLIS, settings)
    } else {
        nextOnSchedule(now, settings)
    }
    var cursor = calendarOf(anchor)
    while (cursor.timeInMillis > from) {
        cursor.add(Calendar.DAY_OF_YEAR, -settings.periodDays)
    }
    val result = mutableListOf<Long>()
    while (cursor.timeInMillis <= to) {
        if (cursor.timeInMillis >= from) result.add(cursor.timeInMillis)
        cursor.add(Calendar.DAY_OF_YEAR, settings.periodDays)
    }
    return result
}

@Composable
fun CalendarScreen(
    visits: List<Visit>,
    weather: Map<String, HourWeather>,
    settings: AppSettings,
    now: Long,
    onPlan: (Long) -> Unit
) {
    var monthShift by remember { mutableIntStateOf(0) }
    val today = remember(now) { startOfDay(now) }

    val monthStart = remember(monthShift, today) {
        Calendar.getInstance().apply {
            timeInMillis = today
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthShift)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val gridStart = remember(monthStart) {
        val calendar = monthStart.clone() as Calendar
        val shift = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
        calendar.add(Calendar.DAY_OF_YEAR, -shift)
        calendar
    }
    val gridEnd = remember(gridStart) {
        val calendar = gridStart.clone() as Calendar
        calendar.add(Calendar.DAY_OF_YEAR, 41)
        calendar
    }

    val visitsByDay = remember(visits) {
        visits.groupBy { dayKey(calendarOf(it.dateMillis)) }
    }
    val lastVisit = visits.maxByOrNull { it.dateMillis }?.dateMillis
    val predictions = remember(lastVisit, gridStart, gridEnd, visits, settings, now) {
        // Прогнозы показываем только на будущие даты, в прошедших днях их быть не должно.
        val from = maxOf(gridStart.timeInMillis, now)
        predictionsAround(lastVisit, from, gridEnd.timeInMillis, settings, now)
            .associateBy { dayKey(calendarOf(it)) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { monthShift -= 1 }) {
                        Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Назад")
                    }
                    Text(
                        SimpleDateFormat("LLLL yyyy", RU_CAL)
                            .format(Date(monthStart.timeInMillis))
                            .replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    IconButton(onClick = { monthShift += 1 }) {
                        Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Вперёд")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    WEEKDAYS.forEach { day ->
                        Text(
                            day,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                for (row in 0 until 6) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (column in 0 until 7) {
                            val day = (gridStart.clone() as Calendar).apply {
                                add(Calendar.DAY_OF_YEAR, row * 7 + column)
                            }
                            val key = dayKey(day)
                            val visit = visitsByDay[key]?.firstOrNull()
                            val predicted = predictions[key]
                            val inMonth = day.get(Calendar.MONTH) == monthStart.get(Calendar.MONTH)
                            val isToday = startOfDay(day.timeInMillis) == today
                            val forecast = when {
                                visit != null -> weatherAt(weather, visit.dateMillis)
                                predicted != null -> weatherAt(weather, predicted)
                                else -> null
                            }
                            DayCell(
                                day = day.get(Calendar.DAY_OF_MONTH),
                                inMonth = inMonth,
                                isToday = isToday,
                                visit = visit,
                                planned = visit != null && visit.dateMillis > now,
                                predicted = predicted,
                                forecast = forecast,
                                onPlan = onPlan,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        val todayColor = if (isSystemInDarkTheme()) Color(0xFFFF6B6B) else Color(0xFFD32F2F)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Legend(
                    color = MaterialTheme.colorScheme.primary,
                    filled = true,
                    text = "Был поход"
                )
                Legend(
                    color = MaterialTheme.colorScheme.secondary,
                    filled = true,
                    text = "Запланирован"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Legend(color = MaterialTheme.colorScheme.tertiary, filled = false, text = "Прогноз")
                Legend(color = todayColor, filled = false, text = "Сегодня")
            }
        }

        Text(
            "Прогноз строится по вашему расписанию: ${periodPhrase(settings.periodDays)}, " +
                "${weekdayName(settings.weekday)}, ${formatClock(settings.hour, settings.minute)}. " +
                "Нажмите на день прогноза, чтобы записать поход.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        UpcomingPredictions(
            visits = visits,
            weather = weather,
            settings = settings,
            now = now,
            onPlan = onPlan
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun DayCell(
    day: Int,
    inMonth: Boolean,
    isToday: Boolean,
    visit: Visit?,
    planned: Boolean,
    predicted: Long?,
    forecast: HourWeather?,
    onPlan: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val todayColor = if (isSystemInDarkTheme()) Color(0xFFFF6B6B) else Color(0xFFD32F2F)
    val cellModifier = modifier
        .height(54.dp)
        .padding(2.dp)
    val dayColor = when {
        visit != null -> if (planned) colors.onSecondary else colors.onPrimary
        predicted != null -> colors.tertiary
        isToday -> todayColor
        inMonth -> colors.onSurface
        else -> colors.onSurface.copy(alpha = 0.35f)
    }

    Box(modifier = cellModifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .then(
                    when {
                        visit != null -> Modifier.background(
                            if (planned) colors.secondary else colors.primary
                        )
                        predicted != null -> Modifier
                            .border(1.5.dp, colors.tertiary, CircleShape)
                            .clickable { onPlan(predicted) }
                        else -> Modifier
                    }
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = day.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 18.sp),
                fontWeight = if (visit != null || predicted != null) FontWeight.SemiBold else FontWeight.Normal,
                color = dayColor
            )
            if (forecast != null) {
                Text(
                    text = forecast.tinyText(),
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = if (visit != null) {
                        (if (planned) colors.onSecondary else colors.onPrimary).copy(alpha = 0.9f)
                    } else {
                        colors.tertiary
                    }
                )
            }
        }
        if (isToday) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(2.dp, todayColor, CircleShape)
            )
        }
    }
}

@Composable
private fun Legend(
    color: androidx.compose.ui.graphics.Color,
    filled: Boolean,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .then(if (filled) Modifier.background(color) else Modifier.border(1.5.dp, color, CircleShape))
        )
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

@Composable
private fun UpcomingPredictions(
    visits: List<Visit>,
    weather: Map<String, HourWeather>,
    settings: AppSettings,
    now: Long,
    onPlan: (Long) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val lastVisit = visits.maxByOrNull { it.dateMillis }?.dateMillis
    val upcoming = remember(lastVisit, visits, settings, now) {
        var anchor = calendarOf(
            if (lastVisit != null) {
                nearestOnSchedule(lastVisit + settings.periodDays * DAY_MILLIS, settings)
            } else {
                nextOnSchedule(now, settings)
            }
        )
        while (anchor.timeInMillis <= now) {
            anchor.add(Calendar.DAY_OF_YEAR, settings.periodDays)
        }
        val list = mutableListOf<Long>()
        repeat(3) {
            list.add(anchor.timeInMillis)
            anchor.add(Calendar.DAY_OF_YEAR, settings.periodDays)
        }
        list
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("ВЕРОЯТНЫЕ ДАТЫ", style = MaterialTheme.typography.labelSmall, color = colors.primary)
            upcoming.forEach { millis ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onPlan(millis) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colors.tertiary)
                    )
                    Text(
                        "${formatWeekdayDate(millis).replaceFirstChar { it.uppercase() }}, ${formatTime(millis)}",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp)
                    )
                    val forecast = weatherAt(weather, millis)
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            whenText(millis),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        if (forecast != null) {
                            Text(
                                forecast.tinyText(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
