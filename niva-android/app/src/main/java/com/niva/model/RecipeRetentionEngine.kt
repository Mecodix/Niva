package com.niva.model

import androidx.compose.runtime.Immutable
import java.util.Locale
import kotlin.math.roundToInt

/**
 * FAO/INFOODS & EuroFIR "Mixed Method" Recipe Retention & Yield Engine:
 * - Ingredient-level True Retention Factors (%TR) from USDA Table of Nutrient Retention Factors, Release 6 (2007)
 * - Automatic raw vs. already-cooked double-penalty guardrail (RF = 1.0 for pre-cooked / packaged / post-heat items)
 * - Whole-recipe cooked weight yield (W_cooked) with exact ΔW water adjustment & per-100g cooked density
 */
enum class CookingMethod(val id: String, val label: String, val shortHint: String) {
    RAW("raw", "No Heat", "No heat or water loss — 100% of original vitamins, minerals, and raw weight are preserved."),
    CURRY_PRESSURE("curry", "Pressure / Curry", "Broth & gravy stay in the dish — keeps nearly 100% of minerals and ~75–85% of heat-sensitive vitamins (B1, C, folate)."),
    SAUTE_SABZI("saute", "Sauté / Sabzi", "Quick pan-cooking with minimal water — preserves ~95% of minerals and ~70–80% of B & C vitamins while evaporating ~15% moisture."),
    BOIL_DRAINED("boil_drain", "Boil & Drain", "Cooking water is discarded — washes out ~20–35% of water-soluble minerals (potassium, magnesium) and up to 45% of vitamin C & folate."),
    ROAST_BAKE("roast", "Roast / Bake", "Dry oven or tandoor heat — retains ~95% of minerals, concentrates calories by evaporating ~20% moisture, and reduces vitamin C by ~30%.")
}


private enum class RetentionGroup {
    GRAIN, LEGUME, GREENS, VEG_ROOT, DAIRY, EGG, MEAT_POULTRY, FISH, NUT_SEED, OIL_FAT
}

@Immutable
data class MixedMethodRecipeResult(
    val valuesPer100Cooked: Map<String, Double>,
    val cookedWeightGrams: Int,
    val estimatedCookedGrams: Int,
    val perServingGrams: Int,
    val perServingKcal: Int,
    val perServingProtG: Double,
    val perServingCarbG: Double,
    val perServingFatG: Double,
    val rawIngredientsCount: Int
)

object RecipeRetentionEngine {

    private val PRECOOKED_REGEX = Regex(
        "\\b(" + listOf(
            "cooked", "boiled", "roasted", "fried", "baked", "steamed", "canned", "toasted",
            "grilled", "broiled", "curd", "yogurt", "yoghurt", "paneer", "cheese", "butter",
            "ghee", "bread", "roti", "chapati", "paratha", "idli", "dosa", "poha", "upma",
            "salt", "sugar", "honey", "jaggery", "whey", "protein powder", "pickle", "chutney",
            "peanut butter", "tahini", "tofu", "tempeh"
        ).joinToString("|") { Regex.escape(it) } + ")\\b"
    )

    private fun hasWord(text: String, vararg words: String): Boolean {
        for (w in words) {
            if (Regex("\\b${Regex.escape(w)}\\b").containsMatchIn(text)) return true
        }
        return false
    }

    /** Guardrail: returns true ONLY if the ingredient is raw and will undergo heat in this recipe. */
    fun isRawIngredient(food: FoodItem): Boolean {
        if (food.code.startsWith("INDB_") || food.code.startsWith("REC_") ||
            food.code.startsWith("OFF_") || food.code.startsWith("DSLD_") ||
            food.code == "X003" || IfctMath.isTabletSupplement(food)
        ) {
            return false
        }
        val lower = food.name.lowercase(Locale.US).replace("parboiled", "")
        if (PRECOOKED_REGEX.containsMatchIn(lower)) return false
        return true
    }


    private fun classifyGroup(food: FoodItem): RetentionGroup {
        val code = food.code
        val g = food.groupName.lowercase(Locale.US)
        val n = food.name.lowercase(Locale.US)
        val isFreshPodBean = hasWord(n, "green bean", "green beans", "french bean", "french beans", "snap bean", "snap beans", "string bean", "string beans", "cluster beans", "broad beans")
        return when {
            code.startsWith("T") || hasWord(g, "oil", "oils", "fat", "fats") || hasWord(n, "oil", "ghee", "butter", "lard", "tallow", "margarine") -> RetentionGroup.OIL_FAT
            code.startsWith("L") || hasWord(g, "milk", "dairy") || hasWord(n, "milk", "soymilk", "soy milk", "almond milk", "oat milk", "curd", "yogurt", "yoghurt", "paneer", "cheese") -> RetentionGroup.DAIRY
            code.startsWith("B") || hasWord(g, "legume", "legumes", "pulse", "pulses") || (!isFreshPodBean && hasWord(n, "dal", "lentil", "lentils", "bean", "beans", "chickpea", "chickpeas", "soy", "soya", "soybean", "soybeans", "rajma", "chana", "moong", "masoor", "urad", "toor")) -> RetentionGroup.LEGUME
            code.startsWith("A") || hasWord(g, "cereal", "cereals", "grain", "grains") || hasWord(n, "rice", "wheat", "oat", "oats", "millet", "millets", "flour", "pasta", "ragi", "jowar", "bajra", "quinoa", "barley") -> RetentionGroup.GRAIN
            code.startsWith("C") || hasWord(g, "leafy") || hasWord(n, "spinach", "palak", "methi", "kale", "amaranth", "lettuce", "coriander leaves", "mint leaves") -> RetentionGroup.GREENS
            code.startsWith("D") || code.startsWith("E") || code.startsWith("F") || isFreshPodBean || hasWord(g, "vegetable", "vegetables", "root", "roots", "tuber", "tubers", "fruit", "fruits") -> RetentionGroup.VEG_ROOT
            code.startsWith("M") || hasWord(g, "egg", "eggs") || hasWord(n, "egg", "eggs") -> RetentionGroup.EGG
            code.startsWith("P") || hasWord(g, "fish", "finfish", "shellfish", "seafood") || hasWord(n, "fish", "prawn", "prawns", "shrimp", "salmon", "tuna", "sardine", "mackerel", "rohu", "katla") -> RetentionGroup.FISH
            code.startsWith("N") || code.startsWith("O") || hasWord(g, "meat", "poultry", "beef", "pork", "lamb", "game") || hasWord(n, "chicken", "mutton", "goat", "lamb", "beef", "pork", "turkey", "duck") -> RetentionGroup.MEAT_POULTRY
            code.startsWith("H") || hasWord(g, "nut", "nuts", "seed", "seeds") || hasWord(n, "almond", "almonds", "walnut", "walnuts", "cashew", "peanut", "peanuts", "pistachio", "flax", "chia", "sesame") -> RetentionGroup.NUT_SEED
            else -> RetentionGroup.VEG_ROOT
        }
    }

    /**
     * Exact USDA Table of Nutrient Retention Factors, Release 6 (2007) %TR lookup (0.0..1.0).
     * Macronutrients, fiber, and amino acids always return 1.0.
     */
    private fun retentionFactor(group: RetentionGroup, method: CookingMethod, nutrientCode: String): Double {
        if (method == CookingMethod.RAW) return 1.0

        return when (group) {
            RetentionGroup.OIL_FAT -> when (nutrientCode) {
                "vite" -> if (method == CookingMethod.SAUTE_SABZI || method == CookingMethod.ROAST_BAKE) 0.90 else 0.95
                else -> 1.0
            }

            RetentionGroup.LEGUME -> when (method) {
                // USDA 0501 / 0506 (15-20 min): liquid retained keeps ~100% minerals, thermal vitamin losses apply
                CookingMethod.CURRY_PRESSURE -> when (nutrientCode) {
                    "vitc" -> 0.65; "thia" -> 0.65; "ribf" -> 0.75; "nia" -> 0.70; "vitb6c" -> 0.70
                    "folsum" -> 0.60; "pantac" -> 0.75; "choln" -> 0.95; "vita", "cartb" -> 0.85; else -> 1.0
                }
                // USDA 0501 Boiled & Drained (water leaching of K, Cu, Mg, Fe, Ca, Zn + vitamins)
                CookingMethod.BOIL_DRAINED -> when (nutrientCode) {
                    "ca" -> 0.85; "fe" -> 0.85; "mg" -> 0.80; "p" -> 0.90; "k" -> 0.75; "na" -> 0.90; "zn" -> 0.85; "cu" -> 0.70
                    "vitc" -> 0.65; "thia" -> 0.65; "ribf" -> 0.75; "nia" -> 0.70; "vitb6c" -> 0.70
                    "folsum" -> 0.60; "pantac" -> 0.75; "choln" -> 0.95; "vita", "cartb" -> 0.85; else -> 1.0
                }
                CookingMethod.SAUTE_SABZI -> when (nutrientCode) {
                    "vitc" -> 0.65; "thia" -> 0.65; "ribf" -> 0.75; "nia" -> 0.70; "vitb6c" -> 0.70
                    "folsum" -> 0.60; "pantac" -> 0.75; "choln" -> 0.95; "vita", "cartb" -> 0.85; else -> 1.0
                }
                CookingMethod.ROAST_BAKE -> when (nutrientCode) {
                    "vitc" -> 0.65; "thia" -> 0.65; "ribf" -> 0.75; "nia" -> 0.70; "vitb6c" -> 0.70
                    "folsum" -> 0.60; "pantac" -> 0.75; "choln" -> 0.95; "vita", "cartb" -> 0.85; else -> 1.0
                }
                CookingMethod.RAW -> 1.0
            }

            RetentionGroup.GRAIN -> when (method) {
                // USDA 0302 / 0384 Boiled/Steamed Not Drained
                CookingMethod.CURRY_PRESSURE -> when (nutrientCode) {
                    "vitc" -> 0.80; "thia" -> 0.80; "ribf" -> 0.90; "nia" -> 0.90; "vitb6c" -> 0.90
                    "folsum" -> 0.70; "pantac" -> 0.85; "choln" -> 0.95; "vita", "cartb" -> 0.90; else -> 1.0
                }
                // USDA 0381 Boiled & Drained (significant K, Na, Fe, B-vitamin leaching)
                CookingMethod.BOIL_DRAINED -> when (nutrientCode) {
                    "ca" -> 0.95; "fe" -> 0.75; "mg" -> 0.85; "p" -> 0.85; "k" -> 0.30; "na" -> 0.50; "cu" -> 0.90
                    "vitc" -> 0.70; "thia" -> 0.65; "ribf" -> 0.75; "nia" -> 0.65; "vitb6c" -> 0.80
                    "folsum" -> 0.70; "pantac" -> 0.70; "choln" -> 0.90; "vita", "cartb" -> 0.95; else -> 1.0
                }
                // USDA 0433 Sautéed + Simmered / Roti
                CookingMethod.SAUTE_SABZI, CookingMethod.ROAST_BAKE -> when (nutrientCode) {
                    "vitc" -> 0.70; "thia" -> 0.75; "ribf" -> 0.85; "nia" -> 0.95; "vitb6c" -> 0.90
                    "folsum" -> 0.60; "pantac" -> 0.85; "choln" -> 0.95; "vita", "cartb" -> 0.90; else -> 1.0
                }
                CookingMethod.RAW -> 1.0
            }

            RetentionGroup.GREENS -> when (method) {
                // USDA 3006 Veg Greens Boiled, Water Used
                CookingMethod.CURRY_PRESSURE -> when (nutrientCode) {
                    "vitc" -> 0.70; "thia" -> 0.90; "ribf" -> 0.95; "nia" -> 0.95; "vitb6c" -> 0.95
                    "folsum" -> 0.75; "pantac" -> 0.85; "choln" -> 0.95; "vita", "cartb" -> 0.95; else -> 1.0
                }
                // USDA 3005 Veg Greens Boiled, Water Drained
                CookingMethod.BOIL_DRAINED -> when (nutrientCode) {
                    "ca" -> 0.95; "fe" -> 0.95; "mg" -> 0.95; "p" -> 0.85; "k" -> 0.85; "na" -> 0.95; "zn" -> 0.95; "cu" -> 0.95
                    "vitc" -> 0.55; "thia" -> 0.80; "ribf" -> 0.90; "nia" -> 0.85; "vitb6c" -> 0.85
                    "folsum" -> 0.60; "pantac" -> 0.70; "choln" -> 0.90; "vita", "cartb" -> 0.95; else -> 1.0
                }
                // USDA 3015 Veg Greens Stir Fry
                CookingMethod.SAUTE_SABZI -> when (nutrientCode) {
                    "vitc" -> 0.85; "thia" -> 0.90; "ribf" -> 0.95; "nia" -> 0.95; "vitb6c" -> 0.95
                    "folsum" -> 0.85; "pantac" -> 0.85; "choln" -> 0.95; "vita", "cartb" -> 0.90; else -> 1.0
                }
                // USDA 3001 Veg Greens Baked
                CookingMethod.ROAST_BAKE -> when (nutrientCode) {
                    "vitc" -> 0.70; "thia" -> 0.90; "ribf" -> 0.95; "nia" -> 0.95; "vitb6c" -> 0.95
                    "folsum" -> 0.75; "pantac" -> 0.85; "choln" -> 0.95; "vita", "cartb" -> 0.95; else -> 1.0
                }
                CookingMethod.RAW -> 1.0
            }

            RetentionGroup.VEG_ROOT -> when (method) {
                // USDA 3456 Veg Roots Boiled Water Used
                CookingMethod.CURRY_PRESSURE -> when (nutrientCode) {
                    "vitc" -> 0.75; "thia" -> 0.90; "ribf" -> 0.95; "nia" -> 0.95; "vitb6c" -> 0.95
                    "folsum" -> 0.80; "pantac" -> 0.85; "choln" -> 0.95; "vita", "cartb" -> 0.90; else -> 1.0
                }
                // USDA 3308 Boiled Drained
                CookingMethod.BOIL_DRAINED -> when (nutrientCode) {
                    "ca" -> 0.95; "fe" -> 0.95; "mg" -> 0.95; "p" -> 0.95; "k" -> 0.90; "na" -> 0.95; "zn" -> 0.95; "cu" -> 0.95
                    "vitc" -> 0.75; "thia" -> 0.80; "ribf" -> 0.95; "nia" -> 0.95; "vitb6c" -> 0.95
                    "folsum" -> 0.75; "pantac" -> 0.75; "choln" -> 0.90; "vita", "cartb" -> 0.90; else -> 1.0
                }
                // USDA 3465 / 3785 Stir Fry
                CookingMethod.SAUTE_SABZI -> when (nutrientCode) {
                    "vitc" -> 0.80; "thia" -> 0.90; "ribf" -> 0.95; "nia" -> 0.95; "vitb6c" -> 0.95
                    "folsum" -> 0.80; "pantac" -> 0.85; "choln" -> 0.95; "vita", "cartb" -> 0.90; else -> 1.0
                }
                // USDA 3451 / 3771 Baked
                CookingMethod.ROAST_BAKE -> when (nutrientCode) {
                    "vitc" -> 0.75; "thia" -> 0.90; "ribf" -> 0.95; "nia" -> 0.95; "vitb6c" -> 0.95
                    "folsum" -> 0.80; "pantac" -> 0.85; "choln" -> 0.95; "vita", "cartb" -> 0.95; else -> 1.0
                }
                CookingMethod.RAW -> 1.0
            }

            RetentionGroup.DAIRY -> when (nutrientCode) {
                // USDA 2151 Milk Heated ~10 min
                "vitc" -> 0.85; "thia" -> 0.90; "vitb6c" -> 0.90; "folsum" -> 0.85; "pantac" -> 0.95; "vitb12" -> 0.90; "choln" -> 0.95; else -> 1.0
            }

            RetentionGroup.EGG -> when (nutrientCode) {
                // USDA 0103 / 0105 Eggs Fried/Scrambled/Hard Cooked
                "vitc" -> 0.80; "thia" -> 0.85; "ribf" -> 0.95; "nia" -> 0.95; "vitb6c" -> 0.95
                "folsum" -> 0.75; "pantac" -> 0.90; "vitb12" -> 0.85; "choln" -> 0.95; else -> 1.0
            }

            RetentionGroup.MEAT_POULTRY -> when (method) {
                // USDA 0856 Chicken Simmered w/ Drippings
                CookingMethod.CURRY_PRESSURE -> when (nutrientCode) {
                    "vitc" -> 0.85; "thia" -> 0.75; "nia" -> 0.95; "vitb6c" -> 0.65
                    "folsum" -> 0.70; "pantac" -> 0.80; "vitb12" -> 0.85; "choln" -> 0.90; "vita", "retol" -> 0.80; else -> 1.0
                }
                // USDA 0855 Chicken Simmered wo/ Drippings
                CookingMethod.BOIL_DRAINED -> when (nutrientCode) {
                    "ca" -> 0.80; "fe" -> 0.90; "mg" -> 0.65; "p" -> 0.70; "k" -> 0.60; "na" -> 0.70; "cu" -> 0.90
                    "vitc" -> 0.80; "thia" -> 0.55; "ribf" -> 0.95; "nia" -> 0.60; "vitb6c" -> 0.50
                    "folsum" -> 0.60; "pantac" -> 0.70; "vitb12" -> 0.75; "choln" -> 0.85; "vita", "retol" -> 0.75; else -> 1.0
                }
                // USDA 0803 / 0805 Chicken Fried / Roasted
                CookingMethod.SAUTE_SABZI, CookingMethod.ROAST_BAKE -> when (nutrientCode) {
                    "ca" -> 0.95; "fe" -> 0.90; "mg" -> 0.75; "p" -> 0.80; "k" -> 0.80; "na" -> 0.80; "cu" -> 0.95
                    "vitc" -> 0.80; "thia" -> 0.70; "ribf" -> 0.90; "nia" -> 0.80; "vitb6c" -> 0.80
                    "folsum" -> 0.60; "pantac" -> 0.70; "vitb12" -> 0.75; "choln" -> 0.85; "vita", "retol" -> 0.75; else -> 1.0
                }
                CookingMethod.RAW -> 1.0
            }

            RetentionGroup.FISH -> when (method) {
                // USDA 2552 Finfish Simmered w/ Drippings
                CookingMethod.CURRY_PRESSURE -> when (nutrientCode) {
                    "vitc" -> 0.80; "thia" -> 0.90; "nia" -> 0.95; "vitb6c" -> 0.90
                    "folsum" -> 0.90; "pantac" -> 0.85; "vitb12" -> 0.85; "choln" -> 0.90; "vita", "retol" -> 0.95; else -> 1.0
                }
                // USDA 2551 Finfish Simmered wo/ Drippings
                CookingMethod.BOIL_DRAINED -> when (nutrientCode) {
                    "mg" -> 0.90; "p" -> 0.90; "k" -> 0.85; "na" -> 0.90
                    "vitc" -> 0.75; "thia" -> 0.80; "ribf" -> 0.90; "nia" -> 0.85; "vitb6c" -> 0.80
                    "folsum" -> 0.80; "pantac" -> 0.75; "vitb12" -> 0.75; "choln" -> 0.85; "vita", "retol" -> 0.85; else -> 1.0
                }
                // USDA 2459 / 2452 Fish Fried / Baked
                CookingMethod.SAUTE_SABZI, CookingMethod.ROAST_BAKE -> when (nutrientCode) {
                    "vitc" -> 0.80; "thia" -> 0.85; "vitb6c" -> 0.90; "folsum" -> 0.90; "pantac" -> 0.85; "vitb12" -> 0.85; "choln" -> 0.90; "vita", "retol" -> 0.85; else -> 1.0
                }
                CookingMethod.RAW -> 1.0
            }

            RetentionGroup.NUT_SEED -> when (method) {
                // USDA 2203 Nuts Roasted
                CookingMethod.ROAST_BAKE, CookingMethod.SAUTE_SABZI -> when (nutrientCode) {
                    "p" -> 0.80; "na" -> 0.95; "vitc" -> 0.80; "thia" -> 0.85; "ribf" -> 0.95; "nia" -> 0.95; "vitb6c" -> 0.95
                    "folsum" -> 0.80; "pantac" -> 0.90; "choln" -> 0.95; "vita", "cartb" -> 0.80; else -> 1.0
                }
                else -> when (nutrientCode) {
                    "vitc" -> 0.80; "thia" -> 0.85; "ribf" -> 0.95; "nia" -> 0.95; "vitb6c" -> 0.95; "folsum" -> 0.80; "pantac" -> 0.90; "choln" -> 0.95; else -> 1.0
                }
            }
        }
    }

    /** Estimates realistic cooked yield weight (W_cooked) using FAO/USDA food-group yield factors when user leaves Cooked Weight blank. */
    fun estimateCookedWeightGrams(
        ingredients: List<Pair<FoodItem, Int>>,
        method: CookingMethod
    ): Int {
        if (ingredients.isEmpty()) return 0
        if (method == CookingMethod.RAW) return ingredients.sumOf { it.second }.coerceAtLeast(1)

        var est = 0.0
        for ((food, grams) in ingredients) {
            val yf = if (!isRawIngredient(food)) {
                1.0
            } else {
                when (classifyGroup(food)) {
                    RetentionGroup.GRAIN -> when (method) {
                        CookingMethod.CURRY_PRESSURE, CookingMethod.BOIL_DRAINED -> 2.7
                        CookingMethod.SAUTE_SABZI -> 1.35 // roti/chapati dough absorbs water
                        else -> 1.15
                    }
                    RetentionGroup.LEGUME -> when (method) {
                        CookingMethod.CURRY_PRESSURE, CookingMethod.BOIL_DRAINED -> 2.5
                        else -> 1.0
                    }
                    RetentionGroup.GREENS -> 0.75
                    RetentionGroup.VEG_ROOT -> when (method) {
                        CookingMethod.CURRY_PRESSURE -> 0.95
                        CookingMethod.SAUTE_SABZI, CookingMethod.ROAST_BAKE -> 0.82
                        else -> 0.90
                    }
                    RetentionGroup.MEAT_POULTRY, RetentionGroup.FISH -> 0.75
                    RetentionGroup.DAIRY -> if (method == CookingMethod.CURRY_PRESSURE) 0.92 else 0.95
                    RetentionGroup.EGG -> 0.95
                    RetentionGroup.NUT_SEED -> 0.96
                    RetentionGroup.OIL_FAT -> 1.0
                    else -> 1.0
                }
            }
            est += grams * yf
        }
        return est.roundToInt().coerceAtLeast(1)
    }

    /**
     * Executes the complete 4-Step FAO/INFOODS Mixed Method calculation:
     * 1. Classifies each ingredient's food group & raw/cooked state
     * 2. Applies USDA Release 6 True Retention (%TR) at the ingredient level
     * 3. Adjusts the recipe's Water nutrient column by ΔW = W_cooked - W_raw
     * 4. Normalizes every nutrient per 100g of final cooked dish weight
     */
    fun computeMixedMethodRecipe(
        ingredients: List<Pair<FoodItem, Int>>,
        servings: Int,
        method: CookingMethod,
        measuredCookedGrams: Int?
    ): MixedMethodRecipeResult {
        val safeServings = servings.coerceIn(1, 20)
        val rawTotalGrams = ingredients.sumOf { it.second }.coerceAtLeast(1)
        val estCooked = estimateCookedWeightGrams(ingredients, method)
        val cookedGrams = (measuredCookedGrams?.takeIf { it > 0 } ?: estCooked).coerceAtLeast(1)

        val totalValues = HashMap<String, Double>()
        var rawCount = 0

        for ((food, grams) in ingredients) {
            val mult = grams / 100.0
            val isRaw = isRawIngredient(food)
            if (isRaw) rawCount++
            val group = classifyGroup(food)

            for ((k, v) in food.values) {
                val rf = if (isRaw) retentionFactor(group, method, k) else 1.0
                totalValues[k] = (totalValues[k] ?: 0.0) + (v * mult * rf)
            }
            // Fallback energy for oils where raw enerc is missing
            if ((food.values["enerc"] ?: 0.0) <= 0.0) {
                val eff = IfctMath.effectiveEnergyKjPer100(food)
                if (eff > 0.0) totalValues["enerc"] = (totalValues["enerc"] ?: 0.0) + eff * mult
            }
        }

        // Step 4A: Adjust Water nutrient by ΔW = W_cooked - W_raw (clamped >= 0)
        val deltaWater = (cookedGrams - rawTotalGrams).toDouble()
        val adjustedWater = ((totalValues["water"] ?: 0.0) + deltaWater).coerceAtLeast(0.0)
        if (adjustedWater > 0.0) totalValues["water"] = adjustedWater

        // Step 4B: Normalize per 100g of final cooked weight
        val scaleTo100Cooked = 100.0 / cookedGrams.toDouble()
        val valuesPer100Cooked = HashMap<String, Double>(totalValues.size)
        for ((k, v) in totalValues) {
            valuesPer100Cooked[k] = (v * scaleTo100Cooked).coerceAtLeast(0.0)
        }

        val perServGrams = (cookedGrams.toDouble() / safeServings).roundToInt().coerceAtLeast(1)
        val perServKcal = (((totalValues["enerc"] ?: 0.0) / 4.184) / safeServings).roundToInt()
        val perServProt = (totalValues["protcnt"] ?: 0.0) / safeServings
        val perServCarb = (totalValues["choavldf"] ?: 0.0) / safeServings
        val perServFat = (totalValues["fatce"] ?: 0.0) / safeServings

        return MixedMethodRecipeResult(
            valuesPer100Cooked = valuesPer100Cooked,
            cookedWeightGrams = cookedGrams,
            estimatedCookedGrams = estCooked,
            perServingGrams = perServGrams,
            perServingKcal = perServKcal,
            perServingProtG = perServProt,
            perServingCarbG = perServCarb,
            perServingFatG = perServFat,
            rawIngredientsCount = rawCount
        )
    }
}
