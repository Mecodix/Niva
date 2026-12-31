package com.niva.ui

import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.niva.data.IfctRepository
import com.niva.data.DsldHit
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.niva.data.DriveResult
import com.niva.data.GoogleDriveBackupService
import com.niva.data.LocalFolderBackupService
import com.niva.data.OnlineFoodSearchService
import java.time.LocalTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import com.niva.model.BioNudge
import com.niva.model.CookingMethod
import com.niva.model.RecipeRetentionEngine
import com.niva.model.FoodItem
import com.niva.model.GapSuggestion
import com.niva.model.IfctConstants
import com.niva.model.IfctDatabase
import com.niva.model.IfctMath
import com.niva.model.RatioCardData
import com.niva.model.MealSlot
import com.niva.model.ThaliEntry
import com.niva.model.UserBodyProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt
import kotlin.math.abs

enum class NivaTab { THALI, EXPLORE, MORE }
enum class SubRoute { NONE, THALI_DETAIL, CUSTOM, PROFILE, TRENDS, RECIPES }
enum class ExploreSubTab { OVERVIEW, ALL_NUTRIENTS }

@Immutable
data class DailyTrendPoint(
    val dateIso: String,
    val shortLabel: String,
    val kcal: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val microsMet: Int,
    val hasData: Boolean,
    val isPartial: Boolean = false
)

@Immutable
data class TrendExcessItem(
    val code: String,
    val name: String,
    val avgLabel: String,
    val limitLabel: String,
    val isSevere: Boolean = false
)

@Immutable
data class TrendsSummary(
    val windowDays: Int = 7,
    val daysLogged: Int = 0,
    val completeDays: Int = 0,
    val excludedPartialDays: Int = 0,
    val avgKcal: Int = 0,
    val avgProtG: Double = 0.0,
    val avgCarbG: Double = 0.0,
    val avgFatG: Double = 0.0,
    val avgFiberG: Double = 0.0,
    val avgMicrosMet: Int = 0,
    val points: List<DailyTrendPoint> = emptyList(),
    val chronicShortfalls: List<Triple<String, String, Int>> = emptyList(),
    val consistentWins: List<Triple<String, String, Int>> = emptyList(),
    val chronicExcess: List<TrendExcessItem> = emptyList()
)

@Immutable
data class WeightTrendPoint(
    val dateIso: String,
    val shortLabel: String,
    val scaleKg: Double?,
    val trendKg: Double
)

@Immutable
data class WeightAndTdeeSummary(
    val entriesCount: Int = 0,
    val latestScaleKg: Double? = null,
    val latestDateIso: String? = null,
    val latestTrendKg: Double? = null,
    val weeklyRateKg: Double? = null,
    val points: List<WeightTrendPoint> = emptyList(),
    val formulaTdee: Int = 0,
    val adaptiveTdee: Int? = null,
    val adaptiveConfidence: String = "",
    val calibrationNote: String? = null,
    val suggestedTargetKcal: Int? = null,
    val recentEntries: List<Pair<String, Double>> = emptyList()
)

@Immutable
data class AppUpdateInfo(
    val latestVersion: String,
    val downloadUrl: String,
    val releaseNotes: String
)

data class NivaUiState(
    val isLoading: Boolean = true,
    val db: IfctDatabase? = null,
    val allFoods: List<FoodItem> = emptyList(),
    val indbCount: Int = 1014,
    val usdaCount: Int = 8217,
    val localSearchResults: List<FoodItem> = emptyList(),
    val usdaVersion: String = "2026-10-29",
    val rulesVersion: String = "2025.1",
    val isSyncingRules: Boolean = false,
    val githubRepo: String = "Mecodix/Niva",
    val isSyncingUsda: Boolean = false,
    val foodsByCode: Map<String, FoodItem> = emptyMap(),
    val customFoods: List<FoodItem> = emptyList(),

    // Navigation
    val activeTab: NivaTab = NivaTab.THALI,
    val subRoute: SubRoute = SubRoute.NONE,
    val exploreSubTab: ExploreSubTab = ExploreSubTab.OVERVIEW,

    // Appearance (persisted)
    val themeMode: String = "dimmed",
    val spiceAccent: String = "saffron",
    val showAppearanceSheet: Boolean = false,

    // Search Dropdown (Offline IFCT + Live USDA + Live Packaged India)
    val searchQuery: String = "",
    val recipePickerMode: Boolean = false,
    val recipeIngredientDetailMode: Boolean = false,
    val recipeIngredientExistingGrams: Int? = null,
    val recipeDraftGramsByCode: Map<String, Int> = emptyMap(),
    val recipePreviewFood: FoodItem? = null,
    val pendingRecipeIngredient: Pair<FoodItem, Int>? = null,
    val searchDietFilter: String = "all",
    val searchSource: String = "all",
    val cachedOnlineFoods: List<FoodItem> = emptyList(),
    val onlineResults: List<FoodItem> = emptyList(),
    val dsldResults: List<DsldHit> = emptyList(),
    val loadingDsldId: String? = null,
    val customEditSeed: FoodItem? = null,
    val customEditingCode: String? = null,
    val isSearchingOnline: Boolean = false,
    val isLookingUpBarcode: Boolean = false,
    val localBackupFolderUri: String? = null,
    val localBackupFolderName: String? = null,
    val localBackupLastSaved: String? = null,
    val isSavingLocalBackup: Boolean = false,
    val pendingExistingBackupSummary: String? = null,
    val pendingExistingBackupSource: String? = null,
    val loggedDaysCount: Int = 0,
    val driveAutoBackupEnabled: Boolean = false,
    val driveLastSynced: String? = null,
    val isSyncingDrive: Boolean = false,
    val isCheckingAppUpdate: Boolean = false,
    val appUpdateInfo: AppUpdateInfo? = null,
    val showAppUpdateDialog: Boolean = false,
    val apkDownloadProgress: Float? = null,
    val apkDownloadLabel: String? = null,
    val onlineError: String? = null,


    // Explore state (empty selectedCode opens the Search & Recents hub)
    val selectedCode: String = "",
    val recentFoodCodes: List<String> = emptyList(),
    val lastGramsByCode: Map<String, Int> = emptyMap(),
    val grams: Int = 100,
    val useKcal: Boolean = true,
    val hideZeros: Boolean = true,
    val expandRegional: Boolean = false,
    val openChapters: Set<String> = setOf("proximates", "vitamins", "minerals"),
    val openDetailChapters: Set<String> = setOf("proximates", "vitamins", "minerals"),

    // Daily Thali (per-date)
    val selectedDateIso: String = LocalDate.now().toString(),
    val selectedDateLabel: String = "Today",
    val gapsExpanded: Boolean = false,
    val thali: List<ThaliEntry> = emptyList(),
    val activeMealSlot: MealSlot = MealSlot.defaultForCurrentHour(),
    val profileKey: String = "male_sed",
    val rdaStandard: String = "icmr",
    val bodyProfile: UserBodyProfile = UserBodyProfile(),

    // Smart Gap-Closer filters
    val gapDiet: String = "veg",
    val focusedGapNutrient: String? = null,
    val gapCalBudget: Int = 250,
    val skippedGapCodes: Set<String> = emptySet(),

    // Precomputed Thali aggregates
    val thaliTotals: Map<String, Double> = emptyMap(),
    val thaliReportedNutrients: Set<String> = emptySet(),
    val thaliNutrientCoverage: Map<String, Int> = emptyMap(),
    val nutrientOverrides: Map<String, Map<String, Double>> = emptyMap(),
    val thaliRatios: List<RatioCardData> = emptyList(),
    val activeInsight: Pair<RatioCardData, String>? = null,
    val microsMetCount: Int = 0,
    val microsTrackedCount: Int = IfctConstants.CORE_MICROS.size,
    val microScorePct: Int = 0,
    val topDeficits: List<Pair<String, Int>> = emptyList(),
    val gapSuggestions: List<GapSuggestion> = emptyList(),
    val bioNudges: List<BioNudge> = emptyList(),
    val prevDayPreview: String? = null,

    // Multi-Day Nutrition Trends
    val trendsWindowDays: Int = 7,
    val trendsSummary: TrendsSummary = TrendsSummary(),
    val weightTdeeSummary: WeightAndTdeeSummary = WeightAndTdeeSummary(),
    val openRecipeEditorOnEnter: Boolean = false,
    val openCustomEditorOnEnter: Boolean = false,

    // Toast / Undo Feedback
    val snackMessage: String? = null,
    val snackHasUndo: Boolean = false,
    val lastRestoredEntryKey: String? = null
)

class NivaViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = IfctRepository(app)
    private val _ui = MutableStateFlow(
        NivaUiState(
            themeMode = repo.loadThemeMode(),
            spiceAccent = repo.loadSpiceAccent()
        )
    )
    val ui: StateFlow<NivaUiState> = _ui.asStateFlow()

    private var lastRemoved: Triple<Int, ThaliEntry, String>? = null
    private data class DeletedCustomSnapshot(
        val index: Int,
        val food: FoodItem,
        val dateIso: String,
        val entries: List<ThaliEntry>
    )
    private var lastDeletedCustom: DeletedCustomSnapshot? = null
    private data class NavSnapshot(
        val activeTab: NivaTab,
        val subRoute: SubRoute,
        val selectedCode: String,
        val grams: Int,
        val exploreSubTab: ExploreSubTab
    )
    private val navBackStack = ArrayDeque<NavSnapshot>()

    private fun pushNavSnapshot(s: NivaUiState) {
        navBackStack.addLast(
            NavSnapshot(
                activeTab = s.activeTab,
                subRoute = s.subRoute,
                selectedCode = s.selectedCode,
                grams = s.grams,
                exploreSubTab = s.exploreSubTab
            )
        )
        while (navBackStack.size > 24) navBackStack.removeFirst()
    }
    private var onlineSearchJob: Job? = null
    private var deferredClearSearchJob: Job? = null
    private var localSearchJob: Job? = null
    @Volatile private var cachedHistory14Date: LocalDate? = null
    @Volatile private var cachedHistory14: List<Pair<LocalDate, List<ThaliEntry>>>? = null

    private fun invalidateHistoryCache() {
        cachedHistory14Date = null
        cachedHistory14 = null
    }

    private fun collectRecipeIngredientCodes(customFoods: List<FoodItem>): Set<String> {
        val out = HashSet<String>()
        for (f in customFoods) {
            val raw = f.recipeMeta ?: continue
            runCatching {
                val arr = org.json.JSONObject(raw).optJSONArray("ing") ?: return@runCatching
                for (i in 0 until arr.length()) {
                    val code = arr.optJSONObject(i)?.optString("c", "")?.trim().orEmpty()
                    if (code.isNotEmpty()) out.add(code)
                }
            }
        }
        return out
    }
    private var autoDriveSyncJob: Job? = null
    private var apkDownloadJob: Job? = null
    private var stepDateJob: Job? = null

    init {
        viewModelScope.launch {
            val db = repo.loadDatabase()
            val stats = repo.loadCatalogStats()
            val rules = repo.loadNutritionRules()
            IfctConstants.activeRules = rules
            val ghRepo = repo.loadGithubRepo()
            val custom = repo.loadCustomFoods()
            val cachedOnline = repo.loadCachedOnlineFoods()
            val todayIso = LocalDate.now().toString()
            val (thali, loggedDays, historyCodes) = withContext(Dispatchers.IO) {
                val t = repo.loadThaliForDate(todayIso)
                val cnt = repo.countLoggedDays()
                val codes = collectHistoryCodes(35, t)
                Triple(t, cnt, codes)
            }
            val profileKey = repo.loadProfileKey()
            val rdaStandard = repo.loadRdaStandard()
            IfctConstants.activeRdaStandard = rdaStandard
            val bodyProfile = repo.loadBodyProfile()
            IfctConstants.activeBodyProfile = bodyProfile
            val themeMode = repo.loadThemeMode()
            val spiceAccent = repo.loadSpiceAccent()
            val localUri = repo.loadLocalBackupFolderUri()
            val localName = repo.loadLocalBackupFolderName()
            val localSaved = repo.loadLocalBackupLastSaved()
            val driveAuto = repo.loadDriveAutoBackupEnabled()
            val driveLast = repo.loadDriveLastSynced()
            val recentCodes = repo.loadRecentFoodCodes()
            val lastGramsMap = HashMap<String, Int>()
            repo.loadHistoryRange(LocalDate.now(), 14).forEach { (_, dayEntries) ->
                dayEntries.forEach { e -> lastGramsMap[e.code] = e.grams }
            }
            thali.forEach { e -> lastGramsMap[e.code] = e.grams }

            val mergedFoods = buildList {
                addAll(custom)
                addAll(cachedOnline)
                addAll(db.foods)
            }
            val fullLookup = HashMap<String, FoodItem>(mergedFoods.size + 64)
            mergedFoods.forEach { fullLookup[it.code] = it }

            // Hydrate INDB/USDA foods referenced in logs, recent searches, AND saved recipe ingredients
            val recipeIngCodes = collectRecipeIngredientCodes(custom)
            val neededCodes = (historyCodes + recentCodes + recipeIngCodes).filter { it !in fullLookup }
            if (neededCodes.isNotEmpty()) {
                fullLookup.putAll(repo.getCatalogFoodsByCodes(neededCodes))
            }
            val overrides = repo.loadNutrientOverrides()
            overrides.forEach { (fc, ovMap) ->
                fullLookup[fc]?.let { f -> fullLookup[fc] = f.copy(values = f.values + ovMap) }
            }
            val validThali = thali.filter { fullLookup.containsKey(it.code) }

            val base = NivaUiState(
                isLoading = false,
                db = db,
                allFoods = mergedFoods,
                indbCount = stats.indbCount,
                usdaCount = stats.usdaCount,
                usdaVersion = stats.usdaVersion,
                rulesVersion = rules.version,
                githubRepo = ghRepo,
                foodsByCode = fullLookup,
                nutrientOverrides = overrides,
                customFoods = custom,
                cachedOnlineFoods = cachedOnline,
                recentFoodCodes = recentCodes,
                lastGramsByCode = lastGramsMap,
                thali = validThali,
                profileKey = profileKey,
                rdaStandard = rdaStandard,
                bodyProfile = bodyProfile,
                themeMode = themeMode,
                spiceAccent = spiceAccent,
                localBackupFolderUri = localUri,
                localBackupFolderName = localName,
                localBackupLastSaved = localSaved,
                loggedDaysCount = loggedDays,
                driveAutoBackupEnabled = driveAuto,
                driveLastSynced = driveLast
            )
            val initial = recomputeThaliMetrics(base)
            _ui.value = initial.copy(trendsSummary = buildTrendsSummary(initial, 7), weightTdeeSummary = buildWeightAndTdeeSummary(initial))
            triggerLocalSearch()

            if (repo.shouldAutoCheckUsda()) {
                repo.markUsdaCheckedNow()
                val updatedRules = repo.syncNutritionRulesFromGitHub(ghRepo, rules.version)
                if (updatedRules != null) {
                    IfctConstants.activeRules = updatedRules
                    _ui.update { s -> recomputeThaliMetrics(s.copy(rulesVersion = updatedRules.version)) }
                }
                val updated = repo.syncUsdaFromGitHub(ghRepo, stats.usdaVersion)
                if (updated != null) {
                    applyUpdatedUsda(updated.first, updated.second, showToast = false)
                }
            }
        }
    }

    private fun recomputeThaliMetrics(state: NivaUiState): NivaUiState {
        val db = state.db ?: return state
        val totals = HashMap<String, Double>()
        val reported = HashSet<String>(64)
        val coverage = HashMap<String, Int>(16)
        val seenFoodCodes = HashSet<String>(state.thali.size + 4)
        for (entry in state.thali) {
            val food = state.foodsByCode[entry.code] ?: continue
            val mult = entry.grams / 100.0
            for ((k, v) in food.values) {
                reported.add(k)
                totals[k] = (totals[k] ?: 0.0) + v * mult
            }
            if (seenFoodCodes.add(food.code)) {
                for (code in IfctConstants.CORE_MICROS) {
                    if (IfctMath.isFoodUntestedForNutrient(food, code)) {
                        coverage[code] = (coverage[code] ?: 0) + 1
                    }
                }
                if (IfctMath.isFoodUntestedForNutrient(food, "choln")) {
                    coverage["choln"] = (coverage["choln"] ?: 0) + 1
                }
            }
            // Fallback energy for oils where raw enerc is missing
            if ((food.values["enerc"] ?: 0.0) <= 0.0) {
                val eff = IfctMath.effectiveEnergyKjPer100(food)
                if (eff > 0.0) {
                    reported.add("enerc")
                    totals["enerc"] = (totals["enerc"] ?: 0.0) + eff * mult
                }
            }
        }

        if (state.thali.isNotEmpty()) {
            // IFCT plant foods omit vitb12 from values map; track it so B12 gaps surface on IFCT-only days
            reported.add("vitb12")
        }
        val trackedCodes = if (state.thali.isEmpty()) {
            IfctConstants.CORE_MICROS
        } else {
            IfctConstants.CORE_MICROS.filter { it in reported }.ifEmpty { IfctConstants.CORE_MICROS }
        }
        var met = 0
        var cappedSum = 0.0
        for (c in trackedCodes) {
            val rda = IfctMath.getRdaInfo(c, totals[c] ?: 0.0, db.nutrientsByCode[c], state.profileKey, true, trpVal = totals["trp"] ?: 0.0)
            val pctVal = rda?.pct ?: 0.0
            if (pctVal.roundToInt() >= 100) met++
            cappedSum += (pctVal / 100.0).coerceIn(0.0, 1.0)
        }
        val microScore = ((cappedSum / trackedCodes.size.coerceAtLeast(1)) * 100.0).roundToInt().coerceIn(0, 100)

        val nonZero = db.nutrients.count {
            it.code !in IfctConstants.HIDDEN_AGGREGATE_CODES && (totals[it.code] ?: 0.0) > 0.0
        }
        val ratios = IfctMath.computeRatios(db.nutrientsByCode, state.profileKey, state.useKcal, isWholeDay = true) { totals[it] ?: 0.0 }

        val thaliCodes = state.thali.map { it.code }.toSet()
        val (deficits, suggestions) = IfctMath.computeGapSuggestions(
            allFoods = state.allFoods,
            thaliCodes = thaliCodes,
            totals = totals,
            nutrientsByCode = db.nutrientsByCode,
            profileKey = state.profileKey,
            dietFilter = state.gapDiet,
            calBudget = state.gapCalBudget,
            skippedCodes = state.skippedGapCodes,
            reportedNutrients = if (state.thali.isEmpty()) null else reported,
            bodyProfile = state.bodyProfile,
            focusNutrient = state.focusedGapNutrient,
            recentFoodCodes = state.recentFoodCodes.toSet()
        )
        val nudges = IfctMath.computeBioNudges(totals, db.nutrientsByCode, state.profileKey, state.useKcal, entries = state.thali, foodsByCode = state.foodsByCode)
        val prevPreview = if (state.thali.isEmpty()) {
            computePrevDayPreview(state.selectedDateIso, state.foodsByCode)
        } else null

        return state.copy(
            thaliTotals = totals,
            thaliReportedNutrients = reported,
            thaliNutrientCoverage = coverage,
            thaliRatios = ratios,
            microsMetCount = met,
            microsTrackedCount = trackedCodes.size,
            microScorePct = microScore,
            topDeficits = deficits,
            gapSuggestions = suggestions,
            bioNudges = nudges,
            prevDayPreview = prevPreview
        )
    }

    private fun computePrevDayPreview(selectedDateIso: String, foodsByCode: Map<String, FoodItem>): String? {
        val curDate = runCatching { LocalDate.parse(selectedDateIso) }.getOrNull() ?: return null
        val prev = repo.findMostRecentLoggedDay(curDate) ?: return null
        val (prevDate, prevEntries) = prev
        val valid = prevEntries.filter { foodsByCode.containsKey(it.code) }
        if (valid.isEmpty()) return null
        val prevKcal = valid.sumOf { e ->
            val f = foodsByCode[e.code] ?: return@sumOf 0.0
            IfctMath.effectiveEnergyKjPer100(f) * (e.grams / 100.0) / 4.184
        }.roundToInt()
        val itemWord = if (valid.size == 1) "item" else "items"
        val dateLabel = formatDateLabel(prevDate)
        return "$dateLabel — ${valid.size} $itemWord, ${String.format(Locale.US, "%,d", prevKcal)} kcal"
    }

    // --- Navigation ---
    fun selectTab(tab: NivaTab) {
        navBackStack.clear()
        if (tab == NivaTab.MORE) {
            val summary = buildTrendsSummary(_ui.value, 7)
            _ui.update { it.copy(activeTab = tab, subRoute = SubRoute.NONE, recipePickerMode = false, trendsSummary = summary) }
            scheduleDeferredSearchClear()
        } else if (tab == NivaTab.EXPLORE) {
            deferredClearSearchJob?.cancel()
            _ui.update {
                val clearDetail = it.activeTab == NivaTab.EXPLORE && it.selectedCode.isNotEmpty()
                it.copy(
                    activeTab = tab,
                    subRoute = SubRoute.NONE,
                    recipePickerMode = false,
                    selectedCode = if (clearDetail) "" else it.selectedCode,
                    expandRegional = false
                )
            }
            val cur = _ui.value
            if (cur.selectedCode.isEmpty() && cur.localSearchResults.isEmpty() && cur.searchSource != "packaged" && cur.searchSource != "supplements") {
                triggerLocalSearch()
            }
        } else {
            _ui.update { it.copy(activeTab = tab, subRoute = SubRoute.NONE, recipePickerMode = false) }
            scheduleDeferredSearchClear()
        }
    }

    fun openNewRecipeDirectly() {
        val cur = _ui.value
        if (cur.subRoute != SubRoute.RECIPES) pushNavSnapshot(cur)
        _ui.update { it.copy(subRoute = SubRoute.RECIPES, openRecipeEditorOnEnter = true) }
    }

    fun openNewCustomFoodDirectly() {
        val cur = _ui.value
        if (cur.subRoute != SubRoute.CUSTOM) pushNavSnapshot(cur)
        _ui.update { it.copy(subRoute = SubRoute.CUSTOM, customEditSeed = null, customEditingCode = null, openCustomEditorOnEnter = true) }
    }

    fun openNewCustomFoodWithName(prefillName: String) {
        val trimmed = prefillName.trim()
        if (trimmed.isEmpty()) {
            openNewCustomFoodDirectly()
            return
        }
        val cur = _ui.value
        if (cur.subRoute != SubRoute.CUSTOM) pushNavSnapshot(cur)
        val blankSeed = FoodItem(
            code = "",
            name = trimmed,
            scientificName = "",
            localNames = "",
            groupName = "Custom",
            regions = 0,
            tags = "vegetarian veg",
            values = emptyMap(),
            errors = emptyMap(),
            defaultGrams = 100
        )
        _ui.update {
            it.copy(
                subRoute = SubRoute.CUSTOM,
                customEditSeed = blankSeed,
                customEditingCode = null,
                openCustomEditorOnEnter = true,
                recipePickerMode = false
            )
        }
    }

    fun consumeDirectEditorFlags() {
        _ui.update { it.copy(openRecipeEditorOnEnter = false, openCustomEditorOnEnter = false) }
    }

    fun openSubRoute(route: SubRoute) {
        val cur = _ui.value
        if (cur.subRoute != route || cur.selectedCode.isNotEmpty()) pushNavSnapshot(cur)
        if (route == SubRoute.TRENDS) {
            val summary = buildTrendsSummary(cur, cur.trendsWindowDays)
            val wtSummary = buildWeightAndTdeeSummary(cur)
            _ui.update { it.copy(subRoute = route, selectedCode = "", trendsSummary = summary, weightTdeeSummary = wtSummary) }
        } else {
            _ui.update { it.copy(subRoute = route, selectedCode = "") }
        }
    }

    fun setTrendsWindow(days: Int) {
        val summary = buildTrendsSummary(_ui.value, days)
        _ui.update { it.copy(trendsWindowDays = days, trendsSummary = summary) }
    }

    private fun buildTrendsSummary(s: NivaUiState, windowDays: Int): TrendsSummary {
        val db = s.db ?: return TrendsSummary(windowDays = windowDays)
        val endDate = try { LocalDate.parse(s.selectedDateIso) } catch (_: Exception) { LocalDate.now() }
        val today = LocalDate.now()
        val targets = IfctMath.effectiveTargets(s.profileKey, s.bodyProfile)
        val history = repo.loadHistoryRange(endDate, windowDays)
        val dayFmt = DateTimeFormatter.ofPattern("EEE", Locale.US)
        val numFmt = DateTimeFormatter.ofPattern("d MMM", Locale.US)

        data class DayAggregate(
            val point: DailyTrendPoint,
            val totals: Map<String, Double>,
            val isPartial: Boolean
        )

        val dayAggs = ArrayList<DayAggregate>(history.size)
        val points = ArrayList<DailyTrendPoint>(history.size)
        val windowReported = HashSet<String>(64)

        for ((date, entries) in history) {
            val validEntries = entries.filter { s.foodsByCode.containsKey(it.code) }
            val label = if (windowDays <= 7) date.format(dayFmt) else date.format(numFmt)
            if (validEntries.isEmpty()) {
                points.add(DailyTrendPoint(date.toString(), label, 0, 0.0, 0.0, 0.0, 0.0, 0, false, false))
                continue
            }
            val dayTotals = HashMap<String, Double>()
            for (e in validEntries) {
                val f = s.foodsByCode[e.code] ?: continue
                val mult = e.grams / 100.0
                for ((k, v) in f.values) {
                    windowReported.add(k)
                    dayTotals[k] = (dayTotals[k] ?: 0.0) + v * mult
                }
                if ((f.values["enerc"] ?: 0.0) <= 0.0) {
                    val eff = IfctMath.effectiveEnergyKjPer100(f)
                    if (eff > 0.0) dayTotals["enerc"] = (dayTotals["enerc"] ?: 0.0) + eff * mult
                }
            }
            val kcal = ((dayTotals["enerc"] ?: 0.0) / 4.184).roundToInt()
            val prot = dayTotals["protcnt"] ?: 0.0
            val carb = dayTotals["choavldf"] ?: 0.0
            val fat = dayTotals["fatce"] ?: 0.0
            val fib = dayTotals["fibtg"] ?: 0.0
            var met = 0
            for (c in IfctConstants.CORE_MICROS) {
                val rda = IfctMath.getRdaInfo(c, dayTotals[c] ?: 0.0, db.nutrientsByCode[c], s.profileKey, true, trpVal = dayTotals["trp"] ?: 0.0)
                if ((rda?.pct ?: 0.0).roundToInt() >= 100) met++
            }
            // Exclude in-progress today (<65% kcal target) or tiny partial logs (<35% kcal target) from averages
            val partialThreshold = if (date == today) (targets.kcalTarget * 0.65).roundToInt() else (targets.kcalTarget * 0.35).roundToInt()
            val isPartial = kcal < partialThreshold.coerceAtLeast(350)
            val pt = DailyTrendPoint(date.toString(), label, kcal, prot, carb, fat, fib, met, true, isPartial)
            points.add(pt)
            dayAggs.add(DayAggregate(pt, dayTotals, isPartial))
        }

        val loggedDays = dayAggs.size
        if (loggedDays == 0) return TrendsSummary(windowDays = windowDays, points = points)

        val completeAggs = dayAggs.filter { !it.isPartial }
        val activeAggs = if (completeAggs.isNotEmpty()) completeAggs else dayAggs
        val denom = activeAggs.size.toDouble()
        val excludedPartial = if (completeAggs.isNotEmpty()) loggedDays - completeAggs.size else 0

        val sumNutrients = HashMap<String, Double>()
        var sumKcal = 0.0
        var sumProt = 0.0
        var sumCarb = 0.0
        var sumFat = 0.0
        var sumFib = 0.0
        var sumMicrosMet = 0
        for (agg in activeAggs) {
            sumKcal += agg.point.kcal
            sumProt += agg.point.proteinG
            sumCarb += agg.point.carbsG
            sumFat += agg.point.fatG
            sumFib += agg.point.fiberG
            sumMicrosMet += agg.point.microsMet
            for (c in IfctConstants.CORE_MICROS) {
                sumNutrients[c] = (sumNutrients[c] ?: 0.0) + (agg.totals[c] ?: 0.0)
            }
            for (extra in listOf("trp", "na", "fasat", "retol")) {
                sumNutrients[extra] = (sumNutrients[extra] ?: 0.0) + (agg.totals[extra] ?: 0.0)
            }
        }

        val avgKcalInt = (sumKcal / denom).roundToInt()
        val shortfalls = ArrayList<Triple<String, String, Int>>()
        val wins = ArrayList<Triple<String, String, Int>>()
        val excesses = ArrayList<TrendExcessItem>()

        // 1. Chronic Excess Watchlist (WHO / AHA / IOM UL)
        val avgNaG = (sumNutrients["na"] ?: 0.0) / denom
        if ("na" in windowReported && avgNaG > 2.0) {
            val mg = (avgNaG * 1000.0).roundToInt()
            excesses.add(
                TrendExcessItem(
                    code = "na",
                    name = "Sodium",
                    avgLabel = "${String.format(Locale.US, "%,d", mg)} mg/day",
                    limitLabel = "WHO ≤2,000 mg",
                    isSevere = mg >= 2500
                )
            )
        }
        val avgFasatG = (sumNutrients["fasat"] ?: 0.0) / denom
        if ("fasat" in windowReported && avgKcalInt > 0) {
            val satPct = (avgFasatG * 9.0 / avgKcalInt.toDouble()) * 100.0
            if (satPct > 10.0) {
                excesses.add(
                    TrendExcessItem(
                        code = "fasat",
                        name = "Saturated Fat",
                        avgLabel = "${String.format(Locale.US, "%.1f", satPct)}% kcal",
                        limitLabel = "WHO <10%",
                        isSevere = satPct >= 13.0
                    )
                )
            }
        }
        val avgRetolG = (sumNutrients["retol"] ?: 0.0) / denom
        if (avgRetolG > IfctConstants.activeRules.retinolUlUg * 1e-6) {
            val ug = (avgRetolG * 1e6).roundToInt()
            excesses.add(
                TrendExcessItem(
                    code = "retol",
                    name = "Preformed Vit A",
                    avgLabel = "${String.format(Locale.US, "%,d", ug)} µg/day",
                    limitLabel = "UL 3,000 µg",
                    isSevere = true
                )
            )
        }

        // 2. Core Micronutrients: Shortfalls (<85%), On Track (>=85%), and UL Excesses
        for (c in IfctConstants.CORE_MICROS) {
            if (c == "na" || c !in windowReported) continue
            val avgVal = (sumNutrients[c] ?: 0.0) / denom
            val avgTrp = (sumNutrients["trp"] ?: 0.0) / denom
            val meta = db.nutrientsByCode[c]
            val rda = IfctMath.getRdaInfo(c, avgVal, meta, s.profileKey, true, trpVal = avgTrp)
            val pct = (rda?.pct ?: 0.0).roundToInt()
            val name = IfctMath.commonNutrientName(c, meta?.name ?: c).substringBefore(" (")
            if (rda?.overUl == true && c !in IfctConstants.WHOLE_FOOD_UL_EXEMPT) {
                val fmt = IfctMath.formatNutrient(c, avgVal, meta, true)
                excesses.add(
                    TrendExcessItem(
                        code = c,
                        name = name,
                        avgLabel = "${fmt.value} ${fmt.unit}/day",
                        limitLabel = "Above UL",
                        isSevere = true
                    )
                )
            }
            if (pct < 85) {
                shortfalls.add(Triple(c, name, pct))
            } else {
                wins.add(Triple(c, name, pct))
            }
        }
        val unassayed = setOf("biot", "mo", "cr")
        shortfalls.sortWith(compareBy<Triple<String, String, Int>> { if (it.first in unassayed) 1 else 0 }.thenBy { it.third })
        wins.sortByDescending { it.third }

        return TrendsSummary(
            windowDays = windowDays,
            daysLogged = loggedDays,
            completeDays = completeAggs.size,
            excludedPartialDays = excludedPartial,
            avgKcal = avgKcalInt,
            avgProtG = sumProt / denom,
            avgCarbG = sumCarb / denom,
            avgFatG = sumFat / denom,
            avgFiberG = sumFib / denom,
            avgMicrosMet = (sumMicrosMet.toDouble() / denom).roundToInt(),
            points = points,
            chronicShortfalls = shortfalls,
            consistentWins = wins,
            chronicExcess = excesses
        )
    }

    /**
     * Research-backed Body Weight Trend (Holt Double Exponential Smoothing with linear gap interpolation)
     * + Adaptive TDEE engine (Forbes/Hall body-comp energy density + partial-day filtering + confidence blending).
     */
    private fun buildWeightAndTdeeSummary(s: NivaUiState): WeightAndTdeeSummary {
        val bp = s.bodyProfile
        val targets = IfctMath.effectiveTargets(s.profileKey, bp)
        val formulaTdee = targets.tdee.takeIf { it > 0 } ?: targets.kcalTarget
        val bmr = targets.bmr.takeIf { it > 0 } ?: (formulaTdee * 0.65).roundToInt()

        val rawWeights = repo.loadAllWeightLogs()
        if (rawWeights.isEmpty()) {
            return WeightAndTdeeSummary(formulaTdee = formulaTdee)
        }

        val parsed = rawWeights.mapNotNull { (iso, kg) ->
            try { LocalDate.parse(iso) to kg } catch (_: Exception) { null }
        }.sortedBy { it.first }
        if (parsed.isEmpty()) {
            return WeightAndTdeeSummary(formulaTdee = formulaTdee)
        }

        val rawByDate = HashMap<LocalDate, Double>(parsed.size)
        parsed.forEach { (d, w) -> rawByDate[d] = w }

        val firstDate = parsed.first().first
        val lastDate = parsed.last().first
        val today = LocalDate.now()
        val endDate = if (lastDate.isAfter(today)) lastDate else today
        val totalSpan = (endDate.toEpochDay() - firstDate.toEpochDay()).toInt().coerceAtMost(180)
        val rawStartDate = endDate.minusDays(totalSpan.toLong())
        val startDate = if (rawStartDate.isAfter(lastDate)) lastDate else rawStartDate

        // 1. Build daily interpolated series from startDate..lastDate, damping extreme single-day typos (>4 kg jump)
        val knownDays = parsed.filter { !it.first.isBefore(startDate) }
        val dailyScale = LinkedHashMap<LocalDate, Double?>()
        val dailyInterp = LinkedHashMap<LocalDate, Double>()

        var kIdx = 0
        var curDate = startDate
        while (!curDate.isAfter(lastDate)) {
            val exact = rawByDate[curDate]
            dailyScale[curDate] = exact
            if (exact != null) {
                dailyInterp[curDate] = exact
                while (kIdx < knownDays.size && !knownDays[kIdx].first.isAfter(curDate)) kIdx++
            } else {
                val prev = knownDays.getOrNull((kIdx - 1).coerceAtLeast(0))
                val next = knownDays.getOrNull(kIdx)
                val interp = when {
                    prev != null && next != null -> {
                        val span = (next.first.toEpochDay() - prev.first.toEpochDay()).coerceAtLeast(1L).toDouble()
                        val frac = (curDate.toEpochDay() - prev.first.toEpochDay()).toDouble() / span
                        prev.second + (next.second - prev.second) * frac
                    }
                    prev != null -> prev.second
                    next != null -> next.second
                    else -> parsed.last().second
                }
                dailyInterp[curDate] = interp
            }
            curDate = curDate.plusDays(1)
        }

        // 2. Holt's Double Exponential Smoothing (alpha = 0.14, beta = 0.05, damped slope phi = 0.92)
        val alpha = 0.14
        val beta = 0.05
        val phi = 0.92
        if (dailyInterp.isEmpty()) {
            dailyInterp[lastDate] = parsed.last().second
        }
        val trendByDate = LinkedHashMap<LocalDate, Double>(dailyInterp.size)
        var level = dailyInterp.values.first()
        var slope = 0.0
        var isFirst = true
        for ((d, obsRaw) in dailyInterp) {
            if (isFirst) {
                level = obsRaw
                slope = 0.0
                trendByDate[d] = level
                isFirst = false
                continue
            }
            // Dampen single-day scale outlier (>3.5 kg away from current trend) so a typo doesn't break the curve
            val obs = if (abs(obsRaw - level) > 3.5) level + (obsRaw - level).coerceIn(-1.5, 1.5) else obsRaw
            val prevLevel = level
            level = alpha * obs + (1.0 - alpha) * (prevLevel + phi * slope)
            slope = beta * (level - prevLevel) + (1.0 - beta) * (phi * slope)
            trendByDate[d] = level
        }

        val latestTrend = trendByDate[lastDate] ?: parsed.last().second
        val weeklyRate = if (parsed.size >= 2 && (lastDate.toEpochDay() - firstDate.toEpochDay()) >= 3L) {
            slope * 7.0
        } else null

        val chartFmt = DateTimeFormatter.ofPattern("d MMM", Locale.US)
        val chartStart = lastDate.minusDays(29)
        val chartPoints = trendByDate.entries
            .filter { !it.key.isBefore(chartStart) }
            .map { (d, tr) ->
                WeightTrendPoint(
                    dateIso = d.toString(),
                    shortLabel = d.format(chartFmt),
                    scaleKg = dailyScale[d],
                    trendKg = tr
                )
            }

        // 3. Adaptive TDEE over rolling 28-day window ending at lastDate (or today)
        val windowStart = lastDate.minusDays(27)
        val windowWeighIns = parsed.filter { !it.first.isBefore(windowStart) && !it.first.isAfter(lastDate) }
        val weightSpanDays = if (windowWeighIns.size >= 2) {
            (windowWeighIns.last().first.toEpochDay() - windowWeighIns.first().first.toEpochDay()).toInt()
        } else 0

        val foodHistory = repo.loadHistoryRange(lastDate, 28)
        val completeIntakes = ArrayList<Double>()
        for ((date, entries) in foodHistory) {
            if (windowWeighIns.isNotEmpty() && date.isBefore(windowWeighIns.first().first)) continue
            val validEntries = entries.filter { s.foodsByCode.containsKey(it.code) }
            if (validEntries.isEmpty()) continue
            var dayKj = 0.0
            for (e in validEntries) {
                val f = s.foodsByCode[e.code] ?: continue
                val mult = e.grams / 100.0
                val kj = f.values["enerc"] ?: 0.0
                dayKj += (if (kj > 0.0) kj else IfctMath.effectiveEnergyKjPer100(f)) * mult
            }
            val kcal = (dayKj / 4.184).roundToInt()
            val partialThreshold = if (date == today) (targets.kcalTarget * 0.65).roundToInt() else (targets.kcalTarget * 0.35).roundToInt()
            if (kcal >= partialThreshold.coerceAtLeast(350)) {
                completeIntakes.add(kcal.toDouble())
            }
        }

        val minWeighIns = 4
        val minSpanDays = 12
        val minFoodDays = 8

        var adaptiveTdee: Int? = null
        var confidence = "Calibrating"
        var calibrationNote: String? = null
        var suggestedTarget: Int? = null

        if (windowWeighIns.size >= minWeighIns && weightSpanDays >= minSpanDays && completeIntakes.size >= minFoodDays) {
            val startTrend = trendByDate[windowWeighIns.first().first] ?: windowWeighIns.first().second
            val endTrend = trendByDate[windowWeighIns.last().first] ?: windowWeighIns.last().second
            val deltaKgPerDay = (endTrend - startTrend) / weightSpanDays.toDouble()
            val avgIntake = completeIntakes.average()

            // Forbes' Law / Hall dynamic tissue energy density (9,500 kcal/kg FM vs 1,020 kcal/kg FFM)
            val validBf = bp.bodyFatPct?.takeIf { it.isFinite() && it in 4.0..60.0 }
            val kcalPerKg = if (validBf != null) {
                val fmKg = (latestTrend * (validBf / 100.0)).coerceAtLeast(3.0)
                val pFfm = 10.4 / (10.4 + fmKg)
                (1.0 - pFfm) * 9500.0 + pFfm * 1020.0
            } else {
                7700.0
            }

            val rawImplied = avgIntake - (deltaKgPerDay * kcalPerKg)
            val minPhys = (bmr * 0.95).coerceAtLeast(1050.0)
            val maxPhys = (bmr * 2.50).coerceAtMost(5500.0)
            val clampedImplied = rawImplied
                .coerceIn(formulaTdee - 500.0, formulaTdee + 500.0)
                .coerceIn(minPhys, maxPhys)

            val blendWeight = ((completeIntakes.size - 6) / 14.0).coerceIn(0.35, 1.0)
            val blended = (formulaTdee * (1.0 - blendWeight) + clampedImplied * blendWeight).roundToInt()
            adaptiveTdee = blended
            confidence = if (completeIntakes.size >= 18 && weightSpanDays >= 20 && windowWeighIns.size >= 6) {
                "High"
            } else {
                "Medium"
            }

            val isFem = bp.sex == "female"
            val floorKcal = if (isFem) 1200 else 1500
            val pace = bp.paceKgPerWeek.coerceIn(0.15, 0.8)
            suggestedTarget = when (bp.goal) {
                "lose" -> {
                    val maxSafePace = (latestTrend * 0.01).coerceIn(0.25, 0.8)
                    val def = (pace.coerceAtMost(maxSafePace) * (kcalPerKg / 7.0)).roundToInt().coerceAtMost((blended * 0.30).roundToInt())
                    (blended - def).coerceAtLeast(floorKcal)
                }
                "gain" -> {
                    val sur = (pace * 800.0).roundToInt().coerceAtMost((blended * 0.25).roundToInt())
                    blended + sur
                }
                else -> blended
            }
        } else {
            val needW = (minWeighIns - windowWeighIns.size).coerceAtLeast(0)
            val needF = (minFoodDays - completeIntakes.size).coerceAtLeast(0)
            val needD = (minSpanDays - weightSpanDays).coerceAtLeast(0)
            calibrationNote = when {
                needW > 0 && needF > 0 -> "Log $needW more weigh-ins and $needF full food days to calibrate"
                needW > 0 -> "Log $needW more weigh-ins across 2+ weeks to calibrate"
                needF > 0 -> "Log $needF more full food days to calibrate real burn"
                needD > 0 -> "Keep logging for $needD more days to lock in your real burn"
                else -> "Calibrating your real daily burn"
            }
        }

        return WeightAndTdeeSummary(
            entriesCount = parsed.size,
            latestScaleKg = parsed.last().second,
            latestDateIso = parsed.last().first.toString(),
            latestTrendKg = latestTrend,
            weeklyRateKg = weeklyRate,
            points = chartPoints,
            formulaTdee = formulaTdee,
            adaptiveTdee = adaptiveTdee,
            adaptiveConfidence = confidence,
            calibrationNote = calibrationNote,
            suggestedTargetKcal = suggestedTarget,
            recentEntries = parsed.takeLast(7).reversed().map { it.first.toString() to it.second }
        )
    }

    fun logWeight(dateIso: String, weightKg: Double) {
        val clean = weightKg.coerceIn(25.0, 250.0)
        repo.saveWeightLog(dateIso, clean)
        val cur = _ui.value
        val latest = repo.loadAllWeightLogs().lastOrNull()
        val updatedBp = if (latest != null && latest.first == dateIso) {
            cur.bodyProfile.copy(weightKg = clean).also {
                repo.saveBodyProfile(it)
                IfctConstants.activeBodyProfile = it
            }
        } else cur.bodyProfile
        scheduleAutoDriveSync()
        _ui.update { s ->
            val next = recomputeThaliMetrics(s.copy(bodyProfile = updatedBp))
            next.copy(
                trendsSummary = buildTrendsSummary(next, next.trendsWindowDays),
                weightTdeeSummary = buildWeightAndTdeeSummary(next),
                snackMessage = "Logged ${String.format(Locale.US, "%.1f", clean)} kg",
                snackHasUndo = false
            )
        }
    }

    fun deleteWeight(dateIso: String) {
        repo.deleteWeightLog(dateIso)
        scheduleAutoDriveSync()
        _ui.update { s ->
            s.copy(
                weightTdeeSummary = buildWeightAndTdeeSummary(s),
                snackMessage = "Weigh-in removed",
                snackHasUndo = false
            )
        }
    }

    fun applyAdaptiveTdeeTarget() {
        val cur = _ui.value
        val suggested = cur.weightTdeeSummary.suggestedTargetKcal ?: return
        val nextBp = cur.bodyProfile.copy(usePersonal = true, customKcal = suggested)
        repo.saveBodyProfile(nextBp)
        IfctConstants.activeBodyProfile = nextBp
        scheduleAutoDriveSync()
        _ui.update { s ->
            val next = recomputeThaliMetrics(s.copy(bodyProfile = nextBp))
            next.copy(
                trendsSummary = buildTrendsSummary(next, next.trendsWindowDays),
                weightTdeeSummary = buildWeightAndTdeeSummary(next),
                snackMessage = "Daily target updated to ${String.format(Locale.US, "%,d", suggested)} kcal",
                snackHasUndo = false
            )
        }
    }

    /** 1-tap Copy Previous Day (finds yesterday or most recent logged day within 7 days). */
    fun copyPreviousDayToCurrent() {
        val cur = _ui.value
        val curDate = try { LocalDate.parse(cur.selectedDateIso) } catch (_: Exception) { LocalDate.now() }
        val prev = repo.findMostRecentLoggedDay(curDate)
        if (prev == null) {
            _ui.update { it.copy(snackMessage = "No recent day found to copy", snackHasUndo = false) }
            return
        }
        val (prevDate, prevEntries) = prev
        val valid = prevEntries
            .filter { cur.foodsByCode.containsKey(it.code) }
            .map { it.copy(eaten = false) }
        if (valid.isEmpty()) {
            _ui.update { it.copy(snackMessage = "No recent foods found to copy", snackHasUndo = false) }
            return
        }
        val prevLabel = formatDateLabel(prevDate)
        repo.saveThaliForDate(cur.selectedDateIso, valid)
        _ui.update { s ->
            recomputeThaliMetrics(
                s.copy(
                    thali = valid,
                    snackMessage = "Copied ${valid.size} foods from $prevLabel",
                    snackHasUndo = false
                )
            )
        }
    }

    /** Saves a multi-ingredient Recipe using the FAO/INFOODS Mixed Method (USDA Release 6 %TR + Cooked Weight Yield). */
    fun saveMultiIngredientRecipe(
        name: String,
        servings: Int,
        ingredients: List<Pair<FoodItem, Int>>,
        cookingMethod: CookingMethod = CookingMethod.RAW,
        measuredCookedGrams: Int? = null,
        addToLogNow: Boolean = true,
        editingCode: String? = null
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || ingredients.isEmpty()) return
        val safeServings = servings.coerceIn(1, 20)
        val calc = RecipeRetentionEngine.computeMixedMethodRecipe(
            ingredients = ingredients,
            servings = safeServings,
            method = cookingMethod,
            measuredCookedGrams = measuredCookedGrams
        )
        val perServingGrams = calc.perServingGrams

        val ingDiets = ingredients.map { IfctMath.getDietLabel(it.first.tags) }
        val recipeDiet = when {
            "Meat" in ingDiets -> "nonveg"
            "Fish" in ingDiets -> "fishetarian"
            "Egg" in ingDiets -> "eggetarian"
            else -> "vegetarian veg"
        }

        val metaJson = JSONObject().apply {
            put("s", safeServings)
            put("m", cookingMethod.id)
            put("cw", measuredCookedGrams ?: 0)
            val arr = JSONArray()
            ingredients.forEach { (f, g) -> arr.put(JSONObject().put("c", f.code).put("g", g)) }
            put("ing", arr)
        }.toString()

        val ingSummary = ingredients.take(4).joinToString(", ") { "${it.first.name.substringBefore(",")} ${it.second}g" }
        val itemCode = editingCode ?: "REC_${System.currentTimeMillis()}"
        val item = FoodItem(
            code = itemCode,
            name = cleanName,
            scientificName = "${calc.cookedWeightGrams}g total, $safeServings serv",
            localNames = ingSummary,
            groupName = "My Recipe",
            regions = 1,
            tags = recipeDiet,
            values = calc.valuesPer100Cooked,
            errors = emptyMap(),
            defaultGrams = perServingGrams,
            recipeMeta = metaJson
        )

        var persistedCustom: List<FoodItem>? = null
        var persistedDate: String? = null
        var persistedThali: List<ThaliEntry>? = null

        _ui.update { s ->
            val oldItem = if (editingCode != null) s.customFoods.firstOrNull { it.code == editingCode } else null
            val nextCustom = if (editingCode != null && oldItem != null) {
                s.customFoods.map { if (it.code == editingCode) item else it }
            } else {
                listOf(item) + s.customFoods
            }
            val merged = buildList {
                addAll(nextCustom)
                addAll(s.cachedOnlineFoods)
                s.db?.foods?.let { addAll(it) }
            }
            val fullLookup = mergeLookup(s.foodsByCode, merged)
            var thaliSynced = false
            val nextThali = when {
                addToLogNow -> {
                    thaliSynced = true
                    s.thali + ThaliEntry(item.code, perServingGrams, meal = s.activeMealSlot.id)
                }
                oldItem != null && oldItem.defaultGrams != perServingGrams &&
                    s.thali.any { it.code == item.code && it.grams == oldItem.defaultGrams } -> {
                    thaliSynced = true
                    s.thali.map { e ->
                        if (e.code == item.code && e.grams == oldItem.defaultGrams) e.copy(grams = perServingGrams) else e
                    }
                }
                else -> s.thali
            }
            persistedCustom = nextCustom
            persistedDate = if (thaliSynced) s.selectedDateIso else null
            persistedThali = if (thaliSynced) nextThali else null
            val msg = when {
                addToLogNow -> "Saved & logged $cleanName to ${s.activeMealSlot.label}"
                thaliSynced -> "Updated $cleanName & today's log"
                oldItem != null -> "Updated $cleanName"
                else -> "Saved $cleanName"
            }
            recomputeThaliMetrics(
                s.copy(
                    customFoods = nextCustom,
                    allFoods = merged,
                    foodsByCode = fullLookup,
                    thali = nextThali,
                    snackMessage = msg,
                    snackHasUndo = false
                )
            )
        }
        persistedCustom?.let { repo.saveCustomFoods(it) }
        val dIso = persistedDate
        val dThali = persistedThali
        if (dIso != null && dThali != null) repo.saveThaliForDate(dIso, dThali)
        if (persistedCustom != null) scheduleAutoDriveSync()
    }

    fun openInsightDetail(insight: RatioCardData, contextTitle: String) {
        _ui.update { it.copy(activeInsight = insight to contextTitle) }
    }

    fun closeInsightDetail() {
        _ui.update { it.copy(activeInsight = null) }
    }

    fun navigateBack(): Boolean {
        val cur = _ui.value
        if (cur.activeInsight != null) {
            _ui.update { it.copy(activeInsight = null) }
            return true
        }
        if (cur.showAppearanceSheet) {
            _ui.update { it.copy(showAppearanceSheet = false) }
            return true
        }
        if (cur.selectedCode.isNotEmpty()) {
            _ui.update {
                it.copy(
                    selectedCode = "",
                    expandRegional = false,
                    recipeIngredientDetailMode = false,
                    recipeIngredientExistingGrams = null
                )
            }
            return true
        }
        if (cur.recipePickerMode) {
            _ui.update {
                it.copy(
                    recipePickerMode = false,
                    recipeDraftGramsByCode = emptyMap()
                )
            }
            return true
        }
        if (navBackStack.isNotEmpty()) {
            val prev = navBackStack.removeLast()
            if (prev.subRoute != SubRoute.NONE) {
                // Returning to a Layer 1 sub-route (e.g. Full Day Nutrition, Trends):
                // clear any Food Detail opened on top and restore sub-route cleanly.
                _ui.update {
                    it.copy(
                        subRoute = prev.subRoute,
                        selectedCode = prev.selectedCode,
                        grams = prev.grams,
                        exploreSubTab = prev.exploreSubTab,
                        expandRegional = false
                    )
                }
            } else {
                // Returning to Layer 0 (Log, Foods, More): restore exact Layer 0 + Layer 1A state.
                _ui.update {
                    it.copy(
                        activeTab = prev.activeTab,
                        subRoute = SubRoute.NONE,
                        selectedCode = prev.selectedCode,
                        grams = prev.grams,
                        exploreSubTab = prev.exploreSubTab,
                        expandRegional = false
                    )
                }
                if (prev.activeTab != NivaTab.EXPLORE) {
                    scheduleDeferredSearchClear()
                } else {
                    deferredClearSearchJob?.cancel()
                }
            }
            return true
        }
        if (cur.subRoute != SubRoute.NONE) {
            _ui.update { it.copy(subRoute = SubRoute.NONE) }
            return true
        }
        if (cur.activeTab != NivaTab.THALI) {
            _ui.update { it.copy(activeTab = NivaTab.THALI) }
            scheduleDeferredSearchClear()
            return true
        }
        return false
    }

    // --- Search (Offline + Live On-The-Fly USDA & Open Food Facts India) ---
    private fun scheduleDeferredSearchClear() {
        deferredClearSearchJob?.cancel()
        deferredClearSearchJob = viewModelScope.launch {
            delay(280L)
            val cur = _ui.value
            if (cur.activeTab != NivaTab.EXPLORE && !cur.recipePickerMode) {
                clearSearchStateIfNeeded(refreshLocal = true)
            }
        }
    }

    private fun clearSearchStateIfNeeded(refreshLocal: Boolean = true) {
        val cur = _ui.value
        if (cur.searchQuery.isEmpty() && cur.onlineResults.isEmpty() && cur.dsldResults.isEmpty() && !cur.isSearchingOnline && cur.onlineError == null) {
            return
        }
        onlineSearchJob?.cancel()
        _ui.update {
            it.copy(
                searchQuery = "",
                onlineResults = emptyList(),
                dsldResults = emptyList(),
                isSearchingOnline = false,
                onlineError = null
            )
        }
        if (refreshLocal) {
            triggerLocalSearch(debounceMs = 0L)
        }
    }

    fun setSearchQuery(q: String) {
        deferredClearSearchJob?.cancel()
        _ui.update { it.copy(searchQuery = q) }
        triggerLocalSearch(debounceMs = if (q.isNotBlank()) 130L else 0L)
        triggerOnlineSearchIfNeeded()
    }

    private fun applyUpdatedUsda(newVer: String, newCount: Int, showToast: Boolean) {
        _ui.update { s ->
            s.copy(
                usdaVersion = newVer,
                usdaCount = newCount,
                isSyncingUsda = false,
                snackMessage = if (showToast) "USDA updated to $newVer ($newCount foods)" else s.snackMessage
            )
        }
        triggerLocalSearch()
    }

    fun setGithubRepo(repoSlug: String) {
        repo.saveGithubRepo(repoSlug)
        _ui.update { it.copy(githubRepo = repoSlug.trim()) }
    }

    fun checkUsdaUpdateNow() {
        val cur = _ui.value
        if (cur.isSyncingUsda) return
        _ui.update { it.copy(isSyncingUsda = true) }
        viewModelScope.launch {
            val updated = repo.syncUsdaFromGitHub(cur.githubRepo, cur.usdaVersion)
            if (updated != null) {
                applyUpdatedUsda(updated.first, updated.second, showToast = true)
            } else {
                _ui.update { it.copy(isSyncingUsda = false, snackMessage = "USDA ${cur.usdaVersion} is up to date") }
            }
        }
    }

    fun checkRulesUpdateNow() {
        val cur = _ui.value
        if (cur.isSyncingRules) return
        _ui.update { it.copy(isSyncingRules = true) }
        viewModelScope.launch {
            val updated = repo.syncNutritionRulesFromGitHub(cur.githubRepo, cur.rulesVersion)
            if (updated != null) {
                IfctConstants.activeRules = updated
                _ui.update { s ->
                    recomputeThaliMetrics(
                        s.copy(
                            rulesVersion = updated.version,
                            isSyncingRules = false,
                            snackMessage = "Guidelines updated to v${updated.version}"
                        )
                    )
                }
            } else {
                _ui.update { it.copy(isSyncingRules = false, snackMessage = "Guidelines v${cur.rulesVersion} are up to date") }
            }
        }
    }

    fun setSearchSource(source: String) {
        val qLen = _ui.value.searchQuery.trim().length
        if (source == "packaged" || source == "supplements") {
            _ui.update {
                it.copy(
                    searchSource = source,
                    onlineError = null,
                    onlineResults = emptyList(),
                    dsldResults = emptyList(),
                    localSearchResults = emptyList(),
                    isSearchingOnline = qLen >= 2
                )
            }
            triggerOnlineSearchIfNeeded(immediate = true)
        } else {
            val clearOnline = source != "all"
            _ui.update {
                it.copy(
                    searchSource = source,
                    onlineError = null,
                    onlineResults = if (clearOnline) emptyList() else it.onlineResults,
                    dsldResults = if (clearOnline) emptyList() else it.dsldResults,
                    isSearchingOnline = if (clearOnline) false else (source == "all" && qLen >= 3)
                )
            }
            triggerLocalSearch(debounceMs = 0L)
            triggerOnlineSearchIfNeeded(immediate = true)
        }
    }

    fun retryOnlineSearch() {
        triggerOnlineSearchIfNeeded(immediate = true)
    }

    private fun triggerOnlineSearchIfNeeded(immediate: Boolean = false) {
        onlineSearchJob?.cancel()
        val cur = _ui.value
        val src = cur.searchSource
        if (src != "all" && src != "packaged" && src != "supplements") {
            _ui.update { it.copy(isSearchingOnline = false, onlineError = null) }
            return
        }
        val q = cur.searchQuery.trim()
        val minLen = if (src == "all") 3 else 2
        if (q.length < minLen) {
            _ui.update { it.copy(isSearchingOnline = false, onlineResults = emptyList(), dsldResults = emptyList(), onlineError = null) }
            return
        }
        onlineSearchJob = viewModelScope.launch {
            if (!immediate) delay(if (src == "all") 400L else 450L)
            _ui.update { it.copy(isSearchingOnline = true, onlineError = null) }
            try {
                when (src) {
                    "all" -> {
                        coroutineScope {
                            val offDef = async {
                                try {
                                    OnlineFoodSearchService.searchPackagedIndia(q)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    emptyList()
                                }
                            }
                            val dsldDef = async {
                                try {
                                    OnlineFoodSearchService.searchNihDsld(q)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    emptyList()
                                }
                            }
                            val offRes = offDef.await()
                            val dsldRes = dsldDef.await()
                            _ui.update { it.copy(isSearchingOnline = false, onlineResults = offRes, dsldResults = dsldRes, onlineError = null) }
                        }
                    }
                    "supplements" -> {
                        val res = OnlineFoodSearchService.searchNihDsld(q)
                        _ui.update { it.copy(isSearchingOnline = false, dsldResults = res, onlineError = null) }
                    }
                    else -> {
                        val res = OnlineFoodSearchService.searchPackagedIndia(q)
                        _ui.update { it.copy(isSearchingOnline = false, onlineResults = res, onlineError = null) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (src == "all") {
                    _ui.update { it.copy(isSearchingOnline = false, onlineError = null) }
                } else {
                    val msg = e.message?.takeIf { it.isNotBlank() } ?: "Couldn't reach server. Check internet connection."
                    _ui.update { it.copy(isSearchingOnline = false, onlineError = msg) }
                }
            }
        }
    }

    fun openDsldInExplore(hit: DsldHit) {
        val pickForRecipe = _ui.value.recipePickerMode
        _ui.update { it.copy(loadingDsldId = hit.id) }
        viewModelScope.launch {
            try {
                val item = OnlineFoodSearchService.fetchNihDsldLabel(hit)
                ensureOnlineFoodCached(item)
                _ui.update { it.copy(loadingDsldId = null) }
                if (pickForRecipe) openFoodForRecipe(item) else openFoodInExplore(item.code)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(loadingDsldId = null, snackMessage = e.message ?: "Couldn't load supplement") }
            }
        }
    }

    fun addDsldToThali(hit: DsldHit) {
        _ui.update { it.copy(loadingDsldId = hit.id) }
        viewModelScope.launch {
            try {
                val item = OnlineFoodSearchService.fetchNihDsldLabel(hit)
                ensureOnlineFoodCached(item)
                _ui.update { it.copy(loadingDsldId = null) }
                addToThali(item.code, 100)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(loadingDsldId = null, snackMessage = e.message ?: "Couldn't add supplement") }
            }
        }
    }

    private fun ensureOnlineFoodCached(food: FoodItem) {
        var shouldPersist = false
        _ui.update { s ->
            if (s.foodsByCode.containsKey(food.code)) {
                shouldPersist = false
                return@update s
            }
            shouldPersist = true
            val nextCached = (listOf(food) + s.cachedOnlineFoods)
                .distinctBy { it.code }
            val merged = buildList {
                addAll(s.customFoods)
                addAll(nextCached)
                s.db?.foods?.let { addAll(it) }
            }
            s.copy(
                cachedOnlineFoods = nextCached,
                allFoods = merged,
                foodsByCode = mergeLookup(s.foodsByCode, merged)
            )
        }
        if (shouldPersist) {
            repo.saveCachedOnlineFood(food)
        }
    }

    fun openOnlineFoodInExplore(food: FoodItem) {
        ensureOnlineFoodCached(food)
        openFoodInExplore(food.code)
    }

    fun lookupBarcodeAndOpen(rawBarcode: String) {
        val clean = rawBarcode.filter { it.isDigit() }
        if (clean.length < 6) {
            _ui.update { it.copy(snackMessage = "Invalid barcode", snackHasUndo = false) }
            return
        }
        if (_ui.value.isLookingUpBarcode) return
        val pickForRecipe = _ui.value.recipePickerMode
        _ui.update { it.copy(isLookingUpBarcode = true) }
        viewModelScope.launch {
            try {
                val found = OnlineFoodSearchService.lookupBarcode(clean)
                if (found != null) {
                    ensureOnlineFoodCached(found)
                    if (pickForRecipe) {
                        _ui.update { it.copy(isLookingUpBarcode = false, snackMessage = "Found ${found.name}", snackHasUndo = false) }
                        openFoodForRecipe(found)
                    } else {
                        _ui.update { it.copy(isLookingUpBarcode = false, snackMessage = "Found ${found.name}", snackHasUndo = false) }
                        openFoodInExplore(found.code)
                    }
                } else {
                    _ui.update { it.copy(isLookingUpBarcode = false, snackMessage = "Barcode $clean not found in Open Food Facts", snackHasUndo = false) }
                }
            } catch (_: Exception) {
                _ui.update { it.copy(isLookingUpBarcode = false, snackMessage = "Couldn't reach Open Food Facts", snackHasUndo = false) }
            }
        }
    }

    fun addOnlineFoodToThali(food: FoodItem, grams: Int) {
        ensureOnlineFoodCached(food)
        addToThali(food.code, grams)
    }

    fun openRecipeIngredientPicker(existingGramsByCode: Map<String, Int> = emptyMap()) {
        onlineSearchJob?.cancel()
        _ui.update {
            it.copy(
                searchQuery = "",
                recipePickerMode = true,
                recipeIngredientDetailMode = false,
                recipeIngredientExistingGrams = null,
                recipeDraftGramsByCode = existingGramsByCode,
                onlineResults = emptyList(),
                isSearchingOnline = false,
                onlineError = null
            )
        }
        if (_ui.value.localSearchResults.isEmpty()) triggerLocalSearch()
    }

    fun openFoodForRecipe(food: FoodItem, existingGrams: Int? = null) {
        if (!_ui.value.foodsByCode.containsKey(food.code)) {
            ensureOnlineFoodCached(food)
        }
        val cur = _ui.value
        val resolvedExisting = existingGrams ?: cur.recipeDraftGramsByCode[food.code]
        val initialGrams = (resolvedExisting ?: IfctMath.realisticServingGrams(food)).coerceIn(1, 2000)
        _ui.update {
            it.copy(
                selectedCode = food.code,
                grams = initialGrams,
                exploreSubTab = ExploreSubTab.OVERVIEW,
                expandRegional = false,
                recipeIngredientDetailMode = true,
                recipeIngredientExistingGrams = resolvedExisting
            )
        }
    }

    fun confirmRecipeIngredient(food: FoodItem, grams: Int) {
        if (!_ui.value.foodsByCode.containsKey(food.code)) {
            ensureOnlineFoodCached(food)
        }
        onlineSearchJob?.cancel()
        _ui.update {
            it.copy(
                pendingRecipeIngredient = food to grams.coerceIn(1, 2000),
                selectedCode = "",
                expandRegional = false,
                recipePickerMode = false,
                recipeIngredientDetailMode = false,
                recipeIngredientExistingGrams = null,
                recipeDraftGramsByCode = emptyMap(),
                searchQuery = "",
                onlineResults = emptyList(),
                isSearchingOnline = false,
                onlineError = null
            )
        }
    }

    fun openRecipePreview(previewFood: FoodItem, perServingGrams: Int) {
        _ui.update {
            it.copy(
                recipePreviewFood = previewFood,
                selectedCode = previewFood.code,
                grams = perServingGrams.coerceIn(1, 2000),
                exploreSubTab = ExploreSubTab.OVERVIEW,
                expandRegional = false,
                recipeIngredientDetailMode = false,
                recipeIngredientExistingGrams = null
            )
        }
    }

    fun consumePendingRecipeIngredient() {
        _ui.update { it.copy(pendingRecipeIngredient = null) }
    }

    fun setSearchDietFilter(diet: String) {
        _ui.update { it.copy(searchDietFilter = diet) }
        val src = _ui.value.searchSource
        if (src != "packaged" && src != "supplements") {
            triggerLocalSearch(debounceMs = 0L)
        }
    }

    // --- Appearance ---
    fun toggleAppearanceSheet(show: Boolean) {
        _ui.update { it.copy(showAppearanceSheet = show) }
    }

    fun setThemeMode(mode: String) {
        repo.saveThemeMode(mode)
        _ui.update { it.copy(themeMode = mode) }
    }

    fun setSpiceAccent(accent: String) {
        repo.saveSpiceAccent(accent)
        _ui.update { it.copy(spiceAccent = accent) }
    }

    // --- Explore (clears search query automatically when selecting a food) ---
    fun openFoodInExplore(code: String, customGrams: Int? = null, mealSlot: MealSlot? = null) {
        val cur = _ui.value
        val food = cur.foodsByCode[code] ?: return
        if (cur.subRoute == SubRoute.NONE) {
            navBackStack.clear()
        }
        val targetMeal = mealSlot ?: cur.activeMealSlot
        val existingInThali = cur.thali.firstOrNull { it.code == code && it.meal == targetMeal.id }
            ?: cur.thali.firstOrNull { it.code == code }
        val g = customGrams ?: existingInThali?.grams ?: cur.lastGramsByCode[code] ?: IfctMath.realisticServingGrams(food)
        _ui.update {
            it.copy(
                selectedCode = code,
                grams = g,
                activeMealSlot = targetMeal,
                recipePickerMode = false,
                recipeIngredientDetailMode = false,
                recipeIngredientExistingGrams = null,
                recipeDraftGramsByCode = emptyMap(),
                recipePreviewFood = null,
                expandRegional = false
            )
        }
    }

    fun setGrams(g: Int) {
        _ui.update { it.copy(grams = g.coerceIn(1, 2000)) }
    }

    fun toggleKcal() {
        _ui.update { it.copy(useKcal = !it.useKcal) }
    }

    fun setExploreSubTab(tab: ExploreSubTab) {
        _ui.update { it.copy(exploreSubTab = tab) }
    }

    fun toggleHideZeros() {
        _ui.update { it.copy(hideZeros = !it.hideZeros) }
    }

    fun toggleChapter(chapterId: String, isDetail: Boolean = false) {
        _ui.update { s ->
            if (isDetail) {
                val next = if (chapterId in s.openDetailChapters) s.openDetailChapters - chapterId else s.openDetailChapters + chapterId
                s.copy(openDetailChapters = next)
            } else {
                val next = if (chapterId in s.openChapters) s.openChapters - chapterId else s.openChapters + chapterId
                s.copy(openChapters = next)
            }
        }
    }


    // --- Date Switcher (< Today >) & Eaten Checkmark ---
    private fun formatDateLabel(date: LocalDate): String {
        val today = LocalDate.now()
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            today.plusDays(1) -> "Tomorrow"
            else -> date.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
        }
    }

    private fun switchToDate(targetDate: LocalDate, isToday: Boolean) {
        stepDateJob?.cancel()
        val nextIso = targetDate.toString()
        val label = if (isToday) "Today" else formatDateLabel(targetDate)
        val rawLoaded = repo.loadThaliForDate(nextIso)
        val missing = rawLoaded.map { it.code }.filter { it !in _ui.value.foodsByCode }
        if (missing.isEmpty()) {
            _ui.update { s ->
                val loaded = rawLoaded.filter { s.foodsByCode.containsKey(it.code) }
                recomputeThaliMetrics(
                    s.copy(
                        selectedDateIso = nextIso,
                        selectedDateLabel = label,
                        thali = loaded,
                        snackMessage = null,
                        snackHasUndo = false
                    )
                )
            }
        } else {
            stepDateJob = viewModelScope.launch {
                val fetched = repo.getCatalogFoodsByCodes(missing)
                ensureActive()
                _ui.update { s ->
                    val nextLookup = if (fetched.isEmpty()) s.foodsByCode else s.foodsByCode + fetched
                    val loaded = rawLoaded.filter { nextLookup.containsKey(it.code) }
                    recomputeThaliMetrics(
                        s.copy(
                            foodsByCode = nextLookup,
                            selectedDateIso = nextIso,
                            selectedDateLabel = label,
                            thali = loaded,
                            snackMessage = null,
                            snackHasUndo = false
                        )
                    )
                }
            }
        }
    }

    fun stepDate(deltaDays: Long) {
        val cur = runCatching { LocalDate.parse(_ui.value.selectedDateIso) }.getOrElse { LocalDate.now() }
        val next = cur.plusDays(deltaDays)
        switchToDate(next, isToday = next == LocalDate.now())
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        if (_ui.value.selectedDateIso == today.toString()) return
        switchToDate(today, isToday = true)
    }

    fun toggleThaliItemEaten(code: String, meal: String? = null) {
        var persistedDate: String? = null
        var persistedList: List<ThaliEntry>? = null
        _ui.update { s ->
            val list = s.thali.map { if (it.code == code && (meal == null || it.meal == meal)) it.copy(eaten = !it.eaten) else it }
            persistedDate = s.selectedDateIso
            persistedList = list
            s.copy(thali = list)
        }
        val dIso = persistedDate
        val dList = persistedList
        if (dIso != null && dList != null) {
            cachedHistory14 = null
            repo.saveThaliForDate(dIso, dList)
            scheduleAutoDriveSync()
        }
    }

    fun toggleGapsExpanded() {
        _ui.update { it.copy(gapsExpanded = !it.gapsExpanded) }
    }

    // --- Thali CRUD + Meal Slots + Reorder + Swipe Undo ---
    fun setActiveMealSlot(slot: MealSlot) {
        _ui.update { s ->
            val existingInSlot = s.thali.firstOrNull { it.code == s.selectedCode && it.meal == slot.id }
            if (existingInSlot != null && s.activeTab == NivaTab.EXPLORE) {
                s.copy(activeMealSlot = slot, grams = existingInSlot.grams)
            } else {
                s.copy(activeMealSlot = slot)
            }
        }
        val cur = _ui.value
        if (cur.activeTab == NivaTab.EXPLORE && cur.selectedCode.isEmpty() && cur.searchQuery.isBlank() && cur.searchSource != "packaged" && cur.searchSource != "supplements") {
            triggerLocalSearch(debounceMs = 0L)
        }
    }

    fun openSearchForMeal(slot: MealSlot) {
        deferredClearSearchJob?.cancel()
        val cur = _ui.value
        if (cur.activeTab != NivaTab.EXPLORE || cur.selectedCode.isNotEmpty() || cur.subRoute != SubRoute.NONE) {
            pushNavSnapshot(cur)
        }
        onlineSearchJob?.cancel()
        _ui.update {
            it.copy(
                activeMealSlot = slot,
                activeTab = NivaTab.EXPLORE,
                subRoute = SubRoute.NONE,
                selectedCode = "",
                recipePickerMode = false,
                searchQuery = "",
                onlineResults = emptyList(),
                dsldResults = emptyList(),
                isSearchingOnline = false,
                onlineError = null
            )
        }
        triggerLocalSearch(debounceMs = 0L, overrideMealSlot = slot)
    }

    fun addToThali(code: String, grams: Int, meal: MealSlot = _ui.value.activeMealSlot) {
        val clamped = grams.coerceIn(1, 2000)
        var persistedDate: String? = null
        var persistedList: List<ThaliEntry>? = null
        _ui.update { s ->
            val food = s.foodsByCode[code] ?: return@update s
            val list = s.thali.toMutableList()
            val idx = list.indexOfFirst { it.code == code && it.meal == meal.id }
            val msg: String
            val qtyLabel = IfctMath.formatQuantity(food, clamped)
            if (idx >= 0) {
                list[idx] = list[idx].copy(grams = clamped)
                msg = "Updated ${food.name} (${meal.label}), $qtyLabel"
            } else {
                list.add(ThaliEntry(code, clamped, eaten = false, meal = meal.id))
                msg = "Added ${food.name} to ${meal.label}, $qtyLabel"
            }
            persistedDate = s.selectedDateIso
            persistedList = list
            val nextLastGrams = HashMap(s.lastGramsByCode).apply { put(code, clamped) }
            val updatedRecent = (listOf(code) + s.recentFoodCodes.filter { it != code }).take(15)
            repo.saveRecentFoodCodes(updatedRecent)
            recomputeThaliMetrics(s.copy(thali = list, lastGramsByCode = nextLastGrams, recentFoodCodes = updatedRecent, snackMessage = msg, snackHasUndo = false))
        }
        val dIso = persistedDate
        val dList = persistedList
        if (dIso != null && dList != null) {
            invalidateHistoryCache()
            repo.saveThaliForDate(dIso, dList)
            scheduleAutoDriveSync()
            if (_ui.value.selectedCode == code && _ui.value.searchQuery.isNotEmpty()) {
                clearSearchStateIfNeeded(refreshLocal = true)
            }
        }
    }

    fun setThaliItemGrams(code: String, newGrams: Int, meal: String? = null) {
        val clamped = newGrams.coerceIn(1, 2000)
        var persistedDate: String? = null
        var persistedList: List<ThaliEntry>? = null
        _ui.update { s ->
            val cur = s.thali.firstOrNull { it.code == code && (meal == null || it.meal == meal) }
            if (cur == null || cur.grams == clamped) {
                persistedDate = null
                persistedList = null
                return@update s
            }
            val list = s.thali.map { if (it.code == code && (meal == null || it.meal == meal)) it.copy(grams = clamped) else it }
            persistedDate = s.selectedDateIso
            persistedList = list
            val nextLastGrams = HashMap(s.lastGramsByCode).apply { put(code, clamped) }
            recomputeThaliMetrics(s.copy(thali = list, lastGramsByCode = nextLastGrams))
        }
        val dIso = persistedDate
        val dList = persistedList
        if (dIso != null && dList != null) {
            invalidateHistoryCache()
            repo.saveThaliForDate(dIso, dList)
            scheduleAutoDriveSync()
        }
    }

    fun moveThaliItemInMeal(mealId: String, fromMealIndex: Int, toMealIndex: Int) {
        var persistedDate: String? = null
        var persistedList: List<ThaliEntry>? = null
        _ui.update { s ->
            val mealGlobalIndices = s.thali.indices.filter { MealSlot.fromId(s.thali[it].meal).id == mealId }
            if (fromMealIndex !in mealGlobalIndices.indices || toMealIndex !in mealGlobalIndices.indices || fromMealIndex == toMealIndex) {
                persistedDate = null
                persistedList = null
                return@update s
            }
            val mealItems = mealGlobalIndices.map { s.thali[it] }.toMutableList()
            val moved = mealItems.removeAt(fromMealIndex)
            mealItems.add(toMealIndex, moved)
            val nextList = s.thali.toMutableList()
            mealGlobalIndices.forEachIndexed { pos, globalIdx ->
                nextList[globalIdx] = mealItems[pos]
            }
            persistedDate = s.selectedDateIso
            persistedList = nextList
            s.copy(thali = nextList)
        }
        val dIso = persistedDate
        val dList = persistedList
        if (dIso != null && dList != null) {
            repo.saveThaliForDate(dIso, dList)
            scheduleAutoDriveSync()
        }
    }

    fun removeFromThali(code: String, meal: String? = null) {
        var pendingUndo: Triple<Int, ThaliEntry, String>? = null
        var persistedDate: String? = null
        var persistedList: List<ThaliEntry>? = null
        _ui.update { s ->
            val idx = s.thali.indexOfFirst { it.code == code && (meal == null || it.meal == meal) }
            if (idx < 0) {
                pendingUndo = null
                persistedDate = null
                persistedList = null
                return@update s
            }
            val removed = s.thali[idx]
            pendingUndo = Triple(idx, removed, s.selectedDateIso)
            val foodName = s.foodsByCode[code]?.name ?: "Food"
            val list = s.thali.toMutableList().apply { removeAt(idx) }
            persistedDate = s.selectedDateIso
            persistedList = list
            recomputeThaliMetrics(s.copy(thali = list, snackMessage = "Removed $foodName", snackHasUndo = true))
        }
        pendingUndo?.let {
            lastDeletedCustom = null
            lastRemoved = it
        }
        val dIso = persistedDate
        val dList = persistedList
        if (dIso != null && dList != null) {
            repo.saveThaliForDate(dIso, dList)
            invalidateHistoryCache()
            scheduleAutoDriveSync()
        }
    }

    fun scheduleRemoveFromThali(code: String, meal: String? = null, dateIso: String, delayMs: Long = 175L) {
        viewModelScope.launch {
            delay(delayMs)
            if (_ui.value.selectedDateIso == dateIso) {
                removeFromThali(code, meal)
            } else {
                val existing = repo.loadThaliForDate(dateIso)
                val idx = existing.indexOfFirst { it.code == code && (meal == null || it.meal == meal) }
                if (idx >= 0) {
                    val removed = existing[idx]
                    val next = existing.toMutableList().apply { removeAt(idx) }
                    lastDeletedCustom = null
                    lastRemoved = Triple(idx, removed, dateIso)
                    repo.saveThaliForDate(dateIso, next)
                    invalidateHistoryCache()
                    scheduleAutoDriveSync()
                    val foodName = _ui.value.foodsByCode[code]?.name ?: "Food"
                    _ui.update { it.copy(snackMessage = "Removed $foodName", snackHasUndo = true) }
                }
            }
        }
    }

    fun undoRemoveFromThali() {
        val deletedCustom = lastDeletedCustom
        if (deletedCustom != null) {
            lastDeletedCustom = null
            val (cIdx, foodItem, deletedDateIso, restoredEntries) = deletedCustom
            var persistedCustom: List<FoodItem>? = null
            var persistedDate: String? = null
            var persistedThali: List<ThaliEntry>? = null
            var restoreOtherDate = false
            _ui.update { s ->
                if (s.customFoods.any { it.code == foodItem.code }) {
                    return@update s.copy(snackMessage = null, snackHasUndo = false)
                }
                val nextCustom = s.customFoods.toMutableList().apply {
                    add(cIdx.coerceIn(0, size), foodItem)
                }
                val merged = buildList {
                    addAll(nextCustom)
                    addAll(s.cachedOnlineFoods)
                    s.db?.foods?.let { addAll(it) }
                }
                val sameDate = s.selectedDateIso == deletedDateIso
                val nextThali = if (sameDate && restoredEntries.isNotEmpty()) s.thali + restoredEntries else s.thali
                persistedCustom = nextCustom
                if (sameDate && restoredEntries.isNotEmpty()) {
                    persistedDate = deletedDateIso
                    persistedThali = nextThali
                } else if (restoredEntries.isNotEmpty()) {
                    restoreOtherDate = true
                }
                recomputeThaliMetrics(
                    s.copy(
                        customFoods = nextCustom,
                        allFoods = merged,
                        foodsByCode = mergeLookup(s.foodsByCode, merged),
                        thali = nextThali,
                        snackMessage = null,
                        snackHasUndo = false
                    )
                )
            }
            persistedCustom?.let { repo.saveCustomFoods(it) }
            val dIso = persistedDate
            val dThali = persistedThali
            if (dIso != null && dThali != null) {
                repo.saveThaliForDate(dIso, dThali)
                invalidateHistoryCache()
            } else if (restoreOtherDate && restoredEntries.isNotEmpty()) {
                val existing = repo.loadThaliForDate(deletedDateIso)
                repo.saveThaliForDate(deletedDateIso, existing + restoredEntries)
                invalidateHistoryCache()
            }
            if (persistedCustom != null) scheduleAutoDriveSync()
            triggerLocalSearch()
            return
        }
        val (idx, entry, dateIso) = lastRemoved ?: return
        lastRemoved = null
        val restoredKey = "${dateIso}_${entry.meal}_${entry.code}"
        var persistedDate: String? = null
        var persistedList: List<ThaliEntry>? = null
        _ui.update { s ->
            if (s.selectedDateIso != dateIso || s.thali.any { it.code == entry.code && it.meal == entry.meal }) {
                persistedDate = null
                persistedList = null
                return@update s.copy(snackMessage = null, snackHasUndo = false)
            }
            val list = s.thali.toMutableList()
            list.add(idx.coerceIn(0, list.size), entry)
            persistedDate = s.selectedDateIso
            persistedList = list
            recomputeThaliMetrics(
                s.copy(
                    thali = list,
                    snackMessage = null,
                    snackHasUndo = false,
                    lastRestoredEntryKey = restoredKey
                )
            )
        }
        val dIso = persistedDate
        val dList = persistedList
        if (dIso != null && dList != null) {
            repo.saveThaliForDate(dIso, dList)
            invalidateHistoryCache()
            scheduleAutoDriveSync()
            viewModelScope.launch {
                delay(650L)
                _ui.update { s ->
                    if (s.lastRestoredEntryKey == restoredKey) s.copy(lastRestoredEntryKey = null) else s
                }
            }
        }
    }

    // --- Gap-Closer Filters ---
    fun setGapDiet(diet: String) {
        _ui.update { s -> recomputeThaliMetrics(s.copy(gapDiet = diet, skippedGapCodes = emptySet())) }
    }

    fun setGapCalBudget(budget: Int) {
        _ui.update { s -> recomputeThaliMetrics(s.copy(gapCalBudget = budget, skippedGapCodes = emptySet())) }
    }

    fun toggleGapFocus(nutrientCode: String) {
        _ui.update { s ->
            val next = if (s.focusedGapNutrient == nutrientCode) null else nutrientCode
            recomputeThaliMetrics(s.copy(focusedGapNutrient = next, skippedGapCodes = emptySet()))
        }
    }

    fun skipGapSuggestion(code: String) {
        _ui.update { s -> recomputeThaliMetrics(s.copy(skippedGapCodes = s.skippedGapCodes + code)) }
    }

    // --- Profile ---
    fun setRdaStandard(std: String) {
        val clean = if (std in setOf("icmr", "nih", "efsa")) std else "icmr"
        repo.saveRdaStandard(clean); scheduleAutoDriveSync()
        IfctConstants.activeRdaStandard = clean
        _ui.update { s -> recomputeThaliMetrics(s.copy(rdaStandard = clean, skippedGapCodes = emptySet())) }
    }

    fun setProfileKey(key: String) {
        repo.saveProfileKey(key)
        val nextBp = _ui.value.bodyProfile.copy(usePersonal = false)
        repo.saveBodyProfile(nextBp)
        IfctConstants.activeBodyProfile = nextBp
        _ui.update { s -> recomputeThaliMetrics(s.copy(profileKey = key, bodyProfile = nextBp)) }
    }

    fun updateBodyProfile(transform: (UserBodyProfile) -> UserBodyProfile) {
        val next = transform(_ui.value.bodyProfile)
        repo.saveBodyProfile(next); scheduleAutoDriveSync()
        IfctConstants.activeBodyProfile = next
        _ui.update { s -> recomputeThaliMetrics(s.copy(bodyProfile = next)) }
    }

    // --- Custom Foods ---

    fun clearCustomEditSeed() {
        _ui.update { it.copy(customEditSeed = null, customEditingCode = null) }
    }

    private fun nextCustomFoodCode(): String =
        "CUST_${UUID.randomUUID().toString().replace("-", "").take(10)}"

    fun saveFullCustomFood(
        existingCode: String?,
        name: String,
        servingGrams: Int,
        isTablet: Boolean,
        dietTags: String,
        valuesPer100: Map<String, Double>,
        addToThaliNow: Boolean
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val serv = if (isTablet) 100 else servingGrams.coerceIn(1, 1000)
        val code = existingCode ?: nextCustomFoodCode()

        val item = FoodItem(
            code = code,
            name = cleanName,
            scientificName = if (isTablet) "Custom, 1 tablet" else "Custom, ${serv}g serving",
            localNames = "",
            groupName = if (isTablet) "Supplements" else "My Custom Foods",
            regions = 0,
            tags = dietTags,
            values = valuesPer100.filterValues { it.isFinite() && it > 0.0 },
            errors = emptyMap(),
            defaultGrams = serv
        )

        var persistedCustom: List<FoodItem>? = null
        var persistedDate: String? = null
        var persistedThali: List<ThaliEntry>? = null

        _ui.update { s ->
            val nextCustom = listOf(item) + s.customFoods.filterNot { it.code == code }
            val merged = buildList {
                addAll(nextCustom)
                addAll(s.cachedOnlineFoods)
                s.db?.foods?.let { addAll(it) }
            }
            val nextThali = if (addToThaliNow && s.thali.none { it.code == code && it.meal == s.activeMealSlot.id }) {
                s.thali + ThaliEntry(code, serv, meal = s.activeMealSlot.id)
            } else s.thali
            persistedCustom = nextCustom
            persistedDate = if (addToThaliNow) s.selectedDateIso else null
            persistedThali = if (addToThaliNow) nextThali else null
            recomputeThaliMetrics(
                s.copy(
                    customFoods = nextCustom,
                    allFoods = merged,
                    foodsByCode = mergeLookup(s.foodsByCode, merged),
                    thali = nextThali,
                    customEditSeed = null,
                    customEditingCode = null,
                    snackMessage = if (existingCode != null) "Updated $cleanName" else "Saved $cleanName",
                    snackHasUndo = false
                )
            )
        }
        persistedCustom?.let { repo.saveCustomFoods(it) }
        val dIso = persistedDate
        val dThali = persistedThali
        if (dIso != null && dThali != null) repo.saveThaliForDate(dIso, dThali)
        if (persistedCustom != null) scheduleAutoDriveSync()
        triggerLocalSearch()
    }

    fun deleteCustomFood(code: String) {
        var persistedCustom: List<FoodItem>? = null
        var persistedDate: String? = null
        var persistedThali: List<ThaliEntry>? = null

        _ui.update { s ->
            val idx = s.customFoods.indexOfFirst { it.code == code }
            val target = if (idx >= 0) s.customFoods[idx] else null
            val removedEntries = s.thali.filter { it.code == code }
            if (target != null) {
                lastRemoved = null
                lastDeletedCustom = DeletedCustomSnapshot(idx, target, s.selectedDateIso, removedEntries)
            }
            val nextCustom = s.customFoods.filterNot { it.code == code }
            val merged = buildList {
                addAll(nextCustom)
                addAll(s.cachedOnlineFoods)
                s.db?.foods?.let { addAll(it) }
            }
            val nextThali = s.thali.filterNot { it.code == code }
            persistedCustom = nextCustom
            persistedDate = s.selectedDateIso
            persistedThali = nextThali
            recomputeThaliMetrics(
                s.copy(
                    customFoods = nextCustom,
                    allFoods = merged,
                    foodsByCode = mergeLookup(s.foodsByCode, merged, removedCode = code),
                    thali = nextThali,
                    snackMessage = if (target != null) "Removed ${target.name}" else "Removed",
                    snackHasUndo = target != null
                )
            )
        }
        persistedCustom?.let { repo.saveCustomFoods(it) }
        val dIso = persistedDate
        val dThali = persistedThali
        if (dIso != null && dThali != null) repo.saveThaliForDate(dIso, dThali)
        if (persistedCustom != null) scheduleAutoDriveSync()
        triggerLocalSearch()
    }

    // --- Google Drive AppDataFolder Auto-Backup ---
    private fun formatSyncTimestamp(): String {
        val timeStr = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a", Locale.US))
        return "Today, $timeStr"
    }

    fun setDriveAutoBackupEnabled(enabled: Boolean) {
        repo.saveDriveAutoBackupEnabled(enabled)
        _ui.update { it.copy(driveAutoBackupEnabled = enabled) }
    }

    fun onDriveAuthMessage(msg: String) {
        _ui.update { it.copy(isSyncingDrive = false, snackMessage = msg, snackHasUndo = false) }
    }

    fun syncBackupToDrive(accessToken: String, silent: Boolean = false) {
        if (_ui.value.isSyncingDrive) return
        _ui.update { it.copy(isSyncingDrive = true) }
        viewModelScope.launch {
            try {
                when (val res = GoogleDriveBackupService.uploadBackup(accessToken, repo.exportFullBackupJson())) {
                    is DriveResult.Success -> {
                        val stamp = formatSyncTimestamp()
                        repo.saveDriveLastSynced(stamp)
                        repo.saveDriveAutoBackupEnabled(true)
                        _ui.update {
                            it.copy(
                                isSyncingDrive = false,
                                driveAutoBackupEnabled = true,
                                driveLastSynced = stamp,
                                snackMessage = if (silent) it.snackMessage else "Synced backup to Google Drive",
                                snackHasUndo = false
                            )
                        }
                    }
                    is DriveResult.Error -> {
                        _ui.update {
                            it.copy(
                                isSyncingDrive = false,
                                snackMessage = if (silent) it.snackMessage else res.message,
                                snackHasUndo = false
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _ui.update {
                    it.copy(
                        isSyncingDrive = false,
                        snackMessage = if (silent) it.snackMessage else "Couldn't reach Google Drive",
                        snackHasUndo = false
                    )
                }
            }
        }
    }

    private var pendingDriveToken: String? = null
    private var pendingDriveBackupJson: String? = null
    var pendingDriveAction: String = "enable"

    fun enableDriveAutoBackup(accessToken: String) {
        if (_ui.value.isSyncingDrive) return
        _ui.update { it.copy(isSyncingDrive = true) }
        viewModelScope.launch {
            val result = try {
                GoogleDriveBackupService.downloadBackup(accessToken)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                DriveResult.Error(null, "Couldn't check existing Google Drive backup")
            }
            when (result) {
                is DriveResult.Error -> {
                    _ui.update {
                        it.copy(
                            isSyncingDrive = false,
                            snackMessage = result.message,
                            snackHasUndo = false
                        )
                    }
                }
                is DriveResult.Success -> {
                    val existingRaw = result.data
                    val summary = if (!existingRaw.isNullOrBlank()) summarizeBackupJson(existingRaw) else null
                    if (summary != null && !existingRaw.isNullOrBlank()) {
                        if (!hasLocalUserData()) {
                            val ok = importFullBackupJson(existingRaw)
                            val stamp = formatSyncTimestamp()
                            if (ok) {
                                repo.saveDriveLastSynced(stamp)
                                repo.saveDriveAutoBackupEnabled(true)
                            }
                            _ui.update {
                                it.copy(
                                    isSyncingDrive = false,
                                    driveAutoBackupEnabled = if (ok) true else it.driveAutoBackupEnabled,
                                    driveLastSynced = if (ok) stamp else it.driveLastSynced,
                                    loggedDaysCount = repo.countLoggedDays(),
                                    snackMessage = if (ok) "Restored backup from Google Drive" else "Existing Drive backup was invalid",
                                    snackHasUndo = false
                                )
                            }
                        } else {
                            pendingDriveToken = accessToken
                            pendingDriveBackupJson = existingRaw
                            _ui.update {
                                it.copy(
                                    isSyncingDrive = false,
                                    pendingExistingBackupSummary = summary,
                                    pendingExistingBackupSource = "Google Drive"
                                )
                            }
                        }
                    } else {
                        _ui.update { it.copy(isSyncingDrive = false) }
                        syncBackupToDrive(accessToken, silent = false)
                    }
                }
            }
        }
    }

    fun restoreBackupFromDrive(accessToken: String) {
        if (_ui.value.isSyncingDrive) return
        _ui.update { it.copy(isSyncingDrive = true) }
        viewModelScope.launch {
            try {
                when (val result = GoogleDriveBackupService.downloadBackup(accessToken)) {
                    is DriveResult.Error -> {
                        _ui.update {
                            it.copy(
                                isSyncingDrive = false,
                                snackMessage = result.message,
                                snackHasUndo = false
                            )
                        }
                    }
                    is DriveResult.Success -> {
                        val raw = result.data
                        if (raw.isNullOrBlank()) {
                            _ui.update {
                                it.copy(
                                    isSyncingDrive = false,
                                    snackMessage = "No Niva backup found on Google Drive",
                                    snackHasUndo = false
                                )
                            }
                        } else {
                            val ok = importFullBackupJson(raw)
                            _ui.update {
                                it.copy(
                                    isSyncingDrive = false,
                                    snackMessage = if (ok) "Restored backup from Google Drive" else "Backup file on Drive was invalid",
                                    snackHasUndo = false
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _ui.update { it.copy(isSyncingDrive = false, snackMessage = "Couldn't download Drive backup", snackHasUndo = false) }
            }
        }
    }

    private fun hasLocalUserData(): Boolean =
        repo.countLoggedDays() > 0 || _ui.value.thali.isNotEmpty() || _ui.value.customFoods.isNotEmpty() || repo.loadAllWeightLogs().isNotEmpty()

    fun deleteDriveBackup(accessToken: String) {
        autoDriveSyncJob?.cancel()
        if (_ui.value.isSyncingDrive) return
        _ui.update { it.copy(isSyncingDrive = true) }
        viewModelScope.launch {
            try {
                when (val result = GoogleDriveBackupService.deleteBackup(accessToken)) {
                    is DriveResult.Error -> {
                        _ui.update {
                            it.copy(
                                isSyncingDrive = false,
                                snackMessage = result.message,
                                snackHasUndo = false
                            )
                        }
                    }
                    is DriveResult.Success -> {
                        repo.saveDriveLastSynced(null)
                        _ui.update {
                            it.copy(
                                isSyncingDrive = false,
                                driveLastSynced = null,
                                snackMessage = if (result.data) "Deleted Google Drive backup" else "No backup found on Google Drive",
                                snackHasUndo = false
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _ui.update { it.copy(isSyncingDrive = false, snackMessage = "Couldn't delete Drive backup", snackHasUndo = false) }
            }
        }
    }

    // --- Local Folder Auto-Backup (SAF, Zero-OAuth) ---
    private var pendingExistingBackupJson: String? = null
    private var pendingLocalBackupUri: String? = null
    private var pendingLocalBackupName: String? = null

    fun onLocalBackupFolderPicked(treeUri: Uri) {
        val uriStr = treeUri.toString()
        val folderName = LocalFolderBackupService.extractFolderDisplayName(treeUri)
        // Do NOT persist folder URI until we confirm whether an existing backup should be kept or overwritten
        _ui.update { it.copy(isSavingLocalBackup = true) }
        viewModelScope.launch {
            val existingRaw = try {
                LocalFolderBackupService.readBackup(getApplication<Application>(), treeUri)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (!existingRaw.isNullOrBlank()) {
                val summary = summarizeBackupJson(existingRaw)
                if (summary != null) {
                    if (!hasLocalUserData()) {
                        repo.saveLocalBackupFolderUri(uriStr)
                        repo.saveLocalBackupFolderName(folderName)
                        val ok = importFullBackupJson(existingRaw)
                        val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
                        if (ok) repo.saveLocalBackupLastSaved(stamp)
                        _ui.update {
                            it.copy(
                                localBackupFolderUri = uriStr,
                                localBackupFolderName = folderName,
                                localBackupLastSaved = if (ok) stamp else it.localBackupLastSaved,
                                isSavingLocalBackup = false,
                                loggedDaysCount = repo.countLoggedDays(),
                                snackMessage = if (ok) "Restored backup from $folderName" else "Existing backup was invalid",
                                snackHasUndo = false
                            )
                        }
                    } else {
                        pendingExistingBackupJson = existingRaw
                        pendingLocalBackupUri = uriStr
                        pendingLocalBackupName = folderName
                        _ui.update {
                            it.copy(
                                isSavingLocalBackup = false,
                                pendingExistingBackupSummary = summary,
                                pendingExistingBackupSource = folderName
                            )
                        }
                    }
                    return@launch
                }
            }
            repo.saveLocalBackupFolderUri(uriStr)
            repo.saveLocalBackupFolderName(folderName)
            _ui.update {
                it.copy(
                    localBackupFolderUri = uriStr,
                    localBackupFolderName = folderName,
                    isSavingLocalBackup = false
                )
            }
            syncLocalFolderBackup(silent = false)
        }
    }

    fun confirmRestoreExistingFolderBackup() {
        val driveRaw = pendingDriveBackupJson
        val folderRaw = pendingExistingBackupJson
        val pendUri = pendingLocalBackupUri
        val pendName = pendingLocalBackupName
        pendingDriveBackupJson = null
        pendingDriveToken = null
        pendingExistingBackupJson = null
        pendingLocalBackupUri = null
        pendingLocalBackupName = null
        _ui.update { it.copy(pendingExistingBackupSummary = null, pendingExistingBackupSource = null) }
        if (!driveRaw.isNullOrBlank()) {
            val ok = importFullBackupJson(driveRaw)
            val stamp = formatSyncTimestamp()
            if (ok) {
                repo.saveDriveLastSynced(stamp)
                repo.saveDriveAutoBackupEnabled(true)
            }
            _ui.update {
                it.copy(
                    driveAutoBackupEnabled = if (ok) true else it.driveAutoBackupEnabled,
                    driveLastSynced = if (ok) stamp else it.driveLastSynced,
                    loggedDaysCount = repo.countLoggedDays(),
                    snackMessage = if (ok) "Restored backup from Google Drive" else "Existing Drive backup was invalid",
                    snackHasUndo = false
                )
            }
            return
        }
        if (!folderRaw.isNullOrBlank()) {
            if (!pendUri.isNullOrBlank()) {
                repo.saveLocalBackupFolderUri(pendUri)
                repo.saveLocalBackupFolderName(pendName)
            }
            val ok = importFullBackupJson(folderRaw)
            val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
            if (ok) repo.saveLocalBackupLastSaved(stamp)
            _ui.update {
                it.copy(
                    localBackupFolderUri = pendUri ?: it.localBackupFolderUri,
                    localBackupFolderName = pendName ?: it.localBackupFolderName,
                    localBackupLastSaved = if (ok) stamp else it.localBackupLastSaved,
                    loggedDaysCount = repo.countLoggedDays(),
                    snackMessage = if (ok) "Restored backup from ${pendName ?: it.localBackupFolderName ?: "folder"}" else "Existing backup was invalid",
                    snackHasUndo = false
                )
            }
        }
    }

    fun confirmOverwriteExistingFolderBackup() {
        val tok = pendingDriveToken
        val pendUri = pendingLocalBackupUri
        val pendName = pendingLocalBackupName
        pendingDriveBackupJson = null
        pendingDriveToken = null
        pendingExistingBackupJson = null
        pendingLocalBackupUri = null
        pendingLocalBackupName = null
        _ui.update { it.copy(pendingExistingBackupSummary = null, pendingExistingBackupSource = null) }
        if (!tok.isNullOrBlank()) {
            syncBackupToDrive(tok, silent = false)
        } else {
            if (!pendUri.isNullOrBlank()) {
                repo.saveLocalBackupFolderUri(pendUri)
                repo.saveLocalBackupFolderName(pendName)
                _ui.update { it.copy(localBackupFolderUri = pendUri, localBackupFolderName = pendName) }
            }
            syncLocalFolderBackup(silent = false)
        }
    }

    fun dismissExistingFolderBackupPrompt() {
        pendingDriveBackupJson = null
        pendingDriveToken = null
        pendingExistingBackupJson = null
        pendingLocalBackupUri = null
        pendingLocalBackupName = null
        _ui.update { it.copy(pendingExistingBackupSummary = null, pendingExistingBackupSource = null) }
    }

    fun restoreLocalFolderBackup() {
        val uriStr = _ui.value.localBackupFolderUri ?: return
        if (_ui.value.isSavingLocalBackup) return
        _ui.update { it.copy(isSavingLocalBackup = true) }
        viewModelScope.launch {
            val raw = try {
                LocalFolderBackupService.readBackup(getApplication<Application>(), Uri.parse(uriStr))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (raw.isNullOrBlank()) {
                _ui.update {
                    it.copy(
                        isSavingLocalBackup = false,
                        snackMessage = "No backup file found in that folder",
                        snackHasUndo = false
                    )
                }
            } else {
                val ok = importFullBackupJson(raw)
                _ui.update {
                    it.copy(
                        isSavingLocalBackup = false,
                        loggedDaysCount = repo.countLoggedDays(),
                        snackMessage = if (ok) "Restored backup from ${it.localBackupFolderName ?: "folder"}" else "Backup file was invalid",
                        snackHasUndo = false
                    )
                }
            }
        }
    }

    fun deleteLocalFolderBackup() {
        autoDriveSyncJob?.cancel()
        val uriStr = _ui.value.localBackupFolderUri ?: return
        if (_ui.value.isSavingLocalBackup) return
        _ui.update { it.copy(isSavingLocalBackup = true) }
        viewModelScope.launch {
            val deleted = try {
                LocalFolderBackupService.deleteBackup(getApplication<Application>(), Uri.parse(uriStr))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            repo.saveLocalBackupLastSaved(null)
            _ui.update {
                it.copy(
                    isSavingLocalBackup = false,
                    localBackupLastSaved = null,
                    snackMessage = if (deleted) "Deleted local backup file" else "No backup file found in that folder",
                    snackHasUndo = false
                )
            }
        }
    }

    private fun summarizeBackupJson(raw: String): String? = runCatching {
        val obj = JSONObject(raw.trim())
        if (obj.optString("format") != "niva_backup_v1") {
            return@runCatching null
        }
        val daysObj = obj.optJSONObject("dailyLogs")
        var days = 0
        if (daysObj != null) {
            val keys = daysObj.keys()
            while (keys.hasNext()) {
                val arr = daysObj.optJSONArray(keys.next())
                if (arr != null && arr.length() > 0) days++
            }
        }
        val customCnt = obj.optJSONArray("customFoods")?.length() ?: 0
        if (days == 0 && customCnt == 0) return@runCatching "saved targets and theme"
        val parts = buildList {
            if (days > 0) add(if (days == 1) "1 logged day" else "$days logged days")
            if (customCnt > 0) add(if (customCnt == 1) "1 custom food/recipe" else "$customCnt custom foods & recipes")
        }
        parts.joinToString(" and ")
    }.getOrNull()

    fun disableLocalFolderBackup() {
        autoDriveSyncJob?.cancel()
        repo.saveLocalBackupFolderUri(null)
        repo.saveLocalBackupFolderName(null)
        repo.saveLocalBackupLastSaved(null)
        _ui.update { it.copy(localBackupFolderUri = null, localBackupFolderName = null, localBackupLastSaved = null) }
    }

    fun syncLocalFolderBackup(silent: Boolean = false) {
        val uriStr = _ui.value.localBackupFolderUri ?: return
        if (_ui.value.isSavingLocalBackup) return
        _ui.update { it.copy(isSavingLocalBackup = true) }
        viewModelScope.launch {
            val ok = try {
                LocalFolderBackupService.writeBackup(
                    getApplication<Application>(),
                    Uri.parse(uriStr),
                    repo.exportFullBackupJson()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            if (ok) {
                val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
                repo.saveLocalBackupLastSaved(stamp)
                val folder = _ui.value.localBackupFolderName ?: "folder"
                _ui.update {
                    it.copy(
                        isSavingLocalBackup = false,
                        localBackupLastSaved = stamp,
                        loggedDaysCount = repo.countLoggedDays(),
                        snackMessage = if (silent) it.snackMessage else "Backed up to $folder",
                        snackHasUndo = false
                    )
                }
            } else {
                _ui.update {
                    it.copy(
                        isSavingLocalBackup = false,
                        snackMessage = if (silent) it.snackMessage else "Couldn't write to backup folder — pick folder again",
                        snackHasUndo = false
                    )
                }
            }
        }
    }

    private fun scheduleAutoDriveSync() {
        val hasLocal = !_ui.value.localBackupFolderUri.isNullOrBlank()
        val hasDrive = _ui.value.driveAutoBackupEnabled
        _ui.update { it.copy(loggedDaysCount = repo.countLoggedDays()) }
        if (!hasLocal && !hasDrive) return
        autoDriveSyncJob?.cancel()
        autoDriveSyncJob = viewModelScope.launch {
            delay(4000L)
            if (!_ui.value.localBackupFolderUri.isNullOrBlank()) {
                syncLocalFolderBackup(silent = true)
            }
            if (!_ui.value.driveAutoBackupEnabled) return@launch
            runCatching {
                val req = AuthorizationRequest.builder()
                    .setRequestedScopes(listOf(Scope(GoogleDriveBackupService.DRIVE_APPDATA_SCOPE)))
                    .build()
                Identity.getAuthorizationClient(getApplication<Application>())
                    .authorize(req)
                    .addOnSuccessListener { res ->
                        val tok = res.accessToken
                        if (!res.hasResolution() && !tok.isNullOrBlank()) {
                            syncBackupToDrive(tok, silent = true)
                        }
                    }
            }
        }
    }

    // --- In-App GitHub Releases Update Checker ---
    @Volatile
    private var activeApkConn: HttpURLConnection? = null

    fun openAppUpdateDialog() {
        if (_ui.value.appUpdateInfo != null) {
            _ui.update { it.copy(showAppUpdateDialog = true) }
        } else {
            checkAppUpdate(manual = true)
        }
    }

    fun dismissAppUpdateDialog() {
        apkDownloadJob?.cancel()
        apkDownloadJob = null
        runCatching { activeApkConn?.disconnect() }
        activeApkConn = null
        _ui.update { it.copy(showAppUpdateDialog = false, apkDownloadProgress = null, apkDownloadLabel = null) }
    }

    @Suppress("DEPRECATION")
    private fun extractSignerDigests(pkgInfo: android.content.pm.PackageInfo?): Set<String> {
        if (pkgInfo == null) return emptySet()
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.signingInfo?.apkContentsSigners
        } else {
            pkgInfo.signatures
        } ?: return emptySet()
        val md = MessageDigest.getInstance("SHA-256")
        return signatures.map { sig ->
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    @Suppress("DEPRECATION")
    private fun verifyDownloadedApkSignature(apkFile: File): Boolean {
        return try {
            val app = getApplication<Application>()
            val pm = app.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val installedSigners = extractSignerDigests(pm.getPackageInfo(app.packageName, flags))
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags) ?: return false
            if (archiveInfo.packageName != app.packageName) return false
            val archiveSigners = extractSignerDigests(archiveInfo)
            installedSigners.isNotEmpty() && archiveSigners.any { it in installedSigners }
        } catch (_: Exception) {
            false
        }
    }

    fun downloadAppUpdate(onApkReady: (File) -> Unit) {
        val info = _ui.value.appUpdateInfo ?: return
        if (_ui.value.apkDownloadProgress != null) return
        apkDownloadJob?.cancel()
        _ui.update { it.copy(apkDownloadProgress = 0f, apkDownloadLabel = "Starting download…") }
        apkDownloadJob = viewModelScope.launch {
            var signatureMismatch = false
            val apkFile = withContext(Dispatchers.IO) {
                try {
                    val updatesDir = File(getApplication<Application>().cacheDir, "updates").apply { mkdirs() }
                    updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
                    val safeVersion = info.latestVersion.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "update" }
                    val outFile = File(updatesDir, "Niva-v$safeVersion.apk")
                    if (outFile.canonicalFile.parentFile != updatesDir.canonicalFile) {
                        return@withContext null
                    }

                    var currentUrl = URL(info.downloadUrl)
                    if (!currentUrl.protocol.equals("https", ignoreCase = true)) {
                        return@withContext null
                    }
                    var conn: HttpURLConnection? = null
                    for (hop in 0 until 6) {
                        coroutineContext.ensureActive()
                        val c = (currentUrl.openConnection() as HttpURLConnection).apply {
                            requestMethod = "GET"
                            instanceFollowRedirects = false
                            connectTimeout = 15000
                            readTimeout = 25000
                            setRequestProperty("User-Agent", "Niva-Android")
                        }
                        activeApkConn = c
                        val code = c.responseCode
                        if (code in listOf(301, 302, 303, 307, 308)) {
                            val loc = c.getHeaderField("Location")
                            c.disconnect()
                            if (loc.isNullOrBlank()) return@withContext null
                            val nextUrl = URL(currentUrl, loc)
                            if (!nextUrl.protocol.equals("https", ignoreCase = true)) {
                                return@withContext null
                            }
                            currentUrl = nextUrl
                        } else if (code in 200..299) {
                            conn = c
                            break
                        } else {
                            c.disconnect()
                            return@withContext null
                        }
                    }
                    val activeConn = conn ?: return@withContext null
                    try {
                        val totalBytes = activeConn.contentLengthLong
                        var downloaded = 0L
                        var lastEmitMs = 0L
                        activeConn.inputStream.use { input ->
                            FileOutputStream(outFile).use { output ->
                                val buf = ByteArray(16 * 1024)
                                while (true) {
                                    coroutineContext.ensureActive()
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    output.write(buf, 0, n)
                                    downloaded += n
                                    val now = System.currentTimeMillis()
                                    if (now - lastEmitMs >= 90L || (totalBytes > 0 && downloaded >= totalBytes)) {
                                        lastEmitMs = now
                                        val dlMb = downloaded / (1024.0 * 1024.0)
                                        val frac = if (totalBytes > 0) (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                                        val lbl = if (totalBytes > 0) {
                                            val totMb = totalBytes / (1024.0 * 1024.0)
                                            "${(frac * 100).roundToInt()}%  (${String.format(Locale.US, "%.1f", dlMb)} / ${String.format(Locale.US, "%.1f", totMb)} MB)"
                                        } else {
                                            "${String.format(Locale.US, "%.1f", dlMb)} MB downloaded"
                                        }
                                        if (coroutineContext.isActive) {
                                            _ui.update { it.copy(apkDownloadProgress = frac, apkDownloadLabel = lbl) }
                                        }
                                    }
                                }
                            }
                        }
                        coroutineContext.ensureActive()
                        if (!outFile.exists() || outFile.length() <= 100_000L) {
                            runCatching { outFile.delete() }
                            null
                        } else if (!verifyDownloadedApkSignature(outFile)) {
                            signatureMismatch = true
                            runCatching { outFile.delete() }
                            null
                        } else {
                            outFile
                        }
                    } finally {
                        activeApkConn = null
                        activeConn.disconnect()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
            if (!isActive) return@launch
            if (apkFile != null) {
                _ui.update { it.copy(showAppUpdateDialog = false, apkDownloadProgress = null, apkDownloadLabel = null) }
                onApkReady(apkFile)
            } else {
                _ui.update {
                    it.copy(
                        apkDownloadProgress = null,
                        apkDownloadLabel = null,
                        snackMessage = if (signatureMismatch) {
                            "Update rejected — APK signature does not match installed app"
                        } else {
                            "Download failed — check connection and retry"
                        },
                        snackHasUndo = false
                    )
                }
            }
        }
    }

    fun checkAppUpdate(manual: Boolean = true) {
        if (_ui.value.isCheckingAppUpdate) return
        _ui.update { it.copy(isCheckingAppUpdate = true) }
        viewModelScope.launch {
            val result: Triple<String, String, AppUpdateInfo?> = withContext(Dispatchers.IO) {
                try {
                    val app = getApplication<Application>()
                    val currentVer = runCatching {
                        app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "1.0.0"
                    }.getOrDefault("1.0.0")
                    val conn = (URL("https://api.github.com/repos/Mecodix/Niva/releases/latest").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 8000
                        readTimeout = 8000
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("User-Agent", "Niva-Android/$currentVer")
                    }
                    try {
                        val code = conn.responseCode
                        when {
                            code == 404 -> Triple("NO_RELEASE", currentVer, null)
                            code !in 200..299 -> Triple("HTTP_$code", currentVer, null)
                            else -> {
                                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                                val json = JSONObject(raw)
                                val tag = json.optString("tag_name", "").trim().removePrefix("v").removePrefix("V")
                                val htmlUrl = json.optString("html_url", "https://github.com/Mecodix/Niva/releases/latest")
                                val body = json.optString("body", "").trim()
                                var apkUrl = htmlUrl
                                val assets = json.optJSONArray("assets")
                                if (assets != null) {
                                    for (i in 0 until assets.length()) {
                                        val a = assets.optJSONObject(i) ?: continue
                                        val name = a.optString("name", "")
                                        val dl = a.optString("browser_download_url", "")
                                        if (name.endsWith(".apk", ignoreCase = true) && dl.isNotBlank()) {
                                            apkUrl = dl
                                            break
                                        }
                                    }
                                }
                                if (tag.isNotBlank() && isNewerSemVer(tag, currentVer)) {
                                    Triple("UPDATE", currentVer, AppUpdateInfo(tag, apkUrl, cleanReleaseNotes(body, tag)))
                                } else {
                                    Triple("UP_TO_DATE", currentVer, null)
                                }
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                } catch (_: Exception) {
                    Triple("ERROR", "1.0.0", null)
                }
            }
            val (status, currentVer, info) = result
            when (status) {
                "UPDATE" -> _ui.update {
                    it.copy(
                        isCheckingAppUpdate = false,
                        appUpdateInfo = info,
                        showAppUpdateDialog = manual || it.showAppUpdateDialog
                    )
                }
                "UP_TO_DATE" -> _ui.update {
                    it.copy(
                        isCheckingAppUpdate = false,
                        appUpdateInfo = null,
                        snackMessage = if (manual) "You're on the latest version (v$currentVer)" else it.snackMessage,
                        snackHasUndo = false
                    )
                }
                "NO_RELEASE" -> _ui.update {
                    it.copy(
                        isCheckingAppUpdate = false,
                        snackMessage = if (manual) "No GitHub Release published yet" else it.snackMessage,
                        snackHasUndo = false
                    )
                }
                else -> _ui.update {
                    it.copy(
                        isCheckingAppUpdate = false,
                        snackMessage = if (manual) "Couldn't check for updates right now" else it.snackMessage,
                        snackHasUndo = false
                    )
                }
            }
        }
    }

    private fun cleanReleaseNotes(raw: String, version: String): String {
        val byRegex = Regex(""" by @\S+ in https?://\S+""")
        val inRegex = Regex(""" in https?://\S+""")
        val cleanedLines = raw.lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotBlank() &&
                    !line.startsWith("**Full Changelog**", ignoreCase = true) &&
                    !line.startsWith("Full Changelog:", ignoreCase = true) &&
                    !line.startsWith("## What's Changed", ignoreCase = true) &&
                    !line.startsWith("https://github.com/", ignoreCase = true)
            }
            .map { line ->
                line.removePrefix("* ")
                    .removePrefix("- ")
                    .replace("**", "")
                    .replace(byRegex, "")
                    .replace(inRegex, "")
                    .trim()
            }
            .filter { it.isNotBlank() }
            .take(6)
        return if (cleanedLines.isNotEmpty()) {
            cleanedLines.joinToString("\n") { "• $it" }
        } else {
            "Includes the latest improvements, fixes, and polish in Niva v$version."
        }
    }

    private fun isNewerSemVer(latest: String, current: String): Boolean {
        val lParts = latest.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val cParts = current.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val len = maxOf(lParts.size, cParts.size)
        for (i in 0 until len) {
            val l = lParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    // --- Export / Import ---
    fun exportFullBackupJson(): String = repo.exportFullBackupJson()

    fun importFullBackupJson(raw: String): Boolean {
        val cur = _ui.value
        val db = cur.db ?: return false
        val (days, customCnt, ok) = repo.importFullBackupJson(raw)
        if (!ok) {
            _ui.update { it.copy(snackMessage = "Couldn't restore: invalid backup file", snackHasUndo = false) }
            return false
        }
        invalidateHistoryCache()
        val custom = repo.loadCustomFoods()
        val cachedOnline = repo.loadCachedOnlineFoods()
        val bodyProfile = repo.loadBodyProfile()
        val profileKey = repo.loadProfileKey()
        val rdaStandard = repo.loadRdaStandard()
        IfctConstants.activeRdaStandard = rdaStandard
        val themeMode = repo.loadThemeMode()
        val spiceAccent = repo.loadSpiceAccent()
        IfctConstants.activeBodyProfile = bodyProfile
        val merged = buildList {
            addAll(custom)
            addAll(cachedOnline)
            addAll(db.foods)
        }
        val fullLookup = HashMap<String, FoodItem>(cur.foodsByCode.size + merged.size)
        cur.foodsByCode.forEach { (k, v) ->
            if (!k.startsWith("CUST_") && !k.startsWith("REC_")) fullLookup[k] = v
        }
        merged.forEach { fullLookup[it.code] = it }
        val restoreThaliRaw = repo.loadThaliForDate(cur.selectedDateIso)
        val recipeIngCodes = collectRecipeIngredientCodes(custom)
        val restoreMissing = (collectHistoryCodes(35, restoreThaliRaw) + recipeIngCodes).filter { it !in fullLookup }
        if (restoreMissing.isNotEmpty()) {
            fullLookup.putAll(repo.getCatalogFoodsByCodesSync(restoreMissing))
        }
        val restoredOverrides = repo.loadNutrientOverrides()
        restoredOverrides.forEach { (fc, ovMap) ->
            fullLookup[fc]?.let { f -> fullLookup[fc] = f.copy(values = f.values + ovMap) }
        }
        val restoredThali = restoreThaliRaw.filter { fullLookup.containsKey(it.code) }
        val restoredLastGrams = HashMap<String, Int>()
        repo.loadHistoryRange(LocalDate.now(), 14).forEach { (_, entries) ->
            entries.forEach { e -> restoredLastGrams[e.code] = e.grams }
        }
        restoredThali.forEach { e -> restoredLastGrams[e.code] = e.grams }
        _ui.update { s ->
            val updated = recomputeThaliMetrics(
                s.copy(
                    customFoods = custom,
                    cachedOnlineFoods = cachedOnline,
                    allFoods = merged,
                    foodsByCode = fullLookup,
                    nutrientOverrides = restoredOverrides,
                    lastGramsByCode = restoredLastGrams,
                    thali = restoredThali,
                    bodyProfile = bodyProfile,
                    profileKey = profileKey,
                    rdaStandard = rdaStandard,
                    themeMode = themeMode,
                    spiceAccent = spiceAccent,
                    loggedDaysCount = repo.countLoggedDays(),
                    snackMessage = "Restored $days days & $customCnt custom items",
                    snackHasUndo = false
                )
            )
            updated.copy(trendsSummary = buildTrendsSummary(updated, updated.trendsWindowDays), weightTdeeSummary = buildWeightAndTdeeSummary(updated))
        }
        triggerLocalSearch()
        return true
    }

    fun setNutrientOverride(foodCode: String, nutrientCode: String, rawPer100g: Double?) {
        val cur = _ui.value
        val nextOverrides = cur.nutrientOverrides.mapValues { it.value.toMutableMap() }.toMutableMap()
        if (rawPer100g == null) {
            nextOverrides[foodCode]?.remove(nutrientCode)
            if (nextOverrides[foodCode]?.isEmpty() == true) nextOverrides.remove(foodCode)
        } else {
            val inner = nextOverrides.getOrPut(foodCode) { LinkedHashMap() }
            inner[nutrientCode] = rawPer100g.coerceAtLeast(0.0)
        }
        val immutableOverrides: Map<String, Map<String, Double>> = nextOverrides.mapValues { it.value.toMap() }
        repo.saveNutrientOverrides(immutableOverrides)

        val baseFood = cur.db?.foods?.firstOrNull { it.code == foodCode }
            ?: cur.customFoods.firstOrNull { it.code == foodCode }
            ?: cur.cachedOnlineFoods.firstOrNull { it.code == foodCode }
            ?: repo.getCatalogFoodsByCodesSync(listOf(foodCode))[foodCode]
            ?: cur.foodsByCode[foodCode]

        val nextLookup = cur.foodsByCode.toMutableMap()
        if (baseFood != null) {
            val ovForFood = immutableOverrides[foodCode]
            nextLookup[foodCode] = if (ovForFood.isNullOrEmpty()) baseFood else baseFood.copy(values = baseFood.values + ovForFood)
        }

        _ui.update { s ->
            val updated = recomputeThaliMetrics(
                s.copy(
                    foodsByCode = nextLookup,
                    nutrientOverrides = immutableOverrides,
                    snackMessage = if (rawPer100g == null) "Reset to database value" else "Saved custom estimate",
                    snackHasUndo = false
                )
            )
            updated.copy(trendsSummary = buildTrendsSummary(updated, updated.trendsWindowDays))
        }
        scheduleAutoDriveSync()
    }

    fun consumeSnack() {
        lastRemoved = null
        lastDeletedCustom = null
        _ui.update { it.copy(snackMessage = null, snackHasUndo = false) }
    }

    // --- SQLite Catalog Helpers ---
    private fun mergeLookup(
        existing: Map<String, FoodItem>,
        merged: List<FoodItem>,
        removedCode: String? = null
    ): Map<String, FoodItem> {
        val out = HashMap<String, FoodItem>(existing.size + merged.size)
        out.putAll(existing)
        if (removedCode != null) out.remove(removedCode)
        merged.forEach { out[it.code] = it }
        return out
    }

    private fun collectHistoryCodes(windowDays: Int, todayThali: List<ThaliEntry>): Set<String> {
        val codes = HashSet<String>(64)
        todayThali.forEach { codes.add(it.code) }
        if (windowDays > 0) {
            repo.loadHistoryRange(LocalDate.now().minusDays(1), windowDays)
                .forEach { (_, entries) -> entries.forEach { codes.add(it.code) } }
        }
        return codes
    }

    fun cacheCatalogFood(food: FoodItem) {
        if (_ui.value.foodsByCode.containsKey(food.code)) return
        _ui.update { s -> s.copy(foodsByCode = s.foodsByCode + (food.code to food)) }
    }

    private fun triggerLocalSearch(
        debounceMs: Long = 0L,
        overrideMealSlot: MealSlot? = null
    ) {
        localSearchJob?.cancel()
        val cur = _ui.value
        val src = cur.searchSource
        val mealSlot = overrideMealSlot ?: cur.activeMealSlot
        val diet = cur.searchDietFilter
        if (src == "packaged" || src == "supplements") {
            _ui.update { it.copy(localSearchResults = emptyList()) }
            return
        }
        val query = cur.searchQuery
        val custom = cur.customFoods
        val cached = cur.cachedOnlineFoods
        val activeMealId = mealSlot.id
        if (src == "custom") {
            localSearchJob = viewModelScope.launch {
                if (debounceMs > 0L) delay(debounceMs)
                val ranked = withContext(Dispatchers.Default) {
                    IfctMath.rankFoodsByQuery(
                        custom.asSequence().filter { IfctMath.matchesDietFilter(it.tags, diet) },
                        query,
                        limit = 45
                    )
                }
                _ui.update { it.copy(localSearchResults = ranked) }
            }
            return
        }
        localSearchJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val resultTriple = withContext(Dispatchers.IO) {
                // Fast metadata-only candidate scan (0 JSON parses) with generous cap across all sources
                val dbHits = repo.searchCatalog(query, src, diet, limit = 1200)
                val combined = if (src == "all") {
                    sequence {
                        yieldAll(custom)
                        yieldAll(cached)
                        yieldAll(dbHits)
                    }.distinctBy { f ->
                        if (f.code.startsWith("DSLD_") || f.code.startsWith("OFF_")) {
                            f.code.substringBefore("_") + "|" + f.name.trim().lowercase(Locale.US)
                        } else f.code
                    }
                        .filter { IfctMath.matchesDietFilter(it.tags, diet) }
                } else {
                    dbHits.asSequence()
                }
                val rankedMeta = IfctMath.rankFoodsByQuery(combined, query, limit = 45)
                val lookup = _ui.value.foodsByCode
                if (query.isBlank()) {
                    val scores = LinkedHashMap<String, Double>()
                    cur.recentFoodCodes.forEachIndexed { idx, code ->
                        scores[code] = (scores[code] ?: 0.0) + (120.0 - idx * 6.0).coerceAtLeast(15.0)
                    }
                    cur.thali.forEach { entry ->
                        val mealBoost = if (entry.meal == activeMealId) 28.0 else 0.0
                        scores[entry.code] = (scores[entry.code] ?: 0.0) + 40.0 + mealBoost
                    }
                    val endDate = LocalDate.now()
                    val recentHistory = if (cachedHistory14Date == endDate && cachedHistory14 != null) {
                        cachedHistory14!!
                    } else {
                        repo.loadHistoryRange(endDate, 14).also {
                            cachedHistory14Date = endDate
                            cachedHistory14 = it
                        }
                    }
                    val historyGrams = HashMap<String, Int>()
                    recentHistory.forEach { (_, dayEntries) ->
                        dayEntries.forEach { entry ->
                            val mealBoost = if (entry.meal == activeMealId) 28.0 else 0.0
                            scores[entry.code] = (scores[entry.code] ?: 0.0) + 18.0 + mealBoost
                            historyGrams[entry.code] = entry.grams
                        }
                    }
                    val missingCodes = (scores.keys + rankedMeta.map { it.code }).filter { c ->
                        val existing = lookup[c]
                        existing == null || existing.values.isEmpty()
                    }.distinct()
                    val hydrated = if (missingCodes.isNotEmpty()) {
                        repo.getCatalogFoodsByCodes(missingCodes)
                    } else emptyMap()
                    fun matchesSource(f: FoodItem): Boolean = when (src) {
                        "all" -> true
                        "offline" -> !f.code.startsWith("USDA_") && !f.code.startsWith("INDB_") && !f.code.startsWith("REC_") && !f.code.startsWith("CUST_") && !f.code.startsWith("OFF_") && !f.code.startsWith("DSLD_")
                        "recipes" -> f.code.startsWith("INDB_") || f.code.startsWith("REC_")
                        "usda" -> f.code.startsWith("USDA_")
                        else -> true
                    }
                    val topPersonal = scores.entries
                        .sortedByDescending { it.value }
                        .mapNotNull { (code, _) -> lookup[code] ?: hydrated[code] }
                        .filter { matchesSource(it) && IfctMath.matchesDietFilter(it.tags, diet) }
                    val hydratedRanked = rankedMeta.map { f -> if (f.values.isNotEmpty()) f else (lookup[f.code] ?: hydrated[f.code] ?: f) }
                    val personalAndCustom = (topPersonal + custom.filter { matchesSource(it) && IfctMath.matchesDietFilter(it.tags, diet) })
                        .distinctBy { it.code }
                    val emptyQueryList = if (src == "all" && personalAndCustom.isNotEmpty()) {
                        personalAndCustom.take(45)
                    } else {
                        (topPersonal + hydratedRanked).distinctBy { it.code }.take(45)
                    }
                    Triple(emptyQueryList, hydrated, historyGrams)
                } else {
                    val missingCodes = rankedMeta.filter { it.values.isEmpty() }.map { it.code }.filter { it !in lookup }
                    val hydrated = if (missingCodes.isNotEmpty()) repo.getCatalogFoodsByCodes(missingCodes) else emptyMap()
                    val hydratedRanked = rankedMeta.map { f -> if (f.values.isNotEmpty()) f else (lookup[f.code] ?: hydrated[f.code] ?: f) }
                    Triple(hydratedRanked, hydrated, null)
                }
            }
            val (finalResults, hydrated, historyGrams) = resultTriple
            _ui.update { s ->
                val mergedFoods = if (hydrated.isNotEmpty()) HashMap(s.foodsByCode).apply { putAll(hydrated) } else s.foodsByCode
                // Never overwrite live/today lastGramsByCode with older history; only backfill missing keys
                val mergedGrams = if (historyGrams != null && historyGrams.isNotEmpty()) {
                    HashMap(s.lastGramsByCode).apply {
                        historyGrams.forEach { (k, v) -> putIfAbsent(k, v) }
                    }
                } else s.lastGramsByCode
                s.copy(
                    foodsByCode = mergedFoods,
                    lastGramsByCode = mergedGrams,
                    localSearchResults = finalResults
                )
            }
        }
    }
}
