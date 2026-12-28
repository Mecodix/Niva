package com.niva.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.niva.model.MealSlot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niva.model.ChapterSpec
import com.niva.model.FoodItem
import com.niva.model.IfctConstants
import com.niva.model.IfctDatabase
import com.niva.model.IfctMath
import com.niva.model.NutrientMeta
import com.niva.model.RatioCardData
import com.niva.model.RatioScale
import com.niva.model.RatioTone
import com.niva.ui.theme.FoodMetaText
import com.niva.ui.theme.NivaBowlArc
import com.niva.ui.theme.NivaChip
import com.niva.ui.theme.NivaEasing
import com.niva.ui.theme.NivaFonts
import com.niva.ui.theme.RollingNumberText
import com.niva.ui.theme.NivaSurface
import com.niva.ui.theme.LocalNivaPalette
import com.niva.ui.theme.TopScrollFade
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/**
 * Full-Screen Edge-to-Edge Day Nutrition Breakdown.
 * Scrolls cleanly behind transparent status & navigation bars.
 * Tapping any nutrient shows exactly which foods in your Thali contribute to it!
 */
@Composable
fun ThaliDetailScreen(
    ui: NivaUiState,
    vm: NivaViewModel
) {
    val p = LocalNivaPalette.current
    val db = ui.db ?: return
    var expandedNutrientCode by remember { mutableStateOf<String?>(null) }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val targets = IfctMath.effectiveTargets(ui.profileKey, ui.bodyProfile)
    val kcalTarget = targets.kcalTarget
    val totalKj = ui.thaliTotals["enerc"] ?: 0.0
    val totalKcal = (totalKj / 4.184).roundToInt()
    val protG = ui.thaliTotals["protcnt"] ?: 0.0
    val carbG = ui.thaliTotals["choavldf"] ?: 0.0
    val fatG = ui.thaliTotals["fatce"] ?: 0.0
    val macroCal = protG * 4.0 + carbG * 4.0 + fatG * 9.0
    val pPct = if (macroCal > 0) ((protG * 4.0 / macroCal) * 100.0).roundToInt() else 0
    val cPct = if (macroCal > 0) ((carbG * 4.0 / macroCal) * 100.0).roundToInt() else 0
    val fPct = if (macroCal > 0) (100 - pPct - cPct).coerceAtLeast(0) else 0
    val totalMicros = ui.microsTrackedCount
    val microPct = ui.microScorePct
    val bowlFill = (totalKcal.toFloat() / kcalTarget.toFloat()).coerceIn(0f, 1f)
    val goalReached = microPct >= 75 || totalKcal >= kcalTarget || protG >= targets.proteinG
    var insightsExpanded by remember { mutableStateOf(false) }

    val detailListState = rememberLazyListState()
    LaunchedEffect(ui.selectedDateIso) { detailListState.scrollToItem(0) }
    val isScrolled by remember(detailListState) {
        derivedStateOf { detailListState.firstVisibleItemIndex > 0 || detailListState.firstVisibleItemScrollOffset > 40 }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
    ) {
        // Slim Sticky Top Bar (reveals total kcal once hero scrolls away)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.bg)
                .statusBarsPadding()
        ) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                SubRouteHeader(
                    title = "Full Day",
                    subtitle = if (isScrolled) "${String.format(Locale.US, "%,d", totalKcal)} kcal, ${ui.microsMetCount}/$totalMicros micros" else null,
                    onBack = { vm.navigateBack() }
                )
            }

        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (ui.thali.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp)
                        .padding(bottom = navBottom + 128.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    NivaBowlArc(0, 0, 0, hasData = false)
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Your food diary is empty",
                        fontFamily = NivaFonts.Signature,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 23.sp,
                        color = p.ink,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Log a meal to unlock your full micronutrient and bioavailability breakdown.",
                        fontFamily = NivaFonts.Manrope,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = p.inkDim,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 270.dp)
                    )
                    Spacer(Modifier.height(22.dp))
                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.acc)
                            .clickable {
                                vm.selectTab(NivaTab.EXPLORE)
                            }
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Log a Food",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = p.accInk
                        )
                    }
                }
            } else {
            LazyColumn(
                state = detailListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 18.dp, bottom = navBottom + 40.dp)
            ) {

        // Open-canvas Hero synced with Daily Thali (same Fraunces + / target kcal + functional steaming bowl)
        item(key = "detail_hero") {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = String.format(Locale.US, "%,d", totalKcal),
                                style = TextStyle(
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 44.sp,
                                    lineHeight = 46.sp,
                                    letterSpacing = (-1.5).sp,
                                    fontFeatureSettings = "tnum",
                                    color = p.ink
                                )
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "/ ${String.format(Locale.US, "%,d", kcalTarget)} kcal",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = p.inkDim,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Micronutrients ",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                color = p.inkSub
                            )
                            Text(
                                text = "${ui.microScorePct}%",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = p.ink
                            )
                            Text(
                                text = " (${ui.microsMetCount}/$totalMicros)",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                color = p.inkSub
                            )
                        }
                    }
                    NivaBowlArc(
                        protPct = pPct,
                        carbPct = cPct,
                        fatPct = fPct,
                        hasData = macroCal > 0.0,
                        fillFraction = bowlFill,
                        goalReached = goalReached,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Spacer(Modifier.height(22.dp))
                MacroHairlineStrip(protG, pPct, carbG, cPct, fatG, fPct)
            }
            Spacer(Modifier.height(24.dp))
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.75.dp, color = p.sep)
        }

        // Consolidated Collapsible Absorption & Pairing Insights (Unified canvas + subtle left-accent bars)
        if (ui.bioNudges.isNotEmpty()) {
            item(key = "detail_insights") {
                val hasWarning = ui.bioNudges.any { it.isWarning }
                val accentColor = if (hasWarning) p.danger else p.acc
                val headerTitle = if (hasWarning) {
                    "Alerts & Pairing Insights (${ui.bioNudges.size})"
                } else {
                    "Absorption & Pairing Insights (${ui.bioNudges.size})"
                }
                val chevronRot: Float by animateFloatAsState(
                    targetValue = if (insightsExpanded) 180f else 0f,
                    animationSpec = tween(200),
                    label = "insightsChev"
                )
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { insightsExpanded = !insightsExpanded }
                            .padding(vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(50))
                                .background(accentColor)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = headerTitle,
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = p.ink
                            )
                            if (!insightsExpanded) {
                                val firstTitle = ui.bioNudges.first().title.substringBefore(" (")
                                val previewText = if (ui.bioNudges.size == 1) firstTitle else "$firstTitle + ${ui.bioNudges.size - 1} more"
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = previewText,
                                    fontFamily = NivaFonts.Manrope,
                                    fontSize = 12.5.sp,
                                    color = p.inkSub,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle insights",
                            tint = p.inkSub,
                            modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = chevronRot }
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = insightsExpanded,
                        enter = fadeIn(tween(180)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(130)) + shrinkVertically(tween(180, easing = FastOutSlowInEasing))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ui.bioNudges.forEach { nudge ->
                                val barColor = if (nudge.isWarning) p.danger else p.acc
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 3.dp)
                                            .width(2.5.dp)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(barColor.copy(alpha = 0.85f))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = nudge.title,
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = barColor
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = nudge.body,
                                            fontFamily = NivaFonts.Manrope,
                                            fontSize = 13.5.sp,
                                            lineHeight = 17.sp,
                                            color = p.inkSub
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.75.dp, color = p.sep)
            }
        }

        item(key = "detail_ratios") {
            RatioHorizontalStrip(ui.thaliRatios, horizontalPadding = 20.dp)
            Spacer(Modifier.height(22.dp))
        }

        // Flat Hairline Nutrient Ledger with Inline Expandable Contributors
        edgeToEdgeNutrientAccordions(
            db = db,
            getValue = { ui.thaliTotals[it] ?: 0.0 },
            reportedCodes = ui.thaliReportedNutrients,
            openChapters = ui.openDetailChapters,
            hideZeros = ui.hideZeros,
            profileKey = ui.profileKey,
            useKcal = ui.useKcal,
            onToggleChapter = { vm.toggleChapter(it, isDetail = true) },
            onTapNutrient = { code ->
                expandedNutrientCode = if (expandedNutrientCode == code) null else code
            },
            expandedNutrientCode = expandedNutrientCode,
            expandedContent = { meta, depth ->
                InlineNutrientContributors(
                    meta = meta,
                    ui = ui,
                    indentDepth = depth,
                    onInspectFood = { food, grams -> vm.openFoodInExplore(food.code, grams) }
                )
            }
        )
            }
            }
            TopScrollFade(modifier = Modifier.align(Alignment.TopCenter), height = 28.dp, visible = isScrolled)
        }
    }
}

@Composable
private fun InlineNutrientContributors(
    meta: NutrientMeta,
    ui: NivaUiState,
    indentDepth: Int = 0,
    onInspectFood: (FoodItem, Int) -> Unit
) {
    val p = LocalNivaPalette.current
    val totalVal = ui.thaliTotals[meta.code] ?: 0.0
    val contributors = remember(meta.code, ui.thali) {
        ui.thali.mapNotNull { entry ->
            val f = ui.foodsByCode[entry.code] ?: return@mapNotNull null
            val v = IfctMath.scaledValue(f, meta.code, entry.grams)
            if (v <= 0.0) return@mapNotNull null
            Triple(f, entry.grams, v)
        }.sortedByDescending { it.third }
    }

    var barsVisible by remember(meta.code) { mutableStateOf(false) }
    LaunchedEffect(meta.code) { barsVisible = true }

    val startPad = 20.dp + (indentDepth.coerceAtMost(3) * 14).dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startPad, end = 20.dp, bottom = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(p.tonal1)
            .border(0.75.dp, p.hairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "SOURCES IN YOUR DAY",
            fontFamily = NivaFonts.Manrope,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.5.sp,
            letterSpacing = 0.8.sp,
            color = p.inkDim
        )

        if (contributors.isEmpty()) {
            Text(
                text = "None of your logged foods contain this nutrient.",
                fontFamily = NivaFonts.Manrope,
                fontSize = 13.sp,
                color = p.inkSub
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                contributors.forEach { (food, grams, v) ->
                    val share = if (totalVal > 0.0) (v / totalVal).toFloat().coerceIn(0f, 1f) else 0f
                    val sharePct = (share * 100f).roundToInt()
                    val shareLabel = if (share > 0f && sharePct == 0) "<1%" else "$sharePct%"
                    val animShare by animateFloatAsState(
                        targetValue = if (barsVisible) share.coerceAtLeast(0.03f) else 0f,
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                        label = "inlineBar_${meta.code}_${food.code}"
                    )
                    val vFmt = IfctMath.formatNutrient(meta.code, v, meta, ui.useKcal)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onInspectFood(food, grams) }
                            .padding(vertical = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = food.name,
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = p.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(1.dp))
                                FoodMetaText(
                                    items = listOf(IfctMath.formatQuantity(food, grams), "${vFmt.value} ${vFmt.unit}")
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = shareLabel,
                                    fontFamily = NivaFonts.Mono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    letterSpacing = (-0.3).sp,
                                    color = p.acc
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = p.inkDim.copy(alpha = 0.7f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(p.track)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animShare)
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(p.acc)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Architectural Editorial Food Explorer:
 * - "In Thali" badge if already logged
 * - Horizontal scrollable regional names
 * - Context-aware portion presets (oil tsp/tbsp, eggs, milk glass, whey scoop, bowl)
 * - Centered easy-tap inline quantity stepper
 * - Edge-to-edge All Nutrients ledger
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    ui: NivaUiState,
    vm: NivaViewModel,
    bottomPadding: PaddingValues,
    forcedFoodCode: String? = null
) {
    val p = LocalNivaPalette.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val db = ui.db ?: return
    val activeCode = forcedFoodCode ?: ui.selectedCode
    val food = if (activeCode.isNotEmpty()) ui.foodsByCode[activeCode] else null
    if (food == null) return

    LaunchedEffect(food.code) {
        listState.scrollToItem(0)
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) focusManager.clearFocus()
    }

    val existingEntry = ui.thali.firstOrNull { it.code == food.code && it.meal == ui.activeMealSlot.id }
    var mealMenuOpen by remember { mutableStateOf(false) }

    val energyRaw = IfctMath.scaledValue(food, "enerc", ui.grams).coerceAtLeast(0.0)
    val targetKcal = energyRaw / 4.184
    val useDecimalKcal = targetKcal > 0.0 && targetKcal < 10.0
    val primaryEnergyText = if (ui.useKcal) {
        if (useDecimalKcal) String.format(Locale.US, "%.1f", targetKcal).removeSuffix(".0")
        else String.format(Locale.US, "%,d", targetKcal.roundToInt())
    } else {
        String.format(Locale.US, "%,d", energyRaw.roundToInt())
    }
    val primaryEnergyUnit = if (ui.useKcal) "kcal" else "kJ"
    val protG = IfctMath.scaledValue(food, "protcnt", ui.grams)
    val carbG = IfctMath.scaledValue(food, "choavldf", ui.grams)
    val fatG = IfctMath.scaledValue(food, "fatce", ui.grams)
    val fiberG = IfctMath.scaledValue(food, "fibtg", ui.grams)
    val waterG = IfctMath.scaledValue(food, "water", ui.grams)
    val macroCal = protG * 4.0 + carbG * 4.0 + fatG * 9.0
    val pPct = if (macroCal > 0) ((protG * 4.0 / macroCal) * 100.0).roundToInt() else 0
    val cPct = if (macroCal > 0) ((carbG * 4.0 / macroCal) * 100.0).roundToInt() else 0
    val fPct = if (macroCal > 0) (100 - pPct - cPct).coerceAtLeast(0) else 0

    val regional = remember(food.code) { IfctMath.parseLanguages(food.localNames) }
    val nonZeroCount = remember(food.code, db) {
        db.nutrients.count { it.code !in IfctConstants.HIDDEN_AGGREGATE_CODES && (food.values[it.code] ?: 0.0) > 0.0 }
    }

    val standouts = remember(food.code, ui.grams, ui.profileKey, ui.bodyProfile, ui.rulesVersion, ui.useKcal) {
        db.nutrients.mapNotNull { meta ->
            if (meta.code in IfctConstants.HIDDEN_AGGREGATE_CODES ||
                meta.chapter == "amino" || meta.code == "enerc" || meta.code == "water" || meta.code == "na" ||
                meta.code == "protcnt" || meta.code == "choavldf" || meta.code == "fatce"
            ) {
                return@mapNotNull null
            }
            val v = IfctMath.scaledValue(food, meta.code, ui.grams)
            if (v <= 0.0) return@mapNotNull null
            val rda = IfctMath.getRdaInfo(meta.code, v, meta, ui.profileKey, ui.useKcal, trpVal = IfctMath.scaledValue(food, "trp", ui.grams))
            val pct = rda?.pct ?: return@mapNotNull null
            if (pct < 8.0) return@mapNotNull null
            Triple(meta, v, rda)
        }.sortedByDescending { it.third.pct ?: 0.0 }.take(6)
    }

    val ratios = remember(food.code, ui.grams, ui.profileKey, ui.bodyProfile, ui.rulesVersion, ui.useKcal) {
        IfctMath.computeRatios(db.nutrientsByCode, ui.profileKey, ui.useKcal, isWholeDay = false) {
            IfctMath.scaledValue(food, it, ui.grams)
        }
    }

    val scope = rememberCoroutineScope()
    val isScrolled by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 2 }
    }
    val showFoodInHeader by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 110 }
    }
    val cleanEyebrow = remember(food.code, food.groupName) {
        when {
            food.code.startsWith("USDA_") -> "USDA"
            food.code.startsWith("INDB_") || food.code.startsWith("REC_") -> "RECIPE"
            food.code.startsWith("DSLD_") -> "SUPPLEMENT"
            food.code.startsWith("OFF_") -> "PACKAGED"
            food.code.startsWith("CUST_") -> "CUSTOM"
            else -> "IFCT"
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val dietLabel = remember(food.tags) { IfctMath.getDietLabel(food.tags).uppercase(Locale.US) }
    val prepLabel = remember(food.code, food.name, food.tags) { IfctConstants.foodPrepState(food) }
    val dietDotColor = when {
        dietLabel.contains("NON") || dietLabel.contains("MEAT") -> p.mFat
        dietLabel.contains("FISH") -> p.mCarb
        dietLabel.contains("EGG") -> p.warn
        else -> p.good
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { focusManager.clearFocus() },
        contentPadding = PaddingValues(
            top = statusTop + 16.dp,
            bottom = navBottom + 92.dp
        )
    ) {
        item(key = "exp_header") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val styledTitle = remember(food.name, p.ink, p.inkDim) {
                    val parenIdx = food.name.indexOf('(')
                    val commaIdx = food.name.indexOf(',')
                    val splitIdx = when {
                        parenIdx > 0 -> parenIdx
                        commaIdx > 0 -> commaIdx
                        else -> -1
                    }
                    buildAnnotatedString {
                        if (splitIdx > 0) {
                            val mainPart = food.name.substring(0, splitIdx).trimEnd()
                            val qualPart = food.name.substring(splitIdx)
                            withStyle(
                                SpanStyle(
                                    fontFamily = NivaFonts.Signature,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 26.sp,
                                    color = p.ink
                                )
                            ) { append(mainPart) }
                            if (parenIdx > 0) append(" ")
                            withStyle(
                                SpanStyle(
                                    fontFamily = NivaFonts.Signature,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 18.sp,
                                    color = p.inkDim
                                )
                            ) { append(qualPart) }
                        } else {
                            withStyle(
                                SpanStyle(
                                    fontFamily = NivaFonts.Signature,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 26.sp,
                                    color = p.ink
                                )
                            ) { append(food.name) }
                        }
                    }
                }
                Text(
                    text = styledTitle,
                    lineHeight = 32.sp
                )

                // Data source + subtle tinted diet micro-tag anchored cleanly beneath the food title
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = cleanEyebrow,
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp,
                        color = p.inkDim,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(dietDotColor.copy(alpha = 0.13f))
                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = dietLabel,
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.9.sp,
                            color = dietDotColor,
                            maxLines = 1
                        )
                    }
                    if (prepLabel != null) {
                        val prepColor = if (prepLabel == "RAW") p.warn else p.inkSub
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(prepColor.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = prepLabel,
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.9.sp,
                                color = prepColor,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Quiet single-line regional names with generous right-edge fade
                if (regional.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            regional.forEachIndexed { idx, reg ->
                                Text(
                                    text = if (idx < regional.lastIndex) "${reg.language}: ${reg.name}," else "${reg.language}: ${reg.name}",
                                    fontFamily = NivaFonts.Manrope,
                                    fontSize = 12.sp,
                                    color = p.inkDim,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.width(28.dp))
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(36.dp)
                                .height(18.dp)
                                .background(Brush.horizontalGradient(listOf(Color.Transparent, p.bg)))
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        // Editorial Hero Row: Energy (left) + Inline Quantity Stepper (right)
        item(key = "exp_macros") {
            val isTab = IfctMath.isTabletSupplement(food)
            val fontScale = LocalDensity.current.fontScale
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                val compactHero = maxWidth < 330.dp || fontScale >= 1.2f
                val heroFontSize = when {
                    primaryEnergyText.length >= 5 && compactHero -> 30.sp
                    primaryEnergyText.length >= 5 -> 36.sp
                    compactHero -> 36.sp
                    else -> 44.sp
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.toggleKcal()
                            }
                            .padding(end = 6.dp)
                    ) {
                        RollingNumberText(
                            text = primaryEnergyText,
                            numericValue = if (ui.useKcal) targetKcal else energyRaw,
                            style = TextStyle(
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = heroFontSize,
                                lineHeight = heroFontSize,
                                letterSpacing = (-1.4).sp,
                                fontFeatureSettings = "tnum",
                                color = p.ink
                            )
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = primaryEnergyUnit,
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = p.inkDim,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }

                    InlineQuantityStepper(
                        grams = ui.grams,
                        isTablet = isTab,
                        onStep = { delta ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val step = if (isTab) (if (delta > 0) 50 else -50) else delta
                            vm.setGrams((ui.grams + step).coerceAtLeast(if (isTab) 50 else 1))
                        },
                        onDirectChange = { vm.setGrams(it) }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Sleek 4dp Macro Proportion Bar + 3-Column Macro Breakdown (directly below kcal with clean breathing room)
        item(key = "exp_macro_strip") {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                MacroProportionBar(
                    pPct = pPct,
                    cPct = cPct,
                    fPct = fPct,
                    hasData = macroCal > 0.0
                )
                Spacer(Modifier.height(14.dp))
                MacroHairlineStrip(
                    protG.coerceAtLeast(0.0), pPct,
                    carbG.coerceAtLeast(0.0), cPct,
                    fatG.coerceAtLeast(0.0), fPct
                )
            }
            Spacer(Modifier.height(22.dp))
        }

        item(key = "exp_tabs") {
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                ModernSlidingTabSwitcher(
                    selectedIndex = if (ui.exploreSubTab == ExploreSubTab.OVERVIEW) 0 else 1,
                    leftLabel = "Overview",
                    rightLabel = "All Nutrients ($nonZeroCount)",
                    onSelect = { idx ->
                        focusManager.clearFocus()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.setExploreSubTab(if (idx == 0) ExploreSubTab.OVERVIEW else ExploreSubTab.ALL_NUTRIENTS)
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        item(key = "exp_tab_body") {
            AnimatedContent(
                targetState = ui.exploreSubTab,
                transitionSpec = {
                    val toAll = targetState != ExploreSubTab.OVERVIEW
                    val dir = if (toAll) 1 else -1
                    (slideInHorizontally(tween(220, easing = NivaEasing)) { dir * (it / 8) } + fadeIn(tween(170, easing = NivaEasing))) togetherWith
                        (slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { -dir * (it / 10) } + fadeOut(tween(130, easing = FastOutSlowInEasing)))
                },
                label = "expSubTabBody"
            ) { subTab ->
                if (subTab == ExploreSubTab.OVERVIEW) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STANDOUT NUTRIENTS",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.2.sp,
                                color = p.inkDim
                            )
                            Text(
                                text = "% DAILY VALUE",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.8.sp,
                                color = p.inkDim.copy(alpha = 0.72f)
                            )
                        }

                        if (standouts.isEmpty()) {
                            Text(
                                text = "No standout vitamin or mineral % RDA at this serving size.",
                                fontFamily = NivaFonts.Manrope,
                                fontSize = 13.5.sp,
                                color = p.inkDim,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                            )
                        } else {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.6.dp, color = p.sep)
                            standouts.forEach { (meta, v, _) ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 11.dp)
                                ) {
                                    NutrientMetricRow(
                                        meta = meta,
                                        rawVal = v,
                                        profileKey = ui.profileKey,
                                        useKcal = ui.useKcal,
                                        indentDepth = 0,
                                        onClick = null,
                                        trpVal = IfctMath.scaledValue(food, "trp", ui.grams),
                                        showRdaSuffix = false
                                    )
                                }
                            }
                        }
                        if (ratios.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            FoodInsightsGrid(ratios = ratios, horizontalPadding = 20.dp)
                        }
                    }
                } else {
                    EdgeToEdgeNutrientAccordionsColumn(
                        db = db,
                        getValue = { IfctMath.scaledValue(food, it, ui.grams) },
                        reportedCodes = food.values.keys,
                        openChapters = ui.openChapters,
                        hideZeros = ui.hideZeros,
                        profileKey = ui.profileKey,
                        useKcal = ui.useKcal,
                        onToggleChapter = { vm.toggleChapter(it, isDetail = false) },
                        onTapNutrient = null
                    )
                }
            }
        }
    }
        // Permanent opaque status-bar shield (prevents text ever colliding with status bar clock!)
        // + 100% opaque slim sticky bar when scrolled past hero title
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.bg)
                    .statusBarsPadding()
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = showFoodInHeader,
                enter = fadeIn(tween(160, easing = FastOutSlowInEasing)) + expandVertically(tween(180, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(120, easing = FastOutSlowInEasing)) + shrinkVertically(tween(150, easing = FastOutSlowInEasing))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.bg)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { scope.launch { listState.animateScrollToItem(0) } }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = food.name,
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = p.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Text(
                            text = "${IfctMath.formatQuantity(food, ui.grams)}  $primaryEnergyText $primaryEnergyUnit",
                            style = TextStyle(
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                                color = p.inkSub
                            ),
                            maxLines = 1
                        )
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = p.sep)
                }
            }
            TopScrollFade(visible = isScrolled && !showFoodInHeader, height = 22.dp)
        }

        // Soft bottom edge scrim so scrolling nutrients glide smoothly behind the floating pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(navBottom + 68.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, p.bg.copy(alpha = 0.78f), p.bg)
                    )
                )
        )

        // Sleek Low-Profile Floating Bottom-Center Pill: [ Breakfast ⌄  ( + Log ) ]
        val isLoggedUnchanged = existingEntry != null && existingEntry.grams == ui.grams
        val ctaBg by animateColorAsState(
            targetValue = when {
                isLoggedUnchanged -> p.good.copy(alpha = 0.16f)
                existingEntry != null -> p.acc
                else -> p.ink
            },
            animationSpec = tween(200, easing = FastOutSlowInEasing),
            label = "floatLogBg"
        )
        val ctaInk by animateColorAsState(
            targetValue = when {
                isLoggedUnchanged -> p.good
                existingEntry != null -> p.accInk
                else -> p.bg
            },
            animationSpec = tween(200, easing = FastOutSlowInEasing),
            label = "floatLogInk"
        )
        val mealChevRot by animateFloatAsState(
            targetValue = if (mealMenuOpen) 180f else 0f,
            animationSpec = spring(dampingRatio = 1f, stiffness = 460f),
            label = "floatMealChev"
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (p.isDark) Color(0xFF17171A) else p.tonal1,
                shadowElevation = 10.dp,
                tonalElevation = 0.dp,
                border = BorderStroke(0.75.dp, if (p.isDark) p.ink.copy(alpha = 0.11f) else p.hairline)
            ) {
                val pillHeight = (42f * LocalDensity.current.fontScale.coerceIn(1f, 1.28f)).dp
                Row(
                    modifier = Modifier
                        .height(pillHeight)
                        .padding(start = 5.dp, end = 3.dp, top = 3.dp, bottom = 3.dp)
                        .animateContentSize(spring(dampingRatio = 0.9f, stiffness = 500f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Left: Meal selector zone
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    mealMenuOpen = true
                                }
                                .padding(start = 11.dp, end = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = ui.activeMealSlot.label,
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = p.inkSub
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = "Choose meal",
                                tint = p.inkDim,
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer { rotationZ = mealChevRot }
                            )
                        }
                        DropdownMenu(
                            expanded = mealMenuOpen,
                            onDismissRequest = { mealMenuOpen = false },
                            offset = DpOffset(0.dp, (-8).dp),
                            shape = RoundedCornerShape(14.dp),
                            containerColor = p.tonal1,
                            tonalElevation = 0.dp,
                            shadowElevation = 10.dp,
                            border = BorderStroke(0.75.dp, p.hairline),
                            modifier = Modifier.width(142.dp)
                        ) {
                            MealSlot.values().forEach { slot ->
                                val selected = slot == ui.activeMealSlot
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            mealMenuOpen = false
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            vm.setActiveMealSlot(slot)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = slot.label,
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = if (selected) p.acc else p.inkSub
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = p.acc,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right: Nested high-contrast Log / Update / Logged capsule
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(ctaBg)
                            .clickable {
                                focusManager.clearFocus()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                vm.addToThali(food.code, ui.grams)
                            }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isLoggedUnchanged) {
                            Icon(Icons.Rounded.Check, null, tint = ctaInk, modifier = Modifier.size(14.dp))
                        }
                        val actionLabel = when {
                            existingEntry == null -> "+ Log"
                            isLoggedUnchanged -> "Logged"
                            else -> "Update"
                        }
                        Text(
                            text = actionLabel,
                            style = TextStyle(
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum",
                                color = ctaInk
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Razor-clean 4dp segmented horizontal macro proportion bar. */
@Composable
private fun MacroProportionBar(
    pPct: Int,
    cPct: Int,
    fPct: Int,
    hasData: Boolean
) {
    val p = LocalNivaPalette.current
    val animP by animateFloatAsState(
        targetValue = if (hasData) pPct.coerceAtLeast(0).toFloat() else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 420f),
        label = "macroBarP"
    )
    val animC by animateFloatAsState(
        targetValue = if (hasData) cPct.coerceAtLeast(0).toFloat() else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 420f),
        label = "macroBarC"
    )
    val animF by animateFloatAsState(
        targetValue = if (hasData) fPct.coerceAtLeast(0).toFloat() else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 420f),
        label = "macroBarF"
    )
    val total = animP + animC + animF
    if (!hasData || total <= 0.1f) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(p.hairline.copy(alpha = 0.45f))
        )
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(50)),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (animP > 0.5f) {
            Box(
                modifier = Modifier
                    .weight(animP)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(p.mProt)
            )
        }
        if (animC > 0.5f) {
            Box(
                modifier = Modifier
                    .weight(animC)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(p.mCarb)
            )
        }
        if (animF > 0.5f) {
            Box(
                modifier = Modifier
                    .weight(animF)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(p.mFat)
            )
        }
    }
}

/** Zero-clip 2-column editorial insights grid for Food Detail Overview. */
@Composable
private fun FoodInsightsGrid(
    ratios: List<RatioCardData>,
    horizontalPadding: Dp = 20.dp
) {
    val p = LocalNivaPalette.current
    val haptic = LocalHapticFeedback.current
    if (ratios.isEmpty()) return
    var activeIndex by remember(ratios) { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
    ) {
        HorizontalDivider(thickness = 0.6.dp, color = p.sep)
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "NUTRITION INSIGHTS",
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = p.inkDim
            )
            if (ratios.any { it.detail.isNotEmpty() }) {
                Text(
                    text = "Tap any metric",
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = p.inkDim.copy(alpha = 0.65f)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        val rows = ratios.chunked(2)
        rows.forEachIndexed { rowIdx, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                pair.forEachIndexed { colIdx, r ->
                    val subColor = when (r.tone) {
                        RatioTone.GOOD -> p.good
                        RatioTone.WARN -> p.warn
                        RatioTone.NEUTRAL -> p.inkSub
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (r.detail.isNotEmpty()) {
                                    Modifier.clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        activeIndex = rowIdx * 2 + colIdx
                                    }
                                } else Modifier
                            )
                            .padding(
                                start = if (colIdx == 1) 14.dp else 0.dp,
                                end = if (colIdx == 0 && pair.size == 2) 14.dp else 0.dp,
                                top = 3.dp,
                                bottom = 3.dp
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = r.label.uppercase(Locale.US),
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.7.sp,
                                color = p.inkDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (r.detail.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = p.inkDim.copy(alpha = 0.45f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = r.value,
                            style = TextStyle(
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                fontFeatureSettings = "tnum",
                                color = p.ink
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = r.subtitle,
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = subColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (colIdx == 0 && pair.size == 2) {
                        Box(
                            modifier = Modifier
                                .width(0.75.dp)
                                .height(46.dp)
                                .align(Alignment.CenterVertically)
                                .background(p.sep)
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
            if (rowIdx < rows.lastIndex) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.6.dp, color = p.sep.copy(alpha = 0.6f))
                Spacer(Modifier.height(14.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    activeIndex?.let { startIdx ->
        NutrientInsightDetailSheet(
            ratios = ratios,
            initialIndex = startIdx,
            scopeLabel = "FOOD QUALITY",
            onDismiss = { activeIndex = null }
        )
    }
}

/** Crisp architectural spring-sliding switcher for Overview | All Nutrients. */
@Composable
fun ModernSlidingTabSwitcher(
    selectedIndex: Int,
    leftLabel: String,
    rightLabel: String,
    onSelect: (Int) -> Unit
) {
    val p = LocalNivaPalette.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        val halfW: Dp = maxWidth / 2
        val indicatorOffset: Dp by animateDpAsState(
            targetValue = if (selectedIndex == 0) 0.dp else halfW,
            animationSpec = tween(durationMillis = 220, easing = NivaEasing),
            label = "tabSlide"
        )

        HorizontalDivider(
            modifier = Modifier.align(Alignment.BottomCenter),
            thickness = 0.75.dp,
            color = p.sep
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = indicatorOffset)
                .width(halfW)
                .height(2.dp)
                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                .background(p.acc)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            listOf(leftLabel, rightLabel).forEachIndexed { idx, label ->
                val active = selectedIndex == idx
                val textColor by animateColorAsState(
                    targetValue = if (active) p.ink else p.inkDim,
                    animationSpec = tween(180),
                    label = "tabColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 14.sp,
                        color = textColor
                    )
                }
            }
        }
    }
}

/** Unified Editorial Sub-Route Top Bar (36dp circular Back | Centered uppercase title | optional circular trailing) */
@Composable
fun SubRouteHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    onTitleClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val p = LocalNivaPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(36.dp)
                .clip(CircleShape)
                .background(p.tonal1)
                .border(0.75.dp, p.hairline, CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.ArrowBack, "Back", tint = p.ink, modifier = Modifier.size(18.dp))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 46.dp)
                .then(if (onTitleClick != null) Modifier.clickable(onClick = onTitleClick) else Modifier)
        ) {
            Text(
                text = title.uppercase(Locale.US),
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 2.1.sp,
                color = p.inkDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        fontFeatureSettings = "tnum",
                        color = p.inkSub
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailing != null) {
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                trailing()
            }
        }
    }
}

@Composable
fun RatioHorizontalStrip(ratios: List<RatioCardData>, horizontalPadding: Dp = 0.dp) {
    val p = LocalNivaPalette.current
    val haptic = LocalHapticFeedback.current
    if (ratios.isEmpty()) return
    var activeIndex by remember(ratios) { mutableStateOf<Int?>(null) }

    Box(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = horizontalPadding, end = horizontalPadding + 16.dp, top = 16.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(ratios, key = { _, r -> r.label }) { idx, r ->
                val subColor = when (r.tone) {
                    RatioTone.GOOD -> p.good
                    RatioTone.WARN -> p.warn
                    RatioTone.NEUTRAL -> p.inkSub
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier
                            .widthIn(min = 124.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (r.detail.isNotEmpty()) {
                                    Modifier.clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        activeIndex = idx
                                    }
                                } else Modifier
                            )
                            .padding(end = if (idx < ratios.lastIndex) 16.dp else 0.dp, top = 3.dp, bottom = 3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = r.label.uppercase(Locale.US),
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.6.sp,
                                color = p.inkDim,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (r.detail.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = p.inkDim.copy(alpha = 0.45f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = r.value,
                            style = TextStyle(
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                fontFeatureSettings = "tnum",
                                color = p.ink
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = r.subtitle,
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = subColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (idx < ratios.lastIndex) {
                        Box(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .width(0.75.dp)
                                .height(38.dp)
                                .background(p.sep)
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(28.dp)
                .height(78.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, p.bg)))
        )
    }

    activeIndex?.let { startIdx ->
        NutrientInsightDetailSheet(
            ratios = ratios,
            initialIndex = startIdx,
            scopeLabel = "WHOLE-DAY BALANCE",
            onDismiss = { activeIndex = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NutrientInsightDetailSheet(
    ratios: List<RatioCardData>,
    initialIndex: Int,
    scopeLabel: String,
    onDismiss: () -> Unit
) {
    if (ratios.isEmpty()) return
    val p = LocalNivaPalette.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val safeInitial = initialIndex.coerceIn(0, ratios.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { ratios.size })
    val chipListState = rememberLazyListState()

    LaunchedEffect(pagerState.currentPage) {
        chipListState.animateScrollToItem((pagerState.currentPage - 1).coerceAtLeast(0))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = p.ink,
        scrimColor = Color.Black.copy(alpha = 0.64f),
        shape = RoundedCornerShape(0.dp),
        dragHandle = null,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(p.tonal1)
                .border(1.dp, p.hairline, RoundedCornerShape(28.dp))
                .padding(top = 12.dp, bottom = 20.dp)
        ) {
            // Drag pill
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(p.inkDim.copy(alpha = 0.28f))
            )
            Spacer(Modifier.height(14.dp))

            // Top bar: Scope + Page count + Done
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = scopeLabel,
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        color = p.inkDim
                    )
                    if (ratios.size > 1) {
                        Text(
                            text = "${pagerState.currentPage + 1}/${ratios.size}",
                            style = TextStyle(
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum",
                                color = p.inkDim.copy(alpha = 0.65f)
                            )
                        )
                    }
                }
                Text(
                    text = "Done",
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = p.acc,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // Quick-switch metric strip when multiple insights exist
            if (ratios.size > 1) {
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    state = chipListState,
                    contentPadding = PaddingValues(horizontal = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(ratios, key = { _, r -> r.label }) { idx, r ->
                        val selected = pagerState.currentPage == idx
                        val shortLabel = when {
                            r.label.startsWith("Protein Quality") -> "Protein AAS"
                            r.label.startsWith("Protein Density") -> "Protein %"
                            r.label.startsWith("Direct EPA") -> "EPA + DHA"
                            r.label.startsWith("Omega-6") -> "ω-6 : ω-3"
                            r.label.startsWith("Potassium") -> "K : Na"
                            r.label.startsWith("Calcium") -> "Ca : Mg"
                            r.label.startsWith("Zinc") -> "Zn : Cu"
                            r.label.startsWith("Phytate") -> "Phytate : Zn"
                            else -> r.label
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) p.acc.copy(alpha = 0.16f) else p.bg.copy(alpha = 0.55f))
                                .border(
                                    0.75.dp,
                                    if (selected) p.acc.copy(alpha = 0.5f) else p.hairline,
                                    RoundedCornerShape(50)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = shortLabel,
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = if (selected) p.acc else p.inkSub,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Swipeable Insight Pages
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(180, easing = NivaEasing)),
                verticalAlignment = Alignment.Top
            ) { page ->
                val insight = ratios[page]
                val toneColor = when (insight.tone) {
                    RatioTone.GOOD -> p.good
                    RatioTone.WARN -> p.warn
                    RatioTone.NEUTRAL -> p.inkSub
                }
                val pillBg = when (insight.tone) {
                    RatioTone.GOOD -> p.good.copy(alpha = 0.14f)
                    RatioTone.WARN -> p.warn.copy(alpha = 0.14f)
                    RatioTone.NEUTRAL -> p.bg.copy(alpha = 0.65f)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                ) {
                    Text(
                        text = insight.label,
                        fontFamily = NivaFonts.Signature,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 23.sp,
                        lineHeight = 28.sp,
                        color = p.ink
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = insight.value,
                            style = TextStyle(
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                letterSpacing = (-0.6).sp,
                                fontFeatureSettings = "tnum",
                                color = p.ink
                            )
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(pillBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = insight.subtitle,
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = toneColor,
                                maxLines = 1
                            )
                        }
                    }

                    // Live Visual Range Spectrum Bar
                    if (insight.scale != null) {
                        Spacer(Modifier.height(16.dp))
                        InsightRangeSpectrum(
                            scale = insight.scale,
                            benchmark = insight.benchmark
                        )
                    } else if (insight.benchmark.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Target: ${insight.benchmark}",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = p.inkDim
                        )
                    }

                    if (insight.detail.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(thickness = 0.6.dp, color = p.sep)
                        Spacer(Modifier.height(13.dp))
                        Text(
                            text = insight.detail,
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.5.sp,
                            lineHeight = 19.5.sp,
                            color = p.inkSub
                        )
                    }

                    if (insight.guidance.isNotEmpty()) {
                        Spacer(Modifier.height(13.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(toneColor.copy(alpha = 0.85f))
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = insight.guidance,
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                lineHeight = 19.5.sp,
                                color = p.ink
                            )
                        }
                    }

                    if (insight.source.isNotEmpty()) {
                        Spacer(Modifier.height(15.dp))
                        Text(
                            text = "Reference: ${insight.source}",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.sp,
                            color = p.inkDim.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightRangeSpectrum(
    scale: RatioScale,
    benchmark: String
) {
    val p = LocalNivaPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val dotSize = 12.dp
            val maxOffset = (maxWidth - dotSize).coerceAtLeast(0.dp)
            val markerOffset = maxOffset * scale.markerFraction.coerceIn(0f, 1f)

            // Segmented color track
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                scale.segments.forEach { (weight, segTone) ->
                    val segColor = when (segTone) {
                        RatioTone.GOOD -> p.good.copy(alpha = 0.65f)
                        RatioTone.WARN -> p.warn.copy(alpha = 0.68f)
                        RatioTone.NEUTRAL -> p.inkDim.copy(alpha = 0.28f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(weight.coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(segColor)
                    )
                }
            }

            // Live reading marker dot
            Box(
                modifier = Modifier
                    .offset(x = markerOffset)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(p.tonal1)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(p.ink)
            )
        }

        Spacer(Modifier.height(5.dp))

        // Clean tick labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            scale.ticks.forEach { tick ->
                Text(
                    text = tick,
                    style = TextStyle(
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        fontFeatureSettings = "tnum",
                        color = p.inkDim
                    )
                )
            }
        }

        if (benchmark.isNotEmpty()) {
            Spacer(Modifier.height(7.dp))
            Text(
                text = "Target: $benchmark",
                style = TextStyle(
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                    color = p.inkSub
                )
            )
        }
    }
}

/**
 * Full-Width Edge-to-Edge Nutrient Ledger Accordions:
 * - Zero side borders or floating margins
 * - Filters out meaningless Total Vitamins / Total Minerals sums
 * - Uses common names + optional chemical sub-names + `↳` hierarchy connectors
 */
@Composable
private fun EdgeToEdgeNutrientAccordionsColumn(
    db: IfctDatabase,
    getValue: (String) -> Double,
    reportedCodes: Set<String>? = null,
    openChapters: Set<String>,
    hideZeros: Boolean,
    profileKey: String,
    useKcal: Boolean,
    onToggleChapter: (String) -> Unit,
    onTapNutrient: ((String) -> Unit)? = null
) {
    val p = LocalNivaPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        IfctConstants.CHAPTERS.forEach { ch ->
            val chNutrients = IfctConstants.orderedChapterNutrients(ch.id, db.nutrientsByChapter[ch.id] ?: emptyList())
            val nonZero = chNutrients.count { getValue(it.code) > 0.0 }
            val visible = if (hideZeros) chNutrients.filter { getValue(it.code) > 0.0 } else chNutrients
            val isOpen = ch.id in openChapters && visible.isNotEmpty()
            val chevronRot: Float by animateFloatAsState(
                targetValue = if (isOpen) 180f else 0f,
                animationSpec = tween(200, easing = NivaEasing),
                label = "colChev_${ch.id}"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleChapter(ch.id) }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ch.label.uppercase(Locale.US),
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        letterSpacing = 1.1.sp,
                        color = p.ink
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$nonZero/${chNutrients.size}",
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = p.acc
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = p.inkSub,
                    modifier = Modifier
                        .size(19.dp)
                        .graphicsLayer { rotationZ = chevronRot }
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                thickness = 0.75.dp,
                color = p.hairline
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = isOpen,
                enter = fadeIn(tween(160, easing = NivaEasing)) + expandVertically(tween(200, easing = NivaEasing)),
                exit = fadeOut(tween(100)) + shrinkVertically(tween(160, easing = FastOutSlowInEasing))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    visible.forEachIndexed { idx, meta ->
                        val isLast = idx == visible.lastIndex
                        val adjustedDepth = IfctConstants.displayNutrientDepth(ch.id, meta, VITAMIN_SUBCOMPONENTS)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (onTapNutrient != null) Modifier.clickable { onTapNutrient(meta.code) } else Modifier)
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            val isPartialVitA = meta.code in setOf("retol", "cartbeq", "cartb", "carta", "crypxb") &&
                                getValue("vita") > 1e-6 &&
                                (getValue("retol") + getValue("cartbeq") / 12.0) < getValue("vita") * 0.78
                            NutrientMetricRow(
                                meta = meta,
                                rawVal = getValue(meta.code),
                                profileKey = profileKey,
                                useKcal = useKcal,
                                indentDepth = adjustedDepth,
                                onClick = null,
                                trpVal = getValue("trp"),
                                isPartialBreakdown = isPartialVitA,
                                isReported = reportedCodes == null || meta.code in reportedCodes
                            )
                        }
                        if (isLast) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                thickness = 0.75.dp,
                                color = p.hairline
                            )
                        }
                    }
                }
            }
        }
    }
}

fun LazyListScope.edgeToEdgeNutrientAccordions(
    db: IfctDatabase,
    getValue: (String) -> Double,
    reportedCodes: Set<String>? = null,
    openChapters: Set<String>,
    hideZeros: Boolean,
    profileKey: String,
    useKcal: Boolean,
    onToggleChapter: (String) -> Unit,
    onTapNutrient: (String) -> Unit,
    expandedNutrientCode: String? = null,
    expandedContent: (@Composable (NutrientMeta, Int) -> Unit)? = null
) {
    IfctConstants.CHAPTERS.forEachIndexed { _, ch ->
        val chNutrients = IfctConstants.orderedChapterNutrients(ch.id, db.nutrientsByChapter[ch.id] ?: emptyList())
        val nonZero = chNutrients.count { getValue(it.code) > 0.0 }
        val visible = if (hideZeros) chNutrients.filter { getValue(it.code) > 0.0 } else chNutrients
        val isOpen = ch.id in openChapters && visible.isNotEmpty()

        item(key = "ch_hdr_${ch.id}") {
            val p = LocalNivaPalette.current
            val chevronRot: Float by animateFloatAsState(
                targetValue = if (isOpen) 180f else 0f,
                animationSpec = spring<Float>(dampingRatio = 0.78f, stiffness = 360f),
                label = "chev_${ch.id}"
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent)
                        .clickable { onToggleChapter(ch.id) }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ch.label.uppercase(Locale.US),
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            letterSpacing = 1.1.sp,
                            color = p.ink
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "$nonZero/${chNutrients.size}",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = p.acc
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = p.inkSub,
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer { rotationZ = chevronRot }
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    thickness = 1.dp,
                    color = p.hairline
                )
            }
        }

        if (isOpen) {
            itemsIndexed(visible, key = { _, meta -> "nut_${ch.id}_${meta.code}" }) { idx, meta ->
                val p = LocalNivaPalette.current
                val isLast = idx == visible.lastIndex
                val isExpanded = expandedContent != null && expandedNutrientCode == meta.code
                val adjustedDepth = IfctConstants.displayNutrientDepth(ch.id, meta, VITAMIN_SUBCOMPONENTS)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTapNutrient(meta.code) }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        val isPartialVitA = meta.code in setOf("retol", "cartbeq", "cartb", "carta", "crypxb") &&
                            getValue("vita") > 1e-6 &&
                            (getValue("retol") + getValue("cartbeq") / 12.0) < getValue("vita") * 0.78
                        NutrientMetricRow(
                            meta = meta,
                            rawVal = getValue(meta.code),
                            profileKey = profileKey,
                            useKcal = useKcal,
                            indentDepth = adjustedDepth,
                            onClick = null,
                            trpVal = getValue("trp"),
                            isPartialBreakdown = isPartialVitA,
                            isReported = reportedCodes == null || meta.code in reportedCodes
                        )
                    }
                    if (expandedContent != null) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isExpanded,
                            enter = fadeIn(tween(180)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(130)) + shrinkVertically(tween(180, easing = FastOutSlowInEasing))
                        ) {
                            expandedContent(meta, adjustedDepth)
                        }
                    }
                    if (isLast) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            thickness = 1.dp,
                            color = p.hairline
                        )
                    }
                }
            }
        }
    }
}

/** High-Contrast Nutrient Row: Common Name + subtle Chemical Name + auto-scaled value + 100% green fix. */
@Composable
fun NutrientMetricRow(
    meta: NutrientMeta,
    rawVal: Double,
    profileKey: String,
    useKcal: Boolean,
    indentDepth: Int,
    onClick: (() -> Unit)?,
    trpVal: Double = 0.0,
    isPartialBreakdown: Boolean = false,
    showRdaSuffix: Boolean = true,
    isReported: Boolean = true
) {
    val p = LocalNivaPalette.current
    val displayName = IfctMath.commonNutrientName(meta.code, meta.name)
    val chemSub = IfctMath.chemicalNutrientSub(meta.code)
    val isUnassayed = (!isReported || meta.code == "choln") && rawVal <= 0.0
    val fmt = IfctMath.formatNutrient(meta.code, rawVal, meta, useKcal)
    val rda = if (isUnassayed) null else IfctMath.getRdaInfo(meta.code, rawVal, meta, profileKey, useKcal, trpVal = trpVal)
    val pct = rda?.pct
    val targetBarFraction = ((pct ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
    val barFraction: Float by animateFloatAsState(
        targetValue = targetBarFraction,
        animationSpec = spring(dampingRatio = 1f, stiffness = 380f),
        label = "nutBar_${meta.code}"
    )
    val targetBarColor = when {
        rda?.overUl == true -> p.danger
        rda?.nearUl == true -> p.warn
        (pct ?: 0.0).roundToInt() >= 100 -> p.good
        else -> p.acc
    }
    val barColor by animateColorAsState(
        targetValue = targetBarColor,
        animationSpec = tween(220),
        label = "nutCol_${meta.code}"
    )
    val animPctInt = (pct ?: 0.0).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = (indentDepth.coerceAtMost(3) * 14).dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (indentDepth > 0) {
                        Text(
                            text = "↳",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = p.inkSub.copy(alpha = 0.7f)
                        )
                    }
                    Text(
                        text = displayName,
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = if (meta.isAggregate) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = p.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    val effChemSub = when {
                        meta.code == "nia" && trpVal > 0.0 -> "Niacin Eq"
                        isPartialBreakdown && chemSub != null -> "$chemSub (partial)"
                        isPartialBreakdown -> "partial"
                        else -> chemSub
                    }
                    val chemRedundant = effChemSub != null && (
                        displayName.contains(effChemSub, ignoreCase = true) ||
                        displayName.contains(effChemSub.trimEnd('s', 'S'), ignoreCase = true)
                    )
                    if (effChemSub != null && !chemRedundant) {
                        Text(
                            text = effChemSub,
                            fontFamily = NivaFonts.Manrope,
                            fontSize = 12.5.sp,
                            color = p.inkDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (rda?.overUl == true) {
                        MiniBadge("OVER UL", p.danger.copy(alpha = 0.18f), p.danger)
                    } else if (rda?.nearUl == true) {
                        MiniBadge("NEAR UL", p.warn.copy(alpha = 0.18f), p.warn)
                    }
                }
                Spacer(Modifier.height(2.dp))
                val tightSpace = SpanStyle(fontFamily = NivaFonts.Manrope, fontSize = 10.sp, letterSpacing = 0.sp)
                val slashStyle = SpanStyle(fontFamily = NivaFonts.Manrope, fontSize = 12.5.sp, color = p.inkDim.copy(alpha = 0.75f), letterSpacing = 0.sp)
                val annotatedAmount = buildAnnotatedString {
                    if (isUnassayed) {
                        withStyle(SpanStyle(fontFamily = NivaFonts.Manrope, color = p.inkDim, fontWeight = FontWeight.Normal)) {
                            append("Not reported")
                        }
                    } else {
                        withStyle(SpanStyle(color = p.inkSub, fontWeight = FontWeight.SemiBold)) {
                            append(fmt.value)
                        }
                        withStyle(tightSpace) { append(" ") }
                        withStyle(SpanStyle(fontFamily = NivaFonts.Manrope, color = p.inkSub, fontWeight = FontWeight.Medium, fontSize = 12.5.sp)) {
                            append(fmt.unit)
                        }
                        if (meta.code == "nia" && trpVal > 0.0) {
                            val trpEqMg = (trpVal / 60.0) * 1000.0
                            if (trpEqMg >= 0.1) {
                                withStyle(SpanStyle(fontFamily = NivaFonts.Manrope, color = p.inkDim, fontWeight = FontWeight.Normal, fontSize = 12.sp)) {
                                    append(" (+${String.format(Locale.US, "%.1f", trpEqMg)} Trp)")
                                }
                            }
                        }
                    }
                    val targetRaw = rda?.targetStr
                    if (!targetRaw.isNullOrEmpty()) {
                        val isMacro = meta.code == "enerc" || meta.code == "protcnt" || meta.code == "choavldf" || meta.code == "fatce"
                        val tParts = targetRaw.split(" ", limit = 2)
                        withStyle(slashStyle) { append(" / ") }
                        withStyle(SpanStyle(color = p.inkDim, fontWeight = FontWeight.Normal)) {
                            append(tParts[0])
                        }
                        if (tParts.size > 1) {
                            withStyle(tightSpace) { append(" ") }
                            withStyle(SpanStyle(fontFamily = NivaFonts.Manrope, color = p.inkDim, fontWeight = FontWeight.Normal, fontSize = 12.5.sp)) {
                                append(if (isMacro || !showRdaSuffix) tParts[1] else "${tParts[1]} RDA")
                            }
                        } else if (!isMacro && showRdaSuffix) {
                            withStyle(SpanStyle(fontFamily = NivaFonts.Manrope, color = p.inkDim, fontWeight = FontWeight.Normal, fontSize = 12.5.sp)) {
                                append(" RDA")
                            }
                        }
                    }
                    if (!rda?.ulStr.isNullOrEmpty() && (rda?.overUl == true || rda?.nearUl == true)) {
                        withStyle(SpanStyle(fontFamily = NivaFonts.Manrope, color = if (rda?.overUl == true) p.danger else p.warn, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)) {
                            append("  UL ${rda?.ulStr}")
                        }
                    }
                }
                Text(
                    text = annotatedAmount,
                    style = TextStyle(
                        fontFamily = NivaFonts.Manrope,
                        fontSize = 12.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    modifier = Modifier.padding(start = if (indentDepth > 0) 19.dp else 0.dp)
                )
            }

            val displayPctStr = when {
                pct == null -> "—"
                pct >= 1.0 -> "$animPctInt%"
                else -> rda.pctStr.ifEmpty { "—" }
            }
            val pctTextColor = when {
                pct == null -> p.inkDim
                rda?.overUl == true -> p.danger
                rda?.nearUl == true -> p.warn
                pct.roundToInt() >= 100 -> p.good
                else -> p.inkSub
            }
            Text(
                text = displayPctStr,
                style = TextStyle(
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    fontFeatureSettings = "tnum",
                    color = pctTextColor
                )
            )
        }

        if (pct != null) {
            Spacer(Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(p.track)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
private fun MiniBadge(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            fontFamily = NivaFonts.Manrope,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.5.sp,
            letterSpacing = 0.4.sp,
            color = fg
        )
    }
}

private val VITAMIN_SUBCOMPONENTS = setOf(
    "retol", "cartbeq",
    "ergcal", "chocal", "doh25",
    "vitk1", "vitk2",
    "tocpha", "tocphb", "tocphg", "tocphd",
    "toctra", "toctrb", "toctrg", "toctrd"
)

/** Compact fixed-width spring-sliding 2-segment toggle (Active | All) — zero width jumping or flashing! */
@Composable
fun MiniSegmentedToggle(
    leftLabel: String,
    rightLabel: String,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val p = LocalNivaPalette.current
    val pillBg = p.tonal2

    BoxWithConstraints(
        modifier = Modifier
            .width(128.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(p.tonal1)
            .padding(3.dp)
    ) {
        val halfW: Dp = maxWidth / 2
        val offsetX: Dp by animateDpAsState(
            targetValue = if (selectedIndex == 0) 0.dp else halfW,
            animationSpec = spring<Dp>(dampingRatio = 0.78f, stiffness = 400f),
            label = "miniSegSlide"
        )

        Box(
            modifier = Modifier
                .offset(x = offsetX)
                .width(halfW)
                .fillMaxHeight()
                .clip(RoundedCornerShape(7.dp))
                .background(pillBg)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            listOf(leftLabel, rightLabel).forEachIndexed { idx, label ->
                val active = selectedIndex == idx
                val textColor by animateColorAsState(
                    targetValue = if (active) p.acc else p.inkDim,
                    animationSpec = tween(160),
                    label = "miniSegCol_$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

