package com.astrochat.ui.reportchip

/*
 * Report chip for the Today header (AstroChat).
 *
 * Closed: 34 dp round icon button (white, 1 dp Gray/300), like Chat.
 * Open:   grows to the LEFT into a cream pill that says "Report Ready", with a
 *         book hop, a 6-piece sparkle burst, a shine sweep and a soft glow,
 *         holds, then closes back to the icon.
 *
 * Figma spec: Hackfest 2026 › "🔖 Report chip · dev handover (22 Dec)".
 * All timings below match the spec's motion timeline (times are from the
 * moment the chip starts opening, i.e. 2 s after Today loads).
 *
 * Only depends on Compose UI + Foundation (no Material).
 */

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.tan

// ─────────────────────────── Tokens ───────────────────────────

object ReportChipTokens {
    val Gray300 = Color(0xFFD0D5DD)          // closed border (same as Chat / Wallet)
    val OpenTop = Color(0xFFFFFCF5)          // open fill gradient, top
    val OpenBottom = Color(0xFFF3ECE1)       // open fill gradient, bottom
    val OpenBorder = Color(0xFFEAE1D4)
    val Bevel = Color(0xFF8C7354)            // inner bottom shade + drop shadow
    val Label = Color(0xFFBC3606)            // Brand 700
    val Star = Color(0xFFC9A86A)
    val Dot = Color(0xFFE3C98F)
    val GlowRing = Color(0xFFE9C478)
    val ShineGold = Color(0xFFECC476)
    val RedDot = Color(0xFFB42318)

    val Height = 34.dp
    val Icon = 22.dp
    val PadClosed = 5.dp
    val PadStartOpen = 12.dp
    val PadEnd = 5.dp
    val LabelGap = 7.dp
    val LabelSlide = 10.dp
    val GreetingShift = 8.dp

    /** Pass your app's Inter family here (Inter Semi Bold 12). */
    val LabelStyle = TextStyle(color = Label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
}

/** Timeline (ms). t = 0 is the moment the chip starts to open. */
object ReportChipTiming {
    const val DELAY_AFTER_TODAY_LOADS = 2000L
    const val OPEN = 700
    const val FILL_FADE = 500
    const val GREETING_FADE = 450
    const val LABEL_FADE = 450
    const val LABEL_FADE_DELAY = 80
    const val LABEL_SLIDE = 800
    const val LABEL_SLIDE_DELAY = 40
    const val HOP = 820
    const val HOP_DELAY = 60
    const val RING = 700
    const val RING_DELAY = 120
    const val SPARK = 760
    const val SPARK_DELAY = 140
    const val SPARK_STAGGER = 50
    const val SHINE_AT = 720L
    const val SHINE = 760
    const val SHINE_SECOND_DELAY = 110
    const val GLOW = 900
    const val TWINKLE_AT = 1100L
    const val TWINKLE = 1200
    const val TWINKLE_STAGGER = 600L
    const val SPARKLES_OUT_AT = 2900L      // 4.9 s on the page clock
    const val SPARKLES_OUT = 380
    const val CLOSE_AT = 3200L             // 5.2 s on the page clock
    const val CLOSE = 600
    const val CLOSE_FILL = 500
    const val CLOSE_FILL_DELAY = 100
    const val CLOSE_LABEL_FADE = 350
    const val GREETING_BACK = 500
    const val GREETING_BACK_DELAY = 150
    const val CLOSE_TAIL = 800L
    const val REDUCED_FADE = 200
    const val REDUCED_HOLD = 3000L
}

private val EaseOutSmooth = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)     // open
private val EaseStandard = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)        // fades
private val EaseInOutClose = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)    // close
private val EaseIn = CubicBezierEasing(0.4f, 0f, 1f, 1f)
private val EaseSpark = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val EaseShine = CubicBezierEasing(0.45f, 0.05f, 0.25f, 1f)
private val EaseSine = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)
private val HopEase1 = CubicBezierEasing(0.33f, 0f, 0.2f, 1f)
private val HopEase2 = CubicBezierEasing(0.4f, 0f, 0.3f, 1f)
private val HopEase3 = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/** Sparkles: offset from icon centre (dp), size (dp), star or dot, end rotation (deg, clockwise). */
private data class Spark(val dx: Float, val dy: Float, val size: Float, val star: Boolean, val rot: Float)

private val SPARKS = listOf(
    Spark(-15f, -15f, 9f, true, 20f),     // twinkles
    Spark(3f, -21f, 6f, true, -15f),
    Spark(-26f, -3f, 3f, false, 0f),
    Spark(-5f, -25f, 2.5f, false, 0f),
    Spark(19f, 3f, 6f, true, 30f),        // twinkles
    Spark(22f, -16f, 2.5f, false, 0f),
)
private val TWINKLERS = intArrayOf(0, 4)

// ─────────────────────────── State ───────────────────────────

@Stable
class ReportChipState internal constructor(private val reducedMotion: Boolean) {
    internal val open = Animatable(0f)          // fill, border, bevel (0 closed → 1 open)
    internal val label = Animatable(0f)         // label width fraction
    internal val labelAlpha = Animatable(0f)
    internal val labelSlide = Animatable(1f)    // 1 = 10 dp to the right, 0 = in place
    internal val pad = Animatable(0f)           // padding + label gap
    internal val hop = Animatable(0f)           // book hop progress (linear, keyframed in draw)
    internal val ring = Animatable(0f)
    internal val sparks = List(SPARKS.size) { Animatable(0f) }
    internal val twinkle = List(TWINKLERS.size) { Animatable(0f) }
    internal val sparklesOut = Animatable(0f)
    internal val shine1 = Animatable(0f)
    internal val shine2 = Animatable(0f)
    internal val glow = Animatable(0f)

    /** Read these in the header to fade "Namaste / Name" in step with the chip. */
    val greetingAlpha = Animatable(1f)
    val greetingShift = Animatable(0f)          // 0 → 1 = 0 → −8 dp

    var isPlaying by mutableStateOf(false)
        private set

    private suspend fun snapClosed() {
        listOf(open, label, labelAlpha, pad, hop, ring, sparklesOut, shine1, shine2, glow, greetingShift)
            .forEach { it.snapTo(0f) }
        sparks.forEach { it.snapTo(0f) }
        twinkle.forEach { it.snapTo(0f) }
        labelSlide.snapTo(1f)
        greetingAlpha.snapTo(1f)
    }

    /**
     * Plays one open → hold → close cycle. Call once per app visit while a report is ready,
     * after [ReportChipTiming.DELAY_AFTER_TODAY_LOADS].
     *
     * @param showLabel false = not enough room in the header (RC.2b): the chip does not grow;
     * only the hop, sparkles and shine play on the icon and the greeting stays.
     */
    suspend fun play(showLabel: Boolean) = coroutineScope {
        snapClosed()
        isPlaying = true
        try {
            if (reducedMotion) {
                playReduced(showLabel)
                return@coroutineScope
            }
            val t = ReportChipTiming

            // ── open (t = 0)
            launch { open.animateTo(1f, tween(t.FILL_FADE, easing = EaseStandard)) }
            if (showLabel) {
                launch { label.animateTo(1f, tween(t.OPEN, easing = EaseOutSmooth)) }
                launch { pad.animateTo(1f, tween(t.OPEN, easing = EaseOutSmooth)) }
                launch { labelAlpha.animateTo(1f, tween(t.LABEL_FADE, t.LABEL_FADE_DELAY, EaseStandard)) }
                launch { labelSlide.animateTo(0f, tween(t.LABEL_SLIDE, t.LABEL_SLIDE_DELAY, EaseOutSmooth)) }
                launch { greetingAlpha.animateTo(0f, tween(t.GREETING_FADE, easing = EaseStandard)) }
                launch { greetingShift.animateTo(1f, tween(t.OPEN, easing = EaseOutSmooth)) }
            }
            launch { hop.animateTo(1f, tween(t.HOP, t.HOP_DELAY, LinearEasing)) }
            launch { ring.animateTo(1f, tween(t.RING, t.RING_DELAY, EaseOutSmooth)) }
            sparks.forEachIndexed { i, a ->
                launch { a.animateTo(1f, tween(t.SPARK, t.SPARK_DELAY + i * t.SPARK_STAGGER, EaseSpark)) }
            }
            // ── shine + glow, after the chip has finished growing
            launch {
                delay(t.SHINE_AT)
                launch { shine1.animateTo(1f, tween(t.SHINE, easing = EaseShine)) }
                launch { shine2.animateTo(1f, tween(t.SHINE, t.SHINE_SECOND_DELAY, EaseShine)) }
                glow.animateTo(1f, tween(t.GLOW, easing = LinearEasing))
            }
            // ── twinkle (2 larger stars only), runs until the sparkles fade
            val twinkleJob = launch {
                delay(t.TWINKLE_AT)
                twinkle.forEachIndexed { i, a ->
                    launch {
                        delay(i * t.TWINKLE_STAGGER)
                        a.animateTo(1f, infiniteRepeatable(tween(t.TWINKLE, easing = EaseSine), RepeatMode.Reverse))
                    }
                }
            }

            // ── sparkles out (fade + shrink together, twinkle keeps running → no jump)
            delay(t.SPARKLES_OUT_AT)
            launch { sparklesOut.animateTo(1f, tween(t.SPARKLES_OUT, easing = EaseIn)) }

            // ── close
            delay(t.CLOSE_AT - t.SPARKLES_OUT_AT)
            launch { label.animateTo(0f, tween(t.CLOSE, easing = EaseInOutClose)) }
            launch { pad.animateTo(0f, tween(t.CLOSE, easing = EaseInOutClose)) }
            launch { labelAlpha.animateTo(0f, tween(t.CLOSE_LABEL_FADE, easing = EaseIn)) }
            launch { labelSlide.animateTo(1f, tween(t.CLOSE, easing = EaseInOutClose)) }
            launch { open.animateTo(0f, tween(t.CLOSE_FILL, t.CLOSE_FILL_DELAY, EaseStandard)) }
            launch { greetingAlpha.animateTo(1f, tween(t.GREETING_BACK, t.GREETING_BACK_DELAY, EaseStandard)) }
            launch { greetingShift.animateTo(0f, tween(t.CLOSE, t.CLOSE_FILL_DELAY, EaseOutSmooth)) }
            delay(t.CLOSE_TAIL)
            twinkleJob.cancel()
        } finally {
            isPlaying = false
        }
    }

    /** Animations off / remove animations: no hop, burst or shine. Cross-fade only. */
    private suspend fun playReduced(showLabel: Boolean) = coroutineScope {
        val d = ReportChipTiming.REDUCED_FADE
        launch { open.animateTo(1f, tween(d)) }
        if (showLabel) {
            labelSlide.snapTo(0f)
            launch { label.animateTo(1f, tween(d)) }
            launch { pad.animateTo(1f, tween(d)) }
            launch { labelAlpha.animateTo(1f, tween(d)) }
            launch { greetingAlpha.animateTo(0f, tween(d)) }
        }
        delay(ReportChipTiming.REDUCED_HOLD)
        launch { open.animateTo(0f, tween(d)) }
        launch { label.animateTo(0f, tween(d)) }
        launch { pad.animateTo(0f, tween(d)) }
        launch { labelAlpha.animateTo(0f, tween(d)) }
        launch { greetingAlpha.animateTo(1f, tween(d)) }
    }
}

@Composable
fun rememberReportChipState(): ReportChipState {
    val context = LocalContext.current
    return remember {
        val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        ReportChipState(reducedMotion = scale == 0f)
    }
}

// ─────────────────────────── UI ───────────────────────────

/**
 * @param bookIcon the Figma book icon (res/drawable/ic_report_book.xml).
 * @param label "Report Ready" from strings.xml (follows app language; width is measured).
 * @param showDot red dot on the icon (Figma "Counter").
 * @param onClick open or closed → My Reports.
 */
@Composable
fun ReportChip(
    state: ReportChipState,
    bookIcon: Painter,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDot: Boolean = true,
    contentDescription: String = "My Reports",
    labelStyle: TextStyle = ReportChipTokens.LabelStyle,
) {
    val tk = ReportChipTokens
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(tk.Height)
            .drawBehind { drawChipBackground(state) }
            .drawWithContent {
                drawContent()
                drawShine(state)
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription }
            // animated padding, read in the layout phase only (no recomposition per frame)
            .layout { measurable, constraints ->
                val start = lerp(tk.PadClosed.toPx(), tk.PadStartOpen.toPx(), state.pad.value).roundToInt()
                val end = tk.PadEnd.roundToPx()
                val p = measurable.measure(constraints.offset(-(start + end), 0))
                layout(p.width + start + end, p.height) { p.placeRelative(start, 0) }
            },
    ) {
        // Label: revealed from the icon side; the text never moves with the width.
        Layout(
            content = {
                BasicText(
                    text = label,
                    style = labelStyle,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.graphicsLayer {
                        translationX = ReportChipTokens.LabelSlide.toPx() * state.labelSlide.value
                    },
                )
            },
            modifier = Modifier
                .clipToBounds()
                .graphicsLayer { alpha = state.labelAlpha.value },
        ) { measurables, constraints ->
            val p = measurables.first().measure(Constraints())
            val w = (p.width * state.label.value).roundToInt().coerceAtMost(constraints.maxWidth)
            layout(w, p.height) { p.placeRelative(w - p.width, 0) }
        }
        // Gap between label and icon (0 → 7 dp)
        Box(Modifier.layout { m, c ->
            val w = (tk.LabelGap.toPx() * state.pad.value).roundToInt()
            val p = m.measure(c)
            layout(w, p.height) {}
        })
        ReportIcon(state, bookIcon, showDot)
    }
}

@Composable
private fun ReportIcon(state: ReportChipState, bookIcon: Painter, showDot: Boolean) {
    val tk = ReportChipTokens
    Box(
        Modifier
            .size(tk.Icon)
            .drawWithContent {
                drawContent()
                drawRing(state)
                drawSparks(state)
            },
    ) {
        Image(
            painter = bookIcon,
            contentDescription = null,
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val h = hopAt(state.hop.value)
                    translationY = h[0] * density
                    rotationZ = h[1]
                    scaleX = h[2]; scaleY = h[2]
                    transformOrigin = TransformOrigin(0.5f, 0.6f)
                },
        )
        if (showDot) {
            // Figma "Counter": 14 dp at (12, −4) from the icon's top-left, 2 dp white ring
            Box(
                Modifier
                    .offset(12.dp, (-4).dp)
                    .size(14.dp)
                    .background(Color.White, CircleShape)
                    .padding(2.dp)
                    .background(tk.RedDot, CircleShape),
            )
        }
    }
}

// ─────────────────────────── Drawing ───────────────────────────

private fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f
private fun lerp(a: Color, b: Color, f: Float) = androidx.compose.ui.graphics.lerp(a, b, f)

private fun pill(size: Size, inset: Float = 0f): Path = Path().apply {
    val r = size.height / 2f - inset
    addRoundRect(
        RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(r, r)),
    )
}

/** Book hop keyframes → [translateY dp, rotation deg, scale]. */
private fun hopAt(t: Float): FloatArray {
    if (t <= 0f || t >= 1f) return floatArrayOf(0f, 0f, 1f)
    // keys: 0 → (0,0,1) · 0.40 → (−3,−10,1.10) · 0.72 → (0.3,2,0.99) · 1 → (0,0,1)
    fun seg(t0: Float, t1: Float, a: FloatArray, b: FloatArray, e: CubicBezierEasing): FloatArray {
        val f = e.transform(((t - t0) / (t1 - t0)).coerceIn(0f, 1f))
        return floatArrayOf(lerp(a[0], b[0], f), lerp(a[1], b[1], f), lerp(a[2], b[2], f))
    }
    val k0 = floatArrayOf(0f, 0f, 1f)
    val k1 = floatArrayOf(-3f, -10f, 1.10f)
    val k2 = floatArrayOf(0.3f, 2f, 0.99f)
    return when {
        t < 0.40f -> seg(0f, 0.40f, k0, k1, HopEase1)
        t < 0.72f -> seg(0.40f, 0.72f, k1, k2, HopEase2)
        else -> seg(0.72f, 1f, k2, k0, HopEase3)
    }
}

private val shadowPaint = Paint()

private fun DrawScope.drawChipBackground(state: ReportChipState) {
    val tk = ReportChipTokens
    val o = state.open.value
    val g = state.glow.value
    val r = size.height / 2f

    // Soft gold glow behind (opacity only): rises to full at 45%, then fades
    if (g > 0f && g < 1f) {
        val a = EaseSine.transform(if (g < 0.45f) g / 0.45f else (1f - g) / 0.55f)
        drawIntoCanvas { c ->
            val fp = shadowPaint.asFrameworkPaint()
            fp.color = android.graphics.Color.WHITE
            fp.setShadowLayer(9.dp.toPx(), 0f, 6.dp.toPx(), tk.Star.copy(alpha = 0.42f * a).toArgb())
            c.drawRoundRect(0f, 0f, size.width, size.height, r, r, shadowPaint)
            fp.clearShadowLayer()
        }
        val ring = 3.dp.toPx()
        drawRoundRect(
            color = tk.GlowRing.copy(alpha = 0.32f * a),
            topLeft = Offset(-ring / 2f, -ring / 2f),
            size = Size(size.width + ring, size.height + ring),
            cornerRadius = CornerRadius(r + ring / 2f),
            style = Stroke(ring),
        )
    }

    // Drop shadow (open only) + white base
    drawIntoCanvas { c ->
        val fp = shadowPaint.asFrameworkPaint()
        fp.color = android.graphics.Color.WHITE
        if (o > 0f) fp.setShadowLayer(2.dp.toPx(), 0f, 2.dp.toPx(), tk.Bevel.copy(alpha = 0.18f * o).toArgb())
        c.drawRoundRect(0f, 0f, size.width, size.height, r, r, shadowPaint)
        fp.clearShadowLayer()
    }

    if (o > 0f) {
        // Cream gradient
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(tk.OpenTop, tk.OpenBottom)),
            cornerRadius = CornerRadius(r),
            alpha = o,
        )
        // Bevel: white top highlight + soft bottom shade, inside the pill
        clipPath(pill(size)) {
            val b = 1.5.dp.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.9f * o),
                    b / size.height to Color.Transparent,
                ),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    (1f - (b * 1.6f) / size.height) to Color.Transparent,
                    1f to tk.Bevel.copy(alpha = 0.14f * o),
                ),
            )
        }
    }

    // Border 1 dp: Gray/300 → #EAE1D4
    val sw = 1.dp.toPx()
    drawRoundRect(
        color = lerp(tk.Gray300, tk.OpenBorder, o),
        topLeft = Offset(sw / 2f, sw / 2f),
        size = Size(size.width - sw, size.height - sw),
        cornerRadius = CornerRadius(r - sw / 2f),
        style = Stroke(sw),
    )
}

private fun DrawScope.drawShine(state: ReportChipState) {
    val s1 = state.shine1.value
    val s2 = state.shine2.value
    if ((s1 <= 0f || s1 >= 1f) && (s2 <= 0f || s2 >= 1f)) return
    val tk = ReportChipTokens
    clipPath(pill(size)) {
        // wide warm-gold band with a white core (48 dp)
        drawBand(
            s1, 48.dp.toPx(),
            arrayOf(
                0f to Color.Transparent,
                0.28f to tk.ShineGold.copy(alpha = 0.55f),
                0.5f to Color.White.copy(alpha = 0.95f),
                0.72f to tk.ShineGold.copy(alpha = 0.55f),
                1f to Color.Transparent,
            ),
        )
        // thin white band 110 ms behind (12 dp)
        drawBand(
            s2, 12.dp.toPx(),
            arrayOf(
                0f to Color.Transparent,
                0.5f to Color.White.copy(alpha = 0.95f),
                1f to Color.Transparent,
            ),
        )
    }
}

private val SKEW_22 = -tan(Math.toRadians(22.0)).toFloat()

/** One light band, skewed −22° like CSS skewX(-22deg), crossing the chip left → right. */
private fun DrawScope.drawBand(p: Float, w: Float, stops: Array<Pair<Float, Color>>) {
    if (p <= 0f || p >= 1f) return
    val alpha = when {
        p < 0.12f -> p / 0.12f
        p > 0.8f -> (1f - p) / 0.2f
        else -> 1f
    }
    val extra = 14.dp.toPx()
    val x = -(w + 20.dp.toPx()) + (size.width + w + 60.dp.toPx()) * p
    val cy = size.height / 2f
    val skew = Matrix().apply { values[Matrix.SkewX] = SKEW_22 }
    withTransform({
        translate(0f, cy)
        transform(skew)
        translate(0f, -cy)
    }) {
        drawRect(
            brush = Brush.horizontalGradient(*stops, startX = x, endX = x + w),
            topLeft = Offset(x, -extra),
            size = Size(w, size.height + extra * 2f),
            alpha = alpha,
        )
    }
}

private fun DrawScope.drawRing(state: ReportChipState) {
    val r = state.ring.value
    if (r <= 0f || r >= 1f) return
    val c = Offset(size.width / 2f, size.height / 2f)
    drawCircle(
        color = ReportChipTokens.Star.copy(alpha = 0.55f * (1f - r)),
        radius = 15.dp.toPx() * lerp(0.6f, 2.3f, r),
        center = c,
        style = Stroke(1.5.dp.toPx()),
    )
}

private val unitStar: Path = Path().apply {
    // 10 × 10 four-point star (same as the web prototype)
    moveTo(5f, 0f)
    cubicTo(5.4f, 2.9f, 7.1f, 4.6f, 10f, 5f)
    cubicTo(7.1f, 5.4f, 5.4f, 7.1f, 5f, 10f)
    cubicTo(4.6f, 7.1f, 2.9f, 5.4f, 0f, 5f)
    cubicTo(2.9f, 4.6f, 4.6f, 2.9f, 5f, 0f)
    close()
}

private fun DrawScope.drawSparks(state: ReportChipState) {
    val out = state.sparklesOut.value
    if (out >= 1f) return
    val centre = Offset(size.width / 2f, size.height / 2f)
    val groupScale = 1f - 0.15f * out          // whole burst shrinks to 85% while fading
    SPARKS.forEachIndexed { i, s ->
        val p = state.sparks[i].value
        if (p <= 0f) return@forEachIndexed
        var scale = lerp(0.2f, 1f, p)
        var alpha = (p / 0.6f).coerceIn(0f, 1f) * (1f - out)
        var rot = s.rot * p
        val k = TWINKLERS.indexOf(i)
        if (k >= 0) {
            val tw = state.twinkle[k].value
            scale *= 1f - 0.22f * tw
            alpha *= 1f - 0.45f * tw
            rot += 20f * tw
        }
        if (alpha <= 0f) return@forEachIndexed
        val pos = centre + Offset(s.dx.dp.toPx() * p, s.dy.dp.toPx() * p) * groupScale
        val px = s.size.dp.toPx() * scale * groupScale
        if (s.star) {
            withTransform({
                translate(pos.x, pos.y)
                rotate(rot, pivot = Offset.Zero)
                scale(px / 10f, px / 10f, pivot = Offset.Zero)
                translate(-5f, -5f)
            }) {
                drawPath(unitStar, ReportChipTokens.Star, alpha = alpha)
            }
        } else {
            drawCircle(ReportChipTokens.Dot, radius = px / 2f, center = pos, alpha = alpha)
        }
    }
}
