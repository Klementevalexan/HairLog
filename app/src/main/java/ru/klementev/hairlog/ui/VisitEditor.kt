package ru.klementev.hairlog.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.klementev.hairlog.data.AppSettings
import ru.klementev.hairlog.data.Visit
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun VisitEditor(
    initial: Visit?,
    template: Visit?,
    presetDate: Long? = null,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (Visit) -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    val startPrice = initial?.price ?: if (initial?.withChild == false) {
        settings.priceAlone
    } else {
        settings.priceWithSon
    }
    val leadMinutes = settings.reminderLeadMinutes
    val clock = formatClock(settings.hour, settings.minute)

    var dateMillis by remember {
        mutableStateOf(
            initial?.dateMillis
                ?: presetDate
                ?: nextOnSchedule(System.currentTimeMillis(), settings)
        )
    }
    var withChild by remember { mutableStateOf(initial?.withChild ?: true) }
    var salon by remember {
        mutableStateOf(
            initial?.salon?.takeIf { it.isNotBlank() }
                ?: template?.salon?.takeIf { it.isNotBlank() }
                ?: settings.salon
        )
    }
    var address by remember {
        mutableStateOf(
            initial?.address?.takeIf { it.isNotBlank() }
                ?: template?.address?.takeIf { it.isNotBlank() }
                ?: settings.address
        )
    }
    var service by remember {
        mutableStateOf(
            initial?.service?.takeIf { it.isNotBlank() }
                ?: template?.service?.takeIf { it.isNotBlank() }
                ?: settings.service
        )
    }
    var price by remember { mutableStateOf(startPrice.toString()) }
    var tip by remember {
        mutableStateOf(if ((initial?.tip ?: 0) > 0) initial!!.tip.toString() else "")
    }
    var confirmDelete by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.padding(
                        start = 4.dp,
                        end = 4.dp,
                        top = statusTop.coerceAtLeast(8.dp)
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть")
                    }
                    Text(
                        text = if (initial == null) "Новый поход" else "Поход",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (onDelete != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить")
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Block {
                        SectionLabel("Когда")
                        Text(
                            "${formatWeekdayDate(dateMillis)}, ${formatTime(dateMillis)}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            "Обычно вы ходите по ${weekdayDative(settings.weekday)} в $clock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                pickDateTime(context, dateMillis) { picked -> dateMillis = picked }
                            }) {
                                Text("Изменить дату и время")
                            }
                            if (initial == null) {
                                TextButton(onClick = {
                                    dateMillis = nextOnSchedule(System.currentTimeMillis(), settings)
                                }) {
                                    Text("По расписанию")
                                }
                            }
                        }
                    }

                    Block {
                        SectionLabel("Кто идёт")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !withChild,
                                onClick = {
                                    withChild = false
                                    price = settings.priceAlone.toString()
                                },
                                label = { Text("Один · ${formatMoney(settings.priceAlone)}") }
                            )
                            FilterChip(
                                selected = withChild,
                                onClick = {
                                    withChild = true
                                    price = settings.priceWithSon.toString()
                                },
                                label = { Text("С сыном · ${formatMoney(settings.priceWithSon)}") }
                            )
                        }
                        val sonPrice = settings.priceWithSon - settings.priceAlone
                        Text(
                            if (settings.priceAlone > 0 && sonPrice > 0) {
                                "Стрижка себе ${formatMoney(settings.priceAlone)}, сыну ${formatMoney(sonPrice)}. Вместе ${formatMoney(settings.priceWithSon)}."
                            } else {
                                "Цены можно изменить в настройках."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Block {
                        SectionLabel("Место")
                        OutlinedTextField(
                            value = salon,
                            onValueChange = { salon = it },
                            label = { Text("Салон или мастер") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        HintButton("Как в прошлый раз: ${template?.salon}", template?.salon, salon) {
                            salon = it
                        }
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Адрес") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        HintButton("Адрес: ${template?.address}", template?.address, address) {
                            address = it
                        }
                    }

                    Block {
                        SectionLabel("Услуга и деньги")
                        OutlinedTextField(
                            value = service,
                            onValueChange = { service = it },
                            label = { Text("Услуга") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        HintButton("Обычно: ${template?.service}", template?.service, service) {
                            service = it
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = price,
                                onValueChange = { if (it.all(Char::isDigit)) price = it },
                                label = { Text("Цена, ₽") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = tip,
                                onValueChange = { if (it.all(Char::isDigit)) tip = it },
                                label = { Text("Чаевые, ₽") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Block {
                        SectionLabel("Напоминание")
                        Text(
                            "За ${leadText(leadMinutes)} до стрижки",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        val at = dateMillis - leadMinutes * 60_000L
                        if (at > System.currentTimeMillis()) {
                            Text(
                                "Уведомление придёт ${formatDate(at)} в ${formatTime(at)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                "Время напоминания уже прошло, уведомление не придёт",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.background,
                    tonalElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier
                            .imePadding()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = navBottom.coerceAtLeast(58.dp)
                            )
                    ) {
                        Button(
                            onClick = {
                                val visit = Visit(
                                    id = initial?.id ?: 0L,
                                    dateMillis = dateMillis,
                                    salon = salon.trim(),
                                    address = address.trim(),
                                    service = service.trim(),
                                    price = price.toIntOrNull() ?: 0,
                                    tip = tip.toIntOrNull() ?: 0,
                                    reminderMillis = dateMillis - leadMinutes * 60_000L,
                                    withChild = withChild
                                )
                                if (visit.dateMillis == 0L) {
                                    Toast.makeText(context, "Выберите дату", Toast.LENGTH_SHORT).show()
                                } else {
                                    onSave(visit)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Text("Сохранить", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить запись?") },
            text = { Text("Восстановить её не получится.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun Block(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun HintButton(
    label: String,
    suggestion: String?,
    current: String,
    onPick: (String) -> Unit
) {
    if (suggestion.isNullOrBlank() || suggestion == current) return
    TextButton(onClick = { onPick(suggestion) }) {
        Text(label, maxLines = 2)
    }
}

private fun pickDateTime(context: Context, startMillis: Long, onPicked: (Long) -> Unit) {
    val calendar = Calendar.getInstance().apply { timeInMillis = startMillis }
    DatePickerDialog(
        context,
        { _, year, month, day ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, day)
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    calendar.set(Calendar.HOUR_OF_DAY, hour)
                    calendar.set(Calendar.MINUTE, minute)
                    calendar.set(Calendar.SECOND, 0)
                    onPicked(calendar.timeInMillis)
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
            ).show()
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}
