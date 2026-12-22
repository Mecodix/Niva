package com.niva.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.niva.ui.theme.NivaChip
import com.niva.ui.theme.NivaFonts
import com.niva.ui.theme.LocalNivaPalette
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Custom In-App Niva Barcode Scanner:
 * - Full-screen CameraX live viewfinder with Play Services ML Kit decoding
 * - Obsidian vignette + active spice-accent corner reticle & animated scan sweep
 * - Floating top back & torch pills + floating bottom island card with manual entry
 */
@OptIn(ExperimentalGetImage::class)
@Composable
fun NivaBarcodeScannerOverlay(
    onClose: () -> Unit,
    onBarcodeScanned: (String) -> Unit
) {
    val p = LocalNivaPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val currentOnBarcodeScanned by rememberUpdatedState(onBarcodeScanned)

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequested = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var torchOn by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val hasScanned = remember { AtomicBoolean(false) }
    val isDisposed = remember { AtomicBoolean(false) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        val opts = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_QR_CODE
            )
            .build()
        BarcodeScanning.getClient(opts)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isDisposed.set(true)
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching { cameraProviderRef?.unbindAll() }
            runCatching { scanner.close() }
            runCatching { analysisExecutor.shutdown() }
        }
    }

    val scanTransition = rememberInfiniteTransition(label = "barcodeScanSweep")
    val scanLineFraction by scanTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanLineY"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        if (isDisposed.get()) return@addListener
                        runCatching {
                            val cameraProvider = providerFuture.get()
                            if (isDisposed.get()) return@runCatching
                            cameraProviderRef = cameraProvider
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                            analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                val mediaImage = imageProxy.image
                                if (mediaImage != null && !isDisposed.get() && !hasScanned.get()) {
                                    val inputImage = InputImage.fromMediaImage(
                                        mediaImage,
                                        imageProxy.imageInfo.rotationDegrees
                                    )
                                    scanner.process(inputImage)
                                        .addOnSuccessListener { barcodes ->
                                            if (isDisposed.get()) return@addOnSuccessListener
                                            val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                                                ?.rawValue?.trim().orEmpty()
                                            if (raw.isNotEmpty() && hasScanned.compareAndSet(false, true)) {
                                                previewView.post {
                                                    if (!isDisposed.get()) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        currentOnBarcodeScanned(raw)
                                                    }
                                                }
                                            }
                                        }
                                        .addOnCompleteListener {
                                            imageProxy.close()
                                        }
                                } else {
                                    imageProxy.close()
                                }
                            }
                            cameraProvider.unbindAll()
                            boundCamera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )

            // Dark obsidian vignette with clear rounded cutout + active accent brackets & sweep line
            val accentColor = p.acc
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                val frameW = size.width * 0.72f
                val frameH = (frameW * 0.78f).coerceAtMost(size.height * 0.34f)
                val left = (size.width - frameW) / 2f
                val top = (size.height * 0.40f) - (frameH / 2f)
                val cornerPx = 22.dp.toPx()

                // Scrim
                drawRect(color = Color.Black.copy(alpha = 0.62f))

                // Transparent rounded cutout
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(left, top),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )

                // Subtle hairline around cutout
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(left, top),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Animated horizontal scan line
                val lineY = top + (frameH * scanLineFraction)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = 0.92f),
                            accentColor,
                            accentColor.copy(alpha = 0.92f),
                            Color.Transparent
                        ),
                        startX = left + 12.dp.toPx(),
                        endX = left + frameW - 12.dp.toPx()
                    ),
                    start = Offset(left + 12.dp.toPx(), lineY),
                    end = Offset(left + frameW - 12.dp.toPx(), lineY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Four crisp accent corner brackets
                val bracketLen = 28.dp.toPx()
                val strokeW = 3.5.dp.toPx()
                val r = cornerPx
                val bracketStyle = Stroke(width = strokeW, cap = StrokeCap.Round)

                // Top-left
                drawPath(
                    path = Path().apply {
                        moveTo(left, top + bracketLen)
                        lineTo(left, top + r)
                        quadraticTo(left, top, left + r, top)
                        lineTo(left + bracketLen, top)
                    },
                    color = accentColor,
                    style = bracketStyle
                )
                // Top-right
                drawPath(
                    path = Path().apply {
                        moveTo(left + frameW - bracketLen, top)
                        lineTo(left + frameW - r, top)
                        quadraticTo(left + frameW, top, left + frameW, top + r)
                        lineTo(left + frameW, top + bracketLen)
                    },
                    color = accentColor,
                    style = bracketStyle
                )
                // Bottom-left
                drawPath(
                    path = Path().apply {
                        moveTo(left, top + frameH - bracketLen)
                        lineTo(left, top + frameH - r)
                        quadraticTo(left, top + frameH, left + r, top + frameH)
                        lineTo(left + bracketLen, top + frameH)
                    },
                    color = accentColor,
                    style = bracketStyle
                )
                // Bottom-right
                drawPath(
                    path = Path().apply {
                        moveTo(left + frameW - bracketLen, top + frameH)
                        lineTo(left + frameW - r, top + frameH)
                        quadraticTo(left + frameW, top + frameH, left + frameW, top + frameH - r)
                        lineTo(left + frameW, top + frameH - bracketLen)
                    },
                    color = accentColor,
                    style = bracketStyle
                )
            }
        } else {
            // Clean permission fallback inside scanner canvas
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(p.tonal1)
                        .border(1.dp, p.hairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CameraAlt, null, tint = p.acc, modifier = Modifier.size(26.dp))
                }
                Text(
                    text = "Camera Access Needed",
                    fontFamily = NivaFonts.Signature,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                val permanentlyDenied = permissionRequested &&
                    (context as? Activity)?.let { act ->
                        !ActivityCompat.shouldShowRequestPermissionRationale(act, Manifest.permission.CAMERA)
                    } == true
                Text(
                    text = if (permanentlyDenied) {
                        "Allow camera permission in Android Settings to scan barcodes, or enter the code manually below."
                    } else {
                        "Allow camera access to scan packaged food barcodes instantly."
                    },
                    fontFamily = NivaFonts.Manrope,
                    fontSize = 13.5.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                NivaChip(
                    active = true,
                    onClick = {
                        if (permanentlyDenied) {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        } else {
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.height(40.dp)
                ) {
                    Text(
                        text = if (permanentlyDenied) "Open Settings" else "Allow Camera",
                        fontFamily = NivaFonts.Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = p.accInk,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            }
        }

        // Floating Top Bar: Back + Title + Torch toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(20.dp))
            }

            Text(
                text = "Scan Barcode",
                fontFamily = NivaFonts.Manrope,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = Color.White
            )

            val hasFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true
            val torchEnabled = hasCameraPermission && hasFlash
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            torchOn && torchEnabled -> p.acc
                            !torchEnabled -> Color.Black.copy(alpha = 0.28f)
                            else -> Color.Black.copy(alpha = 0.56f)
                        }
                    )
                    .border(
                        1.dp,
                        when {
                            torchOn && torchEnabled -> p.acc
                            !torchEnabled -> Color.White.copy(alpha = 0.08f)
                            else -> Color.White.copy(alpha = 0.14f)
                        },
                        CircleShape
                    )
                    .clickable(enabled = torchEnabled) {
                        val cam = boundCamera ?: return@clickable
                        val next = !torchOn
                        torchOn = next
                        val future = runCatching { cam.cameraControl.enableTorch(next) }.getOrNull()
                        if (future == null) {
                            torchOn = !next
                        } else {
                            future.addListener({
                                runCatching { future.get() }.onFailure {
                                    if (!isDisposed.get()) torchOn = !next
                                }
                            }, ContextCompat.getMainExecutor(context))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (torchOn && torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    contentDescription = "Toggle flashlight",
                    tint = when {
                        torchOn && torchEnabled -> p.accInk
                        !torchEnabled -> Color.White.copy(alpha = 0.35f)
                        else -> Color.White
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Floating Bottom Island Card with direct inline manual barcode editing
        var manualInputMode by remember { mutableStateOf(false) }
        var manualCode by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }

        BackHandler(enabled = manualInputMode) {
            manualInputMode = false
        }

        LaunchedEffect(manualInputMode) {
            if (manualInputMode) {
                runCatching { focusRequester.requestFocus() }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(p.tonal1.copy(alpha = 0.96f))
                .border(1.dp, p.hairline, RoundedCornerShape(28.dp))
                .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!manualInputMode) {
                Text(
                    text = "Point at any packaged food barcode",
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = p.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Powered by Open Food Facts (2.8M+ items)",
                    fontFamily = NivaFonts.Manrope,
                    fontSize = 12.5.sp,
                    color = p.inkSub,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
            }

            AnimatedContent(
                targetState = manualInputMode,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
                label = "manualBarcodeMorph"
            ) { editing ->
                if (!editing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(50))
                            .background(p.tonal2)
                            .border(0.75.dp, p.hairline, RoundedCornerShape(50))
                            .clickable { manualInputMode = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Enter Barcode Manually",
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = p.ink
                        )
                    }
                } else {
                    val canLookup = manualCode.length >= 6
                    fun submitManual() {
                        if (manualCode.length >= 6 && hasScanned.compareAndSet(false, true)) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnBarcodeScanned(manualCode)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(50))
                                .background(p.tonal2)
                                .border(1.dp, p.acc.copy(alpha = 0.85f), RoundedCornerShape(50))
                                .padding(start = 16.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (manualCode.isEmpty()) {
                                    Text(
                                        text = "EAN / UPC digits…",
                                        fontFamily = NivaFonts.Manrope,
                                        fontSize = 14.sp,
                                        color = p.inkDim
                                    )
                                }
                                BasicTextField(
                                    value = manualCode,
                                    onValueChange = { manualCode = it.filter { ch -> ch.isDigit() }.take(18) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Search
                                    ),
                                    keyboardActions = KeyboardActions(onSearch = { submitManual() }),
                                    cursorBrush = SolidColor(p.acc),
                                    textStyle = TextStyle(
                                        fontFamily = NivaFonts.Mono,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp,
                                        letterSpacing = (-0.3).sp,
                                        color = p.ink
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        manualCode = ""
                                        manualInputMode = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Close, "Cancel", tint = p.inkSub, modifier = Modifier.size(17.dp))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .height(46.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (canLookup) p.acc else p.tonal2)
                                .border(
                                    width = if (canLookup) 0.dp else 0.75.dp,
                                    color = if (canLookup) Color.Transparent else p.hairline,
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable(enabled = canLookup) { submitManual() }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Look up",
                                fontFamily = NivaFonts.Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (canLookup) p.accInk else p.inkDim
                            )
                        }
                    }
                }
            }
        }
    }
}
