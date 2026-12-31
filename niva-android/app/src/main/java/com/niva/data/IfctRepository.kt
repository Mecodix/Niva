package com.niva.data

import android.content.Context
import com.niva.model.FoodGroup
import com.niva.model.FoodItem
import com.niva.model.IfctConstants
import com.niva.model.IfctDatabase
import com.niva.model.NutrientMeta
import com.niva.model.NutritionRules
import com.niva.model.UserBodyProfile
import com.niva.model.ThaliEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

class IfctRepository(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences("niva_prefs", Context.MODE_PRIVATE)
    }

    private val catalogDb by lazy { NivaCatalogDb(context) }
    private val userDb by lazy { NivaUserDb(context) }

    suspend fun loadDatabase(): IfctDatabase = withContext(Dispatchers.IO) {
        catalogDb.loadIfctDatabase()
    }

    suspend fun loadCatalogStats(): CatalogStats = withContext(Dispatchers.IO) {
        catalogDb.loadStats()
    }

    suspend fun getCatalogFoodsByCodes(codes: Collection<String>): Map<String, FoodItem> = withContext(Dispatchers.IO) {
        catalogDb.getFoodsByCodes(codes)
    }

    fun getCatalogFoodsByCodesSync(codes: Collection<String>): Map<String, FoodItem> =
        catalogDb.getFoodsByCodes(codes)

    suspend fun searchCatalog(
        query: String,
        sourceFilter: String,
        dietFilter: String,
        limit: Int = 180
    ): List<FoodItem> = withContext(Dispatchers.IO) {
        catalogDb.searchFoods(query, sourceFilter, dietFilter, limit)
    }

    private val validRepoSlugRegex = Regex("""^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$""")

    /** Checks GitHub raw assets for a newer USDA release and updates SQLite catalog atomically if newer. */
    suspend fun syncUsdaFromGitHub(repoSlug: String, currentVersion: String): Pair<String, Int>? = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim().trim('/')
        if (!validRepoSlugRegex.matches(cleanSlug)) return@withContext null

        val base = "https://raw.githubusercontent.com/$cleanSlug/main/niva-android/data"
        val verText = httpGetText("$base/usda_version.json") ?: return@withContext null
        val remoteVer = try {
            JSONObject(verText).optString("version", "").trim()
        } catch (_: Exception) {
            return@withContext null
        }
        if (remoteVer.isEmpty() || IfctConstants.compareVersions(remoteVer, currentVersion) <= 0) {
            return@withContext null
        }

        val gzBytes = httpGetBytes("$base/usda_foods.json") ?: return@withContext null
        if (gzBytes.size < 50_000 || gzBytes.size > 25_000_000) return@withContext null

        val out = try {
            val rawJson = if (gzBytes.size >= 2 && gzBytes[0] == 0x1f.toByte() && gzBytes[1] == 0x8b.toByte()) {
                GZIPInputStream(gzBytes.inputStream()).bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                gzBytes.toString(Charsets.UTF_8)
            }
            val arr = JSONArray(rawJson)
            val list = ArrayList<FoodItem>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val code = o.optString("c", "").trim()
                val name = o.optString("n", "").trim()
                if (!code.startsWith("USDA_") || name.isEmpty()) continue
                val cleanVals = jsonObjectToDoubleMap(o.optJSONObject("v")).filterValues { it.isFinite() && it >= 0.0 }
                list.add(
                    FoodItem(
                        code = code,
                        name = name,
                        scientificName = "USDA FoodData Central",
                        localNames = "",
                        groupName = o.optString("g", "USDA"),
                        regions = 0,
                        tags = o.optString("t", "vegetarian veg"),
                        values = cleanVals,
                        errors = emptyMap(),
                        defaultGrams = o.optInt("dg", 100)
                    )
                )
            }
            list
        } catch (_: Exception) {
            return@withContext null
        }
        if (out.isEmpty()) return@withContext null
        catalogDb.replaceUsdaFoods(remoteVer, out)
        prefs.edit().putLong("usda_last_check_ms", System.currentTimeMillis()).apply()
        remoteVer to out.size
    }

    fun shouldAutoCheckUsda(): Boolean {
        val last = prefs.getLong("usda_last_check_ms", 0L)
        return System.currentTimeMillis() - last > 7L * 24 * 60 * 60 * 1000
    }

    /** Loads offline/synced clinical nutrition rules (prefers newer OTA copy in filesDir over bundled asset). */
    suspend fun loadNutritionRules(): NutritionRules = withContext(Dispatchers.IO) {
        val bundledRaw = try {
            context.assets.open("nutrition_rules.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) { "" }
        val bundled = if (bundledRaw.isNotBlank()) NutritionRules.fromJson(bundledRaw) else NutritionRules()

        val localFile = File(context.filesDir, "nutrition_rules.json")
        if (localFile.exists() && localFile.length() > 50L) {
            val local = runCatching { NutritionRules.fromJsonOrNull(localFile.readText(Charsets.UTF_8)) }.getOrNull()
            if (local != null && IfctConstants.compareVersions(local.version, bundled.version) >= 0) {
                return@withContext local
            }
        }
        bundled
    }

    /** Over-the-air sync of nutrition_rules.json from GitHub without requiring an APK rebuild. */
    suspend fun syncNutritionRulesFromGitHub(repoSlug: String, currentVersion: String): NutritionRules? = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim().trim('/')
        if (!validRepoSlugRegex.matches(cleanSlug)) return@withContext null
        val url = "https://raw.githubusercontent.com/$cleanSlug/main/niva-android/app/src/main/assets/nutrition_rules.json"
        val text = httpGetText(url) ?: return@withContext null
        val parsed = NutritionRules.fromJsonOrNull(text) ?: return@withContext null
        if (IfctConstants.compareVersions(parsed.version, currentVersion) <= 0) return@withContext null
        val targetFile = File(context.filesDir, "nutrition_rules.json")
        val tmpFile = File(context.filesDir, "nutrition_rules.json.tmp")
        tmpFile.writeText(text, Charsets.UTF_8)
        if (!tmpFile.renameTo(targetFile)) {
            targetFile.writeText(text, Charsets.UTF_8)
            tmpFile.delete()
        }
        parsed
    }

    fun markUsdaCheckedNow() {
        prefs.edit().putLong("usda_last_check_ms", System.currentTimeMillis()).apply()
    }

    private fun httpGetText(urlStr: String): String? = httpGetBytes(urlStr)?.toString(Charsets.UTF_8)

    private fun httpGetBytes(urlStr: String): ByteArray? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 15000
            setRequestProperty("User-Agent", "NivaAndroid/1.0")
        }
        return try {
            if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else null
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun jsonObjectToDoubleMap(obj: JSONObject?): Map<String, Double> {
        if (obj == null) return emptyMap()
        val map = HashMap<String, Double>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = obj.optDouble(k, 0.0)
        }
        return map
    }

    private fun parseEntryArray(arr: JSONArray): List<ThaliEntry> {
        val out = ArrayList<ThaliEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val code = o.optString("code", "").trim()
            if (code.isEmpty()) continue
            out.add(
                ThaliEntry(
                    code = code,
                    grams = o.optInt("grams", 100).coerceIn(1, 5000),
                    eaten = o.optBoolean("eaten", false),
                    meal = o.optString("meal", "lunch").ifBlank { "lunch" }
                )
            )
        }
        return out
    }

    fun loadThaliForDate(dateKey: String): List<ThaliEntry> =
        userDb.getEntriesForDate(dateKey)

    /** Loads saved daily logs for the last `days` calendar days ending on `endDate` (chronological order) in a single SQLite range scan. */
    fun loadHistoryRange(endDate: LocalDate, days: Int): List<Pair<LocalDate, List<ThaliEntry>>> {
        if (days <= 0) return emptyList()
        val startDate = endDate.minusDays((days - 1).toLong())
        val grouped = userDb.getEntriesInRange(startDate.toString(), endDate.toString())
        val out = ArrayList<Pair<LocalDate, List<ThaliEntry>>>(days)
        for (offset in (days - 1) downTo 0) {
            val d = endDate.minusDays(offset.toLong())
            out.add(d to (grouped[d.toString()] ?: emptyList()))
        }
        return out
    }

    /** Finds the most recent logged day within the past 7 days before `beforeDate` for 1-tap Copy Previous Day. */
    fun findMostRecentLoggedDay(beforeDate: LocalDate): Pair<LocalDate, List<ThaliEntry>>? {
        val minIso = beforeDate.minusDays(7L).toString()
        val found = userDb.findMostRecentLoggedDay(minIso, beforeDate.toString()) ?: return null
        val date = runCatching { LocalDate.parse(found.first) }.getOrNull() ?: return null
        return date to found.second
    }

    fun saveThaliForDate(dateKey: String, entries: List<ThaliEntry>) {
        userDb.replaceEntriesForDate(dateKey, entries)
    }

    fun loadCustomFoods(): List<FoodItem> {
        val raw = prefs.getString("custom_foods_v2", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                FoodItem(
                    code = o.getString("code"), name = o.getString("name"), scientificName = o.optString("scie", "Custom entry"),
                    localNames = o.optString("ln", ""), groupName = o.optString("grup", "My Custom Foods"), regions = 0, tags = o.optString("tags", "vegetarian veg"),
                    values = jsonObjectToDoubleMap(o.optJSONObject("v")), errors = emptyMap(), defaultGrams = o.optInt("dg", 100),
                    recipeMeta = o.optString("rm", "").ifBlank { null }
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveCustomFoods(foods: List<FoodItem>) {
        val arr = JSONArray()
        foods.forEach { f ->
            val vObj = JSONObject()
            f.values.forEach { (k, v) -> vObj.put(k, v) }
            val obj = JSONObject().put("code", f.code).put("name", f.name).put("scie", f.scientificName).put("grup", f.groupName).put("tags", f.tags).put("dg", f.defaultGrams ?: 100).put("v", vObj)
            if (f.localNames.isNotBlank()) obj.put("ln", f.localNames)
            if (!f.recipeMeta.isNullOrBlank()) obj.put("rm", f.recipeMeta)
            arr.put(obj)
        }
        prefs.edit().putString("custom_foods_v2", arr.toString()).apply()
    }

    fun loadNutrientOverrides(): Map<String, Map<String, Double>> {
        val raw = prefs.getString("nutrient_overrides_v1", null) ?: return emptyMap()
        return try {
            val root = JSONObject(raw)
            val out = LinkedHashMap<String, Map<String, Double>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val foodCode = keys.next()
                val inner = root.optJSONObject(foodCode) ?: continue
                val map = LinkedHashMap<String, Double>()
                val nKeys = inner.keys()
                while (nKeys.hasNext()) {
                    val nk = nKeys.next()
                    val v = inner.optDouble(nk, Double.NaN)
                    if (v.isFinite() && v >= 0.0) map[nk] = v
                }
                if (map.isNotEmpty()) out[foodCode] = map
            }
            out
        } catch (_: Exception) { emptyMap() }
    }

    fun saveNutrientOverrides(overrides: Map<String, Map<String, Double>>) {
        val root = JSONObject()
        overrides.forEach { (foodCode, map) ->
            if (map.isNotEmpty()) {
                val inner = JSONObject()
                map.forEach { (nk, v) -> if (v.isFinite() && v >= 0.0) inner.put(nk, v) }
                if (inner.length() > 0) root.put(foodCode, inner)
            }
        }
        prefs.edit().putString("nutrient_overrides_v1", root.toString()).apply()
    }

    fun loadBodyProfile(): UserBodyProfile {
        val raw = prefs.getString("body_profile_v4", null) ?: return UserBodyProfile()
        return try {
            val o = JSONObject(raw)
            UserBodyProfile(
                usePersonal = true,
                sex = o.optString("sex", "male"),
                age = o.optInt("age", 25).coerceIn(15, 90),
                heightCm = o.optInt("heightCm", 172).coerceIn(120, 230),
                weightKg = o.optDouble("weightKg", 68.0).coerceIn(30.0, 220.0),
                activity = o.optString("activity", "moderate"),
                goal = o.optString("goal", "maintain"),
                proteinTier = o.optString("proteinTier", "active"),
                paceKgPerWeek = o.optDouble("paceKgPerWeek", 0.25).coerceIn(0.15, 0.8),
                customKcal = if (o.has("customKcal") && !o.isNull("customKcal")) o.optInt("customKcal") else null,
                customProteinG = if (o.has("customProteinG") && !o.isNull("customProteinG")) o.optInt("customProteinG") else null,
                bodyFatPct = if (o.has("bodyFatPct") && !o.isNull("bodyFatPct")) o.optDouble("bodyFatPct").takeIf { it.isFinite() && it in 4.0..60.0 } else null,
                fatPct = o.optInt("fatPct", 25).coerceIn(18, 50)
            )
        } catch (_: Exception) {
            UserBodyProfile()
        }
    }

    fun saveBodyProfile(bp: UserBodyProfile) {
        val o = JSONObject()
            .put("usePersonal", bp.usePersonal)
            .put("sex", bp.sex)
            .put("age", bp.age)
            .put("heightCm", bp.heightCm)
            .put("weightKg", bp.weightKg)
            .put("activity", bp.activity)
            .put("goal", bp.goal)
            .put("proteinTier", bp.proteinTier)
            .put("paceKgPerWeek", bp.paceKgPerWeek)
        if (bp.customKcal != null) o.put("customKcal", bp.customKcal) else o.put("customKcal", JSONObject.NULL)
        if (bp.customProteinG != null) o.put("customProteinG", bp.customProteinG) else o.put("customProteinG", JSONObject.NULL)
        if (bp.bodyFatPct != null) o.put("bodyFatPct", bp.bodyFatPct) else o.put("bodyFatPct", JSONObject.NULL)
        o.put("fatPct", bp.fatPct.coerceIn(18, 50))
        prefs.edit().putString("body_profile_v4", o.toString()).apply()
    }

    fun loadProfileKey(): String = prefs.getString("profile_v2", "male_sed") ?: "male_sed"
    fun saveProfileKey(key: String) = prefs.edit().putString("profile_v2", key).apply()

    fun loadRdaStandard(): String = prefs.getString("rda_standard_v1", "icmr") ?: "icmr"
    fun saveRdaStandard(std: String) = prefs.edit().putString("rda_standard_v1", std).apply()

    fun loadThemeMode(): String = prefs.getString("theme_mode_v2", "dimmed") ?: "dimmed"
    fun saveThemeMode(mode: String) = prefs.edit().putString("theme_mode_v2", mode).apply()

    fun loadSpiceAccent(): String = prefs.getString("spice_accent_v2", "saffron") ?: "saffron"
    fun saveSpiceAccent(accent: String) = prefs.edit().putString("spice_accent_v2", accent).apply()

    fun loadRecentFoodCodes(): List<String> {
        val raw = prefs.getString("recent_food_codes_v1", null) ?: return emptyList()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(15)
    }

    fun saveRecentFoodCodes(codes: List<String>) {
        val cleaned = codes.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(15)
        prefs.edit().putString("recent_food_codes_v1", cleaned.joinToString(",")).apply()
    }

    fun loadCachedOnlineFoods(): List<FoodItem> = userDb.getAllOnlineFoods()

    fun saveCachedOnlineFood(food: FoodItem) = userDb.upsertOnlineFood(food)

    fun loadGithubRepo(): String = prefs.getString("github_repo_v3", "Mecodix/Niva") ?: "Mecodix/Niva"
    fun saveGithubRepo(repo: String) = prefs.edit().putString("github_repo_v3", repo.trim()).apply()

    fun loadDriveAutoBackupEnabled(): Boolean = prefs.getBoolean("drive_auto_backup_v1", false)
    fun saveDriveAutoBackupEnabled(enabled: Boolean) = prefs.edit().putBoolean("drive_auto_backup_v1", enabled).apply()
    fun loadDriveLastSynced(): String? = prefs.getString("drive_last_synced_v1", null)
    fun saveDriveLastSynced(label: String?) = prefs.edit().putString("drive_last_synced_v1", label).apply()

    fun loadLocalBackupFolderUri(): String? = prefs.getString("local_backup_uri_v1", null)
    fun saveLocalBackupFolderUri(uri: String?) = prefs.edit().putString("local_backup_uri_v1", uri).apply()
    fun loadLocalBackupFolderName(): String? = prefs.getString("local_backup_name_v1", null)
    fun saveLocalBackupFolderName(name: String?) = prefs.edit().putString("local_backup_name_v1", name).apply()
    fun loadLocalBackupLastSaved(): String? = prefs.getString("local_backup_saved_v1", null)
    fun saveLocalBackupLastSaved(label: String?) = prefs.edit().putString("local_backup_saved_v1", label).apply()

    fun countLoggedDays(): Int = userDb.countLoggedDays()

    /** Exports complete offline/cloud backup (schemaVersion = 1): all logged days, custom foods & recipes, templates, online cache, targets, and theme. */
    fun saveWeightLog(dateIso: String, weightKg: Double) = userDb.upsertWeight(dateIso, weightKg)
    fun deleteWeightLog(dateIso: String) = userDb.deleteWeight(dateIso)
    fun loadAllWeightLogs(): List<Pair<String, Double>> = userDb.getAllWeights()

    fun exportFullBackupJson(): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("format", "niva_backup_v1")
        root.put("exportedAt", System.currentTimeMillis())
        val dailyLogsObj = JSONObject()
        userDb.getAllLogs().forEach { (dateKey, entries) ->
            if (entries.isNotEmpty()) {
                val arr = JSONArray()
                entries.forEach {
                    arr.put(JSONObject().put("code", it.code).put("grams", it.grams).put("eaten", it.eaten).put("meal", it.meal))
                }
                dailyLogsObj.put(dateKey, arr)
            }
        }
        root.put("dailyLogs", dailyLogsObj)
        val weightLogsObj = JSONObject()
        userDb.getAllWeights().forEach { (dateKey, kg) ->
            weightLogsObj.put(dateKey, kg)
        }
        root.put("weightLogs", weightLogsObj)
        root.put("customFoods", try { JSONArray(prefs.getString("custom_foods_v2", "[]") ?: "[]") } catch (_: Exception) { JSONArray() })
        root.put("templates", try { JSONObject(prefs.getString("templates_v2", "{}") ?: "{}") } catch (_: Exception) { JSONObject() })
        root.put("nutrientOverrides", try { JSONObject(prefs.getString("nutrient_overrides_v1", "{}") ?: "{}") } catch (_: Exception) { JSONObject() })
        val onlineArr = JSONArray()
        userDb.getAllOnlineFoods().forEach { f ->
            val vObj = JSONObject()
            f.values.forEach { (k, v) -> if (v.isFinite() && v >= 0.0) vObj.put(k, v) }
            onlineArr.put(
                JSONObject()
                    .put("code", f.code)
                    .put("name", f.name)
                    .put("scie", f.scientificName)
                    .put("grup", f.groupName)
                    .put("tags", f.tags)
                    .put("dg", f.defaultGrams ?: 100)
                    .put("v", vObj)
            )
        }
        root.put("cachedOnlineFoods", onlineArr)
        prefs.getString("body_profile_v4", null)?.let {
            try { root.put("userProfile", JSONObject(it)) } catch (_: Exception) {}
        }
        root.put("profileKey", loadProfileKey())
        root.put("rdaStandard", loadRdaStandard())
        root.put("themeMode", loadThemeMode())
        root.put("spiceAccent", loadSpiceAccent())
        return root.toString(2)
    }

    private fun sanitizeThaliEntryArray(arr: JSONArray): JSONArray {
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val code = o.optString("code", "").trim()
            if (code.isEmpty()) continue
            val grams = o.optInt("grams", 100).coerceIn(1, 5000)
            val eaten = o.optBoolean("eaten", false)
            val meal = o.optString("meal", "lunch").ifBlank { "lunch" }
            out.put(JSONObject().put("code", code).put("grams", grams).put("eaten", eaten).put("meal", meal))
        }
        return out
    }

    private fun sanitizeFoodArray(arr: JSONArray): JSONArray {
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val code = o.optString("code", "").trim()
            val name = o.optString("name", "").trim()
            if (code.isEmpty() || name.isEmpty()) continue
            out.put(o)
        }
        return out
    }

    private fun parseOnlineFoodArray(arr: JSONArray): List<FoodItem> {
        val out = ArrayList<FoodItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val code = o.optString("code", "").trim()
            val name = o.optString("name", "").trim()
            if (code.isEmpty() || name.isEmpty()) continue
            val vObj = o.optJSONObject("v")
            val values = HashMap<String, Double>(vObj?.length() ?: 0)
            if (vObj != null) {
                val keys = vObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = vObj.optDouble(k, Double.NaN)
                    if (v.isFinite() && v > 0.0) values[k] = v
                }
            }
            out.add(
                FoodItem(
                    code = code,
                    name = name,
                    scientificName = o.optString("scie", ""),
                    localNames = "",
                    groupName = o.optString("grup", "Online"),
                    regions = 0,
                    tags = o.optString("tags", "vegetarian veg"),
                    values = values,
                    errors = emptyMap(),
                    defaultGrams = o.optInt("dg", 100).coerceIn(1, 2000)
                )
            )
        }
        return out
    }

    private fun sanitizeBodyProfileJson(o: JSONObject): JSONObject {
        val sex = o.optString("sex", "male").takeIf { it in setOf("male", "female") } ?: "male"
        val activity = o.optString("activity", "moderate")
            .takeIf { it in setOf("sedentary", "light", "moderate", "active", "very_active") } ?: "moderate"
        val goal = o.optString("goal", "maintain")
            .takeIf { it in setOf("lose", "maintain", "gain") } ?: "maintain"
        val proteinTier = o.optString("proteinTier", "active")
            .takeIf { it in setOf("baseline", "active", "muscle", "cut") } ?: "active"
        val out = JSONObject()
            .put("usePersonal", o.optBoolean("usePersonal", false))
            .put("sex", sex)
            .put("age", o.optInt("age", 25).coerceIn(15, 90))
            .put("heightCm", o.optInt("heightCm", 172).coerceIn(120, 230))
            .put("weightKg", o.optDouble("weightKg", 68.0).takeIf { it.isFinite() }?.coerceIn(30.0, 220.0) ?: 68.0)
            .put("activity", activity)
            .put("goal", goal)
            .put("proteinTier", proteinTier)
            .put("paceKgPerWeek", o.optDouble("paceKgPerWeek", 0.25).takeIf { it.isFinite() }?.coerceIn(0.15, 0.8) ?: 0.25)
        if (o.has("customKcal") && !o.isNull("customKcal")) {
            out.put("customKcal", o.optInt("customKcal").coerceIn(1000, 6000))
        } else {
            out.put("customKcal", JSONObject.NULL)
        }
        if (o.has("customProteinG") && !o.isNull("customProteinG")) {
            out.put("customProteinG", o.optInt("customProteinG").coerceIn(35, 300))
        } else {
            out.put("customProteinG", JSONObject.NULL)
        }
        if (o.has("bodyFatPct") && !o.isNull("bodyFatPct")) {
            val bf = o.optDouble("bodyFatPct")
            if (bf.isFinite() && bf in 4.0..60.0) out.put("bodyFatPct", bf) else out.put("bodyFatPct", JSONObject.NULL)
        } else {
            out.put("bodyFatPct", JSONObject.NULL)
        }
        out.put("fatPct", o.optInt("fatPct", 25).coerceIn(18, 50))
        return out
    }

    /** Restores a Niva backup (`format = "niva_backup_v1"`). */
    fun importFullBackupJson(raw: String): Triple<Int, Int, Boolean> {
        return try {
            val obj = JSONObject(raw.trim())
            if (obj.optString("format") != "niva_backup_v1") {
                return Triple(0, 0, false)
            }
            val editor = prefs.edit()
            var daysCount = 0
            var customCount = 0
            obj.optJSONObject("dailyLogs")?.let { daysObj ->
                val cleanLogs = LinkedHashMap<String, List<ThaliEntry>>()
                val keys = daysObj.keys()
                while (keys.hasNext()) {
                    val dateKey = keys.next()
                    val arr = daysObj.optJSONArray(dateKey) ?: continue
                    val parsed = parseEntryArray(arr)
                    if (parsed.isNotEmpty()) {
                        cleanLogs[dateKey] = parsed
                        daysCount++
                    }
                }
                userDb.replaceAllLogs(cleanLogs)
            }
            obj.optJSONObject("weightLogs")?.let { wObj ->
                val cleanWeights = LinkedHashMap<String, Double>()
                val wKeys = wObj.keys()
                while (wKeys.hasNext()) {
                    val dk = wKeys.next()
                    val kg = wObj.optDouble(dk, Double.NaN)
                    if (kg.isFinite() && kg in 25.0..250.0) {
                        cleanWeights[dk] = kg
                    }
                }
                userDb.replaceAllWeights(cleanWeights)
            }
            obj.optJSONArray("customFoods")?.let { cfArr ->
                val cleanCf = sanitizeFoodArray(cfArr)
                customCount = cleanCf.length()
                editor.putString("custom_foods_v2", cleanCf.toString())
            }
            obj.optJSONObject("templates")?.let { tplObj ->
                val cleanTpls = JSONObject()
                val keys = tplObj.keys()
                while (keys.hasNext()) {
                    val name = keys.next()
                    val arr = tplObj.optJSONArray(name) ?: continue
                    cleanTpls.put(name, sanitizeThaliEntryArray(arr))
                }
                editor.putString("templates_v2", cleanTpls.toString())
            }
            obj.optJSONArray("cachedOnlineFoods")?.let { onArr ->
                userDb.replaceAllOnlineFoods(parseOnlineFoodArray(onArr))
                editor.remove("online_cache_v3")
            }
            obj.optJSONObject("nutrientOverrides")?.let { ovObj ->
                val cleanOv = JSONObject()
                val fKeys = ovObj.keys()
                while (fKeys.hasNext()) {
                    val fc = fKeys.next()
                    val inner = ovObj.optJSONObject(fc) ?: continue
                    val cleanInner = JSONObject()
                    val nKeys = inner.keys()
                    while (nKeys.hasNext()) {
                        val nk = nKeys.next()
                        val v = inner.optDouble(nk, Double.NaN)
                        if (v.isFinite() && v >= 0.0) cleanInner.put(nk, v)
                    }
                    if (cleanInner.length() > 0) cleanOv.put(fc, cleanInner)
                }
                editor.putString("nutrient_overrides_v1", cleanOv.toString())
            }
            obj.optJSONObject("userProfile")?.let { bpObj ->
                editor.putString("body_profile_v4", sanitizeBodyProfileJson(bpObj).toString())
            }
            val pk = obj.optString("profileKey", "")
            if (pk.isNotEmpty() && IfctConstants.ICMR_BY_KEY.containsKey(pk)) {
                editor.putString("profile_v2", pk)
            }
            val rda = obj.optString("rdaStandard", "")
            if (rda in setOf("icmr", "nih", "efsa")) {
                editor.putString("rda_standard_v1", rda)
            }
            val tm = obj.optString("themeMode", "")
            if (tm in setOf("dimmed", "oled", "dusk", "light")) {
                editor.putString("theme_mode_v2", tm)
            }
            val sa = obj.optString("spiceAccent", "")
            if (sa in setOf("saffron", "cardamom", "terracotta", "jamun")) {
                editor.putString("spice_accent_v2", sa)
            }
            editor.apply()
            Triple(daysCount, customCount, true)
        } catch (_: Exception) {
            Triple(0, 0, false)
        }
    }
}
