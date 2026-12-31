package com.stopsmoking.app.feature.smoking.domain

import com.stopsmoking.app.core.streak.Milestone
import com.stopsmoking.app.core.streak.MilestoneLadder
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** The 28 badges. A month counts as 30 days and a year as 365, on every badge and on the timeline. */
object SmokeFreeMilestones : MilestoneLadder(
    listOf(
        Milestone(1.hours, 5),
        Milestone(2.hours, 5),
        Milestone(4.hours, 10),
        Milestone(8.hours, 10),
        Milestone(16.hours, 15),
        Milestone(1.days, 20),
        Milestone(2.days, 30),
        Milestone(3.days, 50),
        Milestone(4.days, 60),
        Milestone(5.days, 70),
        Milestone(6.days, 80),
        Milestone(7.days, 100),
        Milestone(14.days, 150),
        Milestone(21.days, 200),
        Milestone(30.days, 300),
        Milestone(60.days, 500),
        Milestone(90.days, 800),
        Milestone(120.days, 1000),
        Milestone(150.days, 1200),
        Milestone(180.days, 1500),
        Milestone(240.days, 1800),
        Milestone(300.days, 2200),
        Milestone(365.days, 3000),
        Milestone(455.days, 3500),
        Milestone(545.days, 4000),
        Milestone(730.days, 5000),
        Milestone(1460.days, 8000),
        Milestone(3650.days, 15000),
    ),
)
