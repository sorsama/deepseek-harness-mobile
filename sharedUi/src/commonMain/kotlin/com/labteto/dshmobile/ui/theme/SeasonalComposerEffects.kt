package com.labteto.dshmobile.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Deterministic geometry data (cached per canvas size, zero per-frame allocs)
// ---------------------------------------------------------------------------

/** One crystalline frost vein segment with progressive reveal bounds [revealStart]..[revealEnd]. */
@Immutable
internal data class FrostSegment(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val widthPx: Float,
    val alpha: Float,
    val revealStart: Float,
    val revealEnd: Float,
    val sparklePhase: Float,
)

/** One micro rime grain or frost scratch near the glass seam. */
@Immutable
internal data class RimeGrain(
    val x: Float,
    val y: Float,
    val radiusPx: Float,
    val alpha: Float,
    val revealAt: Float,
    val sparklePhase: Float,
)

/** Cached procedural frost-on-glass geometry for one composer card size. */
@Immutable
internal data class WinterFrostGeometry(
    val segments: List<FrostSegment>,
    val grains: List<RimeGrain>,
)

/** One silk spoke or sagged catenary curve of a corner cobweb. */
@Immutable
internal data class CobwebStrand(
    val x1: Float,
    val y1: Float,
    val cx: Float,
    val cy: Float,
    val x2: Float,
    val y2: Float,
    val widthPx: Float,
    val alpha: Float,
    val revealStart: Float,
    val revealEnd: Float,
)

/** A tiny moonlight glint resting on a cobweb intersection. */
@Immutable
internal data class CobwebDew(
    val x: Float,
    val y: Float,
    val radiusPx: Float,
    val revealAt: Float,
    val phase: Float,
)

@Immutable
internal data class HalloweenWebGeometry(
    val strands: List<CobwebStrand>,
    val dewdrops: List<CobwebDew>,
)

/** One irregular gold-leaf fleck on xuan-paper corners. */
@Immutable
internal data class GoldFleck(
    val x: Float,
    val y: Float,
    val sizePx: Float,
    val angleRad: Float,
    val alpha: Float,
    val warmVariant: Int,
    val revealAt: Float,
    val shimmerPhase: Float,
)

/** One delicate geometric filigree hairline segment in a corner. */
@Immutable
internal data class FiligreeLine(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val alpha: Float,
    val revealStart: Float,
    val revealEnd: Float,
)

@Immutable
internal data class LunarGeometry(
    val flecks: List<GoldFleck>,
    val lines: List<FiligreeLine>,
)

/** Deterministic particle seed for the restrained band above the composer. */
@Immutable
internal data class AmbientParticleSeed(
    val xFraction: Float,
    val phaseOffset: Float,
    val speedCycles: Int,
    val sizeDp: Float,
    val driftDp: Float,
    val swayPhase: Float,
    val alpha: Float,
    val variant: Int,
)

// ---------------------------------------------------------------------------
// Deterministic PRNG (SplitMix-style) so geometry never jitters on recomposition
// ---------------------------------------------------------------------------

private class DeterministicRng(seed: Long) {
    private var state: Long = seed

    fun nextLong(): Long {
        state += -7046029254386353131L // 0x9E3779B97F4A7C15
        var z = state
        z = (z xor (z ushr 30)) * -4658895280553007687L
        z = (z xor (z ushr 27)) * -7723592293110705685L
        return z xor (z ushr 31)
    }

    fun nextFloat(): Float = ((nextLong() ushr 40).toFloat()) / (1L shl 24).toFloat()

    fun range(min: Float, max: Float): Float = min + (max - min) * nextFloat()
}

// ---------------------------------------------------------------------------
// Procedural geometry builders (pure Kotlin, unit-testable in commonTest)
// ---------------------------------------------------------------------------

internal fun buildWinterFrostGeometry(
    width: Float,
    height: Float,
    density: Float,
): WinterFrostGeometry {
    if (width <= 1f || height <= 1f) return WinterFrostGeometry(emptyList(), emptyList())
    val rng = DeterministicRng(0x57494E544552L) // "WINTER"
    val segments = ArrayList<FrostSegment>(240)
    val grains = ArrayList<RimeGrain>(240)

    fun growBranch(
        x: Float,
        y: Float,
        angle: Float,
        length: Float,
        strokePx: Float,
        alpha: Float,
        depth: Int,
        revealStart: Float,
        revealSpan: Float,
    ) {
        if (depth < 0 || length < 1.8f * density) return
        val steps = if (depth >= 2) 3 else 2
        var cx = x
        var cy = y
        var curAngle = angle
        val segLen = length / steps
        val stepSpan = revealSpan / steps

        for (i in 0 until steps) {
            curAngle += rng.range(-0.14f, 0.14f)
            val nx = cx + cos(curAngle) * segLen
            val ny = cy + sin(curAngle) * segLen
            val s0 = (revealStart + stepSpan * i).coerceIn(0f, 0.96f)
            val s1 = (s0 + stepSpan * 1.15f).coerceIn(s0 + 0.02f, 1f)
            val taper = 1f - (i.toFloat() / steps) * 0.34f
            segments += FrostSegment(
                x1 = cx,
                y1 = cy,
                x2 = nx,
                y2 = ny,
                widthPx = (strokePx * taper).coerceAtLeast(0.45f * density),
                alpha = alpha * (1f - i * 0.18f),
                revealStart = s0,
                revealEnd = s1,
                sparklePhase = rng.range(0f, (2.0 * PI).toFloat()),
            )

            // Dendritic hexagonal offshoots (characteristic fern-like window frost)
            if (depth > 0) {
                val sidePairs = if (depth == 2) 2 else 1
                for (p in 0 until sidePairs) {
                    val side = if ((i + p) % 2 == 0) 1f else -1f
                    val branchAngle = curAngle + side * rng.range(0.72f, 1.08f) // ~41°–62°
                    val childLen = length * rng.range(0.42f, 0.62f) * (1f - i * 0.16f)
                    growBranch(
                        x = nx,
                        y = ny,
                        angle = branchAngle,
                        length = childLen,
                        strokePx = strokePx * 0.62f,
                        alpha = alpha * 0.78f,
                        depth = depth - 1,
                        revealStart = (s0 + 0.04f).coerceAtMost(0.94f),
                        revealSpan = (revealSpan * 0.58f).coerceAtLeast(0.08f),
                    )
                }
            }
            cx = nx
            cy = ny
        }
    }

    val rightSpanX = (width * 0.14f).coerceAtMost(62f * density)
    val leftSpanX = (width * 0.085f).coerceAtMost(36f * density)
    val cornerH = height.coerceAtMost(96f * density)

    // Primary crystal fan: hugs the bottom-right corner & outer right glass seam without
    // encroaching on the message text or action buttons.
    val rightAnchors = 11
    for (i in 0 until rightAnchors) {
        val t = i.toFloat() / (rightAnchors - 1).coerceAtLeast(1)
        val anchorX: Float
        val anchorY: Float
        val baseAngle: Float
        if (t < 0.58f) {
            // Along outer right edge from mid-upper down to bottom-right
            val edgeT = t / 0.58f
            anchorX = width - rng.range(0f, 1.5f * density)
            anchorY = height * (0.20f + 0.78f * edgeT)
            baseAngle = PI.toFloat() + rng.range(-0.42f, 0.32f)
        } else {
            // Along bottom edge tightly near bottom-right corner
            val bottomT = (t - 0.58f) / 0.42f
            anchorX = width - rightSpanX * (0.04f + 0.68f * bottomT)
            anchorY = height - rng.range(0f, 1.5f * density)
            baseAngle = -PI.toFloat() * 0.5f + rng.range(-0.52f, 0.20f)
        }
        val rootLen = rightSpanX * rng.range(0.22f, 0.50f) * (0.65f + 0.35f * sin(t * PI.toFloat()))
        growBranch(
            x = anchorX,
            y = anchorY,
            angle = baseAngle,
            length = rootLen.coerceAtMost(cornerH * 0.52f),
            strokePx = rng.range(0.60f, 0.92f) * density,
            alpha = rng.range(0.22f, 0.44f),
            depth = 2,
            revealStart = rng.range(0.02f, 0.24f),
            revealSpan = rng.range(0.36f, 0.62f),
        )
    }

    // Secondary whisper-light frost kiss tucked strictly in the bottom-left corner curve
    val leftAnchors = 5
    for (i in 0 until leftAnchors) {
        val t = i.toFloat() / (leftAnchors - 1).coerceAtLeast(1)
        val anchorX = if (t < 0.45f) rng.range(0f, 1.5f * density) else leftSpanX * ((t - 0.45f) / 0.55f) * 0.65f
        val anchorY = if (t < 0.45f) height * (0.64f + 0.34f * (t / 0.45f)) else height - rng.range(0f, 1.5f * density)
        val baseAngle = if (t < 0.45f) rng.range(-0.42f, 0.24f) else -PI.toFloat() * 0.5f + rng.range(-0.18f, 0.52f)
        val rootLen = leftSpanX * rng.range(0.22f, 0.46f)
        growBranch(
            x = anchorX,
            y = anchorY,
            angle = baseAngle,
            length = rootLen.coerceAtMost(cornerH * 0.38f),
            strokePx = rng.range(0.55f, 0.80f) * density,
            alpha = rng.range(0.16f, 0.30f),
            depth = 1,
            revealStart = rng.range(0.10f, 0.34f),
            revealSpan = rng.range(0.35f, 0.56f),
        )
    }

    // Micro rime-frost speckle grain clustered tightly against the glass seam (steep falloff)
    fun scatterRime(count: Int, originX: Float, originY: Float, radiusX: Float, radiusY: Float, dirX: Float, dirY: Float, baseAlpha: Float) {
        for (i in 0 until count) {
            val u = rng.nextFloat().pow(3.1f)
            val v = rng.nextFloat().pow(2.1f)
            val gx = (originX + dirX * u * radiusX).coerceIn(1f, width - 1f)
            val gy = (originY + dirY * v * radiusY).coerceIn(1f, height - 1f)
            val distNorm = ((u + v) * 0.5f).coerceIn(0f, 1f)
            grains += RimeGrain(
                x = gx,
                y = gy,
                radiusPx = rng.range(0.32f, 0.88f) * density,
                alpha = baseAlpha * (1f - distNorm * 0.78f) * rng.range(0.45f, 1.0f),
                revealAt = (0.06f + distNorm * 0.78f).coerceIn(0f, 0.95f),
                sparklePhase = rng.range(0f, (2.0 * PI).toFloat()),
            )
        }
    }

    scatterRime(
        count = 110,
        originX = width,
        originY = height,
        radiusX = rightSpanX * 1.02f,
        radiusY = height * 0.86f,
        dirX = -1f,
        dirY = -1f,
        baseAlpha = 0.46f,
    )
    scatterRime(
        count = 42,
        originX = 0f,
        originY = height,
        radiusX = leftSpanX * 0.96f,
        radiusY = height * 0.54f,
        dirX = 1f,
        dirY = -1f,
        baseAlpha = 0.32f,
    )

    return WinterFrostGeometry(segments = segments, grains = grains)
}

/**
 * Generates an organic multi-harmonic snow drift polygon hugging the top edge of the composer.
 * Returns (topCrustPoints, baseY) normalized inside `[insetX .. width - insetX]`.
 */
internal fun buildSnowRidgePoints(
    width: Float,
    insetX: Float,
    maxThicknessPx: Float,
    samples: Int = 48,
): List<Offset> {
    if (width <= insetX * 2f + 2f || samples < 4) return emptyList()
    val span = width - insetX * 2f
    return List(samples + 1) { i ->
        val t = i.toFloat() / samples
        val x = insetX + span * t
        // Taper cleanly to zero at both rounded corners so the ridge looks naturally seated.
        val edgeEnvelope = sin(t * PI).toFloat().coerceAtLeast(0f).pow(0.42f)
        // Soft rolling snow drifts via deterministic multi-frequency harmonics.
        val wave = 0.56f +
            0.22f * sin(t * 2.0 * PI + 0.4).toFloat() +
            0.13f * sin(t * 5.0 * PI + 1.7).toFloat() +
            0.09f * sin(t * 11.0 * PI + 2.8).toFloat() +
            0.05f * sin(t * 19.0 * PI + 0.9).toFloat()
        val height = (maxThicknessPx * edgeEnvelope * wave.coerceIn(0.28f, 1.05f)).coerceAtLeast(0f)
        Offset(x, if (height < 0.001f) 0f else -height)
    }
}

internal fun buildHalloweenWebGeometry(
    width: Float,
    height: Float,
    density: Float,
): HalloweenWebGeometry {
    if (width <= 1f || height <= 1f) return HalloweenWebGeometry(emptyList(), emptyList())
    val rng = DeterministicRng(0x48414C4C4F57L)
    val strands = ArrayList<CobwebStrand>(64)
    val dewdrops = ArrayList<CobwebDew>(16)

    fun addCornerWeb(
        originX: Float,
        originY: Float,
        startAngle: Float,
        endAngle: Float,
        maxRadius: Float,
        spokes: Int,
        rings: Int,
        baseAlpha: Float,
        delayBias: Float,
    ) {
        val spokeAngles = FloatArray(spokes) { idx ->
            val f = idx.toFloat() / (spokes - 1).coerceAtLeast(1)
            val jitter = if (idx == 0 || idx == spokes - 1) 0f else rng.range(-0.045f, 0.045f)
            startAngle + (endAngle - startAngle) * f + jitter
        }
        val spokeLengths = FloatArray(spokes) { idx ->
            val edgeBoost = if (idx == 0 || idx == spokes - 1) 1.0f else rng.range(0.76f, 0.98f)
            maxRadius * edgeBoost
        }

        // Radial anchor silk threads
        for (i in 0 until spokes) {
            val ex = originX + cos(spokeAngles[i]) * spokeLengths[i]
            val ey = originY + sin(spokeAngles[i]) * spokeLengths[i]
            val mx = (originX + ex) * 0.5f
            val my = (originY + ey) * 0.5f
            strands += CobwebStrand(
                x1 = originX,
                y1 = originY,
                cx = mx,
                cy = my,
                x2 = ex,
                y2 = ey,
                widthPx = 0.65f * density,
                alpha = baseAlpha * 0.92f,
                revealStart = (delayBias + i * 0.03f).coerceAtMost(0.42f),
                revealEnd = (delayBias + 0.32f + i * 0.03f).coerceAtMost(0.65f),
            )
        }

        // Sagged catenary rings weaving between adjacent spokes
        for (r in 1..rings) {
            val ringFrac = (r.toFloat() / (rings + 0.35f)).pow(1.08f)
            for (i in 0 until spokes - 1) {
                val r1 = spokeLengths[i] * ringFrac
                val r2 = spokeLengths[i + 1] * ringFrac
                val x1 = originX + cos(spokeAngles[i]) * r1
                val y1 = originY + sin(spokeAngles[i]) * r1
                val x2 = originX + cos(spokeAngles[i + 1]) * r2
                val y2 = originY + sin(spokeAngles[i + 1]) * r2
                // Pull control point slightly toward the corner origin for authentic silk tension sag
                val sag = 0.14f + 0.04f * (r.toFloat() / rings)
                val cx = (x1 + x2) * 0.5f + (originX - (x1 + x2) * 0.5f) * sag
                val cy = (y1 + y2) * 0.5f + (originY - (y1 + y2) * 0.5f) * sag
                val revStart = (delayBias + 0.24f + ringFrac * 0.45f).coerceIn(0f, 0.90f)
                val revEnd = (revStart + 0.18f).coerceAtMost(1f)
                strands += CobwebStrand(
                    x1 = x1,
                    y1 = y1,
                    cx = cx,
                    cy = cy,
                    x2 = x2,
                    y2 = y2,
                    widthPx = 0.52f * density,
                    alpha = baseAlpha * (1f - ringFrac * 0.32f),
                    revealStart = revStart,
                    revealEnd = revEnd,
                )
                if (r >= 2 && (i + r) % 2 == 0) {
                    dewdrops += CobwebDew(
                        x = x2,
                        y = y2,
                        radiusPx = rng.range(0.7f, 1.25f) * density,
                        revealAt = revEnd,
                        phase = rng.range(0f, (2.0 * PI).toFloat()),
                    )
                }
            }
        }
    }

    val primaryRadius = minOf(width * 0.24f, height * 0.86f, 88f * density)
    val secondaryRadius = minOf(width * 0.15f, height * 0.56f, 54f * density)

    // Primary cobweb tucked into top-right corner
    addCornerWeb(
        originX = width - 2f * density,
        originY = 2f * density,
        startAngle = PI.toFloat() * 0.54f,
        endAngle = PI.toFloat() * 0.97f,
        maxRadius = primaryRadius,
        spokes = 6,
        rings = 5,
        baseAlpha = 0.34f,
        delayBias = 0f,
    )
    // Secondary subtle wisp in bottom-left corner
    addCornerWeb(
        originX = 2f * density,
        originY = height - 2f * density,
        startAngle = -PI.toFloat() * 0.46f,
        endAngle = -0.04f,
        maxRadius = secondaryRadius,
        spokes = 5,
        rings = 3,
        baseAlpha = 0.24f,
        delayBias = 0.12f,
    )

    return HalloweenWebGeometry(strands = strands, dewdrops = dewdrops)
}

internal fun buildLunarGeometry(
    width: Float,
    height: Float,
    density: Float,
): LunarGeometry {
    if (width <= 1f || height <= 1f) return LunarGeometry(emptyList(), emptyList())
    val rng = DeterministicRng(0x4C554E4152L)
    val flecks = ArrayList<GoldFleck>(110)
    val lines = ArrayList<FiligreeLine>(20)

    val rightSpanX = (width * 0.26f).coerceAtMost(108f * density)
    val leftSpanX = (width * 0.17f).coerceAtMost(74f * density)

    // Xuan-paper gold leaf stippling in bottom-right & bottom-left corners
    fun addGoldCorner(count: Int, ox: Float, oy: Float, rx: Float, ry: Float, dx: Float, dy: Float, baseAlpha: Float) {
        for (i in 0 until count) {
            val u = rng.nextFloat().pow(1.9f)
            val v = rng.nextFloat().pow(1.55f)
            val fx = (ox + dx * u * rx).coerceIn(2f, width - 2f)
            val fy = (oy + dy * v * ry).coerceIn(2f, height - 2f)
            val dist = ((u + v) * 0.5f).coerceIn(0f, 1f)
            flecks += GoldFleck(
                x = fx,
                y = fy,
                sizePx = rng.range(0.65f, 2.05f) * density,
                angleRad = rng.range(0f, PI.toFloat()),
                alpha = baseAlpha * (1f - dist * 0.68f) * rng.range(0.5f, 1f),
                warmVariant = i % 3,
                revealAt = (0.04f + dist * 0.72f).coerceIn(0f, 0.94f),
                shimmerPhase = rng.range(0f, (2.0 * PI).toFloat()),
            )
        }
    }

    addGoldCorner(72, width, height, rightSpanX, height * 0.88f, -1f, -1f, 0.62f)
    addGoldCorner(36, 0f, height, leftSpanX, height * 0.66f, 1f, -1f, 0.45f)

    // Minimalist traditional fretwork / corner key motif (huiwen-inspired) tucked inside bottom-right & top-right
    val inset = 7f * density
    val arm = minOf(22f * density, height * 0.26f)
    val inner = 6f * density
    // Bottom-right geometric corner ornament
    val brX = width - inset
    val brY = height - inset
    lines += FiligreeLine(brX - arm, brY, brX, brY, 0.34f, 0.05f, 0.35f)
    lines += FiligreeLine(brX, brY, brX, brY - arm, 0.34f, 0.25f, 0.55f)
    lines += FiligreeLine(brX - arm, brY, brX - arm, brY - inner, 0.26f, 0.45f, 0.70f)
    lines += FiligreeLine(brX - arm, brY - inner, brX - arm + inner, brY - inner, 0.24f, 0.62f, 0.85f)
    lines += FiligreeLine(brX, brY - arm, brX - inner, brY - arm, 0.26f, 0.50f, 0.74f)
    lines += FiligreeLine(brX - inner, brY - arm, brX - inner, brY - arm + inner, 0.24f, 0.68f, 0.92f)

    // Subtle mirror in bottom-left (shorter, lighter)
    val blX = inset
    val blY = height - inset
    val armL = arm * 0.72f
    lines += FiligreeLine(blX, blY, blX + armL, blY, 0.24f, 0.18f, 0.50f)
    lines += FiligreeLine(blX, blY, blX, blY - armL, 0.24f, 0.36f, 0.68f)

    return LunarGeometry(flecks = flecks, lines = lines)
}

internal fun buildAmbientParticles(theme: SeasonalTheme): List<AmbientParticleSeed> {
    if (theme == SeasonalTheme.None) return emptyList()
    val (seed, count) = when (theme) {
        SeasonalTheme.Winter -> 0x534E4F57L to 24
        SeasonalTheme.Halloween -> 0x454D4245L to 18
        SeasonalTheme.LunarNewYear -> 0x474F4C44L to 20
        SeasonalTheme.None -> return emptyList()
    }
    val rng = DeterministicRng(seed)
    return List(count) { i ->
        AmbientParticleSeed(
            xFraction = rng.range(0.03f, 0.97f),
            phaseOffset = rng.nextFloat(),
            // Integer cycle counts ensure the infinite loop wraps seamlessly with zero pop.
            speedCycles = if (i % 3 == 0) 2 else 1,
            sizeDp = when (theme) {
                SeasonalTheme.Winter -> rng.range(0.75f, 1.75f)
                SeasonalTheme.Halloween -> rng.range(0.85f, 1.85f)
                SeasonalTheme.LunarNewYear -> rng.range(0.95f, 2.05f)
                SeasonalTheme.None -> 1f
            },
            driftDp = rng.range(3f, 9f),
            swayPhase = rng.range(0f, (2.0 * PI).toFloat()),
            alpha = rng.range(0.32f, 0.85f),
            variant = i % 3,
        )
    }
}

// ---------------------------------------------------------------------------
// Seasonal border accent helper
// ---------------------------------------------------------------------------

/** Subtle seasonal border tint for the unfocused composer card, preserving focus contrast. */
fun seasonalComposerBorderColor(
    theme: SeasonalTheme,
    dark: Boolean,
    focused: Boolean,
    defaultFocused: Color,
    defaultUnfocused: Color,
): Color {
    if (theme == SeasonalTheme.None) return if (focused) defaultFocused else defaultUnfocused
    if (focused) return defaultFocused
    return when (theme) {
        SeasonalTheme.Winter -> if (dark) Color(0xFF2B3E54) else Color(0xFFBBD3EA)
        SeasonalTheme.Halloween -> if (dark) Color(0xFF3E2D4C) else Color(0xFFDCC9BC)
        SeasonalTheme.LunarNewYear -> if (dark) Color(0xFF4A2C2A) else Color(0xFFE3C4B4)
        SeasonalTheme.None -> defaultUnfocused
    }
}

// ---------------------------------------------------------------------------
// Compose Modifiers
// ---------------------------------------------------------------------------

private val FrostCreepEasing = CubicBezierEasing(0.18f, 0.78f, 0.24f, 1f)

/**
 * Draws the outer festive atmosphere for the composer card without altering its layout size:
 * - Winter: restrained tiny snowfall drifting in the narrow band directly above the composer +
 *   an organic powdery snow ridge seated along the top edge.
 * - Halloween: sparse warm amber/violet embers rising above the composer + soft twilight top rim.
 * - Lunar New Year: delicate tumbling gold-leaf sparks rising above the composer + gold rim gleam.
 *
 * When [theme] is [SeasonalTheme.None], returns `this` unchanged with zero animation overhead.
 */
fun Modifier.seasonalComposerOuterAtmosphere(
    theme: SeasonalTheme,
    dark: Boolean,
    cornerRadius: Dp = 20.dp,
    topBandHeight: Dp = 56.dp,
    showTopEdgeAccent: Boolean = true,
): Modifier {
    if (theme == SeasonalTheme.None) return this
    return composed {
        var revealTarget by remember(theme) { mutableFloatStateOf(0f) }
        LaunchedEffect(theme) { revealTarget = 1f }
        val growth by animateFloatAsState(
            targetValue = revealTarget,
            animationSpec = tween(durationMillis = 1600, easing = FrostCreepEasing),
            label = "seasonalOuterGrowth",
        )
        val infinite = rememberInfiniteTransition(label = "seasonalParticles")
        val loopProgress by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "seasonalLoop",
        )
        val particles = remember(theme) { buildAmbientParticles(theme) }

        drawWithCache {
            val insetX = (cornerRadius.toPx() * 0.68f).coerceAtMost(size.width * 0.22f)
            val snowMaxPx = 3.2.dp.toPx()
            val snowPoints = if (theme == SeasonalTheme.Winter) {
                buildSnowRidgePoints(size.width, insetX, snowMaxPx)
            } else {
                emptyList()
            }
            val snowFillPath = Path()
            val snowCrestPath = Path()
            if (snowPoints.size >= 2) {
                val baseY = 1.0.dp.toPx()
                snowFillPath.moveTo(snowPoints.first().x, baseY)
                for (pt in snowPoints) snowFillPath.lineTo(pt.x, pt.y)
                snowFillPath.lineTo(snowPoints.last().x, baseY)
                snowFillPath.close()

                snowCrestPath.moveTo(snowPoints.first().x, snowPoints.first().y)
                for (i in 1 until snowPoints.size) snowCrestPath.lineTo(snowPoints[i].x, snowPoints[i].y)
            }

            onDrawWithContent {
                drawContent()

                val bandPx = topBandHeight.toPx()
                when (theme) {
                    SeasonalTheme.Winter -> {
                        if (showTopEdgeAccent && snowPoints.size >= 2) {
                            drawWinterSnowRidge(
                                fillPath = snowFillPath,
                                crestPath = snowCrestPath,
                                maxThicknessPx = snowMaxPx,
                                dark = dark,
                                alphaScale = growth,
                            )
                        }
                        drawSnowfallBand(
                            particles = particles,
                            bandHeightPx = bandPx,
                            loop = loopProgress,
                            dark = dark,
                            alphaScale = growth,
                        )
                    }
                    SeasonalTheme.Halloween -> {
                        if (showTopEdgeAccent) {
                            drawTopAtmosphericRim(
                                insetX = insetX,
                                primary = if (dark) Color(0xFFFF8A3D) else Color(0xFFD9531E),
                                secondary = if (dark) Color(0xFFB884FC) else Color(0xFF7E22CE),
                                alpha = (if (dark) 0.42f else 0.30f) * growth,
                            )
                        }
                        drawRisingEmbersBand(
                            particles = particles,
                            bandHeightPx = bandPx,
                            loop = loopProgress,
                            dark = dark,
                            alphaScale = growth,
                        )
                    }
                    SeasonalTheme.LunarNewYear -> {
                        if (showTopEdgeAccent) {
                            drawTopAtmosphericRim(
                                insetX = insetX,
                                primary = if (dark) Color(0xFFF5C451) else Color(0xFFD97706),
                                secondary = if (dark) Color(0xFFEF5350) else Color(0xFFC8232C),
                                alpha = (if (dark) 0.52f else 0.38f) * growth,
                            )
                        }
                        drawRisingGoldBand(
                            particles = particles,
                            bandHeightPx = bandPx,
                            loop = loopProgress,
                            dark = dark,
                            alphaScale = growth,
                        )
                    }
                    SeasonalTheme.None -> Unit
                }
            }
        }
    }
}

/**
 * Draws the realistic corner glass texture clipped inside the composer card:
 * - Winter: progressive dendritic frost ferns + micro rime grain + frosted glass haze creeping
 *   inward from the bottom-right and bottom-left corners, leaving the text & controls fully legible.
 * - Halloween: delicate silken cobwebs weaving into the corners with subtle dewdrop moonlight glints.
 * - Lunar New Year: subtle gold-flecked xuan-paper shimmer + minimalist corner fretwork + warm glow.
 *
 * When [theme] is [SeasonalTheme.None], returns `this` unchanged with zero animation overhead.
 */
fun Modifier.seasonalComposerGlassOverlay(
    theme: SeasonalTheme,
    dark: Boolean,
): Modifier {
    if (theme == SeasonalTheme.None) return this
    return composed {
        var revealTarget by remember(theme) { mutableFloatStateOf(0f) }
        LaunchedEffect(theme) { revealTarget = 1f }
        val growth by animateFloatAsState(
            targetValue = revealTarget,
            animationSpec = tween(durationMillis = 2600, easing = FrostCreepEasing),
            label = "seasonalGlassCreep",
        )
        val infinite = rememberInfiniteTransition(label = "seasonalShimmer")
        val shimmerPhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "seasonalShimmerPhase",
        )

        drawWithCache {
            val winterGeo = if (theme == SeasonalTheme.Winter) {
                buildWinterFrostGeometry(size.width, size.height, density)
            } else null
            val halloweenGeo = if (theme == SeasonalTheme.Halloween) {
                buildHalloweenWebGeometry(size.width, size.height, density)
            } else null
            val lunarGeo = if (theme == SeasonalTheme.LunarNewYear) {
                buildLunarGeometry(size.width, size.height, density)
            } else null
            // Reusable Path for quadratic cobweb curves (avoids per-frame allocation)
            val scratchPath = Path()

            onDrawWithContent {
                // Base texture behind text & buttons so content contrast stays pristine.
                when (theme) {
                    SeasonalTheme.Winter -> winterGeo?.let {
                        drawWinterGlassFrost(it, dark, growth, shimmerPhase)
                    }
                    SeasonalTheme.Halloween -> halloweenGeo?.let {
                        drawHalloweenGlassWeb(it, scratchPath, dark, growth, shimmerPhase)
                    }
                    SeasonalTheme.LunarNewYear -> lunarGeo?.let {
                        drawLunarGlassFoil(it, dark, growth, shimmerPhase)
                    }
                    SeasonalTheme.None -> Unit
                }

                drawContent()

                // Whisper-thin foreground glass edge sheen in the very corner so the glass feels chilled/lit.
                when (theme) {
                    SeasonalTheme.Winter -> drawCornerGlassSheen(
                        color = if (dark) Color(0xFFDCEEFF) else Color(0xFF5A9BD4),
                        alpha = (if (dark) 0.09f else 0.07f) * growth,
                    )
                    SeasonalTheme.Halloween -> drawCornerGlassSheen(
                        color = if (dark) Color(0xFFFF8A3D) else Color(0xFFD9531E),
                        alpha = (if (dark) 0.06f else 0.05f) * growth,
                    )
                    SeasonalTheme.LunarNewYear -> drawCornerGlassSheen(
                        color = if (dark) Color(0xFFF5C451) else Color(0xFFC8232C),
                        alpha = (if (dark) 0.07f else 0.05f) * growth,
                    )
                    SeasonalTheme.None -> Unit
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Drawing routines
// ---------------------------------------------------------------------------

private fun DrawScope.drawWinterSnowRidge(
    fillPath: Path,
    crestPath: Path,
    maxThicknessPx: Float,
    dark: Boolean,
    alphaScale: Float,
) {
    if (alphaScale <= 0.01f) return
    val topColor = if (dark) Color(0xFFF3F8FF) else Color(0xFFFFFFFF)
    val midColor = if (dark) Color(0xFFD6E6F7) else Color(0xFFE6F1FC)
    val baseColor = if (dark) Color(0xFF8CA8C8) else Color(0xFFA8C6E3)

    // Subtle seated shadow directly underneath the snow ridge so it looks dimensional
    drawPath(
        path = crestPath,
        color = if (dark) Color(0x45000000).copy(alpha = 0.28f * alphaScale)
        else Color(0xFF4A739C).copy(alpha = 0.24f * alphaScale),
        style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                topColor.copy(alpha = (if (dark) 0.94f else 0.98f) * alphaScale),
                midColor.copy(alpha = (if (dark) 0.80f else 0.92f) * alphaScale),
                baseColor.copy(alpha = (if (dark) 0.32f else 0.45f) * alphaScale),
            ),
            startY = -maxThicknessPx,
            endY = 1.2.dp.toPx(),
        ),
    )
    // Specular snow crest highlight
    drawPath(
        path = crestPath,
        color = Color.White.copy(alpha = (if (dark) 0.65f else 0.90f) * alphaScale),
        style = Stroke(width = 0.65.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawSnowfallBand(
    particles: List<AmbientParticleSeed>,
    bandHeightPx: Float,
    loop: Float,
    dark: Boolean,
    alphaScale: Float,
) {
    if (alphaScale <= 0.01f) return
    val flakeCore = if (dark) Color(0xFFF2F8FF) else Color(0xFF5B93C9)
    val flakeIce = if (dark) Color(0xFFAED8FF) else Color(0xFF88B7E4)

    for (p in particles) {
        val t = (loop * p.speedCycles + p.phaseOffset) % 1f
        val y = -bandHeightPx + t * (bandHeightPx + 1.5.dp.toPx())
        val sway = sin(t * 2.0 * PI * 1.5 + p.swayPhase).toFloat() * p.driftDp.dp.toPx()
        val x = p.xFraction * size.width + sway
        // Smooth fade-in from top, soft melt as flake settles on the composer snow cap
        val edgeFade = when {
            t < 0.20f -> t / 0.20f
            t > 0.84f -> (1f - t) / 0.16f
            else -> 1f
        }
        val a = (p.alpha * edgeFade * alphaScale * if (dark) 0.92f else 0.72f).coerceIn(0f, 1f)
        if (a <= 0.01f) continue
        val r = p.sizeDp.dp.toPx()
        val color = if (p.variant == 0) flakeCore else flakeIce
        // Soft tiny halo for slightly larger flakes
        if (p.sizeDp > 1.3f) {
            drawCircle(
                color = color.copy(alpha = a * 0.28f),
                radius = r * 2.0f,
                center = Offset(x, y),
            )
        }
        drawCircle(
            color = color.copy(alpha = a),
            radius = r,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawWinterGlassFrost(
    geo: WinterFrostGeometry,
    dark: Boolean,
    growth: Float,
    shimmerPhase: Float,
) {
    if (growth <= 0.005f) return

    val hazeTint = if (dark) Color(0xFFD8ECFF) else Color(0xFF5C97CF)
    val crystalPrimary = if (dark) Color(0xFFEAF4FF) else Color(0xFF4A84BD)
    val crystalHighlight = if (dark) Color(0xFFFFFFFF) else Color(0xFFFFFFFF)

    // 1. Tight frosted condensation bloom anchored outside the bottom-right & bottom-left glass seams
    val rightRadius = minOf(size.width * 0.17f, 74.dp.toPx()).coerceAtLeast(size.height * 0.62f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                hazeTint.copy(alpha = (if (dark) 0.14f else 0.11f) * growth),
                hazeTint.copy(alpha = (if (dark) 0.04f else 0.03f) * growth),
                Color.Transparent,
            ),
            center = Offset(size.width * 1.02f, size.height * 0.94f),
            radius = rightRadius,
        ),
        radius = rightRadius,
        center = Offset(size.width * 1.02f, size.height * 0.94f),
    )

    val leftRadius = minOf(size.width * 0.10f, 44.dp.toPx()).coerceAtLeast(size.height * 0.42f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                hazeTint.copy(alpha = (if (dark) 0.09f else 0.07f) * growth),
                hazeTint.copy(alpha = (if (dark) 0.025f else 0.02f) * growth),
                Color.Transparent,
            ),
            center = Offset(-size.width * 0.02f, size.height * 1.02f),
            radius = leftRadius,
        ),
        radius = leftRadius,
        center = Offset(-size.width * 0.02f, size.height * 1.02f),
    )

    // 2. Micro rime-frost speckle grain (creeping inward with growth)
    val grainScale = if (dark) 1f else 0.82f
    for (g in geo.grains) {
        if (growth <= g.revealAt) continue
        val local = ((growth - g.revealAt) / 0.16f).coerceIn(0f, 1f)
        val glint = 0.85f + 0.15f * sin(shimmerPhase + g.sparklePhase)
        val a = (g.alpha * local * glint * grainScale).coerceIn(0f, 1f)
        drawCircle(
            color = crystalPrimary.copy(alpha = a),
            radius = g.radiusPx,
            center = Offset(g.x, g.y),
        )
    }

    // 3. Dendritic fern-like ice crystal branches growing progressively from the corners
    val segScale = if (dark) 1f else 0.86f
    for (s in geo.segments) {
        if (growth <= s.revealStart) continue
        val prog = ((growth - s.revealStart) / (s.revealEnd - s.revealStart).coerceAtLeast(0.01f))
            .coerceIn(0f, 1f)
        val ex = s.x1 + (s.x2 - s.x1) * prog
        val ey = s.y1 + (s.y2 - s.y1) * prog
        val glint = 0.86f + 0.14f * sin(shimmerPhase + s.sparklePhase)
        val a = (s.alpha * prog * glint * segScale).coerceIn(0f, 1f)
        drawLine(
            color = crystalPrimary.copy(alpha = a),
            start = Offset(s.x1, s.y1),
            end = Offset(ex, ey),
            strokeWidth = s.widthPx,
            cap = StrokeCap.Round,
        )
        // Whisper-bright specular ice facet at select crystal tips once grown
        if (prog > 0.9f && s.alpha > 0.36f) {
            val sparkle = ((sin(shimmerPhase * 1.5f + s.sparklePhase) + 1f) * 0.5f).pow(4f)
            if (sparkle > 0.25f) {
                drawCircle(
                    color = crystalHighlight.copy(alpha = sparkle * (if (dark) 0.45f else 0.55f)),
                    radius = 0.85.dp.toPx(),
                    center = Offset(ex, ey),
                )
            }
        }
    }
}

private fun DrawScope.drawTopAtmosphericRim(
    insetX: Float,
    primary: Color,
    secondary: Color,
    alpha: Float,
) {
    if (alpha <= 0.01f) return
    val y = 0.5.dp.toPx()
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                secondary.copy(alpha = alpha * 0.65f),
                primary.copy(alpha = alpha),
                secondary.copy(alpha = alpha * 0.55f),
                Color.Transparent,
            ),
            startX = insetX * 0.5f,
            endX = size.width - insetX * 0.5f,
        ),
        start = Offset(insetX * 0.5f, y),
        end = Offset(size.width - insetX * 0.5f, y),
        strokeWidth = 1.25.dp.toPx(),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawRisingEmbersBand(
    particles: List<AmbientParticleSeed>,
    bandHeightPx: Float,
    loop: Float,
    dark: Boolean,
    alphaScale: Float,
) {
    if (alphaScale <= 0.01f) return
    val amber = if (dark) Color(0xFFFF8E3C) else Color(0xFFD9531E)
    val gold = if (dark) Color(0xFFFDBA74) else Color(0xFFEA580C)
    val violet = if (dark) Color(0xFFC084FC) else Color(0xFF7E22CE)

    for (p in particles) {
        val t = (loop * p.speedCycles + p.phaseOffset) % 1f
        val y = -t * bandHeightPx
        val sway = sin(t * 2.0 * PI * 1.2 + p.swayPhase).toFloat() * p.driftDp.dp.toPx()
        val x = p.xFraction * size.width + sway
        val fade = when {
            t < 0.14f -> t / 0.14f
            t > 0.62f -> (1f - t) / 0.38f
            else -> 1f
        }
        val flicker = 0.78f + 0.22f * sin(t * 14f + p.swayPhase)
        val a = (p.alpha * fade * flicker * alphaScale * if (dark) 0.85f else 0.68f).coerceIn(0f, 1f)
        if (a <= 0.01f) continue
        val color = when (p.variant) {
            0 -> amber
            1 -> gold
            else -> violet
        }
        val r = p.sizeDp.dp.toPx() * (1f - t * 0.35f)
        drawCircle(color = color.copy(alpha = a * 0.26f), radius = r * 2.2f, center = Offset(x, y))
        drawCircle(color = color.copy(alpha = a), radius = r, center = Offset(x, y))
    }
}

private fun DrawScope.drawHalloweenGlassWeb(
    geo: HalloweenWebGeometry,
    scratchPath: Path,
    dark: Boolean,
    growth: Float,
    shimmerPhase: Float,
) {
    if (growth <= 0.005f) return
    val silk = if (dark) Color(0xFFD8D4E8) else Color(0xFF5D4C6E)
    val candleGlow = if (dark) Color(0xFFFF8A3D) else Color(0xFFD9531E)
    val mistGlow = if (dark) Color(0xFFA855F7) else Color(0xFF7E22CE)

    // Subtle twilight-purple glow behind top-right cobweb + warm candle glow in bottom-left
    val trRadius = maxOf(size.width * 0.25f, size.height * 0.95f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                mistGlow.copy(alpha = (if (dark) 0.14f else 0.09f) * growth),
                Color.Transparent,
            ),
            center = Offset(size.width * 1.02f, -size.height * 0.02f),
            radius = trRadius,
        ),
        radius = trRadius,
        center = Offset(size.width * 1.02f, -size.height * 0.02f),
    )

    val blRadius = maxOf(size.width * 0.20f, size.height * 0.85f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                candleGlow.copy(alpha = (if (dark) 0.13f else 0.09f) * growth),
                Color.Transparent,
            ),
            center = Offset(-size.width * 0.02f, size.height * 1.02f),
            radius = blRadius,
        ),
        radius = blRadius,
        center = Offset(-size.width * 0.02f, size.height * 1.02f),
    )

    val silkScale = if (dark) 1f else 0.82f
    for (st in geo.strands) {
        if (growth <= st.revealStart) continue
        val prog = ((growth - st.revealStart) / (st.revealEnd - st.revealStart).coerceAtLeast(0.01f))
            .coerceIn(0f, 1f)
        scratchPath.reset()
        scratchPath.moveTo(st.x1, st.y1)
        // Partial quadratic interpolation via de Casteljau for smooth weaving reveal
        val qx1 = st.x1 + (st.cx - st.x1) * prog
        val qy1 = st.y1 + (st.cy - st.y1) * prog
        val qx2 = st.cx + (st.x2 - st.cx) * prog
        val qy2 = st.cy + (st.y2 - st.cy) * prog
        val ex = qx1 + (qx2 - qx1) * prog
        val ey = qy1 + (qy2 - qy1) * prog
        scratchPath.quadraticTo(qx1, qy1, ex, ey)
        drawPath(
            path = scratchPath,
            color = silk.copy(alpha = (st.alpha * prog * silkScale).coerceIn(0f, 1f)),
            style = Stroke(width = st.widthPx, cap = StrokeCap.Round),
        )
    }

    // Microscopic moonlight dewdrop glints on silk intersections
    for (dew in geo.dewdrops) {
        if (growth <= dew.revealAt) continue
        val glint = 0.35f + 0.65f * ((sin(shimmerPhase + dew.phase) + 1f) * 0.5f)
        drawCircle(
            color = (if (dark) Color(0xFFF3E8FF) else Color(0xFF7E22CE))
                .copy(alpha = (if (dark) 0.42f else 0.32f) * glint),
            radius = dew.radiusPx,
            center = Offset(dew.x, dew.y),
        )
    }
}

private fun DrawScope.drawRisingGoldBand(
    particles: List<AmbientParticleSeed>,
    bandHeightPx: Float,
    loop: Float,
    dark: Boolean,
    alphaScale: Float,
) {
    if (alphaScale <= 0.01f) return
    val brightGold = if (dark) Color(0xFFFDE68A) else Color(0xFFD97706)
    val richGold = if (dark) Color(0xFFF5B841) else Color(0xFFB45309)
    val lanternRed = if (dark) Color(0xFFF87171) else Color(0xFFC8232C)

    for (p in particles) {
        val t = (loop * p.speedCycles + p.phaseOffset) % 1f
        val y = -t * bandHeightPx
        val sway = cos(t * 2.0 * PI * 1.1 + p.swayPhase).toFloat() * p.driftDp.dp.toPx()
        val x = p.xFraction * size.width + sway
        val fade = when {
            t < 0.15f -> t / 0.15f
            t > 0.68f -> (1f - t) / 0.32f
            else -> 1f
        }
        // Tumbling leaf shimmer
        val tumble = 0.45f + 0.55f * kotlin.math.abs(sin(t * 10f + p.swayPhase))
        val a = (p.alpha * fade * tumble * alphaScale * if (dark) 0.90f else 0.72f).coerceIn(0f, 1f)
        if (a <= 0.01f) continue
        val color = when (p.variant) {
            0 -> brightGold
            1 -> richGold
            else -> lanternRed
        }
        val s = p.sizeDp.dp.toPx()
        // Tiny rotated diamond gold-leaf flake
        val halfW = s * (0.45f + 0.55f * tumble)
        drawLine(
            color = color.copy(alpha = a),
            start = Offset(x - halfW, y),
            end = Offset(x + halfW, y),
            strokeWidth = s * 1.1f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = color.copy(alpha = a * 0.25f),
            radius = s * 1.9f,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawLunarGlassFoil(
    geo: LunarGeometry,
    dark: Boolean,
    growth: Float,
    shimmerPhase: Float,
) {
    if (growth <= 0.005f) return
    val crimsonGlow = if (dark) Color(0xFFDC2626) else Color(0xFFC8232C)
    val goldGlow = if (dark) Color(0xFFF5B841) else Color(0xFFD97706)

    // Soft warm lantern crimson-gold radial glow in bottom-right & bottom-left corners
    val rRight = maxOf(size.width * 0.28f, size.height * 1.05f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                crimsonGlow.copy(alpha = (if (dark) 0.16f else 0.10f) * growth),
                goldGlow.copy(alpha = (if (dark) 0.06f else 0.04f) * growth),
                Color.Transparent,
            ),
            center = Offset(size.width * 1.02f, size.height * 0.98f),
            radius = rRight,
        ),
        radius = rRight,
        center = Offset(size.width * 1.02f, size.height * 0.98f),
    )

    val rLeft = maxOf(size.width * 0.18f, size.height * 0.80f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                goldGlow.copy(alpha = (if (dark) 0.11f else 0.07f) * growth),
                Color.Transparent,
            ),
            center = Offset(-size.width * 0.02f, size.height * 1.02f),
            radius = rLeft,
        ),
        radius = rLeft,
        center = Offset(-size.width * 0.02f, size.height * 1.02f),
    )

    // Gold-leaf flecks twinkling subtly
    val fleckScale = if (dark) 1f else 0.80f
    for (f in geo.flecks) {
        if (growth <= f.revealAt) continue
        val local = ((growth - f.revealAt) / 0.18f).coerceIn(0f, 1f)
        val glint = 0.72f + 0.28f * ((sin(shimmerPhase + f.shimmerPhase) + 1f) * 0.5f)
        val color = when (f.warmVariant) {
            0 -> if (dark) Color(0xFFFDE68A) else Color(0xFFD97706)
            1 -> if (dark) Color(0xFFF5B841) else Color(0xFFB45309)
            else -> if (dark) Color(0xFFF87171) else Color(0xFFC8232C)
        }
        val dx = cos(f.angleRad) * f.sizePx * 0.7f
        val dy = sin(f.angleRad) * f.sizePx * 0.7f
        drawLine(
            color = color.copy(alpha = (f.alpha * local * glint * fleckScale).coerceIn(0f, 1f)),
            start = Offset(f.x - dx, f.y - dy),
            end = Offset(f.x + dx, f.y + dy),
            strokeWidth = (f.sizePx * 0.65f).coerceAtLeast(0.6.dp.toPx()),
            cap = StrokeCap.Round,
        )
    }

    // Minimalist gold corner fretwork strokes drawing smoothly in
    val lineColor = if (dark) Color(0xFFF5C451) else Color(0xFFB45309)
    for (ln in geo.lines) {
        if (growth <= ln.revealStart) continue
        val prog = ((growth - ln.revealStart) / (ln.revealEnd - ln.revealStart).coerceAtLeast(0.01f))
            .coerceIn(0f, 1f)
        val ex = ln.x1 + (ln.x2 - ln.x1) * prog
        val ey = ln.y1 + (ln.y2 - ln.y1) * prog
        drawLine(
            color = lineColor.copy(alpha = (ln.alpha * prog * (if (dark) 1f else 0.82f)).coerceIn(0f, 1f)),
            start = Offset(ln.x1, ln.y1),
            end = Offset(ex, ey),
            strokeWidth = 0.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawCornerGlassSheen(color: Color, alpha: Float) {
    if (alpha <= 0.005f) return
    // Whisper-thin foreground glass edge sheen tucked right into the outer corner
    val r = minOf(size.width * 0.13f, 54.dp.toPx()).coerceAtLeast(size.height * 0.45f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = Offset(size.width, size.height),
            radius = r,
        ),
        radius = r,
        center = Offset(size.width, size.height),
    )
}
