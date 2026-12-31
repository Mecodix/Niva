package com.niva.ui
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.Dp

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import org.json.JSONObject
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niva.model.CookingMethod
import com.niva.model.FoodItem
import com.niva.model.MealSlot
import com.niva.model.RecipeRetentionEngine
import com.niva.model.IfctConstants
import com.niva.model.IfctMath
import com.niva.ui.theme.FoodMetaText
import com.niva.ui.theme.NivaBowlArc
import com.niva.ui.theme.NivaChip
import com.niva.ui.theme.NivaEasing
import com.niva.ui.theme.NivaFonts
import com.niva.ui.theme.RollingNumberText
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.niva.ui.theme.NivaConfirmDialog
import com.niva.ui.theme.NivaDialog
import com.niva.ui.theme.LocalNivaPalette
import com.niva.ui.theme.TopScrollFade
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 7-Day & 30-Day Nutrition Trends Screen (Cronometer Gold Analytics — 100% Free):
 * - Unified #0F0F0E editorial canvas with 7D | 30D sliding toggle
 * - Multi-day average calories, proportional macro bar, and 4-column macro averages
 * - Interactive Compose Canvas Daily Calorie Bar Chart with dashed target reference line
 * - Chronic Micronutrient Shortfalls (< 85% avg)
 */
private data class MacroAvgCol(val valText: String, val targetText: String, val name: String, val dot: Color?)

@Composable
fun TrendsScreen(ui: NivaUiState, vm: NivaViewModel) {
    val p = LocalNivaPalette.current
    val haptic = LocalHapticFeedback.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listState = rememberLazyListState()

    val summary = ui.trendsSummary
    val targets = IfctMath.effectiveTargets(ui.profileKey, ui.bodyProfile)
    var selectedIdx by remember(summary.windowDays, summary.points.size) {
        mutableIntStateOf(summary.points.indexOfLast { it.hasData }.coerceAtLeast(-1))
    }
    var chartMetric by remember { mutableStateOf("kcal") } // "kcal" | "protein" | "fiber"
    var trendsTab by remember { mutableIntStateOf(0) } // 0 = Nutrition, 1 = Weight
    var showAllShortfalls by remember { mutableStateOf(false) }
    val wtSummary = ui.weightTdeeSummary
    var showLogWeightDialog by remember { mutableStateOf(false) }
    var weightInputText by remember { mutableStateOf("") }
    var showWeightHistoryDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
    ) {
        // Single-Row Compact Sticky Header (Back + Centered Nutrition | Weight Pill)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.bg)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(p.tonal1)
                    .border(0.75.dp, p.hairline, CircleShape)
                    .clickable {
                        vm.navigateBack()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = p.ink,
                    modifier = Modifier.size(18.dp)
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .width(184.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(p.tonal1)
                    .border(0.75.dp, p.hairline, RoundedCornerShape(17.dp))
                    .padding(3.dp)
            ) {
                val halfW: Dp = maxWidth / 2
                val offsetX: Dp by animateDpAsState(
                    targetValue = if (trendsTab == 0) 0.dp else halfW,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "trendsTabSlide"
                )
                Box(
                    modifier = Modifier
                        .offset(x = offsetX)
                        .width(halfW)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.tonal2)
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    listOf("Nutrition", "Weight").forEachIndexed { idx, label ->
                        val active = trendsTab == idx
                        val txtColor by animateColorAsState(
                            targetValue = if (active) p.ink else p.inkDim,
                            animationSpec = tween(160),
                            label = "trendsTabCol_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (idx != trendsTab) {
                                        trendsTab = idx
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = txtColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(38.dp))
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = navBottom + 44.dp)
            ) {
                if (trendsTab == 0) {
                item(key = "tr_window_strip") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (summary.excludedPartialDays > 0 && summary.completeDays > 0) "${summary.daysLogged} of ${summary.windowDays} days (${summary.excludedPartialDays} partial excl.)" else "${summary.daysLogged} of ${summary.windowDays} days logged",
                            style = TextStyle(
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum",
                                color = p.inkDim
                            )
                        )
                        MiniSegmentedToggle(
                            leftLabel = "7D",
                            rightLabel = "30D",
                            selectedIndex = if (ui.trendsWindowDays <= 7) 0 else 1,
                            onSelect = { idx ->
                                val nextW = if (idx == 0) 7 else 30
                                if (nextW != ui.trendsWindowDays) {
                                    vm.setTrendsWindow(nextW)
                                }
                            }
                        )
                    }
                }
                if (summary.daysLogged == 0) {
                    item(key = "tr_empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 56.dp, bottom = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Minimalist 7-bar ghost chart visual
                            Canvas(modifier = Modifier.width(120.dp).height(44.dp)) {
                                val heights = listOf(0.35f, 0.65f, 0.50f, 0.85f, 0.72f, 0.45f, 0.92f)
                                val slot = size.width / heights.size
                                val bw = 8.dp.toPx()
                                val rad = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                heights.forEachIndexed { i, f ->
                                    val h = size.height * f
                                    drawRoundRect(
                                        color = if (i == 6) p.acc.copy(alpha = 0.35f) else p.track,
                                        topLeft = Offset(i * slot + (slot - bw) / 2f, size.height - h),
                                        size = Size(bw, h),
                                        cornerRadius = rad
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "No logged days yet",
                                fontFamily = NivaFonts.Signature,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 22.sp,
                                color = p.ink,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Log your meals to unlock multi-day averages, calorie charts, and shortfall tracking.",
                                fontFamily = NivaFonts.Manrope,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                                color = p.inkDim,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 260.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            NivaChip(
                                active = true,
                                onClick = {
                                    vm.selectTab(NivaTab.THALI)
                                },
                                modifier = Modifier.height(38.dp)
                            ) {
                                Text("Log Today", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = p.accInk, modifier = Modifier.padding(horizontal = 18.dp))
                            }
                        }
                    }
                } else {
                    // 1. Crisp Average Hero + Proportional Macro Bar + 4-Column Target Context
                    item(key = "tr_hero") {
                        val mKcal = (summary.avgProtG * 4.0 + summary.avgCarbG * 4.0 + summary.avgFatG * 9.0).coerceAtLeast(1.0)
                        val pShare by animateFloatAsState((summary.avgProtG * 4.0 / mKcal).toFloat().coerceIn(0.05f, 0.9f), tween(320, easing = FastOutSlowInEasing), label = "trP")
                        val cShare by animateFloatAsState((summary.avgCarbG * 4.0 / mKcal).toFloat().coerceIn(0.05f, 0.9f), tween(320, easing = FastOutSlowInEasing), label = "trC")
                        val fShare by animateFloatAsState((summary.avgFatG * 9.0 / mKcal).toFloat().coerceIn(0.05f, 0.9f), tween(320, easing = FastOutSlowInEasing), label = "trF")
                        val animAvgKcal by animateIntAsState(summary.avgKcal, tween(300, easing = FastOutSlowInEasing), label = "trAvgKcal")

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = String.format(Locale.US, "%,d", animAvgKcal),
                                            style = TextStyle(
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 42.sp,
                                                lineHeight = 44.sp,
                                                letterSpacing = (-1.4).sp,
                                                fontFeatureSettings = "tnum",
                                                color = p.ink
                                            )
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "kcal",
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = p.acc,
                                            modifier = Modifier.padding(bottom = 7.dp)
                                        )
                                    }
                                    Text(
                                        text = "avg of ${String.format(Locale.US, "%,d", targets.kcalTarget)} kcal target",
                                        style = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontSize = 12.5.sp,
                                            fontFeatureSettings = "tnum",
                                            color = p.inkSub
                                        )
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 2.dp)) {
                                    Text(
                                        text = "${summary.avgMicrosMet}/${IfctConstants.CORE_MICROS.size} micros",
                                        style = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, fontFeatureSettings = "tnum", color = if (summary.avgMicrosMet >= 14) p.good else p.acc)
                                    )
                                    Text(
                                        text = "met per day",
                                        fontFamily = NivaFonts.Manrope,
                                        fontSize = 12.sp,
                                        color = p.inkDim
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(Modifier.weight(pShare).fillMaxHeight().clip(RoundedCornerShape(50)).background(p.mProt))
                                Box(Modifier.weight(cShare).fillMaxHeight().clip(RoundedCornerShape(50)).background(p.mCarb))
                                Box(Modifier.weight(fShare).fillMaxHeight().clip(RoundedCornerShape(50)).background(p.mFat))
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf(
                                    MacroAvgCol("${summary.avgProtG.roundToInt()}", "/${targets.proteinG.roundToInt()}g", "PROTEIN", p.mProt),
                                    MacroAvgCol("${summary.avgCarbG.roundToInt()}", "/${targets.carbsG.roundToInt()}g", "CARBS", p.mCarb),
                                    MacroAvgCol("${summary.avgFatG.roundToInt()}", "/${targets.fatG.roundToInt()}g", "FAT", p.mFat),
                                    MacroAvgCol("${summary.avgFiberG.roundToInt()}", "/${targets.fiberG.roundToInt()}g", "FIBER", null)
                                ).forEachIndexed { idx, col ->
                                    Column(
                                        horizontalAlignment = when (idx) {
                                            0 -> Alignment.Start
                                            3 -> Alignment.End
                                            else -> Alignment.CenterHorizontally
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (col.dotColor != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(col.dotColor)
                                                )
                                            }
                                            Text(
                                                text = col.name,
                                                maxLines = 1,
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp,
                                                letterSpacing = 0.7.sp,
                                                color = p.inkDim
                                            )
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = col.valText,
                                                maxLines = 1,
                                                style = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, fontFeatureSettings = "tnum", color = p.ink)
                                            )
                                            Text(
                                                text = col.targetText,
                                                maxLines = 1,
                                                style = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, fontFeatureSettings = "tnum", color = p.inkDim)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                            HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                        }
                    }

                    // 2. Switchable Daily Bar Chart (Calories | Protein | Fiber) with labeled Target Line
                    item(key = "tr_chart") {
                        val pts = summary.points
                        val activePt = pts.getOrNull(selectedIdx)
                        val metricTarget = when (chartMetric) {
                            "protein" -> targets.proteinG.coerceAtLeast(30.0)
                            "fiber" -> targets.fiberG.coerceAtLeast(15.0)
                            else -> targets.kcalTarget.toDouble().coerceAtLeast(500.0)
                        }
                        val metricAccent = when (chartMetric) {
                            "protein" -> p.mProt
                            "fiber" -> p.good
                            else -> p.acc
                        }
                        val metricUnit = if (chartMetric == "kcal") "kcal" else "g"
                        fun pointVal(pt: com.niva.ui.DailyTrendPoint): Double = when (chartMetric) {
                            "protein" -> pt.proteinG
                            "fiber" -> pt.fiberG
                            else -> pt.kcal.toDouble()
                        }
                        val maxVal = maxOf(metricTarget * 1.1, pts.maxOfOrNull { pointVal(it) } ?: metricTarget).coerceAtLeast(10.0)

                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)) {
                            // Metric selector pills + Selected day readout
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("kcal" to "Calories", "protein" to "Protein", "fiber" to "Fiber").forEach { (key, label) ->
                                        val active = chartMetric == key
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (active) p.tonal2 else Color.Transparent)
                                                .border(
                                                    width = 0.75.dp,
                                                    color = if (active) p.ink.copy(alpha = 0.14f) else p.hairline,
                                                    shape = RoundedCornerShape(50)
                                                )
                                                .clickable {
                                                    chartMetric = key
                                                }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = if (active) p.ink else p.inkDim
                                            )
                                        }
                                    }
                                }
                                if (activePt != null && activePt.hasData) {
                                    val activeStr = if (chartMetric == "kcal") {
                                        "${String.format(Locale.US, "%,d", activePt.kcal)} kcal"
                                    } else {
                                        "${pointVal(activePt).roundToInt()}g"
                                    }
                                    Text(
                                        text = "${activePt.shortLabel}  $activeStr",
                                        style = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            fontFeatureSettings = "tnum",
                                            color = metricAccent
                                        )
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Target reference label directly above dashed line
                            val targetLineText = if (chartMetric == "kcal") {
                                "Target ${String.format(Locale.US, "%,d", metricTarget.roundToInt())} $metricUnit"
                            } else {
                                "Target ${metricTarget.roundToInt()}$metricUnit"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = targetLineText,
                                    style = TextStyle(
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp,
                                        fontFeatureSettings = "tnum",
                                        color = p.inkDim
                                    )
                                )
                            }
                            Spacer(Modifier.height(4.dp))

                            Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val targetY = size.height * (1f - (metricTarget / maxVal).toFloat().coerceIn(0.06f, 0.96f))
                                    drawLine(
                                        color = p.inkDim.copy(alpha = 0.42f),
                                        start = Offset(0f, targetY),
                                        end = Offset(size.width, targetY),
                                        strokeWidth = 1.1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f)
                                    )

                                    val count = pts.size.coerceAtLeast(1)
                                    val slotW = size.width / count
                                    val barW = (slotW * (if (count <= 7) 0.46f else 0.62f)).coerceIn(4.dp.toPx(), 26.dp.toPx())
                                    val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                                    pts.forEachIndexed { idx, pt ->
                                        val left = idx * slotW + (slotW - barW) / 2f
                                        val v = pointVal(pt)
                                        if (!pt.hasData || v <= 0.0) {
                                            val dotH = 3.dp.toPx()
                                            drawRoundRect(
                                                color = p.track,
                                                topLeft = Offset(left, size.height - dotH),
                                                size = Size(barW, dotH),
                                                cornerRadius = radius
                                            )
                                        } else {
                                            val frac = (v / maxVal).toFloat().coerceIn(0.05f, 1f)
                                            val barH = size.height * frac
                                            val isSelected = idx == selectedIdx
                                            val barColor = when {
                                                isSelected -> metricAccent
                                                pt.isPartial -> p.inkDim.copy(alpha = 0.24f)
                                                v >= (metricTarget * 0.85) -> p.good.copy(alpha = 0.72f)
                                                else -> p.inkDim.copy(alpha = 0.45f)
                                            }
                                            drawRoundRect(
                                                color = barColor,
                                                topLeft = Offset(left, size.height - barH),
                                                size = Size(barW, barH),
                                                cornerRadius = radius
                                            )
                                        }
                                    }
                                }

                                // Invisible tap overlay per bar slot for inspecting any day
                                Row(modifier = Modifier.fillMaxSize()) {
                                    pts.forEachIndexed { idx, pt ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
                                                    if (pt.hasData) {
                                                        selectedIdx = idx
                                                    }
                                                }
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            if (pts.size <= 7) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    pts.forEachIndexed { idx, pt ->
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = pt.shortLabel,
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = if (idx == selectedIdx) metricAccent else p.inkDim
                                            )
                                        }
                                    }
                                }
                            } else if (pts.isNotEmpty()) {
                                // Clean start / mid / end labels for 30D window
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(pts.first().shortLabel, fontFamily = NivaFonts.Manrope, fontSize = 11.5.sp, color = p.inkDim)
                                    Text(pts[pts.size / 2].shortLabel, fontFamily = NivaFonts.Manrope, fontSize = 11.5.sp, color = p.inkDim)
                                    Text(pts.last().shortLabel, fontFamily = NivaFonts.Manrope, fontSize = 11.5.sp, color = p.inkDim)
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                    }

                    // 3. Consistent Wins Strip (when averaging 85%+ on core micronutrients)
                    if (summary.consistentWins.isNotEmpty()) {
                        item(key = "tr_wins") {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "ON TRACK (85%+)",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        letterSpacing = 0.9.sp,
                                        color = p.good
                                    )
                                    Text(
                                        text = "${summary.consistentWins.size} nutrients",
                                        fontFamily = NivaFonts.Manrope,
                                        fontSize = 12.sp,
                                        color = p.inkDim
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        summary.consistentWins.forEach { (code, name, pct) ->
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(p.good.copy(alpha = 0.14f))
                                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(name, fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = p.ink)
                                                Text("$pct%", style = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFeatureSettings = "tnum", color = p.good))
                                            }
                                        }
                                        Spacer(Modifier.width(18.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .width(24.dp)
                                            .height(32.dp)
                                            .background(Brush.horizontalGradient(listOf(Color.Transparent, p.bg)))
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                        }
                    }

                    // 3B. Chronic Excess Watchlist (WHO / AHA / UL — only shown when thresholds are exceeded)
                    if (summary.chronicExcess.isNotEmpty()) {
                        item(key = "tr_excess") {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "WATCH (ABOVE LIMIT)",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        letterSpacing = 0.9.sp,
                                        color = p.warn
                                    )
                                    Text(
                                        text = "${summary.chronicExcess.size} flagged",
                                        fontFamily = NivaFonts.Manrope,
                                        fontSize = 12.sp,
                                        color = p.inkDim
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                summary.chronicExcess.forEachIndexed { idx, ex ->
                                    val toneColor = if (ex.isSevere) p.danger else p.warn
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(toneColor)
                                            )
                                            Text(
                                                text = ex.name,
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = p.ink
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = ex.avgLabel,
                                                style = TextStyle(
                                                    fontFamily = NivaFonts.Manrope,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp,
                                                    fontFeatureSettings = "tnum",
                                                    color = toneColor
                                                )
                                            )
                                            Text(
                                                text = ex.limitLabel,
                                                fontFamily = NivaFonts.Manrope,
                                                fontSize = 11.5.sp,
                                                color = p.inkDim
                                            )
                                        }
                                    }
                                    if (idx < summary.chronicExcess.lastIndex) {
                                        HorizontalDivider(thickness = 0.5.dp, color = p.sep)
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                        }
                    }

                    // 4. Honest Micronutrient Shortfalls (< 85% Average) with 0%-bar fix & Show All expand
                    item(key = "tr_shortfalls_hdr") {
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (summary.daysLogged >= 3) "CHRONIC SHORTFALLS" else "LOW MICRONUTRIENTS",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 0.9.sp,
                                color = p.inkDim
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (summary.chronicShortfalls.isEmpty()) {
                            Text(
                                text = "All core micronutrients are averaging 85%+ of your daily targets.",
                                fontFamily = NivaFonts.Manrope,
                                fontSize = 14.sp,
                                color = p.good,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }

                    val visibleShortfalls = if (showAllShortfalls) summary.chronicShortfalls else summary.chronicShortfalls.take(6)
                    itemsIndexed(visibleShortfalls, key = { _, item -> "sf_${item.first}" }) { idx, (code, name, avgPct) ->
                        val targetFrac = if (avgPct <= 0) 0f else (avgPct / 100f).coerceIn(0.03f, 1f)
                        val animFrac by animateFloatAsState(targetFrac, tween(320, easing = FastOutSlowInEasing), label = "sf_$code")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name, fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.ink)
                                Text(
                                    text = "$avgPct% avg",
                                    style = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, fontFeatureSettings = "tnum", color = if (avgPct < 50) p.acc else p.inkSub)
                                )
                            }
                            Spacer(Modifier.height(7.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(3.5.dp).clip(RoundedCornerShape(50)).background(p.track)) {
                                if (animFrac > 0f) {
                                    Box(modifier = Modifier.fillMaxWidth(animFrac).height(3.5.dp).clip(RoundedCornerShape(50)).background(if (avgPct < 50) p.acc.copy(alpha = 0.60f) else p.acc))
                                }
                            }
                        }
                        if (idx < visibleShortfalls.lastIndex) {
                            HorizontalDivider(thickness = 0.6.dp, color = p.sep)
                        }
                    }

                    if (summary.chronicShortfalls.size > 6) {
                        item(key = "tr_shortfalls_toggle") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(p.tonal1)
                                        .border(0.75.dp, p.hairline, RoundedCornerShape(50))
                                        .clickable {
                                            showAllShortfalls = !showAllShortfalls
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (showAllShortfalls) "Show fewer" else "Show all ${summary.chronicShortfalls.size}",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = p.inkSub
                                    )
                                }
                            }
                        }
                    }
                }

                } else {
                // Dedicated Open-Canvas Body Weight Trend (Holt) & Adaptive TDEE Tab
                item(key = "tr_weight_tdee") {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BODY WEIGHT & BURN",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 0.9.sp,
                                color = p.inkDim
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (wtSummary.recentEntries.isNotEmpty()) {
                                    Text(
                                        text = "History",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = p.inkDim,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                showWeightHistoryDialog = true
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(p.tonal1)
                                        .border(0.75.dp, p.hairline, RoundedCornerShape(50))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val seed = wtSummary.latestScaleKg ?: ui.bodyProfile.weightKg
                                            weightInputText = String.format(Locale.US, "%.1f", seed)
                                            showLogWeightDialog = true
                                        }
                                        .padding(horizontal = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, null, tint = p.acc, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "Log",
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = p.ink
                                        )
                                    }
                                }
                            }
                        }

                        if (wtSummary.entriesCount == 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Log occasional morning weigh-ins to track your smoothed trend weight and calibrate your real daily calorie burn.",
                                fontFamily = NivaFonts.Manrope,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                color = p.inkDim
                            )
                        } else {
                            Spacer(Modifier.height(12.dp))
                            val trendKg = wtSummary.latestTrendKg ?: wtSummary.latestScaleKg ?: 0.0
                            val scaleKg = wtSummary.latestScaleKg ?: trendKg
                            val rate = wtSummary.weeklyRateKg

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = String.format(Locale.US, "%.1f", trendKg),
                                            style = TextStyle(
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 32.sp,
                                                lineHeight = 34.sp,
                                                letterSpacing = (-1.0).sp,
                                                fontFeatureSettings = "tnum",
                                                color = p.ink
                                            )
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "kg trend",
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = p.acc,
                                            modifier = Modifier.padding(bottom = 5.dp)
                                        )
                                    }
                                    if (rate != null) {
                                        val displayRate = if (kotlin.math.abs(rate) < 0.005) 0.0 else rate
                                        val sign = if (displayRate > 0.02) "+" else ""
                                        Text(
                                            text = "${sign}${String.format(Locale.US, "%.2f", displayRate)} kg/week",
                                            style = TextStyle(
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.5.sp,
                                                fontFeatureSettings = "tnum",
                                                color = p.inkSub
                                            )
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 2.dp)) {
                                    Text(
                                        text = "Scale ${String.format(Locale.US, "%.1f", scaleKg)} kg",
                                        style = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            fontFeatureSettings = "tnum",
                                            color = p.inkSub
                                        )
                                    )
                                    Text(
                                        text = if (wtSummary.entriesCount == 1) "1 weigh-in" else "${wtSummary.entriesCount} weigh-ins",
                                        fontFamily = NivaFonts.Manrope,
                                        fontSize = 11.5.sp,
                                        color = p.inkDim
                                    )
                                }
                            }

                            // Precision-Instrument Weight Trend Line + Hollow Raw Scale Dots + Drag Crosshair
                            val wPts = wtSummary.points
                            if (wPts.size >= 2) {
                                var scrubIdx by remember(wPts.size) { mutableStateOf<Int?>(null) }
                                val activeScrub = scrubIdx?.let { wPts.getOrNull(it) }
                                Spacer(Modifier.height(10.dp))
                                if (activeScrub != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = activeScrub.shortLabel,
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp,
                                            color = p.acc
                                        )
                                        val scrubDetail = buildString {
                                            append("Trend ${String.format(Locale.US, "%.1f", activeScrub.trendKg)} kg")
                                            activeScrub.scaleKg?.let { append("   Scale ${String.format(Locale.US, "%.1f", it)} kg") }
                                        }
                                        Text(
                                            text = scrubDetail,
                                            style = TextStyle(
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.5.sp,
                                                fontFeatureSettings = "tnum",
                                                color = p.inkSub
                                            )
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.height(4.dp))
                                }
                                val allVals = wPts.flatMap { listOfNotNull(it.scaleKg, it.trendKg) }
                                val rawMin = allVals.minOrNull() ?: trendKg
                                val rawMax = allVals.maxOrNull() ?: trendKg
                                val pad = ((rawMax - rawMin) * 0.22).coerceAtLeast(0.4)
                                val minV = rawMin - pad
                                val maxV = rawMax + pad
                                val spanV = (maxV - minV).coerceAtLeast(0.5)

                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(96.dp)
                                        .pointerInput(wPts) {
                                            detectTapGestures { offset ->
                                                val idx = ((offset.x / size.width.coerceAtLeast(1)) * (wPts.size - 1))
                                                    .roundToInt().coerceIn(0, wPts.lastIndex)
                                                if (scrubIdx != idx) {
                                                    scrubIdx = idx
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                } else {
                                                    scrubIdx = null
                                                }
                                            }
                                        }
                                        .pointerInput(wPts) {
                                            detectHorizontalDragGestures(
                                                onDragEnd = { scrubIdx = null },
                                                onDragCancel = { scrubIdx = null }
                                            ) { change, _ ->
                                                val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (wPts.size - 1))
                                                    .roundToInt().coerceIn(0, wPts.lastIndex)
                                                if (scrubIdx != idx) {
                                                    scrubIdx = idx
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    val stepX = w / (wPts.size - 1).coerceAtLeast(1)
                                    fun yFor(v: Double): Float = (h * (1.0 - (v - minV) / spanV)).toFloat().coerceIn(6.dp.toPx(), h - 6.dp.toPx())

                                    // Vertical hairline crosshair when scrubbing
                                    val sIdx = scrubIdx
                                    if (sIdx != null && sIdx in wPts.indices) {
                                        val sx = sIdx * stepX
                                        drawLine(
                                            color = p.inkDim.copy(alpha = 0.42f),
                                            start = Offset(sx, 2.dp.toPx()),
                                            end = Offset(sx, h - 2.dp.toPx()),
                                            strokeWidth = 0.9.dp.toPx()
                                        )
                                    }

                                    // Faint hollow dots for actual raw daily scale weigh-ins
                                    wPts.forEachIndexed { idx, pt ->
                                        val sc = pt.scaleKg
                                        if (sc != null) {
                                            val center = Offset(idx * stepX, yFor(sc))
                                            val isSelected = idx == sIdx
                                            drawCircle(color = p.bg, radius = (if (isSelected) 3.4f else 2.6f).dp.toPx(), center = center)
                                            drawCircle(
                                                color = if (isSelected) p.ink else p.inkDim.copy(alpha = 0.48f),
                                                radius = (if (isSelected) 3.4f else 2.6f).dp.toPx(),
                                                center = center,
                                                style = Stroke(width = (if (isSelected) 1.5f else 1.15f).dp.toPx())
                                            )
                                        }
                                    }

                                    // Smooth thin Holt trend curve (quadratic midpoint smoothing)
                                    val path = Path()
                                    wPts.forEachIndexed { idx, pt ->
                                        val x = idx * stepX
                                        val y = yFor(pt.trendKg)
                                        if (idx == 0) {
                                            path.moveTo(x, y)
                                        } else {
                                            val prevX = (idx - 1) * stepX
                                            val prevY = yFor(wPts[idx - 1].trendKg)
                                            val midX = (prevX + x) * 0.5f
                                            val midY = (prevY + y) * 0.5f
                                            path.quadraticTo(prevX, prevY, midX, midY)
                                            if (idx == wPts.lastIndex) path.lineTo(x, y)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = p.acc,
                                        style = Stroke(width = 1.85.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )

                                    // Crisp active marker dot with p.bg halo ring
                                    val focusIdx = sIdx ?: wPts.lastIndex
                                    val focusCenter = Offset(focusIdx * stepX, yFor(wPts[focusIdx].trendKg))
                                    drawCircle(color = p.bg, radius = 5.2.dp.toPx(), center = focusCenter)
                                    drawCircle(color = p.acc, radius = 3.5.dp.toPx(), center = focusCenter)
                                }

                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(wPts.first().shortLabel, fontFamily = NivaFonts.Manrope, fontSize = 11.sp, color = p.inkDim)
                                    Text(wPts.last().shortLabel, fontFamily = NivaFonts.Manrope, fontSize = 11.sp, color = p.inkDim)
                                }
                            }

                            // Adaptive TDEE Readout (or subtle calibration progress)
                            Spacer(Modifier.height(14.dp))
                            if (wtSummary.adaptiveTdee != null) {
                                val diff = wtSummary.adaptiveTdee - wtSummary.formulaTdee
                                val diffStr = if (diff >= 0) "+$diff" else "$diff"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Real burn ${String.format(Locale.US, "%,d", wtSummary.adaptiveTdee)} kcal",
                                                style = TextStyle(
                                                    fontFamily = NivaFonts.Manrope,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    fontFeatureSettings = "tnum",
                                                    color = p.ink
                                                )
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background((if (wtSummary.adaptiveConfidence == "High") p.good else p.acc).copy(alpha = 0.14f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = wtSummary.adaptiveConfidence,
                                                    fontFamily = NivaFonts.Manrope,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp,
                                                    color = if (wtSummary.adaptiveConfidence == "High") p.good else p.acc
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "Formula ${String.format(Locale.US, "%,d", wtSummary.formulaTdee)} kcal ($diffStr kcal)",
                                            style = TextStyle(
                                                fontFamily = NivaFonts.Manrope,
                                                fontSize = 12.sp,
                                                fontFeatureSettings = "tnum",
                                                color = p.inkDim
                                            )
                                        )
                                    }
                                    val sug = wtSummary.suggestedTargetKcal
                                    if (sug != null && sug != targets.kcalTarget) {
                                        NivaChip(
                                            active = true,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                vm.applyAdaptiveTdeeTarget()
                                            },
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text(
                                                text = "Apply ${String.format(Locale.US, "%,d", sug)}",
                                                style = TextStyle(
                                                    fontFamily = NivaFonts.Manrope,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    fontFeatureSettings = "tnum",
                                                    color = p.accInk
                                                ),
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            )
                                        }
                                    }
                                }
                            } else if (wtSummary.calibrationNote != null) {
                                Text(
                                    text = wtSummary.calibrationNote,
                                    fontFamily = NivaFonts.Manrope,
                                    fontSize = 12.5.sp,
                                    color = p.inkDim
                                )
                            }
                        }
                    }
                }
                }
            }
            val isScrolled by remember(listState) {
                derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 2 }
            }
            TopScrollFade(modifier = Modifier.align(Alignment.TopCenter), visible = isScrolled)
        }
    }

    if (showLogWeightDialog) {
        val todayIso = LocalDate.now().toString()
        val parsedKg = weightInputText.toDoubleOrNull()
        val isValidKg = parsedKg != null && parsedKg in 25.0..250.0
        NivaDialog(
            title = "Log Body Weight",
            subtitle = "Morning weight for today ($todayIso) in kg.",
            confirmLabel = "Save",
            confirmEnabled = isValidKg,
            dismissLabel = "Cancel",
            onConfirm = {
                if (isValidKg && parsedKg != null) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.logWeight(todayIso, parsedKg)
                    showLogWeightDialog = false
                }
            },
            onDismiss = { showLogWeightDialog = false }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.tonal2.copy(alpha = 0.85f))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = weightInputText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1 && filtered.length <= 6) {
                            weightInputText = filtered
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        fontFeatureSettings = "tnum",
                        color = p.ink
                    ),
                    cursorBrush = SolidColor(p.acc),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (weightInputText.isEmpty()) {
                                    Text("e.g. 70.5", fontFamily = NivaFonts.Manrope, fontSize = 15.sp, color = p.inkDim)
                                }
                                inner()
                            }
                            Text("kg", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.inkDim)
                        }
                    }
                )
            }
        }
    }

    if (showWeightHistoryDialog) {
        NivaDialog(
            title = "Recent Weigh-ins",
            confirmLabel = "Done",
            dismissLabel = null,
            onConfirm = { showWeightHistoryDialog = false },
            onDismiss = { showWeightHistoryDialog = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (wtSummary.recentEntries.isEmpty()) {
                    Text("No weigh-ins logged yet.", fontFamily = NivaFonts.Manrope, fontSize = 13.5.sp, color = p.inkDim)
                } else {
                    wtSummary.recentEntries.forEachIndexed { idx, (dateIso, kg) ->
                        val niceDate = try {
                            LocalDate.parse(dateIso).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US))
                        } catch (_: Exception) { dateIso }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(niceDate, fontFamily = NivaFonts.Manrope, fontSize = 13.5.sp, color = p.inkSub)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", kg)} kg",
                                    style = TextStyle(
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum",
                                        color = p.ink
                                    )
                                )
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete weigh-in",
                                    tint = p.inkDim,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            vm.deleteWeight(dateIso)
                                        }
                                )
                            }
                        }
                        if (idx < wtSummary.recentEntries.lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = p.sep)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Multi-Ingredient Recipe / Meal Builder (Cronometer Gold Custom Recipes — 100% Free):
 * - Combine ingredients from all 9,700+ offline foods -> auto-sums all 207 nutrients
 * - Saved as first-class FoodItems (`REC_...`) usable in Search, Explore, Log, and Trends!
 */
@Composable
fun RecipeBuilderScreen(ui: NivaUiState, vm: NivaViewModel) {
    val p = LocalNivaPalette.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val savedListState = rememberLazyListState()
    val editorScrollState = rememberScrollState()

    LaunchedEffect(savedListState.isScrollInProgress) {
        if (savedListState.isScrollInProgress) focusManager.clearFocus()
    }

    val savedRecipes = remember(ui.customFoods) { ui.customFoods.filter { it.code.startsWith("REC_") } }
    var pendingDeleteRecipe by remember { mutableStateOf<FoodItem?>(null) }
    var showEditor by remember { mutableStateOf(ui.openRecipeEditorOnEnter) }
    var editingRecipeCode by remember { mutableStateOf<String?>(null) }
    var recipeName by remember { mutableStateOf("") }
    var servingsText by remember { mutableStateOf("1") }
    var cookedWeightText by remember { mutableStateOf("") }
    val ingredients = remember { mutableStateListOf<Pair<FoodItem, Int>>() }
    var initialRecipeSnapshot by remember { mutableStateOf("|1||") }
    var showDiscardRecipeDialog by remember { mutableStateOf(false) }

    fun currentRecipeSnapshot(): String =
        "${recipeName.trim()}|$servingsText|$cookedWeightText|" +
            ingredients.joinToString(",") { "${it.first.code}:${it.second}" }

    fun resetEditor() {
        editingRecipeCode = null
        recipeName = ""
        servingsText = "1"
        cookedWeightText = ""
        ingredients.clear()
        initialRecipeSnapshot = "|1||"
    }

    LaunchedEffect(ui.openRecipeEditorOnEnter) {
        if (ui.openRecipeEditorOnEnter) {
            resetEditor()
            showEditor = true
            vm.consumeDirectEditorFlags()
        }
    }

    LaunchedEffect(ui.pendingRecipeIngredient) {
        val (picked, chosenG) = ui.pendingRecipeIngredient ?: return@LaunchedEffect
        val safeG = chosenG.coerceIn(1, 2000)
        val existing = ingredients.indexOfFirst { it.first.code == picked.code }
        if (existing >= 0) {
            ingredients[existing] = picked to safeG
        } else {
            ingredients.add(picked to safeG)
        }
        vm.consumePendingRecipeIngredient()
    }

    fun openRecipeForEdit(item: FoodItem) {
        resetEditor()
        editingRecipeCode = item.code
        recipeName = item.name
        val rawMeta = item.recipeMeta
        if (!rawMeta.isNullOrBlank()) {
            try {
                val obj = JSONObject(rawMeta)
                servingsText = obj.optInt("s", 1).coerceIn(1, 20).toString()
                val cw = obj.optInt("cw", 0)
                cookedWeightText = if (cw > 0) cw.toString() else ""
                val arr = obj.optJSONArray("ing")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val entry = arr.getJSONObject(i)
                        val code = entry.optString("c", "")
                        val g = entry.optInt("g", 100).coerceIn(1, 2000)
                        val found = ui.foodsByCode[code]
                        if (found != null) ingredients.add(found to g)
                    }
                }
            } catch (_: Exception) {}
        }
        initialRecipeSnapshot = currentRecipeSnapshot()
        showEditor = true
    }

    fun requestCloseRecipeEditor() {
        focusManager.clearFocus()
        val isDirty = if (editingRecipeCode == null) {
            recipeName.isNotBlank() || ingredients.isNotEmpty() || cookedWeightText.isNotBlank() || servingsText != "1"
        } else {
            currentRecipeSnapshot() != initialRecipeSnapshot
        }
        if (isDirty) {
            showDiscardRecipeDialog = true
        } else {
            showEditor = false
        }
    }

    BackHandler(enabled = showEditor && !ui.recipePickerMode && ui.selectedCode.isEmpty()) {
        requestCloseRecipeEditor()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
    ) {
        // Slim Borderless Sticky Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.bg)
                .statusBarsPadding()
        ) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                SubRouteHeader(
                    title = if (showEditor) (if (editingRecipeCode != null) "Edit Recipe" else "New Recipe") else "Recipes",
                    onBack = {
                        focusManager.clearFocus()
                        if (showEditor) {
                            requestCloseRecipeEditor()
                        } else {
                            vm.navigateBack()
                        }
                    },
                    trailing = if (showEditor) {
                        {
                            val canSave = recipeName.isNotBlank() && ingredients.isNotEmpty()
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (canSave) p.accBg else p.tonal1)
                                    .border(
                                        width = 0.75.dp,
                                        color = if (canSave) p.acc.copy(alpha = 0.45f) else p.hairline,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable(enabled = canSave) {
                                        focusManager.clearFocus()
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        vm.saveMultiIngredientRecipe(
                                            name = recipeName,
                                            servings = (servingsText.toIntOrNull() ?: 1).coerceIn(1, 20),
                                            ingredients = ingredients.toList(),
                                            cookingMethod = CookingMethod.RAW,
                                            measuredCookedGrams = cookedWeightText.toIntOrNull()?.takeIf { it > 0 },
                                            addToLogNow = false,
                                            editingCode = editingRecipeCode
                                        )
                                        showEditor = false
                                    }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Save",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (canSave) p.acc else p.inkDim
                                )
                            }
                        }
                    } else if (savedRecipes.isNotEmpty()) {
                        {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(p.accBg)
                                    .border(0.75.dp, p.acc.copy(alpha = 0.45f), CircleShape)
                                    .clickable {
                                        resetEditor()
                                        showEditor = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, "New Recipe", tint = p.acc, modifier = Modifier.size(19.dp))
                            }
                        }
                    } else null
                )
            }
        }

        LaunchedEffect(showEditor) { if (showEditor) editorScrollState.scrollTo(0) }
        AnimatedContent(
            targetState = showEditor,
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally(tween(240, easing = NivaEasing)) { it / 4 } + fadeIn(tween(180, easing = NivaEasing))) togetherWith
                        (slideOutHorizontally(tween(200, easing = NivaEasing)) { -it / 6 } + fadeOut(tween(140, easing = FastOutSlowInEasing)))
                } else {
                    (slideInHorizontally(tween(240, easing = NivaEasing)) { -it / 6 } + fadeIn(tween(180, easing = NivaEasing))) togetherWith
                        (slideOutHorizontally(tween(200, easing = NivaEasing)) { it / 4 } + fadeOut(tween(140, easing = FastOutSlowInEasing)))
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "recEditorAnim"
        ) { inEditor ->
        if (!inEditor) {
            // LIST-FIRST VIEW
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = savedListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 10.dp, bottom = navBottom + 36.dp)
                ) {
                    if (savedRecipes.isEmpty()) {
                        item(key = "rec_empty") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 56.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp).clip(CircleShape).background(p.tonal1),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = p.acc.copy(alpha = 0.8f), modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Your saved recipes",
                                    fontFamily = NivaFonts.Signature,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 22.sp,
                                    color = p.ink,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Combine multiple ingredients into reusable dishes with live per-serving nutrition.",
                                    fontFamily = NivaFonts.Manrope,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                    color = p.inkDim,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(max = 260.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                NivaChip(
                                    active = true,
                                    onClick = {
                                        resetEditor()
                                        showEditor = true
                                    },
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Add, null, tint = p.accInk, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Create Recipe", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = p.accInk)
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(savedRecipes, key = { _, item -> "rec_${item.code}" }) { idx, item ->
                            val serv = item.defaultGrams ?: 100
                            val kc = (IfctMath.scaledValue(item, "enerc", serv) / 4.184).roundToInt()
                            val pr = String.format(Locale.US, "%.1f", IfctMath.scaledValue(item, "protcnt", serv))
                            Box(modifier = Modifier.animateItem()) {
                            RubberySwipeToDeleteRow(
                                entryKey = "saved_rec_${item.code}",
                                enabled = true,
                                onDismissConfirmed = { vm.deleteCustomFood(item.code) }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(p.bg)
                                        .clickable { vm.openFoodInExplore(item.code, serv) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(item.name, fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Spacer(Modifier.height(3.dp))
                                            FoodMetaText(items = listOf("$kc kcal", "${pr}g P", "${serv}g / serving"))
                                        }
                                        Box(
                                            modifier = Modifier.size(32.dp).clip(CircleShape).clickable { openRecipeForEdit(item) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Edit, "Edit recipe", tint = p.inkSub, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                    if (idx < savedRecipes.lastIndex) {
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.75.dp, color = p.sep)
                                    }
                                }
                            }
                            }
                        }
                    }
                }
                val savedScrolled by remember(savedListState) {
                    derivedStateOf { savedListState.firstVisibleItemIndex > 0 || savedListState.firstVisibleItemScrollOffset > 2 }
                }
                TopScrollFade(modifier = Modifier.align(Alignment.TopCenter), visible = savedScrolled)
            }
        } else {
            // BORDERLESS MULTI-INGREDIENT RECIPE EDITOR (Exact Ingredient Sum + Optional Final Weight)
            val servings = (servingsText.toIntOrNull() ?: 1).coerceIn(1, 20)
            val measuredCooked = cookedWeightText.toIntOrNull()?.takeIf { it > 0 }
            val ingredientSnapshot = ingredients.toList()
            val mixed = remember(ingredientSnapshot, servings, measuredCooked) {
                RecipeRetentionEngine.computeMixedMethodRecipe(
                    ingredients = ingredientSnapshot,
                    servings = servings,
                    method = CookingMethod.RAW,
                    measuredCookedGrams = measuredCooked
                )
            }
            val rawTotalGrams = ingredients.sumOf { it.second }
            val totalGrams = if (ingredients.isEmpty()) 0 else mixed.cookedWeightGrams
            val perServKcal = if (ingredients.isEmpty()) 0 else mixed.perServingKcal
            val perServProt = if (ingredients.isEmpty()) 0.0 else mixed.perServingProtG
            val perServCarb = if (ingredients.isEmpty()) 0.0 else mixed.perServingCarbG
            val perServFat = if (ingredients.isEmpty()) 0.0 else mixed.perServingFatG
            val perServFiber = if (ingredients.isEmpty()) 0.0 else ((mixed.valuesPer100Cooked["fibtg"] ?: 0.0) * mixed.perServingGrams / 100.0)
            val macroCal = perServProt * 4.0 + perServCarb * 4.0 + perServFat * 9.0
            val pPct = if (macroCal > 0.0) ((perServProt * 4.0 / macroCal) * 100.0).roundToInt() else 0
            val cPct = if (macroCal > 0.0) ((perServCarb * 4.0 / macroCal) * 100.0).roundToInt() else 0
            val fPct = if (macroCal > 0.0) (100 - pPct - cPct).coerceAtLeast(0) else 0

            Box(modifier = Modifier.fillMaxSize().imePadding()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(editorScrollState)
                        .animateContentSize(spring(dampingRatio = 0.86f, stiffness = 360f))
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = navBottom + 88.dp)
                ) {
                    // 1. Live Per-Serving Nutrition Hero (smoothly appears at top once 1+ ingredient is added)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = ingredients.isNotEmpty(),
                        enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + expandVertically(tween(260, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(150)) + shrinkVertically(tween(200, easing = FastOutSlowInEasing))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    focusManager.clearFocus()
                                    val ingDiets = ingredients.map { IfctMath.getDietLabel(it.first.tags) }
                                    val previewDiet = when {
                                        "Meat" in ingDiets -> "nonveg"
                                        "Fish" in ingDiets -> "fishetarian"
                                        "Egg" in ingDiets -> "eggetarian"
                                        else -> "vegetarian veg"
                                    }
                                    val previewItem = FoodItem(
                                        code = "REC_PREVIEW",
                                        name = recipeName.trim().ifEmpty { "Recipe Preview" },
                                        scientificName = "${mixed.cookedWeightGrams}g total, $servings serv",
                                        localNames = ingredients.take(4).joinToString(", ") { "${it.first.name.substringBefore(",")} ${it.second}g" },
                                        groupName = "Recipe Preview",
                                        regions = 1,
                                        tags = previewDiet,
                                        values = mixed.valuesPer100Cooked,
                                        errors = emptyMap(),
                                        defaultGrams = mixed.perServingGrams
                                    )
                                    vm.openRecipePreview(previewItem, mixed.perServingGrams)
                                }
                                .padding(bottom = 18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        RollingNumberText(
                                            text = String.format(Locale.US, "%,d", perServKcal),
                                            numericValue = perServKcal.toDouble(),
                                            style = TextStyle(
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 42.sp,
                                                lineHeight = 44.sp,
                                                letterSpacing = (-1.4).sp,
                                                fontFeatureSettings = "tnum",
                                                color = p.ink
                                            )
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "kcal / serving",
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            color = p.acc,
                                            modifier = Modifier.padding(bottom = 7.dp)
                                        )
                                    }
                                    val yieldSummary = if (measuredCooked != null && rawTotalGrams > 0 && totalGrams != rawTotalGrams) {
                                        "${mixed.perServingGrams}g / serving   ${rawTotalGrams}g → ${totalGrams}g cooked"
                                    } else {
                                        "${mixed.perServingGrams}g / serving"
                                    }
                                    Text(
                                        text = yieldSummary,
                                        style = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontSize = 12.5.sp,
                                            fontFeatureSettings = "tnum",
                                            color = p.inkSub
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                NivaBowlArc(pPct, cPct, fPct, macroCal > 0.0, modifier = Modifier.padding(bottom = 4.dp))
                            }

                            Spacer(Modifier.height(14.dp))
                            MacroHairlineStrip(perServProt, pPct, perServCarb, cPct, perServFat, fPct)

                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (perServFiber >= 0.1) {
                                    FoodMetaText(
                                        items = listOf("Fiber ${String.format(Locale.US, "%.1f", perServFiber)}g"),
                                        fontSize = 12.sp
                                    )
                                } else {
                                    Spacer(Modifier.width(1.dp))
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "All nutrients",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = p.acc
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Preview all nutrients",
                                        tint = p.acc,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 2. Recipe Name (clean eyebrow label just above left of the tonal1 input field)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "RECIPE NAME",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.9.sp,
                            color = p.inkDim
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.tonal1)
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (recipeName.isEmpty()) {
                                Text(
                                    text = "e.g., Palak Dal, Morning Shake",
                                    fontFamily = NivaFonts.Manrope,
                                    fontSize = 14.sp,
                                    color = p.inkDim.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = recipeName,
                                onValueChange = { recipeName = it },
                                singleLine = true,
                                cursorBrush = SolidColor(p.acc),
                                textStyle = TextStyle(
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = p.ink
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                                        // 3. Ingredients Header with clean inline "+" trigger
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                focusManager.clearFocus()
                                vm.openRecipeIngredientPicker(ingredients.associate { it.first.code to it.second })
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("INGREDIENTS", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 0.9.sp, color = p.inkDim)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (ingredients.isNotEmpty()) {
                                Text(
                                    text = "${ingredients.size} added, ${rawTotalGrams}g",
                                    style = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Medium, fontSize = 12.sp, fontFeatureSettings = "tnum", color = p.inkSub)
                                )
                            }
                            Box(
                                modifier = Modifier.size(28.dp).clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, "Add ingredient", tint = p.inkSub, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = p.sep)
                    Spacer(Modifier.height(4.dp))

                    // 4. Added Ingredients List (smooth swipe-to-remove, tap name to inspect/edit in Food Detail)
                    if (ingredients.isEmpty()) {
                        Text(
                            text = "Tap + to inspect and add ingredients — per-serving nutrition updates live.",
                            fontFamily = NivaFonts.Manrope,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = p.inkDim,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    vm.openRecipeIngredientPicker(ingredients.associate { it.first.code to it.second })
                                }
                                .padding(top = 10.dp, bottom = 14.dp)
                        )
                    } else {
                        ingredients.forEachIndexed { idx, (food, grams) ->
                            key("ing_${food.code}") {
                                val kc = (IfctMath.scaledValue(food, "enerc", grams) / 4.184).roundToInt()
                                val pr = String.format(Locale.US, "%.1f", IfctMath.scaledValue(food, "protcnt", grams))
                                RubberySwipeToDeleteRow(
                                    entryKey = "rec_ing_${food.code}",
                                    enabled = true,
                                    onDismissConfirmed = {
                                        ingredients.removeAll { it.first.code == food.code }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(p.bg)
                                            .padding(vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    focusManager.clearFocus()
                                                    vm.openFoodForRecipe(food, existingGrams = grams)
                                                }
                                                .padding(end = 10.dp, top = 2.dp, bottom = 2.dp)
                                        ) {
                                            Text(food.name, fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Spacer(Modifier.height(2.dp))
                                            FoodMetaText(items = listOf("$kc kcal", "${pr}g P"))
                                        }
                                        CompactQuantityPill(
                                            grams = grams,
                                            isTablet = IfctMath.isTabletSupplement(food),
                                            onDirectChange = { newG ->
                                                val curIdx = ingredients.indexOfFirst { it.first.code == food.code }
                                                if (curIdx >= 0) ingredients[curIdx] = food to newG.coerceIn(1, 2000)
                                            }
                                        )
                                    }
                                }
                                if (idx < ingredients.lastIndex) {
                                    HorizontalDivider(thickness = 0.6.dp, color = p.sep)
                                }
                            }
                        }
                    }

                    // 5. Servings & Optional Cooked Weight (stable inside verticalScroll + imePadding)
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                        Spacer(Modifier.height(16.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(
                                modifier = Modifier
                                    .weight(1.05f)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(p.tonal1)
                                    .padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Servings",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = p.inkSub
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(p.tonal2)
                                            .clickable(enabled = servings > 1) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                servingsText = (servings - 1).coerceAtLeast(1).toString()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Remove, "Decrease servings", tint = if (servings > 1) p.ink else p.inkDim.copy(alpha = 0.4f), modifier = Modifier.size(15.dp))
                                    }
                                    Text(
                                        text = "$servings",
                                        style = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            fontFeatureSettings = "tnum",
                                            color = p.ink
                                        )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(p.tonal2)
                                            .clickable(enabled = servings < 20) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                servingsText = (servings + 1).coerceAtMost(20).toString()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Add, "Increase servings", tint = if (servings < 20) p.ink else p.inkDim.copy(alpha = 0.4f), modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                            CompactNumPill(
                                label = "Cooked Weight",
                                value = cookedWeightText,
                                placeholder = if (ingredients.isEmpty()) "Optional" else "${rawTotalGrams}",
                                unit = "g",
                                onChange = { cookedWeightText = it.filter { c -> c.isDigit() }.take(4) },
                                modifier = Modifier.weight(1.25f)
                            )
                        }
                    }
                }

                val editorScrolled by remember(editorScrollState) {
                    derivedStateOf { editorScrollState.value > 2 }
                }
                TopScrollFade(modifier = Modifier.align(Alignment.TopCenter), visible = editorScrolled)


            }
        }
        }
    }

    pendingDeleteRecipe?.let { target ->
        NivaConfirmDialog(
            title = "Delete recipe?",
            message = "\"${target.name}\" will be removed from your saved recipes.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                vm.deleteCustomFood(target.code)
                pendingDeleteRecipe = null
            },
            onDismiss = { pendingDeleteRecipe = null }
        )
    }

    if (showDiscardRecipeDialog) {
        NivaConfirmDialog(
            title = "Discard changes?",
            message = "Your unsaved edits to this recipe will be lost.",
            confirmLabel = "Discard",
            dismissLabel = "Keep editing",
            destructive = true,
            onConfirm = {
                showDiscardRecipeDialog = false
                resetEditor()
                showEditor = false
            },
            onDismiss = { showDiscardRecipeDialog = false }
        )
    }
}
