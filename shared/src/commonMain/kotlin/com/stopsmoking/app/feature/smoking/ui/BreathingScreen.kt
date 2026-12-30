package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stopsmoking.app.core.design.Chip
import com.stopsmoking.app.core.design.MascotFigure
import com.stopsmoking.app.core.design.ProgressTrack
import com.stopsmoking.app.core.design.Space
import com.stopsmoking.app.core.design.padded
import com.stopsmoking.app.core.design.signals
import com.stopsmoking.app.core.gamification.DailyMission
import com.stopsmoking.app.core.platform.KeepScreenOn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SECONDS = 60
private const val HALF_BREATH = 5

/** One minute at six breaths a minute. The mission is paid only when the minute is complete. */
@Composable
fun BreathingScreen(onClose: () -> Unit) {
    val model = smokingViewModel()
    var elapsed by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(false) }
    val scale = remember { Animatable(0.62f) }
    val inhale = (elapsed / HALF_BREATH) % 2 == 0

    LaunchedEffect(Unit) {
        while (elapsed < SECONDS) {
            if (elapsed % HALF_BREATH == 0) {
                val target = if ((elapsed / HALF_BREATH) % 2 == 0) 1f else 0.62f
                launch { scale.animateTo(target, tween(HALF_BREATH * 1000, easing = FastOutSlowInEasing)) }
            }
            delay(1000)
            elapsed++
        }
        done = true
        model.complete(DailyMission.BREATHING)
    }

    KeepScreenOn()
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = Space.xl, vertical = Space.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClose) { Icon(Icons.Rounded.Close, contentDescription = "Stop") }
            Spacer(Modifier.weight(1f))
            Chip(if (done) "${DailyMission.BREATHING.xp} XP earned" else "+${DailyMission.BREATHING.xp} XP when complete")
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BreathingLungs({ scale.value }, Modifier.widthIn(max = 320.dp).fillMaxWidth().aspectRatio(1f))
            Text(
                if (done) "The craving passes. You stayed." else if (inhale) "Breathe in" else "Breathe out",
                Modifier
                    .padding(top = Space.xl)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                "${elapsed / 60}:${(elapsed % 60).padded()} / 1:00",
                Modifier.padding(vertical = Space.s),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                if (done) "Come back whenever you need another minute."
                else if (inhale) "Let your chest rise slowly." else "Let it go, a little longer than feels natural.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
            if (done) {
                Button(onClose) { Text("Back to dashboard") }
            } else {
                ProgressTrack(elapsed / SECONDS.toFloat(), color = MaterialTheme.colorScheme.secondary, height = 10.dp)
            }
        }
    }
}

/** Lungs that fill with the breath, inside the ring they grow towards. */
@Composable
private fun BreathingLungs(scale: () -> Float, modifier: Modifier) {
    val fresh = MaterialTheme.signals.fresh
    Box(
        modifier.drawBehind {
            val full = size.minDimension / 2
            drawCircle(Brush.radialGradient(listOf(fresh.copy(alpha = 0.34f), fresh.copy(alpha = 0.05f)), center, full), full)
            drawCircle(fresh, full * scale() - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            drawCircle(fresh.copy(alpha = 0.3f), full - 1.dp.toPx(), style = Stroke(1.dp.toPx()))
        },
        contentAlignment = Alignment.Center,
    ) {
        MascotFigure(
            220.dp,
            Modifier.graphicsLayer {
                scaleX = scale()
                scaleY = scale()
            },
        )
    }
}
