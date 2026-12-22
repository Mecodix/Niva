package com.niva.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.database.sqlite.SQLiteStatement
import com.niva.model.ThaliEntry

/**
 * Dedicated SQLite storage for user daily food logs (`niva_user.db`), kept completely
 * separate from the replaceable read-mostly `niva_catalog.db` asset so catalog schema
 * upgrades and USDA OTA syncs never affect user history.
 *
 * Scales to years of daily logs with indexed date/range queries and atomic transactions
 * instead of re-parsing and rewriting a single SharedPreferences JSON blob.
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
                stmt = db.compileStatement(INSERT_SQL)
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
            stmt = db.compileStatement(INSERT_SQL)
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

    fun mergeLogsIfDatesMissing(logs: Map<String, List<ThaliEntry>>) = synchronized(lock) {
        if (logs.isEmpty()) return@synchronized
        val db = writableDatabase
        db.beginTransaction()
        var stmt: SQLiteStatement? = null
        try {
            stmt = db.compileStatement(INSERT_SQL)
            for ((dateKey, entries) in logs) {
                if (entries.isEmpty()) continue
                val exists = db.rawQuery(
                    "SELECT 1 FROM daily_logs WHERE date_iso = ? LIMIT 1",
                    arrayOf(dateKey)
                ).use { it.moveToFirst() }
                if (exists) continue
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

    private fun bindEntry(stmt: SQLiteStatement, dateKey: String, pos: Int, entry: ThaliEntry) {
        stmt.clearBindings()
        stmt.bindString(1, dateKey)
        stmt.bindLong(2, pos.toLong())
        stmt.bindString(3, entry.code)
        stmt.bindLong(4, entry.grams.coerceIn(1, 5000).toLong())
        stmt.bindLong(5, if (entry.eaten) 1L else 0L)
        stmt.bindString(6, entry.meal.ifBlank { "lunch" })
    }

    companion object {
        private const val DB_NAME = "niva_user.db"
        private const val DB_VERSION = 1
        private const val INSERT_SQL =
            "INSERT INTO daily_logs (date_iso, position, code, grams, eaten, meal) VALUES (?,?,?,?,?,?)"
    }
}
