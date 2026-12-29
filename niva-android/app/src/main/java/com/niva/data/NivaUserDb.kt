package com.niva.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.database.sqlite.SQLiteStatement
import com.niva.model.FoodItem
import com.niva.model.ThaliEntry
import org.json.JSONObject

/**
 * Dedicated SQLite storage for user data (`niva_user.db`), kept completely separate
 * from the replaceable read-mostly `niva_catalog.db` asset so catalog schema upgrades
 * and USDA OTA syncs never affect user history or logged online foods.
 *
 * Tables:
 * - `daily_logs`: indexed per-day logged food entries (scales to years of history)
 * - `online_foods`: persisted Open Food Facts & NIH DSLD foods with no LRU eviction
 */
class NivaUserDb(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    private val lock = Any()

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_logs (
                date_iso TEXT NOT NULL,
                position INTEGER NOT NULL,
                code TEXT NOT NULL,
                grams INTEGER NOT NULL,
                eaten INTEGER NOT NULL,
                meal TEXT NOT NULL,
                PRIMARY KEY (date_iso, position)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS online_foods (
                code TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                scientific_name TEXT NOT NULL,
                group_name TEXT NOT NULL,
                tags TEXT NOT NULL,
                default_grams INTEGER,
                values_json TEXT NOT NULL,
                updated_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS weight_logs (
                date_iso TEXT PRIMARY KEY,
                weight_kg REAL NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun getEntriesForDate(dateKey: String): List<ThaliEntry> = synchronized(lock) {
        val out = ArrayList<ThaliEntry>()
        readableDatabase.rawQuery(
            "SELECT code, grams, eaten, meal FROM daily_logs WHERE date_iso = ? ORDER BY position ASC",
            arrayOf(dateKey)
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    ThaliEntry(
                        code = c.getString(0),
                        grams = c.getInt(1).coerceIn(1, 5000),
                        eaten = c.getInt(2) != 0,
                        meal = c.getString(3).ifBlank { "lunch" }
                    )
                )
            }
        }
        out
    }

    fun getEntriesInRange(startIso: String, endIso: String): Map<String, List<ThaliEntry>> = synchronized(lock) {
        val out = LinkedHashMap<String, MutableList<ThaliEntry>>()
        readableDatabase.rawQuery(
            "SELECT date_iso, code, grams, eaten, meal FROM daily_logs WHERE date_iso >= ? AND date_iso <= ? ORDER BY date_iso ASC, position ASC",
            arrayOf(startIso, endIso)
        ).use { c ->
            while (c.moveToNext()) {
                val dateIso = c.getString(0)
                val list = out.getOrPut(dateIso) { ArrayList() }
                list.add(
                    ThaliEntry(
                        code = c.getString(1),
                        grams = c.getInt(2).coerceIn(1, 5000),
                        eaten = c.getInt(3) != 0,
                        meal = c.getString(4).ifBlank { "lunch" }
                    )
                )
            }
        }
        out
    }

    fun getAllLogs(): Map<String, List<ThaliEntry>> = synchronized(lock) {
        val out = LinkedHashMap<String, MutableList<ThaliEntry>>()
        readableDatabase.rawQuery(
            "SELECT date_iso, code, grams, eaten, meal FROM daily_logs ORDER BY date_iso ASC, position ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val dateIso = c.getString(0)
                val list = out.getOrPut(dateIso) { ArrayList() }
                list.add(
                    ThaliEntry(
                        code = c.getString(1),
                        grams = c.getInt(2).coerceIn(1, 5000),
                        eaten = c.getInt(3) != 0,
                        meal = c.getString(4).ifBlank { "lunch" }
                    )
                )
            }
        }
        out
    }

    fun findMostRecentLoggedDay(minIso: String, beforeIso: String): Pair<String, List<ThaliEntry>>? = synchronized(lock) {
        val db = readableDatabase
        val foundDate = db.rawQuery(
            "SELECT date_iso FROM daily_logs WHERE date_iso >= ? AND date_iso < ? ORDER BY date_iso DESC LIMIT 1",
            arrayOf(minIso, beforeIso)
        ).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: return@synchronized null

        val entries = ArrayList<ThaliEntry>()
        db.rawQuery(
            "SELECT code, grams, eaten, meal FROM daily_logs WHERE date_iso = ? ORDER BY position ASC",
            arrayOf(foundDate)
        ).use { c ->
            while (c.moveToNext()) {
                entries.add(
                    ThaliEntry(
                        code = c.getString(0),
                        grams = c.getInt(1).coerceIn(1, 5000),
                        eaten = c.getInt(2) != 0,
                        meal = c.getString(3).ifBlank { "lunch" }
                    )
                )
            }
        }
        if (entries.isEmpty()) null else foundDate to entries
    }

    fun countLoggedDays(): Int = synchronized(lock) {
        readableDatabase.rawQuery("SELECT COUNT(DISTINCT date_iso) FROM daily_logs", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun replaceEntriesForDate(dateKey: String, entries: List<ThaliEntry>) = synchronized(lock) {
        val db = writableDatabase
        db.beginTransaction()
        var stmt: SQLiteStatement? = null
        try {
            db.delete("daily_logs", "date_iso = ?", arrayOf(dateKey))
            if (entries.isNotEmpty()) {
                stmt = db.compileStatement(INSERT_LOG_SQL)
                for (i in entries.indices) {
                    bindEntry(stmt, dateKey, i, entries[i])
                    stmt.executeInsert()
                }
            }
            db.setTransactionSuccessful()
        } finally {
            runCatching { stmt?.close() }
            db.endTransaction()
        }
    }

    fun replaceAllLogs(logs: Map<String, List<ThaliEntry>>) = synchronized(lock) {
        val db = writableDatabase
        db.beginTransaction()
        var stmt: SQLiteStatement? = null
        try {
            db.delete("daily_logs", null, null)
            stmt = db.compileStatement(INSERT_LOG_SQL)
            for ((dateKey, entries) in logs) {
                for (i in entries.indices) {
                    bindEntry(stmt, dateKey, i, entries[i])
                    stmt.executeInsert()
                }
            }
            db.setTransactionSuccessful()
        } finally {
            runCatching { stmt?.close() }
            db.endTransaction()
        }
    }

    fun upsertOnlineFood(food: FoodItem) = synchronized(lock) {
        val vObj = JSONObject()
        food.values.forEach { (k, v) -> if (v.isFinite() && v > 0.0) vObj.put(k, v) }
        val cv = ContentValues().apply {
            put("code", food.code)
            put("name", food.name)
            put("scientific_name", food.scientificName)
            put("group_name", food.groupName)
            put("tags", food.tags)
            put("default_grams", food.defaultGrams ?: 100)
            put("values_json", vObj.toString())
            put("updated_at_ms", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("online_foods", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllOnlineFoods(): List<FoodItem> = synchronized(lock) {
        val out = ArrayList<FoodItem>()
        readableDatabase.rawQuery(
            "SELECT code, name, scientific_name, group_name, tags, default_grams, values_json FROM online_foods ORDER BY updated_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val values = parseValuesMap(c.getString(6))
                out.add(
                    FoodItem(
                        code = c.getString(0),
                        name = c.getString(1),
                        scientificName = c.getString(2),
                        localNames = "",
                        groupName = c.getString(3),
                        regions = 0,
                        tags = c.getString(4),
                        values = values,
                        errors = emptyMap(),
                        defaultGrams = if (c.isNull(5)) 100 else c.getInt(5)
                    )
                )
            }
        }
        out
    }

    fun replaceAllOnlineFoods(foods: List<FoodItem>) = synchronized(lock) {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        var stmt: SQLiteStatement? = null
        try {
            db.delete("online_foods", null, null)
            if (foods.isNotEmpty()) {
                stmt = db.compileStatement(INSERT_ONLINE_FOOD_SQL)
                for ((idx, f) in foods.withIndex()) {
                    val vObj = JSONObject()
                    f.values.forEach { (k, v) -> if (v.isFinite() && v > 0.0) vObj.put(k, v) }
                    stmt.clearBindings()
                    stmt.bindString(1, f.code)
                    stmt.bindString(2, f.name)
                    stmt.bindString(3, f.scientificName)
                    stmt.bindString(4, f.groupName)
                    stmt.bindString(5, f.tags)
                    stmt.bindLong(6, (f.defaultGrams ?: 100).toLong())
                    stmt.bindString(7, vObj.toString())
                    stmt.bindLong(8, now - idx)
                    stmt.executeInsert()
                }
            }
            db.setTransactionSuccessful()
        } finally {
            runCatching { stmt?.close() }
            db.endTransaction()
        }
    }

    private fun parseValuesMap(raw: String): Map<String, Double> {
        if (raw.length <= 2) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = HashMap<String, Double>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optDouble(k, Double.NaN)
                if (v.isFinite() && v > 0.0) map[k] = v
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun bindEntry(stmt: SQLiteStatement, dateKey: String, pos: Int, entry: ThaliEntry) {
        stmt.clearBindings()
        stmt.bindString(1, dateKey)
        stmt.bindLong(2, pos.toLong())
        stmt.bindString(3, entry.code)
        stmt.bindLong(4, entry.grams.coerceIn(1, 5000).toLong())
        stmt.bindLong(5, if (entry.eaten) 1L else 0L)
        stmt.bindString(6, entry.meal.ifBlank { "lunch" })
    }


    fun upsertWeight(dateIso: String, weightKg: Double) = synchronized(lock) {
        val clean = weightKg.coerceIn(25.0, 250.0)
        val cv = ContentValues().apply {
            put("date_iso", dateIso)
            put("weight_kg", clean)
        }
        writableDatabase.insertWithOnConflict("weight_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteWeight(dateIso: String) = synchronized(lock) {
        writableDatabase.delete("weight_logs", "date_iso = ?", arrayOf(dateIso))
    }

    fun getAllWeights(): List<Pair<String, Double>> = synchronized(lock) {
        val out = ArrayList<Pair<String, Double>>()
        readableDatabase.rawQuery(
            "SELECT date_iso, weight_kg FROM weight_logs ORDER BY date_iso ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val w = c.getDouble(1)
                if (w.isFinite() && w in 25.0..250.0) {
                    out.add(c.getString(0) to w)
                }
            }
        }
        out
    }

    fun replaceAllWeights(weights: Map<String, Double>) = synchronized(lock) {
        val db = writableDatabase
        db.beginTransaction()
        var stmt: SQLiteStatement? = null
        try {
            db.delete("weight_logs", null, null)
            if (weights.isNotEmpty()) {
                stmt = db.compileStatement("INSERT OR REPLACE INTO weight_logs (date_iso, weight_kg) VALUES (?,?)")
                for ((dateIso, w) in weights) {
                    if (!w.isFinite()) continue
                    stmt.clearBindings()
                    stmt.bindString(1, dateIso)
                    stmt.bindDouble(2, w.coerceIn(25.0, 250.0))
                    stmt.executeInsert()
                }
            }
            db.setTransactionSuccessful()
        } finally {
            runCatching { stmt?.close() }
            db.endTransaction()
        }
    }

    companion object {
        private const val DB_NAME = "niva_user.db"
        private const val DB_VERSION = 3
        private const val INSERT_LOG_SQL =
            "INSERT INTO daily_logs (date_iso, position, code, grams, eaten, meal) VALUES (?,?,?,?,?,?)"
        private const val INSERT_ONLINE_FOOD_SQL =
            "INSERT OR REPLACE INTO online_foods (code, name, scientific_name, group_name, tags, default_grams, values_json, updated_at_ms) VALUES (?,?,?,?,?,?,?,?)"
    }
}
