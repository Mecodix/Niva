package com.niva.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.niva.R

@Immutable
data class NivaPalette(
    val isDark: Boolean,
    val bg: Color,
    val tonal1: Color,
    val tonal2: Color,
    val tonalHover: Color,
    val hairline: Color,
    val ink: Color,
    val inkSub: Color,
    val inkDim: Color,
    val track: Color,
    val sep: Color,
    val acc: Color,
    val accBg: Color,
    val accInk: Color,
    val good: Color,
    val warn: Color,
    val danger: Color,
    val mProt: Color,
    val mCarb: Color,
    val mFat: Color
)

/**
 * Tightened, Calm Editorial Color System:
 * - Rich Spice Accent reserved strictly for actions & active focus
 * - Soft, slightly desaturated macro tones (Sage-Jade, Slate-Periwinkle, Warm Clay) so nothing shouts
 */
fun buildNivaPalette(mode: String, accent: String): NivaPalette {
    val isLight = mode == "light"
    val accPair: Triple<Color, Color, Color> = if (isLight) {
        when (accent) {
            "cardamom" -> Triple(Color(0xFF1F8255), Color(0x1A1F8255), Color.White)
            "terracotta" -> Triple(Color(0xFFC4462B), Color(0x1AC4462B), Color.White)
            "jamun" -> Triple(Color(0xFF4757BF), Color(0x1A4757BF), Color.White)
            else -> Triple(Color(0xFFBE7710), Color(0x1ABE7710), Color.White)
        }
    } else {
        when (accent) {
            "cardamom" -> Triple(Color(0xFF4CD295), Color(0x1E4CD295), Color(0xFF061B11))
            "terracotta" -> Triple(Color(0xFFF07156), Color(0x1EF07156), Color(0xFF1F0905))
            "jamun" -> Triple(Color(0xFF8B9AF8), Color(0x1E8B9AF8), Color(0xFF0A0E24))
            else -> Triple(Color(0xFFF2B142), Color(0x1EF2B142), Color(0xFF1A1102))
        }
    }

    return when (mode) {
        "oled" -> NivaPalette(
            isDark = true, bg = Color(0xFF000000), tonal1 = Color(0xFF100F0E), tonal2 = Color(0xFF1A1816),
            tonalHover = Color(0xFF24211E), hairline = Color(0x1CFFFFFF),
            ink = Color(0xFFFCF9F4), inkSub = Color(0xFFE0DAD1), inkDim = Color(0xFFACA59A),
            track = Color(0x1BFFFFFF), sep = Color(0x15FFFFFF),
            acc = accPair.first, accBg = accPair.second, accInk = accPair.third,
            good = Color(0xFF5FB88A), warn = Color(0xFFD9A24E), danger = Color(0xFFE5645C),
            // Harmonized desaturated macro tones (never competing with CTA accent)
            mProt = Color(0xFF6BAE8C), mCarb = Color(0xFF8794C8), mFat = Color(0xFFC7886F)
        )
        "dusk" -> NivaPalette(
            isDark = true, bg = Color(0xFF131416), tonal1 = Color(0xFF1B1D21), tonal2 = Color(0xFF24272D),
            tonalHover = Color(0xFF2D3138), hairline = Color(0xFF2B2E35),
            ink = Color(0xFFE8E6E1), inkSub = Color(0xFFB8B7B2), inkDim = Color(0xFF84858A),
            track = Color(0xFF262930), sep = Color(0xFF22252B),
            acc = accPair.first, accBg = accPair.second, accInk = accPair.third,
            good = Color(0xFF63BD91), warn = Color(0xFFDAA856), danger = Color(0xFFE36B64),
            mProt = Color(0xFF6DB090), mCarb = Color(0xFF8B99CE), mFat = Color(0xFFC88B73)
        )
        "light" -> NivaPalette(
            isDark = false, bg = Color(0xFFF4EFE6), tonal1 = Color(0xFFFFFDFA), tonal2 = Color(0xFFEBE4D7),
            tonalHover = Color(0xFFE1D8C8), hairline = Color(0x131A1511),
            ink = Color(0xFF161310), inkSub = Color(0xFF3F3831), inkDim = Color(0xFF635B53),
            track = Color(0x12161310), sep = Color(0x0A161310),
            acc = accPair.first, accBg = accPair.second, accInk = accPair.third,
            good = Color(0xFF287D55), warn = Color(0xFFB57214), danger = Color(0xFFC93E36),
            mProt = Color(0xFF3A8261), mCarb = Color(0xFF5968A8), mFat = Color(0xFFA8654C)
        )
        else -> NivaPalette(
            isDark = true, bg = Color(0xFF0C0C0B), tonal1 = Color(0xFF161514), tonal2 = Color(0xFF201E1C),
            tonalHover = Color(0xFF2A2825), hairline = Color(0xFF262421),
            ink = Color(0xFFFBF8F3), inkSub = Color(0xFFD9D3C9), inkDim = Color(0xFF9C958B),
            track = Color(0xFF22201E), sep = Color(0xFF1F1D1B),
            acc = accPair.first, accBg = accPair.second, accInk = accPair.third,
            good = Color(0xFF5FB88A), warn = Color(0xFFD9A24E), danger = Color(0xFFE5645C),
            mProt = Color(0xFF6BAE8C), mCarb = Color(0xFF8794C8), mFat = Color(0xFFC7886F)
        )
    }
}

/** Global high-craft deceleration curve used consistently across all transitions in Niva. */
val NivaEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Crisp editorial tactile press feedback (iOS / Things 3 / Linear style):
 * Gently dims opacity (1f -> 0.62f) and depresses scale (1f -> 0.985f) while pressed,
 * with zero grey boxes, zero rectangles, and zero foggy clouds on OLED or Linen backgrounds.
 */
private object NivaTactileIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        NivaTactileNode(interactionSource)

    override fun hashCode(): Int = 1097
    override fun equals(other: Any?): Boolean = other === this
}

private class NivaTactileNode(
    private val interactionSource: InteractionSource
) : Modifier.Node(), DrawModifierNode {

    private val alphaAnim = Animatable(1f)
    private val scaleAnim = Animatable(1f)
    private val layerPaint = Paint()
    private var animJob: Job? = null

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        animJob?.cancel()
                        animJob = coroutineScope.launch {
                            launch {
                                alphaAnim.animateTo(
                                    targetValue = 0.62f,
                                    animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing)
                                )
                            }
                            scaleAnim.animateTo(
                                targetValue = 0.985f,
                                animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing)
                            )
                        }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        animJob?.cancel()
                        animJob = coroutineScope.launch {
                            launch {
                                alphaAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 180, easing = NivaEasing)
                                )
                            }
                            scaleAnim.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                            )
                        }
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val a = alphaAnim.value
        val s = scaleAnim.value
        if (a >= 0.999f && s >= 0.999f) {
            drawContent()
            return
        }
        layerPaint.alpha = a.coerceIn(0f, 1f)
        val canvas = drawContext.canvas
        canvas.saveLayer(size.toRect(), layerPaint)
        try {
            scale(scale = s, pivot = center) {
                this@draw.drawContent()
            }
        } finally {
            canvas.restore()
        }
    }
}

val LocalNivaPalette = compositionLocalOf { buildNivaPalette("dimmed", "saffron") }

@OptIn(ExperimentalTextApi::class)
object NivaFonts {
    val Signature = FontFamily(
        Font(
            resId = R.font.newsreader_var,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(400),
                FontVariation.Setting("opsz", 24f)
            )
        ),
        Font(
            resId = R.font.newsreader_var,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(500),
                FontVariation.Setting("opsz", 36f)
            )
        ),
        Font(
            resId = R.font.newsreader_var,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(600),
                FontVariation.Setting("opsz", 36f)
            )
        ),
        Font(
            resId = R.font.newsreader_var,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(700),
                FontVariation.Setting("opsz", 48f)
            )
        )
    )

    val Manrope = FontFamily(
        Font(resId = R.font.inter_var, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400), FontVariation.Setting("opsz", 14f))),
        Font(resId = R.font.inter_var, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500), FontVariation.Setting("opsz", 14f))),
        Font(resId = R.font.inter_var, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600), FontVariation.Setting("opsz", 14f))),
        Font(resId = R.font.inter_var, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700), FontVariation.Setting("opsz", 14f))),
        Font(resId = R.font.inter_var, weight = FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800), FontVariation.Setting("opsz", 14f)))
    )

    val Mono = FontFamily(
        Font(resId = R.font.jetbrains_mono_var, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(resId = R.font.jetbrains_mono_var, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(resId = R.font.jetbrains_mono_var, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(resId = R.font.jetbrains_mono_var, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
    )
}

private val NivaTypography = Typography(
    displayLarge = TextStyle(fontFamily = NivaFonts.Signature, fontWeight = FontWeight.SemiBold),
    headlineMedium = TextStyle(fontFamily = NivaFonts.Signature, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontFamily = NivaFonts.Manrope, fontWeight = FontWeight.SemiBold)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NivaTheme(
    mode: String = "dimmed",
    accent: String = "saffron",
    content: @Composable () -> Unit
) {
    val palette = remember(mode, accent) { buildNivaPalette(mode, accent) }
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.acc, onPrimary = palette.accInk,
            background = palette.bg, onBackground = palette.ink,
            surface = palette.tonal1, onSurface = palette.ink
        )
    } else {
        lightColorScheme(
            primary = palette.acc, onPrimary = palette.accInk,
            background = palette.bg, onBackground = palette.ink,
            surface = palette.tonal1, onSurface = palette.ink
        )
    }
    val rippleConfig = remember(palette.isDark, palette.ink) {
        RippleConfiguration(
            color = palette.ink,
            rippleAlpha = if (palette.isDark) {
                RippleAlpha(draggedAlpha = 0.12f, focusedAlpha = 0.09f, hoveredAlpha = 0.06f, pressedAlpha = 0.10f)
            } else {
                RippleAlpha(draggedAlpha = 0.08f, focusedAlpha = 0.06f, hoveredAlpha = 0.04f, pressedAlpha = 0.07f)
            }
        )
    }
    CompositionLocalProvider(
        LocalNivaPalette provides palette,
        LocalRippleConfiguration provides rippleConfig
    ) {
        MaterialTheme(colorScheme = colorScheme, typography = NivaTypography) {
            CompositionLocalProvider(LocalIndication provides NivaTactileIndication) {
                content()
            }
        }
    }
}

@Composable
fun DotGridBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = LocalNivaPalette.current
    Box(modifier = modifier.fillMaxSize().background(p.bg), content = content)
}

@Composable
fun NivaSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    backgroundColor: Color = LocalNivaPalette.current.tonal1,
    borderColor: Color = LocalNivaPalette.current.hairline,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.986f else 1f,
        animationSpec = spring<Float>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "surfScale"
    )
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(backgroundColor)
            .border(0.75.dp, borderColor, shape)
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier
            ),
        content = content
    )
}

@Composable
fun NivaChip(
    modifier: Modifier = Modifier,
    active: Boolean = false,
    backgroundColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalNivaPalette.current
    val shape = RoundedCornerShape(10.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.95f else 1f,
        animationSpec = spring<Float>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "chipScale"
    )
    val bg = backgroundColor ?: if (active) p.acc else p.tonal2
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(bg)
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun NivaEmblem(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val p = LocalNivaPalette.current
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(30.dp)) {
            val sx = size.width / 32f
            val sy = size.height / 32f
            val steamStroke = Stroke(width = 1.7f * sx, cap = StrokeCap.Round)
            listOf(12f to 9.5f, 16f to 8.2f, 20f to 9.5f).forEach { (x, y) ->
                val path = Path().apply {
                    moveTo(x * sx, y * sy)
                    cubicTo(x * sx, (y - 1.3f) * sy, (x + 1f) * sx, (y - 1.7f) * sy, (x + 1f) * sx, (y - 3f) * sy)
                }
                drawPath(path, p.acc, style = steamStroke)
            }
            val bowl = Path().apply {
                moveTo(5f * sx, 14f * sy)
                lineTo(27f * sx, 14f * sy)
                cubicTo(27f * sx, 21f * sy, 22f * sx, 25.5f * sy, 16f * sx, 25.5f * sy)
                cubicTo(10f * sx, 25.5f * sy, 5f * sx, 21f * sy, 5f * sx, 14f * sy)
                close()
            }
            drawPath(bowl, p.ink, style = Stroke(width = 1.9f * sx, join = StrokeJoin.Round))
            drawLine(p.ink, Offset(11.5f * sx, 25.5f * sy), Offset(20.5f * sx, 25.5f * sy), 1.9f * sx, StrokeCap.Round)
        }
    }
}

/**
 * Functional Signature Steaming Niva Bowl Arc:
 * - Physically fills up toward daily calorie target (`fillFraction` 0f..1f)
 * - Three delicate steam wisps subtly breathe & rise when goalReached is true (calm, tactile, never flashy)
 */
@Composable
fun NivaBowlArc(
    protPct: Int,
    carbPct: Int,
    fatPct: Int,
    hasData: Boolean,
    fillFraction: Float = 1f,
    goalReached: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = LocalNivaPalette.current
    val spec = remember { spring<Float>(dampingRatio = 0.78f, stiffness = 220f) }
    val clampedFill = fillFraction.coerceIn(0f, 1f)
    val totalSweep = if (hasData) 180f * clampedFill else 0f

    val animP: Float by animateFloatAsState(protPct / 100f * totalSweep, spec, label = "arcP")
    val animC: Float by animateFloatAsState(carbPct / 100f * totalSweep, spec, label = "arcC")
    val animF: Float by animateFloatAsState(fatPct / 100f * totalSweep, spec, label = "arcF")

    // Unconditional infinite transition + smooth goalReached blend (zero pop on threshold crossing)
    val goalBlend by animateFloatAsState(
        targetValue = if (goalReached) 1f else 0f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "steamGoalBlend"
    )
    val infinite = rememberInfiniteTransition(label = "steamBreath")
    val rawPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "steamPhase"
    )
    val steamPhase = rawPhase * goalBlend
    val steamAlpha = 0.42f + (0.13f + 0.40f * rawPhase) * goalBlend
    val steamLift = steamPhase * 2.0f

    Canvas(modifier = modifier.size(width = 88.dp, height = 52.dp)) {
        val sx = size.width / 84f
        val sy = size.height / 50f
        val steamStroke = Stroke(width = (1.45f + 0.25f * goalBlend) * sx, cap = StrokeCap.Round)
        val steamColor = androidx.compose.ui.graphics.lerp(p.inkSub, p.acc, goalBlend).copy(alpha = steamAlpha)

        listOf(33f to 9.5f, 42f to 7.6f, 51f to 9.5f).forEachIndexed { idx, (x, baseY) ->
            val y = baseY - (if (idx == 1) steamLift * 1.25f else steamLift)
            val path = Path().apply {
                moveTo(x * sx, y * sy)
                cubicTo(x * sx, (y - 1.7f) * sy, (x + 1.4f) * sx, (y - 2.2f) * sy, (x + 1.4f) * sx, (y - 4.2f) * sy)
            }
            drawPath(path, steamColor, style = steamStroke)
        }
        drawLine(p.hairline, Offset(8f * sx, 15f * sy), Offset(76f * sx, 15f * sy), 1.3f * sx, StrokeCap.Round)

        val arcTopLeft = Offset(12f * sx, (15f - 30f) * sy)
        val arcSize = Size(60f * sx, 60f * sy)
        val sw = 6.5f * sx
        drawArc(p.track, 180f, -180f, false, arcTopLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))

        if (hasData && totalSweep > 1f) {
            var cur = 180f
            val segs: List<Pair<Color, Float>> = listOf(
                Pair(p.mProt, animP),
                Pair(p.mCarb, animC),
                Pair(p.mFat, animF)
            )
            for (seg in segs) {
                val segColor: Color = seg.first
                val segSweep: Float = seg.second
                if (segSweep > 1f) {
                    drawArc(segColor, cur, -(segSweep - 1.2f).coerceAtLeast(0.5f), false, arcTopLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Butt))
                    cur -= segSweep
                }
            }
        }
        drawLine(p.inkDim.copy(alpha = 0.5f), Offset(33f * sx, 48f * sy), Offset(51f * sx, 48f * sy), 1.5f * sx, StrokeCap.Round)
    }
}

/**
 * Universal FoodMetaText Standard:
 * - Clean 12.dp horizontal spacing between metadata chunks (e.g., "262 kcal"   "41.2g P")
 * - Zero decorative middle dots or noisy category tags
 * - 13.sp · FontWeight.Medium · tabular numerals ("tnum") · Warm Muted Stone (#9C968E)
 */
@Composable
fun FoodMetaText(
    items: List<String>,
    modifier: Modifier = Modifier,
    color: Color? = null,
    fontSize: TextUnit = 13.5.sp,
    spacing: Dp = 12.dp
) {
    val p = LocalNivaPalette.current
    val resolvedColor = color ?: if (p.isDark) Color(0xFFB5AEA3) else p.inkSub
    val clean = items.filter { it.isNotBlank() }
    if (clean.isEmpty()) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        clean.forEach { chunk ->
            Text(
                text = chunk,
                style = TextStyle(
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = fontSize,
                    fontFeatureSettings = "tnum",
                    color = resolvedColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Luxury 20dp feathered top scroll fade — softly dissolves scrolling content
 * into the unified #0F0F0E canvas below sticky headers (zero harsh edge clipping).
 */
@Composable
fun TopScrollFade(
    modifier: Modifier = Modifier,
    height: Dp = 32.dp,
    visible: Boolean = true
) {
    val fadeAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "topScrollFadeAlpha"
    )
    if (fadeAlpha <= 0.01f) return
    val p = LocalNivaPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer { alpha = fadeAlpha }
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to p.bg,
                        0.45f to p.bg,
                        0.78f to p.bg.copy(alpha = 0.55f),
                        1.0f to Color.Transparent
                    )
                )
            )
    )
}

/**
 * Per-digit directional rolling odometer (iOS numericText feel):
 * - Rolls only changed digits once vertically (36% height + fade) instead of flashing 40 intermediate frames
 * - SizeTransform(clip = false) guarantees zero rectangular clipping edge on wide/curved glyphs
 */
@Composable
fun RollingNumberText(
    text: String,
    numericValue: Double,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    var lastValue by remember { mutableStateOf(numericValue) }
    val increasing = numericValue >= lastValue
    SideEffect { lastValue = numericValue }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        for (i in text.indices) {
            val ch = text[i]
            val slotKey = text.length - 1 - i
            key(slotKey) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        val dir = if (increasing) 1 else -1
                        (slideInVertically(tween(190, easing = NivaEasing)) { (it * 0.36f * dir).toInt() } +
                            fadeIn(tween(150))) togetherWith
                            (slideOutVertically(tween(150, easing = NivaEasing)) { -(it * 0.36f * dir).toInt() } +
                                fadeOut(tween(110))) using
                            SizeTransform(clip = false)
                    },
                    label = "rollChar_$slotKey"
                ) { targetChar ->
                    Text(
                        text = targetChar.toString(),
                        style = style,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/** Sleek, border-crisp confirmation dialog unified across Niva (replaces clunky default Material AlertDialogs). */
@Composable
fun NivaConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String = "Cancel",
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalNivaPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            shape = RoundedCornerShape(20.dp),
            color = p.tonal1,
            tonalElevation = 0.dp,
            shadowElevation = if (p.isDark) 18.dp else 6.dp,
            border = BorderStroke(0.75.dp, p.hairline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    color = p.ink
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    fontFamily = NivaFonts.Manrope,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = p.inkSub
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.tonal2)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dismissLabel,
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = p.inkSub
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (destructive) p.danger.copy(alpha = 0.14f) else p.acc)
                            .then(
                                if (destructive) Modifier.border(0.75.dp, p.danger.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                else Modifier
                            )
                            .clickable(onClick = onConfirm),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = confirmLabel,
                            fontFamily = NivaFonts.Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = if (destructive) p.danger else p.accInk
                        )
                    }
                }
            }
        }
    }
}

/** Sleek custom-content dialog matching NivaConfirmDialog (replaces raw Material AlertDialogs). */
@Composable
fun NivaDialog(
    title: String,
    subtitle: String? = null,
    confirmLabel: String? = null,
    confirmEnabled: Boolean = true,
    dismissLabel: String? = "Cancel",
    onConfirm: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalNivaPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = p.tonal1,
            tonalElevation = 0.dp,
            shadowElevation = if (p.isDark) 18.dp else 6.dp,
            border = BorderStroke(0.75.dp, p.hairline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = NivaFonts.Signature,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    color = p.ink
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        fontFamily = NivaFonts.Manrope,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = p.inkDim
                    )
                }
                Spacer(Modifier.height(14.dp))
                content()
                if (dismissLabel != null || (confirmLabel != null && onConfirm != null)) {
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (dismissLabel != null) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(p.tonal2)
                                    .clickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dismissLabel,
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = p.inkSub
                                )
                            }
                        }
                        if (confirmLabel != null && onConfirm != null) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (confirmEnabled) p.acc else p.tonal2)
                                    .then(if (confirmEnabled) Modifier.clickable(onClick = onConfirm) else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = confirmLabel,
                                    fontFamily = NivaFonts.Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = if (confirmEnabled) p.accInk else p.inkDim
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
