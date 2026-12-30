package com.stopsmoking.app.core.design

import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val PETALS = 8
private const val STEPS = PETALS * 14

/** A flower of eight soft petals: the PIN dots. */
fun bloomPath(center: Offset, radius: Float): Path = Path().apply {
    repeat(STEPS) { i ->
        val angle = 2 * PI * i / STEPS
        val r = radius * (0.9 + 0.1 * cos(PETALS * angle))
        val x = center.x + (r * sin(angle)).toFloat()
        val y = center.y - (r * cos(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

object BloomShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(bloomPath(Offset(size.width / 2, size.height / 2), size.minDimension / 2))
}
