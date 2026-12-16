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

    suspend fun loadDatabase(): IfctDatabase = withContext(Dispatchers.IO) {
        catalogDb.loadIfctDatabase()
    }

    suspend fun loadCatalogStats(): CatalogStats = withContext(Dispatchers.IO) {
        catalogDb.loadStats()
    }

    suspend fun getCatalogFoodByCode(code: String): FoodItem? = withContext(Dispatchers.IO) {
        catalogDb.getFoodByCode(code)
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

    suspend fun topUsdaFoodsForNutrient(
        nutrientCode: String,
        basis: String,
        dietFilter: String,
        limit: Int = 50
    ): List<Pair<FoodItem, Double>> = withContext(Dispatchers.IO) {
        catalogDb.topUsdaFoodsForNutrient(nutrientCode, basis, dietFilter, limit)
    }

    /** Checks GitHub raw assets for a newer USDA release and updates SQLite catalog atomically if newer. */
    suspend fun syncUsdaFromGitHub(repoSlug: String, currentVersion: String): Pair<String, Int>? = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim().trim('/')
        if (cleanSlug.isEmpty() || !cleanSlug.contains('/')) return@withContext null

        val base = "https://raw.githubusercontent.com/$cleanSlug/main/niva-android/data"
        val verText = httpGetText("$base/usda_version.json") ?: return@withContext null
        val remoteVer = JSONObject(verText).optString("version", "")
        if (remoteVer.isEmpty() || remoteVer <= currentVersion) return@withContext null

        val gzBytes = httpGetBytes("$base/usda_foods.json") ?: return@withContext null
        if (gzBytes.size < 50_000) return@withContext null

        val rawJson = if (gzBytes.size >= 2 && gzBytes[0] == 0x1f.toByte() && gzBytes[1] == 0x8b.toByte()) {
            GZIPInputStream(gzBytes.inputStream()).bufferedReader().use { it.readText() }
        } else {
            gzBytes.toString(Charsets.UTF_8)
        }
        val arr = JSONArray(rawJson)
        val out = ArrayList<FoodItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(
                FoodItem(
                    code = o.getString("c"),
                    name = o.getString("n"),
                    scientificName = "USDA FoodData Central",
                    localNames = "",
                    groupName = o.optString("g", "USDA"),
                    regions = 0,
                    tags = o.optString("t", "vegetarian veg"),
                    values = jsonObjectToDoubleMap(o.optJSONObject("v")),
                    errors = emptyMap(),
                    defaultGrams = o.optInt("dg", 100)
                )
            )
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
            context.assets.open("nutrition_rules.json").bufferedReader().use { it.readText() }
        } catch (_: Exception) { "" }
        val bundled = if (bundledRaw.isNotBlank()) NutritionRules.fromJson(bundledRaw) else NutritionRules()

        val localFile = File(context.filesDir, "nutrition_rules.json")
        if (localFile.exists() && localFile.length() > 50L) {
            val local = NutritionRules.fromJson(localFile.readText())
            if (local.version >= bundled.version) return@withContext local
        }
        bundled
    }

    /** Over-the-air sync of nutrition_rules.json from GitHub without requiring an APK rebuild. */
    suspend fun syncNutritionRulesFromGitHub(repoSlug: String, currentVersion: String): NutritionRules? = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim().trim('/')
        if (cleanSlug.isEmpty() || !cleanSlug.contains('/')) return@withContext null
        val url = "https://raw.githubusercontent.com/$cleanSlug/main/niva-android/app/src/main/assets/nutrition_rules.json"
        val text = httpGetText(url) ?: return@withContext null
        val parsed = NutritionRules.fromJson(text)
        if (parsed.version <= currentVersion) return@withContext null
        File(context.filesDir, "nutrition_rules.json").writeText(text)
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

    fun loadThaliForDate(dateKey: String, isToday: Boolean): List<ThaliEntry> {
        val byDateRaw = prefs.getString("thali_by_date_v4", null)
        if (byDateRaw != null) {
            try {
                val obj = JSONObject(byDateRaw)
                if (obj.has(dateKey)) {
                    val arr = obj.getJSONArray(dateKey)
                    return List(arr.length()) { i ->
                        val o = arr.getJSONObject(i)
                        ThaliEntry(o.getString("code"), o.optInt("grams", 100), o.optBoolean("eaten", false), o.optString("meal", "lunch"))
                    }
                }
                return emptyList()
            } catch (_: Exception) {}
        }
        // Seamless one-time migration of existing v2/v3 Thali onto Today
        if (!isToday) return emptyList()
        val legacyRaw = prefs.getString("thali_v2", null) ?: return emptyList()
        return try {
            val arr = JSONArray(legacyRaw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ThaliEntry(o.getString("code"), o.optInt("grams", 100), o.optBoolean("eaten", false), o.optString("meal", "lunch"))
            }
        } catch (_: Exception) { emptyList() }
    }

    
    /** Loads saved daily logs for the last `days` calendar days ending on `endDate` (chronological order). */
    fun loadHistoryRange(endDate: LocalDate, days: Int): List<Pair<LocalDate, List<ThaliEntry>>> {
        val out = ArrayList<Pair<LocalDate, List<ThaliEntry>>>(days)
        for (offset in (days - 1) downTo 0) {
            val d = endDate.minusDays(offset.toLong())
            val entries = loadThaliForDate(d.toString(), isToday = false)
            out.add(d to entries)
        }
        return out
    }

    /** Finds the most recent logged day within the past 7 days before `beforeDate` for 1-tap Copy Previous Day. */
    fun findMostRecentLoggedDay(beforeDate: LocalDate): Pair<LocalDate, List<ThaliEntry>>? {
        for (offset in 1L..7L) {
            val d = beforeDate.minusDays(offset)
            val entries = loadThaliForDate(d.toString(), isToday = false)
            if (entries.isNotEmpty()) return d to entries
        }
        return null
    }

    fun saveThaliForDate(dateKey: String, entries: List<ThaliEntry>) {
        val obj = try {
            JSONObject(prefs.getString("thali_by_date_v4", "{}") ?: "{}")
        } catch (_: Exception) { JSONObject() }
        val arr = JSONArray()
        entries.forEach {
            arr.put(JSONObject().put("code", it.code).put("grams", it.grams).put("eaten", it.eaten).put("meal", it.meal))
        }
        obj.put(dateKey, arr)
        prefs.edit().putString("thali_by_date_v4", obj.toString()).apply()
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

    fun loadTemplates(): Map<String, List<ThaliEntry>> {
        val out = LinkedHashMap<String, List<ThaliEntry>>()
        out.putAll(IfctConstants.DEFAULT_TEMPLATES)
        val raw = prefs.getString("templates_v2", null) ?: return out
        return try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val arr = obj.getJSONArray(k)
                out[k] = List(arr.length()) { i -> val o = arr.getJSONObject(i); ThaliEntry(o.getString("code"), o.optInt("grams", 100), o.optBoolean("eaten", false), o.optString("meal", "lunch")) }
            }
            out
        } catch (_: Exception) { out }
    }

    fun saveTemplates(templates: Map<String, List<ThaliEntry>>) {
        val obj = JSONObject()
        templates.forEach { (name, items) ->
            val arr = JSONArray()
            items.forEach { arr.put(JSONObject().put("code", it.code).put("grams", it.grams).put("eaten", it.eaten).put("meal", it.meal)) }
            obj.put(name, arr)
        }
        prefs.edit().putString("templates_v2", obj.toString()).apply()
    }

    
    fun loadBodyProfile(): UserBodyProfile {
        val raw = prefs.getString("body_profile_v4", null) ?: return UserBodyProfile()
        return try {
            val o = JSONObject(raw)
            UserBodyProfile(
                usePersonal = o.optBoolean("usePersonal", false),
                sex = o.optString("sex", "male"),
                age = o.optInt("age", 25).coerceIn(15, 90),
                heightCm = o.optInt("heightCm", 172).coerceIn(120, 230),
                weightKg = o.optDouble("weightKg", 68.0).coerceIn(30.0, 220.0),
                activity = o.optString("activity", "moderate"),
                goal = o.optString("goal", "maintain"),
                proteinTier = o.optString("proteinTier", "active"),
                paceKgPerWeek = o.optDouble("paceKgPerWeek", 0.25).coerceIn(0.15, 0.8),
                customKcal = if (o.has("customKcal") && !o.isNull("customKcal")) o.optInt("customKcal") else null,
                customProteinG = if (o.has("customProteinG") && !o.isNull("customProteinG")) o.optInt("customProteinG") else null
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

    fun loadCachedOnlineFoods(): List<FoodItem> {
        val raw = prefs.getString("online_cache_v3", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                FoodItem(
                    code = o.getString("code"),
                    name = o.getString("name"),
                    scientificName = o.optString("scie", ""),
                    localNames = "",
                    groupName = o.optString("grup", "Online"),
                    regions = 0,
                    tags = o.optString("tags", "vegetarian veg"),
                    values = jsonObjectToDoubleMap(o.optJSONObject("v")),
                    errors = emptyMap(),
                    defaultGrams = o.optInt("dg", 100)
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveCachedOnlineFoods(foods: List<FoodItem>) {
        val arr = JSONArray()
        foods.take(120).forEach { f ->
            val vObj = JSONObject()
            f.values.forEach { (k, v) -> vObj.put(k, v) }
            arr.put(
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
        prefs.edit().putString("online_cache_v3", arr.toString()).apply()
    }

    fun loadGithubRepo(): String = prefs.getString("github_repo_v3", "Mecodix/Niva") ?: "Mecodix/Niva"
    fun saveGithubRepo(repo: String) = prefs.edit().putString("github_repo_v3", repo.trim()).apply()

    fun loadDriveAutoBackupEnabled(): Boolean = prefs.getBoolean("drive_auto_backup_v1", false)
    fun saveDriveAutoBackupEnabled(enabled: Boolean) = prefs.edit().putBoolean("drive_auto_backup_v1", enabled).apply()
    fun loadDriveLastSynced(): String? = prefs.getString("drive_last_synced_v1", null)
    fun saveDriveLastSynced(label: String) = prefs.edit().putString("drive_last_synced_v1", label).apply()

    fun loadLocalBackupFolderUri(): String? = prefs.getString("local_backup_uri_v1", null)
    fun saveLocalBackupFolderUri(uri: String?) = prefs.edit().putString("local_backup_uri_v1", uri).apply()
    fun loadLocalBackupFolderName(): String? = prefs.getString("local_backup_name_v1", null)
    fun saveLocalBackupFolderName(name: String?) = prefs.edit().putString("local_backup_name_v1", name).apply()
    fun loadLocalBackupLastSaved(): String? = prefs.getString("local_backup_saved_v1", null)
    fun saveLocalBackupLastSaved(label: String?) = prefs.edit().putString("local_backup_saved_v1", label).apply()

    fun countLoggedDays(): Int = try {
        val obj = JSONObject(prefs.getString("thali_by_date_v4", "{}") ?: "{}")
        var count = 0
        val keys = obj.keys()
        while (keys.hasNext()) {
            val arr = obj.optJSONArray(keys.next())
            if (arr != null && arr.length() > 0) count++
        }
        count
    } catch (_: Exception) { 0 }

    /** Exports complete offline/cloud backup (schemaVersion = 1): all logged days, custom foods & recipes, online cache, targets, and theme. */
    fun exportFullBackupJson(): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("format", "niva_backup_v1")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("dailyLogs", try { JSONObject(prefs.getString("thali_by_date_v4", "{}") ?: "{}") } catch (_: Exception) { JSONObject() })
        root.put("customFoods", try { JSONArray(prefs.getString("custom_foods_v2", "[]") ?: "[]") } catch (_: Exception) { JSONArray() })
        root.put("cachedOnlineFoods", try { JSONArray(prefs.getString("online_cache_v3", "[]") ?: "[]") } catch (_: Exception) { JSONArray() })
        prefs.getString("body_profile_v4", null)?.let {
            try { root.put("userProfile", JSONObject(it)) } catch (_: Exception) {}
        }
        root.put("profileKey", loadProfileKey())
        root.put("rdaStandard", loadRdaStandard())
        root.put("themeMode", loadThemeMode())
        root.put("spiceAccent", loadSpiceAccent())
        return root.toString(2)
    }

    /** Restores a full Niva backup (supports both schemaVersion=1 dailyLogs/userProfile & legacy thaliByDate/bodyProfile). */
    fun importFullBackupJson(raw: String): Triple<Int, Int, Boolean> {
        return try {
            val obj = JSONObject(raw.trim())
            if (obj.optString("format") != "niva_backup_v1" && !obj.has("dailyLogs")) {
                return Triple(0, 0, false)
            }
            val editor = prefs.edit()
            var daysCount = 0
            var customCount = 0
            obj.optJSONObject("dailyLogs")?.let { daysObj ->
                daysCount = daysObj.length()
                editor.putString("thali_by_date_v4", daysObj.toString())
            }
            obj.optJSONArray("customFoods")?.let { cfArr ->
                customCount = cfArr.length()
                editor.putString("custom_foods_v2", cfArr.toString())
            }
            obj.optJSONArray("cachedOnlineFoods")?.let { onArr ->
                editor.putString("online_cache_v3", onArr.toString())
            }
            obj.optJSONObject("userProfile")?.let { bpObj ->
                editor.putString("body_profile_v4", bpObj.toString())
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
            if (tm in setOf("dimmed", "oled", "dusk", "espresso", "light")) {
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
