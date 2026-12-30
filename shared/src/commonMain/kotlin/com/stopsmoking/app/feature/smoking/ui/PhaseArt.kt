package com.stopsmoking.app.feature.smoking.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.stopsmoking.shared.resources.Res
import com.stopsmoking.shared.resources.phase_01
import com.stopsmoking.shared.resources.phase_02
import com.stopsmoking.shared.resources.phase_03
import com.stopsmoking.shared.resources.phase_04
import com.stopsmoking.shared.resources.phase_05
import com.stopsmoking.shared.resources.phase_06
import com.stopsmoking.shared.resources.phase_07
import com.stopsmoking.shared.resources.phase_08
import com.stopsmoking.shared.resources.phase_09
import com.stopsmoking.shared.resources.phase_10
import com.stopsmoking.shared.resources.phase_11
import com.stopsmoking.shared.resources.phase_12
import com.stopsmoking.shared.resources.phase_13
import com.stopsmoking.shared.resources.phase_14
import com.stopsmoking.shared.resources.phase_15
import com.stopsmoking.shared.resources.phase_16
import com.stopsmoking.shared.resources.phase_17
import com.stopsmoking.shared.resources.phase_18
import com.stopsmoking.shared.resources.phase_19
import com.stopsmoking.shared.resources.phase_20
import com.stopsmoking.shared.resources.phase_21
import com.stopsmoking.shared.resources.phase_22
import com.stopsmoking.shared.resources.phase_23
import com.stopsmoking.shared.resources.phase_24
import com.stopsmoking.shared.resources.phase_25
import com.stopsmoking.shared.resources.phase_26
import com.stopsmoking.shared.resources.phase_27
import com.stopsmoking.shared.resources.phase_28
import com.stopsmoking.shared.resources.phase_29
import com.stopsmoking.shared.resources.phase_30
import org.jetbrains.compose.resources.painterResource

/** The lungs at point [index] of the timeline: cleaner and happier with every one. A drawing, so it has no description. */
@Composable
fun PhaseArt(index: Int, modifier: Modifier = Modifier) = Image(painterResource(PHASES[index]), null, modifier)

/** One for each point of the timeline, in the same order. */
private val PHASES = listOf(
    Res.drawable.phase_01,
    Res.drawable.phase_02,
    Res.drawable.phase_03,
    Res.drawable.phase_04,
    Res.drawable.phase_05,
    Res.drawable.phase_06,
    Res.drawable.phase_07,
    Res.drawable.phase_08,
    Res.drawable.phase_09,
    Res.drawable.phase_10,
    Res.drawable.phase_11,
    Res.drawable.phase_12,
    Res.drawable.phase_13,
    Res.drawable.phase_14,
    Res.drawable.phase_15,
    Res.drawable.phase_16,
    Res.drawable.phase_17,
    Res.drawable.phase_18,
    Res.drawable.phase_19,
    Res.drawable.phase_20,
    Res.drawable.phase_21,
    Res.drawable.phase_22,
    Res.drawable.phase_23,
    Res.drawable.phase_24,
    Res.drawable.phase_25,
    Res.drawable.phase_26,
    Res.drawable.phase_27,
    Res.drawable.phase_28,
    Res.drawable.phase_29,
    Res.drawable.phase_30,
)
