package com.stopsmoking.app.core.notifications

import kotlin.time.Instant

/** How far the streak that began at [start] has been announced. */
data class Announced(val start: Instant, val until: Instant)
