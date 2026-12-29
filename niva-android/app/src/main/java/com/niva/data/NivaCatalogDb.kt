package com.niva.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.niva.model.FoodGroup
import com.niva.model.FoodItem
import com.niva.model.IfctDatabase
import com.niva.model.IfctMath
import com.niva.model.NutrientMeta
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class CatalogStats(
    val usdaVersion: String,
    val ifctCount: Int,
    val indbCount: Int,
    val usdaCount: Int
)

/**
 * High-performance offline SQLite + FTS4 catalog engine for Niva.
 * Stores IFCT 2017 (542 foods), Anuvaad INDB (1,014 recipes), and USDA (8,217 whole foods)
 * on disk so cold start only loads IFCT + logged items into RAM while Search
 * query INDB/USDA directly via indexed FTS4 / SQLite in milliseconds.
 */
class NivaCatalogDb(private val context: Context) {

    private val lock = Any()
    private var database: SQLiteDatabase? = null

    private val dbPrefs by lazy {
        context.getSharedPreferences("niva_catalog_meta", Context.MODE_PRIVATE)
    }

    private fun ensureOpen(): SQLiteDatabase {
        synchronized(lock) {
            val existing = database
            if (existing != null && existing.isOpen) return existing

            val dbFile = context.getDatabasePath(DB_NAME)
            dbFile.parentFile?.mkdirs()
            val installedVer = dbPrefs.getInt(KEY_ASSET_VER, 0)
            if (!dbFile.exists() || dbFile.length() == 0L || installedVer < ASSET_SCHEMA_VERSION) {
                val tmp = File(dbFile.parentFile, "$DB_NAME.tmp")
                context.assets.open(ASSET_NAME).use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output, 65536) }
                }
                if (dbFile.exists() && !dbFile.delete()) {
                    throw IllegalStateException("Failed to remove stale catalog DB at ${dbFile.absolutePath}")
                }
                if (!tmp.renameTo(dbFile)) {
                    tmp.delete()
                    throw IllegalStateException("Failed to install catalog DB at ${dbFile.absolutePath}")
                }
                dbPrefs.edit().putInt(KEY_ASSET_VER, ASSET_SCHEMA_VERSION).apply()
            }

            val opened = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READWRITE
            )
            database = opened
            return opened
        }
    }

    fun loadIfctDatabase(): IfctDatabase {
        synchronized(lock) {
            val db = ensureOpen()

            val nutrients = ArrayList<NutrientMeta>(220)
            db.rawQuery(
                "SELECT code, name, tags, factor, unit, chapter, depth, is_aggregate, rda_male, rda_female, upper_limit FROM nutrients",
                null
            ).use { c ->
                while (c.moveToNext()) {
                    nutrients.add(
                        NutrientMeta(
                            code = c.getString(0),
                            name = c.getString(1),
                            tags = c.getString(2),
                            factor = c.getDouble(3),
                            unit = c.getString(4),
                            chapter = c.getString(5),
                            depth = c.getInt(6),
                            isAggregate = c.getInt(7) == 1,
                            rdaMale = if (c.isNull(8)) null else c.getDouble(8),
                            rdaFemale = if (c.isNull(9)) null else c.getDouble(9),
                            upperLimit = if (c.isNull(10)) null else c.getDouble(10)
                        )
                    )
                }
            }

            val groups = ArrayList<FoodGroup>(24)
            db.rawQuery("SELECT code, name, entries, tags FROM groups", null).use { c ->
                while (c.moveToNext()) {
                    groups.add(FoodGroup(c.getString(0), c.getString(1), c.getInt(2), c.getString(3)))
                }
            }

            val foods = ArrayList<FoodItem>(560)
            db.rawQuery(
                "SELECT code, name, scientific_name, local_names, group_name, regions, tags, default_grams, values_json, errors_json FROM foods WHERE source = 'ifct'",
                null
            ).use { c ->
                while (c.moveToNext()) {
                    foods.add(cursorToFood(c))
                }
            }

            return IfctDatabase(
                nutrients = nutrients,
                nutrientsByCode = nutrients.associateBy { it.code },
                groups = groups,
                foods = foods,
                foodsByCode = foods.associateBy { it.code },
                nutrientsByChapter = nutrients.groupBy { it.chapter }
            )
        }
    }

    fun loadStats(): CatalogStats {
        synchronized(lock) {
            val db = ensureOpen()
            val map = HashMap<String, String>(8)
            db.rawQuery("SELECT key, value FROM meta", null).use { c ->
                while (c.moveToNext()) {
                    map[c.getString(0)] = c.getString(1)
                }
            }
            return CatalogStats(
                usdaVersion = map["usda_version"] ?: "v2025.1",
                ifctCount = map["ifct_count"]?.toIntOrNull() ?: 542,
                indbCount = map["indb_count"]?.toIntOrNull() ?: 1014,
                usdaCount = map["usda_count"]?.toIntOrNull() ?: 8217
            )
        }
    }

    fun getFoodsByCodes(codes: Collection<String>): Map<String, FoodItem> {
        if (codes.isEmpty()) return emptyMap()
        val unique = codes.distinct()
        val out = HashMap<String, FoodItem>(unique.size)
        synchronized(lock) {
            val db = ensureOpen()
            unique.chunked(400).forEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                db.rawQuery(
                    "SELECT code, name, scientific_name, local_names, group_name, regions, tags, default_grams, values_json, errors_json FROM foods WHERE code IN ($placeholders)",
                    chunk.toTypedArray()
                ).use { c ->
                    while (c.moveToNext()) {
                        val item = cursorToFood(c)
                        out[item.code] = item
                    }
                }
            }
        }
        return out
    }

    /**
     * Searches on-disk SQLite foods via FTS4 prefix match (with LIKE fallback for tiny/punctuation tokens).
     * sourceFilter: "all", "offline" (ifct), "recipes" (indb), or "usda".
     */
    private fun cursorToFoodMeta(c: android.database.Cursor): FoodItem {
        val defG = if (c.isNull(7)) null else c.getInt(7)
        return FoodItem(
            code = c.getString(0),
            name = c.getString(1),
            scientificName = c.getString(2),
            localNames = c.getString(3),
            groupName = c.getString(4),
            regions = c.getInt(5),
            tags = c.getString(6),
            values = emptyMap(),
            errors = emptyMap(),
            defaultGrams = defG
        )
    }

    /**
     * Fast metadata-only search (0 JSON parses during candidate scan). Returns lightweight FoodItems
     * with empty values/errors so IfctMath can rank all candidates across IFCT + INDB + USDA without
     * dropping matches, then callers hydrate only the final top-N codes via getFoodsByCodes().
     */
    fun searchFoods(
        query: String,
        sourceFilter: String,
        dietFilter: String,
        limit: Int = 1200
    ): List<FoodItem> {
        val dbSource = when (sourceFilter) {
            "offline" -> "ifct"
            "recipes" -> "indb"
            "usda" -> "usda"
            else -> null
        }
        val trimmed = query.trim()

        synchronized(lock) {
            val db = ensureOpen()
            if (trimmed.isEmpty()) {
                val browseCap = limit.coerceAtMost(120)
                val sql = if (dbSource != null) {
                    "SELECT code, name, scientific_name, local_names, group_name, regions, tags, default_grams FROM foods WHERE source = ? ORDER BY LENGTH(name) ASC"
                } else {
                    "SELECT code, name, scientific_name, local_names, group_name, regions, tags, default_grams FROM foods ORDER BY CASE source WHEN 'ifct' THEN 0 WHEN 'indb' THEN 1 ELSE 2 END, LENGTH(name) ASC"
                }
                val args = if (dbSource != null) arrayOf(dbSource) else null
                val out = ArrayList<FoodItem>(browseCap)
                db.rawQuery(sql, args).use { c ->
                    while (c.moveToNext() && out.size < browseCap) {
                        if (IfctMath.matchesDietFilter(c.getString(6), dietFilter)) {
                            out.add(cursorToFoodMeta(c))
                        }
                    }
                }
                return out
            }

            val tokenGroups = IfctMath.expandQueryTokensForFts(trimmed)
            val results = ArrayList<FoodItem>(256)
            val seenCodes = HashSet<String>(512)

            fun formatFtsTerm(term: String): String? {
                val clean = term.replace(Regex("[^a-z0-9 ]+"), " ").trim().replace(Regex("\\s+"), " ")
                if (clean.isBlank()) return null
                return if (' ' in clean) "\"$clean\"" else "$clean*"
            }

            fun runFtsIntersect(matchClauses: List<String>, targetCap: Int) {
                if (matchClauses.isEmpty()) return
                val subQuery = matchClauses.joinToString(" INTERSECT ") {
                    "SELECT code FROM foods_fts WHERE foods_fts MATCH ?"
                }
                val sql = if (dbSource != null) {
                    """
                    SELECT f.code, f.name, f.scientific_name, f.local_names, f.group_name, f.regions, f.tags, f.default_grams, f.source
                    FROM foods f
                    WHERE f.source = ? AND f.code IN ($subQuery)
                    ORDER BY LENGTH(f.name) ASC
                    """.trimIndent()
                } else {
                    """
                    SELECT f.code, f.name, f.scientific_name, f.local_names, f.group_name, f.regions, f.tags, f.default_grams, f.source
                    FROM foods f
                    WHERE f.code IN ($subQuery)
                    ORDER BY CASE f.source WHEN 'ifct' THEN 0 WHEN 'indb' THEN 1 ELSE 2 END, LENGTH(f.name) ASC
                    """.trimIndent()
                }
                val args = if (dbSource != null) {
                    (listOf(dbSource) + matchClauses).toTypedArray()
                } else {
                    matchClauses.toTypedArray()
                }
                try {
                    val perSourceCap = if (dbSource == null) (targetCap / 2).coerceAtLeast(500) else targetCap
                    val sourceCounts = HashMap<String, Int>(4)
                    db.rawQuery(sql, args).use { c ->
                        while (c.moveToNext() && results.size < targetCap) {
                            val code = c.getString(0)
                            if (code in seenCodes) continue
                            val src = c.getString(8)
                            val curCnt = sourceCounts[src] ?: 0
                            if (curCnt >= perSourceCap) continue
                            if (IfctMath.matchesDietFilter(c.getString(6), dietFilter)) {
                                seenCodes.add(code)
                                sourceCounts[src] = curCnt + 1
                                results.add(cursorToFoodMeta(c))
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Fall through to LIKE / fuzzy fallback if FTS syntax fails
                }
            }

            if (tokenGroups.isNotEmpty()) {
                val clauses = tokenGroups.mapNotNull { group ->
                    val terms = group.mapNotNull { formatFtsTerm(it) }.distinct()
                    if (terms.isEmpty()) null else terms.joinToString(" OR ")
                }
                runFtsIntersect(clauses, limit)
            }

            // Typo-tolerance candidate rescue with generous cap so 1-edit fuzzy matcher isn't truncated
            val rawTokens = IfctMath.parseSearchIntent(trimmed).coreTokens
            if (results.size < 5 && rawTokens.any { it.length >= 4 }) {
                val prefixClauses = rawTokens.mapNotNull { t ->
                    val pfx = t.take(if (t.length >= 5) 3 else 2)
                    formatFtsTerm(pfx)
                }
                runFtsIntersect(prefixClauses, limit.coerceAtLeast(1500))
            }

            if (results.isEmpty()) {
                val escapedLike = trimmed.lowercase(Locale.US)
                    .replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_")
                val likeArg = "%$escapedLike%"
                val likeSql = if (dbSource != null) {
                    "SELECT code, name, scientific_name, local_names, group_name, regions, tags, default_grams FROM foods WHERE source = ? AND (LOWER(name) LIKE ? ESCAPE '\\' OR LOWER(local_names) LIKE ? ESCAPE '\\') ORDER BY LENGTH(name) ASC"
                } else {
                    "SELECT code, name, scientific_name, local_names, group_name, regions, tags, default_grams FROM foods WHERE LOWER(name) LIKE ? ESCAPE '\\' OR LOWER(local_names) LIKE ? ESCAPE '\\' ORDER BY CASE source WHEN 'ifct' THEN 0 WHEN 'indb' THEN 1 ELSE 2 END, LENGTH(name) ASC"
                }
                val likeArgs = if (dbSource != null) {
                    arrayOf(dbSource, likeArg, likeArg)
                } else {
                    arrayOf(likeArg, likeArg)
                }
                db.rawQuery(likeSql, likeArgs).use { c ->
                    while (c.moveToNext() && results.size < limit) {
                        val code = c.getString(0)
                        if (code in seenCodes) continue
                        if (IfctMath.matchesDietFilter(c.getString(6), dietFilter)) {
                            seenCodes.add(code)
                            results.add(cursorToFoodMeta(c))
                        }
                    }
                }
            }
            return results
        }
    }

    /**
     * Atomically replaces all USDA foods in SQLite after a GitHub OTA sync.
     */

    /**
     * Ranks offline catalog foods by nutrient richness per realistic serving (or protein per 100 kcal
     * for "prot_density"), using fast regex extraction on values_json without full JSON parsing.
     */
    fun searchTopByNutrient(
        nutrientCode: String,
        query: String,
        sourceFilter: String,
        dietFilter: String,
        limit: Int = 45
    ): List<FoodItem> {
        val dbSource = when (sourceFilter) {
            "offline" -> "ifct"
            "recipes" -> "indb"
            "usda" -> "usda"
            else -> null
        }
        val isProtDensity = nutrientCode == "prot_density"
        val targetKey = if (isProtDensity) "protcnt" else nutrientCode
        val valRegex = Regex("\"$targetKey\"\\s*:\\s*([0-9.eE+-]+)")
        val kcalRegex = if (isProtDensity) Regex("\"enerc\"\\s*:\\s*([0-9.eE+-]+)") else null
        val qTokens = query.trim().lowercase(Locale.US).split(Regex("\\s+")).filter { it.length >= 2 }
        val allowOilsAndSpices = nutrientCode == "vite" || nutrientCode == "facn3"
        val excludedGroups = setOf("spices", "condiments", "herbs", "fats and oils", "oils", "sugars", "beverages")

        data class ScoredRow(val code: String, val score: Double)
        val scored = ArrayList<ScoredRow>(256)

        synchronized(lock) {
            val db = ensureOpen()
            val sql = if (dbSource != null) {
                "SELECT code, name, local_names, group_name, tags, default_grams, values_json FROM foods WHERE source = ? AND values_json LIKE ?"
            } else {
                "SELECT code, name, local_names, group_name, tags, default_grams, values_json FROM foods WHERE values_json LIKE ?"
            }
            val likePat = "%\"$targetKey\":%"
            val args = if (dbSource != null) arrayOf(dbSource, likePat) else arrayOf(likePat)

            db.rawQuery(sql, args).use { c ->
                while (c.moveToNext()) {
                    val tags = c.getString(4)
                    if (!IfctMath.matchesDietFilter(tags, dietFilter)) continue

                    val name = c.getString(1)
                    val localNames = c.getString(2)
                    val groupName = c.getString(3)
                    if (qTokens.isNotEmpty()) {
                        val hay = "$name $localNames $groupName".lowercase(Locale.US)
                        if (!qTokens.all { it in hay }) continue
                    }
                    if (!allowOilsAndSpices) {
                        val gLow = groupName.lowercase(Locale.US)
                        if (excludedGroups.any { it in gLow }) continue
                    }

                    val rawJson = c.getString(6)
                    val m = valRegex.find(rawJson) ?: continue
                    val per100 = m.groupValues[1].toDoubleOrNull() ?: continue
                    if (!per100.isFinite() || per100 <= 0.0) continue

                    val code = c.getString(0)
                    val defG = if (c.isNull(5)) null else c.getInt(5)
                    val score = if (isProtDensity) {
                        if (per100 < 6.0) continue
                        val km = kcalRegex!!.find(rawJson) ?: continue
                        val kj = km.groupValues[1].toDoubleOrNull() ?: continue
                        val kcal = kj / 4.184
                        if (!kcal.isFinite() || kcal < 25.0) continue
                        (per100 / kcal) * 100.0
                    } else {
                        val servG = defG ?: IfctMath.realisticServingGrams(
                            FoodItem(code, name, "", localNames, groupName, 0, tags, emptyMap(), emptyMap(), defG)
                        )
                        if (servG < 15 && !allowOilsAndSpices) continue
                        per100 * (servG.coerceAtMost(200) / 100.0)
                    }
                    if (score.isFinite() && score > 0.0) {
                        scored.add(ScoredRow(code, score))
                    }
                }
            }
        }

        if (scored.isEmpty()) return emptyList()
        scored.sortByDescending { it.score }
        val topCodes = scored.take(limit).map { it.code }
        val hydrated = getFoodsByCodes(topCodes)
        return topCodes.mapNotNull { hydrated[it] }
    }

    fun replaceUsdaFoods(newVersion: String, foods: List<FoodItem>) {
        synchronized(lock) {
            val db = ensureOpen()
            db.beginTransaction()
            var foodStmt: android.database.sqlite.SQLiteStatement? = null
            var ftsStmt: android.database.sqlite.SQLiteStatement? = null
            try {
                db.delete("foods", "source = ?", arrayOf("usda"))
                db.delete("foods_fts", "source = ?", arrayOf("usda"))

                foodStmt = db.compileStatement(
                    "INSERT OR REPLACE INTO foods (code, source, name, scientific_name, local_names, group_name, regions, tags, default_grams, values_json, errors_json) VALUES (?,?,?,?,?,?,?,?,?,?,?)"
                )
                ftsStmt = db.compileStatement(
                    "INSERT INTO foods_fts (code, source, name, local_names, scientific_name, group_name) VALUES (?,?,?,?,?,?)"
                )
                for (f in foods) {
                    val vObj = JSONObject()
                    f.values.forEach { (k, v) -> vObj.put(k, v) }
                    foodStmt.clearBindings()
                    foodStmt.bindString(1, f.code)
                    foodStmt.bindString(2, "usda")
                    foodStmt.bindString(3, f.name)
                    foodStmt.bindString(4, f.scientificName)
                    foodStmt.bindString(5, f.localNames)
                    foodStmt.bindString(6, f.groupName)
                    foodStmt.bindLong(7, f.regions.toLong())
                    foodStmt.bindString(8, f.tags)
                    if (f.defaultGrams != null) foodStmt.bindLong(9, f.defaultGrams.toLong()) else foodStmt.bindNull(9)
                    foodStmt.bindString(10, vObj.toString())
                    foodStmt.bindString(11, "{}")
                    foodStmt.executeInsert()

                    ftsStmt.clearBindings()
                    ftsStmt.bindString(1, f.code)
                    ftsStmt.bindString(2, "usda")
                    ftsStmt.bindString(3, f.name)
                    ftsStmt.bindString(4, f.localNames)
                    ftsStmt.bindString(5, f.scientificName)
                    ftsStmt.bindString(6, f.groupName)
                    ftsStmt.executeInsert()
                }

                val cvVer = ContentValues().apply { put("key", "usda_version"); put("value", newVersion) }
                db.insertWithOnConflict("meta", null, cvVer, SQLiteDatabase.CONFLICT_REPLACE)
                val cvCnt = ContentValues().apply { put("key", "usda_count"); put("value", foods.size.toString()) }
                db.insertWithOnConflict("meta", null, cvCnt, SQLiteDatabase.CONFLICT_REPLACE)

                db.setTransactionSuccessful()
            } finally {
                runCatching { foodStmt?.close() }
                runCatching { ftsStmt?.close() }
                db.endTransaction()
            }
        }
    }

    private fun cursorToFood(c: Cursor): FoodItem {
        val code = c.getString(0)
        val defaultGrams = if (c.isNull(7)) null else c.getInt(7)
        val vJson = c.getString(8)
        val eJson = c.getString(9)
        val values = parseDoubleMap(vJson)
        // IFCT 2017 stores raw unconverted carotenoids in `vita` (retol + cartb + carta + crpxb)
        // instead of µg RAE (Retinol Activity Equivalents). Convert IFCT foods to standard
        // NIH/USDA/Cronometer/FAO-WHO µg RAE: Retinol + (Beta-Carotene / 12) + ((Alpha-Carotene + Beta-Cryptoxanthin) / 24).
        val isIfct = !code.startsWith("USDA_") && !code.startsWith("INDB_") &&
            !code.startsWith("REC_") && !code.startsWith("CUST_") &&
            !code.startsWith("OFF_") && !code.startsWith("DSLD_")
        if (isIfct && values is HashMap<String, Double>) {
            val cartb = values["cartb"] ?: 0.0
            val carta = values["carta"] ?: 0.0
            val crpxb = values["crpxb"] ?: 0.0
            val cartbeq = values["cartbeq"] ?: 0.0
            if (cartb > 0.0 || carta > 0.0 || crpxb > 0.0 || cartbeq > 0.0) {
                val retol = values["retol"] ?: 0.0
                val rae = if (cartb > 0.0 || carta > 0.0 || crpxb > 0.0) {
                    retol + (cartb / 12.0) + ((carta + crpxb) / 24.0)
                } else {
                    retol + (cartbeq / 12.0)
                }
                if (rae > 0.0) values["vita"] = rae
            }
        }
        // Derive total fat (fatce) for USDA Foundation oils/dressings that report fatty acid totals without nutrient 204
        if (values is HashMap<String, Double> && (values["fatce"] ?: 0.0) <= 0.0) {
            val faSum = (values["fasat"] ?: 0.0) + (values["fams"] ?: 0.0) + (values["fapu"] ?: 0.0)
            if (faSum > 0.5) {
                values["fatce"] = (faSum / 0.956).coerceAtMost(100.0)
            }
        }
        return FoodItem(
            code = code,
            name = c.getString(1),
            scientificName = c.getString(2),
            localNames = c.getString(3),
            groupName = c.getString(4),
            regions = c.getInt(5),
            tags = c.getString(6),
            values = values,
            errors = if (eJson.length <= 2) emptyMap() else parseDoubleMap(eJson),
            defaultGrams = defaultGrams
        )
    }

    private fun parseDoubleMap(raw: String): Map<String, Double> {
        if (raw.length <= 2) return emptyMap()
        val obj = JSONObject(raw)
        val out = HashMap<String, Double>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optDouble(k, Double.NaN)
            if (!v.isNaN()) out[k] = v
        }
        return out
    }

    companion object {
        private const val DB_NAME = "niva_catalog.db"
        private const val ASSET_NAME = "niva_catalog.db"
        private const val KEY_ASSET_VER = "catalog_asset_ver"
        private const val ASSET_SCHEMA_VERSION = 1
    }
}
