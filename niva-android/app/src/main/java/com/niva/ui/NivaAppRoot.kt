package com.niva.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.snap
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.niva.model.FoodItem
import com.niva.model.IfctMath
import com.niva.model.MealSlot
import com.niva.ui.theme.DotGridBackground
import com.niva.ui.theme.FoodMetaText
import com.niva.ui.theme.NivaChip
import com.niva.ui.theme.NivaEasing
import com.niva.ui.theme.NivaEmblem
import com.niva.ui.theme.NivaFonts
import com.niva.ui.theme.NivaTheme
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

@Composable
fun NivaAppRoot(
    vm: NivaViewModel,
    onThemeModeChanged: (String) -> Unit
) {
    val ui by vm.ui.collectAsState()
    val snackState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current

    var lastSubRoute by remember { mutableStateOf(SubRoute.THALI_DETAIL) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    val launchBarcodeScan: () -> Unit = {
        focusManager.clearFocus()
        showBarcodeScanner = true
    }
    LaunchedEffect(ui.subRoute) {
        if (ui.subRoute != SubRoute.NONE) lastSubRoute = ui.subRoute
    }

    LaunchedEffect(ui.themeMode) {
        onThemeModeChanged(ui.themeMode)
    }

    LaunchedEffect(ui.snackMessage, ui.snackHasUndo) {
        ui.snackMessage?.let { msg ->
            val res = snackState.showSnackbar(
                message = msg,
                actionLabel = if (ui.snackHasUndo) "Undo" else null,
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed && ui.snackHasUndo) {
                vm.undoRemoveFromThali()
            } else {
                vm.consumeSnack()
            }
        }
    }

    val canNavigateBack = showBarcodeScanner || ui.searchExpanded || ui.showAppearanceSheet || ui.subRoute != SubRoute.NONE || ui.activeTab != NivaTab.THALI
    BackHandler(enabled = canNavigateBack) {
        focusManager.clearFocus()
        if (showBarcodeScanner) {
            showBarcodeScanner = false
        } else {
            vm.navigateBack()
        }
    }

    NivaTheme(mode = ui.themeMode, accent = ui.spiceAccent) {
        val p = LocalNivaPalette.current
        DotGridBackground {
            if (ui.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        NivaEmblem()
                        CircularProgressIndicator(color = p.acc, strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    var dockScrollVisible by remember { mutableStateOf(true) }
                    var scrollAccum by remember { mutableStateOf(0f) }
                    LaunchedEffect(ui.activeTab, ui.subRoute, ui.searchExpanded, ui.selectedCode) {
                        dockScrollVisible = true
                        scrollAccum = 0f
                    }
                    val dockNestedScroll = remember {
                        object : NestedScrollConnection {
                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource
                            ): Offset {
                                val dy = consumed.y
                                if (dy != 0f) {
                                    if ((dy < 0f && scrollAccum > 0f) || (dy > 0f && scrollAccum < 0f)) {
                                        scrollAccum = 0f
                                    }
                                    scrollAccum += dy
                                    if (scrollAccum < -28f && dockScrollVisible) {
                                        dockScrollVisible = false
                                        scrollAccum = 0f
                                    } else if (scrollAccum > 20f && !dockScrollVisible) {
                                        dockScrollVisible = true
                                        scrollAccum = 0f
                                    }
                                }
                                return Offset.Zero
                            }
                        }
                    }
                    val bgScale: Float by animateFloatAsState(
                        targetValue = if (ui.subRoute != SubRoute.NONE) 0.96f else 1f,
                        animationSpec = tween(320, easing = NivaEasing),
                        label = "rootParallaxScale"
                    )
                    val bgAlpha: Float by animateFloatAsState(
                        targetValue = if (ui.subRoute != SubRoute.NONE) 0.52f else 1f,
                        animationSpec = tween(300, easing = NivaEasing),
                        label = "rootParallaxAlpha"
                    )
                    val bgShiftX: Float by animateFloatAsState(
                        targetValue = if (ui.subRoute != SubRoute.NONE) -42f else 0f,
                        animationSpec = tween(320, easing = NivaEasing),
                        label = "rootParallaxShift"
                    )
                    // LAYER 0: Root Tabs with Scoped Per-Tab Headers (zero clutter!)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = bgScale
                                scaleY = bgScale
                                alpha = bgAlpha
                                translationX = bgShiftX
                            }
                    ) {
                        // Zero-Flicker GPU-Accelerated Root Tabs:
                        // All 3 tabs stay composed full-screen (each owns its own header -> ZERO vertical layout jump!)
                        // Active tab glides in on GPU graphicsLayer (alpha + subtle scale) above the previous tab (ZERO flash!)
                        val bp = PaddingValues(bottom = 0.dp)
                        val logActive = ui.activeTab == NivaTab.THALI
                        val exploreActive = ui.activeTab == NivaTab.EXPLORE
                        val moreActive = ui.activeTab == NivaTab.MORE

                        val isSubOpen = ui.subRoute != SubRoute.NONE
                        val activeTabIdx = when (ui.activeTab) {
                            NivaTab.THALI -> 0
                            NivaTab.EXPLORE -> 1
                            NivaTab.MORE -> 2
                        }
                        val slidePx = with(LocalDensity.current) { 44.dp.toPx() }
                        val tabAlphaSpec = if (isSubOpen) snap<Float>() else tween<Float>(240, easing = NivaEasing)
                        val tabSpringSpec = if (isSubOpen) snap<Float>() else spring<Float>(dampingRatio = 0.94f, stiffness = 420f)

                        val logAlpha by animateFloatAsState(if (logActive) 1f else 0f, tabAlphaSpec, label = "tabAlphaLog")
                        val logScale by animateFloatAsState(if (logActive) 1f else 0.972f, tabSpringSpec, label = "tabScaleLog")
                        val logTx by animateFloatAsState(if (logActive) 0f else -slidePx * 0.75f, tabSpringSpec, label = "tabTxLog")

                        val expAlpha by animateFloatAsState(if (exploreActive) 1f else 0f, tabAlphaSpec, label = "tabAlphaExp")
                        val expScale by animateFloatAsState(if (exploreActive) 1f else 0.972f, tabSpringSpec, label = "tabScaleExp")
                        val expTx by animateFloatAsState(
                            when {
                                exploreActive -> 0f
                                activeTabIdx < 1 -> slidePx
                                else -> -slidePx * 0.75f
                            },
                            tabSpringSpec,
                            label = "tabTxExp"
                        )

                        val moreAlpha by animateFloatAsState(if (moreActive) 1f else 0f, tabAlphaSpec, label = "tabAlphaMore")
                        val moreScale by animateFloatAsState(if (moreActive) 1f else 0.972f, tabSpringSpec, label = "tabScaleMore")
                        val moreTx by animateFloatAsState(if (moreActive) 0f else slidePx, tabSpringSpec, label = "tabTxMore")

                        Box(modifier = Modifier.fillMaxSize().nestedScroll(dockNestedScroll)) {
                            // Tab 0: Log (owns LogDateHeaderBar -> zero jump!)
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (logActive) 2f else 0f)
                                    .graphicsLayer {
                                        alpha = logAlpha
                                        scaleX = logScale
                                        scaleY = logScale
                                        translationX = logTx
                                    }
                                    .background(p.bg)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {}
                            ) {
                                LogDateHeaderBar(ui = ui, vm = vm)
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    ThaliHomeScreen(ui, vm, bp)
                                }
                            }

                            // Tab 1: Foods — full-screen live search by default; Food Detail when a food is selected
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (exploreActive) 2f else 0f)
                                    .graphicsLayer {
                                        alpha = expAlpha
                                        scaleX = expScale
                                        scaleY = expScale
                                        translationX = expTx
                                    }
                                    .background(p.bg)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {}
                            ) {
                                val activeDetailCode = if (ui.selectedCode.isNotEmpty() && ui.foodsByCode.containsKey(ui.selectedCode)) ui.selectedCode else ""
                                val detailOpen = activeDetailCode.isNotEmpty()
                                var lastDetailCode by remember { mutableStateOf("") }
                                if (detailOpen) lastDetailCode = activeDetailCode

                                val searchBgScale by animateFloatAsState(
                                    targetValue = if (detailOpen) 0.965f else 1f,
                                    animationSpec = tween(220, easing = NivaEasing),
                                    label = "searchBgScale"
                                )
                                val searchBgAlpha by animateFloatAsState(
                                    targetValue = if (detailOpen) 0.55f else 1f,
                                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                                    label = "searchBgAlpha"
                                )

                                Box(modifier = Modifier.fillMaxSize()) {
                                    // Always-mounted Full-Screen Search that subtly recedes as Food Detail rises
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = searchBgScale
                                                scaleY = searchBgScale
                                                alpha = searchBgAlpha
                                            }
                                    ) {
                                        ActiveSearchOverlayBar(
                                            ui = ui,
                                            vm = vm,
                                            onScanBarcode = launchBarcodeScan,
                                            autoFocus = false
                                        )
                                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                            FloatingSearchDropdown(ui = ui, vm = vm, fullScreen = true)
                                        }
                                    }

                                    // Shared-Axis Depth Food Detail (critically damped scale + fade, zero bounce)
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = detailOpen,
                                        enter = fadeIn(tween(210, easing = NivaEasing)) + scaleIn(
                                            initialScale = 0.96f,
                                            animationSpec = tween(230, easing = NivaEasing)
                                        ),
                                        exit = fadeOut(tween(170, easing = FastOutSlowInEasing)) + scaleOut(
                                            targetScale = 0.96f,
                                            animationSpec = tween(190, easing = FastOutSlowInEasing)
                                        ),
                                        modifier = Modifier.fillMaxSize().zIndex(4f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(p.bg)
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {}
                                        ) {
                                            val codeToRender = activeDetailCode.ifEmpty { lastDetailCode }
                                            if (codeToRender.isNotEmpty()) {
                                                ExploreScreen(ui, vm, bp, forcedFoodCode = codeToRender)
                                            }
                                        }
                                    }
                                }
                            }

                            // Tab 2: More (full-screen native hub -> zero jump!)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (moreActive) 2f else 0f)
                                    .graphicsLayer {
                                        alpha = moreAlpha
                                        scaleX = moreScale
                                        scaleY = moreScale
                                        translationX = moreTx
                                    }
                                    .background(p.bg)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {}
                            ) {
                                MoreHubScreen(ui, vm, bp)
                            }
                        }

                    }

                    // Bottom soft gradient fade + Sleek Micro-Animated Floating Dock
                    androidx.compose.animation.AnimatedVisibility(
                        visible = ui.subRoute == SubRoute.NONE && !ui.searchExpanded && dockScrollVisible,
                        enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + slideInVertically(spring(dampingRatio = 0.88f, stiffness = 420f)) { it / 2 },
                        exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) + slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 },
                        modifier = Modifier.align(Alignment.BottomCenter).zIndex(5f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.45f to p.bg.copy(alpha = 0.72f),
                                        0.78f to p.bg.copy(alpha = 0.96f),
                                        1f to p.bg
                                    )
                                )
                                .navigationBarsPadding()
                                .padding(start = 32.dp, end = 32.dp, top = 44.dp, bottom = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            RefinedNavDock(
                                activeTab = ui.activeTab,
                                onSelect = { tab ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    focusManager.clearFocus()
                                    vm.selectTab(tab)
                                }
                            )
                        }
                    }

                    // LAYER 1: Full-Screen Sub-Routes sliding smoothly in & back over Layer 0 (consumes all touches!)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = ui.subRoute != SubRoute.NONE,
                        enter = slideInHorizontally(spring(dampingRatio = 0.88f, stiffness = 360f)) { it } + fadeIn(tween(200, easing = NivaEasing)),
                        exit = slideOutHorizontally(tween(250, easing = NivaEasing)) { it } + fadeOut(tween(180, easing = NivaEasing)),
                        modifier = Modifier.fillMaxSize().zIndex(15f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(p.bg)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {}
                        ) {
                            val routeToRender = if (ui.subRoute != SubRoute.NONE) ui.subRoute else lastSubRoute
                            AnimatedContent(
                                targetState = routeToRender,
                                transitionSpec = {
                                    (slideInHorizontally(tween(280, easing = NivaEasing)) { it / 4 } + fadeIn(tween(210, easing = NivaEasing))) togetherWith
                                        (slideOutHorizontally(tween(220, easing = NivaEasing)) { -it / 6 } + fadeOut(tween(160, easing = NivaEasing)))
                                },
                                label = "subRouteSwap"
                            ) { activeRoute ->
                                when (activeRoute) {
                                    SubRoute.THALI_DETAIL -> ThaliDetailScreen(ui, vm)
                                    SubRoute.LEADERBOARD -> LeaderboardScreen(ui, vm)
                                    SubRoute.CUSTOM -> CustomFoodsScreen(ui, vm)
                                    SubRoute.PROFILE -> ProfileAndDataScreen(ui, vm)
                                    SubRoute.TRENDS -> TrendsScreen(ui, vm)
                                    SubRoute.RECIPES -> RecipeBuilderScreen(ui, vm)
                                    SubRoute.NONE -> Unit
                                }
                            }
                        }
                    }

                    // Smooth Spotlight-style Search Overlay (works over Layer 0 AND over Recipe Builder in ingredient-picker mode)
                    val searchOverlayVisible = ui.searchExpanded && (ui.subRoute == SubRoute.NONE || ui.recipePickerMode)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = searchOverlayVisible,
                        enter = fadeIn(tween(220, easing = NivaEasing)),
                        exit = fadeOut(tween(250, easing = FastOutSlowInEasing)),
                        modifier = Modifier.fillMaxSize().zIndex(20f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(p.bg.copy(alpha = 0.88f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    focusManager.clearFocus()
                                    vm.setSearchExpanded(false)
                                }
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = searchOverlayVisible,
                        enter = fadeIn(tween(210, easing = NivaEasing)) +
                            slideInVertically(spring(dampingRatio = 0.84f, stiffness = 420f)) { -36 } +
                            scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)),
                        exit = fadeOut(tween(220, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { -56 } +
                            scaleOut(targetScale = 0.94f, animationSpec = tween(240, easing = FastOutSlowInEasing)),
                        modifier = Modifier.fillMaxWidth().zIndex(21f)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ActiveSearchOverlayBar(ui = ui, vm = vm, onScanBarcode = launchBarcodeScan)
                            FloatingSearchDropdown(ui = ui, vm = vm)
                        }
                    }

                    val snackBottomPad by animateDpAsState(
                        targetValue = if (ui.subRoute == SubRoute.NONE && !ui.searchExpanded && dockScrollVisible) 80.dp else 16.dp,
                        animationSpec = spring(dampingRatio = 0.90f, stiffness = 420f),
                        label = "snackBottomPad"
                    )
                    SnackbarHost(
                        hostState = snackState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = snackBottomPad, start = 16.dp, end = 16.dp)
                            .zIndex(25f),
                        snackbar = { data ->
                            val capsuleShape = RoundedCornerShape(22.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .shadow(
                                        elevation = if (p.isDark) 6.dp else 8.dp,
                                        shape = capsuleShape,
                                        ambientColor = Color.Black.copy(alpha = if (p.isDark) 0.45f else 0.14f),
                                        spotColor = Color.Black.copy(alpha = if (p.isDark) 0.45f else 0.14f)
                                    )
                                    .clip(capsuleShape)
                                    .background(if (p.isDark) p.tonal2 else p.tonal1)
                                    .border(0.75.dp, p.hairline, capsuleShape)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = p.acc,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = data.visuals.message,
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = p.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                data.visuals.actionLabel?.let { label ->
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = label,
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = p.acc,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { data.performAction() }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    )
                }

                AnimatedVisibility(
                    visible = showBarcodeScanner,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(150))
                ) {
                    NivaBarcodeScannerOverlay(
                        onClose = { showBarcodeScanner = false },
                        onBarcodeScanned = { code ->
                            showBarcodeScanner = false
                            vm.lookupBarcodeAndOpen(code)
                        }
                    )
                }

                if (ui.showAppearanceSheet) {
                    AppearanceDialog(
                        themeMode = ui.themeMode,
                        spiceAccent = ui.spiceAccent,
                        onThemeChange = { vm.setThemeMode(it) },
                        onAccentChange = { vm.setSpiceAccent(it) },
                        onDismiss = { vm.toggleAppearanceSheet(false) }
                    )
                }

            }
        }
    }
}

/** Log Tab Header: Clean, minimal right-aligned < Today > date switcher (no search bar clutter). */
@Composable
private fun LogDateHeaderBar(ui: NivaUiState, vm: NivaViewModel) {
    val p = LocalNivaPalette.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "DAILY INTAKE",
            fontFamily = NivaFonts.Manrope,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            letterSpacing = 1.4.sp,
            color = p.inkDim
        )
        Row(
            modifier = Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.tonal1)
                .border(0.75.dp, p.hairline, RoundedCornerShape(10.dp))
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        focusManager.clearFocus()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.stepDate(-1L)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ChevronLeft, "Previous day", tint = p.inkSub, modifier = Modifier.size(18.dp))
            }
            Text(
                text = ui.selectedDateLabel,
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                color = if (ui.selectedDateLabel == "Today") p.ink else p.acc,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        focusManager.clearFocus()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.jumpToToday()
                    }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        focusManager.clearFocus()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.stepDate(1L)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ChevronRight, "Next day", tint = p.inkSub, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Active Spotlight Search Input Bar shown inside the smooth search overlay. */
@Composable
private fun ActiveSearchOverlayBar(
    ui: NivaUiState,
    vm: NivaViewModel,
    onScanBarcode: () -> Unit,
    autoFocus: Boolean = true
) {
    val p = LocalNivaPalette.current
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    var showDietMenu by remember { mutableStateOf(false) }

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            try { searchFocusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(50))
                .background(p.tonal1)
                .border(0.75.dp, p.hairline, RoundedCornerShape(50))
                .padding(start = 15.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = if (ui.searchQuery.isNotEmpty()) p.ink else p.inkDim,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (ui.searchQuery.isEmpty()) {
                    Text(
                        text = if (ui.recipePickerMode) "Search or scan ingredient…" else "Search foods or recipes…",
                        fontFamily = NivaFonts.Manrope,
                        fontSize = 14.sp,
                        color = p.inkDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = ui.searchQuery,
                    onValueChange = { vm.setSearchQuery(it) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus(); vm.retryOnlineSearch() }),
                    cursorBrush = SolidColor(p.acc),
                    textStyle = TextStyle(
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = p.ink
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !ui.isLookingUpBarcode) { onScanBarcode() },
                contentAlignment = Alignment.Center
            ) {
                if (ui.isLookingUpBarcode) {
                    CircularProgressIndicator(color = p.acc, strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                } else {
                    Icon(Icons.Rounded.QrCodeScanner, "Scan barcode", tint = p.inkSub, modifier = Modifier.size(18.dp))
                }
            }
            if (ui.searchSource != "packaged" && ui.searchSource != "supplements") {
                Box {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { showDietMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Diet filter",
                            tint = if (ui.searchDietFilter != "all") p.acc else p.inkDim,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showDietMenu,
                        onDismissRequest = { showDietMenu = false },
                        offset = DpOffset(0.dp, 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        containerColor = p.tonal1,
                        tonalElevation = 0.dp,
                        shadowElevation = 10.dp,
                        border = BorderStroke(0.75.dp, p.hairline),
                        modifier = Modifier.width(146.dp)
                    ) {
                        listOf("all" to "All Diets", "veg" to "Veg", "egg" to "Egg", "fish" to "Fish", "nonveg" to "Meat").forEach { (d, label) ->
                            val selected = ui.searchDietFilter == d
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        vm.setSearchDietFilter(d)
                                        showDietMenu = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = if (selected) p.acc else p.inkSub
                                )
                                if (selected) {
                                    Icon(Icons.Rounded.Check, null, tint = p.acc, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = ui.searchQuery.isNotEmpty(),
                enter = fadeIn(tween(180, easing = NivaEasing)) + expandHorizontally(tween(200, easing = NivaEasing)) + scaleIn(initialScale = 0.72f, animationSpec = tween(200, easing = NivaEasing)),
                exit = fadeOut(tween(130)) + shrinkHorizontally(tween(180, easing = NivaEasing)) + scaleOut(targetScale = 0.72f, animationSpec = tween(150))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { vm.setSearchQuery("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, "Clear", tint = p.inkSub, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}

/**
 * Sleek Floating Rounded Search Dropdown — zero extra inner border below filter strip;
 * rows scroll cleanly flush into the rounded edges!
 */
@Composable
private fun FloatingSearchDropdown(
    ui: NivaUiState,
    vm: NivaViewModel,
    fullScreen: Boolean = false
) {
    val p = LocalNivaPalette.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    val isLiveSource = ui.searchSource == "packaged" || ui.searchSource == "supplements"

    val localResults: List<FoodItem> = if (isLiveSource) emptyList() else ui.localSearchResults

    val shape = RoundedCornerShape(16.dp)
    val listBottomPad = if (fullScreen) 116.dp else 8.dp
    val rowPadH = if (fullScreen) 20.dp else 14.dp
    val mainListState = rememberLazyListState()
    val dsldListState = rememberLazyListState()
    val topMainCode = if (ui.searchSource == "packaged") ui.onlineResults.firstOrNull()?.code else localResults.firstOrNull()?.code
    val topDsldId = ui.dsldResults.firstOrNull()?.id
    LaunchedEffect(ui.searchQuery, ui.searchSource, ui.searchDietFilter, topMainCode) {
        if (mainListState.firstVisibleItemIndex != 0 || mainListState.firstVisibleItemScrollOffset != 0) {
            mainListState.scrollToItem(0)
        }
    }
    LaunchedEffect(ui.searchQuery, ui.searchSource, topDsldId) {
        if (dsldListState.firstVisibleItemIndex != 0 || dsldListState.firstVisibleItemScrollOffset != 0) {
            dsldListState.scrollToItem(0)
        }
    }
    LaunchedEffect(mainListState.isScrollInProgress, dsldListState.isScrollInProgress) {
        if (mainListState.isScrollInProgress || dsldListState.isScrollInProgress) {
            focusManager.clearFocus()
        }
    }

    Column(
        modifier = if (fullScreen) {
            Modifier
                .fillMaxSize()
                .background(p.bg)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 480.dp)
                .shadow(16.dp, shape, ambientColor = Color.Black.copy(alpha = 0.45f))
                .clip(shape)
                .background(p.tonal1)
                .border(0.75.dp, p.hairline, shape)
                .animateContentSize(animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f))
                .clickable(enabled = false) {}
        }
    ) {
        // Quiet borderless target-meal strip (no divider line; whitespace separates cleanly)
        if (!ui.recipePickerMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = rowPadH, end = rowPadH, top = 8.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MealSlot.values().forEach { slot ->
                    val active = ui.activeMealSlot == slot
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.setActiveMealSlot(slot)
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = slot.label,
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = if (active) p.ink else p.inkDim
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) p.acc else Color.Transparent)
                        )
                    }
                }
            }
        }

        // Horizontal Source Switcher with right-edge fade
        Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = rowPadH, end = rowPadH + 14.dp, top = 5.dp, bottom = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "all" to "All",
                "offline" to "IFCT",
                "recipes" to "Recipes",
                "usda" to "USDA",
                "supplements" to "Supplements",
                "packaged" to "Packaged",
                "custom" to "Custom"
            ).forEach { (src, label) ->
                val active = ui.searchSource == src
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) p.tonal1 else Color.Transparent)
                        .then(if (active && !p.isDark) Modifier.border(0.75.dp, p.hairline, RoundedCornerShape(50)) else Modifier)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.setSearchSource(src)
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = if (active) p.ink else p.inkDim,
                        maxLines = 1
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(28.dp)
                .height(48.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, if (fullScreen) p.bg else p.tonal1)))
        )
        }

        when {
            isLiveSource && ui.searchQuery.trim().length < 2 -> {
                Text(
                    text = if (ui.searchSource == "supplements") {
                        "Type 2+ letters to search 200k+ NIH supplements (Centrum, Vitamin D3, Omega-3, Whey)…"
                    } else {
                        "Type 2+ letters to search Amul, MuscleBlaze, Pintola, Quaker…"
                    },
                    fontFamily = NivaFonts.Manrope,
                    fontSize = 13.5.sp,
                    color = p.inkSub,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                )
            }
            isLiveSource && ui.isSearchingOnline -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(color = p.acc, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (ui.searchSource == "supplements") "Searching NIH Supplements…" else "Searching Packaged Foods…",
                        fontFamily = NivaFonts.Manrope,
                        fontSize = 13.5.sp,
                        color = p.inkSub
                    )
                }
            }
            isLiveSource && ui.onlineError != null -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ui.onlineError,
                        fontFamily = NivaFonts.Manrope,
                        fontSize = 13.5.sp,
                        color = p.danger,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    NivaChip(active = true, onClick = { vm.retryOnlineSearch() }, modifier = Modifier.height(30.dp)) {
                        Text("Retry", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = p.accInk, modifier = Modifier.padding(horizontal = 11.dp))
                    }
                }
            }
            ui.searchSource == "supplements" -> {
                if (ui.dsldResults.isEmpty()) {
                    Text(
                        text = "No matching supplements found.",
                        fontFamily = NivaFonts.Manrope,
                        fontSize = 14.sp,
                        color = p.inkDim,
                        modifier = Modifier.padding(20.dp)
                    )
                } else {
                    LazyColumn(
                        state = dsldListState,
                        modifier = if (fullScreen) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = listBottomPad)
                    ) {
                        itemsIndexed(ui.dsldResults, key = { _, hit -> "dsld_${hit.id}" }) { idx, hit ->
                            val isBusy = ui.loadingDsldId == hit.id
                            Column(modifier = Modifier.fillMaxWidth().animateItem(
                                    fadeInSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
                                    fadeOutSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
                                    placementSpec = null
                                )) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isBusy) {
                                            focusManager.clearFocus()
                                            vm.openDsldInExplore(hit)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = hit.name,
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            lineHeight = 18.sp,
                                            color = p.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            DatabaseSourceBadge("NIH DSLD")
                                            FoodMetaText(items = listOf(hit.brand, hit.form))
                                        }
                                    }
                                    NivaChip(
                                        active = true,
                                        onClick = {
                                            if (!isBusy) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                vm.addDsldToThali(hit)
                                            }
                                        },
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(color = p.accInk, strokeWidth = 2.dp, modifier = Modifier.padding(horizontal = 12.dp).size(13.dp))
                                        } else {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.Add, null, tint = p.accInk, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(2.dp))
                                                Text("1 tab", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = p.accInk)
                                            }
                                        }
                                    }
                                }
                                if (idx < ui.dsldResults.lastIndex) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), thickness = 0.6.dp, color = p.sep)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val activeList = if (ui.searchSource == "packaged") ui.onlineResults else localResults
                val showLiveInAll = ui.searchSource == "all" && ui.searchQuery.trim().length >= 3
                val livePackagedInAll = if (showLiveInAll) ui.onlineResults.take(8) else emptyList()
                val liveSuppsInAll = if (showLiveInAll) ui.dsldResults.take(6) else emptyList()
                val hasAnything = activeList.isNotEmpty() || livePackagedInAll.isNotEmpty() || liveSuppsInAll.isNotEmpty()
                if (!hasAnything && showLiveInAll && ui.isSearchingOnline) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = p.acc, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Searching online databases…", fontFamily = NivaFonts.Manrope, fontSize = 13.5.sp, color = p.inkSub)
                    }
                } else if (!hasAnything) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = rowPadH, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "No matching foods found.",
                            fontFamily = NivaFonts.Manrope,
                            fontSize = 14.sp,
                            color = p.inkDim
                        )
                        if (!ui.recipePickerMode) {
                            val trimmedQ = ui.searchQuery.trim()
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(p.tonal2)
                                    .clickable {
                                        focusManager.clearFocus()
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.openNewCustomFoodWithName(trimmedQ)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.Add, null, tint = p.ink, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = if (trimmedQ.isNotEmpty()) "Create \"$trimmedQ\" as Custom Food" else "Create Custom Food",
                                        fontFamily = NivaFonts.Manrope,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = p.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = mainListState,
                        modifier = if (fullScreen) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = listBottomPad)
                    ) {
                        if (fullScreen && ui.searchQuery.isBlank() && ui.searchSource != "packaged" && ui.searchSource != "supplements") {
                            item(key = "srch_recent_hdr") {
                                Text(
                                    text = "RECENT & FREQUENT",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.9.sp,
                                    color = p.inkDim,
                                    modifier = Modifier.padding(start = rowPadH, end = rowPadH, top = 6.dp, bottom = 4.dp)
                                )
                            }
                        }
                        itemsIndexed(activeList, key = { _, f -> "srch_${ui.searchSource}_${f.code}" }) { idx, food ->
                            val kcal = (IfctMath.effectiveEnergyKjPer100(food) / 4.184).roundToInt()
                            val prot = String.format(Locale.US, "%.1f", food.values["protcnt"] ?: 0.0)
                            val loggedEntry = if (!ui.recipePickerMode) ui.thali.firstOrNull { it.code == food.code && it.meal == ui.activeMealSlot.id } else null
                            val servG = loggedEntry?.grams ?: ui.lastGramsByCode[food.code] ?: IfctMath.realisticServingGrams(food)

                            Column(modifier = Modifier.fillMaxWidth().animateItem(
                                    fadeInSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
                                    fadeOutSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
                                    placementSpec = null
                                )) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            focusManager.clearFocus()
                                            if (ui.recipePickerMode) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                vm.pickRecipeIngredient(food)
                                            } else if (ui.searchSource == "packaged" || (food.code.startsWith("OFF_") && food.code !in ui.foodsByCode)) {
                                                vm.openOnlineFoodInExplore(food)
                                            } else {
                                                vm.cacheCatalogFood(food)
                                                vm.openFoodInExplore(food.code)
                                            }
                                        }
                                        .padding(horizontal = rowPadH, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = food.name,
                                            fontFamily = NivaFonts.Manrope,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.5.sp,
                                            lineHeight = 19.sp,
                                            color = p.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            DatabaseSourceBadge(IfctMath.databaseBadgeLabel(food))
                                            FoodMetaText(items = listOf("$kcal kcal", "${prot}g P"))
                                        }
                                    }
                                    NivaChip(
                                        backgroundColor = if (loggedEntry != null) p.good.copy(alpha = 0.14f) else p.tonal1,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (ui.recipePickerMode) {
                                                focusManager.clearFocus()
                                                vm.pickRecipeIngredient(food)
                                            } else if (loggedEntry != null) {
                                                focusManager.clearFocus()
                                                vm.cacheCatalogFood(food)
                                                vm.openFoodInExplore(food.code, customGrams = loggedEntry.grams, mealSlot = ui.activeMealSlot)
                                            } else if (ui.searchSource == "packaged" || (food.code.startsWith("OFF_") && food.code !in ui.foodsByCode)) {
                                                vm.addOnlineFoodToThali(food, servG)
                                            } else {
                                                vm.cacheCatalogFood(food)
                                                vm.addToThali(food.code, servG)
                                            }
                                        },
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (loggedEntry != null) Icons.Rounded.Check else Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = if (loggedEntry != null) p.good else p.inkSub,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                text = IfctMath.formatQuantity(food, servG),
                                                fontFamily = NivaFonts.Manrope,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = if (loggedEntry != null) p.good else p.ink
                                            )
                                        }
                                    }
                                }
                                if (idx < activeList.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        thickness = 0.6.dp,
                                        color = p.sep
                                    )
                                }
                            }
                        }
                        if (livePackagedInAll.isNotEmpty()) {
                            item(key = "all_live_off_hdr") {
                                Text(
                                    text = "PACKAGED — OPEN FOOD FACTS",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 1.0.sp,
                                    color = p.inkDim,
                                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp)
                                )
                            }
                            itemsIndexed(livePackagedInAll, key = { _, f -> "all_off_${f.code}" }) { idx, food ->
                                val kcal = (IfctMath.effectiveEnergyKjPer100(food) / 4.184).roundToInt()
                                val prot = String.format(Locale.US, "%.1f", food.values["protcnt"] ?: 0.0)
                                val loggedEntry = if (!ui.recipePickerMode) ui.thali.firstOrNull { it.code == food.code && it.meal == ui.activeMealSlot.id } else null
                                val servG = loggedEntry?.grams ?: ui.lastGramsByCode[food.code] ?: IfctMath.realisticServingGrams(food)
                                Column(modifier = Modifier.fillMaxWidth().animateItem(
                                    fadeInSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
                                    fadeOutSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
                                    placementSpec = null
                                )) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                focusManager.clearFocus()
                                                if (ui.recipePickerMode) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    vm.pickRecipeIngredient(food)
                                                } else vm.openOnlineFoodInExplore(food)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(food.name, fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Spacer(Modifier.height(3.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                DatabaseSourceBadge("Packaged")
                                                FoodMetaText(items = listOf("$kcal kcal", "${prot}g P"))
                                            }
                                        }
                                        NivaChip(
                                            backgroundColor = if (loggedEntry != null) p.good.copy(alpha = 0.14f) else p.tonal2,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (ui.recipePickerMode) {
                                                    focusManager.clearFocus()
                                                    vm.pickRecipeIngredient(food)
                                                } else if (loggedEntry != null) {
                                                    focusManager.clearFocus()
                                                    vm.openOnlineFoodInExplore(food)
                                                } else vm.addOnlineFoodToThali(food, servG)
                                            },
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (loggedEntry != null) Icons.Rounded.Check else Icons.Rounded.Add,
                                                    contentDescription = null,
                                                    tint = if (loggedEntry != null) p.good else p.inkSub,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text("${servG}g", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = if (loggedEntry != null) p.good else p.ink)
                                            }
                                        }
                                    }
                                    if (idx < livePackagedInAll.lastIndex) {
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), thickness = 0.6.dp, color = p.sep)
                                    }
                                }
                            }
                        }
                        if (liveSuppsInAll.isNotEmpty()) {
                            item(key = "all_live_dsld_hdr") {
                                Text(
                                    text = "SUPPLEMENTS — NIH DSLD",
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 1.0.sp,
                                    color = p.inkDim,
                                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp)
                                )
                            }
                            itemsIndexed(liveSuppsInAll, key = { _, hit -> "all_dsld_${hit.id}" }) { idx, hit ->
                                val isBusy = ui.loadingDsldId == hit.id
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !isBusy) {
                                                focusManager.clearFocus()
                                                vm.openDsldInExplore(hit)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(hit.name, fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Spacer(Modifier.height(3.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                DatabaseSourceBadge("NIH DSLD")
                                                FoodMetaText(items = listOf(hit.brand, hit.form))
                                            }
                                        }
                                        NivaChip(
                                            backgroundColor = p.tonal2,
                                            onClick = {
                                                if (!isBusy) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    vm.addDsldToThali(hit)
                                                }
                                            },
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            if (isBusy) {
                                                CircularProgressIndicator(color = p.inkSub, strokeWidth = 2.dp, modifier = Modifier.padding(horizontal = 12.dp).size(13.dp))
                                            } else {
                                                Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Rounded.Add, null, tint = p.inkSub, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(3.dp))
                                                    Text("1 tab", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = p.ink)
                                                }
                                            }
                                        }
                                    }
                                    if (idx < liveSuppsInAll.lastIndex) {
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), thickness = 0.6.dp, color = p.sep)
                                    }
                                }
                            }
                        }
                        if (showLiveInAll && ui.isSearchingOnline && livePackagedInAll.isEmpty() && liveSuppsInAll.isEmpty()) {
                            item(key = "all_live_loading") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(color = p.acc, strokeWidth = 1.75.dp, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Checking packaged & supplements…", fontFamily = NivaFonts.Manrope, fontSize = 12.5.sp, color = p.inkDim)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Refined Micro-Animated Floating Dock:
 * - Clean labels ("Thali", "Explore", "More" — no item count clutter!)
 * - Smooth accent color fill on icon & text + subtle scale + gliding 22dp accent underline bar (no loud solid block!)
 */
@Composable
private fun RefinedNavDock(
    activeTab: NivaTab,
    onSelect: (NivaTab) -> Unit
) {
    val p = LocalNivaPalette.current
    val selectedIdx = when (activeTab) {
        NivaTab.THALI -> 0
        NivaTab.EXPLORE -> 1
        NivaTab.MORE -> 2
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(elevation = 14.dp, shape = RoundedCornerShape(50), ambientColor = Color.Black.copy(alpha = 0.4f))
            .clip(RoundedCornerShape(50))
            .background(p.tonal1)
            .border(0.75.dp, p.hairline, RoundedCornerShape(50))
            .padding(horizontal = 8.dp)
    ) {
        val segW: Dp = maxWidth / 3
        val barWidth = 22.dp
        val barOffset: Dp by animateDpAsState(
            targetValue = segW * selectedIdx + (segW - barWidth) / 2,
            animationSpec = tween<Dp>(durationMillis = 240, easing = NivaEasing),
            label = "navBarOffset"
        )

        val tabs = listOf(
            NivaTab.THALI to "Log",
            NivaTab.EXPLORE to "Foods",
            NivaTab.MORE to "More"
        )

        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { (tab, label) ->
                val active = activeTab == tab
                val tint by animateColorAsState(
                    targetValue = if (active) p.acc else p.inkDim,
                    animationSpec = tween(220, easing = NivaEasing),
                    label = "navTint_${tab.name}"
                )
                val itemScale: Float by animateFloatAsState(
                    targetValue = if (active) 1.03f else 1f,
                    animationSpec = tween<Float>(durationMillis = 200, easing = NivaEasing),
                    label = "navScale_${tab.name}"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer { scaleX = itemScale; scaleY = itemScale }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(tab) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (tab) {
                        NivaTab.THALI -> NivaLogBowlIcon(tint = tint, active = active, modifier = Modifier.size(19.dp))
                        NivaTab.EXPLORE -> NivaFoodsSproutIcon(tint = tint, active = active, modifier = Modifier.size(19.dp))
                        NivaTab.MORE -> Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = label,
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }

        // Subtle gliding 22dp accent underline bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = barOffset, y = (-6.5).dp)
                .width(barWidth)
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(p.acc)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceDialog(
    themeMode: String,
    spiceAccent: String,
    onThemeChange: (String) -> Unit,
    onAccentChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalNivaPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }
    fun closeSheet() {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            try {
                sheetState.hide()
            } finally {
                onDismiss()
            }
        }
    }
    val modes = listOf(
        Triple("dimmed", "Obsidian", Color(0xFF0C0C0B)),
        Triple("oled", "OLED", Color(0xFF000000)),
        Triple("dusk", "Dusk", Color(0xFF1B1D21)),
        Triple("light", "Linen", Color(0xFFF4EFE6))
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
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
                Text("Appearance", fontFamily = NivaFonts.Signature, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = p.ink)
                TextButton(onClick = { closeSheet() }) {
                    Text("Done", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, color = p.acc)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("SURFACE", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 0.8.sp, color = p.inkDim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    modes.forEach { (key, label, swatch) ->
                        val active = themeMode == key || (key == "dimmed" && themeMode !in setOf("oled", "dusk", "light"))
                        val isLightSwatch = key == "light"
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) p.tonal2 else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onThemeChange(key) }
                                .padding(vertical = 10.dp, horizontal = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) p.acc else p.hairline,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        null,
                                        tint = if (isLightSwatch) Color(0xFF161310) else Color(0xFFFBF8F3),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = label,
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                                color = if (active) p.ink else p.inkDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ACCENT", fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 0.8.sp, color = p.inkDim)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple("saffron", "Brass", Color(0xFFECA83A)),
                        Triple("cardamom", "Emerald", Color(0xFF47C488)),
                        Triple("terracotta", "Terracotta", Color(0xFFE6674C)),
                        Triple("jamun", "Cobalt", Color(0xFF8190F5))
                    ).forEach { (key, label, swatch) ->
                        val active = spiceAccent == key
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) p.tonal2 else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onAccentChange(key) }
                                .padding(vertical = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(swatch),
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Icon(Icons.Rounded.Check, null, tint = Color(0xFF121110), modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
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
            }
        }
    }
}

@Composable
fun DatabaseSourceBadge(label: String) {
    val p = LocalNivaPalette.current
    val bg = when (label) {
        "IFCT" -> p.acc.copy(alpha = 0.14f)
        "INDB" -> p.good.copy(alpha = 0.14f)
        "USDA" -> p.mCarb.copy(alpha = 0.16f)
        "My Recipe", "Custom" -> p.acc.copy(alpha = 0.15f)
        else -> p.tonal2
    }
    val fg = when (label) {
        "IFCT" -> p.acc
        "INDB" -> p.good
        "USDA" -> p.mCarb
        "My Recipe", "Custom" -> p.acc
        else -> p.inkSub
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 1.5.dp)
    ) {
        Text(
            text = label,
            fontFamily = NivaFonts.Manrope,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            letterSpacing = 0.2.sp,
            color = fg,
            maxLines = 1
        )
    }
}


/** Custom-crafted Niva steaming-bowl vector icon for the Log tab (matches Niva's obsidian bowl mark). */
@Composable
private fun NivaLogBowlIcon(tint: Color, active: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.095f).coerceAtLeast(1.4f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Subtle warm fill inside bowl when active
        val bowlTopY = h * 0.46f
        val bowlH = h * 0.42f
        val bowlRectLeft = w * 0.12f
        val bowlRectW = w * 0.76f
        if (active) {
            drawArc(
                color = tint.copy(alpha = 0.18f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(bowlRectLeft, bowlTopY - bowlH * 0.5f),
                size = Size(bowlRectW, bowlH * 1.45f)
            )
        }

        // Bowl rim line
        drawLine(
            color = tint,
            start = Offset(w * 0.10f, bowlTopY),
            end = Offset(w * 0.90f, bowlTopY),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )

        // Bowl lower curve
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(bowlRectLeft, bowlTopY - bowlH * 0.5f),
            size = Size(bowlRectW, bowlH * 1.45f),
            style = stroke
        )

        // Minimalist base foot
        drawLine(
            color = tint,
            start = Offset(w * 0.36f, h * 0.92f),
            end = Offset(w * 0.64f, h * 0.92f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )

        // Two gentle curved steam wisps
        val steam1 = Path().apply {
            moveTo(w * 0.38f, h * 0.32f)
            quadraticTo(w * 0.34f, h * 0.21f, w * 0.41f, h * 0.12f)
        }
        val steam2 = Path().apply {
            moveTo(w * 0.62f, h * 0.32f)
            quadraticTo(w * 0.58f, h * 0.21f, w * 0.65f, h * 0.12f)
        }
        drawPath(steam1, color = tint, style = stroke)
        drawPath(steam2, color = tint, style = stroke)
    }
}

/** Custom-crafted Niva botanical nutrition sprout icon for the Foods tab. */
@Composable
private fun NivaFoodsSproutIcon(tint: Color, active: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.095f).coerceAtLeast(1.4f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Organic right leaf
        val rightLeaf = Path().apply {
            moveTo(w * 0.50f, h * 0.62f)
            cubicTo(w * 0.50f, h * 0.28f, w * 0.68f, h * 0.16f, w * 0.88f, h * 0.18f)
            cubicTo(w * 0.88f, h * 0.44f, w * 0.72f, h * 0.60f, w * 0.50f, h * 0.62f)
            close()
        }
        // Organic left leaf
        val leftLeaf = Path().apply {
            moveTo(w * 0.50f, h * 0.68f)
            cubicTo(w * 0.30f, h * 0.66f, w * 0.14f, h * 0.52f, w * 0.14f, h * 0.32f)
            cubicTo(w * 0.32f, h * 0.32f, w * 0.48f, h * 0.44f, w * 0.50f, h * 0.68f)
            close()
        }

        if (active) {
            drawPath(rightLeaf, color = tint.copy(alpha = 0.20f))
            drawPath(leftLeaf, color = tint.copy(alpha = 0.20f))
        }
        drawPath(rightLeaf, color = tint, style = stroke)
        drawPath(leftLeaf, color = tint, style = stroke)

        // Grounded central stem
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.62f),
            end = Offset(w * 0.50f, h * 0.90f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}
