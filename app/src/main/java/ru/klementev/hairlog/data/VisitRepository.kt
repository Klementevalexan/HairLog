package ru.klementev.hairlog.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

private class VisitDb(context: Context) :
    SQLiteOpenHelper(context, "hairlog.db", null, 4) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE visits (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                date_millis INTEGER NOT NULL,
                salon TEXT NOT NULL DEFAULT '',
                address TEXT NOT NULL DEFAULT '',
                service TEXT NOT NULL DEFAULT '',
                price INTEGER NOT NULL DEFAULT 0,
                tip INTEGER NOT NULL DEFAULT 0,
                reminder_millis INTEGER,
                with_child INTEGER NOT NULL DEFAULT 0
            )"""
        )
        db.execSQL("CREATE INDEX idx_visits_date ON visits(date_millis)")
        createWeatherTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE visits ADD COLUMN with_child INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 3) {
            // Напоминание теперь всегда за час до стрижки.
            db.execSQL("UPDATE visits SET reminder_millis = date_millis - 3600000")
        }
        if (oldVersion < 4) {
            createWeatherTable(db)
        }
    }

    private fun createWeatherTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS weather (
                date TEXT NOT NULL,
                hour INTEGER NOT NULL,
                temp_c REAL NOT NULL,
                precip_prob INTEGER NOT NULL,
                precip_mm REAL NOT NULL,
                code INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                PRIMARY KEY (date, hour)
            )"""
        )
    }
}

class VisitRepository(context: Context) {

    private val helper = VisitDb(context.applicationContext)

    fun all(): List<Visit> {
        val result = mutableListOf<Visit>()
        helper.readableDatabase.query(
            "visits", null, null, null, null, null, "date_millis DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(readVisit(cursor))
            }
        }
        return result
    }

    fun find(id: Long): Visit? = all().firstOrNull { it.id == id }

    fun insert(visit: Visit): Long {
        val values = toValues(visit)
        return helper.writableDatabase.insert("visits", null, values)
    }

    fun update(visit: Visit) {
        helper.writableDatabase.update(
            "visits", toValues(visit), "_id = ?", arrayOf(visit.id.toString())
        )
    }

    fun delete(id: Long) {
        helper.writableDatabase.delete("visits", "_id = ?", arrayOf(id.toString()))
    }

    fun weatherAll(): Map<String, HourWeather> {
        val result = mutableMapOf<String, HourWeather>()
        helper.readableDatabase.query(
            "weather", null, null, null, null, null, null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val item = HourWeather(
                    date = cursor.getString(cursor.getColumnIndexOrThrow("date")),
                    hour = cursor.getInt(cursor.getColumnIndexOrThrow("hour")),
                    tempC = cursor.getDouble(cursor.getColumnIndexOrThrow("temp_c")),
                    precipProb = cursor.getInt(cursor.getColumnIndexOrThrow("precip_prob")),
                    precipMm = cursor.getDouble(cursor.getColumnIndexOrThrow("precip_mm")),
                    code = cursor.getInt(cursor.getColumnIndexOrThrow("code")),
                    updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at"))
                )
                result[weatherKey(item.date, item.hour)] = item
            }
        }
        return result
    }

    fun replaceWeather(rows: List<HourWeather>) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("weather", null, null)
            val values = ContentValues()
            for (row in rows) {
                values.clear()
                values.put("date", row.date)
                values.put("hour", row.hour)
                values.put("temp_c", row.tempC)
                values.put("precip_prob", row.precipProb)
                values.put("precip_mm", row.precipMm)
                values.put("code", row.code)
                values.put("updated_at", row.updatedAt)
                db.insertWithOnConflict("weather", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun readVisit(cursor: android.database.Cursor): Visit {
        val reminder = cursor.getColumnIndexOrThrow("reminder_millis")
        return Visit(
            id = cursor.getLong(cursor.getColumnIndexOrThrow("_id")),
            dateMillis = cursor.getLong(cursor.getColumnIndexOrThrow("date_millis")),
            salon = cursor.getString(cursor.getColumnIndexOrThrow("salon")),
            address = cursor.getString(cursor.getColumnIndexOrThrow("address")),
            service = cursor.getString(cursor.getColumnIndexOrThrow("service")),
            price = cursor.getInt(cursor.getColumnIndexOrThrow("price")),
            tip = cursor.getInt(cursor.getColumnIndexOrThrow("tip")),
            reminderMillis = if (cursor.isNull(reminder)) null else cursor.getLong(reminder),
            withChild = cursor.getInt(cursor.getColumnIndexOrThrow("with_child")) == 1
        )
    }

    private fun toValues(visit: Visit): ContentValues = ContentValues().apply {
        put("date_millis", visit.dateMillis)
        put("salon", visit.salon)
        put("address", visit.address)
        put("service", visit.service)
        put("price", visit.price)
        put("tip", visit.tip)
        put("with_child", if (visit.withChild) 1 else 0)
        if (visit.reminderMillis == null) {
            putNull("reminder_millis")
        } else {
            put("reminder_millis", visit.reminderMillis)
        }
    }
}
