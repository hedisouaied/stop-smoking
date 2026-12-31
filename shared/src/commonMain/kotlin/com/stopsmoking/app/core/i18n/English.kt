package com.stopsmoking.app.core.i18n

import com.stopsmoking.app.core.backup.BackupProblem
import com.stopsmoking.app.core.settings.ThemePreference
import com.stopsmoking.app.feature.smoking.domain.Organ
import com.stopsmoking.app.feature.smoking.domain.PartOfDay

object English : Strings() {
    override val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )
    override val shortMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sept", "Oct", "Nov", "Dec")

    private fun plural(count: Int, one: String, many: String = one + "s") = "$count ${if (count == 1) one else many}"

    override fun daysHours(days: Long, hours: Int) = "$days d $hours h"
    override fun onlyDays(days: Long) = "$days d"
    override fun hoursMinutes(hours: Int, minutes: Int) = "$hours h $minutes min"
    override fun onlyHours(hours: Int) = "$hours h"
    override fun onlyMinutes(minutes: Int) = "$minutes min"

    override val noChange = "No change"
    override fun fewer(percent: String) = "$percent fewer"
    override fun more(percent: String) = "$percent more"
    override val sameAsLastMonth = "Same as last month"
    override fun fewerThanLastMonth(percent: String) = "$percent fewer than last month"
    override fun moreThanLastMonth(percent: String) = "$percent more than last month"
    override fun cigarettes(count: Int) = plural(count, "cigarette")
    override val notTracked = "not tracked"
    override val notStarted = "not started"

    override val badges = mapOf(
        "1h" to BadgeText("1 hour", "It begins", "HOUR"),
        "2h" to BadgeText("2 hours", "Still here", "HOURS"),
        "4h" to BadgeText("4 hours", "Playing it cool", "HOURS"),
        "8h" to BadgeText("8 hours", "A quiet night", "HOURS"),
        "16h" to BadgeText("16 hours", "Bright side", "HOURS"),
        "1" to BadgeText("1 day", "First full day", "DAY"),
        "2" to BadgeText("2 days", "Smell the flowers", "DAYS"),
        "3" to BadgeText("3 days", "Through the storm", "DAYS"),
        "4" to BadgeText("4 days", "Everyday hero", "DAYS"),
        "5" to BadgeText("5 days", "Five stars", "DAYS"),
        "6" to BadgeText("6 days", "Almost a week", "DAYS"),
        "7" to BadgeText("1 week", "Golden week", "WEEK"),
        "14" to BadgeText("2 weeks", "In the rhythm", "WEEKS"),
        "21" to BadgeText("3 weeks", "Looking sharp", "WEEKS"),
        "30" to BadgeText("1 month", "Shining", "MONTH"),
        "60" to BadgeText("2 months", "Star level", "MONTHS"),
        "90" to BadgeText("3 months", "Graduate", "MONTHS"),
        "120" to BadgeText("4 months", "Light as air", "MONTHS"),
        "150" to BadgeText("5 months", "In full bloom", "MONTHS"),
        "180" to BadgeText("Half a year", "Guardian", "YEAR"),
        "240" to BadgeText("8 months", "Pure magic", "MONTHS"),
        "300" to BadgeText("10 months", "Flags out", "MONTHS"),
        "365" to BadgeText("1 year", "Crowned", "YEAR"),
        "455" to BadgeText("1 year 3 months", "Still celebrating", "+3 MONTHS"),
        "545" to BadgeText("1 year and a half", "Radiant", "YEARS"),
        "730" to BadgeText("2 years", "Royal hero", "YEARS"),
        "1460" to BadgeText("4 years", "High flyer", "YEARS"),
        "3650" to BadgeText("10 years", "Legend", "YEARS"),
    )

    override val phases = listOf(
        PhaseText("20 minutes", "Heart rate comes down", "Your heart rate and blood pressure begin to drop."),
        PhaseText("1 hour", "The clean-up starts", "Your body starts to get rid of the toxins from tobacco smoke."),
        PhaseText(
            "2 hours", "The first cravings",
            "Cravings can start an hour or two after a cigarette. They come and go. Drink water, move, or take the " +
                "1-minute breathing pause.",
        ),
        PhaseText(
            "4 hours", "Nicotine is falling",
            "Withdrawal can start within a few hours. Feeling restless or irritable now is common, and it passes.",
        ),
        PhaseText(
            "8 hours", "Half the poison gas is gone",
            "The nicotine and carbon monoxide in your blood have dropped by about half.",
        ),
        PhaseText(
            "12 hours", "More oxygen",
            "Carbon monoxide in the blood drops toward normal, so your blood can carry more oxygen. WHO gives " +
                "12 hours, the NHS 24 hours, and CDC several days.",
        ),
        PhaseText(
            "1 day", "Nicotine leaves the blood",
            "The nicotine level in your blood drops to zero, and your chance of a heart attack starts to go down. " +
                "You may feel tense today.",
        ),
        PhaseText("2 days", "Taste and smell", "Food and scents may become stronger as taste and smell improve."),
        PhaseText(
            "3 days", "The hardest point",
            "Breathing may feel easier and energy may rise. Withdrawal usually peaks during these first 3 days, so " +
                "if today is hard, that is expected.",
        ),
        PhaseText(
            "5 days", "Smoke gas cleared",
            "After several days, carbon monoxide in the blood is at the level of someone who does not smoke, even by " +
                "the most careful estimate.",
        ),
        PhaseText(
            "1 week", "The worst week is behind you",
            "Withdrawal is usually strongest in the first week. Anger and irritability peak within it too.",
        ),
        PhaseText(
            "2 weeks", "Better circulation",
            "Between 2 and 12 weeks, circulation improves and the lungs work better. Stairs and walking may get easier.",
        ),
        PhaseText(
            "3 weeks", "Withdrawal fades",
            "Withdrawal lasts 3 to 4 weeks on average. Irritability often settles after 2 to 4 weeks.",
        ),
        PhaseText(
            "4 weeks", "Five times more likely",
            "People who reach 28 days without smoking are 5 times more likely to stay quit for good.",
        ),
        PhaseText("1 month", "Less coughing", "From the first month on, coughing and shortness of breath begin to decrease."),
        PhaseText(
            "6 weeks", "A calmer mind",
            "In studies that followed people for at least 6 weeks, those who quit had less anxiety, depression and " +
                "stress than those who went on smoking.",
        ),
        PhaseText(
            "2 months", "Moving is easier",
            "You are in the middle of the weeks in which circulation and lung function improve. Running may feel easier.",
        ),
        PhaseText(
            "3 months", "Stronger lungs",
            "The 2 to 12 weeks in which circulation and lung function improve are complete. From now on, tiredness and " +
                "blocked sinuses may ease as well.",
        ),
        PhaseText(
            "5 months", "The lungs sweep themselves",
            "During the first months, the tiny hairs that move mucus out of the airways recover. That helps the lungs " +
                "stay clean and lowers the risk of infection.",
        ),
        PhaseText(
            "6 months", "Strong urges are rare",
            "In one study, only 13% of people still reported strong urges to smoke after 6 months. An occasional " +
                "mild craving is still normal.",
        ),
        PhaseText(
            "9 months", "Up to 10% more lung function",
            "Between 3 and 9 months, lung function can improve by about 10%, with less coughing and shortness of breath.",
        ),
        PhaseText(
            "1 year", "Heart risk cut in half",
            "Your added risk of coronary heart disease is about half that of someone who smokes. CDC places this " +
                "point later, at 3 to 6 years.",
        ),
        PhaseText(
            "1 year and a half", "Heart attack risk drops fast",
            "Between 1 and 2 years after quitting, the risk of a heart attack drops sharply.",
        ),
        PhaseText(
            "2 years", "The sharp drop is done",
            "You have passed the 1 to 2 years in which the risk of a heart attack falls fastest. It keeps falling.",
        ),
        PhaseText(
            "3 years", "A safer heart",
            "Even by the more careful CDC estimate, the added risk of coronary heart disease halves between now and year 6.",
        ),
        PhaseText(
            "5 years", "Stroke, mouth and throat",
            "Between 5 and 10 years, the added risk of cancers of the mouth, throat and voice box halves, and the " +
                "risk of a stroke goes down.",
        ),
        PhaseText(
            "6 years", "Every estimate agrees",
            "WHO, the NHS and CDC now all agree: your added risk of coronary heart disease is half of what it was, or less.",
        ),
        PhaseText(
            "10 years", "Lung cancer risk halves",
            "The risk of lung cancer falls to about half that of someone who smokes; CDC gives 10 to 15 years. The " +
                "risk of cancers of the bladder, esophagus and kidney goes down too.",
        ),
        PhaseText(
            "15 years", "Heart of a non-smoker",
            "The risk of coronary heart disease is close to that of someone who does not smoke.",
        ),
        PhaseText(
            "20 years", "Two decades of clean air",
            "The risk of cancers of the mouth, throat, voice box and pancreas is close to that of someone who does " +
                "not smoke, and the added risk of cervical cancer has halved.",
        ),
    )

    override val organTitles = mapOf(
        Organ.LUNGS to mapOf(3 to "Breathing may feel easier", 14 to "The lungs work better"),
        Organ.HEART to mapOf(1 to "Heart attack risk starts to fall"),
    )

    override val recoveryNote =
        "These times come from research on large groups of people. Your own body may be faster or slower, depending on " +
            "how long and how much you smoked, your age and your health. The lungs are drawings of the general " +
            "direction, not a picture of yours. Risks fall, but some damage, such as COPD, does not heal. " +
            "See a doctor about symptoms that worry you."
    override val recoverySources =
        "Sources: World Health Organization (WHO), NHS, US Centers for Disease Control and Prevention (CDC), " +
            "US National Cancer Institute (NCI), American Cancer Society (ACS), Cochrane. Where they give different " +
            "times, the text says so. Checked December 2026."

    override fun source(names: String) = "Source: $names"

    override val notificationChannel = "Badges and recovery phases"
    override fun badgeNotificationTitle(title: String) = "Badge earned: $title"
    override fun badgeNotificationText(label: String, xp: Int) = "$label without a cigarette, worth $xp XP."
    override fun phaseNotificationTitle(title: String) = "Recovery: $title"
    override fun phaseNotificationText(label: String, text: String) = "$label smoke-free. $text"

    override val loading = "Loading"
    override val back = "Back"
    override val cancel = "Cancel"
    override val undo = "Undo"
    override val done = "Done"
    override val now = "Now"

    override val dashboard = "Dashboard"
    override val badgesTab = "Badges"
    override val history = "History"
    override val historyTitle = "Streak history"
    override val analytics = "Analytics"
    override val settings = "Settings"
    override val showBadges = "Show badges"
    override val chooseYear = "Choose another year"
    override val registered = "Cigarette registered. A new streak starts now."
    override val started = "Your smoke-free time is running."
    override val undone = "Registration removed."
    override val undoExpired = "This cigarette is too old to undo."

    override fun xp(amount: Int) = "$amount XP"
    override fun plusXp(amount: Int) = "+$amount XP"
    override fun xpEarned(amount: Int) = "$amount XP earned"
    override fun xpInTotal(amount: Int) = "+$amount XP in total"
    override fun xpWhenComplete(amount: Int) = "+$amount XP when complete"
    override fun xpToGo(amount: Int) = "$amount XP to go. XP is never taken away."
    override fun level(level: Int) = "Level $level"
    override fun levelAndXp(level: Int, xp: Int) = "Lv. $level · $xp XP"

    override fun streakUnits(days: Long, hours: Int, minutes: Int) =
        if (days == 0L) "${if (hours == 1) "HOUR" else "HOURS"} · ${minutes.padded()} MIN"
        else "${if (days == 1L) "DAY" else "DAYS"} · ${hours.padded()}H ${minutes.padded()}M"
    override fun streakSpoken(days: Long, hours: Int, minutes: Int) =
        "Smoke-free for $days ${if (days == 1L) "day" else "days"}, $hours hours, $minutes minutes"
    override fun streakShort(days: Long, hours: Int, minutes: Int) = "${days}d ${hours.padded()}h ${minutes.padded()}m"
    override fun nextBadge(label: String, xp: Int) = "Next: $label (+$xp XP)"
    override val everyBadge = "Every badge earned"

    override val tagline = "Your body deserves better."
    override val afterCigarette = "Don't restart tomorrow. Restart now."
    override val motivation = listOf(
        tagline,
        "A craving is loud. That doesn't make it important.",
        "You don't have to quit forever today. Just skip the next one.",
        "You have outlasted every craving you didn't light.",
        "Bored and craving feel similar. Check which one it is.",
        "\"Just one\" has never once been just one.",
        "The cigarette will still be there tomorrow. So will your reasons to skip it.",
        "Your lungs work all day for you. Give them an easy shift.",
        "Coffee tastes better than you remember. Give it a few days.",
        "Leave the lighter at home. It won't miss you.",
        "One cigarette ends a streak. It doesn't erase the days before it.",
        "Every hour without smoke is an hour your body uses.",
    )

    override val startHint = "Start when you put it out. From that moment every smoke-free hour counts."
    override val start = "Start smoke-free now"
    override val plusOne = "+1 I smoked a cigarette"
    override val plusOneNote = "You can undo it for 1 hour"
    override fun lastCigarette(time: String) = "Last cigarette registered at $time"
    override val undoRegistration = "Undo registration"
    override val body = "Your body"
    override fun phaseOf(reached: Int, total: Int) = "$reached of $total phases"
    override fun of(organ: Organ) = when (organ) {
        Organ.LUNGS -> "Lungs"
        Organ.HEART -> "Heart"
        Organ.BRAIN -> "Brain"
    }
    override val nextPhase = "Next phase"
    override fun timeLeft(duration: String) = "$duration left"
    override val bodyNote = "General times after the last cigarette, not a check-up of your own body."
    override val missions = "Today's missions"
    override val commit = "Commit to today"
    override val commitNote = "Decide it once, then keep it"
    override val breathing = "1-minute breathing pause"
    override val breathingNote = "For when a craving shows up"
    override val smokeFreeDay = "Smoke-free day"
    override val smokeFreeDayNote = "Counts by itself at midnight"
    override val tomorrowAgain = "Available again tomorrow"
    override val doneToday = "Done for today"
    override val open = "Open"
    override fun yearSoFar(year: Int) = "$year so far"
    override fun dayOfYear(day: Int, days: Int) = "Day $day of $days"
    override fun yearSpoken(year: Int, free: Int, smoked: Int) =
        "Year $year: ${plural(free, "smoke-free day")}, ${plural(smoked, "day")} with a cigarette."
    override val smokeFree = "Smoke-free"
    override val smoked = "Smoked"
    override val atAGlance = "At a glance"
    override val longestStreak = "Longest streak"
    override val allTime = "All time"
    override val smokeFreeDays = "Smoke-free days"
    override fun ofTrackedDaysToday(days: Int) = "Of ${plural(days, "tracked day")}, today included"
    override val perDay = "Cigarettes per day"
    override fun averageIn(year: Int) = "Average in $year"
    override val today = "Today"
    override fun ofTotal(part: Int, total: Int) = "$part of $total"
    override val noLimitYet = "No daily limit set yet"
    override val overLimit = "Over your daily limit"
    override val atLimit = "At your daily limit"
    override fun leftBeforeLimit(count: Int) = "$count left before the limit"
    override val setLimit = "Set a daily limit"
    override val changeLimit = "Change the daily limit"

    override val limitTitle = "Daily limit"
    override val limitText = "The most cigarettes you allow yourself in a day. Lower it step by step on the way to zero."
    override val oneFewer = "One fewer"
    override val oneMore = "One more"
    override val saveLimit = "Save limit"
    override val removeLimit = "Remove the limit"

    override val timeline = "Timeline"
    override val smokeFreeBadges = "Smoke-free badges"
    override fun badgesLit(lit: Int, all: Int) = "$lit of $all lit"
    override val badgesNote =
        "Badges belong to the current streak. A cigarette puts them out; your XP, records and history stay."
    override val records = "Personal records"
    override val bestMonth = "Best month"
    override val bestMonthNeeds = "Needs one full tracked month"
    override val highestLevel = "Highest level"
    override fun badgeEarnedSpoken(date: String) = "earned $date"
    override fun badgeLockedSpoken(xp: Int) = "locked, worth $xp XP"
    override val importantNote = "Important note"
    override fun after(label: String) = "After $label"
    override fun reachedOn(date: String) = "Reached $date"

    override val previousStreaks = "Previous streaks"
    override val noStreaks = "No finished streaks"
    override val noStreaksText = "When a cigarette ends a streak, its start, end, length and best badge are kept here for good."
    override val historyStays = "Your streak history and XP always stay."
    override val runningNow = "Running now"
    override val active = "Active"
    override fun lastBadge(label: String) = "Last badge: $label"
    override val firstBadgeHint = "The first badge comes after 1 hour"
    override fun startedOn(date: String) = "Started $date"
    override fun fromTo(from: String, to: String) = "$from to $to"
    override val longestSoFar = "Longest streak so far"
    override fun timelinePoint(phase: PhaseText) = "Timeline: ${phase.label}, ${phase.title.lowercase()}"
    override val beforeFirstPoint = "Ended before the first point of the timeline"

    override val last14Days = "Last 14 days"
    override fun withinLimit(good: Int, days: Int) = "Within the limit on $good of ${plural(days, "day")}"
    override fun limit(max: Int) = "Limit $max"
    override val noLimitSet = "No daily limit set"
    override val showChart = "Show chart"
    override val showTable = "Show table"
    override val perMonth = "Cigarettes per month"
    override fun cigarettesIn(year: Int) = "Cigarettes in $year"
    override fun inTrackedDays(days: Int) = "In ${plural(days, "tracked day")}"
    override val timeBetween = "Time between two"
    override val timeBetweenNeeds = "Appears after two cigarettes"
    override val averageGap = "Average gap"
    override fun freeOfTracked(free: Int, days: Int) = "$free of ${plural(days, "tracked day")}"
    override val monthByMonth = "Month by month"
    override val monthByMonthNeeds = "This comparison needs a fully tracked month with at least one cigarette before it."
    override val sameDays = "Same number of days in both months"
    override val showLastThree = "Show the last three"
    override fun showAllMonths(count: Int) = "Show all $count months"
    override fun streaksIn(year: Int) = "Streaks in $year"
    override val averageStreak = "Average streak"
    override val averageStreakNeeds = "Appears after the first finished streak"
    override fun streaksEndedIn(year: Int) = "Streaks that ended in $year"
    override val dayStreaks = "Streaks of a day or more"
    override val dayStreaksNote = "Finished streaks"
    override val shorterStreaks = "Shorter streaks"
    override val shorterStreaksNote = "Ended within the first 24 hours"
    override val whenYouSmoke = "When you smoke"
    override fun of(part: PartOfDay) = when (part) {
        PartOfDay.MORNING -> "Morning"
        PartOfDay.AFTERNOON -> "Afternoon"
        PartOfDay.EVENING -> "Evening"
        PartOfDay.NIGHT -> "Night"
    }
    override fun hours(from: String, to: String) = "$from to $to"
    override val perYear = "Cigarettes per year"
    override val analyticsNote = "Every cigarette you skip counts. You've got this."

    override val stop = "Stop"
    override val breatheIn = "Breathe in"
    override val breatheOut = "Breathe out"
    override val breatheInHint = "Let your chest rise slowly."
    override val breatheOutHint = "Let it go, a little longer than feels natural."
    override val breatheDone = "The craving passes. You stayed."
    override val breatheDoneHint = "Come back whenever you need another minute."
    override val backToDashboard = "Back to dashboard"

    override val privacy = "Privacy"
    override val pin = "PIN"
    override val pinNote = "Six digits, asked when you open the app"
    override val biometric = "Fingerprint or face"
    override val biometricWithPin = "Your PIN stays available"
    override val biometricWithoutPin = "Your phone's screen lock stays available"
    override val biometricTurnOn = "Turn on biometric unlock"
    override val notifications = "Notifications"
    override val notificationsNote = "One notification for each you reach"
    override val notificationsBlocked = "Blocked by the phone. Tap to allow"
    override val notificationsBlockedMessage = "Notifications are blocked in the phone's settings."
    override val openSettings = "Open"
    override val language = "Language"
    override val appearance = "Appearance"
    override fun of(theme: ThemePreference) = when (theme) {
        ThemePreference.DARK -> "Dark"
        ThemePreference.LIGHT -> "Light"
        ThemePreference.SYSTEM -> "System"
    }
    override val yourData = "Your data"
    override val export = "Export a backup"
    override val exportNote = "Encrypted with a password you choose"
    override val restore = "Restore a backup"
    override val restoreNote = "Replaces everything in the app"
    override val clear = "Clear all data"
    override val clearNote = "Deletes every record and setting"
    override val privacyNote =
        "Everything stays on this phone. The app never uses the internet and has no account. The Analytics tab is " +
            "calculated here, from your own records."
    override val exportTitle = "Protect this backup"
    override val exportText = "The file cannot be opened without this password, and it cannot be recovered."
    override val exportConfirm = "Choose where to save"
    override val restoreTitle = "Restore this backup?"
    override val restoreText = "All records now in the app are replaced by the ones in the file."
    override val restoreConfirm = "Replace and restore"
    override val clearTitle = "Clear all data?"
    override val clearText =
        "Every smoking record, streak, badge, limit and setting is deleted from this phone. This cannot be undone."
    override val clearConfirm = "Delete everything"
    override val removePinTitle = "Remove the PIN?"
    override val removePinKeepsBiometric = "Biometric unlock stays on."
    override val removePinOpen = "Anyone holding this unlocked phone can then open the app."
    override val removePinConfirm = "Remove PIN"
    override val password = "Password"
    override fun passwordHint(characters: Int) = "At least $characters characters"
    override val passwordRepeat = "Repeat password"
    override val passwordDifferent = "The passwords differ"
    override val exportInterrupted = "The export was interrupted. Start it again."
    override val exportSaved = "Backup saved."
    override val exportFailed = "The file could not be written. Try another folder."
    override val restored = "Backup restored."
    override val restoreUnreadable = "The file could not be read. Nothing was changed."
    override fun of(problem: BackupProblem) = when (problem) {
        BackupProblem.NOT_A_BACKUP -> "This is not an $APP_NAME backup file."
        BackupProblem.NEWER_VERSION -> "This backup was made by a newer version of the app."
        BackupProblem.DAMAGED -> "This backup file is damaged."
        BackupProblem.WRONG_PASSWORD -> "Wrong password, or the backup file is damaged."
        BackupProblem.INVALID -> "The backup content is not valid."
    } + " Nothing was changed."
    override val cleared = "All data cleared."

    override val unlockTitle = "Unlock $APP_NAME"
    override val locked = "$APP_NAME is locked"
    override val unlock = "Unlock"
    override val enterPin = "Enter your PIN"
    override fun wrongPin(attemptsLeft: Int) = "Wrong PIN. ${plural(attemptsLeft, "try", "tries")} before a pause."
    override fun pinBlocked(wait: String) = "Too many wrong PINs. Try again in $wait."
    override val pinNoRecovery = "There is no way to recover a forgotten PIN."
    override fun choosePin(digits: Int) = "Choose a $digits-digit PIN"
    override val repeatPin = "Repeat the PIN"
    override val pinsDifferent = "The two PINs were different. Start again."
    override fun digitsEntered(entered: Int, all: Int) = "$entered of $all digits entered"
    override val checking = "Checking…"
    override val delete = "Delete"
    override val usePin = "Use PIN"
    override val useFingerprint = "Use fingerprint"
    override val addFingerprint = "Add a fingerprint in the phone's settings first"
    override fun useBiometric(name: String) = "Use $name"
    override fun turnOnBiometric(name: String) = "Turn on $name for this app in the iPhone's settings first"
}
