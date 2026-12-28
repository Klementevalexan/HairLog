package ru.klementev.hairlog

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.klementev.hairlog.data.HourWeather
import ru.klementev.hairlog.data.SettingsStore
import ru.klementev.hairlog.data.Visit
import ru.klementev.hairlog.data.VisitRepository
import ru.klementev.hairlog.reminder.ReminderScheduler
import ru.klementev.hairlog.ui.CalendarScreen
import ru.klementev.hairlog.ui.HOUR_MILLIS
import ru.klementev.hairlog.ui.HairLogTheme
import ru.klementev.hairlog.ui.SettingsScreen
import ru.klementev.hairlog.ui.StatisticsScreen
import ru.klementev.hairlog.ui.VisitEditor
import ru.klementev.hairlog.ui.VisitList
import ru.klementev.hairlog.weather.LocationHelper
import ru.klementev.hairlog.weather.WeatherApi

private val TABS = listOf("Походы", "Статистика", "Календарь")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderScheduler.createChannel(this)
        ReminderScheduler.rescheduleAll(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        setContent {
            AppRoot()
        }
    }
}

private fun hasLocationPermission(context: android.content.Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val repository = remember { VisitRepository(context) }

    var settings by remember { mutableStateOf(SettingsStore.load(context)) }
    var visits by remember { mutableStateOf<List<Visit>>(emptyList()) }
    var weather by remember { mutableStateOf<Map<String, HourWeather>>(emptyMap()) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    val pagerState = rememberPagerState(pageCount = { TABS.size })
    val scope = rememberCoroutineScope()
    var editorOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Visit?>(null) }
    var presetDate by remember { mutableStateOf<Long?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }

    var locationAllowed by remember { mutableStateOf(hasLocationPermission(context)) }
    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> locationAllowed = granted }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                locationAllowed = hasLocationPermission(context)
                now = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun reload() {
        visits = repository.all()
        weather = repository.weatherAll()
    }

    fun removeVisit(visit: Visit) {
        repository.delete(visit.id)
        ReminderScheduler.cancel(context, visit.id.toInt())
        reload()
    }

    fun openNew(date: Long?) {
        editing = null
        presetDate = date
        editorOpen = true
    }

    LaunchedEffect(Unit) { reload() }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    LaunchedEffect(Unit) {
        if (settings.weatherEnabled && !locationAllowed) {
            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    val weatherUpdatedAt = weather.values.maxOfOrNull { it.updatedAt } ?: 0L
    LaunchedEffect(locationAllowed, visits.size, weatherUpdatedAt, settings.weatherEnabled) {
        if (!settings.weatherEnabled || !locationAllowed) return@LaunchedEffect
        val current = System.currentTimeMillis()
        if (weather.isNotEmpty() && current - weatherUpdatedAt < HOUR_MILLIS) return@LaunchedEffect
        val rows = withContext(Dispatchers.IO) {
            val coords = LocationHelper.getLocation(context) ?: return@withContext null
            runCatching { WeatherApi.fetch(coords.first, coords.second) }.getOrNull()
        }
        if (!rows.isNullOrEmpty()) {
            withContext(Dispatchers.IO) { repository.replaceWeather(rows) }
            weather = repository.weatherAll()
            ReminderScheduler.rescheduleAll(context)
        }
    }

    val shownWeather = if (settings.weatherEnabled) weather else emptyMap()

    HairLogTheme(themeMode = settings.themeMode) {
        Scaffold(
            topBar = {
                AppHeader(
                    page = pagerState.currentPage,
                    onTab = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                    onSettings = { settingsOpen = true }
                )
            },
            floatingActionButton = {
                if (pagerState.currentPage != 1) {
                    RecordButton(onClick = { openNew(null) })
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondBoundsPageCount = 1
                ) { page ->
                    when (page) {
                        0 -> VisitList(
                            visits = visits,
                            weather = shownWeather,
                            settings = settings,
                            now = now,
                            onOpen = { visit ->
                                editing = visit
                                presetDate = null
                                editorOpen = true
                            },
                            onPlan = { millis -> openNew(millis) },
                            onDelete = { visit -> removeVisit(visit) }
                        )

                        1 -> StatisticsScreen(
                            visits = visits,
                            settings = settings,
                            now = now
                        )

                        else -> CalendarScreen(
                            visits = visits,
                            weather = shownWeather,
                            settings = settings,
                            now = now,
                            onPlan = { millis -> openNew(millis) }
                        )
                    }
                }
            }
        }

        if (editorOpen) {
            VisitEditor(
                initial = editing,
                template = visits.firstOrNull(),
                presetDate = presetDate,
                settings = settings,
                onDismiss = { editorOpen = false },
                onSave = { visit ->
                    val id = if (visit.id == 0L) {
                        repository.insert(visit)
                    } else {
                        repository.update(visit)
                        visit.id
                    }
                    val freshWeather = repository.weatherAll()
                    ReminderScheduler.scheduleVisit(
                        context,
                        visit.copy(id = id),
                        settings,
                        freshWeather
                    )
                    reload()
                    editorOpen = false
                },
                onDelete = {
                    val current = editing
                    if (current != null) {
                        removeVisit(current)
                    }
                    editorOpen = false
                }
            )
        }

        if (settingsOpen) {
            SettingsScreen(
                settings = settings,
                onDismiss = { settingsOpen = false },
                onSave = { updated ->
                    SettingsStore.save(context, updated)
                    settings = updated
                    settingsOpen = false
                    ReminderScheduler.rescheduleAll(context)
                    now = System.currentTimeMillis()
                    locationAllowed = hasLocationPermission(context)
                }
            )
        }
    }
}

@Composable
private fun RecordButton(onClick: () -> Unit) {
    val shape = RoundedCornerShape(
        topStart = 22.dp,
        topEnd = 10.dp,
        bottomEnd = 22.dp,
        bottomStart = 10.dp
    )
    Row(
        modifier = Modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Color(0xFF0B4F45),
                spotColor = Color(0xFF0B4F45)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0E7C6B), Color(0xFF17A88F))
                )
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Add,
            contentDescription = null,
            tint = Color.White
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            "Записать поход",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun AppHeader(page: Int, onTab: (Int) -> Unit, onSettings: () -> Unit) {
    val headerFg = Color.White

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(
                RoundedCornerShape(
                    bottomStart = 28.dp,
                    bottomEnd = 28.dp
                )
            )
    ) {
        Image(
            painter = painterResource(R.drawable.header_bg),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop
        )
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1F6F62), Color(0xFF0B2B26))
                            )
                        )
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFF5C077), Color(0x66FFFFFF))
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.header_badge),
                        contentDescription = null,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    "Журнал стрижек",
                    style = MaterialTheme.typography.headlineMedium,
                    color = headerFg,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 14.dp)
                )
                IconButton(onClick = onSettings) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Настройки",
                        tint = headerFg
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            TabRow(
                selectedTabIndex = page,
                containerColor = Color.Transparent,
                contentColor = headerFg,
                divider = {},
                indicator = { positions ->
                    if (page < positions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[page]),
                            height = 3.dp,
                            color = headerFg
                        )
                    }
                }
            ) {
                TABS.forEachIndexed { index, title ->
                    Tab(
                        selected = page == index,
                        onClick = { onTab(index) },
                        text = { Text(title, style = MaterialTheme.typography.labelLarge) }
                    )
                }
            }
        }
    }
}
