package com.niva.model

import androidx.compose.runtime.Immutable
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Immutable
data class NutrientMeta(
    val code: String,
    val name: String,
    val tags: String,
    val factor: Double,
    val unit: String,
    val chapter: String,
    val depth: Int,
    val isAggregate: Boolean,
    val rdaMale: Double?,
    val rdaFemale: Double?,
    val upperLimit: Double?
)

@Immutable
data class FoodGroup(
    val code: String,
    val name: String,
    val entries: Int,
    val tags: String
)

@Immutable
data class FoodItem(
    val code: String,
    val name: String,
    val scientificName: String,
    val localNames: String,
    val groupName: String,
    val regions: Int,
    val tags: String,
    val values: Map<String, Double>,
    val errors: Map<String, Double>,
    val defaultGrams: Int? = null,
    val recipeMeta: String? = null
)

@Immutable
data class IfctDatabase(
    val nutrients: List<NutrientMeta>,
    val nutrientsByCode: Map<String, NutrientMeta>,
    val groups: List<FoodGroup>,
    val foods: List<FoodItem>,
    val foodsByCode: Map<String, FoodItem>,
    val nutrientsByChapter: Map<String, List<NutrientMeta>> = emptyMap()
)

@Immutable
data class FormattedValue(val value: String, val unit: String)

@Immutable
data class RdaInfo(
    val pct: Double?,
    val pctStr: String,
    val targetStr: String,
    val ulStr: String?,
    val overUl: Boolean,
    val nearUl: Boolean,
    val rawTarget: Double?
)

@Immutable
enum class RatioTone { GOOD, WARN, NEUTRAL }

@Immutable
data class RatioScale(
    val markerFraction: Float,
    val segments: List<Pair<Float, RatioTone>>,
    val ticks: List<String>
)

@Immutable
data class InsightBarItem(
    val label: String,
    val valueText: String,
    val pct: Int,
    val isLimiting: Boolean = false
)

@Immutable
data class RatioCardData(
    val label: String,
    val value: String,
    val subtitle: String,
    val tone: RatioTone = RatioTone.NEUTRAL,
    val detail: String = "",
    val benchmark: String = "",
    val guidance: String = "",
    val source: String = "",
    val scale: RatioScale? = null,
    val breakdownTitle: String = "",
    val breakdownBars: List<InsightBarItem> = emptyList(),
    val breakdownNote: String = ""
)

@Immutable
data class RegionalName(val language: String, val name: String)

@Immutable
enum class MealSlot(val id: String, val label: String) {
    BREAKFAST("breakfast", "Breakfast"),
    LUNCH("lunch", "Lunch"),
    DINNER("dinner", "Dinner"),
    SNACKS("snacks", "Snacks");

    companion object {
        fun fromId(id: String?): MealSlot =
            values().firstOrNull { it.id.equals(id, ignoreCase = true) } ?: LUNCH

        fun defaultForCurrentHour(): MealSlot {
            val h = try { java.time.LocalTime.now().hour } catch (_: Exception) { 13 }
            return when (h) {
                in 4..10 -> BREAKFAST
                in 11..15 -> LUNCH
                in 16..18 -> SNACKS
                else -> DINNER
            }
        }
    }
}

@Immutable
data class ThaliEntry(val code: String, val grams: Int, val eaten: Boolean = false, val meal: String = "lunch")

@Immutable
data class ChapterSpec(val id: String, val label: String)

@Immutable
data class RdaStandardMeta(
    val key: String,
    val label: String,
    val shortLabel: String,
    val desc: String
)

data class IcmrProfile(
    val key: String,
    val shortLabel: String,
    val title: String,
    val subtitle: String,
    val weightKg: Double,
    val kcalTarget: Int = 2110,
    val rda: Map<String, Double>
)

@Immutable
data class GapFillItem(val code: String, val name: String, val closedPct: Int)

@Immutable
data class GapSuggestion(
    val food: FoodItem,
    val servingGrams: Int,
    val kcal: Int,
    val score: Double,
    val fills: List<GapFillItem>
)

@Immutable
data class BioNudge(val title: String, val body: String, val isWarning: Boolean = false)

@Immutable
data class PortionPreset(val grams: Int, val label: String)

enum class DietCategory { VEG, EGG, FISH, NONVEG }

@Immutable
data class UserBodyProfile(
    val usePersonal: Boolean = true,
    val sex: String = "male",          // "male" | "female"
    val age: Int = 25,
    val heightCm: Int = 172,
    val weightKg: Double = 68.0,
    val activity: String = "moderate", // "sedentary" | "light" | "moderate" | "active" | "very_active"
    val goal: String = "maintain",     // "lose" | "maintain" | "gain"
    val proteinTier: String = "active",
    val paceKgPerWeek: Double = 0.25,// "baseline" | "active" | "muscle" | "cut"
    val customKcal: Int? = null,
    val customProteinG: Int? = null,
    val bodyFatPct: Double? = null,
    val fatPct: Int = 25               // 18..50% of daily kcal from dietary fat; carbs take remainder
)

@Immutable
data class ResolvedTargets(
    val kcalTarget: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val weightKg: Double,
    val bmr: Int,
    val tdee: Int,
    val bmi: Double,
    val proteinPerKgUsed: Double,
    val usedAdjustedWeight: Boolean,
    val usedKatchMcArdle: Boolean = false,
    val deficitProteinBoostApplied: Boolean = false,
    val baseProfileKey: String,
    val summaryLabel: String
)

@Immutable
data class NutritionRules(
    val version: String = "2025.1",
    val source: String = "ICMR-NIN 2024, FAO 2013, EFSA 2025",
    val proteinPerKg: Double = 0.83,
    val carbsG: Double = 130.0,
    val fatEnergyPct: Double = 25.0,
    val faoHis: Double = 15.0,
    val faoIle: Double = 30.0,
    val faoLeu: Double = 59.0,
    val faoLys: Double = 45.0,
    val faoSaa: Double = 22.0,
    val faoAaa: Double = 38.0,
    val faoThr: Double = 23.0,
    val faoTrp: Double = 6.0,
    val faoVal: Double = 39.0,
    val retinolUlUg: Double = 3000.0,
    val satFatTargetPct: Double = 7.0,
    val satFatAlertPct: Double = 7.5,
    val phyFeAlert: Double = 1.0,
    val phyFeHigh: Double = 6.0,
    val vitcFeTarget: Double = 2.0,
    val vitcFeHighTarget: Double = 4.0,
    val phyZnModerate: Double = 5.0,
    val phyZnLow: Double = 15.0,
    val oxalateHighMg: Double = 150.0,
    val lowFatAlertG: Double = 10.0,
    val upperLimitsGrams: Map<String, Double> = DEFAULT_EFSA_ULS
) {
    companion object {
        // EFSA 2023-2025 adult Tolerable Upper Intake Levels / Safe Levels (in grams)
        val DEFAULT_EFSA_ULS: Map<String, Double> = mapOf(
            "vitb6c" to 0.012,
            "se" to 0.000255,
            "fe" to 0.040,
            "mn" to 0.011,
            "vite" to 0.300,
            "vitd" to 0.0001,
            "ca" to 2.5,
            "zn" to 0.040
        )

        fun fromJsonOrNull(raw: String): NutritionRules? {
            return try {
                val root = JSONObject(raw)
                val version = root.optString("version", "").trim()
                if (version.isEmpty()) return null
                val mac = root.optJSONObject("macroDefaults")
                val fao = root.optJSONObject("faoAminoPattern")
                val thr = root.optJSONObject("thresholds")
                val ulObj = root.optJSONObject("upperLimitsGrams")
                if (mac == null && fao == null && thr == null && ulObj == null) return null
                val uls = HashMap(DEFAULT_EFSA_ULS)
                if (ulObj != null) {
                    val keys = ulObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = ulObj.optDouble(k, -1.0)
                        if (v > 0.0) uls[k] = v
                    }
                }
                NutritionRules(
                    version = version,
                    source = root.optString("source", "ICMR-NIN 2024, FAO 2013, EFSA/WHO"),
                    proteinPerKg = mac?.optDouble("proteinPerKg", 0.83)?.takeIf { it > 0.2 } ?: 0.83,
                    carbsG = mac?.optDouble("carbsG", 130.0)?.takeIf { it > 20.0 } ?: 130.0,
                    fatEnergyPct = mac?.optDouble("fatEnergyPct", 25.0)?.takeIf { it in 10.0..50.0 } ?: 25.0,
                    faoHis = fao?.optDouble("his", 15.0)?.takeIf { it > 0 } ?: 15.0,
                    faoIle = fao?.optDouble("ile", 30.0)?.takeIf { it > 0 } ?: 30.0,
                    faoLeu = fao?.optDouble("leu", 59.0)?.takeIf { it > 0 } ?: 59.0,
                    faoLys = fao?.optDouble("lys", 45.0)?.takeIf { it > 0 } ?: 45.0,
                    faoSaa = fao?.optDouble("saa", 22.0)?.takeIf { it > 0 } ?: 22.0,
                    faoAaa = fao?.optDouble("aaa", 38.0)?.takeIf { it > 0 } ?: 38.0,
                    faoThr = fao?.optDouble("thr", 23.0)?.takeIf { it > 0 } ?: 23.0,
                    faoTrp = fao?.optDouble("trp", 6.0)?.takeIf { it > 0 } ?: 6.0,
                    faoVal = fao?.optDouble("val", 39.0)?.takeIf { it > 0 } ?: 39.0,
                    retinolUlUg = thr?.optDouble("retinolUlUg", 3000.0)?.takeIf { it > 500 } ?: 3000.0,
                    satFatTargetPct = thr?.optDouble("satFatTargetPct", 7.0)?.takeIf { it > 0 } ?: 7.0,
                    satFatAlertPct = thr?.optDouble("satFatAlertPct", 7.5)?.takeIf { it > 0 } ?: 7.5,
                    phyFeAlert = thr?.optDouble("phyFeAlert", 1.0)?.takeIf { it > 0 } ?: 1.0,
                    phyFeHigh = thr?.optDouble("phyFeHigh", 6.0)?.takeIf { it > 0 } ?: 6.0,
                    vitcFeTarget = thr?.optDouble("vitcFeTarget", 2.0)?.takeIf { it > 0 } ?: 2.0,
                    vitcFeHighTarget = thr?.optDouble("vitcFeHighTarget", 4.0)?.takeIf { it > 0 } ?: 4.0,
                    phyZnModerate = thr?.optDouble("phyZnModerate", 5.0)?.takeIf { it > 0 } ?: 5.0,
                    phyZnLow = thr?.optDouble("phyZnLow", 15.0)?.takeIf { it > 0 } ?: 15.0,
                    oxalateHighMg = thr?.optDouble("oxalateHighMg", 150.0)?.takeIf { it > 0 } ?: 150.0,
                    lowFatAlertG = thr?.optDouble("lowFatAlertG", 10.0)?.takeIf { it > 0 } ?: 10.0,
                    upperLimitsGrams = uls
                )
            } catch (_: Exception) {
                null
            }
        }

        fun fromJson(raw: String): NutritionRules = fromJsonOrNull(raw) ?: NutritionRules()
    }
}

object IfctConstants {
    val WHOLE_FOOD_UL_EXEMPT = setOf("vita", "folsum", "nia")

    fun compareVersions(a: String, b: String): Int {
        val pa = Regex("\\d+").findAll(a).mapNotNull { it.value.toLongOrNull() }.toList()
        val pb = Regex("\\d+").findAll(b).mapNotNull { it.value.toLongOrNull() }.toList()
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val va = pa.getOrElse(i) { 0L }
            val vb = pb.getOrElse(i) { 0L }
            if (va != vb) return va.compareTo(vb)
        }
        return a.trim().removePrefix("v").removePrefix("V")
            .compareTo(b.trim().removePrefix("v").removePrefix("V"))
    }
    @Volatile
    var activeRules: NutritionRules = NutritionRules()
    @Volatile
    var activeBodyProfile: UserBodyProfile = UserBodyProfile()

    val CHAPTERS = listOf(
        ChapterSpec("proximates", "Macros & Proximates"),
        ChapterSpec("vitamins", "Vitamins"),
        ChapterSpec("minerals", "Minerals"),
        ChapterSpec("carbs", "Carbohydrates & Sugars"),
        ChapterSpec("fatty", "Fatty Acids & Lipids"),
        ChapterSpec("amino", "Amino Acids"),
        ChapterSpec("bioactives", "Bioactives & Organic Acids")
    )

    // Meaningless aggregate sums, lab residue (ash), cross-chapter duplicates (cho),
    // non-RDA heavy/trace metals, redundant Vitamin E chemistry sub-rows, and individual fatty acid carbon chains
    val HIDDEN_AGGREGATE_CODES = setOf(
        "vit", "min", "vitb", "ash", "cho",
        "mnrleq", "mnrlet", "mnrlpet", "mnrlnet", "mnrltx",
        // Non-RDA trace & heavy metals
        "co", "ni", "li", "al", "as", "cd", "pb", "hg",
        // Redundant Vitamin E vitamer breakdown (vite already tracks α-Tocopherol equivalents)
        "tocph", "tocpha", "tocphb", "tocphg", "tocphd",
        "toctr", "toctra", "toctrb", "toctrg", "toctrd",
        // Individual fatty acid carbon chains & redundant cis/essential/unsaturated aggregates
        "f4d0", "f6d0", "f8d0", "f10d0", "f11d0", "f12d0", "f14d0", "f15d0",
        "f16d0", "f18d0", "f20d0", "f22d0", "f24d0",
        "f14d1cn5", "f16d1cn7", "f18d1cn9", "f18d1tn9", "f20d1cn9", "f22d1cn9", "f24d1cn9",
        "f18d2cn6", "f20d2n6", "f22d2n6", "f20d3n6", "f20d4n6", "f22d5n3",
        "fauns", "faess", "facis", "facn9", "facn5", "facn7"
    )

    private val CHAPTER_NUTRIENT_ORDER: Map<String, Map<String, Int>> = mapOf(
        "proximates" to listOf(
            "enerc", "protcnt", "choavldf", "fibtg", "fibsol", "fibins", "fatce", "cholc", "water"
        ).withIndex().associate { it.value to it.index },
        "vitamins" to listOf(
            "vita", "retol", "cartbeq",
            "thia", "ribf", "nia", "pantac", "vitb6c", "biot", "folsum", "vitb12", "choln",
            "vitc",
            "vitd", "ergcal", "chocal", "doh25",
            "vite",
            "vitk", "vitk1", "vitk2"
        ).withIndex().associate { it.value to it.index },
        "minerals" to listOf(
            "ca", "mg", "p", "k", "na",
            "fe", "zn", "cu", "se", "mn", "cr", "mo"
        ).withIndex().associate { it.value to it.index },
        "carbs" to listOf(
            "starch",
            "fsugar", "glus", "frus", "sucs", "mals", "lactose",
            "olsac", "rafs", "stas", "vers", "ajgs"
        ).withIndex().associate { it.value to it.index },
        "fatty" to listOf(
            "fasat", "fams", "fapu",
            "facn3", "f18d3n3", "f20d5n3", "f22d6n3",
            "facn6", "fatrn"
        ).withIndex().associate { it.value to it.index }
    )

    private val CARB_ROOT_CODES = setOf("starch", "fsugar", "olsac")
    private val OMEGA3_SUB_CODES = setOf("f18d3n3", "f20d5n3", "f22d6n3")

    fun orderedChapterNutrients(chapterId: String, raw: List<NutrientMeta>): List<NutrientMeta> {
        val filtered = raw.filter { it.code !in HIDDEN_AGGREGATE_CODES }
        val orderMap = CHAPTER_NUTRIENT_ORDER[chapterId] ?: return filtered
        return filtered.sortedBy { orderMap[it.code] ?: Int.MAX_VALUE }
    }

    fun displayNutrientDepth(chapterId: String, meta: NutrientMeta, vitaminSubcomponents: Set<String>): Int = when (chapterId) {
        "vitamins" -> if (meta.code in vitaminSubcomponents) 1 else 0
        "minerals" -> 0
        "carbs" -> if (meta.code in CARB_ROOT_CODES) 0 else 1
        "fatty" -> if (meta.code in OMEGA3_SUB_CODES) 1 else 0
        else -> meta.depth
    }

    val CORE_MICROS = listOf(
        "vita", "thia", "ribf", "nia", "pantac", "vitb6c", "biot", "folsum", "vitb12", "vitc", "vitd", "vite", "vitk",
        "ca", "mg", "p", "k", "cr", "cu", "fe", "mn", "mo", "se", "zn"
    )
    private val RAW_PREP_GROUPS = setOf(
        "cereals", "millets", "grain legumes", "pulses", "legumes",
        "vegetables", "roots", "tubers", "poultry", "meat", "fish", "marine", "seafood", "egg"
    )
    private val COOKED_PREP_REGEX = Regex(
        "\\b(cooked|boiled|steamed|roasted|fried|baked|grilled|sauteed|braised|poached|scrambled|stewed|curry|dal|sabzi|khichdi|pulao|biryani|roti|chapati|paratha|idli|dosa|upma|poha|halwa|kheer|sambar|rasam|chutney|raita|omelette|omelet|bhurji|tikka|tandoori|pakora|samosa|puri|poori|naan|kulcha|bhature|uttapam|vada)\\b",
        RegexOption.IGNORE_CASE
    )
    private val RAW_PREP_REGEX = Regex(
        "\\b(raw|uncooked|dry|dried)\\b",
        RegexOption.IGNORE_CASE
    )

    /** Returns "RAW", "COOKED", or null when prep state is clear and useful (prevents 3x raw-vs-cooked logging errors). */
    fun foodPrepState(food: FoodItem): String? {
        val code = food.code
        if (code.startsWith("OFF_") || code.startsWith("DSLD_") || code.startsWith("CUST_") || code.startsWith("REC_")) return null
        if (code.startsWith("INDB_")) return "COOKED"
        val name = food.name
        if (!code.startsWith("USDA_")) {
            // IFCT raw dry grain legumes (B001..B021, e.g. Bengal gram dal) and G010 Curry leaves
            if (code.startsWith("B")) return "RAW"
            if (name.contains("curry leaves", ignoreCase = true)) return null
        }
        if (COOKED_PREP_REGEX.containsMatchIn(name)) return "COOKED"
        if (RAW_PREP_REGEX.containsMatchIn(name)) return "RAW"
        if (!code.startsWith("USDA_")) {
            val grp = food.groupName.lowercase(Locale.US)
            if (RAW_PREP_GROUPS.any { grp.contains(it) }) return "RAW"
        }
        return null
    }


    val EAA_CODES = listOf("his", "ile", "leu", "lys", "met", "phe", "thr", "trp", "val")

    // Common nutrient display names (Common Name -> Optional Chemical Name)
    val COMMON_NUTRIENT_NAMES = mapOf(
        "enerc" to ("Calories" to null),
        "protcnt" to ("Protein" to null),
        "choavldf" to ("Carbohydrates" to null),
        "fatce" to ("Total Fat" to null),
        "fibtg" to ("Dietary Fiber" to null),
        "water" to ("Water / Moisture" to null),
        "vita" to ("Vitamin A" to "RAE"),
        "retol" to ("Vitamin A (Retinol)" to "Preformed"),
        "cartb" to ("Beta-Carotene" to "Provitamin A"),
        "thia" to ("Vitamin B1" to "Thiamine"),
        "ribf" to ("Vitamin B2" to "Riboflavin"),
        "nia" to ("Vitamin B3" to "Niacin"),
        "pantac" to ("Vitamin B5" to "Pantothenic acid"),
        "vitb6c" to ("Vitamin B6" to "Pyridoxine"),
        "biot" to ("Vitamin B7" to "Biotin"),
        "folsum" to ("Vitamin B9 (Folate)" to "Folates"),
        "vitb12" to ("Vitamin B12" to "Cobalamin"),
        "choln" to ("Choline" to "Total Choline"),
        "vitc" to ("Vitamin C" to "Ascorbic acid"),
        "vitd" to ("Vitamin D" to "D2 + D3"),
        "ergcal" to ("Vitamin D2" to "Ergocalciferol"),
        "chocal" to ("Vitamin D3" to "Cholecalciferol"),
        "vite" to ("Vitamin E" to "α-Tocopherol"),
        "tocpha" to ("Vitamin E (α-Tocopherol)" to null),
        "vitk" to ("Vitamin K" to "K1 + K2"),
        "vitk1" to ("Vitamin K1" to "Phylloquinone"),
        "vitk2" to ("Vitamin K2" to "Menaquinones"),
        "ca" to ("Calcium" to "Ca"),
        "fe" to ("Iron" to "Fe"),
        "mg" to ("Magnesium" to "Mg"),
        "p" to ("Phosphorus" to "P"),
        "k" to ("Potassium" to "K"),
        "na" to ("Sodium" to "Na"),
        "zn" to ("Zinc" to "Zn"),
        "cu" to ("Copper" to "Cu"),
        "mn" to ("Manganese" to "Mn"),
        "se" to ("Selenium" to "Se"),
        "cr" to ("Chromium" to "Cr"),
        "mo" to ("Molybdenum" to "Mo"),
        "co" to ("Cobalt" to "Co"),
        "ni" to ("Nickel" to "Ni"),
        "li" to ("Lithium" to "Li"),
        "al" to ("Aluminium" to "Al"),
        "as" to ("Arsenic" to "As"),
        "cd" to ("Cadmium" to "Cd"),
        "pb" to ("Lead" to "Pb"),
        "hg" to ("Mercury" to "Hg"),
        "rsvrtol" to ("Resveratrol" to null),
        "hespd" to ("Hesperidin" to null),
        "apigen6cgls" to ("Apigenin-6-C-glucoside" to null),
        "phytac" to ("Phytic Acid (Phytates)" to null),
        "oxalt" to ("Oxalates" to "Total"),
        "facn3" to ("Omega-3 Fatty Acids" to "n-3 PUFA"),
        "f18d3n3" to ("ALA" to "Plant Omega-3"),
        "f20d5n3" to ("EPA" to "Marine Omega-3"),
        "f22d6n3" to ("DHA" to "Marine Omega-3"),
        "facn6" to ("Omega-6 Fatty Acids" to "n-6 PUFA"),
        "fasat" to ("Saturated Fat" to null),
        "fams" to ("Monounsaturated Fat" to "MUFA"),
        "fapu" to ("Polyunsaturated Fat" to "PUFA"),
        "fatrn" to ("Trans Fat" to null),
        "cholc" to ("Cholesterol" to null)
    )

    val REALISTIC_SERVINGS = mapOf(
        'A' to 60, 'B' to 50, 'C' to 100, 'D' to 100, 'E' to 150, 'F' to 100,
        'G' to 5, 'H' to 20, 'I' to 15, 'J' to 100, 'K' to 50, 'L' to 150,
        'M' to 50, 'N' to 100, 'O' to 100, 'P' to 100, 'Q' to 100, 'R' to 100, 'S' to 100, 'T' to 10
    )

    val ICMR_PROFILES = listOf(
        IcmrProfile(
            key = "male_sed", shortLabel = "Male Sed", title = "Indian Male, Sedentary",
            subtitle = "65 kg, 2,110 kcal, 30g Fiber", weightKg = 65.0, kcalTarget = 2110,
            rda = mapOf(
                "fibtg" to 30.0, "vita" to 1000e-6, "thia" to 1.4e-3, "ribf" to 2.0e-3, "nia" to 14e-3, "pantac" to 5e-3,
                "vitb6c" to 1.9e-3, "biot" to 30e-6, "folsum" to 300e-6, "vitb12" to 2.4e-6, "choln" to 0.55, "vitc" to 80e-3, "vitd" to 15e-6, "vite" to 15e-3, "vitk" to 55e-6,
                "ca" to 1000e-3, "mg" to 440e-3, "p" to 1000e-3, "k" to 3500e-3, "na" to 2000e-3,
                "cr" to 50e-6, "cu" to 2e-3, "fe" to 19e-3, "mn" to 4e-3, "mo" to 45e-6, "se" to 40e-6, "zn" to 17e-3
            )
        ),
        IcmrProfile(
            key = "male_mod", shortLabel = "Male Mod", title = "Indian Male, Moderate",
            subtitle = "65 kg, 2,710 kcal, 40g Fiber", weightKg = 65.0, kcalTarget = 2710,
            rda = mapOf(
                "fibtg" to 40.0, "vita" to 1000e-6, "thia" to 1.8e-3, "ribf" to 2.5e-3, "nia" to 18e-3, "pantac" to 5e-3,
                "vitb6c" to 2.4e-3, "biot" to 30e-6, "folsum" to 300e-6, "vitb12" to 2.4e-6, "choln" to 0.55, "vitc" to 80e-3, "vitd" to 15e-6, "vite" to 15e-3, "vitk" to 55e-6,
                "ca" to 1000e-3, "mg" to 440e-3, "p" to 1000e-3, "k" to 3500e-3, "na" to 2000e-3,
                "cr" to 50e-6, "cu" to 2e-3, "fe" to 19e-3, "mn" to 4e-3, "mo" to 45e-6, "se" to 40e-6, "zn" to 17e-3
            )
        ),
        IcmrProfile(
            key = "fem_sed", shortLabel = "Female Sed", title = "Indian Female, Sedentary",
            subtitle = "55 kg, 1,660 kcal, 25g Fiber", weightKg = 55.0, kcalTarget = 1660,
            rda = mapOf(
                "fibtg" to 25.0, "vita" to 840e-6, "thia" to 1.4e-3, "ribf" to 1.9e-3, "nia" to 11e-3, "pantac" to 5e-3,
                "vitb6c" to 1.9e-3, "biot" to 30e-6, "folsum" to 220e-6, "vitb12" to 2.4e-6, "choln" to 0.425, "vitc" to 65e-3, "vitd" to 15e-6, "vite" to 15e-3, "vitk" to 55e-6,
                "ca" to 1000e-3, "mg" to 370e-3, "p" to 1000e-3, "k" to 3500e-3, "na" to 2000e-3,
                "cr" to 50e-6, "cu" to 2e-3, "fe" to 29e-3, "mn" to 4e-3, "mo" to 45e-6, "se" to 40e-6, "zn" to 13.2e-3
            )
        ),
        IcmrProfile(
            key = "fem_mod", shortLabel = "Female Mod", title = "Indian Female, Moderate",
            subtitle = "55 kg, 2,130 kcal, 30g Fiber", weightKg = 55.0, kcalTarget = 2130,
            rda = mapOf(
                "fibtg" to 30.0, "vita" to 840e-6, "thia" to 1.7e-3, "ribf" to 2.4e-3, "nia" to 14e-3, "pantac" to 5e-3,
                "vitb6c" to 1.9e-3, "biot" to 30e-6, "folsum" to 220e-6, "vitb12" to 2.4e-6, "choln" to 0.425, "vitc" to 65e-3, "vitd" to 15e-6, "vite" to 15e-3, "vitk" to 55e-6,
                "ca" to 1000e-3, "mg" to 370e-3, "p" to 1000e-3, "k" to 3500e-3, "na" to 2000e-3,
                "cr" to 50e-6, "cu" to 2e-3, "fe" to 29e-3, "mn" to 4e-3, "mo" to 45e-6, "se" to 40e-6, "zn" to 13.2e-3
            )
        )
    )

    val ICMR_BY_KEY = ICMR_PROFILES.associateBy { it.key }

    @Volatile
    var activeRdaStandard: String = "icmr"

    val RDA_STANDARDS = listOf(
        RdaStandardMeta("icmr", "ICMR-NIN 2024", "ICMR-NIN RDA", "India — plant-adjusted bioavailability"),
        RdaStandardMeta("nih", "NIH DRI (US)", "NIH DRI", "US & Canada — IOM / NASEM adult targets"),
        RdaStandardMeta("efsa", "EFSA DRV (EU)", "EFSA DRV", "Europe — EFSA population reference intakes")
    )

    fun rdaStandardMeta(key: String = activeRdaStandard): RdaStandardMeta =
        RDA_STANDARDS.firstOrNull { it.key == key } ?: RDA_STANDARDS.first()

    // Official NIH / NASEM Adult (19–50y) DRI targets (in grams)
    val NIH_DRI_MALE = mapOf(
        "vita" to 900e-6, "thia" to 1.2e-3, "ribf" to 1.3e-3, "nia" to 16e-3, "pantac" to 5e-3,
        "vitb6c" to 1.3e-3, "biot" to 30e-6, "folsum" to 400e-6, "vitb12" to 2.4e-6, "choln" to 0.55,
        "vitc" to 90e-3, "vitd" to 15e-6, "vite" to 15e-3, "vitk" to 120e-6,
        "ca" to 1000e-3, "mg" to 400e-3, "p" to 700e-3, "k" to 3400e-3, "na" to 1500e-3,
        "cr" to 35e-6, "cu" to 0.9e-3, "fe" to 8e-3, "mn" to 2.3e-3, "mo" to 45e-6, "se" to 55e-6, "zn" to 11e-3
    )

    val NIH_DRI_FEMALE = mapOf(
        "vita" to 700e-6, "thia" to 1.1e-3, "ribf" to 1.1e-3, "nia" to 14e-3, "pantac" to 5e-3,
        "vitb6c" to 1.3e-3, "biot" to 30e-6, "folsum" to 400e-6, "vitb12" to 2.4e-6, "choln" to 0.425,
        "vitc" to 75e-3, "vitd" to 15e-6, "vite" to 15e-3, "vitk" to 90e-6,
        "ca" to 1000e-3, "mg" to 310e-3, "p" to 700e-3, "k" to 2600e-3, "na" to 1500e-3,
        "cr" to 25e-6, "cu" to 0.9e-3, "fe" to 18e-3, "mn" to 1.8e-3, "mo" to 45e-6, "se" to 55e-6, "zn" to 8e-3
    )

    // Official EFSA Adult Dietary Reference Values (PRI/AI, in grams)
    val EFSA_DRV_MALE = mapOf(
        "vita" to 750e-6, "thia" to 1.1e-3, "ribf" to 1.6e-3, "nia" to 16e-3, "pantac" to 5e-3,
        "vitb6c" to 1.7e-3, "biot" to 40e-6, "folsum" to 330e-6, "vitb12" to 4e-6, "choln" to 0.40,
        "vitc" to 110e-3, "vitd" to 15e-6, "vite" to 13e-3, "vitk" to 70e-6,
        "ca" to 950e-3, "mg" to 350e-3, "p" to 550e-3, "k" to 3500e-3, "na" to 2000e-3,
        "cr" to 40e-6, "cu" to 1.6e-3, "fe" to 11e-3, "mn" to 3e-3, "mo" to 65e-6, "se" to 70e-6, "zn" to 14e-3
    )

    val EFSA_DRV_FEMALE = mapOf(
        "vita" to 650e-6, "thia" to 0.9e-3, "ribf" to 1.6e-3, "nia" to 13e-3, "pantac" to 5e-3,
        "vitb6c" to 1.6e-3, "biot" to 40e-6, "folsum" to 330e-6, "vitb12" to 4e-6, "choln" to 0.40,
        "vitc" to 95e-3, "vitd" to 15e-6, "vite" to 11e-3, "vitk" to 70e-6,
        "ca" to 950e-3, "mg" to 300e-3, "p" to 550e-3, "k" to 3500e-3, "na" to 2000e-3,
        "cr" to 40e-6, "cu" to 1.3e-3, "fe" to 16e-3, "mn" to 3e-3, "mo" to 65e-6, "se" to 70e-6, "zn" to 11e-3
    )

    fun rdaTargetFor(code: String, baseProfileKey: String, standard: String = activeRdaStandard): Double? {
        val isFem = baseProfileKey.startsWith("fem")
        val prof = ICMR_BY_KEY[baseProfileKey] ?: ICMR_PROFILES.first()
        return when (standard) {
            "nih" -> (if (isFem) NIH_DRI_FEMALE else NIH_DRI_MALE)[code] ?: prof.rda[code]
            "efsa" -> (if (isFem) EFSA_DRV_FEMALE else EFSA_DRV_MALE)[code] ?: prof.rda[code]
            else -> prof.rda[code]
        }
    }

    val DEFAULT_TEMPLATES = mapOf(
        "Indian Veg Day" to listOf(
            ThaliEntry("L003", 100), ThaliEntry("B001", 50), ThaliEntry("C033", 100),
            ThaliEntry("A019", 60), ThaliEntry("L002", 200)
        )
    )

    val LANG_ABBR = mapOf(
        "A." to "Assamese", "B." to "Bengali", "E." to "English", "G." to "Gujarati", "H." to "Hindi",
        "Kan." to "Kannada", "Kash." to "Kashmiri", "Kh." to "Khasi", "Kon." to "Konkani",
        "Mal." to "Malayalam", "M." to "Manipuri", "Mar." to "Marathi", "N." to "Nepali",
        "O." to "Odia", "P." to "Punjabi", "S." to "Sanskrit", "Tam." to "Tamil", "Tel." to "Telugu", "U." to "Urdu"
    )
}

object IfctMath {
    private val SEARCH_STOP_WORDS = setOf("of", "with", "and", "in", "the", "a", "an", "for", "to")

    data class SearchIntent(
        val coreTokens: List<String>,
        val wantsRaw: Boolean,
        val wantsCooked: Boolean
    )

    private val RAW_INTENT_TOKENS = setOf("raw", "uncooked", "unboiled")
    private val COOKED_INTENT_TOKENS = setOf(
        "cooked", "boiled", "fried", "fry", "curry", "sabzi", "sabji", "paratha", "parantha",
        "biryani", "pulao", "halwa", "pakora", "samosa", "sandwich", "roll", "soup", "salad",
        "roasted", "grilled", "baked", "steamed", "tadka", "bhurji", "tikka", "masala",
        "khichdi", "chutney", "raita", "kheer", "kofta", "korma", "sambar", "rasam", "shake", "smoothie"
    )
    private val COOKED_NAME_MARKERS = (COOKED_INTENT_TOKENS - setOf("roll", "roasted", "boiled")) + setOf(
        "dosa", "idli", "upma", "ladoo", "barfi", "burfi", "vada", "vadas", "bhalla",
        "toast", "toasted", "omelette", "omelet", "omlet", "scrambled", "poached",
        "spread", "meatless", "eggnog"
    )

    private val SEARCH_SYNONYM_GROUPS = listOf(
        setOf("soya", "soy", "soybean", "soyabean"),
        setOf("curd", "dahi", "yogurt", "yoghurt"),
        setOf("paneer", "cottage", "chhena", "chena"),
        setOf("roti", "chapati", "phulka"),
        setOf("dal", "dhal", "daal", "lentil"),
        setOf("urad", "udad", "black gram"),
        setOf("moong", "mung", "green gram"),
        setOf("masoor", "masur", "red lentil"),
        setOf("chana", "channa", "chickpea", "garbanzo", "bengal gram"),
        setOf("rajma", "rajmah", "kidney"),
        setOf("lobia", "cowpea"),
        setOf("toor", "tur", "arhar", "pigeon"),
        setOf("ragi", "finger millet"),
        setOf("bajra", "pearl millet"),
        setOf("jowar", "sorghum"),
        setOf("makhana", "fox nut", "lotus seed"),
        setOf("groundnut", "peanut", "moongfali"),
        setOf("brinjal", "eggplant", "aubergine", "baingan"),
        setOf("bhindi", "okra"),
        setOf("lauki", "bottle gourd", "ghiya"),
        setOf("karela", "bitter gourd"),
        setOf("turai", "ridge gourd"),
        setOf("matar", "mutter", "pea"),
        setOf("gajar", "carrot"),
        setOf("mooli", "radish"),
        setOf("shakarkandi", "sweet potato"),
        setOf("coriander", "cilantro", "dhania"),
        setOf("capsicum", "bell"),
        setOf("haldi", "turmeric"),
        setOf("jeera", "cumin"),
        setOf("methi", "fenugreek"),
        setOf("palak", "spinach"),
        setOf("gobhi", "cauliflower"),
        setOf("aloo", "potato"),
        setOf("pyaz", "onion"),
        setOf("tamatar", "tomato"),
        setOf("chawal", "rice"),
        setOf("poha", "rice flakes", "flattened rice"),
        setOf("gehu", "atta", "wheat"),
        setOf("besan", "gram flour", "chickpea flour"),
        setOf("ghee", "clarified"),
        setOf("makhan", "butter"),
        setOf("doodh", "milk"),
        setOf("anda", "egg"),
        setOf("murgi", "chicken"),
        setOf("machli", "fish"),
        setOf("badam", "almond"),
        setOf("kaju", "cashew"),
        setOf("akhrot", "walnut"),
        setOf("kishmish", "raisin"),
        setOf("khajoor", "date"),
        setOf("kela", "banana"),
        setOf("seb", "apple"),
        setOf("aam", "mango"),
        setOf("amla", "gooseberry"),
        setOf("suji", "rava", "semolina"),
        setOf("jaggery", "gur", "gud"),
        setOf("til", "sesame"),
        setOf("alsi", "flax", "flaxseed"),
        setOf("saunf", "fennel"),
        setOf("adrak", "ginger"),
        setOf("lahsun", "garlic"),
        setOf("elaichi", "cardamom"),
        setOf("dalchini", "cinnamon"),
        setOf("laung", "clove")
    )

    private val SEARCH_SYNONYM_MAP: Map<String, Set<String>> by lazy {
        val map = HashMap<String, MutableSet<String>>()
        for (grp in SEARCH_SYNONYM_GROUPS) {
            for (w in grp) {
                val bucket = map.getOrPut(w) { LinkedHashSet() }
                bucket.addAll(grp)
            }
        }
        map
    }

    private fun stemToken(t: String): String {
        if (t.length <= 3) return t
        return when {
            t.endsWith("ies") && t.length > 4 -> t.dropLast(3) + "y"
            t.endsWith("oes") && t.length > 4 -> t.dropLast(2)
            t.endsWith("ves") && t.length > 4 -> t.dropLast(3) + "f"
            (t.endsWith("ches") || t.endsWith("shes") || t.endsWith("xes")) && t.length > 5 -> t.dropLast(2)
            t.endsWith("s") && !t.endsWith("ss") && !t.endsWith("us") -> t.dropLast(1)
            else -> t
        }
    }

    fun parseSearchTokens(query: String): List<String> {
        val out = ArrayList<String>(4)
        var start = -1
        for (i in query.indices) {
            val c = query[i]
            if (c.isLetterOrDigit()) {
                if (start < 0) start = i
            } else if (start >= 0) {
                out.add(query.substring(start, i).lowercase(Locale.US))
                start = -1
            }
        }
        if (start >= 0) out.add(query.substring(start).lowercase(Locale.US))
        return if (out.size > 1) out.filterNot { it in SEARCH_STOP_WORDS }.ifEmpty { out } else out
    }

    /** Separates preparation-state modifiers ("raw", "dry", "curry", "boiled") from core food tokens. */
    private val MULTI_WORD_SYNONYM_KEYS: Set<String> by lazy {
        SEARCH_SYNONYM_MAP.keys.filter { ' ' in it }.toSet()
    }

    fun parseSearchIntent(query: String): SearchIntent {
        val rawTokens = parseSearchTokens(query)
        val wantsRaw = rawTokens.any { it in RAW_INTENT_TOKENS }
        val wantsCooked = rawTokens.any { it in COOKED_INTENT_TOKENS }
        val nonRaw = rawTokens.filterNot { it in RAW_INTENT_TOKENS }
        val base = if (nonRaw.isNotEmpty()) nonRaw else rawTokens
        // Merge adjacent 2-word synonym phrases (e.g. 'black gram', 'sweet potato', 'flattened rice')
        val merged = ArrayList<String>(base.size)
        var i = 0
        while (i < base.size) {
            if (i + 1 < base.size) {
                val bigram = "${base[i]} ${base[i + 1]}"
                if (bigram in MULTI_WORD_SYNONYM_KEYS) {
                    merged.add(bigram)
                    i += 2
                    continue
                }
            }
            merged.add(base[i])
            i++
        }
        return SearchIntent(coreTokens = merged, wantsRaw = wantsRaw, wantsCooked = wantsCooked)
    }

    private fun expandTokenVariants(token: String): List<Pair<String, Boolean>> {
        val stem = stemToken(token)
        val out = ArrayList<Pair<String, Boolean>>(6)
        out.add(token to true)
        if (stem != token) out.add(stem to true)
        val syns = SEARCH_SYNONYM_MAP[token] ?: SEARCH_SYNONYM_MAP[stem]
        if (syns != null) {
            for (s in syns) {
                if (s != token && s != stem) out.add(s to false)
            }
        }
        return out
    }

    /** Expands a user search query into per-token FTS4 synonym groups (excluding implicit raw-state modifiers). */
    fun expandQueryTokensForFts(query: String): List<List<String>> {
        val intent = parseSearchIntent(query)
        return intent.coreTokens.map { t ->
            expandTokenVariants(t)
                .map { it.first.trim().lowercase(Locale.US) }
                .filter { it.isNotBlank() }
                .distinct()
        }.filter { it.isNotEmpty() }
    }

    /** Fast Damerau-Levenshtein distance <= 1 check (handles 1 typo: insert, delete, substitute, or transpose). */
    private fun isWithinOneEdit(a: String, b: String): Boolean {
        val la = a.length; val lb = b.length
        if (abs(la - lb) > 1) return false
        if (a == b) return true
        if (la == lb) {
            var diffs = 0
            var i = 0
            while (i < la) {
                if (a[i] != b[i]) {
                    if (diffs > 0) return false
                    if (i + 1 < la && a[i] == b[i + 1] && a[i + 1] == b[i]) {
                        diffs++
                        i += 2
                        continue
                    }
                    diffs++
                }
                i++
            }
            return diffs == 1
        }
        val shorter = if (la < lb) a else b
        val longer = if (la < lb) b else a
        var i = 0; var j = 0; var skipped = false
        while (i < shorter.length && j < longer.length) {
            if (shorter[i] == longer[j]) {
                i++; j++
            } else {
                if (skipped) return false
                skipped = true
                j++
            }
        }
        return true
    }

    private fun matchInText(text: String, variants: List<Pair<String, Boolean>>): Int {
        // 0=none, 1=syn-sub, 2=syn-word-start, 3=syn-whole-word, 4=direct-sub, 5=direct-word-start, 6=direct-whole-word
        var best = 0
        val n = text.length
        for ((v, isDirect) in variants) {
            val vl = v.length
            var idx = text.indexOf(v)
            while (idx >= 0) {
                val ws = idx == 0 || !text[idx - 1].isLetterOrDigit()
                val endIdx = idx + vl
                val we = endIdx == n || !text[endIdx].isLetterOrDigit()
                val score = if (isDirect) {
                    when {
                        ws && we -> 6
                        ws -> 5
                        else -> 4
                    }
                } else {
                    when {
                        ws && we -> 3
                        ws -> 2
                        else -> 1
                    }
                }
                if (score > best) best = score
                if (best == 6) return 6
                idx = text.indexOf(v, idx + 1)
            }
        }
        return best
    }

    private fun hasWordInSet(textLower: String, markers: Set<String>): Boolean {
        var start = -1
        for (i in textLower.indices) {
            val c = textLower[i]
            if (c.isLetterOrDigit()) {
                if (start < 0) start = i
            } else if (start >= 0) {
                if (textLower.substring(start, i) in markers) return true
                start = -1
            }
        }
        return start >= 0 && textLower.substring(start) in markers
    }

    private val ALIAS_LANG_PREFIX_RE = Regex("^(?:[a-z]{1,5}\\.\\s*,?\\s*)+")

    private fun extractCleanAliases(localNames: String): List<String> {
        if (localNames.isBlank()) return emptyList()
        val out = ArrayList<String>(8)
        for (part in localNames.split(';')) {
            val trimmed = part.trim().lowercase(Locale.US)
            if (trimmed.isEmpty()) continue
            val body = ALIAS_LANG_PREFIX_RE.replaceFirst(trimmed, "").trim()
            for (sub in body.split(',')) {
                val clean = ALIAS_LANG_PREFIX_RE.replaceFirst(sub.trim(), "").trim().trimEnd('.', ',', ';')
                if (clean.isNotEmpty()) out.add(clean)
            }
        }
        return out
    }

    /**
     * Unified multi-stage offline food search & ranking engine:
     * 1) Intent parsing (separating raw/cooked preparation cues from core food tokens)
     * 2) 6-tier whole-word / headword / regional-alias scoring across Name + Indian localNames
     * 3) Whole-food vs. cooked-dish alignment (lab-verified IFCT/USDA staples surface cleanly first)
     * 4) 1-edit Damerau-Levenshtein typo tolerance fallback across Name + localNames
     */
    fun rankFoodsByQuery(foods: Sequence<FoodItem>, query: String, limit: Int = 45): List<FoodItem> {
        val intent = parseSearchIntent(query)
        val tokens = intent.coreTokens
        if (tokens.isEmpty()) return foods.take(limit).toList()

        val expanded = tokens.map { expandTokenVariants(it) }
        val coreQ = tokens.joinToString(" ")
        val pool = foods.toList()
        val scored = ArrayList<Pair<FoodItem, Int>>(64)

        for (food in pool) {
            val nameL = food.name.lowercase(Locale.US)
            val localL = food.localNames.lowercase(Locale.US)
            val metaL = "${food.groupName.lowercase(Locale.US)} ${food.code.lowercase(Locale.US)}"

            var tokenScore = 0
            var allMatched = true
            var nameHits = 0
            var localHits = 0
            for (variants in expanded) {
                val nh = matchInText(nameL, variants)
                val lh = matchInText(localL, variants)
                val mh = if (nh == 0 && lh == 0) matchInText(metaL, variants) else 0
                if (nh == 0 && lh == 0 && mh == 0) {
                    allMatched = false
                    break
                }
                when {
                    nh >= lh && nh > 0 -> {
                        tokenScore += 24 + nh * 16
                        nameHits++
                    }
                    lh > 0 -> {
                        tokenScore += 22 + lh * 15
                        localHits++
                    }
                    else -> {
                        tokenScore += 10 + mh * 6
                    }
                }
            }
            if (!allMatched) continue

            var score = tokenScore

            // Exact title or exact Indian regional alias match
            if (nameL == coreQ) {
                score += 320
            } else if (localHits > 0) {
                val aliases = extractCleanAliases(food.localNames)
                if (aliases.any { it == coreQ }) {
                    score += 220
                } else if (aliases.any { it.startsWith(coreQ) }) {
                    score += 65
                }
            }

            // Primary headword bonus ("Rice, raw, milled" / "Egg, poultry, whole, raw" > "Eggnog" / "Ricebean")
            val firstVariants = expanded[0]
            when {
                firstVariants.any { (v, d) -> d && (nameL == v || nameL.startsWith("$v,")) } -> score += 110
                firstVariants.any { (v, d) -> d && nameL.startsWith("$v ") } -> score += 80
                firstVariants.any { (v, d) -> d && nameL.startsWith(v) } -> score += 35
                firstVariants.any { (v, _) -> nameL == v || nameL.startsWith("$v,") } -> score += 70
                firstVariants.any { (v, _) -> nameL.startsWith(v) } -> score += 40
            }

            // In-order multi-token sequence bonus in primary name
            if (nameHits == expanded.size && expanded.size > 1) {
                var pos = 0
                var inOrder = true
                for (variants in expanded) {
                    var bestPos = Int.MAX_VALUE
                    for ((v, _) in variants) {
                        val p = nameL.indexOf(v, pos)
                        if (p in 0 until bestPos) bestPos = p
                    }
                    if (bestPos == Int.MAX_VALUE) {
                        inOrder = false
                        break
                    }
                    pos = bestPos + 1
                }
                if (inOrder) score += 35
            }

            // Source provenance & preparation-state intent alignment
            val code = food.code
            val isUserItem = code.startsWith("USR_") || code.startsWith("CUST_") || code.startsWith("REC_")
            val isIfct = !code.contains('_')
            val isUsda = code.startsWith("USDA_")
            val isRecipeCatalog = code.startsWith("INDB_")
            val isLabWhole = isIfct || isUsda
            val nameLooksCooked = hasWordInSet(nameL, COOKED_NAME_MARKERS)
            val isPlainRawWhole = isLabWhole && !nameLooksCooked

            when {
                intent.wantsRaw -> {
                    if (isPlainRawWhole) score += 130
                    else if (isRecipeCatalog || nameLooksCooked) score -= 110
                }
                intent.wantsCooked -> {
                    if (isRecipeCatalog || nameLooksCooked) score += 85
                    else if (isPlainRawWhole) score -= 30
                }
                else -> {
                    if (isPlainRawWhole) score += 75
                    else if (isRecipeCatalog || nameLooksCooked) score -= 15
                }
            }

            if (isIfct && !intent.wantsCooked) score += 22
            if (isUserItem) score += 40

            // Gentle conciseness tie-breaker
            score -= (nameL.length / 6).coerceAtMost(24)
            scored.add(food to score.coerceAtLeast(10))
        }

        // Stage 2: 1-edit Damerau-Levenshtein typo tolerance fallback when exact/synonym hits < 5
        if (scored.size < 5 && tokens.any { it.length >= 4 }) {
            val seenCodes = scored.map { it.first.code }.toHashSet()
            for (food in pool) {
                if (food.code in seenCodes) continue
                val nameL = food.name.lowercase(Locale.US)
                val searchableWords = parseSearchTokens("$nameL ${food.localNames.lowercase(Locale.US)}")
                var allFuzzy = true
                for (t in tokens) {
                    val stem = stemToken(t)
                    val matched = searchableWords.any { w ->
                        w.startsWith(stem) || (t.length >= 4 && isWithinOneEdit(t, w)) || (stem.length >= 4 && isWithinOneEdit(stem, w))
                    }
                    if (!matched) {
                        allFuzzy = false
                        break
                    }
                }
                if (allFuzzy) {
                    val isIfct = !food.code.contains('_')
                    val score = (35 + (if (isIfct) 12 else 0) - (nameL.length / 8).coerceAtMost(20)).coerceAtLeast(1)
                    scored.add(food to score)
                }
            }
        }

        return scored
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
    fun commonNutrientName(code: String, fallback: String): String =
        IfctConstants.COMMON_NUTRIENT_NAMES[code]?.first ?: fallback

    fun chemicalNutrientSub(code: String): String? =
        IfctConstants.COMMON_NUTRIENT_NAMES[code]?.second

    /**
     * Fallback energy calculation for IFCT foods (like Group T cooking oils) where `enerc` is missing
     * in the raw CSV but fatty acids / macros are present. Returns energy in kJ per 100g.
     */
    fun effectiveEnergyKjPer100(food: FoodItem): Double {
        val raw = food.values["enerc"] ?: 0.0
        if (raw > 0.0) return raw
        val prot = food.values["protcnt"] ?: 0.0
        val carb = food.values["choavldf"] ?: 0.0
        var fat = food.values["fatce"] ?: 0.0
        if (fat <= 0.0) {
            val faSum = (food.values["fasat"] ?: 0.0) + (food.values["fams"] ?: 0.0) + (food.values["fapu"] ?: 0.0)
            if (faSum > 0.0) fat = faSum
            else if (food.code.startsWith("T")) fat = 99.5
        }
        val kcal = prot * 4.0 + carb * 4.0 + fat * 9.0
        return kcal * 4.184
    }

    /** Context-aware realistic portion presets (no bowl for oils or 240g cup for spices!). */
    fun portionPresetsForFood(food: FoodItem): List<PortionPreset> {
        val code = food.code
        val nameLower = food.name.lowercase(Locale.US)
        return when {
            isTabletSupplement(food) -> listOf(
                PortionPreset(50, "½ tab"), PortionPreset(100, "1 tab"), PortionPreset(200, "2 tabs")
            )
            code == "X002" -> listOf(
                PortionPreset(30, "30g 1 scoop"), PortionPreset(45, "45g"), PortionPreset(60, "60g 2 scoops"), PortionPreset(100, "100g")
            )
            code.startsWith("T") || nameLower.contains("oil") || nameLower.contains("ghee") || nameLower.contains("butter") -> listOf(
                PortionPreset(5, "5g 1 tsp"), PortionPreset(15, "15g 1 tbsp"), PortionPreset(30, "30g"), PortionPreset(100, "100g")
            )
            code.startsWith("G") -> listOf(
                PortionPreset(2, "2g pinch"), PortionPreset(5, "5g 1 tsp"), PortionPreset(10, "10g 1 tbsp"), PortionPreset(25, "25g"), PortionPreset(100, "100g")
            )
            code.startsWith("H") || code == "X008" || code == "X009" || code == "X013" -> listOf(
                PortionPreset(10, "10g"), PortionPreset(20, "20g handful"), PortionPreset(30, "30g"), PortionPreset(50, "50g"), PortionPreset(100, "100g")
            )
            code.startsWith("M") || code == "X012" -> listOf(
                PortionPreset(50, "50g 1 egg"), PortionPreset(100, "100g 2 eggs"), PortionPreset(150, "150g 3 eggs"), PortionPreset(200, "200g")
            )
            (code.startsWith("L") && nameLower.contains("milk")) || code == "X010" -> listOf(
                PortionPreset(100, "100ml"), PortionPreset(150, "150ml cup"), PortionPreset(250, "250ml glass"), PortionPreset(500, "500ml")
            )
            else -> listOf(
                PortionPreset(30, "30g"), PortionPreset(50, "50g"), PortionPreset(100, "100g"), PortionPreset(150, "150g"), PortionPreset(200, "200g")
            )
        }
    }

    fun getDietLabel(tags: String): String {
        val t = tags.lowercase(Locale.US)
        return when {
            t.contains("vegetarian") -> "Veg"
            t.contains("eggetarian") -> "Egg"
            t.contains("fishetarian") -> "Fish"
            else -> "Meat"
        }
    }

    fun matchesDietFilter(tags: String, dietFilter: String): Boolean {
        if (dietFilter == "all") return true
        val t = tags.lowercase(Locale.US)
        return when (dietFilter) {
            "veg" -> t.contains("vegetarian")
            "egg" -> t.contains("eggetarian") && !t.contains("vegetarian")
            "fish" -> t.contains("fishetarian") && !t.contains("vegetarian") && !t.contains("eggetarian")
            "nonveg" -> t.contains("nonveg") && !t.contains("fishetarian") && !t.contains("eggetarian")
            else -> true
        }
    }

    fun isTabletSupplement(food: FoodItem): Boolean {
        if (food.code == "X003") return true
        if (food.code.startsWith("DSLD_")) {
            val s = "${food.scientificName} ${food.name}".lowercase(Locale.US)
            return !s.contains("powder") && !s.contains("scoop") && !s.contains("liquid")
        }
        val n = food.name.lowercase(Locale.US)
        return food.groupName.equals("Supplements", ignoreCase = true) &&
            (n.contains("tablet") || n.contains("capsule") || n.contains("multivitamin") || n.contains("tab"))
    }

    fun formatQuantity(food: FoodItem, amount: Int): String {
        if (!isTabletSupplement(food)) return "${amount}g"
        val tabs = amount / 100.0
        return when {
            amount == 50 -> "½ tab"
            amount == 100 -> "1 tab"
            amount % 100 == 0 -> "${amount / 100} tabs"
            else -> "${trimZeros(String.format(Locale.US, "%.1f", tabs))} tabs"
        }
    }

    fun realisticServingGrams(food: FoodItem): Int =
        food.defaultGrams ?: IfctConstants.REALISTIC_SERVINGS[food.code.firstOrNull() ?: 'D'] ?: 100

    fun scaledValue(food: FoodItem, code: String, grams: Int): Double {
        val base = if (code == "enerc") effectiveEnergyKjPer100(food) else (food.values[code] ?: 0.0)
        return base * (grams / 100.0)
    }

    private val CANONICAL_UG_CODES = setOf(
        "vita", "retol", "cartbeq", "folsum", "biot", "vitd", "ergcal", "chocal", "doh25",
        "vitk", "vitk1", "vitk2", "vitb12", "se", "cr", "mo"
    )
    private val CANONICAL_MG_CODES = setOf(
        "thia", "ribf", "nia", "pantac", "vitb6c", "vitc", "vite", "choln",
        "ca", "fe", "mg", "p", "k", "na", "zn", "cu", "mn"
    )

    private val USDA_UNTESTED_CODES = setOf("cr", "biot", "mo")
    private val ANIMAL_B12_KEYWORDS = listOf(
        "milk", "dairy", "curd", "paneer", "cheese", "butter", "ghee", "khoa", "lassi", "yogurt", "whey",
        "egg", "meat", "poultry", "chicken", "mutton", "lamb", "goat", "beef", "pork", "fish", "marine", "seafood", "prawn", "shrimp", "crab"
    )

    /** Returns true only when the food's database genuinely lacks lab data for [nutrientCode] (not a true zero). */
    fun isFoodUntestedForNutrient(food: FoodItem, nutrientCode: String): Boolean {
        if (food.values.containsKey(nutrientCode)) return false
        val code = food.code
        return when {
            code.startsWith("REC_") || code.startsWith("CUST_") || code.startsWith("DSLD_") -> false
            code.startsWith("OFF_") -> nutrientCode in IfctConstants.CORE_MICROS || nutrientCode == "choln"
            code.startsWith("USDA_") -> {
                val hasExplicitZeros = food.values.values.any { it == 0.0 }
                if (hasExplicitZeros) nutrientCode in IfctConstants.CORE_MICROS || nutrientCode == "choln"
                else nutrientCode in USDA_UNTESTED_CODES
            }
            else -> {
                // IFCT / INDB: Choline is never tested; B12 is never tested (only relevant for animal/dairy foods)
                when (nutrientCode) {
                    "choln" -> true
                    "vitb12" -> {
                        val hay = "${food.groupName} ${food.name}".lowercase(Locale.US)
                        ANIMAL_B12_KEYWORDS.any { it in hay }
                    }
                    else -> false
                }
            }
        }
    }

    /** Returns (displayUnit, multiplierFromInternalGrams) matching formatNutrient canonical units. */
    fun displayUnitAndMultiplier(code: String, meta: NutrientMeta?, useKcal: Boolean): Pair<String, Double> {
        if (code == "enerc") return if (useKcal) ("kcal" to (1.0 / 4.184)) else ("kJ" to 1.0)
        return when (code) {
            in CANONICAL_UG_CODES -> "µg" to 1_000_000.0
            in CANONICAL_MG_CODES -> "mg" to 1_000.0
            else -> {
                val rawUnit = meta?.unit ?: "g"
                val unit = if (rawUnit == "ug") "µg" else rawUnit
                unit to (meta?.factor ?: 1.0)
            }
        }
    }

    fun databaseBadgeLabel(food: FoodItem): String = when {
        food.code.startsWith("REC_") -> "My Recipe"
        food.code.startsWith("CUST_") -> "Custom"
        food.code.startsWith("INDB_") -> "INDB"
        food.code.startsWith("USDA_") -> "USDA"
        food.code.startsWith("OFF_") -> "Packaged"
        food.code.startsWith("DSLD_") -> "NIH DSLD"
        else -> "IFCT"
    }

    /** Formats nutrient using unified canonical units so intake values & RDA targets always share the same unit. */
    fun formatNutrient(code: String, rawVal: Double, meta: NutrientMeta?, useKcal: Boolean): FormattedValue {
        if (code == "enerc") {
            return if (useKcal) {
                val kcal = rawVal / 4.184
                val str = if (kcal < 10.0) String.format(Locale.US, "%.1f", kcal) else kcal.roundToInt().toString()
                FormattedValue(trimZeros(str), "kcal")
            } else {
                FormattedValue(rawVal.roundToInt().toString(), "kJ")
            }
        }
        var unit: String
        var scaled: Double
        when (code) {
            in CANONICAL_UG_CODES -> {
                unit = "µg"
                scaled = rawVal * 1_000_000.0
            }
            in CANONICAL_MG_CODES -> {
                unit = "mg"
                scaled = rawVal * 1_000.0
            }
            else -> {
                val factor = meta?.factor ?: 1.0
                val rawUnit = meta?.unit ?: "g"
                unit = if (rawUnit == "ug") "µg" else rawUnit
                scaled = rawVal * factor
                if (unit == "µg" && scaled >= 1000.0) {
                    scaled /= 1000.0
                    unit = "mg"
                } else if (unit == "mg" && scaled >= 10000.0) {
                    scaled /= 1000.0
                    unit = "g"
                }
            }
        }
        val str = when {
            scaled == 0.0 -> "0"
            scaled >= 1000.0 -> String.format(Locale.US, "%,d", scaled.roundToInt())
            scaled >= 10.0 -> String.format(Locale.US, "%.1f", scaled)
            scaled >= 1.0 -> String.format(Locale.US, "%.2f", scaled)
            scaled >= 0.01 -> String.format(Locale.US, "%.2f", scaled)
            scaled >= 0.001 -> String.format(Locale.US, "%.3f", scaled)
            else -> String.format(Locale.US, "%.1e", scaled)
        }
        return FormattedValue(trimZeros(str), unit)
    }

    private fun trimZeros(s: String): String {
        if (s.contains('e') || s.contains('E') || !s.contains('.')) return s
        return s.trimEnd('0').trimEnd('.')
    }

    fun formatCleanTarget(code: String, rawVal: Double, meta: NutrientMeta?, useKcal: Boolean): String {
        val fmt = formatNutrient(code, rawVal, meta, useKcal)
        val num = fmt.value.replace(",", "").toDoubleOrNull() ?: 0.0
        val str = when {
            num >= 1000.0 -> String.format(Locale.US, "%,d", num.roundToInt())
            num >= 100.0 -> num.roundToInt().toString()
            num >= 10.0 -> trimZeros(String.format(Locale.US, "%.1f", num))
            else -> trimZeros(String.format(Locale.US, "%.2f", num))
        }
        return "$str ${fmt.unit}"
    }

    /**
     * Research-backed personalized calorie & macro calculator:
     * - BMR: Mifflin-St Jeor (Academy of Nutrition and Dietetics gold-standard predictive equation)
     * - Activity: FAO/WHO/UNU & ICMR-NIN DLW-validated PALs (1.40 / 1.55 / 1.72 / 1.90 / 2.10)
     * - Protein: ICMR-NIN 0.83 g/kg (sedentary), 1.2 g/kg (active maintain),
     *            Morton et al. (2018, BJSM) 1.62 g/kg (lean gain), 1.8 g/kg (fat loss lean preservation)
     * - High-BMI Safeguard: For BMI >= 30, uses adjusted reference weight (BMI-25 weight + 25% excess)
     * - Fiber: 14 g per 1,000 kcal (clamped 25–45 g)
     */
    fun computePersonalTargets(body: UserBodyProfile): ResolvedTargets {
        val w = body.weightKg.coerceIn(30.0, 220.0)
        val h = body.heightCm.coerceIn(120, 230)
        val age = body.age.coerceIn(15, 90)
        val isFem = body.sex == "female"
        val validBf = body.bodyFatPct?.takeIf { it.isFinite() && it in 4.0..60.0 }

        // Katch-McArdle when Body Fat % is supplied; Mifflin-St Jeor otherwise
        val lbmKg = validBf?.let { w * (1.0 - it / 100.0) }
        val baseBmr = if (lbmKg != null) {
            370.0 + 21.6 * lbmKg
        } else {
            10.0 * w + 6.25 * h - 5.0 * age + (if (isFem) -161.0 else 5.0)
        }
        val bmr = baseBmr.roundToInt().coerceAtLeast(1000)

        // Calibrated Mifflin-St Jeor / Katch-McArdle activity multipliers (avoids +200-350 kcal sedentary inflation)
        val pal = when (body.activity) {
            "sedentary" -> 1.20
            "light" -> 1.375
            "moderate" -> 1.55
            "active" -> 1.725
            "very_active" -> 1.90
            else -> 1.55
        }
        val tdee = (baseBmr * pal).roundToInt()

        val floorKcal = if (isFem) 1200 else 1500
        val clampedPace = body.paceKgPerWeek.coerceIn(0.15, 0.8)
        // Tissue-specific energy density:
        // - Fat loss (~7,700 kcal/kg = 1,100 kcal/day per kg/wk), capped safely at <=1% BW/wk & <=30% TDEE deficit
        // - Lean gain (~5,600 kcal/kg = 800 kcal/day per kg/wk; Slater 2019 / Helms 2023), capped at +25% TDEE
        val calcKcal = when (body.goal) {
            "lose" -> {
                val maxSafePace = (w * 0.01).coerceAtLeast(0.25)
                val lossDelta = (clampedPace.coerceAtMost(maxSafePace) * 1100.0).roundToInt()
                val safeMin = maxOf(floorKcal, (tdee * 0.70).roundToInt())
                (tdee - lossDelta).coerceAtLeast(safeMin)
            }
            "gain" -> {
                val gainDelta = (clampedPace * 800.0).roundToInt().coerceAtMost((tdee * 0.25).roundToInt())
                tdee + gainDelta
            }
            else -> tdee
        }
        val finalKcal = (body.customKcal ?: calcKcal).coerceIn(1000, 6000)

        val hMeters = h / 100.0
        val bmi = w / (hMeters * hMeters)
        // Lean-calibrated reference weight when BF% is high; otherwise ASPEN Adjusted Body Weight at BMI >= 25
        val refW: Double
        val useAdj: Boolean
        if (validBf != null && lbmKg != null) {
            val highBf = (isFem && validBf > 32.0) || (!isFem && validBf > 25.0)
            if (highBf) {
                refW = (lbmKg / (if (isFem) 0.72 else 0.80)).coerceAtMost(w)
                useAdj = refW < w - 0.5
            } else {
                refW = w
                useAdj = false
            }
        } else {
            useAdj = bmi >= 25.0
            refW = if (useAdj) {
                val w25 = 25.0 * hMeters * hMeters
                w25 + 0.25 * (w - w25)
            } else w
        }

        val baseProtPerKg = when (body.proteinTier) {
            "baseline" -> IfctConstants.activeRules.proteinPerKg
            "active" -> 1.2
            "muscle" -> 1.62
            "cut" -> 2.0
            else -> 1.2
        }
        // Evidence-based +0.2 g/kg lean-mass protection during an energy deficit (Helms / Hector & Phillips)
        val deficitBoost = body.goal == "lose" && (body.proteinTier == "active" || body.proteinTier == "muscle")
        val protPerKg = if (deficitBoost) {
            (baseProtPerKg + 0.20).coerceAtMost(2.2)
        } else baseProtPerKg
        val finalProt = (body.customProteinG?.toDouble() ?: (refW * protPerKg)).coerceIn(35.0, 300.0)

        // User-controlled Carb/Fat split (protein stays anchored to g/kg; endocrine-safe fat floor ~0.55 g/kg)
        val desiredFatPct = body.fatPct.coerceIn(18, 50) / 100.0
        val minFatG = maxOf(28.0, refW * 0.55)
        val targetFatG = maxOf(minFatG, finalKcal * desiredFatPct / 9.0)
        val rawCarbsG = (finalKcal - finalProt * 4.0 - targetFatG * 9.0) / 4.0
        val minCarbsG = 45.0
        val fatG: Double
        val carbsG: Double
        if (rawCarbsG < minCarbsG) {
            carbsG = minCarbsG
            fatG = ((finalKcal - finalProt * 4.0 - carbsG * 4.0) / 9.0).coerceAtLeast(minFatG)
        } else {
            fatG = targetFatG
            carbsG = rawCarbsG
        }
        val fiberG = ((finalKcal / 1000.0) * 14.0).coerceIn(25.0, 45.0)

        val baseProfileKey = when {
            isFem && (body.activity == "sedentary" || body.activity == "light") -> "fem_sed"
            isFem -> "fem_mod"
            body.activity == "sedentary" || body.activity == "light" -> "male_sed"
            else -> "male_mod"
        }
        val goalLabel = when (body.goal) {
            "lose" -> "Fat Loss"
            "gain" -> "Lean Gain"
            else -> "Maintain"
        }
        val summary = "${String.format(Locale.US, "%,d", finalKcal)} kcal, ${finalProt.roundToInt()}g P, $goalLabel"

        return ResolvedTargets(
            kcalTarget = finalKcal,
            proteinG = finalProt,
            carbsG = carbsG,
            fatG = fatG,
            fiberG = fiberG,
            weightKg = refW,
            bmr = bmr,
            tdee = tdee,
            bmi = bmi,
            proteinPerKgUsed = protPerKg,
            usedAdjustedWeight = useAdj,
            usedKatchMcArdle = lbmKg != null,
            deficitProteinBoostApplied = deficitBoost && body.customProteinG == null,
            baseProfileKey = baseProfileKey,
            summaryLabel = summary
        )
    }

    /** Unified target resolver used across Home, Full Day Nutrition, Explore, Gap Engine, and More. */
    fun effectiveTargets(profileKey: String, body: UserBodyProfile = IfctConstants.activeBodyProfile): ResolvedTargets {
        return computePersonalTargets(body)
        val prof = IfctConstants.ICMR_BY_KEY[profileKey] ?: IfctConstants.ICMR_PROFILES.first()
        val r = IfctConstants.activeRules
        val protG = prof.weightKg * r.proteinPerKg
        val fatG = prof.kcalTarget * (r.fatEnergyPct / 100.0) / 9.0
        val carbsG = ((prof.kcalTarget - protG * 4.0 - fatG * 9.0) / 4.0).coerceAtLeast(r.carbsG)
        val fibG = prof.rda["fibtg"] ?: 30.0
        return ResolvedTargets(
            kcalTarget = prof.kcalTarget,
            proteinG = protG,
            carbsG = carbsG,
            fatG = fatG,
            fiberG = fibG,
            weightKg = prof.weightKg,
            bmr = (prof.kcalTarget * 0.68).roundToInt(),
            tdee = prof.kcalTarget,
            bmi = 22.0,
            proteinPerKgUsed = r.proteinPerKg,
            usedAdjustedWeight = false,
            baseProfileKey = prof.key,
            summaryLabel = prof.title
        )
    }

    /** Effective Niacin Equivalents (NE): preformed niacin + tryptophan / 60 (FAO/WHO & ICMR-NIN). */
    fun effectiveNiacinGrams(niaG: Double, trpG: Double): Double =
        niaG + (trpG.coerceAtLeast(0.0) / 60.0)

    /**
     * Miller et al. (2007) / Hambidge et al. (2010) Trivariate Physiological Model of Zinc Absorption.
     * Inputs in grams; returns Total Absorbed Zinc (TAZ) in mg/day.
     * Constants (adult human intestine): AMAX = 0.091, KR = 0.033, KP = 0.680 (mmol/day).
     */
    fun computeAbsorbedZincMg(znG: Double, phytG: Double): Double {
        if (znG <= 0.0) return 0.0
        val tdz = (znG * 1000.0) / MW_ZINC
        val tdp = (phytG.coerceAtLeast(0.0) * 1000.0) / MW_PHYTATE
        val amax = 0.091
        val kr = 0.033
        val kp = 0.680
        val term = amax + tdz + kr * (1.0 + tdp / kp)
        val disc = (term * term - 4.0 * amax * tdz).coerceAtLeast(0.0)
        val tazMmol = 0.5 * (term - sqrt(disc))
        return (tazMmol * MW_ZINC).coerceAtLeast(0.0)
    }

    fun getRdaInfo(
        code: String,
        rawVal: Double,
        meta: NutrientMeta?,
        profileKey: String,
        useKcal: Boolean,
        trpVal: Double = 0.0
    ): RdaInfo? {
        val t = effectiveTargets(profileKey)
        val prof = IfctConstants.ICMR_BY_KEY[t.baseProfileKey] ?: IfctConstants.ICMR_PROFILES.first()
        var target = when (code) {
            "enerc" -> t.kcalTarget * 4.184
            "protcnt" -> t.proteinG
            "choavldf" -> t.carbsG
            "fatce" -> t.fatG
            "fibtg" -> t.fiberG
            // IOM / WHO-FAO paired amino acid DRIs split evenly (Met+Cys = 19 mg/kg; Phe+Tyr = 33 mg/kg)
            "met", "cys" -> 0.0095 * t.weightKg
            "phe", "tyr" -> 0.0165 * t.weightKg
            else -> IfctConstants.rdaTargetFor(code, t.baseProfileKey)
        }
        if (target == null && meta?.rdaMale != null) {
            target = if (meta.rdaMale < 0.0) abs(meta.rdaMale) * t.weightKg else meta.rdaMale
        }
        // Evidence-based age-adjusted micronutrient RDAs when Personal profile is active
        val bp = IfctConstants.activeBodyProfile
        if (bp.usePersonal && target != null) {
            val isFem = bp.sex == "female"
            target = when (code) {
                "fe" -> if (isFem && bp.age >= 51) 0.008 else target
                "ca" -> if ((isFem && bp.age >= 51) || (!isFem && bp.age >= 71)) maxOf(target, 1.2) else target
                "vitd" -> if (bp.age >= 71) maxOf(target, 0.000020) else target
                "vitb6c" -> if (bp.age >= 51) maxOf(target, if (isFem) 0.0015 else 0.0017) else target
                else -> target
            }
        }
        // Vitamin A UL applies ONLY to preformed Retinol (retol); Folate & Niacin ULs apply ONLY to synthetic/supplemental forms (never natural whole foods)!
        val ul = if (code in IfctConstants.WHOLE_FOOD_UL_EXEMPT) {
            null
        } else {
            IfctConstants.activeRules.upperLimitsGrams[code] ?: meta?.upperLimit
        }
        if (target == null && ul == null) return null

        var pct: Double? = null
        var pctStr = ""
        var targetStr = ""
        // Use Niacin Equivalents (preformed niacin + Trp/60) for RDA %, keeping raw preformed niacin for UL safety
        val effectiveVal = if (code == "nia" && trpVal > 0.0) effectiveNiacinGrams(rawVal, trpVal) else rawVal
        if (target != null && target > 0.0) {
            pct = (effectiveVal / target) * 100.0
            pctStr = when {
                pct >= 1.0 -> "${pct.roundToInt()}%"
                pct > 0.0 -> String.format(Locale.US, "%.1f%%", pct)
                else -> "0%"
            }
            targetStr = formatCleanTarget(code, target, meta, useKcal)
        }

        var ulStr: String? = null
        var overUl = false
        var nearUl = false
        if (ul != null && ul > 0.0) {
            ulStr = formatCleanTarget(code, ul, meta, useKcal)
            overUl = rawVal > ul
            nearUl = !overUl && rawVal >= ul * 0.8
        }
        return RdaInfo(pct, pctStr, targetStr, ulStr, overUl, nearUl, target)
    }

    fun parseLanguages(langStr: String): List<RegionalName> {
        if (langStr.isBlank()) return emptyList()
        val regex = Regex("""^([A-Za-z]+\.)\s*(.+)$""")
        return langStr.trimEnd('.').split(';').map { it.trim() }.filter { it.isNotEmpty() }.map { part ->
            val m = regex.matchEntire(part)
            if (m != null) RegionalName(IfctConstants.LANG_ABBR[m.groupValues[1]] ?: m.groupValues[1], m.groupValues[2])
            else RegionalName("Local", part)
        }.sortedBy { if (it.language == "Hindi") 0 else 1 }
    }

    // Molecular weights (g/mol) for exact biochemical molar ratio calculations
    private const val MW_PHYTATE = 660.04
    private const val MW_IRON = 55.845
    private const val MW_ZINC = 65.38
    private const val MW_VITC = 176.12

    private fun currentFaoPattern(): List<Triple<String, String, Double>> {
        val r = IfctConstants.activeRules
        return listOf(
            Triple("his", "Histidine", r.faoHis),
            Triple("ile", "Isoleucine", r.faoIle),
            Triple("leu", "Leucine", r.faoLeu),
            Triple("lys", "Lysine", r.faoLys),
            Triple("saa", "Met+Cys", r.faoSaa),
            Triple("aaa", "Phe+Tyr", r.faoAaa),
            Triple("thr", "Threonine", r.faoThr),
            Triple("trp", "Tryptophan", r.faoTrp),
            Triple("val", "Valine", r.faoVal)
        )
    }

    /**
     * Computes FAO 2013 Amino Acid Score (AAS %) & limiting amino acid.
     * Combines SAA (Met + Cys) and AAA (Phe + Tyr) per FAO/WHO/UNU guidelines.
     * Returns Pair(aasPercent, limitingCodeOrLabel) or null if EAA data is unavailable.
     */
    private fun computeFaoAminoAcidScore(getVal: (String) -> Double): Triple<Int, String, String>? {
        val totalProt = getVal("protcnt")
        if (totalProt <= 0.5) return null

        val vals = mapOf(
            "his" to getVal("his"),
            "ile" to getVal("ile"),
            "leu" to getVal("leu"),
            "lys" to getVal("lys"),
            "saa" to (getVal("met") + getVal("cys")),
            "aaa" to (getVal("phe") + getVal("tyr")),
            "thr" to getVal("thr"),
            "trp" to getVal("trp"),
            "val" to getVal("val")
        )
        val eaaSum = vals.values.sum()
        if (eaaSum <= 0.01) return null

        // If mixed with packaged/INDB foods lacking EAA profiles, normalize to the EAA-profiled protein fraction
        val effectiveProt = if (eaaSum / totalProt < 0.22) (eaaSum / 0.42).coerceAtLeast(0.5) else totalProt

        var minRatio = Double.POSITIVE_INFINITY
        var limitingCode = ""
        var limitingLabel = ""
        for ((code, label, refMgPerG) in currentFaoPattern()) {
            val mgPerG = ((vals[code] ?: 0.0) * 1000.0) / effectiveProt
            val ratio = (mgPerG / refMgPerG) * 100.0
            if (ratio < minRatio) {
                minRatio = ratio
                limitingCode = if (code == "saa") "met" else if (code == "aaa") "phe" else code
                limitingLabel = label
            }
        }
        if (minRatio.isInfinite()) return null
        return Triple(minRatio.roundToInt().coerceAtMost(150), limitingCode, limitingLabel)
    }

    fun computeRatios(
        nutrientsByCode: Map<String, NutrientMeta>,
        profileKey: String,
        useKcal: Boolean,
        isWholeDay: Boolean = true,
        getVal: (String) -> Double
    ): List<RatioCardData> {
        fun fmtRatio(r: Double): String =
            if (r >= 10.0) "${r.roundToInt()} : 1" else "${String.format(Locale.US, "%.1f", r)} : 1"

        val ratios = mutableListOf<RatioCardData>()
        val totalProt = getVal("protcnt")
        val availCarb = getVal("choavldf")
        val fiber = getVal("fibtg")
        val totalCarb = availCarb + fiber
        val fat = getVal("fatce")
        val enercKj = getVal("enerc")
        val kcal = if (enercKj > 0.0) enercKj / 4.184 else (totalProt * 4.0 + availCarb * 4.0 + fat * 9.0)

        // 1. Protein Quality (FAO/WHO Adult Amino Acid Score)
        val aas = computeFaoAminoAcidScore(getVal)
        val minProtForAas = if (isWholeDay) 5.0 else 2.0
        if (totalProt >= minProtForAas && aas != null) {
            val eaaVal = "${aas.first}%"
            val lim = aas.third
            val (eaaSub, eaaTone, eaaGuidance) = when {
                aas.first >= 100 -> Triple(
                    "Complete (FAO)",
                    RatioTone.GOOD,
                    "Every essential amino acid is covered at or above what your body needs for muscle repair—no pairing needed."
                )
                aas.first >= 75 -> {
                    val pairTip = when {
                        lim.contains("Lys", ignoreCase = true) -> "Pair with lysine-rich foods such as lentils, soy, dairy, eggs, or meat across the day."
                        lim.contains("Met", ignoreCase = true) || lim.contains("Cys", ignoreCase = true) -> "Pair with grains, rice, seeds, eggs, or dairy to top up sulfur amino acids."
                        else -> "Combine with a second protein source across your meals to round out $lim."
                    }
                    Triple("Good, low $lim", RatioTone.NEUTRAL, pairTip)
                }
                else -> {
                    val pairTip = when {
                        lim.contains("Lys", ignoreCase = true) -> "Typical of cereal grains. Pair with legumes (dal, chickpeas, soy), dairy, or eggs to complete the profile."
                        lim.contains("Met", ignoreCase = true) || lim.contains("Cys", ignoreCase = true) -> "Typical of legumes. Pair with rice, roti, oats, or sesame/pumpkin seeds to balance sulfur amino acids."
                        else -> "$lim is the bottleneck here. Combining diverse protein sources over the day easily compensates."
                    }
                    Triple("Limiting: $lim", RatioTone.WARN, pairTip)
                }
            }
            val eaaVals = mapOf(
                "his" to getVal("his"),
                "ile" to getVal("ile"),
                "leu" to getVal("leu"),
                "lys" to getVal("lys"),
                "saa" to (getVal("met") + getVal("cys")),
                "aaa" to (getVal("phe") + getVal("tyr")),
                "thr" to getVal("thr"),
                "trp" to getVal("trp"),
                "val" to getVal("val")
            )
            val eaaSumVal = eaaVals.values.sum()
            val effProtForBars = if (eaaSumVal / totalProt < 0.22) (eaaSumVal / 0.42).coerceAtLeast(0.5) else totalProt
            val eaaBars = currentFaoPattern().map { (code, label, refMgPerG) ->
                val mgPerG = ((eaaVals[code] ?: 0.0) * 1000.0) / effProtForBars
                val pctVal = ((mgPerG / refMgPerG) * 100.0).roundToInt().coerceIn(0, 250)
                InsightBarItem(
                    label = label,
                    valueText = "${mgPerG.roundToInt()} / ${refMgPerG.roundToInt()} mg/g",
                    pct = pctVal,
                    isLimiting = label == lim
                )
            }.sortedBy { it.pct }
            val totalLeuG = getVal("leu")
            val leuNote = if (totalLeuG > 0.05) {
                val leuStr = String.format(Locale.US, "%.1f", totalLeuG)
                if (isWholeDay) {
                    "Total Leucine: ${leuStr}g today (muscle synthesis trigger is ~2.5–3.0g per meal)."
                } else {
                    "Leucine: ${leuStr}g in this serving (muscle synthesis trigger is ~2.5–3.0g per meal)."
                }
            } else ""
            ratios.add(
                RatioCardData(
                    label = "Protein Quality (AAS)",
                    value = eaaVal,
                    subtitle = eaaSub,
                    tone = eaaTone,
                    detail = "Your score equals the lowest of the 9 essential amino acids (mg per g of protein) vs. the FAO/WHO 2013 adult benchmark—that bottleneck sets how much protein your body can build with. Note: AAS is a chemical score and doesn't adjust for digestibility (DIAAS), which is typically ~70–85% for whole plant proteins (higher when soaked/cooked) vs. ~95–100% for dairy and eggs.",
                    benchmark = "≥ 100% complete",
                    guidance = eaaGuidance,
                    source = "FAO/WHO/UNU Expert Consultation (2013)",
                    scale = RatioScale(
                        markerFraction = (aas.first / 120f).coerceIn(0.03f, 0.97f),
                        segments = listOf(0.625f to RatioTone.WARN, 0.208f to RatioTone.NEUTRAL, 0.167f to RatioTone.GOOD),
                        ticks = listOf("0%", "75%", "100%", "120%+")
                    ),
                    breakdownTitle = "ESSENTIAL AMINO ACIDS (MG / G PROTEIN)",
                    breakdownBars = eaaBars,
                    breakdownNote = leuNote
                )
            )
        }

        // 2. Single-Food Protein Density
        if (!isWholeDay && kcal >= 20.0 && totalProt >= 2.0) {
            val protPer100Kcal = (totalProt / kcal) * 100.0
            val protKcalPct = ((totalProt * 4.0) / kcal * 100.0).roundToInt().coerceIn(1, 100)
            val pPer100Str = String.format(Locale.US, "%.1f", protPer100Kcal)
            val (pdSub, pdTone, pdGuidance) = when {
                protKcalPct >= 30 -> Triple(
                    "High (${pPer100Str}g / 100 kcal)",
                    RatioTone.GOOD,
                    "Efficient protein anchor — helps you hit daily protein targets without pushing total calories up."
                )
                protKcalPct >= 15 -> Triple(
                    "Solid (${pPer100Str}g / 100 kcal)",
                    RatioTone.NEUTRAL,
                    "Meaningful protein contributor alongside its carbs or fats. Works well as part of a balanced meal."
                )
                else -> Triple(
                    "Light (${pPer100Str}g / 100 kcal)",
                    RatioTone.NEUTRAL,
                    "Primarily an energy source (carbs or fat). Pair with a dedicated protein food if building a high-protein meal."
                )
            }
            ratios.add(
                RatioCardData(
                    label = "Protein Density",
                    value = "$protKcalPct% kcal",
                    subtitle = pdSub,
                    tone = pdTone,
                    detail = "Protein-to-energy efficiency: $pPer100Str g of protein per 100 kcal ($protKcalPct% of total energy). Foods ≥25–30% protein calories make hitting 1.6–2.0 g/kg protein realistic in a deficit or lean bulk without crowding out essential fats and micronutrients.",
                    benchmark = "≥ 25% kcal (≥ 6g / 100 kcal)",
                    guidance = pdGuidance,
                    source = "Clinical Dietetics / Sports Nutrition Reference",
                    scale = RatioScale(
                        markerFraction = (protKcalPct / 60f).coerceIn(0.03f, 0.97f),
                        segments = listOf(0.50f to RatioTone.NEUTRAL, 0.50f to RatioTone.GOOD),
                        ticks = listOf("0%", "30%", "60%+")
                    )
                )
            )
        }

        // 3. Carb : Fiber Ratio (Single-food only — Mozaffarian / AHA per-food carbohydrate quality benchmark)
        if (!isWholeDay && totalCarb >= 5.0) {
            if (fiber > 0.1) {
                val cfRatio = totalCarb / fiber
                val (cfSub, cfTone, cfGuidance) = when {
                    cfRatio <= 5.0 -> Triple(
                        "Fiber-rich",
                        RatioTone.GOOD,
                        "Very high fiber per gram of carbohydrate — supports slower glycemic response, satiety, and gut microbiome diversity."
                    )
                    cfRatio <= 10.0 -> Triple(
                        "Whole-food range",
                        RatioTone.GOOD,
                        "Solid whole-food balance (≤10:1)—enough fiber to slow digestion and keep energy steady."
                    )
                    cfRatio <= 15.0 -> Triple(
                        "Moderate fiber",
                        RatioTone.NEUTRAL,
                        "Moderate fiber density. Pairing with vegetables, legumes, or seeds helps slow glucose absorption."
                    )
                    else -> Triple(
                        "Low fiber",
                        RatioTone.WARN,
                        "Mostly refined or low-fiber carbohydrate. Pair with fiber-rich vegetables, dal, or protein to blunt glucose spikes."
                    )
                }
                ratios.add(
                    RatioCardData(
                        label = "Carb : Fiber",
                        value = fmtRatio(cfRatio),
                        subtitle = cfSub,
                        tone = cfTone,
                        detail = "Total carbohydrates (available carbs + fiber) divided by dietary fiber. Intact cell-wall fiber slows gastric emptying, blunts post-meal glucose and insulin spikes, and ferments into beneficial short-chain fatty acids (butyrate). Aim for ≤10:1 across daily staples; lower-fiber carbs are still useful specifically around hard training.",
                        benchmark = "≤ 10 : 1 whole food (≤ 5 : 1 rich)",
                        guidance = cfGuidance,
                        source = "Mozaffarian et al. (2013) / American Heart Association",
                        scale = RatioScale(
                            markerFraction = (cfRatio.toFloat() / 20f).coerceIn(0.03f, 0.97f),
                            segments = listOf(0.50f to RatioTone.GOOD, 0.25f to RatioTone.NEUTRAL, 0.25f to RatioTone.WARN),
                            ticks = listOf("0", "5:1", "10:1", "15:1", "20+")
                        )
                    )
                )
            } else if (!isWholeDay && availCarb >= 10.0) {
                ratios.add(
                    RatioCardData(
                        label = "Carb : Fiber",
                        value = "No fiber",
                        subtitle = "Refined carbs",
                        tone = RatioTone.WARN,
                        detail = "Supplies ${availCarb.roundToInt()} g of available carbohydrates with virtually no dietary fiber to slow digestion.",
                        benchmark = "≤ 10 : 1 whole food",
                        guidance = "Best paired with protein, healthy fat, or high-fiber vegetables — or swapped for a whole-grain alternative when not fueling a workout.",
                        source = "Mozaffarian et al. (2013) / American Heart Association",
                        scale = RatioScale(
                            markerFraction = 0.96f,
                            segments = listOf(0.50f to RatioTone.GOOD, 0.25f to RatioTone.NEUTRAL, 0.25f to RatioTone.WARN),
                            ticks = listOf("0", "5:1", "10:1", "15:1", "20+")
                        )
                    )
                )
            }
        }

        // 4A. Phytate : Iron Molar Ratio (Single-Food only — per-meal Vit C pairing is handled in computeMealMicroNote)
        val phyt = getVal("phytac")
        val fe = getVal("fe")
        if (!isWholeDay && phyt > 0.0 && fe >= 0.0005) {
            val phyFeMolar = (phyt / MW_PHYTATE) / (fe / MW_IRON)
            val pfVal = fmtRatio(phyFeMolar)
            val (pfSub, pfTone, pfGuidance) = when {
                phyFeMolar < 1.0 -> Triple(
                    "Good uptake",
                    RatioTone.GOOD,
                    "Minimal phytate interference — non-heme iron in this food is well available."
                )
                phyFeMolar <= 6.0 -> Triple(
                    "Pair with Vit C",
                    RatioTone.NEUTRAL,
                    "Moderate phytate binding. Pairing with Vitamin C (lemon, amla, bell pepper, guava) in the same meal noticeably boosts iron absorption."
                )
                else -> Triple(
                    "High inhibition",
                    RatioTone.WARN,
                    "Strong phytate inhibition of non-heme iron. Pair with 25–50 mg Vitamin C in the same meal (2:1–4:1 Vit C:Fe molar ratio), or soak, sprout, or ferment."
                )
            }
            ratios.add(
                RatioCardData(
                    label = "Phytate : Iron",
                    value = pfVal,
                    subtitle = pfSub,
                    tone = pfTone,
                    detail = "Molar ratio of phytic acid (IP6) to iron. IP6 chelates non-heme Fe³⁺ into insoluble complexes at duodenal pH, cutting absorption sharply above 1:1 (and strongly above 6:1). Because chelation happens inside the meal itself, co-ingesting Vitamin C (2:1–4:1 Vit C:Fe molar ratio) reduces Fe³⁺ to soluble Fe²⁺ and lifts uptake 2–3×.",
                    benchmark = "< 1 : 1 optimal (pair Vit C if > 1 : 1)",
                    guidance = pfGuidance,
                    source = "Hurrell & Egli (AJCN, 2010) / EFSA",
                    scale = RatioScale(
                        markerFraction = (phyFeMolar.toFloat() / 12f).coerceIn(0.03f, 0.97f),
                        segments = listOf(0.083f to RatioTone.GOOD, 0.417f to RatioTone.NEUTRAL, 0.50f to RatioTone.WARN),
                        ticks = listOf("0", "6:1", "12+")
                    )
                )
            )
        }

        // 4B. Phytate : Zinc Molar Ratio & Miller Trivariate Absorbed Zinc
        val zn = getVal("zn")
        if (phyt > 0.0 && zn > 0.0) {
            val phyZnMolar = (phyt / MW_PHYTATE) / (zn / MW_ZINC)
            val pzVal = fmtRatio(phyZnMolar)
            val tazMg = computeAbsorbedZincMg(zn, phyt)
            val znMg = zn * 1000.0
            val absPct = if (znMg > 0.0) ((tazMg / znMg) * 100.0).roundToInt().coerceIn(1, 99) else 0
            val (pzTone, pzGuidance) = when {
                phyZnMolar < IfctConstants.activeRules.phyZnModerate -> RatioTone.GOOD to
                    "Low phytate interference — your body can absorb a high fraction of this zinc."
                phyZnMolar <= IfctConstants.activeRules.phyZnLow -> RatioTone.NEUTRAL to
                    "Normal for a grain-and-dal diet—your body absorbs roughly ~30% of the zinc. Soaking dals, fermented batters (idli/dosa), or adding curd/eggs lifts absorption higher."
                else -> RatioTone.WARN to
                    "High phytates are holding onto most of this zinc (~15% absorbed). Soaking or sprouting dals, eating fermented foods (idli/dosa/curd), or adding eggs/dairy noticeably increases how much you absorb."
            }
            val pzNote = if (znMg >= 0.5) {
                "~${String.format(Locale.US, "%.1f", tazMg)} mg absorbed ($absPct%)"
            } else when {
                phyZnMolar < IfctConstants.activeRules.phyZnModerate -> "High Zn absorption"
                phyZnMolar <= IfctConstants.activeRules.phyZnLow -> "Moderate (~30%)"
                else -> "Low Zn absorption"
            }
            ratios.add(
                RatioCardData(
                    label = "Phytate : Zinc",
                    value = pzVal,
                    subtitle = pzNote,
                    tone = pzTone,
                    detail = "Zinc absorption is saturable and inhibited by phytic acid (IP6) in the small intestine (<5:1 ≈ 40–50% uptake; 5–15:1 ≈ 30%; >15:1 ≈ 15%). Estimated absorbed zinc uses the EFSA/Miller trivariate saturation model. Soaking, sprouting, or fermenting activates natural phytase that breaks IP6 down into lower forms (IP4/IP3) that no longer bind zinc.",
                    benchmark = "< 5 : 1 high, 5–15 : 1 moderate",
                    guidance = pzGuidance,
                    source = "EFSA (2014) / IZiNCG / Miller et al. (2007)",
                    scale = RatioScale(
                        markerFraction = (phyZnMolar.toFloat() / 25f).coerceIn(0.03f, 0.97f),
                        segments = listOf(0.20f to RatioTone.GOOD, 0.40f to RatioTone.NEUTRAL, 0.40f to RatioTone.WARN),
                        ticks = listOf("0", "5:1", "15:1", "25+")
                    )
                )
            )
        }

        // 5. Direct Long-Chain Omega-3 (EPA + DHA)
        val o6 = getVal("facn6").takeIf { it > 0.0 } ?: getVal("f18d2cn6")
        val o3 = getVal("facn3").takeIf { it > 0.0 } ?: getVal("f18d3n3")
        val epaDhaMg = (getVal("f20d5n3") + getVal("f22d6n3")) * 1000.0
        val showEpaDha = if (isWholeDay) (epaDhaMg >= 1.0 || o3 > 0.0) else (epaDhaMg >= 10.0)
        if (showEpaDha) {
            val edVal = if (epaDhaMg >= 1.0) "${String.format(Locale.US, "%,d", epaDhaMg.roundToInt())} mg" else "0 mg"
            val (edNote, edTone, edGuidance) = when {
                epaDhaMg >= 250.0 -> Triple(
                    "Direct ω-3 met",
                    RatioTone.GOOD,
                    "Meets the established ≥250 mg/day preformed EPA + DHA recommendation for cardiovascular and brain health."
                )
                epaDhaMg >= 1.0 -> Triple(
                    "Target ≥250 mg",
                    RatioTone.NEUTRAL,
                    "Contributes preformed marine omega-3. Two servings of oily fish per week (or a daily fish/microalgae oil supplement) easily averages ≥250 mg/day."
                )
                else -> Triple(
                    "Plant ALA only",
                    RatioTone.WARN,
                    "Today's omega-3 came only from plant ALA (flax, chia, walnuts, soy). If you don't eat oily fish 2×/week, consider a microalgae DHA/EPA supplement."
                )
            }
            ratios.add(
                RatioCardData(
                    label = "Direct EPA + DHA",
                    value = edVal,
                    subtitle = edNote,
                    tone = edTone,
                    detail = "Preformed long-chain omega-3s (EPA & DHA) incorporate directly into cardiac, retinal, and neuronal membranes and resolve inflammation. Human conversion of plant ALA via delta-6/delta-5 desaturase is tightly bottlenecked (~5–8% to EPA, <1–4% to DHA, and lower when omega-6 is high), so oily fish 2×/wk or microalgae oil is the reliable route.",
                    benchmark = "≥ 250 mg / day",
                    guidance = edGuidance,
                    source = "FAO/WHO (2010) / EFSA (2010) / ICMR-NIN (2024)",
                    scale = RatioScale(
                        markerFraction = (epaDhaMg.toFloat() / 500f).coerceIn(0.03f, 0.97f),
                        segments = listOf(0.10f to RatioTone.WARN, 0.40f to RatioTone.NEUTRAL, 0.50f to RatioTone.GOOD),
                        ticks = listOf("0", "250 mg", "500+")
                    )
                )
            )
        }

        // 6. Omega-6 : Omega-3 Ratio
        val pufaMeaningful = isWholeDay || (o6 + o3) >= 3.0
        if (pufaMeaningful && o3 > 0.0 && o6 > 0.0) {
            val ratio = o6 / o3
            val (oNote, oTone, oGuidance) = when {
                ratio <= 4.0 -> Triple(
                    "Optimal",
                    RatioTone.GOOD,
                    "Strong omega-3 balance that supports efficient ALA conversion without excess competition from omega-6."
                )
                ratio <= 10.0 -> Triple(
                    "Moderate",
                    RatioTone.NEUTRAL,
                    "Within the ICMR-NIN recommended 5:1–10:1 window. Adding flaxseed, chia, walnuts, mustard oil, or fatty fish pulls it closer to ≤4:1."
                )
                else -> Triple(
                    "High ω-6",
                    RatioTone.WARN,
                    "Omega-6 is far higher than omega-3 here. Focus on boosting omega-3 intake (flax, chia, walnuts, oily fish) and moderating refined seed oils like sunflower or corn oil."
                )
            }
            ratios.add(
                RatioCardData(
                    label = "Omega-6 : Omega-3",
                    value = fmtRatio(ratio),
                    subtitle = oNote,
                    tone = oTone,
                    detail = "Linoleic acid (omega-6) and ALA (omega-3) compete for the same delta-6 desaturase enzyme—very high ratios (>10:1) suppress plant ALA conversion to EPA/DHA. Modern AHA and ICMR-NIN consensus notes that whole-food omega-6 is not inherently harmful; the practical lever is raising absolute omega-3 intake rather than fearing nuts or seeds.",
                    benchmark = "≤ 4 : 1 optimal (5–10 : 1 acceptable)",
                    guidance = oGuidance,
                    source = "ICMR-NIN (2024) / Simopoulos / AHA",
                    scale = RatioScale(
                        markerFraction = (ratio.toFloat() / 16f).coerceIn(0.03f, 0.97f),
                        segments = listOf(0.25f to RatioTone.GOOD, 0.375f to RatioTone.NEUTRAL, 0.375f to RatioTone.WARN),
                        ticks = listOf("0", "4:1", "10:1", "16+")
                    )
                )
            )
        } else if (pufaMeaningful && o3 >= 0.1) {
            ratios.add(
                RatioCardData(
                    label = "Omega-6 : Omega-3",
                    value = "ω-3 Rich",
                    subtitle = "High ω-3 share",
                    tone = RatioTone.GOOD,
                    detail = "Provides omega-3 fatty acids with minimal competing omega-6.",
                    benchmark = "≤ 4 : 1 optimal",
                    guidance = "Helps balance omega-6 from other meals across the day.",
                    source = "ICMR-NIN (2024) / FAO/WHO",
                    scale = RatioScale(
                        markerFraction = 0.06f,
                        segments = listOf(0.25f to RatioTone.GOOD, 0.375f to RatioTone.NEUTRAL, 0.375f to RatioTone.WARN),
                        ticks = listOf("0", "4:1", "10:1", "16+")
                    )
                )
            )
        }

        // 7. Potassium : Sodium Ratio
        val k = getVal("k"); val na = getVal("na")
        val kNaMeaningful = isWholeDay
        if (kNaMeaningful && k > 0.0 && na > 0.0) {
            val ratio = k / na
            val (kNote, kTone, kGuidance) = when {
                ratio >= 2.0 -> Triple(
                    "Heart-friendly",
                    RatioTone.GOOD,
                    "Meets the cardiovascular target — high potassium relative to sodium supports healthy blood pressure and vascular function."
                )
                ratio >= 1.0 -> Triple(
                    "Target ≥2:1",
                    RatioTone.NEUTRAL,
                    "Close to 1:1. Adding potassium-rich whole foods (dal, spinach, banana, potato, curd) or trimming extra salt moves it above 2:1."
                )
                else -> Triple(
                    "Sodium-heavy",
                    RatioTone.WARN,
                    "Sodium outweighs potassium here. Balance the rest of the day with potassium-rich vegetables, legumes, and fruits — and watch added table salt."
                )
            }
            ratios.add(
                RatioCardData(
                    label = "Potassium : Sodium",
                    value = fmtRatio(ratio),
                    subtitle = kNote,
                    tone = kTone,
                    detail = "Potassium down-regulates the renal Na⁺-Cl⁻ cotransporter to increase urinary sodium excretion and promotes endothelial vasodilation. Large cohort and WHO analyses show the K:Na ratio (target ≥2:1 by weight) predicts blood pressure and cardiovascular risk more strongly than sodium restriction alone.",
                    benchmark = "≥ 2 : 1 by weight (WHO ≈ 1.75 : 1)",
                    guidance = kGuidance,
                    source = "WHO Sodium & Potassium Guidelines (2012)",
                    scale = RatioScale(
                        markerFraction = (ratio.toFloat() / 4f).coerceIn(0.03f, 0.97f),
                        segments = listOf(0.25f to RatioTone.WARN, 0.25f to RatioTone.NEUTRAL, 0.50f to RatioTone.GOOD),
                        ticks = listOf("0", "1:1", "2:1", "4:1+")
                    )
                )
            )
        } else if (kNaMeaningful && k >= 0.20 && na <= 0.0) {
            ratios.add(
                RatioCardData(
                    label = "Potassium : Sodium",
                    value = "No Na",
                    subtitle = "Heart-friendly",
                    tone = RatioTone.GOOD,
                    detail = "Supplies meaningful potassium with negligible intrinsic sodium.",
                    benchmark = "≥ 2 : 1 by weight",
                    guidance = "Helps offset higher-sodium items eaten elsewhere in the day (keep in mind table salt added during cooking).",
                    source = "WHO Sodium & Potassium Guidelines (2012)",
                    scale = RatioScale(
                        markerFraction = 0.95f,
                        segments = listOf(0.25f to RatioTone.WARN, 0.25f to RatioTone.NEUTRAL, 0.50f to RatioTone.GOOD),
                        ticks = listOf("0", "1:1", "2:1", "4:1+")
                    )
                )
            )
        }

        // 8. Whole-Day High-Zinc Guard (Zinc : Copper) — only surfaced when zinc is genuinely high (>= 20 mg/day & > 15:1)
        if (isWholeDay) {
            val cu = getVal("cu")
            if (zn >= 0.020 && cu > 0.0 && (zn / cu) > 15.0) {
                val ratio = zn / cu
                ratios.add(
                    RatioCardData(
                        label = "Zinc : Copper",
                        value = fmtRatio(ratio),
                        subtitle = "Zn-heavy",
                        tone = RatioTone.WARN,
                        detail = "Chronically high zinc intake stimulates intestinal metallothionein, which binds copper and can reduce copper absorption over time.",
                        benchmark = "8 : 1 to 15 : 1 (whole day)",
                        guidance = "Daily zinc is elevated relative to copper. Mainly watch out if taking zinc supplements (>40 mg/day chronically); nuts, seeds, legumes, and dark chocolate supply copper.",
                        source = "NIH Office of Dietary Supplements / EFSA",
                        scale = RatioScale(
                            markerFraction = (ratio.toFloat() / 24f).coerceIn(0.03f, 0.97f),
                            segments = listOf(0.333f to RatioTone.NEUTRAL, 0.292f to RatioTone.GOOD, 0.375f to RatioTone.WARN),
                            ticks = listOf("0", "8:1", "15:1", "24+")
                        )
                    )
                )
            }
        }

        return ratios
    }

    /**
     * Research-Grade Clinical & Bioavailability Insights Engine:
     * - Preformed Retinol & Micronutrient UL Alerts (ICMR-NIN / IOM)
     * - Hurrell & Egli Phytate:Iron & Ascorbic Acid:Iron (2:1 / 4:1) Molar Ratios with exact missing Vit C mg
     * - EFSA / WHO / IZiNCG Phytate:Zinc (>15:1) Molar Ratio
     * - ICMR-NIN 2024 Saturated Fat Quality Guardrail (<7% kcal)
     * - Oxalate Calcium Binding, Fat-Soluble Vitamin Absorption, and Vitamin D–Calcium Synergy
     */
    /** Computes a single crisp per-meal bioavailability micro-note for the Home meal section (or null if clean). */
    fun computeMealMicroNote(
        mealEntries: List<ThaliEntry>,
        foodsByCode: Map<String, FoodItem>,
        dailyFePct: Double = 0.0
    ): String? {
        if (mealEntries.isEmpty()) return null
        var phytG = 0.0; var feG = 0.0; var vitcG = 0.0; var polyphG = 0.0; var caG = 0.0
        for (e in mealEntries) {
            val f = foodsByCode[e.code] ?: continue
            val m = e.grams / 100.0
            phytG += (f.values["phytac"] ?: 0.0) * m
            feG += (f.values["fe"] ?: 0.0) * m
            vitcG += (f.values["vitc"] ?: 0.0) * m
            polyphG += (f.values["polyph"] ?: 0.0) * m
            caG += (f.values["ca"] ?: 0.0) * m
        }
        val r = IfctConstants.activeRules
        val vitcFe = if (feG > 0.0) (vitcG / MW_VITC) / (feG / MW_IRON) else 0.0
        if (phytG > 0.0 && feG >= 0.0025) {
            val phyFe = (phytG / MW_PHYTATE) / (feG / MW_IRON)
            val target = if (phyFe > r.phyFeHigh) r.vitcFeHighTarget else r.vitcFeTarget
            if (phyFe > r.phyFeAlert && vitcFe < target) {
                val rawNeedMg = (target * (feG / MW_IRON) * MW_VITC - vitcG) * 1000.0
                if (rawNeedMg >= 5.0) {
                    val needMg = rawNeedMg.roundToInt()
                    val haveMg = (vitcG * 1000.0).roundToInt()
                    return if (haveMg >= 5) {
                        "~${haveMg} mg Vit C logged — add ~${needMg} mg for iron (Phy:Fe ~${String.format(Locale.US, "%.1f", phyFe)}:1)"
                    } else {
                        "Add ~${needMg} mg Vit C (lemon/amla) for iron (Phy:Fe ~${String.format(Locale.US, "%.1f", phyFe)}:1)"
                    }
                }
            }
        }
        if (feG >= 0.003 && polyphG >= 0.12 && vitcFe < r.vitcFeTarget) {
            return "Polyphenols can blunt iron uptake — add Vit C or space tea/coffee 1 hr"
        }
        if (dailyFePct < 100.0 && feG >= 0.0035 && caG >= 0.35) {
            return "High calcium with iron — space dairy 1–2 hrs if low on iron"
        }
        return null
    }

    private fun isCerealOrMilletFood(food: FoodItem): Boolean {
        if (food.code.startsWith("A")) return true
        val g = food.groupName.lowercase(Locale.US)
        if ("cereal" in g || "millet" in g || "grain" in g) return true
        val n = food.name.lowercase(Locale.US)
        return listOf("rice", "roti", "chapati", "paratha", "wheat", "atta", "poha", "upma", "oats", "dalia", "ragi", "bajra", "jowar", "bread", "naan", "kulcha", "idli", "dosa", "vermicelli", "pasta", "noodle").any { it in n }
    }

    private fun isIntrinsicSugarWholeFood(food: FoodItem): Boolean {
        val n = food.name.lowercase(Locale.US)
        val sweetened = listOf("sweet", "sugar", "jaggery", "honey", "syrup", "candy", "jam", "jelly", "ice cream", "kheer", "payasam", "halwa", "barfi", "ladoo", "gulab", "condensed", "flavored", "flavoured", "chocolate", "milkshake", "canned", "juice").any { it in n }
        if (sweetened) return false
        if (food.code.startsWith("E") || food.code.startsWith("L")) return true
        val g = food.groupName.lowercase(Locale.US)
        return "fruit" in g || "milk" in g || "dairy" in g || "vegetable" in g
    }

    fun computeBioNudges(
        totals: Map<String, Double>,
        nutrientsByCode: Map<String, NutrientMeta>,
        profileKey: String,
        useKcal: Boolean,
        entries: List<ThaliEntry> = emptyList(),
        foodsByCode: Map<String, FoodItem> = emptyMap()
    ): List<BioNudge> {
        val out = mutableListOf<BioNudge>()
        val uls = mutableListOf<String>()

        // 1. Preformed Retinol (retol) UL (3,000 µg = 3e-3 g) — never beta-carotene
        val retolVal = totals["retol"] ?: 0.0
        if (retolVal > IfctConstants.activeRules.retinolUlUg * 1e-6) {
            val fmt = formatNutrient("retol", retolVal, nutrientsByCode["retol"], useKcal)
            uls.add("Preformed Vitamin A (${fmt.value} ${fmt.unit})")
        }
        // Synthetic/Supplemental Niacin UL (35 mg = 0.035 g) — applies ONLY to supplements, never whole-food niacin
        if (entries.isNotEmpty() && foodsByCode.isNotEmpty()) {
            var suppNiaG = 0.0
            for (e in entries) {
                val f = foodsByCode[e.code] ?: continue
                if (f.code.startsWith("DSLD_") || isTabletSupplement(f)) {
                    suppNiaG += (f.values["nia"] ?: 0.0) * (e.grams / 100.0)
                }
            }
            if (suppNiaG > 0.035) {
                uls.add("Supplemental Niacin (${String.format(Locale.US, "%.1f", suppNiaG * 1000.0)} mg)")
            }
        }
        for (c in IfctConstants.CORE_MICROS) {
            if (c == "vita") continue
            val meta = nutrientsByCode[c] ?: continue
            val v = totals[c] ?: 0.0
            val rda = getRdaInfo(c, v, meta, profileKey, useKcal, trpVal = totals["trp"] ?: 0.0)
            if (rda?.overUl == true) {
                val fmt = formatNutrient(c, v, meta, useKcal)
                uls.add("${commonNutrientName(c, meta.name)} (${fmt.value} ${fmt.unit})")
            }
        }
        if (uls.isNotEmpty()) {
            out.add(BioNudge("Upper Limit Alert", uls.joinToString(", "), isWarning = true))
        }

        // 2. Per-Meal Hurrell & Egli Phytate:Iron, Polyphenol:Iron, and Calcium:Iron Timing
        val phytG = totals["phytac"] ?: 0.0
        val feG = totals["fe"] ?: 0.0
        val vitcG = totals["vitc"] ?: 0.0
        val dailyFePct = getRdaInfo("fe", feG, nutrientsByCode["fe"], profileKey, useKcal)?.pct ?: 0.0
        val r = IfctConstants.activeRules
        if (entries.isNotEmpty() && foodsByCode.isNotEmpty()) {
            val byMeal = entries.groupBy { MealSlot.fromId(it.meal) }
            fun shortFoodName(raw: String): String {
                val head = raw.substringBefore(",").trim().ifEmpty { raw.trim() }
                return if (head.length > 26) head.take(25).trimEnd() + "…" else head
            }
            fun vitCFoodExample(mg: Int): String = when {
                mg <= 35 -> "1 lemon or ½ orange"
                mg <= 85 -> "1–2 amlas or ½ guava"
                else -> "1 guava or 2–3 amlas"
            }
            for (slot in MealSlot.values()) {
                val mEntries = byMeal[slot] ?: continue
                var mPhyt = 0.0; var mFe = 0.0; var mVitc = 0.0; var mPoly = 0.0; var mCa = 0.0
                var topPhytName = ""; var topPhytVal = 0.0
                var topPolyName = ""; var topPolyVal = 0.0
                var topCaName = ""; var topCaVal = 0.0
                var hasTeaCoffee = false
                for (e in mEntries) {
                    val f = foodsByCode[e.code] ?: continue
                    val mult = e.grams / 100.0
                    val fPhyt = (f.values["phytac"] ?: 0.0) * mult
                    val fPoly = (f.values["polyph"] ?: 0.0) * mult
                    val fCa = (f.values["ca"] ?: 0.0) * mult
                    mPhyt += fPhyt
                    mFe += (f.values["fe"] ?: 0.0) * mult
                    mVitc += (f.values["vitc"] ?: 0.0) * mult
                    mPoly += fPoly
                    mCa += fCa
                    if (fPhyt > topPhytVal) { topPhytVal = fPhyt; topPhytName = shortFoodName(f.name) }
                    if (fPoly > topPolyVal) { topPolyVal = fPoly; topPolyName = shortFoodName(f.name) }
                    if (fCa > topCaVal) { topCaVal = fCa; topCaName = shortFoodName(f.name) }
                    val lowName = f.name.lowercase(Locale.US)
                    if ("tea" in lowName || "coffee" in lowName || "cocoa" in lowName || "chai" in lowName) hasTeaCoffee = true
                }
                val mVitcFe = if (mFe > 0.0) (mVitc / MW_VITC) / (mFe / MW_IRON) else 0.0
                if (mPhyt > 0.0 && mFe >= 0.0025) {
                    val phyFe = (mPhyt / MW_PHYTATE) / (mFe / MW_IRON)
                    val targetVitc = if (phyFe > r.phyFeHigh) r.vitcFeHighTarget else r.vitcFeTarget
                    if (phyFe > r.phyFeAlert && mVitcFe < targetVitc) {
                        val rawNeedMg = (targetVitc * (mFe / MW_IRON) * MW_VITC - mVitc) * 1000.0
                        if (rawNeedMg >= 5.0) {
                            val neededMg = rawNeedMg.roundToInt()
                            val haveMg = (mVitc * 1000.0).roundToInt()
                            val phytSrc = if (topPhytName.isNotBlank()) " in $topPhytName" else ""
                            val vitcEx = vitCFoodExample(neededMg)
                            val soakHint = if (neededMg > 85) " Soaking or fermenting also cuts phytate beforehand." else ""
                            val msg = if (haveMg >= 5) {
                                "Phytates$phytSrc block plant iron absorption. You have ~${haveMg} mg Vitamin C here—adding ~${neededMg} mg more ($vitcEx) can boost iron uptake 2–3×.$soakHint"
                            } else {
                                "Phytates$phytSrc block plant iron absorption. Adding ~${neededMg} mg Vitamin C ($vitcEx) with this meal can boost iron uptake 2–3×.$soakHint"
                            }
                            out.add(
                                BioNudge(
                                    "${slot.label}: Iron Bioavailability (Phy:Fe ~${String.format(Locale.US, "%.1f", phyFe)}:1)",
                                    msg
                                )
                            )
                        }
                    }
                }
                if (mFe >= 0.003 && mPoly >= 0.12 && mVitcFe < r.vitcFeTarget) {
                    val polyMg = (mPoly * 1000.0).roundToInt()
                    val polySrc = if (topPolyName.isNotBlank()) " from $topPolyName" else ""
                    val msg = if (hasTeaCoffee) {
                        "~$polyMg mg polyphenols$polySrc can bind plant iron in your gut. Keep tea or coffee ~1 hr away from iron-rich meals, or pair with Vitamin C."
                    } else {
                        "~$polyMg mg polyphenols$polySrc also bind plant iron. Whole-food polyphenols are healthy to keep—just add Vitamin C to the same meal to offset it."
                    }
                    out.add(
                        BioNudge(
                            "${slot.label}: Polyphenol & Iron Interaction",
                            msg
                        )
                    )
                } else if (dailyFePct < 100.0 && mFe >= 0.0035 && mCa >= 0.35) {
                    val caMg = (mCa * 1000.0).roundToInt()
                    val caSrc = if (topCaName.isNotBlank()) " from $topCaName" else ""
                    out.add(
                        BioNudge(
                            "${slot.label}: Calcium & Iron Timing",
                            "~$caMg mg calcium$caSrc can lower iron uptake in this meal. Your body adapts when iron stores are healthy, so spacing dairy 1–2 hrs mainly matters if your iron or ferritin is low."
                        )
                    )
                }
            }
        } else if (phytG > 0.0 && feG > 0.002) {
            val phyFeMolar = (phytG / MW_PHYTATE) / (feG / MW_IRON)
            val vitcFeMolar = (vitcG / MW_VITC) / (feG / MW_IRON)
            val targetVitcRatio = if (phyFeMolar > r.phyFeHigh) r.vitcFeHighTarget else r.vitcFeTarget
            if (phyFeMolar > r.phyFeAlert && vitcFeMolar < targetVitcRatio) {
                val rawNeedMg = (targetVitcRatio * (feG / MW_IRON) * MW_VITC - vitcG) * 1000.0
                if (rawNeedMg >= 5.0) {
                    val neededVitcMg = rawNeedMg.roundToInt()
                    out.add(
                        BioNudge(
                            "Iron Bioavailability (Phy:Fe ~${String.format(Locale.US, "%.1f", phyFeMolar)}:1)",
                            "Phytates can reduce non-heme iron uptake—pairing ~${neededVitcMg} mg Vitamin C (lemon, amla, or guava) helps approach the ${targetVitcRatio.toInt()}:1 ratio."
                        )
                    )
                }
            }
        }

        // 3. Miller Trivariate Absorbed Zinc + EFSA / WHO Phytate:Zinc Molar Ratio
        val znG = totals["zn"] ?: 0.0
        if (phytG > 0.0 && znG > 0.002) {
            val phyZnMolar = (phytG / MW_PHYTATE) / (znG / MW_ZINC)
            val tazMg = computeAbsorbedZincMg(znG, phytG)
            val znTargetAbsMg = if (effectiveTargets(profileKey).baseProfileKey.startsWith("fem")) 2.9 else 3.8
            if (phyZnMolar > IfctConstants.activeRules.phyZnLow || (znG >= 0.005 && tazMg < znTargetAbsMg * 0.72)) {
                val tazStr = String.format(Locale.US, "%.1f", tazMg)
                out.add(
                    BioNudge(
                        "Zinc Absorption (~${tazStr} mg absorbed)",
                        "Phytates in grains and dals limit zinc uptake to ~${tazStr} mg absorbed (target ~${String.format(Locale.US, "%.1f", znTargetAbsMg)} mg). Soaking, sprouting, or fermenting cuts phytates, and pairing dairy or eggs lifts absorption."
                    )
                )
            }
        }

        // 4. ICMR-NIN 2024 Saturated Fat Guardrail (<7% of daily calories)
        val totalKcal = (totals["enerc"] ?: 0.0) / 4.184
        val satFatG = totals["fasat"] ?: 0.0
        if (totalKcal >= 400.0 && satFatG > 0.0) {
            val satPct = (satFatG * 9.0 / totalKcal) * 100.0
            if (satPct > IfctConstants.activeRules.satFatAlertPct) {
                out.add(
                    BioNudge(
                        "Saturated Fat (${String.format(Locale.US, "%.1f", satPct)}% kcal)",
                        "Saturated fat is above the 7% daily guideline—swap part of ghee or butter for mustard oil, groundnut oil, or nuts to keep LDL cholesterol in check."
                    )
                )
            }
        }

        // 5. Oxalate Calcium Binding
        val oxalateMg = (totals["oxalt"] ?: 0.0) * 1000.0
        if (oxalateMg > IfctConstants.activeRules.oxalateHighMg) {
            out.add(BioNudge("Calcium Note", "Oxalates (${oxalateMg.roundToInt()} mg, mostly from spinach/amaranth) lock up calcium in those greens so very little is absorbed—rely on milk, curd, paneer, or ragi for real calcium."))
        }

        // 6. Fat-Soluble Vitamin Absorption (A, D, E, K)
        val fatG = totals["fatce"] ?: 0.0
        val hasFatSoluble = (totals["vita"] ?: 0.0) > 200e-6 || (totals["vitk"] ?: 0.0) > 20e-6 || (totals["vite"] ?: 0.0) > 3e-3
        if (totalKcal > 350.0 && fatG < IfctConstants.activeRules.lowFatAlertG && hasFatSoluble) {
            out.add(BioNudge("Fat-Soluble Absorption", "Vitamins A, D, E, and K need fat to be absorbed. At ${String.format(Locale.US, "%.1f", fatG)}g fat so far, adding ~1 tsp oil/ghee or a handful of nuts noticeably improves uptake."))
        }

        // 7. Vitamin D & Calcium Synergy
        val vitdPct = getRdaInfo("vitd", totals["vitd"] ?: 0.0, nutrientsByCode["vitd"], profileKey, useKcal)?.pct ?: 0.0
        val caPct = getRdaInfo("ca", totals["ca"] ?: 0.0, nutrientsByCode["ca"], profileKey, useKcal)?.pct ?: 0.0
        if (caPct >= 50.0 && vitdPct < 25.0) {
            out.add(BioNudge("Vitamin D & Calcium Synergy", "Calcium is strong (${caPct.roundToInt()}%), but Vitamin D from food is only ${vitdPct.roundToInt()}%—and your gut needs Vitamin D to absorb calcium. 15–20 min midday sun or a D3 supplement closes the gap."))
        }

        // 9. Direct EPA + DHA vs Plant ALA (ICMR-NIN 2024 vegetarian n-3 gap)
        val epaDhaMg = ((totals["f20d5n3"] ?: 0.0) + (totals["f22d6n3"] ?: 0.0)) * 1000.0
        val alaG = (totals["f18d3n3"] ?: 0.0).takeIf { it > 0.0 } ?: (totals["facn3"] ?: 0.0)
        if (totalKcal >= 900.0 && epaDhaMg < 50.0 && alaG >= 0.0005) {
            out.add(
                BioNudge(
                    "Direct Omega-3 (EPA+DHA)",
                    "Only ~5–8% of plant ALA (flax, walnuts, soy) converts to EPA and <4% to DHA. Oily fish 2×/week or an algae EPA+DHA supplement gives direct long-chain omega-3."
                )
            )
        }

        // 10. Item-Level ICMR-NIN 2024 Guardrails (Cereal Energy ≤45%, Free Sugar ≤25g, Cereal-Heavy Protein, Leucine Threshold)
        if (entries.isNotEmpty() && foodsByCode.isNotEmpty()) {
            var cerealKcal = 0.0
            var cerealProtG = 0.0
            var nonIntrinsicSugarG = 0.0
            var maxSingleItemLeuG = 0.0

            for (e in entries) {
                val food = foodsByCode[e.code] ?: continue
                val mult = e.grams / 100.0
                val itemKcal = effectiveEnergyKjPer100(food) * mult / 4.184
                val itemProt = (food.values["protcnt"] ?: 0.0) * mult
                val itemLeu = (food.values["leu"] ?: 0.0) * mult
                if (itemLeu > maxSingleItemLeuG) maxSingleItemLeuG = itemLeu
                if (isCerealOrMilletFood(food)) {
                    cerealKcal += itemKcal
                    cerealProtG += itemProt
                }
                if (!isIntrinsicSugarWholeFood(food)) {
                    nonIntrinsicSugarG += (food.values["fsugar"] ?: 0.0) * mult
                }
            }

            if (totalKcal >= 700.0 && cerealKcal > 0.0) {
                val cerealPct = ((cerealKcal / totalKcal) * 100.0).roundToInt()
                if (cerealPct > 50) {
                    out.add(
                        BioNudge(
                            "Cereal Share ($cerealPct% kcal)",
                            "$cerealPct% of today's calories came from cereals (ICMR-NIN 2024 recommends ≤45%). Cereals are energy-dense but lysine-limited and lower in bioavailable minerals—shifting part of rice or roti calories to dal, curd, paneer, eggs, or vegetables raises micronutrient density."
                        )
                    )
                }
            }

            if (nonIntrinsicSugarG > 25.0) {
                out.add(
                    BioNudge(
                        "Free Sugars (${nonIntrinsicSugarG.roundToInt()}g)",
                        "Above ICMR-NIN 2024's 25g daily cap for added/free sugars (excluding plain whole fruits and unsweetened milk)."
                    )
                )
            }

            val totalProtG = totals["protcnt"] ?: 0.0
            val body = IfctConstants.activeBodyProfile
            if ((!body.usePersonal || body.proteinTier == "baseline") && totalProtG >= 20.0 && (cerealProtG / totalProtG) > 0.60) {
                out.add(
                    BioNudge(
                        "Cereal-Heavy Protein",
                        "Over 60% of today's protein is from cereals—ICMR-NIN recommends ~1.0 g/kg (vs 0.83 g/kg) or adding pulses, dairy, tofu, or eggs."
                    )
                )
            }

            val totalLeuG = totals["leu"] ?: 0.0
            val maxMealLeuG = entries.groupBy { MealSlot.fromId(it.meal) }.values.maxOfOrNull { mealList ->
                mealList.sumOf { e -> (foodsByCode[e.code]?.values?.get("leu") ?: 0.0) * (e.grams / 100.0) }
            } ?: maxSingleItemLeuG
            if (body.usePersonal && (body.proteinTier == "muscle" || body.proteinTier == "cut") && totalProtG >= 45.0 && totalLeuG > 0.5 && maxMealLeuG < 2.0) {
                out.add(
                    BioNudge(
                        "Per-Meal Leucine",
                        "No single meal hit ~2.0–2.5g leucine yet—clustering ~25–30g protein (paneer, eggs, whey, chicken, or tofu) in one sitting maximizes muscle protein synthesis."
                    )
                )
            }
        }

        return out
    }

    /**
     * Peak Research-Backed Greedy Set-Cover Gap-Filling Engine:
     * 1. Pre-computes exact RDA targets once (O(1) per food).
     * 2. Excludes spices, pure oils, and tablet/DSLD supplements so suggestions are always whole foods.
     * 3. Iterative marginal-gain Set-Cover: updates remaining deficits after each pick so all 3 suggestions
     *    work together as a synergistic mini-meal covering distinct remaining gaps.
     * 4. Bioavailability-adjusted scoring:
     *    - EFSA/WHO Phy:Zn > 15 discounts a food's effective zinc contribution (x0.55)
     *    - Oxalate > 150mg discounts a food's effective calcium contribution (x0.35)
     *    - Hurrell & Egli Phy:Fe > 1 + VitC:Fe < 2 gives a 1.45x synergy boost to Vitamin C sources
     *    - FAO 2013 Protein Complementation: boosts foods rich in the day's limiting amino acid when AAS < 90%
     * 5. Enforces UL safety penalties (including preformed Retinol) and calorie-efficiency weighting.
     */
    fun compactGapNutrientName(code: String, rawName: String): String = when (code) {
        "vita" -> "Vit A"
        "thia" -> "Vit B1"
        "ribf" -> "Vit B2"
        "nia" -> "Vit B3"
        "pantac" -> "Vit B5"
        "vitb6c" -> "Vit B6"
        "biot" -> "Vit B7"
        "folsum" -> "Folate"
        "vitb12" -> "Vit B12"
        "vitc" -> "Vit C"
        "vitd" -> "Vit D"
        "vite" -> "Vit E"
        "vitk" -> "Vit K"
        "choln" -> "Choline"
        else -> commonNutrientName(code, rawName).substringBefore(" (")
    }

    private val GAP_SCARCITY_WEIGHT = mapOf(
        "vite" to 2.1, "vitd" to 1.9, "ribf" to 1.7, "nia" to 1.6, "vitb6c" to 1.6,
        "ca" to 1.55, "zn" to 1.55, "se" to 1.5, "folsum" to 1.45, "fe" to 1.45,
        "k" to 1.35, "mg" to 1.3, "vita" to 1.3, "thia" to 1.25, "pantac" to 1.25, "vitk" to 1.15
    )

    private val EVERYDAY_STAPLE_KEYWORDS = listOf(
        "almond", "sunflower", "pumpkin", "gingelly", "sesame", "ground nut", "peanut", "walnut", "flax", "linseed",
        "curd", "milk", "paneer", "spinach", "amla", "gooseberry", "guava", "orange", "papaya", "banana",
        "mushroom", "ragi", "finger millet", "oat", "bengal gram", "green gram", "lentil", "red gram", "black gram",
        "rajmah", "chickpea", "egg", "chicken", "rohu", "salmon", "sardine", "mackerel", "carrot", "sweet potato",
        "broccoli", "capsicum", "tomato", "peas", "fenugreek leaves", "coriander leaves", "mint leaves", "drumstick leaves",
        "dates", "raisin", "jaggery", "wheat", "rice", "bajra", "jowar", "soya"
    )

    private val OBSCURE_FOOD_KEYWORDS = listOf(
        "agathi", "gogu", "kovai", "colocasia", "purslane", "chenopodium", "basella", "alternanthera",
        "amaranth leaves, red", "amaranth leaves, green", "radish leaves", "turnip greens", "knol-khol",
        "horse gram", "moth bean", "field bean", "ricebean", "soya bean, brown"
    )

    private fun portionCandidatesForGap(f: FoodItem): List<Int> {
        val base = realisticServingGrams(f)
        return when {
            f.code.startsWith("H") -> listOf(15, 25, 35)
            f.code.startsWith("C") -> listOf(30, 50, 75)
            f.code.startsWith("B") -> listOf(30, 45, 60)
            f.code.startsWith("L") -> listOf(100, 150, 250)
            f.code.startsWith("E") -> listOf(80, 120, 180)
            f.code.startsWith("M") -> listOf(50, 100, 150)
            else -> listOf((base * 0.65).roundToInt().coerceAtLeast(20), base, (base * 1.4).roundToInt().coerceAtMost(200)).distinct()
        }
    }

    private fun practicalityMultiplier(f: FoodItem): Double {
        val n = f.name.lowercase(Locale.US)
        if (OBSCURE_FOOD_KEYWORDS.any { n.contains(it) }) return 0.56
        if (EVERYDAY_STAPLE_KEYWORDS.any { n.contains(it) }) return 1.32
        return 1.0
    }

    fun computeGapSuggestions(
        allFoods: List<FoodItem>,
        thaliCodes: Set<String>,
        totals: Map<String, Double>,
        nutrientsByCode: Map<String, NutrientMeta>,
        profileKey: String,
        dietFilter: String,
        calBudget: Int,
        skippedCodes: Set<String> = emptySet(),
        reportedNutrients: Set<String>? = null,
        bodyProfile: UserBodyProfile = IfctConstants.activeBodyProfile,
        focusNutrient: String? = null,
        recentFoodCodes: Set<String> = emptySet()
    ): Pair<List<Pair<String, Int>>, List<GapSuggestion>> {
        val targetByCode = HashMap<String, Double>(32)
        val remainingDeficit = HashMap<String, Double>(32)

        for (c in IfctConstants.CORE_MICROS) {
            if (c == "na") continue
            if (reportedNutrients != null && c !in reportedNutrients) continue
            val rda = getRdaInfo(c, totals[c] ?: 0.0, nutrientsByCode[c], profileKey, true, trpVal = totals["trp"] ?: 0.0)
            val target = rda?.rawTarget ?: continue
            if (target <= 0.0) continue
            targetByCode[c] = target
            val pct = rda.pct ?: 0.0
            if (pct.roundToInt() < 100) {
                remainingDeficit[c] = ((100.0 - pct).coerceAtLeast(0.0) / 100.0)
            }
        }

        // USDA/INDB/OFF don't assay Biotin (biot), Molybdenum (mo), or Chromium (cr); prioritize universally assayed nutrients first!
        val unassayedTraces = setOf("biot", "mo", "cr")
        val sortedInitial = remainingDeficit.entries.sortedWith(
            compareBy<Map.Entry<String, Double>> { if (it.key in unassayedTraces) 1 else 0 }
                .thenByDescending { it.value }
        )
        val topGapsDisplay = sortedInitial.take(4).map { (c, def) -> c to ((1.0 - def) * 100.0).roundToInt() }
        if (remainingDeficit.isEmpty()) return topGapsDisplay to emptyList()

        val topGapCodes = topGapsDisplay.map { it.first }.toSet()
        val priorityGapCodes = sortedInitial.take(6).map { it.key }.toSet()

        // Fiber tie-breaker + biochemical state of current day
        val fibTarget = getRdaInfo("fibtg", totals["fibtg"] ?: 0.0, nutrientsByCode["fibtg"], profileKey, true)?.rawTarget ?: 30.0
        val fibDeficit = ((fibTarget - (totals["fibtg"] ?: 0.0)).coerceAtLeast(0.0) / fibTarget).coerceIn(0.0, 1.0)
        val phytG = totals["phytac"] ?: 0.0
        val feG = totals["fe"] ?: 0.0
        val vitcG = totals["vitc"] ?: 0.0
        val needsVitCSynergy = phytG > 0.0 && feG > 0.002 &&
            ((phytG / MW_PHYTATE) / (feG / MW_IRON) > 1.0) &&
            ((vitcG / MW_VITC) / (feG / MW_IRON) < 2.0)

        // FAO 2013 limiting amino acid detection for complementary protein boosting
        val dayAas = computeFaoAminoAcidScore { totals[it] ?: 0.0 }
        val limitingAaCode = if (dayAas != null && dayAas.first < 90) dayAas.second else null
        val currentRetol = totals["retol"] ?: 0.0

        // Respect remaining calorie headroom using the user's real personal targets
        val dayTargets = effectiveTargets(profileKey, bodyProfile)
        val activeFocus = focusNutrient?.takeIf { it in remainingDeficit }
        val consumedKcal = ((totals["enerc"] ?: 0.0) / 4.184).roundToInt()
        val remainingCalHeadroom = (dayTargets.kcalTarget - consumedKcal).coerceAtLeast(150)
        val effectiveCalCap = min(calBudget, remainingCalHeadroom.coerceAtLeast(calBudget.coerceAtMost(250)))
        val protRemaining = (dayTargets.proteinG - (totals["protcnt"] ?: 0.0)).coerceAtLeast(0.0)

        data class EligibleFood(val food: FoodItem, val portions: List<Int>, val family: String, val groupKey: String, val practicality: Double)
        val pool = ArrayList<EligibleFood>()
        for (f in allFoods) {
            if (f.code.startsWith("G") || f.code.startsWith("T") || f.code == "X003") continue
            if (f.code.startsWith("DSLD_") || f.code.startsWith("OFF_") || isTabletSupplement(f)) continue
            if (f.code in thaliCodes || f.code in skippedCodes) continue
            if (!matchesDietFilter(f.tags, dietFilter)) continue

            val validPortions = portionCandidatesForGap(f).filter { g ->
                val kc = (scaledValue(f, "enerc", g) / 4.184).roundToInt()
                kc <= effectiveCalCap
            }
            if (validPortions.isEmpty()) continue

            val fam = f.name.substringBefore(",").substringBefore("(").trim().lowercase(Locale.US)
            val grpKey = f.groupName.lowercase(Locale.US).ifBlank { f.code.take(1) }
            pool.add(EligibleFood(f, validPortions, fam, grpKey, practicalityMultiplier(f)))
        }

        val selected = ArrayList<GapSuggestion>(3)
        val seenFamilies = HashSet<String>()
        val seenGroups = HashSet<String>()
        val workingDeficits = HashMap(remainingDeficit)

        repeat(3) {
            var bestSug: GapSuggestion? = null
            var bestFam = ""
            var bestGrp = ""
            var bestClosedMap: Map<String, Double> = emptyMap()

            for (item in pool) {
                if (item.family in seenFamilies) continue
                val f = item.food
                val groupDiversityMult = if (item.groupKey in seenGroups) 0.50 else 1.0

                for (servG in item.portions) {
                    val kcal = (scaledValue(f, "enerc", servG) / 4.184).roundToInt()
                    var ulPen = 0.0
                    if (currentRetol + scaledValue(f, "retol", servG) > IfctConstants.activeRules.retinolUlUg * 1e-6) ulPen += 2.5
                    for (c in IfctConstants.CORE_MICROS) {
                        if (c in IfctConstants.WHOLE_FOOD_UL_EXEMPT) continue
                        val ul = IfctConstants.activeRules.upperLimitsGrams[c] ?: nutrientsByCode[c]?.upperLimit ?: continue
                        if ((totals[c] ?: 0.0) + scaledValue(f, c, servG) > ul) ulPen += 1.8
                    }
                    if (ulPen >= 2.5) continue

                    val oxaltMg = scaledValue(f, "oxalt", servG) * 1000.0
                    val foodPhyt = scaledValue(f, "phytac", servG)
                    val foodZn = scaledValue(f, "zn", servG)
                    val highPhyZn = foodPhyt > 0.0 && foodZn > 0.0 && ((foodPhyt / MW_PHYTATE) / (foodZn / MW_ZINC) > 15.0)

                    var score = 0.0
                    var hitsPriorityGap = false
                    val fills = ArrayList<GapFillItem>()
                    val closedMap = HashMap<String, Double>()

                    var hitsFocus = activeFocus == null
                    for ((c, defFrac) in workingDeficits) {
                        if (defFrac <= 0.04) continue
                        val target = targetByCode[c] ?: continue
                        val addVal = scaledValue(f, c, servG)
                        if (addVal <= 0.0) continue

                        val bioMult = when {
                            c == "ca" && oxaltMg > 150.0 -> 0.35
                            c == "zn" && highPhyZn -> 0.55
                            else -> 1.0
                        }
                        val closed = min(defFrac, (addVal * bioMult) / target)
                        val minClosed = if (c == activeFocus) 0.04 else 0.07
                        if (closed >= minClosed) {
                            if (c == activeFocus) hitsFocus = true
                            val scarcity = GAP_SCARCITY_WEIGHT[c] ?: 1.0
                            val gapPriority = when {
                                c == activeFocus -> 5.0
                                activeFocus != null -> 0.35
                                c in topGapCodes -> 2.3
                                c in priorityGapCodes -> 1.4
                                else -> 0.65
                            }
                            if (c in priorityGapCodes || c == activeFocus) hitsPriorityGap = true
                            val urgency = 0.6 + defFrac * defFrac * 3.0
                            var weight = urgency * scarcity * gapPriority * (if (c in unassayedTraces) 0.28 else 1.0)
                            if (c == "vitc" && needsVitCSynergy) weight *= 1.35
                            score += closed * weight
                            closedMap[c] = closed
                            val shortName = compactGapNutrientName(c, nutrientsByCode[c]?.name ?: c)
                            fills.add(GapFillItem(c, shortName, (closed * 100.0).roundToInt()))
                        }
                    }

                    if (fills.isEmpty() || !hitsFocus) continue
                    if (!hitsPriorityGap) score *= 0.42

                    // Gentle bonus if still below protein or fiber target (never penalize extra protein!)
                    if (protRemaining > 8.0) {
                        val addProt = scaledValue(f, "protcnt", servG)
                        if (addProt >= 4.0) score += (min(1.0, addProt / protRemaining) * 0.22)
                    }
                    if (fibDeficit > 0.25) {
                        val addFib = scaledValue(f, "fibtg", servG)
                        if (addFib >= 2.0) score += (min(fibDeficit, addFib / fibTarget) * 0.18)
                    }

                    // FAO 2013 Protein Complementation bonus when day has a limiting amino acid
                    if (limitingAaCode != null) {
                        val fProt = scaledValue(f, "protcnt", servG)
                        val fLimAa = scaledValue(f, limitingAaCode, servG)
                        if (fProt >= 4.0 && fLimAa > 0.0) {
                            val densityMgPerG = (fLimAa * 1000.0) / fProt
                            if (densityMgPerG >= 40.0) score += 0.20
                        }
                    }

                    // Calorie-efficiency curve + gentle familiarity boost for everyday foods you actually log
                    val calEfficiency = 1.0 / (1.0 + (kcal.toDouble() / effectiveCalCap.coerceAtLeast(150).toDouble()) * 0.35)
                    val familiarityMult = if (f.code in recentFoodCodes) 1.22 else 1.0
                    val finalScore = (score * calEfficiency * groupDiversityMult * item.practicality * familiarityMult) - ulPen

                    if (finalScore > 0.18 && (bestSug == null || finalScore > bestSug.score)) {
                        fills.sortWith(
                            compareByDescending<GapFillItem> { it.code == activeFocus }
                                .thenByDescending { it.code in topGapCodes }
                                .thenByDescending { it.closedPct }
                        )
                        bestSug = GapSuggestion(f, servG, kcal, finalScore, fills.take(3))
                        bestFam = item.family
                        bestGrp = item.groupKey
                        bestClosedMap = closedMap
                    }
                }
            }

            if (bestSug != null) {
                selected.add(bestSug)
                seenFamilies.add(bestFam)
                seenGroups.add(bestGrp)
                for ((c, closed) in bestClosedMap) {
                    if (c == activeFocus) continue
                    workingDeficits[c] = ((workingDeficits[c] ?: 0.0) - closed).coerceAtLeast(0.0)
                }
            }
        }

        return topGapsDisplay to selected
    }
}
