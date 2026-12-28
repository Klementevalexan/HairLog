package ru.klementev.hairlog.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import ru.klementev.hairlog.data.AppSettings
import java.util.Calendar

private val LEAD_OPTIONS = listOf(15, 30, 60, 120, 1440)
private val PERIOD_OPTIONS = listOf(7, 14, 21, 28)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    val context = LocalContext.current
    val defaults = remember { AppSettings() }

    var weekday by remember { mutableStateOf(settings.weekday) }
    var hour by remember { mutableStateOf(settings.hour) }
    var minute by remember { mutableStateOf(settings.minute) }
    var periodDays by remember { mutableStateOf(settings.periodDays.toString()) }
    var salon by remember { mutableStateOf(settings.salon) }
    var address by remember { mutableStateOf(settings.address) }
    var service by remember { mutableStateOf(settings.service) }
    var priceAlone by remember { mutableStateOf(settings.priceAlone.toString()) }
    var priceWithSon by remember { mutableStateOf(settings.priceWithSon.toString()) }
    var leadMinutes by remember { mutableStateOf(settings.reminderLeadMinutes) }
    var weatherEnabled by remember { mutableStateOf(settings.weatherEnabled) }
    var weatherInReminder by remember { mutableStateOf(settings.weatherInReminder) }
    var themeMode by remember { mutableStateOf(settings.themeMode) }
    fun hasLocation(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    var locationGranted by remember { mutableStateOf(hasLocation()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> locationGranted = granted }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                locationGranted = hasLocation()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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
                        "Настройки",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Block {
                        SectionLabel("Расписание")
                        Text("День недели обычного похода", style = MaterialTheme.typography.bodyMedium)
                        WeekdayPicker(selected = weekday, onSelect = { weekday = it })
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Время: ${formatClock(hour, minute)}",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> hour = h; minute = m },
                                    hour,
                                    minute,
                                    true
                                ).show()
                            }) { Text("Изменить время") }
                        }
                        OutlinedTextField(
                            value = periodDays,
                            onValueChange = { if (it.all(Char::isDigit) && it.length <= 2) periodDays = it },
                            label = { Text("Период, дней") },
                            supportingText = { Text("Через сколько дней обычно следующий поход") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PERIOD_OPTIONS.forEach { option ->
                                FilterChip(
                                    selected = periodDays == option.toString(),
                                    onClick = { periodDays = option.toString() },
                                    label = { Text("$option") }
                                )
                            }
                        }
                        Text(
                            "Прогноз: последний поход плюс период, затем ближайший подходящий день (${weekdayName(weekday)}) в ${formatClock(hour, minute)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Block {
                        SectionLabel("Мастер и место")
                        OutlinedTextField(
                            value = salon,
                            onValueChange = { salon = it },
                            label = { Text("Салон или мастер по умолчанию") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Адрес по умолчанию") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = service,
                            onValueChange = { service = it },
                            label = { Text("Услуга по умолчанию") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Подставляются в новую запись, если нет прошлых походов или поля пустые. Старые записи не меняются.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Block {
                        SectionLabel("Цены")
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = priceAlone,
                                onValueChange = { if (it.all(Char::isDigit) && it.length <= 7) priceAlone = it },
                                label = { Text("Один, ₽") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = priceWithSon,
                                onValueChange = { if (it.all(Char::isDigit) && it.length <= 7) priceWithSon = it },
                                label = { Text("С сыном, ₽") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Block {
                        SectionLabel("Напоминание")
                        Text(
                            "Напомнить заранее",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LEAD_OPTIONS.take(3).forEach { option ->
                                FilterChip(
                                    selected = leadMinutes == option,
                                    onClick = { leadMinutes = option },
                                    label = { Text(leadText(option)) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LEAD_OPTIONS.drop(3).forEach { option ->
                                FilterChip(
                                    selected = leadMinutes == option,
                                    onClick = { leadMinutes = option },
                                    label = { Text(leadText(option)) }
                                )
                            }
                        }
                    }

                    Block {
                        SectionLabel("Погода")
                        SwitchRow(
                            label = "Показывать прогноз погоды",
                            checked = weatherEnabled,
                            onCheckedChange = { weatherEnabled = it }
                        )
                        SwitchRow(
                            label = "Добавлять погоду в напоминание",
                            checked = weatherInReminder && weatherEnabled,
                            enabled = weatherEnabled,
                            onCheckedChange = { weatherInReminder = it }
                        )
                        if (weatherEnabled) {
                            Text(
                                if (locationGranted) {
                                    "Доступ к геолокации разрешён."
                                } else {
                                    "Доступ к геолокации не выдан, прогноз не загрузится. Разреши его в настройках приложения."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (locationGranted) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                            if (!locationGranted) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TextButton(onClick = {
                                        permissionLauncher.launch(
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    }) { Text("Разрешить доступ") }
                                    TextButton(onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:${context.packageName}")
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }) { Text("Настройки приложения") }
                                }
                            }
                        }
                    }

                    Block {
                        SectionLabel("Оформление")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                AppSettings.THEME_SYSTEM to "Как в системе",
                                AppSettings.THEME_LIGHT to "Светлая",
                                AppSettings.THEME_DARK to "Тёмная"
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { themeMode = mode },
                                    label = { Text(label) }
                                )
                            }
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
                                val updated = settings.copy(
                                    weekday = weekday,
                                    hour = hour,
                                    minute = minute,
                                    periodDays = periodDays.toIntOrNull()?.coerceIn(1, 60)
                                        ?: settings.periodDays,
                                    salon = salon.trim().ifBlank { defaults.salon },
                                    address = address.trim().ifBlank { defaults.address },
                                    service = service.trim().ifBlank { defaults.service },
                                    priceAlone = priceAlone.toIntOrNull()?.coerceAtLeast(0)
                                        ?: settings.priceAlone,
                                    priceWithSon = priceWithSon.toIntOrNull()?.coerceAtLeast(0)
                                        ?: settings.priceWithSon,
                                    reminderLeadMinutes = leadMinutes,
                                    weatherEnabled = weatherEnabled,
                                    weatherInReminder = weatherInReminder,
                                    themeMode = themeMode
                                )
                                onSave(updated)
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
}

@Composable
private fun WeekdayPicker(selected: Int, onSelect: (Int) -> Unit) {
    val days = listOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
        Calendar.SATURDAY,
        Calendar.SUNDAY
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        days.forEach { day ->
            val active = selected == day
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable { onSelect(day) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    weekdayShort(day),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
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
