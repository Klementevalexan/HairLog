package ru.klementev.hairlog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ru.klementev.hairlog.data.AppSettings
import ru.klementev.hairlog.data.Visit
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val RU = Locale("ru", "RU")

private data class MonthTotal(val key: Int, val count: Int, val sum: Int)

@Composable
fun StatisticsScreen(visits: List<Visit>, settings: AppSettings, now: Long) {
    if (visits.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Статистика появится после первой записи.",
                modifier = Modifier.padding(32.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val completed = visits.filter { it.dateMillis <= now }
    val planned = visits.filter { it.dateMillis > now }.sortedBy { it.dateMillis }
    val total = completed.sumOf { it.total }
    val year = calendarOf(now).get(Calendar.YEAR)
    val thisYear = completed.filter { calendarOf(it.dateMillis).get(Calendar.YEAR) == year }
    val average = if (completed.isEmpty()) 0 else total / completed.size
    val averageInterval = averageIntervalDays(completed)
    val lastCompleted = completed.maxByOrNull { it.dateMillis }
    val lastAny = visits.maxByOrNull { it.dateMillis }
    val next = predictedNextVisit(lastAny?.dateMillis, settings)
    val nearest = planned.firstOrNull()?.dateMillis ?: next

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (completed.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Состоявшихся походов пока нет", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Суммы и графики появятся после первого похода. Запланированная запись начнёт учитываться, когда наступит её время.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            HeroCard(total = total, count = completed.size, average = average)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniTile(
                    label = "В $year году",
                    value = pluralVisits(thisYear.size),
                    note = formatMoney(thisYear.sumOf { it.total }),
                    modifier = Modifier.weight(1f),
                    background = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer
                )
                MiniTile(
                    label = "В среднем раз в",
                    value = averageInterval?.let { formatDays(it) } ?: "пока мало",
                    note = "обычно по ${weekdayDative(settings.weekday)}, ${formatClock(settings.hour, settings.minute)}",
                    modifier = Modifier.weight(1f),
                    background = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            MonthChart(monthlyTotals(completed))
            CompanionsCard(completed)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "БЛИЖАЙШИЕ ПОХОДЫ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (lastCompleted != null) {
                    StatRow("Последний поход", formatDate(lastCompleted.dateMillis))
                }
                if (planned.isNotEmpty()) {
                    StatRow("Запланирован", formatDate(planned.first().dateMillis))
                    if (planned.size > 1) {
                        StatRow("Ещё в плане", pluralVisits(planned.size - 1))
                    }
                }
                StatRow("Следующий прогноз", formatDate(next))
                StatRow("До ближайшего похода", whenText(nearest))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun HeroCard(total: Int, count: Int, average: Int) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(mintCardGradient()))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            "ПОТРАЧЕНО НА СТРИЖКИ",
            style = MaterialTheme.typography.labelSmall,
            color = onMintCard().copy(alpha = 0.85f)
        )
        Text(
            formatMoney(total),
            style = MaterialTheme.typography.headlineMedium,
            color = onMintCard()
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            HeroItem("Походов", count.toString())
            HeroItem("Средний чек", formatMoney(average))
        }
    }
}

@Composable
private fun HeroItem(label: String, value: String) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = onMintCard().copy(alpha = 0.75f)
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            color = onMintCard()
        )
    }
}

@Composable
private fun MiniTile(
    label: String,
    value: String,
    note: String,
    modifier: Modifier = Modifier,
    background: Color,
    content: Color
) {
    Surface(shape = MaterialTheme.shapes.medium, color = background, modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = content.copy(alpha = 0.7f))
            Text(value, style = MaterialTheme.typography.titleSmall, color = content)
            Text(note, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun MonthChart(months: List<MonthTotal>) {
    if (months.isEmpty()) return
    val max = months.maxOf { it.sum }.coerceAtLeast(1)
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "РАСХОДЫ ПО МЕСЯЦАМ",
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary
            )
            months.forEach { month ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(monthName(month.key), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${formatMoney(month.sum)} · ${pluralVisits(month.count)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(month.sum.toFloat() / max)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(colors.primary, colors.tertiary)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanionsCard(visits: List<Visit>) {
    val colors = MaterialTheme.colorScheme
    val withChild = visits.count { it.withChild }
    val alone = visits.size - withChild
    val childMoney = visits.filter { it.withChild }.sumOf { it.total }
    val aloneMoney = visits.filterNot { it.withChild }.sumOf { it.total }
    val childFraction = if (visits.isEmpty()) 0f else withChild.toFloat() / visits.size

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("КТО ХОДИЛ", style = MaterialTheme.typography.labelSmall, color = colors.primary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(11.dp))
            ) {
                if (withChild > 0) {
                    Box(
                        modifier = Modifier
                            .weight(childFraction)
                            .fillMaxHeight()
                            .background(colors.secondary)
                    )
                }
                if (alone > 0) {
                    Box(
                        modifier = Modifier
                            .weight(1f - childFraction)
                            .fillMaxHeight()
                            .background(colors.primary)
                    )
                }
            }
            LegendLine(colors.secondary, "С сыном", withChild, childMoney)
            LegendLine(colors.primary, "Один", alone, aloneMoney)
        }
    }
}

@Composable
private fun LegendLine(color: Color, label: String, count: Int, money: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .padding(end = 8.dp)
                .height(10.dp)
                .fillMaxWidth(0.03f)
                .clip(RoundedCornerShape(5.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            "${pluralVisits(count)} · ${formatMoney(money)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

private fun monthlyTotals(visits: List<Visit>): List<MonthTotal> = visits
    .groupBy { visit ->
        val calendar = calendarOf(visit.dateMillis)
        calendar.get(Calendar.YEAR) * 100 + calendar.get(Calendar.MONTH)
    }
    .map { (key, monthVisits) -> MonthTotal(key, monthVisits.size, monthVisits.sumOf { it.total }) }
    .sortedBy { it.key }
    .takeLast(6)

private fun averageIntervalDays(visits: List<Visit>): Int? {
    if (visits.size < 2) return null
    val sorted = visits.map { it.dateMillis }.sorted()
    var sum = 0L
    for (i in 1 until sorted.size) {
        sum += sorted[i] - sorted[i - 1]
    }
    return (sum / (sorted.size - 1) / DAY_MILLIS).toInt()
}

private fun monthName(key: Int): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, key / 100)
        set(Calendar.MONTH, key % 100)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("LLLL yyyy", RU).format(Date(calendar.timeInMillis))
}
