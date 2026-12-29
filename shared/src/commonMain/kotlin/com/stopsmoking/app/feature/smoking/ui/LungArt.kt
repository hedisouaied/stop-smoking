package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.stopsmoking.app.feature.smoking.domain.LungStage
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** What changes between the four stages; the anatomy underneath is always the same drawing. */
private class LungLook(
    val light: Color,
    val mid: Color,
    val deep: Color,
    val airway: Color,
    val airwayShade: Color,
    /** How many tar deposits are visible, and how dark they are. */
    val deposits: Int,
    val depositAlpha: Float,
    val specks: Int,
    /** Redness of irritated airways. */
    val inflammation: Float,
    val sheen: Float,
)

private fun look(stage: LungStage) = when (stage) {
    LungStage.START -> LungLook(
        Color(0xFF8C7371), Color(0xFF5E4A4E), Color(0xFF2E2329), Color(0xFFB59C86), Color(0xFF5F4B42),
        deposits = 46, depositAlpha = 0.78f, specks = 420, inflammation = 0.55f, sheen = 0.06f,
    )
    LungStage.EARLY -> LungLook(
        Color(0xFFB07F7B), Color(0xFF80575A), Color(0xFF46303A), Color(0xFFCDB19D), Color(0xFF755B50),
        deposits = 28, depositAlpha = 0.52f, specks = 240, inflammation = 0.32f, sheen = 0.12f,
    )
    LungStage.PROGRESSIVE -> LungLook(
        Color(0xFFD79B93), Color(0xFFAE6C6A), Color(0xFF6A3B45), Color(0xFFE0C8B5), Color(0xFF8C6D60),
        deposits = 13, depositAlpha = 0.30f, specks = 110, inflammation = 0.10f, sheen = 0.2f,
    )
    // A few faint marks stay on purpose: recovery does not mean spotless lungs.
    LungStage.LONG_TERM -> LungLook(
        Color(0xFFF2B9AE), Color(0xFFD98C86), Color(0xFF964F57), Color(0xFFF0DDCD), Color(0xFFA48375),
        deposits = 4, depositAlpha = 0.16f, specks = 36, inflammation = 0f, sheen = 0.3f,
    )
}

private const val W = 400f
private const val H = 350f

/** The viewer's left: the right lung, with three lobes. */
private fun rightLung() = Path().apply {
    moveTo(139f, 40f)
    cubicTo(108f, 34f, 74f, 84f, 54f, 150f)
    cubicTo(36f, 208f, 22f, 270f, 25f, 312f)
    cubicTo(27f, 336f, 42f, 336f, 60f, 324f)
    cubicTo(88f, 306f, 124f, 296f, 156f, 306f)
    cubicTo(172f, 311f, 180f, 302f, 178f, 284f)
    cubicTo(175f, 254f, 168f, 226f, 164f, 196f)
    cubicTo(161f, 172f, 170f, 146f, 173f, 118f)
    cubicTo(176f, 86f, 166f, 46f, 139f, 40f)
    close()
}

/** The viewer's right: the left lung, with two lobes and the hollow where the heart lies. */
private fun leftLung() = Path().apply {
    moveTo(261f, 40f)
    cubicTo(292f, 34f, 326f, 84f, 346f, 150f)
    cubicTo(364f, 208f, 378f, 270f, 375f, 312f)
    cubicTo(373f, 336f, 358f, 336f, 341f, 325f)
    cubicTo(318f, 311f, 296f, 306f, 274f, 311f)
    cubicTo(256f, 314f, 250f, 302f, 256f, 288f)
    cubicTo(264f, 270f, 272f, 256f, 266f, 238f)
    cubicTo(260f, 220f, 238f, 216f, 235f, 190f)
    cubicTo(232f, 166f, 230f, 146f, 227f, 118f)
    cubicTo(224f, 86f, 234f, 46f, 261f, 40f)
    close()
}

private fun fissures(right: Boolean) = Path().apply {
    if (right) {
        moveTo(167f, 168f); cubicTo(136f, 160f, 92f, 160f, 50f, 166f)
        moveTo(46f, 178f); cubicTo(84f, 196f, 122f, 238f, 136f, 302f)
    } else {
        moveTo(353f, 172f); cubicTo(322f, 190f, 292f, 244f, 282f, 309f)
    }
}

private class Branch(val path: Path, val width: Float, val depth: Int)

/** A branching airway grown from the root of the lung; the seed is fixed, so it is always the same tree. */
private fun airways(right: Boolean): List<Branch> {
    val side = if (right) -1f else 1f
    val random = Random(if (right) 11 else 23)
    val branches = mutableListOf<Branch>()
    fun grow(x: Float, y: Float, angle: Float, length: Float, width: Float, depth: Int) {
        val bend = angle + (random.nextFloat() - 0.5f) * 0.5f
        val midX = x + side * cos(bend) * length * 0.55f
        val midY = y + sin(bend) * length * 0.55f
        val endX = x + side * cos(angle) * length
        val endY = y + sin(angle) * length
        branches += Branch(Path().apply { moveTo(x, y); quadraticTo(midX, midY, endX, endY) }, width, depth)
        if (depth >= 6) return
        val spread = 0.42f + random.nextFloat() * 0.28f
        grow(endX, endY, angle - spread, length * (0.70f + random.nextFloat() * 0.12f), width * 0.68f, depth + 1)
        grow(endX, endY, angle + spread, length * (0.70f + random.nextFloat() * 0.12f), width * 0.68f, depth + 1)
    }
    val rootX = if (right) 160f else 240f
    // One main branch for each lobe, plus one filling the space between them.
    grow(rootX, 146f, -1.02f, 36f, 6f, 2)
    grow(rootX, 152f, 0.10f, 38f, 6f, 2)
    grow(rootX, 158f, if (right) 0.98f else 0.86f, 52f, 7f, 1)
    return branches
}

private class Spot(val center: Offset, val radius: Float)

private fun spots(seed: Int, count: Int, right: Boolean, min: Float, max: Float): List<Spot> {
    val random = Random(seed)
    val left = if (right) 28f else 230f
    // Two draws averaged on the vertical axis keep most deposits in the middle of the lung.
    return List(count) {
        Spot(
            Offset(left + random.nextFloat() * 142f, 60f + (random.nextFloat() + random.nextFloat()) / 2 * 250f),
            min + random.nextFloat() * (max - min),
        )
    }
}

private class LungDrawing(stage: LungStage) {
    val look = look(stage)
    val outlines = listOf(true to rightLung(), false to leftLung())
    val fissures = outlines.map { fissures(it.first) }
    val airways = outlines.map { airways(it.first) }

    // Every stage takes the first spots of the same list, so deposits fade out in place.
    val deposits = outlines.map { spots(if (it.first) 3 else 5, 46, it.first, 5f, 17f).take(look.deposits) }
    val specks = outlines.map { spots(if (it.first) 7 else 9, 420, it.first, 0.5f, 1.5f).take(look.specks) }
    val texture = outlines.map { spots(if (it.first) 13 else 17, 520, it.first, 1.4f, 3.4f) }
    val trachea = Path().apply {
        moveTo(200f, 14f); lineTo(200f, 104f)
        moveTo(200f, 100f); cubicTo(196f, 124f, 178f, 134f, 158f, 152f)
        moveTo(200f, 100f); cubicTo(204f, 124f, 222f, 134f, 242f, 152f)
    }
}

/**
 * Original anatomical illustration, drawn in code: no photo, no scan, and nothing about the user.
 * It shows the general direction of recovery described in [LungStage].
 */
@Composable
fun LungArt(stage: LungStage, modifier: Modifier = Modifier, breathing: Boolean = false) {
    // Read only while drawing, so breathing never recomposes the screen.
    val breath = if (breathing) {
        rememberInfiniteTransition(label = "breath")
            .animateFloat(1f, 1.025f, infiniteRepeatable(tween(3200), RepeatMode.Reverse), label = "breath")
    } else {
        null
    }
    Crossfade(stage, modifier, tween(900), label = "lungs") { shown ->
        Spacer(
            Modifier
                .fillMaxWidth()
                .aspectRatio(W / H)
                .semantics { contentDescription = "Illustration of lungs, stage: ${shown.label}" }
                .graphicsLayer {
                    val size = breath?.value ?: 1f
                    scaleX = size
                    scaleY = size
                }
                .drawWithCache {
                    // Hundreds of strokes: painted once into a bitmap, then only that is drawn per frame.
                    val image = ImageBitmap(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
                    CanvasDrawScope().draw(this, layoutDirection, Canvas(image), size) {
                        scale(size.width / W, Offset.Zero) { draw(LungDrawing(shown)) }
                    }
                    onDrawBehind { drawImage(image) }
                },
        )
    }
}

private fun DrawScope.draw(d: LungDrawing) {
    val look = d.look
    d.outlines.forEachIndexed { i, (right, outline) ->
        val hilum = Offset(if (right) 166f else 234f, 160f)
        val outer = if (right) 78f else 322f
        // Tissue: lit from the upper outside, deeper toward the root and the base.
        drawPath(outline, Brush.radialGradient(listOf(look.light, look.mid, look.deep), Offset(outer, 118f), 250f))
        clipPath(outline) {
            d.texture[i].forEach { drawCircle(look.light.copy(alpha = 0.10f), it.radius, it.center) }
            if (look.inflammation > 0f) {
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xFFC23B33).copy(alpha = look.inflammation), Color.Transparent), hilum, 110f),
                    110f, hilum,
                )
            }
            // Airways: a dark edge first, then the tube, so they read as raised.
            d.airways[i].forEach {
                drawPath(it.path, look.deep.copy(alpha = 0.45f), style = Stroke(it.width + 1.6f, cap = StrokeCap.Round))
            }
            d.airways[i].forEach {
                val fade = 0.92f - it.depth * 0.10f
                drawPath(
                    it.path, lerp(look.airway, look.light, it.depth / 8f).copy(alpha = fade),
                    style = Stroke(it.width, cap = StrokeCap.Round),
                )
            }
            d.deposits[i].forEach {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF120C0E).copy(alpha = look.depositAlpha), Color(0xFF1B1214).copy(alpha = look.depositAlpha * 0.6f), Color.Transparent),
                        it.center, it.radius,
                    ),
                    it.radius, it.center,
                )
            }
            d.specks[i].forEach { drawCircle(Color(0xFF140E10).copy(alpha = look.depositAlpha * 0.8f), it.radius, it.center) }
            drawPath(d.fissures[i], look.deep.copy(alpha = 0.75f), style = Stroke(2.4f, cap = StrokeCap.Round))
            drawPath(
                d.fissures[i], look.light.copy(alpha = 0.35f + look.sheen),
                style = Stroke(1f, cap = StrokeCap.Round),
            )
            // Soft rim shadow and a moist highlight give the surface its volume.
            for (step in 1..5) drawPath(outline, look.deep.copy(alpha = 0.13f), style = Stroke(step * 6f))
            drawOval(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = look.sheen), Color.Transparent), Offset(if (right) 100f else 300f, 102f), 46f,
                ),
                Offset(if (right) 54f else 254f, 56f), androidx.compose.ui.geometry.Size(92f, 92f),
            )
        }
        drawPath(outline, look.deep, style = Stroke(1.6f, join = StrokeJoin.Round))
    }
    trachea(d)
}

private fun DrawScope.trachea(d: LungDrawing) {
    val look = d.look
    val round = { width: Float -> Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    drawPath(d.trachea, look.airwayShade, style = round(23f))
    drawPath(d.trachea, look.airway, style = round(19f))
    drawPath(d.trachea, Color.White.copy(alpha = 0.10f + look.sheen * 0.5f), style = round(7f))
    // Cartilage rings, curved because the windpipe is round.
    for (i in 1 until 10) {
        val y = 8f + i * 9.6f
        val ring = Path().apply { moveTo(190.5f, y); quadraticTo(200f, y + 5f, 209.5f, y) }
        drawPath(ring, look.airwayShade.copy(alpha = 0.75f), style = Stroke(2.2f, cap = StrokeCap.Round))
    }
}
