package com.niva.ui
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.CloudQueue

import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.niva.data.GoogleDriveBackupService
import java.time.LocalDate
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niva.model.FoodItem
import com.niva.model.MealSlot
import com.niva.model.IfctConstants
import com.niva.model.IfctMath
import com.niva.ui.theme.FoodMetaText
import com.niva.ui.theme.NivaChip
import com.niva.ui.theme.NivaEasing
import com.niva.ui.theme.NivaFonts
import com.niva.ui.theme.NivaSurface
import com.niva.ui.theme.LocalNivaPalette
import com.niva.ui.theme.TopScrollFade
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/**
 * Dynamic, Decluttered "More" Hub:
 * - 2x2 Live Bento Grid (#181715 cards, 16dp radius, 12dp gap) with live sparkline, counts & 1-tap shortcuts
 * - Ultra-compact 48dp utility rows underneath (Daily Targets, Appearance, Databases & Guidelines)
 * - Clean Databases & Guidelines modal on tap (zero bottom wall clutter!)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreHubScreen(
    ui: NivaUiState,
    vm: NivaViewModel,
    bottomPadding: PaddingValues
) {
    val p = LocalNivaPalette.current
    val haptic = LocalHapticFeedback.current
    val targets = IfctMath.effectiveTargets(ui.profileKey, ui.bodyProfile)
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val recipeCount = remember(ui.customFoods) { ui.customFoods.count { it.code.startsWith("REC_") } }
    val customOnlyCount = remember(ui.customFoods) { ui.customFoods.count { !it.code.startsWith("REC_") } }
    val offlineTotal = (ui.db?.foods?.size ?: 542) + ui.indbCount + ui.usdaCount
    val modeName = when (ui.themeMode) { "oled" -> "OLED"; "dusk" -> "Dusk"; "light" -> "Linen"; else -> "Obsidian" }
    val accentName = when (ui.spiceAccent) { "cardamom" -> "Emerald"; "terracotta" -> "Terracotta"; "jamun" -> "Cobalt"; else -> "Brass" }

    var showDbModal by remember { mutableStateOf(false) }
    var showBackupModal by remember { mutableStateOf(false) }
    var showRepoDialog by remember { mutableStateOf(false) }
    val hubContext = LocalContext.current
    val pickBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                hubContext.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            vm.onLocalBackupFolderPicked(treeUri)
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = hubContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (raw.isNotBlank()) vm.importFullBackupJson(raw)
                else vm.onDriveAuthMessage("Selected file was empty")
            }.onFailure {
                vm.onDriveAuthMessage("Couldn't read selected backup file")
            }
        }
    }
    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { actRes ->
        runCatching {
            val authRes = Identity.getAuthorizationClient(hubContext).getAuthorizationResultFromIntent(actRes.data)
            val tok = authRes.accessToken
            if (!tok.isNullOrBlank()) {
                when (vm.pendingDriveAction) {
                    "restore" -> vm.restoreBackupFromDrive(tok)
                    "enable" -> vm.enableDriveAutoBackup(tok)
                    "delete" -> vm.deleteDriveBackup(tok)
                    else -> vm.syncBackupToDrive(tok, silent = false)
                }
            } else {
                vm.onDriveAuthMessage("Google Drive sign-in cancelled")
            }
        }.onFailure {
            vm.onDriveAuthMessage("Google Drive sign-in requires OAuth client setup for com.niva")
        }
    }
    val triggerDriveAction: (String) -> Unit = { action ->
        vm.pendingDriveAction = action
        runCatching {
            val req = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GoogleDriveBackupService.DRIVE_APPDATA_SCOPE)))
                .build()
            Identity.getAuthorizationClient(hubContext)
                .authorize(req)
                .addOnSuccessListener { res ->
                    if (res.hasResolution()) {
                        val pi = res.pendingIntent
                        if (pi != null) {
                            driveAuthLauncher.launch(IntentSenderRequest.Builder(pi).build())
                        }
                    } else {
                        val tok = res.accessToken
                        if (!tok.isNullOrBlank()) {
                            when (action) {
                                "restore" -> vm.restoreBackupFromDrive(tok)
                                "enable" -> vm.enableDriveAutoBackup(tok)
                                "delete" -> vm.deleteDriveBackup(tok)
                                else -> vm.syncBackupToDrive(tok, silent = false)
                            }
                        }
                    }
                }
                .addOnFailureListener {
                    vm.onDriveAuthMessage("Connect Google Drive requires GCP OAuth Android Client ID for com.niva")
                }
        }.onFailure {
            vm.onDriveAuthMessage("Google Play Services unavailable for Drive sync")
        }
    }

    val moreListState = rememberLazyListState()
    val moreScrolled by remember(moreListState) {
        derivedStateOf { moreListState.firstVisibleItemIndex > 0 || moreListState.firstVisibleItemScrollOffset > 2 }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = moreListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = statusTop + 14.dp,
                bottom = bottomPadding.calculateBottomPadding() + 108.dp
            )
        ) {
            // 1. OPEN-CANVAS EDITORIAL TRENDS HERO (Zero boxed cards — matches Log & Food Detail)
            item(key = "more_trends_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.openSubRoute(SubRoute.TRENDS)
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NUTRITION TRENDS",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.2.sp,
                            color = p.inkDim
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "7-day view",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = p.inkDim
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open Nutrition Trends",
                                tint = p.inkDim.copy(alpha = 0.75f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (ui.trendsSummary.daysLogged > 0) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = String.format(Locale.US, "%,d", ui.trendsSummary.avgKcal),
                                        style = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 34.sp,
                                            lineHeight = 34.sp,
                                            letterSpacing = (-1.1).sp,
                                            fontFeatureSettings = "tnum",
                                            color = p.ink
                                        ),
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "kcal avg",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = p.inkDim,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = "7-Day Insights",
                                    style = TextStyle(
                                        fontFamily = NivaFonts.Signature,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 23.sp,
                                        lineHeight = 26.sp,
                                        color = p.ink
                                    ),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = if (ui.trendsSummary.daysLogged > 0) {
                                    "${ui.trendsSummary.daysLogged} of 7 days logged"
                                } else {
                                    "Averages and nutrient shortfalls"
                                },
                                style = TextStyle(
                                    fontFamily = NivaFonts.Manrope,
                                    fontSize = 12.5.sp,
                                    fontFeatureSettings = "tnum",
                                    color = p.inkDim
                                )
                            )
                        }

                        // Floating 7-Day Capsule Bars directly on open canvas
                        val pts = ui.trendsSummary.points.takeLast(7)
                        val anyLogged = ui.trendsSummary.daysLogged > 0
                        val maxK = maxOf(targets.kcalTarget, pts.maxOfOrNull { it.kcal } ?: targets.kcalTarget).coerceAtLeast(500)
                        val ghost = listOf(0.28f, 0.52f, 0.40f, 0.72f, 0.58f, 0.36f, 0.78f)
                        Canvas(modifier = Modifier.width(104.dp).height(46.dp)) {
                            val count = 7
                            val slot = size.width / count
                            val bw = 6.dp.toPx()
                            val rad = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            val trackCol = p.tonal1
                            for (i in 0 until count) {
                                val pt = pts.getOrNull(i)
                                val left = i * slot + (slot - bw) / 2f
                                drawRoundRect(trackCol, Offset(left, 0f), Size(bw, size.height), rad)
                                if (pt != null && pt.hasData) {
                                    val h = size.height * (pt.kcal.toFloat() / maxK.toFloat()).coerceIn(0.24f, 1f)
                                    val col = if (i == count - 1) p.acc else p.good.copy(alpha = 0.85f)
                                    drawRoundRect(col, Offset(left, size.height - h), Size(bw, h), rad)
                                } else if (!anyLogged) {
                                    val h = size.height * ghost[i]
                                    drawRoundRect(p.track.copy(alpha = 0.45f), Offset(left, size.height - h), Size(bw, h), rad)
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    thickness = 0.75.dp,
                    color = p.sep
                )
            }

            // 2. OPEN-CANVAS 2-COLUMN LIBRARY STRIP (Recipes | Custom Foods — hairline split, zero duplicate icons)
            item(key = "more_library_strip") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Recipes
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.openSubRoute(SubRoute.RECIPES)
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Recipes",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = p.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$recipeCount saved",
                                style = TextStyle(
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum",
                                    color = p.inkDim
                                ),
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(p.tonal1)
                                .border(0.75.dp, p.hairline, CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.openNewRecipeDirectly()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "New recipe",
                                tint = p.inkSub,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .width(0.75.dp)
                            .height(34.dp)
                            .background(p.sep)
                    )

                    // Right: Custom Foods
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.clearCustomEditSeed()
                                vm.openSubRoute(SubRoute.CUSTOM)
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Custom Foods",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = p.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$customOnlyCount saved",
                                style = TextStyle(
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum",
                                    color = p.inkDim
                                ),
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(p.tonal1)
                                .border(0.75.dp, p.hairline, CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.openNewCustomFoodDirectly()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "New custom food",
                                tint = p.inkSub,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    thickness = 0.75.dp,
                    color = p.sep
                )
            }

            // 3. OPEN-CANVAS SETTINGS LEDGER (Edge-to-edge rows with subtle inset hairlines — zero outer box)
            item(key = "more_utils") {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                    Text(
                        text = "SETTINGS",
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        color = p.inkDim,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp)
                    )
                    SlimUtilityRow(
                        title = "Daily Targets",
                        value = "${String.format(Locale.US, "%,d", targets.kcalTarget)} kcal, ${targets.proteinG.roundToInt()}g P",
                        icon = Icons.Rounded.Tune,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.openSubRoute(SubRoute.PROFILE)
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = p.sep.copy(alpha = 0.75f))
                    SlimUtilityRow(
                        title = "Appearance",
                        value = "$modeName, $accentName",
                        icon = Icons.Rounded.Palette,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.toggleAppearanceSheet(true)
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = p.sep.copy(alpha = 0.75f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.toggleHideZeros()
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, null, tint = p.inkDim, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    text = "Hide Zero Nutrients",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp,
                                    color = p.ink
                                )
                                Text(
                                    text = "Only show present nutrients",
                                    fontFamily = NivaFonts.Manrope,
                                    fontSize = 12.sp,
                                    color = p.inkDim
                                )
                            }
                        }
                        NivaToggle(
                            checked = ui.hideZeros,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.toggleHideZeros()
                            }
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = p.sep.copy(alpha = 0.75f))
                    val backupActive = (!ui.localBackupFolderUri.isNullOrBlank() && !ui.localBackupLastSaved.isNullOrBlank()) ||
                        (ui.driveAutoBackupEnabled && !ui.driveLastSynced.isNullOrBlank())
                    SlimUtilityRow(
                        title = "Backup & Sync",
                        value = when {
                            ui.isSavingLocalBackup || ui.isSyncingDrive -> "Syncing…"
                            !ui.localBackupFolderUri.isNullOrBlank() && !ui.localBackupLastSaved.isNullOrBlank() -> "Folder, ${ui.localBackupLastSaved}"
                            !ui.localBackupFolderUri.isNullOrBlank() -> ui.localBackupFolderName ?: "Auto-Folder"
                            ui.driveAutoBackupEnabled && !ui.driveLastSynced.isNullOrBlank() -> "Drive, ${ui.driveLastSynced}"
                            ui.driveAutoBackupEnabled -> "Drive Auto"
                            else -> "Set up"
                        },
                        valueColor = if (backupActive) p.good else p.inkDim,
                        icon = Icons.Rounded.Sync,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showBackupModal = true
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = p.sep.copy(alpha = 0.75f))
                    SlimUtilityRow(
                        title = "Databases",
                        value = "${String.format(Locale.US, "%,d", offlineTotal)} foods, v${ui.rulesVersion}",
                        icon = Icons.Rounded.MenuBook,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showDbModal = true
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = p.sep.copy(alpha = 0.75f))
                    val installedVersion = remember(hubContext) {
                        runCatching {
                            hubContext.packageManager.getPackageInfo(hubContext.packageName, 0).versionName ?: "1.0.0"
                        }.getOrDefault("1.0.0")
                    }
                    SlimUtilityRow(
                        title = "App Updates",
                        value = when {
                            ui.isCheckingAppUpdate -> "Checking…"
                            ui.appUpdateInfo != null -> "v${ui.appUpdateInfo.latestVersion} available"
                            else -> "v$installedVersion"
                        },
                        valueColor = if (ui.appUpdateInfo != null) p.acc else p.inkDim,
                        icon = Icons.Rounded.CheckCircleOutline,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.openAppUpdateDialog()
                        }
                    )
                }
            }
        }

        // Permanent opaque status-bar shield + soft scroll fade
        Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.bg)
                    .statusBarsPadding()
            )
            TopScrollFade(
                height = 22.dp,
                visible = moreScrolled
            )
        }
    }

    // Safety Dialog: Existing backup found (sleek custom Niva card, tight spacing)
    val existingSummary = ui.pendingExistingBackupSummary
    if (existingSummary != null) {
        val sourceLabel = ui.pendingExistingBackupSource ?: ui.localBackupFolderName ?: "this location"
        Dialog(onDismissRequest = { vm.dismissExistingFolderBackupPrompt() }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(p.tonal1)
                    .border(0.8.dp, p.hairline, RoundedCornerShape(22.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Existing Backup Found",
                    fontFamily = NivaFonts.Signature,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    color = p.ink
                )
                Text(
                    text = "Found a saved backup in $sourceLabel with $existingSummary. Restore it instead of overwriting?",
                    fontFamily = NivaFonts.Manrope,
                    fontSize = 13.5.sp,
                    lineHeight = 19.5.sp,
                    color = p.inkSub
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NivaChip(
                        backgroundColor = p.tonal2,
                        onClick = { vm.confirmOverwriteExistingFolderBackup() },
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Text("Overwrite", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = p.inkSub)
                    }
                    NivaChip(
                        backgroundColor = p.acc,
                        onClick = { vm.confirmRestoreExistingFolderBackup() },
                        modifier = Modifier.weight(1.25f).height(40.dp)
                    ) {
                        Text("Restore", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = p.accInk)
                    }
                }
            }
        }
    }

    // In-App GitHub Release Update Dialog with live progress & auto-installer launch
    val updateInfo = ui.appUpdateInfo
    if (ui.showAppUpdateDialog && updateInfo != null) {
        val dlProg = ui.apkDownloadProgress
        val isDownloading = dlProg != null
        AlertDialog(
            onDismissRequest = { if (!isDownloading) vm.dismissAppUpdateDialog() },
            containerColor = p.tonal1,
            titleContentColor = p.ink,
            textContentColor = p.inkSub,
            title = {
                Text(
                    text = if (isDownloading) "Downloading v${updateInfo.latestVersion}" else "Niva v${updateInfo.latestVersion} Available",
                    fontFamily = NivaFonts.Signature,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = p.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = updateInfo.releaseNotes,
                        fontFamily = NivaFonts.Manrope,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = p.inkSub
                    )
                    if (isDownloading) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(p.track)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((dlProg ?: 0f).coerceIn(0.03f, 1f))
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(p.acc)
                                )
                            }
                            Text(
                                text = ui.apkDownloadLabel ?: "Downloading…",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = p.inkDim
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (!isDownloading) {
                    TextButton(onClick = {
                        vm.downloadAppUpdate { apkFile ->
                            runCatching {
                                val uri = FileProvider.getUriForFile(
                                    hubContext,
                                    "${hubContext.packageName}.fileprovider",
                                    apkFile
                                )
                                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "application/vnd.android.package-archive")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                hubContext.startActivity(installIntent)
                            }.onFailure {
                                vm.onDriveAuthMessage("Could not open installer — try again")
                            }
                        }
                    }) {
                        Text("Download & Install", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, color = p.acc)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissAppUpdateDialog() }) {
                    Text(if (isDownloading) "Cancel" else "Later", fontFamily = NivaFonts.Manrope, color = p.inkSub)
                }
            }
        )
    }

    // Clean Backup & Sync Modal (triggered from More -> Backup & Sync row)
    var pendingDeleteBackupTarget by remember { mutableStateOf<String?>(null) }
    if (showBackupModal) {
        val backupSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val backupScope = rememberCoroutineScope()
        var backupDismissing by remember { mutableStateOf(false) }
        fun closeBackupSheet(after: () -> Unit = {}) {
            if (backupDismissing) return
            backupDismissing = true
            backupScope.launch {
                try {
                    backupSheetState.hide()
                } finally {
                    showBackupModal = false
                    after()
                }
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showBackupModal = false },
            sheetState = backupSheetState,
            containerColor = Color.Transparent,
            contentColor = p.ink,
            scrimColor = Color.Black.copy(alpha = 0.60f),
            shape = RoundedCornerShape(0.dp),
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            val localEnabled = !ui.localBackupFolderUri.isNullOrBlank()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(p.tonal1)
                    .border(1.dp, p.hairline, RoundedCornerShape(28.dp))
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 14.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.inkDim.copy(alpha = 0.4f))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Backup & Sync",
                        fontFamily = NivaFonts.Signature,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 23.sp,
                        letterSpacing = (-0.2).sp,
                        color = p.ink
                    )
                    Text(
                        text = "Done",
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = p.acc,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { closeBackupSheet() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "Daily logs, custom foods, recipes, targets & theme",
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = p.inkDim,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(Modifier.height(18.dp))
                HorizontalDivider(thickness = 0.6.dp, color = p.sep)

                // 1. Google Drive Auto-Backup
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 15.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (ui.driveAutoBackupEnabled) p.acc.copy(alpha = 0.14f) else p.tonal2),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudQueue,
                                contentDescription = null,
                                tint = if (ui.driveAutoBackupEnabled) p.acc else p.inkSub,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Google Drive",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = p.ink
                            )
                            Spacer(Modifier.height(2.dp))
                            val driveStatus = when {
                                ui.isSyncingDrive -> "Syncing compressed backup…"
                                ui.driveAutoBackupEnabled && !ui.driveLastSynced.isNullOrBlank() -> "Synced ${ui.driveLastSynced}"
                                ui.driveAutoBackupEnabled -> "Auto-syncs on log changes"
                                else -> "Private appDataFolder, gzipped"
                            }
                            Text(
                                text = driveStatus,
                                fontFamily = NivaFonts.Manrope,
                                fontSize = 12.sp,
                                color = when {
                                    ui.driveAutoBackupEnabled && !ui.driveLastSynced.isNullOrBlank() -> p.good
                                    else -> p.inkDim
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        NivaToggle(
                            checked = ui.driveAutoBackupEnabled,
                            onCheckedChange = { wantOn ->
                                if (wantOn) triggerDriveAction("enable")
                                else vm.setDriveAutoBackupEnabled(false)
                            }
                        )
                    }
                    if (ui.driveAutoBackupEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 48.dp, top = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(p.tonal2)
                                    .border(0.6.dp, p.hairline, RoundedCornerShape(50))
                                    .clickable(enabled = !ui.isSyncingDrive) { triggerDriveAction("sync") }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (ui.isSyncingDrive) "Syncing…" else "Sync now",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = p.ink
                                )
                            }
                            Text(
                                text = "Delete backup",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = p.danger.copy(alpha = if (ui.isSyncingDrive) 0.45f else 0.90f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !ui.isSyncingDrive) { pendingDeleteBackupTarget = "drive" }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = p.sep)

                // 2. Local Folder Auto-Backup
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 15.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (localEnabled) p.acc.copy(alpha = 0.14f) else p.tonal2),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = if (localEnabled) p.acc else p.inkSub,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Local Folder",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = p.ink
                            )
                            Spacer(Modifier.height(2.dp))
                            val localStatus = when {
                                ui.isSavingLocalBackup -> "Saving niva_backup.json…"
                                localEnabled && !ui.localBackupLastSaved.isNullOrBlank() -> "${ui.localBackupFolderName ?: "Folder"} — saved ${ui.localBackupLastSaved}"
                                localEnabled -> "Auto-saves to ${ui.localBackupFolderName ?: "folder"}"
                                else -> "Pick a device folder for auto-save"
                            }
                            Text(
                                text = localStatus,
                                fontFamily = NivaFonts.Manrope,
                                fontSize = 12.sp,
                                color = when {
                                    localEnabled && !ui.localBackupLastSaved.isNullOrBlank() -> p.good
                                    else -> p.inkDim
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        NivaToggle(
                            checked = localEnabled,
                            onCheckedChange = { wantOn ->
                                if (wantOn) pickBackupFolderLauncher.launch(null)
                                else vm.disableLocalFolderBackup()
                            }
                        )
                    }
                    if (localEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 48.dp, top = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(p.tonal2)
                                        .border(0.6.dp, p.hairline, RoundedCornerShape(50))
                                        .clickable(enabled = !ui.isSavingLocalBackup) { vm.syncLocalFolderBackup(silent = false) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (ui.isSavingLocalBackup) "Saving…" else "Save now",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = p.ink
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(p.tonal2)
                                        .border(0.6.dp, p.hairline, RoundedCornerShape(50))
                                        .clickable { pickBackupFolderLauncher.launch(null) }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Folder",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = p.inkSub
                                    )
                                }
                            }
                            Text(
                                text = "Delete backup",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = p.danger.copy(alpha = if (ui.isSavingLocalBackup) 0.45f else 0.90f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !ui.isSavingLocalBackup) { pendingDeleteBackupTarget = "local" }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = p.sep)
                Spacer(Modifier.height(14.dp))

                // 3. Sleek outlined Import .json Backup action
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.tonal2.copy(alpha = 0.65f))
                        .border(0.75.dp, p.hairline, RoundedCornerShape(14.dp))
                        .clickable { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                        .padding(vertical = 12.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = null,
                        tint = p.inkSub,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Import .json Backup",
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = p.ink
                    )
                }
            }
        }
    }

    // Confirmation dialog for Delete backup (keeps Auto-Backup enabled so user can start fresh)
    if (pendingDeleteBackupTarget != null) {
        val isDrive = pendingDeleteBackupTarget == "drive"
        AlertDialog(
            onDismissRequest = { pendingDeleteBackupTarget = null },
            containerColor = p.tonal1,
            titleContentColor = p.ink,
            textContentColor = p.inkSub,
            title = {
                Text(
                    text = if (isDrive) "Delete Drive backup?" else "Delete local backup?",
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = p.ink
                )
            },
            text = {
                Text(
                    text = if (isDrive) {
                        "Removes the saved backup file from Google Drive. Your data on this phone stays untouched, and Auto-Backup remains on so your next sync starts fresh."
                    } else {
                        "Removes niva_backup.json from your selected folder. Your data on this phone stays untouched, and Auto-Backup remains on for your next save."
                    },
                    fontFamily = NivaFonts.Manrope,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = p.inkSub
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBackupTarget = null }) {
                    Text("Cancel", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, color = p.inkSub)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = pendingDeleteBackupTarget
                        pendingDeleteBackupTarget = null
                        if (target == "drive") triggerDriveAction("delete")
                        else vm.deleteLocalFolderBackup()
                    }
                ) {
                    Text("Delete", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, color = p.danger)
                }
            }
        )
    }

    // Clean Databases & Guidelines Modal (triggered from slim utility row)
    if (showDbModal) {
        val dbSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDbModal = false },
            sheetState = dbSheetState,
            containerColor = Color.Transparent,
            contentColor = p.ink,
            scrimColor = Color.Black.copy(alpha = 0.60f),
            shape = RoundedCornerShape(0.dp),
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(p.tonal1)
                    .border(1.dp, p.hairline, RoundedCornerShape(28.dp))
                    .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.inkDim.copy(alpha = 0.4f))
                )
                Text(
                    text = "Databases & Guidelines",
                    fontFamily = NivaFonts.Signature,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    color = p.ink
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    val sources = listOf(
                        Triple("Clinical Guidelines", "ICMR-NIN 2024, FAO, EFSA (v${ui.rulesVersion})", "RULES_SYNC"),
                        Triple("IFCT 2017", "${ui.db?.foods?.size ?: 528} raw Indian foods, ${ui.db?.nutrients?.size ?: 209} nutrients", "Offline"),
                        Triple("Anuvaad INDB", "${ui.indbCount} cooked Indian recipes", "Offline"),
                        Triple("USDA FoodData", "${ui.usdaCount} whole foods (${ui.usdaVersion})", "USDA_SYNC"),
                        Triple("NIH DSLD v9", "200k+ supplements, tablet doses", "Live API"),
                        Triple("Open Food Facts", "2.8M+ packaged foods", "Live API")
                    )
                    sources.forEachIndexed { idx, (title, desc, badge) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (badge == "USDA_SYNC") Modifier.clickable { showRepoDialog = true } else Modifier)
                                .padding(vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(title, fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = p.ink)
                                Text(desc, fontFamily = NivaFonts.Manrope, fontSize = 12.5.sp, color = p.inkSub)
                            }
                            if (badge == "USDA_SYNC" || badge == "RULES_SYNC") {
                                val busy = if (badge == "USDA_SYNC") ui.isSyncingUsda else ui.isSyncingRules
                                Row(
                                    modifier = Modifier
                                        .widthIn(min = 88.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(p.tonal2)
                                        .clickable(enabled = !busy) {
                                            if (badge == "USDA_SYNC") vm.checkUsdaUpdateNow() else vm.checkRulesUpdateNow()
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Sync, "Sync", tint = p.acc, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (busy) "Syncing…" else "Update", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = p.acc)
                                }
                            } else {
                                Text(
                                    text = badge,
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = if (badge == "Offline") p.good else p.inkDim
                                )
                            }
                        }
                        if (idx < sources.lastIndex) {
                            HorizontalDivider(thickness = 0.6.dp, color = p.sep)
                        }
                    }
                }
            }
        }
    }

    if (showRepoDialog) {
        var repoInput by remember(ui.githubRepo) { mutableStateOf(ui.githubRepo) }
        AlertDialog(
            onDismissRequest = { showRepoDialog = false },
            containerColor = p.tonal1,
            titleContentColor = p.ink,
            title = { Text("GitHub OTA Sync Repo", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("GitHub Repo (owner/repo)", fontFamily = NivaFonts.Manrope, fontSize = 13.5.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setGithubRepo(repoInput)
                    vm.checkUsdaUpdateNow()
                    showRepoDialog = false
                }) {
                    Text("Save & Check", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, color = p.acc)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRepoDialog = false }) {
                    Text("Cancel", fontFamily = NivaFonts.Manrope, color = p.inkSub)
                }
            }
        )
    }
}

/** Tactile Bento Card (#181715 in dark, 16dp radius, subtle spring press scale). */
@Composable
private fun BentoTile(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val p = LocalNivaPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.972f else 1f,
        animationSpec = spring<Float>(dampingRatio = 0.72f, stiffness = 420f),
        label = "bentoScale"
    )
    val tileBg = p.tonal1
    val tileShape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(tileShape)
            .background(tileBg)
            .then(if (!p.isDark) Modifier.border(0.75.dp, p.hairline, tileShape) else Modifier)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        content()
    }
}

/** Slim 50dp single-line utility row on the unified #0F0F0E canvas. */
@Composable
private fun SlimUtilityRow(
    title: String,
    value: String,
    icon: ImageVector? = null,
    valueColor: Color? = null,
    onClick: () -> Unit
) {
    val p = LocalNivaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(end = 12.dp)
        ) {
            if (icon != null) {
                Icon(icon, null, tint = p.inkDim, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                color = p.ink,
                maxLines = 1
            )
        }
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = value,
                style = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Medium, fontSize = 13.sp, fontFeatureSettings = "tnum", color = valueColor ?: p.inkDim),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(Icons.Rounded.ChevronRight, null, tint = p.inkDim.copy(alpha = 0.7f), modifier = Modifier.size(17.dp))
        }
    }
}

private data class NutrientInputSpec(val code: String, val label: String, val unit: String, val toGramsMult: Double)

private val CUSTOM_NUTRIENT_GROUPS: List<Pair<String, List<NutrientInputSpec>>> = listOf(
    "Vitamins" to listOf(
        NutrientInputSpec("vita", "Vitamin A", "µg", 1e-6),
        NutrientInputSpec("vitc", "Vitamin C", "mg", 1e-3),
        NutrientInputSpec("vitd", "Vitamin D", "µg", 1e-6),
        NutrientInputSpec("vite", "Vitamin E", "mg", 1e-3),
        NutrientInputSpec("vitk", "Vitamin K", "µg", 1e-6),
        NutrientInputSpec("thia", "Vitamin B1", "mg", 1e-3),
        NutrientInputSpec("ribf", "Vitamin B2", "mg", 1e-3),
        NutrientInputSpec("nia", "Vitamin B3", "mg", 1e-3),
        NutrientInputSpec("pantac", "Vitamin B5", "mg", 1e-3),
        NutrientInputSpec("vitb6c", "Vitamin B6", "mg", 1e-3),
        NutrientInputSpec("biot", "Vitamin B7 (Biotin)", "µg", 1e-6),
        NutrientInputSpec("folsum", "Vitamin B9 (Folate)", "µg", 1e-6),
        NutrientInputSpec("vitb12", "Vitamin B12", "µg", 1e-6),
        NutrientInputSpec("choln", "Choline", "mg", 1e-3)
    ),
    "Minerals" to listOf(
        NutrientInputSpec("ca", "Calcium", "mg", 1e-3),
        NutrientInputSpec("fe", "Iron", "mg", 1e-3),
        NutrientInputSpec("mg", "Magnesium", "mg", 1e-3),
        NutrientInputSpec("p", "Phosphorus", "mg", 1e-3),
        NutrientInputSpec("k", "Potassium", "mg", 1e-3),
        NutrientInputSpec("na", "Sodium", "mg", 1e-3),
        NutrientInputSpec("zn", "Zinc", "mg", 1e-3),
        NutrientInputSpec("cu", "Copper", "mg", 1e-3),
        NutrientInputSpec("mn", "Manganese", "mg", 1e-3),
        NutrientInputSpec("se", "Selenium", "µg", 1e-6),
        NutrientInputSpec("cr", "Chromium", "µg", 1e-6),
        NutrientInputSpec("mo", "Molybdenum", "µg", 1e-6)
    ),
    "Fats & Lipids" to listOf(
        NutrientInputSpec("fasat", "Saturated Fat", "g", 1.0),
        NutrientInputSpec("fams", "Monounsaturated", "g", 1.0),
        NutrientInputSpec("fapu", "Polyunsaturated", "g", 1.0),
        NutrientInputSpec("facn3", "Omega-3", "g", 1.0),
        NutrientInputSpec("facn6", "Omega-6", "g", 1.0),
        NutrientInputSpec("cholc", "Cholesterol", "mg", 1e-3)
    ),
    "Amino Acids (Protein Quality)" to listOf(
        NutrientInputSpec("his", "Histidine", "mg", 1e-3),
        NutrientInputSpec("ile", "Isoleucine", "mg", 1e-3),
        NutrientInputSpec("leu", "Leucine", "mg", 1e-3),
        NutrientInputSpec("lys", "Lysine", "mg", 1e-3),
        NutrientInputSpec("met", "Methionine", "mg", 1e-3),
        NutrientInputSpec("cys", "Cystine", "mg", 1e-3),
        NutrientInputSpec("phe", "Phenylalanine", "mg", 1e-3),
        NutrientInputSpec("tyr", "Tyrosine", "mg", 1e-3),
        NutrientInputSpec("thr", "Threonine", "mg", 1e-3),
        NutrientInputSpec("trp", "Tryptophan", "mg", 1e-3),
        NutrientInputSpec("val", "Valine", "mg", 1e-3)
    )
)

/**
 * Full-Featured Production Custom Food Editor:
 * - Zero toy defaults (clean user entry)
 * - "Copy & Customize Any Food" picker across all 9,700+ foods (IFCT + Recipes + USDA + Custom)
 * - Serving Unit toggle (Grams vs Tablet/Capsule) + Diet Type
 * - Full collapsible nutrient chapters covering all Vitamins, Minerals, Fats & Amino Acids
 * - Tap any saved custom food to edit it in-place
 */
@Composable
fun CustomFoodsScreen(ui: NivaUiState, vm: NivaViewModel) {
    val p = LocalNivaPalette.current
    val focusManager = LocalFocusManager.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listState = rememberLazyListState()
    val editorListState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val customOnly = remember(ui.customFoods) { ui.customFoods.filter { !it.code.startsWith("REC_") } }
    var pendingDeleteFood by remember { mutableStateOf<FoodItem?>(null) }

    LaunchedEffect(listState.isScrollInProgress, editorListState.isScrollInProgress) {
        if (listState.isScrollInProgress || editorListState.isScrollInProgress) focusManager.clearFocus()
    }

    var showEditor by remember { mutableStateOf(ui.customEditSeed != null || ui.openCustomEditorOnEnter) }
    LaunchedEffect(ui.openCustomEditorOnEnter) {
        if (ui.openCustomEditorOnEnter) {
            showEditor = true
            vm.consumeDirectEditorFlags()
        }
    }
    var editingCode by remember { mutableStateOf<String?>(null) }
    var seedBaseValues by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var name by remember { mutableStateOf("") }
    var isTablet by remember { mutableStateOf(false) }
    var serving by remember { mutableStateOf("100") }
    var lastGramsServing by remember { mutableStateOf("100") }
    var dietTag by remember { mutableStateOf("vegetarian veg") }
    var prot by remember { mutableStateOf("") }
    var carb by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var fib by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var kcalManuallyEdited by remember { mutableStateOf(false) }
    val nutInputs = remember { mutableStateMapOf<String, String>() }
    var openGroup by remember { mutableStateOf<String?>(null) }

    fun formatNumClean(v: Double): String {
        if (v <= 0.0) return ""
        val s = when {
            v >= 100.0 -> String.format(Locale.US, "%.1f", v)
            v >= 1.0 -> String.format(Locale.US, "%.2f", v)
            else -> String.format(Locale.US, "%.3f", v)
        }
        return s.trimEnd('0').trimEnd('.')
    }

    fun populateFromFood(src: FoodItem, asEdit: Boolean) {
        val tab = IfctMath.isTabletSupplement(src)
        val servG = if (tab) 100 else (src.defaultGrams ?: 100)
        val mult = servG / 100.0
        editingCode = if (asEdit) src.code else null
        seedBaseValues = src.values
        name = if (asEdit || src.code.isEmpty()) src.name else "${src.name} (Custom)"
        isTablet = tab
        serving = servG.toString()
        lastGramsServing = if (tab) "100" else servG.toString()
        dietTag = src.tags.ifBlank { "vegetarian veg" }
        val eKj = IfctMath.effectiveEnergyKjPer100(src) * mult
        kcal = if (eKj > 0) (eKj / 4.184).roundToInt().toString() else ""
        kcalManuallyEdited = false
        prot = formatNumClean((src.values["protcnt"] ?: 0.0) * mult)
        carb = formatNumClean((src.values["choavldf"] ?: 0.0) * mult)
        fat = formatNumClean((src.values["fatce"] ?: 0.0) * mult)
        fib = formatNumClean((src.values["fibtg"] ?: 0.0) * mult)
        nutInputs.clear()
        for ((_, specs) in CUSTOM_NUTRIENT_GROUPS) {
            for (spec in specs) {
                val rawG = (src.values[spec.code] ?: 0.0) * mult
                if (rawG > 0.0) {
                    nutInputs[spec.code] = formatNumClean(rawG / spec.toGramsMult)
                }
            }
        }
        showEditor = true
    }

    fun resetForm() {
        editingCode = null; seedBaseValues = emptyMap(); name = ""; isTablet = false; serving = "100"; lastGramsServing = "100"; dietTag = "vegetarian veg"
        prot = ""; carb = ""; fat = ""; fib = ""; kcal = ""; kcalManuallyEdited = false; nutInputs.clear(); openGroup = null
    }

    LaunchedEffect(ui.customEditSeed, ui.customEditingCode) {
        ui.customEditSeed?.let { seed ->
            populateFromFood(seed, asEdit = ui.customEditingCode != null)
        }
    }

    // Intercept system Back while filling the editor so it returns 1 step to Custom Foods list instead of More
    BackHandler(enabled = showEditor && ui.customEditSeed == null) {
        showEditor = false
        resetForm()
    }

    val autoKcal = ((prot.toDoubleOrNull() ?: 0.0) * 4.0 +
        (carb.toDoubleOrNull() ?: 0.0) * 4.0 +
        (fat.toDoubleOrNull() ?: 0.0) * 9.0).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
    ) {
        // Slim Sticky Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.bg)
                .statusBarsPadding()
        ) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                SubRouteHeader(
                    title = when {
                        !showEditor -> "Custom Foods"
                        editingCode != null -> "Edit Food"
                        else -> "New Food"
                    },
                    onBack = {
                        if (showEditor && ui.customEditSeed == null) {
                            showEditor = false
                            resetForm()
                        } else {
                            vm.clearCustomEditSeed()
                            vm.navigateBack()
                        }
                    },
                    trailing = if (!showEditor && customOnly.isNotEmpty()) {
                        {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(p.accBg)
                                    .border(0.75.dp, p.acc.copy(alpha = 0.45f), CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        resetForm()
                                        showEditor = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, "New Custom Food", tint = p.acc, modifier = Modifier.size(19.dp))
                            }
                        }
                    } else null
                )
            }

        }

        LaunchedEffect(showEditor) { if (showEditor) editorListState.scrollToItem(0) }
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
            label = "cfEditorAnim"
        ) { inEditor ->
        if (!inEditor) {
            // LIST-FIRST VIEW: Show Saved Custom Foods first + clean Add Custom Food CTA
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 10.dp, bottom = navBottom + 36.dp)
                ) {
                if (customOnly.isEmpty()) {
                    item(key = "cf_empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(p.tonal1),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AddCircleOutline, null, tint = p.acc.copy(alpha = 0.8f), modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Your personal foods",
                                fontFamily = NivaFonts.Signature,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 22.sp,
                                color = p.ink,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Save protein powders, packaged labels, or everyday staples with full vitamin and mineral tracking.",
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
                                    resetForm()
                                    showEditor = true
                                },
                                modifier = Modifier.height(42.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Add, null, tint = p.accInk, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Custom Food", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = p.accInk)
                                }
                            }
                        }
                    }
                } else {
                    item(key = "cf_meal_slot") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LOG TO",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                letterSpacing = 0.8.sp,
                                color = p.inkDim
                            )
                            MealSlot.values().forEach { slot ->
                                val selected = ui.activeMealSlot == slot
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) p.acc.copy(alpha = 0.16f) else Color.Transparent)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            vm.setActiveMealSlot(slot)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = slot.label,
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = if (selected) p.acc else p.inkSub
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(customOnly, key = { _, item -> "cf_${item.code}" }) { idx, item ->
                        val serv = item.defaultGrams ?: 100
                        val kc = (IfctMath.scaledValue(item, "enerc", serv) / 4.184).roundToInt()
                        val pr = String.format(Locale.US, "%.1f", IfctMath.scaledValue(item, "protcnt", serv))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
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
                                    FoodMetaText(
                                        items = listOf("$kc kcal", "${pr}g P", IfctMath.formatQuantity(item, serv))
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    NivaChip(
                                        backgroundColor = p.tonal1,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            vm.addToThali(item.code, serv)
                                        },
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("+ Log", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = p.acc, modifier = Modifier.padding(horizontal = 10.dp))
                                    }
                                    Box(
                                        modifier = Modifier.size(30.dp).clip(CircleShape).clickable { populateFromFood(item, asEdit = true) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Edit, "Edit custom food", tint = p.inkSub, modifier = Modifier.size(16.dp))
                                    }
                                    Box(
                                        modifier = Modifier.size(30.dp).clip(CircleShape).clickable { pendingDeleteFood = item },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = p.inkDim, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            if (idx < customOnly.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.75.dp, color = p.sep)
                            }
                        }
                    }
                }
                }
                val listScrolled by remember(listState) {
                    derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 2 }
                }
                TopScrollFade(modifier = Modifier.align(Alignment.TopCenter), visible = listScrolled)
            }
        } else {
            // BORDERLESS EDITORIAL CUSTOM FOOD EDITOR (Unified #0F0F0E Canvas + Pinned Primary CTA)
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = editorListState,
                    modifier = Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { focusManager.clearFocus() },
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = navBottom + 104.dp)
                ) {
                    // 1. Live Calorie Preview + Borderless Name Field + Segmented Controls + Compact 2x2 Macros
                    item(key = "cf_core") {
                        val liveKcal = kcal.toDoubleOrNull()?.roundToInt() ?: autoKcal
                        val animCfKcal by animateIntAsState(liveKcal, tween(260, easing = NivaEasing), label = "cfKcal")
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = String.format(Locale.US, "%,d", animCfKcal),
                                        style = TextStyle(fontFamily = NivaFonts.Signature, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, lineHeight = 38.sp, fontFeatureSettings = "tnum", color = p.ink)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isTablet) "kcal / tab" else "kcal / ${serving.ifBlank { "100" }}g",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.5.sp,
                                        color = p.inkDim,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                                FoodMetaText(
                                    items = listOf(
                                        "${prot.ifBlank { "0" }}g P",
                                        "${carb.ifBlank { "0" }}g C",
                                        "${fat.ifBlank { "0" }}g F"
                                    ),
                                    fontSize = 13.5.sp,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            // Food / Supplement Name (Borderless filled pill with clean top label)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "FOOD OR SUPPLEMENT NAME",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    letterSpacing = 0.8.sp,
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
                                    if (name.isEmpty()) {
                                        Text(
                                            text = "e.g., Homemade Paneer Paratha or Whey",
                                            fontFamily = NivaFonts.Manrope,
                                            fontSize = 14.sp,
                                            color = p.inkDim.copy(alpha = 0.7f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        singleLine = true,
                                        cursorBrush = SolidColor(p.acc),
                                        textStyle = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = p.ink
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            // Sleek Segmented Unit Switcher (Grams (g) | Tablet / Capsule)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "SERVING UNIT",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    letterSpacing = 0.8.sp,
                                    color = p.inkDim
                                )
                                CustomSegmentedTrack(
                                    options = listOf("Grams (g)" to null, "Tablet / Capsule" to null),
                                    selectedIndex = if (isTablet) 1 else 0,
                                    onSelect = { idx ->
                                        val nextTab = idx == 1
                                        if (nextTab && !isTablet) {
                                            lastGramsServing = serving.ifBlank { "100" }
                                        } else if (!nextTab && isTablet) {
                                            serving = lastGramsServing.ifBlank { "100" }
                                        }
                                        isTablet = nextTab
                                    }
                                )
                            }

                            // Serving & Calories (Compact 48dp borderless pills)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!isTablet) {
                                    CompactNumPill(
                                        label = "Serving",
                                        value = serving,
                                        placeholder = "100",
                                        unit = "g",
                                        onChange = { serving = it.filter { c -> c.isDigit() }.take(4) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                CompactNumPill(
                                    label = "Calories",
                                    value = kcal,
                                    placeholder = if (autoKcal > 0) autoKcal.toString() else "0",
                                    unit = "kcal",
                                    onChange = {
                                        kcal = it
                                        kcalManuallyEdited = it.isNotBlank()
                                    },
                                    modifier = Modifier.weight(1.2f)
                                )
                            }

                            // Sleek Borderless Inline Diet Picker (tap to choose Veg / Egg / Fish / Meat)
                            run {
                                val dietOptions = listOf(
                                    Triple("vegetarian veg", "Veg", p.good),
                                    Triple("eggetarian", "Egg", p.warn),
                                    Triple("fishetarian", "Fish", p.mCarb),
                                    Triple("nonveg", "Meat", p.mFat)
                                )
                                val curDiet = dietOptions.firstOrNull { it.first == dietTag } ?: dietOptions.first()
                                var dietMenuOpen by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(p.tonal1)
                                        .clickable { dietMenuOpen = true }
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Diet Type",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = p.inkSub
                                    )
                                    Box {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(curDiet.third))
                                            Text(
                                                text = curDiet.second,
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = p.ink
                                            )
                                            Icon(Icons.Rounded.ExpandMore, "Select diet", tint = p.inkDim, modifier = Modifier.size(18.dp))
                                        }
                                        DropdownMenu(
                                            expanded = dietMenuOpen,
                                            onDismissRequest = { dietMenuOpen = false },
                                            offset = DpOffset(0.dp, 6.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            containerColor = p.tonal1,
                                            tonalElevation = 0.dp,
                                            shadowElevation = 10.dp,
                                            border = BorderStroke(0.75.dp, p.hairline),
                                            modifier = Modifier.width(156.dp)
                                        ) {
                                            dietOptions.forEach { (tag, label, dotCol) ->
                                                val sel = tag == dietTag
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            dietTag = tag
                                                            dietMenuOpen = false
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                                    ) {
                                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotCol))
                                                        Text(
                                                            text = label,
                                                            fontFamily = NivaFonts.Manrope,
                                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                            fontSize = 13.sp,
                                                            color = if (sel) p.acc else p.inkSub
                                                        )
                                                    }
                                                    if (sel) {
                                                        Icon(Icons.Rounded.Check, null, tint = p.acc, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Compact 2x2 Macro Grid (48dp height, right-aligned input, muted suffix inside right edge)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isTablet) "MACROS PER 1 TABLET" else "MACROS PER ${serving.ifBlank { "100" }}G SERVING",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    letterSpacing = 0.8.sp,
                                    color = p.inkDim
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CompactNumPill("Protein", prot, "0", "g", { prot = it; if (!kcalManuallyEdited) kcal = "" }, Modifier.weight(1f))
                                    CompactNumPill("Carbs", carb, "0", "g", { carb = it; if (!kcalManuallyEdited) kcal = "" }, Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CompactNumPill("Fat", fat, "0", "g", { fat = it; if (!kcalManuallyEdited) kcal = "" }, Modifier.weight(1f))
                                    CompactNumPill("Fiber", fib, "0", "g", { fib = it }, Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                    }

                    // 2. Flattened Expandable Accordion Rows (Flat on #0F0F0E canvas, separated by 1px hairlines)
                    items(CUSTOM_NUTRIENT_GROUPS, key = { "cg_${it.first}" }) { (groupTitle, specs) ->
                        val isOpen = openGroup == groupTitle
                        val filledCount = specs.count { (nutInputs[it.code]?.toDoubleOrNull() ?: 0.0) > 0.0 }
                        val chevRot: Float by animateFloatAsState(
                            targetValue = if (isOpen) 180f else 0f,
                            animationSpec = tween(200),
                            label = "cfChev_$groupTitle"
                        )
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { openGroup = if (isOpen) null else groupTitle }
                                    .padding(vertical = 15.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = groupTitle,
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = p.ink
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "$filledCount/${specs.size}",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = if (filledCount > 0) p.acc else p.inkDim
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = p.inkSub,
                                    modifier = Modifier.size(19.dp).graphicsLayer { rotationZ = chevRot }
                                )
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = isOpen,
                                enter = fadeIn(tween(180)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                                exit = fadeOut(tween(130)) + shrinkVertically(tween(180, easing = FastOutSlowInEasing))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    specs.chunked(2).forEach { pair ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            pair.forEach { spec ->
                                                CompactNumPill(
                                                    label = spec.label,
                                                    value = nutInputs[spec.code] ?: "",
                                                    placeholder = "0",
                                                    unit = spec.unit,
                                                    onChange = { nutInputs[spec.code] = it },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                        }
                    }
                }

                val editorScrolled by remember(editorListState) {
                    derivedStateOf { editorListState.firstVisibleItemIndex > 0 || editorListState.firstVisibleItemScrollOffset > 2 }
                }
                TopScrollFade(modifier = Modifier.align(Alignment.TopCenter), visible = editorScrolled)

                // 3. Pinned Primary CTA at Bottom with Subtle Gradient Fade
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, p.bg.copy(alpha = 0.92f), p.bg)
                            )
                        )
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)
                ) {
                    val canSave = name.isNotBlank()
                    fun commitSave(logNow: Boolean) {
                        if (!canSave) return
                        val servG = if (isTablet) 100 else (serving.toIntOrNull() ?: 100).coerceIn(1, 1000)
                        val scaleTo100 = 100.0 / servG.toDouble()
                        val pVal = prot.toDoubleOrNull()
                        val cVal = carb.toDoubleOrNull()
                        val fVal = fat.toDoubleOrNull()
                        val fibVal = fib.toDoubleOrNull()
                        val kcVal = kcal.toDoubleOrNull() ?: ((pVal ?: 0.0) * 4.0 + (cVal ?: 0.0) * 4.0 + (fVal ?: 0.0) * 9.0)

                        val map100 = HashMap<String, Double>(seedBaseValues)
                        if (kcVal > 0.0 || kcal.isNotBlank()) map100["enerc"] = kcVal * 4.184 * scaleTo100 else map100.remove("enerc")
                        if (pVal != null) map100["protcnt"] = pVal * scaleTo100 else map100.remove("protcnt")
                        if (cVal != null) map100["choavldf"] = cVal * scaleTo100 else map100.remove("choavldf")
                        if (fVal != null) map100["fatce"] = fVal * scaleTo100 else map100.remove("fatce")
                        if (fibVal != null) map100["fibtg"] = fibVal * scaleTo100 else map100.remove("fibtg")

                        for ((_, specs) in CUSTOM_NUTRIENT_GROUPS) {
                            for (spec in specs) {
                                val rawStr = nutInputs[spec.code]?.trim().orEmpty()
                                val v = rawStr.toDoubleOrNull()
                                if (rawStr.isNotEmpty() && v != null && v >= 0.0) {
                                    map100[spec.code] = v * spec.toGramsMult * scaleTo100
                                } else {
                                    map100.remove(spec.code)
                                }
                            }
                        }

                        vm.saveFullCustomFood(
                            existingCode = editingCode,
                            name = name,
                            servingGrams = servG,
                            isTablet = isTablet,
                            dietTags = dietTag,
                            valuesPer100 = map100,
                            addToThaliNow = logNow
                        )
                        resetForm()
                        showEditor = false
                    }

                    if (editingCode != null) {
                        NivaChip(
                            active = canSave,
                            backgroundColor = if (canSave) p.acc else p.tonal2,
                            onClick = { commitSave(logNow = false) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                text = "Save Changes",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp,
                                color = if (canSave) p.accInk else p.inkDim
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NivaChip(
                                active = false,
                                backgroundColor = p.tonal1,
                                onClick = { commitSave(logNow = false) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(
                                    text = "Save",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (canSave) p.ink else p.inkDim
                                )
                            }
                            NivaChip(
                                active = canSave,
                                backgroundColor = if (canSave) p.acc else p.tonal2,
                                onClick = { commitSave(logNow = true) },
                                modifier = Modifier.weight(1.35f).height(48.dp)
                            ) {
                                Text(
                                    text = "Save & Log",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = if (canSave) p.accInk else p.inkDim
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        pendingDeleteFood?.let { target ->
            AlertDialog(
                onDismissRequest = { pendingDeleteFood = null },
                containerColor = p.tonal1,
                titleContentColor = p.ink,
                textContentColor = p.inkSub,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = "Delete custom food?",
                        fontFamily = NivaFonts.Signature,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp
                    )
                },
                text = {
                    Text(
                        text = "\"${target.name}\" will be removed from your saved custom foods.",
                        fontFamily = NivaFonts.Manrope,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            vm.deleteCustomFood(target.code)
                            pendingDeleteFood = null
                        }
                    ) {
                        Text("Delete", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, color = p.danger)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteFood = null }) {
                        Text("Cancel", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, color = p.inkSub)
                    }
                }
            )
        }
    }
}

/** Sleek borderless segmented control with smooth spring-sliding dark-elevated active pill. */
@Composable
fun CustomSegmentedTrack(
    options: List<Pair<String, Color?>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val p = LocalNivaPalette.current
    val count = options.size.coerceAtLeast(1)
    val activePillBg = p.tonal2

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(p.tonal1)
            .padding(4.dp)
    ) {
        val segW: Dp = maxWidth / count
        val offsetX: Dp by animateDpAsState(
            targetValue = segW * selectedIndex,
            animationSpec = spring<Dp>(dampingRatio = 0.82f, stiffness = 400f),
            label = "segSlide"
        )

        Box(
            modifier = Modifier
                .offset(x = offsetX)
                .width(segW)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(activePillBg)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, (label, dotColor) ->
                val active = idx == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (active) p.ink else p.inkSub,
                    animationSpec = tween(180),
                    label = "segText_$idx"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelect(idx) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (dotColor != null) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor.copy(alpha = if (active) 1f else 0.55f))
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = label,
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.5.sp,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Compact 48dp borderless filled numeric pill with left label, right-aligned input, and muted right unit suffix. */
@Composable
fun CompactNumPill(
    label: String,
    value: String,
    placeholder: String,
    unit: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalNivaPalette.current
    val focusReq = remember { FocusRequester() }
    Column(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(p.tonal1)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { try { focusReq.requestFocus() } catch (_: Exception) {} }
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = NivaFonts.Manrope,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = p.inkSub,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = TextStyle(
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            fontFeatureSettings = "tnum",
                            color = p.inkDim.copy(alpha = 0.65f)
                        )
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { s -> onChange(sanitizeDecimalInput(s)) },
                    singleLine = true,
                    cursorBrush = SolidColor(p.acc),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        fontFeatureSettings = "tnum",
                        color = p.ink
                    ),
                    modifier = Modifier.focusRequester(focusReq).fillMaxWidth()
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = unit,
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = p.inkDim
            )
        }
    }
}

private fun sanitizeDecimalInput(raw: String): String {
    val sb = StringBuilder(raw.length)
    var seenDot = false
    for (ch in raw) {
        if (ch.isDigit()) sb.append(ch)
        else if (ch == '.' && !seenDot) {
            seenDot = true
            sb.append(ch)
        }
    }
    return sb.toString()
}

/** Compact vertical-stack numeric pill for balanced 3-column Body Metrics (Age | Height | Weight). */
@Composable
private fun MetricTilePill(
    label: String,
    value: String,
    placeholder: String,
    unit: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalNivaPalette.current
    val focusReq = remember { FocusRequester() }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(p.tonal1)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { try { focusReq.requestFocus() } catch (_: Exception) {} }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label.uppercase(Locale.US),
            fontFamily = NivaFonts.Manrope,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            letterSpacing = 0.7.sp,
            color = p.inkDim
        )
        val shownLen = value.ifEmpty { placeholder }.length.coerceAtLeast(1)
        val fieldWidth = (shownLen * 10 + 4).dp.coerceIn(22.dp, 54.dp)
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = TextStyle(
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            fontFeatureSettings = "tnum",
                            color = p.inkDim.copy(alpha = 0.55f)
                        )
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = true,
                    cursorBrush = SolidColor(p.acc),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        fontFeatureSettings = "tnum",
                        color = p.ink
                    ),
                    modifier = Modifier.focusRequester(focusReq).width(fieldWidth)
                )
            }
            Text(
                text = unit,
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                color = p.inkDim,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
fun ProfileAndDataScreen(ui: NivaUiState, vm: NivaViewModel) {
    val p = LocalNivaPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listState = rememberLazyListState()

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) focusManager.clearFocus()
    }

    val bp = ui.bodyProfile
    val targets = IfctMath.effectiveTargets(ui.profileKey, bp)

    var showOverride by remember { mutableStateOf(bp.customKcal != null || bp.customProteinG != null) }

    var ageText by remember { mutableStateOf(bp.age.toString()) }
    var heightText by remember { mutableStateOf(bp.heightCm.toString()) }
    var weightText by remember {
        val s = if (bp.weightKg % 1.0 == 0.0) bp.weightKg.toInt().toString() else String.format(Locale.US, "%.1f", bp.weightKg)
        mutableStateOf(s)
    }
    var bodyFatText by remember {
        val s = bp.bodyFatPct?.let { if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it) } ?: ""
        mutableStateOf(s)
    }
    var customKcalText by remember { mutableStateOf(bp.customKcal?.toString() ?: "") }
    var customProtText by remember { mutableStateOf(bp.customProteinG?.toString() ?: "") }

    LaunchedEffect(bp) {
        if (bp.age != ageText.toIntOrNull()) ageText = bp.age.toString()
        if (bp.heightCm != heightText.toIntOrNull()) heightText = bp.heightCm.toString()
        if (bp.weightKg != weightText.toDoubleOrNull()) {
            weightText = if (bp.weightKg % 1.0 == 0.0) bp.weightKg.toInt().toString() else String.format(Locale.US, "%.1f", bp.weightKg)
        }
        if (bp.bodyFatPct != null && bp.bodyFatPct != bodyFatText.toDoubleOrNull()) {
            bodyFatText = if (bp.bodyFatPct % 1.0 == 0.0) bp.bodyFatPct.toInt().toString() else String.format(Locale.US, "%.1f", bp.bodyFatPct)
        }
        if (bp.customKcal != null && bp.customKcal != customKcalText.toIntOrNull()) {
            customKcalText = bp.customKcal.toString()
        }
        if (bp.customProteinG != null && bp.customProteinG != customProtText.toIntOrNull()) {
            customProtText = bp.customProteinG.toString()
        }
        if (bp.customKcal != null || bp.customProteinG != null) showOverride = true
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
                    title = "Daily Targets",
                    onBack = { vm.navigateBack() }
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { focusManager.clearFocus() },
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = navBottom + 44.dp)
            ) {
                // 1. Live Animated Editorial Hero + Proportional Macro Split (Borderless on #0F0F0E)
                item(key = "prof_hero") {
                    val mKcal = (targets.proteinG * 4.0 + targets.carbsG * 4.0 + targets.fatG * 9.0).coerceAtLeast(1.0)
                    val pPctRaw = (targets.proteinG * 4.0 / mKcal * 100.0).roundToInt()
                    val fPctRaw = (targets.fatG * 9.0 / mKcal * 100.0).roundToInt()
                    val cPctRaw = (100 - pPctRaw - fPctRaw).coerceAtLeast(0)
                    val pShare by animateFloatAsState((targets.proteinG * 4.0 / mKcal).toFloat().coerceIn(0.05f, 0.9f), tween(320, easing = FastOutSlowInEasing), label = "tpShare")
                    val cShare by animateFloatAsState((targets.carbsG * 4.0 / mKcal).toFloat().coerceIn(0.05f, 0.9f), tween(320, easing = FastOutSlowInEasing), label = "tcShare")
                    val fShare by animateFloatAsState((targets.fatG * 9.0 / mKcal).toFloat().coerceIn(0.05f, 0.9f), tween(320, easing = FastOutSlowInEasing), label = "tfShare")
                    val animKcal by animateIntAsState(targets.kcalTarget, spring(dampingRatio = 0.92f, stiffness = 700f), label = "profKcal")
                    val animProt by animateIntAsState(targets.proteinG.roundToInt(), spring(dampingRatio = 0.92f, stiffness = 700f), label = "profProt")
                    val animCarb by animateIntAsState(targets.carbsG.roundToInt(), spring(dampingRatio = 0.92f, stiffness = 700f), label = "profCarb")
                    val animFat by animateIntAsState(targets.fatG.roundToInt(), spring(dampingRatio = 0.92f, stiffness = 700f), label = "profFat")

                    val deltaFromTdee = targets.kcalTarget - targets.tdee
                    val hasManualOverride = bp.customKcal != null || bp.customProteinG != null

                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Top Row: Hero Calorie Left + Stacked BMR / TDEE Right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = String.format(Locale.US, "%,d", animKcal),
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
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "kcal / day",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = p.inkDim,
                                        modifier = Modifier.padding(bottom = 7.dp)
                                    )
                                }
                                if (bp.usePersonal && (deltaFromTdee != 0 || hasManualOverride)) {
                                    Spacer(Modifier.height(4.dp))
                                    val badgeText = when {
                                        hasManualOverride -> "Manual override active"
                                        deltaFromTdee < 0 -> "${String.format(Locale.US, "%,d", deltaFromTdee)} kcal/day deficit"
                                        else -> "+${String.format(Locale.US, "%,d", deltaFromTdee)} kcal/day surplus"
                                    }
                                    Text(
                                        text = badgeText,
                                        style = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            fontFeatureSettings = "tnum",
                                            color = p.acc
                                        )
                                    )
                                }
                            }
                            if (bp.usePersonal) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                ) {
                                    Text(
                                        text = "BMR ${String.format(Locale.US, "%,d", targets.bmr)}",
                                        style = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.5.sp,
                                            fontFeatureSettings = "tnum",
                                            color = p.inkDim
                                        )
                                    )
                                    Text(
                                        text = "TDEE ${String.format(Locale.US, "%,d", targets.tdee)}",
                                        style = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.5.sp,
                                            fontFeatureSettings = "tnum",
                                            color = p.inkDim
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // 4dp Proportional Stacked Macro Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(50)),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(Modifier.weight(pShare).fillMaxHeight().clip(RoundedCornerShape(50)).background(p.mProt))
                            Box(Modifier.weight(cShare).fillMaxHeight().clip(RoundedCornerShape(50)).background(p.mCarb))
                            Box(Modifier.weight(fShare).fillMaxHeight().clip(RoundedCornerShape(50)).background(p.mFat))
                        }

                        Spacer(Modifier.height(12.dp))

                        // 3 Edge-to-Edge Macro Columns aligned 1-to-1 with the 3-segment macro bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf(
                                Triple("${animProt}g", "Protein $pPctRaw%", p.mProt),
                                Triple("${animCarb}g", "Carbs $cPctRaw%", p.mCarb),
                                Triple("${animFat}g", "Fat $fPctRaw%", p.mFat)
                            ).forEachIndexed { idx, (gramsLabel, nameLabel, dotCol) ->
                                Column(
                                    horizontalAlignment = when (idx) {
                                        0 -> Alignment.Start
                                        2 -> Alignment.End
                                        else -> Alignment.CenterHorizontally
                                    }
                                ) {
                                    Text(
                                        text = gramsLabel,
                                        style = TextStyle(
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            fontFeatureSettings = "tnum",
                                            color = p.ink
                                        )
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        if (dotCol != null) {
                                            Box(Modifier.size(6.dp).clip(CircleShape).background(dotCol))
                                        }
                                        Text(
                                            text = nameLabel,
                                            style = TextStyle(
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.sp,
                                                fontFeatureSettings = "tnum",
                                                color = p.inkDim
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fiber target ${targets.fiberG.roundToInt()}g / day",
                                style = TextStyle(
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum",
                                    color = p.inkDim
                                )
                            )
                            if (bp.usePersonal) {
                                Text(
                                    text = if (targets.usedKatchMcArdle) "Katch-McArdle BMR" else "Mifflin-St Jeor BMR",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    color = if (targets.usedKatchMcArdle) p.acc else p.inkDim.copy(alpha = 0.75f)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                        Spacer(Modifier.height(18.dp))

                        // Mode Switcher: Personal | ICMR Presets
                        CustomSegmentedTrack(
                            options = listOf("Personal" to null, "ICMR Presets" to null),
                            selectedIndex = if (bp.usePersonal) 0 else 1,
                            onSelect = { idx ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.updateBodyProfile { it.copy(usePersonal = idx == 0) }
                            }
                        )
                        Spacer(Modifier.height(18.dp))
                    }
                }

                if (bp.usePersonal) {
                    // 2A. MODERN PERSONAL CALCULATOR (Logical Flow: Body & Activity -> Goal & Protein -> Guidelines & Override)
                    item(key = "prof_personal_body") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // SECTION 1: BODY & ACTIVITY
                            Text("BODY & ACTIVITY", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 0.9.sp, color = p.inkDim)

                            CustomSegmentedTrack(
                                options = listOf("Male" to null, "Female" to null),
                                selectedIndex = if (bp.sex == "female") 1 else 0,
                                onSelect = { idx ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.updateBodyProfile { it.copy(sex = if (idx == 1) "female" else "male") }
                                }
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTilePill(
                                    label = "Age",
                                    value = ageText,
                                    placeholder = "25",
                                    unit = "yrs",
                                    onChange = { raw ->
                                        val f = raw.filter { it.isDigit() }.take(2)
                                        ageText = f
                                        f.toIntOrNull()?.takeIf { it in 15..90 }?.let { v ->
                                            vm.updateBodyProfile { it.copy(age = v) }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTilePill(
                                    label = "Height",
                                    value = heightText,
                                    placeholder = "172",
                                    unit = "cm",
                                    onChange = { raw ->
                                        val f = raw.filter { it.isDigit() }.take(3)
                                        heightText = f
                                        f.toIntOrNull()?.takeIf { it in 120..230 }?.let { v ->
                                            vm.updateBodyProfile { it.copy(heightCm = v) }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTilePill(
                                    label = "Weight",
                                    value = weightText,
                                    placeholder = "68",
                                    unit = "kg",
                                    onChange = { raw ->
                                        val f = sanitizeDecimalInput(raw).take(5)
                                        weightText = f
                                        f.toDoubleOrNull()?.takeIf { it in 30.0..220.0 }?.let { v ->
                                            vm.updateBodyProfile { it.copy(weightKg = v) }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Optional Body Fat % (unlocks Katch-McArdle BMR & lean-calibrated protein)
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                CompactNumPill(
                                    label = "Body Fat % (Optional)",
                                    value = bodyFatText,
                                    placeholder = "Auto",
                                    unit = "%",
                                    onChange = { raw ->
                                        val f = sanitizeDecimalInput(raw).take(4)
                                        bodyFatText = f
                                        vm.updateBodyProfile {
                                            it.copy(bodyFatPct = f.toDoubleOrNull()?.takeIf { v -> v in 4.0..60.0 })
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                val bfHint = if (bp.bodyFatPct != null) {
                                    val lbm = bp.weightKg * (1.0 - bp.bodyFatPct / 100.0)
                                    "Using Katch-McArdle BMR (${String.format(Locale.US, "%.1f", lbm)} kg lean mass)"
                                } else {
                                    "Leave blank for Mifflin-St Jeor, or enter BF% for Katch-McArdle"
                                }
                                Text(
                                    text = bfHint,
                                    fontFamily = NivaFonts.Manrope,
                                    fontSize = 11.5.sp,
                                    color = if (bp.bodyFatPct != null) p.acc else p.inkDim,
                                    modifier = Modifier.padding(start = 14.dp)
                                )
                            }

                            // Activity Level (drives TDEE directly)
                            run {
                                val activities = listOf(
                                    Triple("sedentary", "Sedentary", "Desk job, <4k steps / day"),
                                    Triple("light", "Light", "1–3 workouts / wk or 5–7k steps"),
                                    Triple("moderate", "Moderate", "3–5 workouts / wk or 8–10k steps"),
                                    Triple("active", "Active", "6–7 hard sessions / wk"),
                                    Triple("very_active", "Very Active", "Physical job + daily training")
                                )
                                val pals = listOf("1.20×", "1.38×", "1.55×", "1.73×", "1.90×")
                                val curIdx = activities.indexOfFirst { it.first == bp.activity }.let { if (it >= 0) it else 2 }
                                var actMenuOpen by remember { mutableStateOf(false) }
                                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(p.tonal1)
                                            .clickable { actMenuOpen = true }
                                            .padding(horizontal = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Activity Level",
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = p.inkSub
                                        )
                                        Box {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                Text(
                                                    text = activities[curIdx].second,
                                                    fontFamily = NivaFonts.Manrope,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 14.sp,
                                                    color = p.acc
                                                )
                                                Text(
                                                    text = pals[curIdx],
                                                    fontFamily = NivaFonts.Mono,
                                                    fontSize = 12.sp,
                                                    letterSpacing = (-0.3).sp,
                                                    color = p.inkDim
                                                )
                                                Icon(Icons.Rounded.ExpandMore, "Select activity", tint = p.inkDim, modifier = Modifier.size(18.dp))
                                            }
                                            DropdownMenu(
                                                expanded = actMenuOpen,
                                                onDismissRequest = { actMenuOpen = false },
                                                offset = DpOffset(0.dp, 6.dp),
                                                shape = RoundedCornerShape(14.dp),
                                                containerColor = p.tonal1,
                                                tonalElevation = 0.dp,
                                                shadowElevation = 10.dp,
                                                border = BorderStroke(0.75.dp, p.hairline),
                                                modifier = Modifier.width(236.dp)
                                            ) {
                                                activities.forEachIndexed { idx, (key, title, desc) ->
                                                    val sel = bp.activity == key
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                vm.updateBodyProfile { it.copy(activity = key) }
                                                                actMenuOpen = false
                                                            }
                                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                            ) {
                                                                Text(
                                                                    text = title,
                                                                    fontFamily = NivaFonts.Manrope,
                                                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                                                    fontSize = 13.sp,
                                                                    color = if (sel) p.acc else p.ink
                                                                )
                                                                Text(
                                                                    text = pals[idx],
                                                                    fontFamily = NivaFonts.Mono,
                                                                    fontSize = 11.5.sp,
                                                                    letterSpacing = (-0.3).sp,
                                                                    color = if (sel) p.acc else p.inkDim
                                                                )
                                                            }
                                                            Text(
                                                                text = desc,
                                                                fontFamily = NivaFonts.Manrope,
                                                                fontSize = 11.5.sp,
                                                                color = p.inkDim,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (sel) {
                                                            Icon(Icons.Rounded.Check, null, tint = p.acc, modifier = Modifier.size(14.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = activities[curIdx].third,
                                        fontFamily = NivaFonts.Manrope,
                                        fontSize = 12.sp,
                                        color = p.inkDim,
                                        modifier = Modifier.padding(start = 14.dp)
                                    )
                                }
                            }

                            HorizontalDivider(thickness = 0.75.dp, color = p.sep, modifier = Modifier.padding(vertical = 4.dp))

                            // SECTION 2: GOAL & PROTEIN
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("CALORIE GOAL", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 0.9.sp, color = p.inkDim)
                                val goals = listOf("lose" to "Fat Loss", "maintain" to "Maintain", "gain" to "Gain")
                                val gIdx = goals.indexOfFirst { it.first == bp.goal }.let { if (it >= 0) it else 1 }
                                CustomSegmentedTrack(
                                    options = goals.map { it.second to null },
                                    selectedIndex = gIdx,
                                    onSelect = { idx ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val nextGoal = goals[idx].first
                                        val defaultPace = if (nextGoal == "lose") 0.5 else 0.2
                                        vm.updateBodyProfile { it.copy(goal = nextGoal, paceKgPerWeek = defaultPace) }
                                    }
                                )

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = bp.goal != "maintain",
                                    enter = fadeIn(tween(180)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                                    exit = fadeOut(tween(130)) + shrinkVertically(tween(180, easing = FastOutSlowInEasing))
                                ) {
                                    val paceOptions = if (bp.goal == "lose") {
                                        listOf(0.25 to "−0.25 kg/wk", 0.5 to "−0.5 kg/wk", 0.75 to "−0.75 kg/wk")
                                    } else {
                                        listOf(0.2 to "+0.2 kg/wk", 0.35 to "+0.35 kg/wk", 0.5 to "+0.5 kg/wk")
                                    }
                                    val pIdx = paceOptions.indices.minByOrNull { kotlin.math.abs(paceOptions[it].first - bp.paceKgPerWeek) } ?: 0
                                    Column(
                                        modifier = Modifier.padding(top = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        val deltaKcal = kotlin.math.abs(if (bp.customKcal == null) targets.kcalTarget - targets.tdee else (paceOptions[pIdx].first * if (bp.goal == "gain") 800.0 else 1100.0).roundToInt())
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("WEEKLY PACE", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 0.8.sp, color = p.inkDim)
                                            Text(
                                                text = if (bp.goal == "lose") "−$deltaKcal kcal/day" else "+$deltaKcal kcal/day",
                                                style = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, fontFeatureSettings = "tnum", color = p.acc)
                                            )
                                        }
                                        CustomSegmentedTrack(
                                            options = paceOptions.map { it.second to null },
                                            selectedIndex = pIdx,
                                            onSelect = { idx ->
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                vm.updateBodyProfile { it.copy(paceKgPerWeek = paceOptions[idx].first) }
                                            }
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val protTiers = listOf(
                                    Triple("baseline", "Baseline", "0.83 g/kg — ICMR-NIN / WHO minimum RDA"),
                                    Triple("active", "Active", "1.2 g/kg — General fitness & endurance"),
                                    Triple("muscle", "Muscle", "1.6 g/kg — Resistance training (Morton et al.)"),
                                    Triple("cut", "High", "2.0 g/kg — Lean athletes / hard cut")
                                )
                                val ptIdx = protTiers.indexOfFirst { it.first == bp.proteinTier }.let { if (it >= 0) it else 1 }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("PROTEIN TARGET", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 0.9.sp, color = p.inkDim)
                                    Text(
                                        text = "${String.format(Locale.US, "%.2f", targets.proteinPerKgUsed).trimEnd('0').trimEnd('.')} g/kg",
                                        style = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, fontFeatureSettings = "tnum", color = p.acc)
                                    )
                                }
                                CustomSegmentedTrack(
                                    options = protTiers.map { it.second to null },
                                    selectedIndex = ptIdx,
                                    onSelect = { idx ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.updateBodyProfile { it.copy(proteinTier = protTiers[idx].first) }
                                    }
                                )
                                val protNotes = buildList {
                                    add(protTiers[ptIdx].third)
                                    if (targets.deficitProteinBoostApplied) add("+0.2 g/kg deficit lean-mass protection active")
                                    if (targets.usedAdjustedWeight && bp.customProteinG == null) {
                                        add("Scaled to adjusted weight (${String.format(Locale.US, "%.1f", targets.weightKg)} kg)")
                                    }
                                }
                                Text(
                                    text = protNotes.joinToString("\n"),
                                    fontFamily = NivaFonts.Manrope,
                                    fontSize = 12.sp,
                                    lineHeight = 16.5.sp,
                                    color = p.inkDim,
                                    modifier = Modifier.padding(start = 14.dp)
                                )
                            }

                            HorizontalDivider(thickness = 0.75.dp, color = p.sep, modifier = Modifier.padding(top = 4.dp))

                            // SECTION 3: FLAT HAIRLINE ROWS (Micronutrient RDA + Manual Override)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val curRda = IfctConstants.rdaStandardMeta(ui.rdaStandard)
                                var rdaMenuOpen by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .clickable { rdaMenuOpen = true },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Micronutrient RDA",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = p.ink
                                    )
                                    Box {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = curRda.label,
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp,
                                                color = p.acc
                                            )
                                            Icon(Icons.Rounded.ExpandMore, "Select RDA standard", tint = p.inkDim, modifier = Modifier.size(18.dp))
                                        }
                                        DropdownMenu(
                                            expanded = rdaMenuOpen,
                                            onDismissRequest = { rdaMenuOpen = false },
                                            offset = DpOffset(0.dp, 6.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            containerColor = p.tonal1,
                                            tonalElevation = 0.dp,
                                            shadowElevation = 10.dp,
                                            border = BorderStroke(0.75.dp, p.hairline),
                                            modifier = Modifier.width(228.dp)
                                        ) {
                                            IfctConstants.RDA_STANDARDS.forEach { std ->
                                                val sel = ui.rdaStandard == std.key
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            vm.setRdaStandard(std.key)
                                                            rdaMenuOpen = false
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                        Text(
                                                            text = std.label,
                                                            fontFamily = NivaFonts.Manrope,
                                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                                            fontSize = 13.sp,
                                                            color = if (sel) p.acc else p.ink
                                                        )
                                                        Text(
                                                            text = std.desc,
                                                            fontFamily = NivaFonts.Manrope,
                                                            fontSize = 11.5.sp,
                                                            color = p.inkDim,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    if (sel) {
                                                        Icon(Icons.Rounded.Check, null, tint = p.acc, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 0.75.dp, color = p.sep)

                                // Collapsible Manual Override
                                val hasOverride = bp.customKcal != null || bp.customProteinG != null
                                val chevRot by animateFloatAsState(if (showOverride) 180f else 0f, tween(200), label = "ovChev")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .clickable { showOverride = !showOverride },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Manual Override", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.ink)
                                        if (hasOverride) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(p.accBg)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text("Active", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = p.acc)
                                            }
                                        }
                                    }
                                    Icon(Icons.Rounded.ExpandMore, null, tint = p.inkDim, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = chevRot })
                                }
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showOverride,
                                    enter = fadeIn(tween(180)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                                    exit = fadeOut(tween(130)) + shrinkVertically(tween(180, easing = FastOutSlowInEasing))
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CompactNumPill(
                                                label = "Calories",
                                                value = customKcalText,
                                                placeholder = "Auto",
                                                unit = "kcal",
                                                onChange = { raw ->
                                                    val f = raw.filter { it.isDigit() }.take(4)
                                                    customKcalText = f
                                                    vm.updateBodyProfile { it.copy(customKcal = f.toIntOrNull()?.takeIf { v -> v >= 1000 }) }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            CompactNumPill(
                                                label = "Protein",
                                                value = customProtText,
                                                placeholder = "Auto",
                                                unit = "g",
                                                onChange = { raw ->
                                                    val f = raw.filter { it.isDigit() }.take(3)
                                                    customProtText = f
                                                    vm.updateBodyProfile { it.copy(customProteinG = f.toIntOrNull()?.takeIf { v -> v >= 35 }) }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (hasOverride) {
                                            Text(
                                                text = "Reset to Auto",
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.5.sp,
                                                color = p.acc,
                                                modifier = Modifier
                                                    .align(Alignment.End)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        customKcalText = ""
                                                        customProtText = ""
                                                        vm.updateBodyProfile { it.copy(customKcal = null, customProteinG = null) }
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // 2B. ICMR-NIN PRESETS + MICRONUTRIENT RDA ROW
                    item(key = "prof_icmr_rda") {
                        val curRda = IfctConstants.rdaStandardMeta(ui.rdaStandard)
                        var rdaMenuOpen by remember { mutableStateOf(false) }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clickable { rdaMenuOpen = true },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Micronutrient RDA", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.ink)
                                Box {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(curRda.label, fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = p.acc)
                                        Icon(Icons.Rounded.ExpandMore, "Select RDA standard", tint = p.inkDim, modifier = Modifier.size(18.dp))
                                    }
                                    DropdownMenu(
                                        expanded = rdaMenuOpen,
                                        onDismissRequest = { rdaMenuOpen = false },
                                        offset = DpOffset(0.dp, 6.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        containerColor = p.tonal1,
                                        tonalElevation = 0.dp,
                                        shadowElevation = 10.dp,
                                        border = BorderStroke(0.75.dp, p.hairline),
                                        modifier = Modifier.width(228.dp)
                                    ) {
                                        IfctConstants.RDA_STANDARDS.forEach { std ->
                                            val sel = ui.rdaStandard == std.key
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        vm.setRdaStandard(std.key)
                                                        rdaMenuOpen = false
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(std.label, fontFamily = NivaFonts.Manrope, fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold, fontSize = 13.sp, color = if (sel) p.acc else p.ink)
                                                    Text(std.desc, fontFamily = NivaFonts.Manrope, fontSize = 11.5.sp, color = p.inkDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                if (sel) {
                                                    Icon(Icons.Rounded.Check, null, tint = p.acc, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                        }
                    }
                    items(IfctConstants.ICMR_PROFILES, key = { "prof_${it.key}" }) { prof ->
                        val selected = ui.profileKey == prof.key
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.setProfileKey(prof.key)
                                    }
                                    .padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = prof.title,
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (selected) p.acc else p.ink
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(prof.subtitle, fontFamily = NivaFonts.Manrope, fontSize = 13.5.sp, color = p.inkSub)
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Check, null, tint = p.acc, modifier = Modifier.size(19.dp))
                                }
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = p.sep)
                        }
                    }
                }

            }
            val profileScrolled by remember(listState) {
                derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 2 }
            }
            TopScrollFade(modifier = Modifier.align(Alignment.TopCenter), visible = profileScrolled)
        }
    }

}


/** Slim editorial toggle switch with consistent thumb size across ON/OFF states. */
@Composable
private fun NivaToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalNivaPalette.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) p.acc else p.tonal1,
        label = "niva_toggle_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) p.accInk else p.inkDim,
        label = "niva_toggle_thumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        label = "niva_toggle_offset"
    )
    Box(
        modifier = modifier
            .width(40.dp)
            .height(22.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .then(if (!checked) Modifier.border(0.75.dp, p.hairline, RoundedCornerShape(50)) else Modifier)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(18.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}
