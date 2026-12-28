package ru.klementev.hairlog.data

import android.content.Context
import java.util.Calendar

/**
 * Пользовательские настройки. Значения по умолчанию совпадают с прежними
 * зашитыми в код данными, чтобы после обновления ничего не поменялось само.
 */
data class AppSettings(
    val weekday: Int = Calendar.TUESDAY,
    val hour: Int = 19,
    val minute: Int = 30,
    val periodDays: Int = 14,
    val salon: String = "Мария",
    val address: String = "ул. Маршала Чуйкова д.32, кв.117, 1 этаж.",
    val service: String = "Стрижка",
    val priceAlone: Int = 600,
    val priceWithSon: Int = 1100,
    val reminderLeadMinutes: Int = 60,
    val weatherEnabled: Boolean = true,
    val weatherInReminder: Boolean = true,
    val themeMode: String = THEME_SYSTEM
) {
    companion object {
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }
}

object SettingsStore {

    private const val PREFS = "settings"

    fun load(context: Context): AppSettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val defaults = AppSettings()
        return AppSettings(
            weekday = prefs.getInt("weekday", defaults.weekday)
                .takeIf { it in Calendar.SUNDAY..Calendar.SATURDAY } ?: defaults.weekday,
            hour = prefs.getInt("hour", defaults.hour).coerceIn(0, 23),
            minute = prefs.getInt("minute", defaults.minute).coerceIn(0, 59),
            periodDays = prefs.getInt("periodDays", defaults.periodDays).coerceIn(1, 60),
            salon = prefs.getString("salon", defaults.salon) ?: defaults.salon,
            address = prefs.getString("address", defaults.address) ?: defaults.address,
            service = prefs.getString("service", defaults.service) ?: defaults.service,
            priceAlone = prefs.getInt("priceAlone", defaults.priceAlone).coerceAtLeast(0),
            priceWithSon = prefs.getInt("priceWithSon", defaults.priceWithSon).coerceAtLeast(0),
            reminderLeadMinutes = prefs.getInt("reminderLeadMinutes", defaults.reminderLeadMinutes)
                .coerceIn(1, 7 * 24 * 60),
            weatherEnabled = prefs.getBoolean("weatherEnabled", defaults.weatherEnabled),
            weatherInReminder = prefs.getBoolean("weatherInReminder", defaults.weatherInReminder),
            themeMode = (prefs.getString("themeMode", defaults.themeMode) ?: defaults.themeMode)
                .takeIf {
                    it == AppSettings.THEME_SYSTEM ||
                        it == AppSettings.THEME_LIGHT ||
                        it == AppSettings.THEME_DARK
                } ?: defaults.themeMode
        )
    }

    fun save(context: Context, settings: AppSettings) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt("weekday", settings.weekday)
            .putInt("hour", settings.hour)
            .putInt("minute", settings.minute)
            .putInt("periodDays", settings.periodDays)
            .putString("salon", settings.salon)
            .putString("address", settings.address)
            .putString("service", settings.service)
            .putInt("priceAlone", settings.priceAlone)
            .putInt("priceWithSon", settings.priceWithSon)
            .putInt("reminderLeadMinutes", settings.reminderLeadMinutes)
            .putBoolean("weatherEnabled", settings.weatherEnabled)
            .putBoolean("weatherInReminder", settings.weatherInReminder)
            .putString("themeMode", settings.themeMode)
            .apply()
    }
}
