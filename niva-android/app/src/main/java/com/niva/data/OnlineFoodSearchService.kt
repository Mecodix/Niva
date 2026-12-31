package com.niva.data

import android.util.LruCache
import com.niva.model.FoodItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import org.json.JSONObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.Response
import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.net.URLEncoder
import java.util.Locale

data class DsldHit(
    val id: String,
    val name: String,
    val brand: String,
    val form: String
)

/**
 * Zero-dependency live search client for:
 * 1. NIH Dietary Supplement Label Database (DSLD v9 — 200,000+ supplements, zero API key, exact tablet/capsule doses)
 * 2. Open Food Facts (fast search.openfoodfacts.org with in.openfoodfacts.org fallback)
 */
object OnlineFoodSearchService {

    private const val UA = "NivaAndroid/1.0 (Open-Source Nutrition Tracker; India)"

    private val offMemCache = LruCache<String, List<FoodItem>>(64)
    private val dsldSearchCache = LruCache<String, List<DsldHit>>(64)
    private val dsldLabelCache = LruCache<String, FoodItem>(128)

    private val EPA_WORD_RE = Regex("""\bepa\b""")
    private val DHA_WORD_RE = Regex("""\bdha\b""")

    /** Fast NIH DSLD search across 200,000+ supplement labels (zero API key!). */
    suspend fun searchNihDsld(query: String): List<DsldHit> = withContext(Dispatchers.IO) {
        val cleanQ = query.trim().lowercase(Locale.US)
        if (cleanQ.isNotEmpty()) {
            dsldSearchCache.get(cleanQ)?.let { return@withContext it }
        }

        val enc = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "https://api.ods.od.nih.gov/dsld/v9/search-filter?q=$enc&size=22"
        val (status, body) = httpGet(url)
        if (status !in 200..299) {
            throw RuntimeException("NIH Supplement server busy (HTTP $status). Tap Retry.")
        }
        val root = JSONObject(body)
        val hits = root.optJSONArray("hits") ?: return@withContext emptyList()
        val out = ArrayList<DsldHit>(hits.length())
        for (i in 0 until hits.length()) {
            val h = hits.optJSONObject(i) ?: continue
            val id = h.optString("_id", "").trim()
            val src = h.optJSONObject("_source") ?: continue
            val name = src.optString("fullName", "").trim()
            if (id.isEmpty() || name.isEmpty()) continue
            val brand = src.optString("brandName", "").trim()
            val form = src.optJSONObject("physicalState")?.optString("langualCodeDescription", "") ?: "Supplement"
            out.add(DsldHit(id = id, name = name, brand = brand, form = form))
        }
        if (cleanQ.isNotEmpty() && out.isNotEmpty()) dsldSearchCache.put(cleanQ, out)
        out
    }

    /** Fetches exact supplement label ingredients from NIH DSLD and maps to Niva IFCT nutrient codes. */
    suspend fun fetchNihDsldLabel(hit: DsldHit): FoodItem = withContext(Dispatchers.IO) {
        dsldLabelCache.get(hit.id)?.let { return@withContext it }

        val url = "https://api.ods.od.nih.gov/dsld/v9/label/${URLEncoder.encode(hit.id, "UTF-8")}"
        val (status, body) = httpGet(url)
        if (status !in 200..299) {
            throw RuntimeException("Couldn't load supplement label (HTTP $status).")
        }
        val root = JSONObject(body)
        val fullName = root.optString("fullName", hit.name).trim().ifEmpty { hit.name }
        val brand = root.optString("brandName", hit.brand).trim()
        val formDesc = root.optJSONObject("physicalState")?.optString("langualCodeDescription", hit.form) ?: hit.form

        // Only divide by serving count for discrete pill/capsule/gummy units (never scoops, grams, or liquids)
        var servDivisor = 1.0
        val servArr = root.optJSONArray("servingSizes")
        if (servArr != null && servArr.length() > 0) {
            val s0 = servArr.optJSONObject(0)
            val minQ = s0?.optDouble("minQuantity", 1.0) ?: 1.0
            val servUnit = (s0?.optString("unit", "") ?: "").trim().lowercase(Locale.US)
            val isDiscreteUnit = listOf("tablet", "capsule", "caplet", "softgel", "gummy", "gummies", "lozenge", "chew", "pill", "wafer")
                .any { servUnit.contains(it) }
            if (isDiscreteUnit && minQ > 0.0 && minQ <= 10.0) servDivisor = minQ
        }

        val values = HashMap<String, Double>()
        val rows = root.optJSONArray("ingredientRows")
        if (rows != null) {
            for (i in 0 until rows.length()) {
                val r = rows.optJSONObject(i) ?: continue
                val ingName = r.optString("name", "").trim()
                val ifctCode = mapDsldIngredientToIfct(ingName) ?: continue
                val qtyArr = r.optJSONArray("quantity") ?: continue
                if (qtyArr.length() == 0) continue
                val qObj = qtyArr.optJSONObject(0) ?: continue
                val amt = qObj.optDouble("quantity", 0.0)
                if (amt <= 0.0 || !amt.isFinite()) continue
                val unit = qObj.optString("unit", "").trim().lowercase(Locale.US)
                val perOne = amt / servDivisor

                val converted = convertDsldAmount(ifctCode, perOne, unit) ?: continue
                if (converted > 0.0 && converted.isFinite()) {
                    // Use maxOf so nested DSLD parent+child rows (e.g. Vitamin D + Vitamin D3) never double-count
                    val prev = values[ifctCode] ?: 0.0
                    if (converted > prev) values[ifctCode] = converted
                }
            }
        }

        val item = FoodItem(
            code = "DSLD_${hit.id}",
            name = if (brand.isNotEmpty() && !fullName.contains(brand, ignoreCase = true)) "$brand $fullName" else fullName,
            scientificName = "NIH DSLD - $formDesc",
            localNames = "",
            groupName = if (brand.isNotEmpty()) "Supplements - $brand" else "Supplements",
            regions = 0,
            tags = "vegetarian veg",
            values = values,
            errors = emptyMap(),
            defaultGrams = 100
        )
        dsldLabelCache.put(hit.id, item)
        item
    }

    private fun mapDsldIngredientToIfct(rawName: String): String? {
        val n = rawName.lowercase(Locale.US)
        val hasEpa = n.contains("eicosapentaenoic") || EPA_WORD_RE.containsMatchIn(n)
        val hasDha = n.contains("docosahexaenoic") || DHA_WORD_RE.containsMatchIn(n)
        return when {
            n.contains("calories from fat") -> null
            n.contains("calories") || n == "energy" -> "enerc"
            n == "protein" -> "protcnt"
            n.contains("total carbohydrate") || n == "carbohydrate" -> "choavldf"
            n.contains("total fat") -> "fatce"
            n.contains("dietary fiber") -> "fibtg"
            n.contains("beta-carotene") || n.contains("beta carotene") -> "cartb"
            n.contains("vitamin a") -> "vita"
            n.contains("vitamin c") || n.contains("ascorbic") -> "vitc"
            n.contains("vitamin d") || n.contains("cholecalciferol") || n.contains("ergocalciferol") -> "vitd"
            n.contains("vitamin e") || n.contains("tocopherol") -> "vite"
            n.contains("vitamin k") || n.contains("phylloquinone") || n.contains("menaquinone") -> "vitk"
            // Check B12 before B1 so "vitamin b12" / "vitamin b-12" never matches "vitamin b1" / "vitamin b-1"
            n.contains("vitamin b12") || n.contains("vitamin b-12") || n.contains("cobalamin") -> "vitb12"
            n.contains("thiamin") || n.contains("vitamin b1") || n.contains("vitamin b-1") -> "thia"
            n.contains("riboflavin") || n.contains("vitamin b2") || n.contains("vitamin b-2") -> "ribf"
            n.contains("niacin") || n.contains("vitamin b3") || n.contains("vitamin b-3") -> "nia"
            n.contains("pantothenic") || n.contains("vitamin b5") || n.contains("vitamin b-5") -> "pantac"
            n.contains("vitamin b6") || n.contains("vitamin b-6") || n.contains("pyridoxine") -> "vitb6c"
            n.contains("biotin") || n.contains("vitamin b7") || n.contains("vitamin b-7") -> "biot"
            n.contains("folate") || n.contains("folic acid") || n.contains("vitamin b9") || n.contains("vitamin b-9") -> "folsum"
            n.contains("choline") -> "choln"
            n == "calcium" || n.startsWith("calcium ") -> "ca"
            n == "iron" || n.startsWith("iron ") -> "fe"
            n == "magnesium" || n.startsWith("magnesium ") -> "mg"
            n == "phosphorus" || n.startsWith("phosphorus ") -> "p"
            n == "potassium" || n.startsWith("potassium ") -> "k"
            n == "sodium" || n.startsWith("sodium ") -> "na"
            n == "zinc" || n.startsWith("zinc ") -> "zn"
            n == "copper" || n.startsWith("copper ") -> "cu"
            n == "manganese" || n.startsWith("manganese ") -> "mn"
            n == "selenium" || n.startsWith("selenium ") -> "se"
            n == "chromium" || n.startsWith("chromium ") -> "cr"
            n == "molybdenum" || n.startsWith("molybdenum ") -> "mo"
            hasEpa && !hasDha && !n.contains("omega-3") -> "f20d5n3"
            hasDha && !hasEpa && !n.contains("omega-3") -> "f22d6n3"
            n.contains("omega-3") || hasEpa || hasDha -> "facn3"
            else -> null
        }
    }

    private fun convertDsldAmount(ifctCode: String, amount: Double, unit: String): Double? {
        val cleanUnit = unit.trim().lowercase(Locale.US).replace(".", "")
        if (ifctCode == "enerc") {
            return if (cleanUnit.contains("kj")) amount else amount * 4.184
        }
        if (cleanUnit == "iu") {
            return when (ifctCode) {
                "vita" -> amount * 0.3e-6 // 1 IU = 0.3 µg RAE
                "cartb" -> amount * 0.6e-6 // 1 IU supplemental beta-carotene = 0.6 µg
                "vitd" -> amount * 0.025e-6 // 1 IU = 0.025 µg
                "vite" -> amount * 0.67e-3 // 1 IU = 0.67 mg α-tocopherol
                else -> null
            }
        }
        return when {
            cleanUnit == "g" || cleanUnit == "gram" || cleanUnit == "grams" -> amount
            cleanUnit == "mg" -> amount / 1000.0
            cleanUnit == "mcg" || cleanUnit == "ug" || cleanUnit == "\u00b5g" || cleanUnit == "\u03bcg" ||
                cleanUnit.contains("mcg") || cleanUnit.contains("\u00b5g") || cleanUnit.contains("\u03bcg") -> amount / 1_000_000.0
            else -> null
        }
    }

    suspend fun searchPackagedIndia(query: String): List<FoodItem> = withContext(Dispatchers.IO) {
        val cleanQ = query.trim().lowercase(Locale.US)
        if (cleanQ.isNotEmpty()) {
            offMemCache.get(cleanQ)?.let { return@withContext it }
        }

        val enc = URLEncoder.encode(query.trim(), "UTF-8")
        val fastUrl = "https://search.openfoodfacts.org/search?q=$enc&page_size=14&fields=code,product_name,brands,nutriments,serving_quantity"
        val res = runCatching { fetchOffList(fastUrl, arrayKey = "hits") }.getOrNull()
        val finalRes = if (!res.isNullOrEmpty()) {
            res
        } else {
            val fallbackUrl = "https://in.openfoodfacts.org/cgi/search.pl?search_terms=$enc&search_simple=1&action=process&json=1&page_size=20&fields=code,product_name,brands,nutriments,serving_quantity"
            fetchOffList(fallbackUrl, arrayKey = "products")
        }
        if (cleanQ.isNotEmpty() && finalRes.isNotEmpty()) offMemCache.put(cleanQ, finalRes)
        finalRes
    }

    suspend fun lookupBarcode(rawBarcode: String): FoodItem? = withContext(Dispatchers.IO) {
        val clean = rawBarcode.filter { it.isDigit() }
        if (clean.length < 6) return@withContext null
        val urls = listOf(
            "https://world.openfoodfacts.org/api/v2/product/$clean.json?fields=code,product_name,brands,nutriments,serving_quantity",
            "https://in.openfoodfacts.org/api/v2/product/$clean.json?fields=code,product_name,brands,nutriments,serving_quantity"
        )
        var anyReachable = false
        var lastError: Exception? = null
        for (url in urls) {
            try {
                val (status, body) = httpGet(url)
                if (status in 200..299 || status == 404) {
                    anyReachable = true
                    if (status == 404) continue
                    val root = JSONObject(body)
                    if (root.optInt("status", 0) != 1) continue
                    val prod = root.optJSONObject("product") ?: continue
                    val parsed = parseOffProduct(prod, fallbackBarcode = clean)
                    if (parsed != null) return@withContext parsed
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        if (!anyReachable && lastError != null) {
            throw RuntimeException("No internet connection for barcode lookup.")
        }
        null
    }

    private fun parseOffProduct(o: JSONObject, fallbackBarcode: String = ""): FoodItem? {
        val barcode = o.optString("code", fallbackBarcode).trim().ifEmpty { fallbackBarcode }
        val rawName = o.optString("product_name", "").trim()
        if (barcode.isEmpty() || rawName.isEmpty()) return null
        val rawBrands = o.opt("brands")
        val brand = when (rawBrands) {
            is org.json.JSONArray -> (if (rawBrands.length() > 0) rawBrands.optString(0, "") else "")
            is String -> rawBrands.substringBefore(",")
            else -> ""
        }.substringAfter(":").trim().trim('[', ']', '"')
        val displayName = if (brand.isNotEmpty() && !rawName.contains(brand, ignoreCase = true)) {
            "$brand $rawName"
        } else rawName

        val nut = o.optJSONObject("nutriments") ?: return null
        val values = HashMap<String, Double>()

        val kcal = nut.optDouble("energy-kcal_100g", -1.0)
        val kj = nut.optDouble("energy-kj_100g", nut.optDouble("energy_100g", -1.0))
        if (kcal > 0) values["enerc"] = kcal * 4.184
        else if (kj > 0) values["enerc"] = kj

        fun putG(offKey: String, ifctKey: String) {
            if (!nut.has(offKey)) return
            val v = nut.optDouble(offKey, Double.NaN)
            if (v.isFinite() && v >= 0.0) values[ifctKey] = v
        }
        putG("proteins_100g", "protcnt")
        putG("carbohydrates_100g", "choavldf")
        putG("sugars_100g", "fsugar")
        putG("fat_100g", "fatce")
        putG("fiber_100g", "fibtg")
        putG("saturated-fat_100g", "fasat")
        putG("sodium_100g", "na")
        putG("calcium_100g", "ca")
        putG("iron_100g", "fe")
        putG("potassium_100g", "k")
        putG("magnesium_100g", "mg")
        putG("zinc_100g", "zn")
        putG("vitamin-c_100g", "vitc")
        putG("vitamin-a_100g", "vita")
        putG("vitamin-d_100g", "vitd")
        putG("vitamin-b12_100g", "vitb12")

        if (values.isEmpty()) return null
        val servG = o.optDouble("serving_quantity", 0.0).toInt().takeIf { it in 5..500 } ?: 100

        return FoodItem(
            code = "OFF_$barcode",
            name = displayName,
            scientificName = "Open Food Facts",
            localNames = "",
            groupName = if (brand.isNotEmpty()) brand else "Packaged",
            regions = 0,
            tags = inferDietTags(displayName, brand),
            values = values,
            errors = emptyMap(),
            defaultGrams = servG
        )
    }

    private suspend fun fetchOffList(url: String, arrayKey: String = "products"): List<FoodItem> {
        val (status, body) = httpGet(url)
        if (status !in 200..299) {
            throw RuntimeException("Packaged database busy (HTTP $status). Tap Retry.")
        }
        val root = JSONObject(body)
        val arr = root.optJSONArray(arrayKey) ?: root.optJSONArray("products") ?: return emptyList()
        val out = ArrayList<FoodItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            parseOffProduct(obj)?.let { out.add(it) }
        }
        return out
    }

    private val NONVEG_WORD_RE = Regex("\\b(?:chicken|mutton|beef|pork|meat|lamb|turkey|bacon|ham)\\b")
    private val FISH_WORD_RE = Regex("\\b(?:fish|salmon|tuna|shrimp|prawn|sardine|mackerel)\\b")
    private val EGG_WORD_RE = Regex("\\b(?:egg|eggs|omelet|omelette)\\b")

    private fun inferDietTags(name: String, cat: String): String {
        val s = "$name $cat".lowercase(Locale.US)
        return when {
            NONVEG_WORD_RE.containsMatchIn(s) -> "nonveg"
            FISH_WORD_RE.containsMatchIn(s) -> "fishetarian"
            EGG_WORD_RE.containsMatchIn(s) -> "eggetarian"
            else -> "vegetarian veg"
        }
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private suspend fun httpGet(urlStr: String): Pair<Int, String> = suspendCancellableCoroutine { cont ->
        val req = Request.Builder()
            .url(urlStr)
            .header("User-Agent", UA)
            .header("Accept", "application/json")
            .get()
            .build()
        val call = httpClient.newCall(req)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }
            override fun onResponse(call: Call, response: Response) {
                response.use { resp ->
                    try {
                        val body = resp.body?.string() ?: ""
                        if (cont.isActive) cont.resume(resp.code to body)
                    } catch (e: Exception) {
                        if (cont.isActive) cont.resumeWithException(e)
                    }
                }
            }
        })
    }
}
