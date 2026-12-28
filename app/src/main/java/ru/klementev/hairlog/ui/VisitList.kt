package ru.klementev.hairlog.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.klementev.hairlog.data.AppSettings
import ru.klementev.hairlog.data.HourWeather
import ru.klementev.hairlog.data.Visit
import kotlin.math.roundToInt

@Composable
fun VisitList(
    visits: List<Visit>,
    weather: Map<String, HourWeather>,
    settings: AppSettings,
    now: Long,
    onOpen: (Visit) -> Unit,
    onPlan: (Long) -> Unit,
    onDelete: (Visit) -> Unit
) {
    val last = visits.maxByOrNull { it.dateMillis }
    val next = predictedNextVisit(last?.dateMillis, settings)
    val planned = visits.filter { it.dateMillis > now }.sortedBy { it.dateMillis }
    val completed = visits.filter { it.dateMillis <= now }.sortedByDescending { it.dateMillis }
    val lead = leadText(settings.reminderLeadMinutes)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            if (planned.isNotEmpty()) {
                val visit = planned.first()
                PlannedVisitCard(
                    visit = visit,
                    forecast = weatherAt(weather, visit.dateMillis),
                    lead = lead,
                    onOpen = onOpen
                )
            } else {
                NextVisitCard(
                    nextMillis = next,
                    forecast = weatherAt(weather, next),
                    lead = lead,
                    onPlan = onPlan
                )
            }
        }

        if (visits.isEmpty()) {
            item { EmptyHint() }
        } else {
            item { Totals(completed = completed, planned = planned) }
            if (planned.isNotEmpty()) {
                item { SectionHeader("ЗАПЛАНИРОВАНО") }
                items(planned, key = { it.id }) { visit ->
                    SwipeToReveal(onDelete = { onDelete(visit) }) {
                        VisitCard(
                            visit = visit,
                            planned = true,
                            forecast = weatherAt(weather, visit.dateMillis),
                            onOpen = onOpen
                        )
                    }
                }
            }
            if (completed.isNotEmpty()) {
                if (planned.isNotEmpty()) {
                    item { SectionHeader("ИСТОРИЯ") }
                }
                items(completed, key = { it.id }) { visit ->
                    SwipeToReveal(onDelete = { onDelete(visit) }) {
                        VisitCard(
                            visit = visit,
                            planned = false,
                            forecast = weatherAt(weather, visit.dateMillis),
                            onOpen = onOpen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlannedVisitCard(
    visit: Visit,
    forecast: HourWeather?,
    lead: String,
    onOpen: (Visit) -> Unit
) {
    val onCard = onMintCard()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(visit) },
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(mintCardGradient()))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "ЗАПЛАНИРОВАННАЯ СТРИЖКА",
                    style = MaterialTheme.typography.labelSmall,
                    color = onCard.copy(alpha = 0.85f)
                )
                Text(
                    "${formatWeekdayDate(visit.dateMillis).replaceFirstChar { it.uppercase() }}, " +
                        formatTime(visit.dateMillis),
                    style = MaterialTheme.typography.headlineMedium,
                    color = onCard
                )
                Text(
                    "${whenText(visit.dateMillis)} · напомню за $lead",
                    style = MaterialTheme.typography.bodyMedium,
                    color = onCard.copy(alpha = 0.9f)
                )
                if (forecast != null) {
                    Text(
                        "Погода на ${formatTime(visit.dateMillis)}: ${forecast.cardText()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = onCard.copy(alpha = 0.9f)
                    )
                }
                val place = listOf(visit.salon, visit.address)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                if (place.isNotBlank()) {
                    Text(
                        place,
                        style = MaterialTheme.typography.bodySmall,
                        color = onCard.copy(alpha = 0.75f)
                    )
                }
                Text(
                    "Нажмите, чтобы изменить или удалить запись.",
                    style = MaterialTheme.typography.bodySmall,
                    color = onCard.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun NextVisitCard(
    nextMillis: Long,
    forecast: HourWeather?,
    lead: String,
    onPlan: (Long) -> Unit
) {
    val onCard = onMintCard()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlan(nextMillis) },
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(mintCardGradient()))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "ОЖИДАЕМАЯ СТРИЖКА",
                    style = MaterialTheme.typography.labelSmall,
                    color = onCard.copy(alpha = 0.85f)
                )
                Text(
                    "${formatWeekdayDate(nextMillis).replaceFirstChar { it.uppercase() }}, " +
                        formatTime(nextMillis),
                    style = MaterialTheme.typography.headlineMedium,
                    color = onCard
                )
                Text(
                    "${whenText(nextMillis)} · напомню за $lead",
                    style = MaterialTheme.typography.bodyMedium,
                    color = onCard.copy(alpha = 0.9f)
                )
                if (forecast != null) {
                    Text(
                        "Погода на ${formatTime(nextMillis)}: ${forecast.cardText()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = onCard.copy(alpha = 0.9f)
                    )
                }
                Text(
                    "Прогноз по вашим походам. Нажмите, чтобы записать на эту дату.",
                    style = MaterialTheme.typography.bodySmall,
                    color = onCard.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun SwipeToReveal(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val actionWidth = 108.dp
    val actionPx = with(LocalDensity.current) { actionWidth.toPx() }
    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun settle(open: Boolean) {
        scope.launch {
            offsetX.animateTo(if (open) -actionPx else 0f, tween(180))
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .matchParentSize(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.error
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(actionWidth)
                        .fillMaxHeight()
                        .clickable { onDelete() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onError
                    )
                    Text(
                        "Удалить",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = { settle(offsetX.value < -actionPx / 2f) },
                        onDragCancel = { settle(offsetX.value < -actionPx / 2f) },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                offsetX.snapTo(
                                    (offsetX.value + dragAmount).coerceIn(-actionPx, 0f)
                                )
                            }
                        }
                    )
                }
        ) {
            content()
        }
    }
}

@Composable
private fun Totals(completed: List<Visit>, planned: List<Visit>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(
                label = "Походов",
                value = completed.size.toString(),
                background = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            Tile(
                label = "Потрачено",
                value = formatMoney(completed.sumOf { it.total }),
                background = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
        }
        if (planned.isNotEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "В плане: ${pluralVisits(planned.size)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        formatMoney(planned.sumOf { it.total }),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun Tile(
    label: String,
    value: String,
    background: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    Surface(shape = MaterialTheme.shapes.medium, color = background, modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.75f))
            Text(value, style = MaterialTheme.typography.titleLarge, color = content)
        }
    }
}

@Composable
private fun EmptyHint() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Записей пока нет", style = MaterialTheme.typography.titleMedium)
            Text(
                "Нажмите «Записать поход». Поля уже заполнены вашими обычными значениями.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VisitCard(
    visit: Visit,
    planned: Boolean,
    forecast: HourWeather?,
    onOpen: (Visit) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val boxBackground = if (planned) colors.secondaryContainer else colors.primaryContainer
    val boxContent = if (planned) colors.onSecondaryContainer else colors.onPrimaryContainer
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(visit) },
        shape = MaterialTheme.shapes.medium,
        color = colors.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .background(boxBackground, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    formatShortDay(visit.dateMillis),
                    style = MaterialTheme.typography.titleLarge,
                    color = boxContent
                )
                Text(
                    formatShortMonth(visit.dateMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = boxContent.copy(alpha = 0.7f)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (planned) {
                    Text(
                        "ЗАПЛАНИРОВАН",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondary
                    )
                }
                val title = if (visit.service.isNotBlank()) visit.service else "Стрижка"
                Text(
                    if (visit.withChild) "$title · с сыном" else title,
                    style = MaterialTheme.typography.titleSmall
                )
                val place = listOf(visit.salon, visit.address)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                if (place.isNotBlank()) {
                    Text(
                        place,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Text(
                    formatTime(visit.dateMillis) + if (visit.tip > 0) " · чаевые ${formatMoney(visit.tip)}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                if (forecast != null) {
                    Text(
                        forecast.cardText(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.primary
                    )
                }
            }

            Text(
                formatMoney(visit.total),
                style = MaterialTheme.typography.titleSmall,
                color = if (planned) colors.onSurfaceVariant else colors.secondary
            )
        }
    }
}
