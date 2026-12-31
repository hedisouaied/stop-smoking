package com.stopsmoking.app.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.i18n.APP_NAME
import com.stopsmoking.app.core.i18n.LocalStrings

/** Same size and place as on the system's own launch screens, so the lungs there seem to come alive. */
private val FIGURE = 160.dp
private const val HOP_MILLIS = 380

/** A healthy pair of lungs, hopping while the app opens. */
@Composable
fun LoadingScreen() {
    val motion = rememberInfiniteTransition()
    // 0 on the ground, 1 at the top of a hop.
    val hop by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(HOP_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse))
    val lean by motion.animateFloat(
        0f, 1f, infiniteRepeatable(tween(HOP_MILLIS * 4, easing = LinearEasing), RepeatMode.Restart),
    )
    val loading = LocalStrings.current.loading
    val text = remember { Animatable(0f) }
    LaunchedEffect(Unit) { text.animateTo(1f, tween(400)) }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Touches must not reach the app underneath.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
            .clearAndSetSemantics { contentDescription = loading },
        contentAlignment = Alignment.Center,
    ) {
        MascotFigure(
            FIGURE,
            Modifier.graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                translationY = -26.dp.toPx() * hop
                rotationZ = 7f * wave(lean)
                // Slightly squashed on the ground, stretched in the air.
                scaleX = 1f - 0.04f * hop
                scaleY = 1f + 0.04f * hop
            },
        )
        Column(
            Modifier
                .offset(y = FIGURE / 2 + 88.dp)
                .padding(horizontal = Space.xl)
                .graphicsLayer { alpha = text.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Text(
                APP_NAME,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                repeat(3) { i ->
                    Box(
                        Modifier
                            .size(8.dp)
                            .graphicsLayer { alpha = 0.35f + 0.65f * wave(lean * 2 - i / 6f).coerceAtLeast(0f) }
                            .background(MaterialTheme.signals.fresh, CircleShape),
                    )
                }
            }
        }
    }
}

/** A sine wave with period 1. */
private fun wave(turn: Float): Float = kotlin.math.sin(turn * 2 * kotlin.math.PI).toFloat()
