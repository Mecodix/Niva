package com.niva.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import com.niva.model.FoodItem
import com.niva.model.GapSuggestion
import com.niva.model.IfctConstants
import com.niva.model.IfctMath
import com.niva.model.MealSlot
import com.niva.model.ThaliEntry
import com.niva.ui.theme.FoodMetaText
import com.niva.ui.theme.NivaBowlArc
import com.niva.ui.theme.NivaChip
import com.niva.ui.theme.NivaEasing
import com.niva.ui.theme.NivaFonts
import com.niva.ui.theme.RollingNumberText
import com.niva.ui.theme.LocalNivaPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntOffset
import java.util.Locale
import kotlin.math.roundToInt
import com.niva.ui.theme.TopScrollFade

/**
 * Niva v4.0 Home Screen:
 * - Functional Steaming Bowl filling toward daily calorie target + subtle breathing steam on goal
 * - Elevated Expandable "Close Your Gaps" directly attached below Micronutrients 12/24 bar
 * - Clean Eaten/Planned checkmark circle (○ -> ✓) + Long-press to reorder (zero permanent drag handle clutter!)
 * - Generous +140dp bottom scroll breathing room so floating dock never overlaps content
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThaliHomeScreen(
    ui: NivaUiState,
    vm: NivaViewModel,
    bottomPadding: PaddingValues
) {
    val p = LocalNivaPalette.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var rowHeightPx by remember { mutableFloatStateOf(with(density) { 68.dp.toPx() }) }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) focusManager.clearFocus()
    }

    var draggingCode by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    val collapsedMeals = remember { mutableStateMapOf<String, Boolean>() }

    val targets = IfctMath.effectiveTargets(ui.profileKey, ui.bodyProfile)
    val kcalTarget = targets.kcalTarget

    val totalKj = ui.thaliTotals["enerc"] ?: 0.0
    val rawKcal = (totalKj / 4.184).roundToInt()
    val protG = ui.thaliTotals["protcnt"] ?: 0.0
    val carbG = ui.thaliTotals["choavldf"] ?: 0.0
    val fatG = ui.thaliTotals["fatce"] ?: 0.0

    val macroCal = protG * 4.0 + carbG * 4.0 + fatG * 9.0
    val pPct = if (macroCal > 0) ((protG * 4.0 / macroCal) * 100.0).roundToInt() else 0
    val cPct = if (macroCal > 0) ((carbG * 4.0 / macroCal) * 100.0).roundToInt() else 0
    val fPct = if (macroCal > 0) (100 - pPct - cPct).coerceAtLeast(0) else 0
    val totalMicros = IfctConstants.CORE_MICROS.size
    val microPct = ui.microScorePct
    val animMicroCount: Int by animateIntAsState(ui.microsMetCount, spring(dampingRatio = 1f, stiffness = 420f), label = "animMicroC")
    val animMicroPct: Int by animateIntAsState(microPct, spring(dampingRatio = 1f, stiffness = 420f), label = "animMicroPct")
    val animMicroBar: Float by animateFloatAsState(
        targetValue = (microPct / 100f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 1f, stiffness = 380f),
        label = "animMicroBar"
    )

    val bowlFill = (rawKcal.toFloat() / kcalTarget.toFloat()).coerceIn(0f, 1f)
    val goalReached = microPct >= 75 || rawKcal >= kcalTarget || protG >= targets.proteinG

    val isScrolled by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 2 }
    }
    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        userScrollEnabled = draggingCode == null,
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { focusManager.clearFocus() },
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 144.dp
        )
    ) {
        // 1. OPEN-CANVAS HERO CALORIE INSTRUMENT + FUNCTIONAL STEAMING BOWL
        item(key = "hero_summary") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.openSubRoute(SubRoute.THALI_DETAIL)
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            RollingNumberText(
                                text = String.format(Locale.US, "%,d", rawKcal),
                                numericValue = rawKcal.toDouble(),
                                style = TextStyle(
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 48.sp,
                                    lineHeight = 50.sp,
                                    letterSpacing = (-1.6).sp,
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
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        val remainingKcal = kcalTarget - rawKcal
                        val remainingText = when {
                            remainingKcal > 0 -> "${String.format(Locale.US, "%,d", remainingKcal)} kcal left"
                            remainingKcal == 0 -> "Target reached"
                            else -> "Over by ${String.format(Locale.US, "%,d", -remainingKcal)} kcal"
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = remainingText,
                            style = TextStyle(
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                fontFeatureSettings = "tnum",
                                color = if (remainingKcal < 0) p.warn else p.inkDim
                            )
                        )
                    }

                    NivaBowlArc(
                        protPct = pPct,
                        carbPct = cPct,
                        fatPct = fPct,
                        hasData = macroCal > 0.0,
                        fillFraction = bowlFill,
                        goalReached = goalReached,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                Spacer(Modifier.height(22.dp))

                MacroTargetStrip(
                    protG = protG,
                    protTarget = targets.proteinG,
                    carbG = carbG,
                    carbTarget = targets.carbsG,
                    fatG = fatG,
                    fatTarget = targets.fatG
                )

                Spacer(Modifier.height(22.dp))

                // 2. UNIFIED-CANVAS MICRONUTRIENTS + EXPANDABLE "CLOSE YOUR GAPS" (ZERO CARD BOXES)
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Micronutrients 12/24 (50%) -> Tap opens Full Breakdown
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                focusManager.clearFocus()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.openSubRoute(SubRoute.THALI_DETAIL)
                            }
                            .padding(vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Micronutrients",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = p.inkSub
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$animMicroPct%",
                                    style = TextStyle(
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum",
                                        color = if (microPct >= 95) p.good else p.ink
                                    )
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$animMicroCount/$totalMicros at 100%",
                                    style = TextStyle(
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        fontFeatureSettings = "tnum",
                                        color = p.inkDim
                                    )
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Breakdown",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = p.acc
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Full day nutrition",
                                    tint = p.acc,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(p.track)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animMicroBar)
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (microPct >= 100) p.good else p.acc)
                            )
                        }
                    }

                    // Directly linked Expandable "Close Your Gaps" Drawer on unified canvas
                    if (ui.thali.isNotEmpty() && ui.topDeficits.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        val chevronRot: Float by animateFloatAsState(
                            targetValue = if (ui.gapsExpanded) 180f else 0f,
                            animationSpec = tween(200),
                            label = "gapsChev"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    vm.toggleGapsExpanded()
                                }
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val topLabel = ui.topDeficits.take(3).joinToString(", ") { (code, _) ->
                                IfctMath.commonNutrientName(code, ui.db?.nutrientsByCode?.get(code)?.name ?: code).substringBefore(" (")
                            }
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Close Your Gaps",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = p.ink
                                )
                                if (!ui.gapsExpanded) {
                                    Text(
                                        text = "Low: $topLabel",
                                        fontFamily = NivaFonts.Manrope,
                                        fontSize = 12.5.sp,
                                        color = p.inkDim,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle gap suggestions",
                                tint = p.inkSub,
                                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = chevronRot }
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = ui.gapsExpanded,
                            enter = fadeIn(tween(180)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(130)) + shrinkVertically(tween(180, easing = FastOutSlowInEasing))
                        ) {
                            CloseYourGapsInlineContent(
                                ui = ui,
                                onDietChange = { vm.setGapDiet(it) },
                                onBudgetChange = { vm.setGapCalBudget(it) },
                                onInspectFood = { sug ->
                                    focusManager.clearFocus()
                                    vm.openFoodInExplore(sug.food.code, sug.servingGrams)
                                },
                                onSkipFood = { sug ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.skipGapSuggestion(sug.food.code)
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        // 3. LOGGED FOODS LEDGER HEADER
        item(key = "planned_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LOGGED FOODS",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            letterSpacing = 1.2.sp,
                            color = p.inkDim
                        )
                        Text(
                            text = "${ui.thali.size}",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = p.inkDim
                        )
                    }

                }
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = p.sep.copy(alpha = 0.65f))
            }
        }

        // EDGE-TO-EDGE HAIRLINE LEDGER ROWS (Always show Breakfast/Lunch/Dinner/Snacks so every + targets a clear meal)
        if (true) {
            val currentSlot = MealSlot.defaultForCurrentHour()
            val isToday = ui.selectedDateLabel == "Today"
            val entriesByMeal = ui.thali.groupBy { MealSlot.fromId(it.meal) }
            for (slot in MealSlot.values()) {
                val mealEntries = entriesByMeal[slot].orEmpty()
                if (mealEntries.isEmpty()) {
                    val isCurrentSlot = isToday && slot == currentSlot
                    item(key = "meal_empty_${ui.selectedDateIso}_${slot.id}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.openSearchForMeal(slot)
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = slot.label.uppercase(Locale.US),
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                letterSpacing = 0.9.sp,
                                color = if (isCurrentSlot) p.inkSub else p.inkDim
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .then(if (isCurrentSlot) Modifier.background(p.tonal2) else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add to ${slot.label}",
                                    tint = if (isCurrentSlot) p.ink else p.inkSub,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.6.dp, color = p.sep)
                    }
                } else {
                    val mealKcal = mealEntries.sumOf { e ->
                        val f = ui.foodsByCode[e.code] ?: return@sumOf 0.0
                        IfctMath.effectiveEnergyKjPer100(f) * (e.grams / 100.0) / 4.184
                    }.roundToInt()
                    val mealProt = mealEntries.sumOf { e ->
                        val f = ui.foodsByCode[e.code] ?: return@sumOf 0.0
                        (f.values["protcnt"] ?: 0.0) * (e.grams / 100.0)
                    }.roundToInt()
                    val dailyFePct = IfctMath.getRdaInfo(
                        "fe",
                        ui.thaliTotals["fe"] ?: 0.0,
                        ui.db?.nutrientsByCode?.get("fe"),
                        ui.profileKey,
                        ui.useKcal
                    )?.pct ?: 0.0
                    val mealMicroNote = IfctMath.computeMealMicroNote(mealEntries, ui.foodsByCode, dailyFePct)

                    val isMealCollapsed = collapsedMeals[slot.id] == true
                    item(key = "meal_hdr_${ui.selectedDateIso}_${slot.id}") {
                        val chevronAngle by animateFloatAsState(
                            targetValue = if (isMealCollapsed) -90f else 0f,
                            animationSpec = tween(180, easing = NivaEasing),
                            label = "mealChev_${slot.id}"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    collapsedMeals[slot.id] = !isMealCollapsed
                                }
                                .padding(start = 20.dp, end = 14.dp, top = 14.dp, bottom = if (isMealCollapsed) 14.dp else 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = slot.label.uppercase(Locale.US),
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.9.sp,
                                    color = p.inkDim
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = if (isMealCollapsed) "Expand ${slot.label}" else "Collapse ${slot.label}",
                                    tint = p.inkDim,
                                    modifier = Modifier.size(16.dp).rotate(chevronAngle)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "$mealKcal kcal   ${mealProt}g P",
                                    style = TextStyle(
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum",
                                        color = p.inkSub
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            focusManager.clearFocus()
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            vm.openSearchForMeal(slot)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add to ${slot.label}",
                                        tint = p.inkSub,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "meal_body_${ui.selectedDateIso}_${slot.id}") {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !isMealCollapsed && mealEntries.isNotEmpty(),
                            enter = fadeIn(tween(210, easing = NivaEasing)) +
                                expandVertically(
                                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 400f),
                                    expandFrom = Alignment.Top
                                ),
                            exit = fadeOut(tween(145, easing = NivaEasing)) +
                                shrinkVertically(
                                    animationSpec = tween(200, easing = NivaEasing),
                                    shrinkTowards = Alignment.Top
                                )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                mealEntries.forEachIndexed { index, entry ->
                                    key("thali_${ui.selectedDateIso}_${entry.meal}_${entry.code}") {
                        val food = ui.foodsByCode[entry.code]
                        if (food != null) {
                            val entryKey = "${entry.meal}_${entry.code}"
                            val fullEntryKey = "${ui.selectedDateIso}_${entry.meal}_${entry.code}"
                            val isDragging = draggingCode == entryKey
                            var isDismissed by remember(fullEntryKey) { mutableStateOf(false) }
                            val isJustRestored = ui.lastRestoredEntryKey == fullEntryKey
                            val visibilityState = remember(fullEntryKey) {
                                MutableTransitionState(initialState = !isJustRestored).apply {
                                    targetState = true
                                }
                            }
                            LaunchedEffect(isDismissed) {
                                if (isDismissed) visibilityState.targetState = false
                            }
                            LaunchedEffect(isJustRestored) {
                                if (isJustRestored) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visibleState = visibilityState,
                                enter = expandVertically(
                                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
                                    expandFrom = Alignment.Top
                                ) + fadeIn(tween(260, easing = NivaEasing)) + slideInHorizontally(
                                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                                    initialOffsetX = { -it / 5 }
                                ),
                                exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(150)),
                                modifier = Modifier
                                    .zIndex(if (isDragging) 5f else 0f)
                                    .onSizeChanged { if (it.height > 0 && !isDragging) rowHeightPx = it.height.toFloat() }
                            ) {
                                RubberySwipeToDeleteRow(
                                    entryKey = fullEntryKey,
                                    enabled = draggingCode == null && !isDismissed,
                                    onDismissConfirmed = {
                                        if (!isDismissed) {
                                            isDismissed = true
                                            vm.scheduleRemoveFromThali(food.code, entry.meal, ui.selectedDateIso, delayMs = 210L)
                                        }
                                    }
                                ) {
                                    ThaliLedgerRow(
                                        entry = entry,
                                        food = food,
                                        showDivider = index < mealEntries.lastIndex,
                                        isDragging = isDragging,
                                        dragTranslationY = if (isDragging) dragOffsetY else 0f,
                                        onDragStart = {
                                            focusManager.clearFocus()
                                            val liveIdx = mealEntries.indexOfFirst { it.code == entry.code && it.meal == entry.meal }
                                            if (liveIdx >= 0) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                draggingCode = entryKey
                                                draggingIndex = liveIdx
                                                dragOffsetY = 0f
                                            }
                                        },
                                        onDragDelta = { deltaY ->
                                            if (draggingCode == entryKey && draggingIndex >= 0 && mealEntries.isNotEmpty()) {
                                                dragOffsetY += deltaY
                                                val stepPx = rowHeightPx.coerceAtLeast(40f)
                                                val target = (draggingIndex + (dragOffsetY / stepPx).roundToInt())
                                                    .coerceIn(0, mealEntries.lastIndex)
                                                if (target != draggingIndex) {
                                                    vm.moveThaliItemInMeal(slot.id, draggingIndex, target)
                                                    dragOffsetY -= (target - draggingIndex) * stepPx
                                                    draggingIndex = target
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            draggingCode = null
                                            draggingIndex = -1
                                            dragOffsetY = 0f
                                        },
                                        onToggleEaten = {
                                            focusManager.clearFocus()
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            vm.toggleThaliItemEaten(food.code, entry.meal)
                                        },
                                        onOpenExplore = {
                                            focusManager.clearFocus()
                                            vm.openFoodInExplore(food.code, entry.grams, slot)
                                        },
                                        onDirectGramsChange = { newG -> vm.setThaliItemGrams(food.code, newG, entry.meal) }
                                    )
                                }
                            }
                        }
                                    }
                                }

                                if (mealMicroNote != null) {
                                    Text(
                                        text = mealMicroNote,
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        lineHeight = 16.5.sp,
                                        color = p.acc.copy(alpha = 0.90f),
                                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                    item(key = "meal_div_${ui.selectedDateIso}_${slot.id}") {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp), thickness = 0.75.dp, color = p.sep)
                    }
                }
            }
            val prevPreview = ui.prevDayPreview
            if (ui.thali.isEmpty() && prevPreview != null) {
                item(key = "copy_prev_day_${ui.selectedDateIso}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.copyPreviousDayToCurrent()
                            }
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Custom minimalist repeat-arc vector art blended directly into the canvas
                            Canvas(modifier = Modifier.size(22.dp)) {
                                val sw = 1.65.dp.toPx()
                                val inset = sw * 1.4f
                                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                drawArc(
                                    color = p.inkSub,
                                    startAngle = -55f,
                                    sweepAngle = 285f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                                val arrow = Path().apply {
                                    moveTo(size.width * 0.24f, size.height * 0.16f)
                                    lineTo(size.width * 0.21f, size.height * 0.36f)
                                    lineTo(size.width * 0.41f, size.height * 0.33f)
                                }
                                drawPath(
                                    path = arrow,
                                    color = p.inkSub,
                                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawCircle(
                                    color = p.acc,
                                    radius = 2.1.dp.toPx(),
                                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Repeat previous day",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = p.ink
                                )
                                Text(
                                    text = prevPreview,
                                    style = TextStyle(
                                        fontFamily = NivaFonts.Manrope,
                                        fontSize = 12.5.sp,
                                        fontFeatureSettings = "tnum",
                                        color = p.inkDim
                                    )
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Copy previous day",
                            tint = p.inkDim,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
    TopScrollFade(modifier = Modifier.align(Alignment.TopCenter), visible = isScrolled)
    }
}

/** Sleek minimal inline editable quantity pill for Home. */
@Composable
fun CompactQuantityPill(
    grams: Int,
    isTablet: Boolean = false,
    onDirectChange: (Int) -> Unit
) {
    val p = LocalNivaPalette.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var text by remember { mutableStateOf(grams.toString()) }

    LaunchedEffect(grams) {
        if (text.toIntOrNull() != grams) text = grams.toString()
    }

    if (isTablet) {
        val tabLabel = when {
            grams == 50 -> "½ tab"
            grams == 100 -> "1 tab"
            grams % 100 == 0 -> "${grams / 100} tabs"
            else -> "${String.format(Locale.US, "%.1f", grams / 100.0)} tabs"
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(p.tonal1)
                .border(0.75.dp, p.hairline, RoundedCornerShape(10.dp))
                .clickable {
                    focusManager.clearFocus()
                    val next = when (grams) { 50 -> 100; 100 -> 200; else -> 50 }
                    onDirectChange(next)
                }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tabLabel,
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = p.ink
            )
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(p.tonal1)
                .border(0.75.dp, p.hairline, RoundedCornerShape(10.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { focusRequester.requestFocus() }
                .padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            BasicTextField(
                value = text,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(4)
                    text = filtered
                    val parsed = filtered.toIntOrNull()
                    if (parsed != null && parsed > 0) onDirectChange(parsed)
                },
                singleLine = true,
                cursorBrush = SolidColor(p.acc),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (text.toIntOrNull() == null || (text.toIntOrNull() ?: 0) <= 0) {
                            text = grams.toString()
                        }
                        focusManager.clearFocus()
                    }
                ),
                textStyle = TextStyle(
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = p.ink,
                    textAlign = TextAlign.End
                ),
                modifier = Modifier
                    .focusRequester(focusRequester)
                    .width((text.length.coerceAtLeast(1) * 9 + 6).dp.coerceIn(20.dp, 46.dp))
            )
            Text(
                text = "g",
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = p.inkDim,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

/** Shared Precision Centered Inline Quantity Stepper (used in Explore). */
@Composable
fun InlineQuantityStepper(
    grams: Int,
    isTablet: Boolean = false,
    onStep: (Int) -> Unit,
    onDirectChange: (Int) -> Unit
) {
    val p = LocalNivaPalette.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var text by remember { mutableStateOf(grams.toString()) }

    LaunchedEffect(grams) {
        if (text.toIntOrNull() != grams) text = grams.toString()
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(p.tonal1)
            .border(0.75.dp, p.hairline, RoundedCornerShape(50))
            .padding(horizontal = 3.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable {
                    focusManager.clearFocus()
                    onStep(-10)
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Remove, "Decrease", tint = p.inkSub, modifier = Modifier.size(15.dp))
        }

        if (isTablet) {
            val tabLabel = when {
                grams == 50 -> "½ tab"
                grams == 100 -> "1 tab"
                grams % 100 == 0 -> "${grams / 100} tabs"
                else -> "${String.format(Locale.US, "%.1f", grams / 100.0)} tabs"
            }
            Text(
                text = tabLabel,
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = p.ink,
                modifier = Modifier.widthIn(min = 52.dp).padding(horizontal = 6.dp, vertical = 4.dp),
                textAlign = TextAlign.Center
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .widthIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { focusRequester.requestFocus() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() }.take(4)
                        text = filtered
                        val parsed = filtered.toIntOrNull()
                        if (parsed != null && parsed > 0) onDirectChange(parsed)
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(p.acc),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (text.toIntOrNull() == null || (text.toIntOrNull() ?: 0) <= 0) {
                                text = grams.toString()
                            }
                            focusManager.clearFocus()
                        }
                    ),
                    textStyle = TextStyle(
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = p.ink,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier
                        .focusRequester(focusRequester)
                        .width((text.length.coerceAtLeast(1) * 9 + 10).dp.coerceIn(22.dp, 48.dp))
                )
                Text(
                    text = "g",
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = p.inkDim,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable {
                    focusManager.clearFocus()
                    onStep(10)
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Add, "Increase", tint = p.inkSub, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
fun MacroHairlineStrip(
    protG: Double, pPct: Int,
    carbG: Double, cPct: Int,
    fatG: Double, fPct: Int
) {
    val p = LocalNivaPalette.current
    val colPad = if (LocalDensity.current.fontScale >= 1.15f) 8.dp else 12.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MacroColumn("PROTEIN", protG, pPct, p.mProt, Modifier.weight(1f).padding(end = 4.dp))
        Box(Modifier.width(0.75.dp).height(34.dp).background(p.sep))
        MacroColumn("CARBS", carbG, cPct, p.mCarb, Modifier.weight(1f).padding(start = colPad, end = 4.dp))
        Box(Modifier.width(0.75.dp).height(34.dp).background(p.sep))
        MacroColumn("FAT", fatG, fPct, p.mFat, Modifier.weight(1f).padding(start = colPad))
    }
}

@Composable
private fun MacroColumn(label: String, grams: Double, pct: Int, dotColor: Color, modifier: Modifier) {
    val p = LocalNivaPalette.current
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 0.7.sp,
                color = p.inkDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            RollingNumberText(
                text = "${String.format(Locale.US, "%.1f", grams)}g",
                numericValue = grams,
                style = TextStyle(
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    fontFeatureSettings = "tnum",
                    color = p.ink
                )
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "$pct%",
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = p.inkSub,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 1.dp)
            )
        }
    }
}

@Composable
private fun MacroTargetStrip(
    protG: Double, protTarget: Double,
    carbG: Double, carbTarget: Double,
    fatG: Double, fatTarget: Double
) {
    val p = LocalNivaPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MacroTargetColumn("PROTEIN", protG, protTarget, p.mProt, Modifier.weight(1f).padding(end = 10.dp))
        Box(Modifier.width(0.75.dp).height(42.dp).background(p.sep))
        MacroTargetColumn("CARBS", carbG, carbTarget, p.mCarb, Modifier.weight(1f).padding(start = 10.dp, end = 10.dp))
        Box(Modifier.width(0.75.dp).height(42.dp).background(p.sep))
        MacroTargetColumn("FAT", fatG, fatTarget, p.mFat, Modifier.weight(1f).padding(start = 10.dp))
    }
}

@Composable
private fun MacroTargetColumn(
    label: String,
    grams: Double,
    targetG: Double,
    dotColor: Color,
    modifier: Modifier
) {
    val p = LocalNivaPalette.current
    val safeTarget = targetG.coerceAtLeast(1.0)
    val frac by animateFloatAsState(
        targetValue = (grams / safeTarget).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 1f, stiffness = 380f),
        label = "macroBar_$label"
    )
    val curText = when {
        grams <= 0.0 -> "0"
        grams >= 10.0 -> grams.roundToInt().toString()
        else -> String.format(Locale.US, "%.1f", grams)
    }
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 0.7.sp,
                color = p.inkDim
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            RollingNumberText(
                text = curText,
                numericValue = grams,
                style = TextStyle(
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    fontFeatureSettings = "tnum",
                    color = p.ink
                )
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = "/ ${safeTarget.roundToInt()}g",
                style = TextStyle(
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    fontFeatureSettings = "tnum",
                    color = p.inkDim
                ),
                maxLines = 1,
                modifier = Modifier.padding(bottom = 1.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(p.track)
        ) {
            if (frac > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(dotColor)
                )
            }
        }
    }
}

/** Rubbery, accidental-swipe-safe left-swipe-to-remove wrapper with haptic arming detent and spring-back. */
@Composable
private fun RubberySwipeToDeleteRow(
    entryKey: String,
    enabled: Boolean,
    onDismissConfirmed: () -> Unit,
    content: @Composable () -> Unit
) {
    val p = LocalNivaPalette.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val offsetX = remember(entryKey) { Animatable(0f) }
    var rowWidthPx by remember(entryKey) { mutableFloatStateOf(0f) }
    var isArmed by remember(entryKey) { mutableStateOf(false) }
    var isCommitting by remember(entryKey) { mutableStateOf(false) }
    val latestOnDismiss by rememberUpdatedState(onDismissConfirmed)

    val minArmPx = with(density) { 156.dp.toPx() }
    val maxArmPx = with(density) { 220.dp.toPx() }
    val fallbackWidthPx = with(density) { 320.dp.toPx() }
    val effectiveWidthPx = rowWidthPx.coerceAtLeast(fallbackWidthPx)
    val armThresholdPx = (effectiveWidthPx * 0.48f)
        .coerceIn(minArmPx, maxArmPx)
        .coerceAtMost(effectiveWidthPx * 0.56f)
    val armedVisualPx = armThresholdPx * 0.66f

    val progress = (-offsetX.value / armedVisualPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val iconScale by animateFloatAsState(
        targetValue = if (isArmed) 1.14f else 0.76f + 0.18f * progress,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 460f),
        label = "swipeDeleteIconScale"
    )
    val releaseLabelAlpha by animateFloatAsState(
        targetValue = if (isArmed) 1f else 0f,
        animationSpec = tween(150, easing = NivaEasing),
        label = "swipeReleaseLabelAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { if (it.width > 0) rowWidthPx = it.width.toFloat() }
    ) {
        if (offsetX.value < -0.5f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(p.danger.copy(alpha = (0.06f + 0.16f * progress + if (isArmed) 0.04f else 0f).coerceAtMost(0.28f)))
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (releaseLabelAlpha > 0.01f) {
                        Text(
                            text = "Release",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = p.danger.copy(alpha = releaseLabelAlpha)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove",
                        tint = p.danger.copy(alpha = if (isArmed) 1f else 0.60f + 0.35f * progress),
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = offsetX.value }
                .pointerInput(entryKey, enabled, isCommitting) {
                    if (!enabled || isCommitting) return@pointerInput
                    var rawDragPx = 0f
                    var wasArmed = false
                    detectHorizontalDragGestures(
                        onDragStart = {
                            rawDragPx = 0f
                            wasArmed = false
                            isArmed = false
                            scope.launch { offsetX.stop() }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            val curWidth = rowWidthPx.coerceAtLeast(fallbackWidthPx)
                            val curArmThreshold = (curWidth * 0.48f)
                                .coerceIn(minArmPx, maxArmPx)
                                .coerceAtMost(curWidth * 0.56f)
                            val curArmedVisual = curArmThreshold * 0.66f
                            val nextRaw = (rawDragPx + dragAmount).coerceAtMost(0f)
                            if (nextRaw < 0f || rawDragPx < 0f) {
                                change.consume()
                            }
                            rawDragPx = nextRaw
                            val absRaw = -rawDragPx
                            val visualDist = if (absRaw <= 0f) {
                                0f
                            } else if (absRaw <= curArmThreshold) {
                                val t = absRaw / curArmThreshold
                                curArmedVisual * (t * (1.16f - 0.16f * t))
                            } else {
                                val extra = absRaw - curArmThreshold
                                (curArmedVisual + extra * 0.24f).coerceAtMost(curWidth * 0.62f)
                            }
                            val nowArmed = absRaw >= curArmThreshold
                            if (nowArmed != wasArmed) {
                                wasArmed = nowArmed
                                isArmed = nowArmed
                                haptic.performHapticFeedback(
                                    if (nowArmed) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                )
                            }
                            scope.launch { offsetX.snapTo(-visualDist) }
                        },
                        onDragCancel = {
                            wasArmed = false
                            isArmed = false
                            scope.launch {
                                offsetX.animateTo(
                                    0f,
                                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f)
                                )
                            }
                        },
                        onDragEnd = {
                            if (wasArmed && !isCommitting) {
                                isCommitting = true
                                isArmed = false
                                focusManager.clearFocus()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val curWidth = rowWidthPx.coerceAtLeast(fallbackWidthPx)
                                scope.launch {
                                    offsetX.animateTo(
                                        -curWidth,
                                        animationSpec = tween(165, easing = FastOutSlowInEasing)
                                    )
                                    latestOnDismiss()
                                }
                            } else {
                                wasArmed = false
                                isArmed = false
                                scope.launch {
                                    offsetX.animateTo(
                                        0f,
                                        animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f)
                                    )
                                }
                            }
                        }
                    )
                }
        ) {
            content()
        }
    }
}

/** Clean Ledger Food Row: Eaten/Planned Checkmark Circle (○ -> ✓) + Long-Press Reorder (No drag handle clutter!). */
@Composable
private fun ThaliLedgerRow(
    entry: ThaliEntry,
    food: FoodItem,
    showDivider: Boolean,
    isDragging: Boolean,
    dragTranslationY: Float,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onToggleEaten: () -> Unit,
    onOpenExplore: () -> Unit,
    onDirectGramsChange: (Int) -> Unit
) {
    val p = LocalNivaPalette.current
    val kcal = (IfctMath.scaledValue(food, "enerc", entry.grams) / 4.184).roundToInt()
    val prot = IfctMath.scaledValue(food, "protcnt", entry.grams)
    val latestDragStart by rememberUpdatedState(onDragStart)
    val latestDragDelta by rememberUpdatedState(onDragDelta)
    val latestDragEnd by rememberUpdatedState(onDragEnd)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = dragTranslationY
                scaleX = if (isDragging) 1.015f else 1f
                scaleY = if (isDragging) 1.015f else 1f
                shadowElevation = if (isDragging) 14f else 0f
            }
            .background(if (isDragging) p.tonal1 else p.bg)
            .pointerInput("${entry.meal}_${entry.code}") {
                detectDragGesturesAfterLongPress(
                    onDragStart = { latestDragStart() },
                    onDragEnd = { latestDragEnd() },
                    onDragCancel = { latestDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        latestDragDelta(dragAmount.y)
                    }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !isDragging, onClick = onOpenExplore)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = food.name,
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = p.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                FoodMetaText(
                    items = listOf("$kcal kcal", "${String.format(Locale.US, "%.1f", prot)}g P")
                )
            }

            CompactQuantityPill(
                grams = entry.grams,
                isTablet = IfctMath.isTabletSupplement(food),
                onDirectChange = onDirectGramsChange
            )
        }
        if (showDivider) {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = p.sep.copy(alpha = 0.65f))
        }
    }
}

/** Elevated Expandable "Close Your Gaps" Panel directly attached under the Micronutrients bar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloseYourGapsInlineContent(
    ui: NivaUiState,
    onDietChange: (String) -> Unit,
    onBudgetChange: (Int) -> Unit,
    onInspectFood: (GapSuggestion) -> Unit,
    onSkipFood: (GapSuggestion) -> Unit
) {
    val p = LocalNivaPalette.current
    val db = ui.db

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quiet filter strip (borderless soft tonal chips, zero meal/box clutter)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LOWEST TODAY",
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 0.9.sp,
                color = p.inkDim
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val nextDiet = when (ui.gapDiet) { "veg" -> "egg"; "egg" -> "all"; else -> "veg" }
                val dietLabel = when (ui.gapDiet) { "veg" -> "Veg"; "egg" -> "Egg"; else -> "All" }
                NivaChip(backgroundColor = p.tonal1, onClick = { onDietChange(nextDiet) }, modifier = Modifier.height(26.dp)) {
                    Text(dietLabel, fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = p.inkSub, modifier = Modifier.padding(horizontal = 10.dp))
                }
                val nextBudget = when (ui.gapCalBudget) { 150 -> 250; 250 -> 400; 400 -> 9999; else -> 150 }
                val budgetLabel = if (ui.gapCalBudget >= 9000) "Any kcal" else "≤${ui.gapCalBudget} kcal"
                NivaChip(backgroundColor = p.tonal1, onClick = { onBudgetChange(nextBudget) }, modifier = Modifier.height(26.dp)) {
                    Text(budgetLabel, fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = p.inkSub, modifier = Modifier.padding(horizontal = 10.dp))
                }
            }
        }

        // Borderless inline deficit strip (reads as quiet info)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(ui.topDeficits, key = { it.first }) { (code, pct) ->
                val shortName = IfctMath.compactGapNutrientName(code, db?.nutrientsByCode?.get(code)?.name ?: code)
                Row(
                    modifier = Modifier
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = shortName,
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = p.inkSub,
                        maxLines = 1
                    )
                    Text(
                        text = "$pct%",
                        style = TextStyle(
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            fontFeatureSettings = "tnum",
                            color = p.inkDim
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        if (ui.gapSuggestions.isEmpty()) {
            Text(
                text = "Try raising the calorie budget or switching diet filter.",
                fontFamily = NivaFonts.Manrope,
                fontSize = 13.5.sp,
                color = p.inkDim
            )
        } else {
            HorizontalDivider(thickness = 0.5.dp, color = p.sep.copy(alpha = 0.65f))
            ui.gapSuggestions.forEachIndexed { idx, sug ->
                val topGains = sug.fills.take(2).joinToString(", ") { "+${it.closedPct}% ${it.name}" }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onInspectFood(sug) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = sug.food.name,
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = p.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${sug.servingGrams}g  ${sug.kcal} kcal",
                                style = TextStyle(
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    fontFeatureSettings = "tnum",
                                    color = p.inkDim
                                ),
                                maxLines = 1
                            )
                            if (topGains.isNotEmpty()) {
                                Text(
                                    text = topGains,
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    color = p.good.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onSkipFood(sug) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Swap suggestion",
                            tint = p.inkDim.copy(alpha = 0.7f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (idx < ui.gapSuggestions.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = p.sep.copy(alpha = 0.55f))
                }
            }
            if (ui.gapDiet == "veg" && ui.topDeficits.any { it.first == "vitd" }) {
                Text(
                    text = "15–20 min sunlight or D3 covers remaining Vitamin D.",
                    fontFamily = NivaFonts.Manrope,
                    fontSize = 12.sp,
                    color = p.inkDim
                )
            }
            HorizontalDivider(thickness = 0.6.dp, color = p.sep)
        }
    }
}
