package com.stopsmoking.app.feature.smoking.domain

import com.stopsmoking.app.core.streak.Milestone
import com.stopsmoking.app.core.streak.MilestoneLadder
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** The 28 badges. A month counts as 30 days and a year as 365, on every badge and on the timeline. */
object SmokeFreeMilestones : MilestoneLadder(
    listOf(
        Milestone(1.hours, "1 hour", "It begins", 5),
        Milestone(2.hours, "2 hours", "Still here", 5),
        Milestone(4.hours, "4 hours", "Playing it cool", 10),
        Milestone(8.hours, "8 hours", "A quiet night", 10),
        Milestone(16.hours, "16 hours", "Bright side", 15),
        Milestone(1.days, "1 day", "First full day", 20),
        Milestone(2.days, "2 days", "Smell the flowers", 30),
        Milestone(3.days, "3 days", "Through the storm", 50),
        Milestone(4.days, "4 days", "Everyday hero", 60),
        Milestone(5.days, "5 days", "Five stars", 70),
        Milestone(6.days, "6 days", "Almost a week", 80),
        Milestone(7.days, "1 week", "Golden week", 100),
        Milestone(14.days, "2 weeks", "In the rhythm", 150),
        Milestone(21.days, "3 weeks", "Looking sharp", 200),
        Milestone(30.days, "1 month", "Shining", 300),
        Milestone(60.days, "2 months", "Star level", 500),
        Milestone(90.days, "3 months", "Graduate", 800),
        Milestone(120.days, "4 months", "Light as air", 1000),
        Milestone(150.days, "5 months", "In full bloom", 1200),
        Milestone(180.days, "Half a year", "Guardian", 1500),
        Milestone(240.days, "8 months", "Pure magic", 1800),
        Milestone(300.days, "10 months", "Flags out", 2200),
        Milestone(365.days, "1 year", "Crowned", 3000),
        Milestone(455.days, "1 year 3 months", "Still celebrating", 3500),
        Milestone(545.days, "1 year and a half", "Radiant", 4000),
        Milestone(730.days, "2 years", "Royal hero", 5000),
        Milestone(1460.days, "4 years", "High flyer", 8000),
        Milestone(3650.days, "10 years", "Legend", 15000),
    ),
)
