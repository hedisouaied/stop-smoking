package com.stopsmoking.app.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopsmoking.app.core.i18n.LocalStrings
import com.stopsmoking.app.core.i18n.Strings
import com.stopsmoking.app.core.streak.Milestone
import com.stopsmoking.shared.resources.*
import com.stopsmoking.shared.resources.Res
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** The friendly lungs. Decoration only, so they have no description. */
@Composable
fun MascotFigure(size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(Res.drawable.lungs), null, modifier.size(size))
}

/** The lungs as a plain icon: filled, or an outline. */
@Composable
fun LungsMark(filled: Boolean, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    Canvas(modifier) {
        artwork {
            if (filled) LungPaths.sides.forEach { drawPath(it, color) }
            LungPaths.sides.forEach { drawPath(it, color, style = solid(34f)) }
            drawPath(LungPaths.windpipe, color, style = solid(44f))
        }
    }
}

/** The picture of one badge: its own pair of lungs, which are only an outline until earned. */
@Composable
fun MilestoneArt(milestone: Milestone, earned: Boolean, modifier: Modifier = Modifier, size: Dp = 88.dp) {
    if (!earned) return LockedLungs(milestone, modifier.size(size))
    Box(modifier.size(size)) {
        Image(painterResource(BADGES.getValue(milestone.key).picture), null, Modifier.fillMaxSize())
        // The picture has the number; the unit is a word and depends on the language.
        val t = LocalStrings.current
        val measurer = rememberTextMeasurer()
        val style = MaterialTheme.typography.titleSmall.copy(color = MEDAL_INK, fontWeight = FontWeight(600))
        Canvas(Modifier.fillMaxSize()) { medalUnit(milestone, measurer, t, style) }
    }
}

private val MEDAL_INK = Color(0xFF49202B)

/** From a month on, the medal is a rosette instead of a shield. */
private val Milestone.isRosette: Boolean get() = wholeDays >= 30

/** Text is part of the drawing: sized by the canvas, not by the system text size, and never wider than [maxWidth]. */
private fun DrawScope.medalText(measurer: TextMeasurer, text: String, style: TextStyle, height: Float, centerY: Float, maxWidth: Float) {
    val unit = size.width / VIEW
    fun layout(height: Float) = (height * unit).toSp().let { measurer.measure(text, style.copy(fontSize = it, lineHeight = it, letterSpacing = 0.sp), softWrap = false) }
    var layout = layout(height)
    if (layout.size.width > maxWidth * unit) layout = layout(height * maxWidth * unit / layout.size.width)
    drawText(layout, topLeft = Offset((256f - LEFT) * unit - layout.size.width / 2f, (centerY - TOP) * unit - layout.size.height / 2f))
}

private fun DrawScope.medalUnit(milestone: Milestone, measurer: TextMeasurer, t: Strings, style: TextStyle) {
    val unit = t.of(milestone).unit
    if (milestone.isRosette) medalText(measurer, unit, style, 28f * t.medalScale, 424f, 134f)
    else medalText(measurer, unit, style, 28f * t.medalScale, 432f, 104f)
}

/** Dashed lungs wearing the medal still to be won. */
@Composable
private fun LockedLungs(milestone: Milestone, modifier: Modifier) {
    val badge = BADGES.getValue(milestone.key)
    val line = MaterialTheme.colorScheme.outline
    val card = MaterialTheme.colorScheme.surfaceContainer
    val t = LocalStrings.current
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.titleSmall.copy(color = line, fontWeight = FontWeight(600))
    Canvas(modifier) {
        artwork {
            val dashed = Stroke(7f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 15f)))
            fun medal(path: Path) {
                drawPath(path, card)
                drawPath(path, line, style = solid(7f))
            }
            LungPaths.sides.forEach { drawPath(it, line, style = dashed) }
            drawPath(LungPaths.windpipeOutline, line, style = dashed)
            for (x in listOf(138f, 374f)) {
                for (eye in listOf(-34f, 34f)) drawOval(line, Offset(x + eye - 9f, 250f), Size(18f, 24f))
            }
            drawPath(LungPaths.smiles, line, style = solid(7f))
            if (milestone.isRosette) {
                medal(LungPaths.ribbons)
                medal(LungPaths.rosette)
            } else {
                medal(LungPaths.shield)
            }
        }
        medalText(measurer, badge.number, style, 74f, 376f, 134f)
        medalUnit(milestone, measurer, t, style)
    }
}

/** Every picture is drawn on a square of this size that starts at ([LEFT], [TOP]). */
private const val VIEW = 580f
private const val LEFT = -34f
private const val TOP = -50f

private fun DrawScope.artwork(draw: DrawScope.() -> Unit) =
    scale(size.minDimension / VIEW, pivot = Offset.Zero) { translate(-LEFT, -TOP, draw) }

private fun solid(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

private object LungPaths {
    val sides = listOf(
        path("M236,214 C236,160 214,112 176,114 C112,120 56,222 44,334 C36,410 52,456 92,456 C134,456 152,424 196,424 C226,424 238,408 238,378 Z"),
        path("M276,214 C276,160 298,112 336,114 C400,120 456,222 468,334 C476,410 460,456 420,456 C378,456 360,424 316,424 C286,424 274,408 274,378 Z"),
    )
    val windpipe = path("M256,34 V146 M256,146 L206,190 M256,146 L306,190")
    val windpipeOutline = path("M232,140 V34 Q232,14 256,14 Q280,14 280,34 V140")
    val smiles = path("M118,292 Q138,318 158,292 M354,292 Q374,318 394,292")
    val shield = path("M256,299 Q297,327 345,327 Q349,448 256,502 Q163,448 167,327 Q215,327 256,299 Z")
    val ribbons = path("M206,430 L187,515 L225,496 L248,519 L262,440 M306,430 L325,515 L287,496 L264,519 L250,440")
    val rosette = bloomPath(Offset(256f, 388f), 94f)

    private fun path(data: String) = PathParser().parsePathString(data).toPath()
}

/** The picture of a badge and the number on its medal; the word below it is in core/i18n. */
private class Badge(val number: String, val picture: DrawableResource)

/** By [Milestone.key]. */
private val BADGES = mapOf(
    "1h" to Badge("1", Res.drawable.badge_h1),
    "2h" to Badge("2", Res.drawable.badge_h2),
    "4h" to Badge("4", Res.drawable.badge_h4),
    "8h" to Badge("8", Res.drawable.badge_h8),
    "16h" to Badge("16", Res.drawable.badge_h16),
    "1" to Badge("1", Res.drawable.badge_d1),
    "2" to Badge("2", Res.drawable.badge_d2),
    "3" to Badge("3", Res.drawable.badge_d3),
    "4" to Badge("4", Res.drawable.badge_d4),
    "5" to Badge("5", Res.drawable.badge_d5),
    "6" to Badge("6", Res.drawable.badge_d6),
    "7" to Badge("1", Res.drawable.badge_w1),
    "14" to Badge("2", Res.drawable.badge_w2),
    "21" to Badge("3", Res.drawable.badge_w3),
    "30" to Badge("1", Res.drawable.badge_m1),
    "60" to Badge("2", Res.drawable.badge_m2),
    "90" to Badge("3", Res.drawable.badge_m3),
    "120" to Badge("4", Res.drawable.badge_m4),
    "150" to Badge("5", Res.drawable.badge_m5),
    "180" to Badge("½", Res.drawable.badge_m6),
    "240" to Badge("8", Res.drawable.badge_m8),
    "300" to Badge("10", Res.drawable.badge_m10),
    "365" to Badge("1", Res.drawable.badge_y1),
    "455" to Badge("1", Res.drawable.badge_y1q),
    "545" to Badge("1½", Res.drawable.badge_y1h),
    "730" to Badge("2", Res.drawable.badge_y2),
    "1460" to Badge("4", Res.drawable.badge_y4),
    "3650" to Badge("10", Res.drawable.badge_y10),
)

/** Fresh light from above, behind the content of a card. */
@Composable
fun Modifier.horizonGlow(): Modifier {
    val fresh = MaterialTheme.signals.fresh
    return drawBehind {
        val center = Offset(size.width / 2, 0f)
        drawRect(Brush.radialGradient(listOf(fresh.copy(alpha = 0.26f), Color.Transparent), center, size.width * 0.55f))
        val top = 18.dp.toPx()
        val drop = 54.dp.toPx()
        val horizon = Path().apply {
            moveTo(0f, top + drop)
            quadraticTo(size.width / 2, top - drop, size.width, top + drop)
        }
        drawPath(
            horizon,
            Brush.horizontalGradient(listOf(Color.Transparent, fresh.copy(alpha = 0.75f), Color.Transparent)),
            style = Stroke(1.5.dp.toPx()),
        )
    }
}
