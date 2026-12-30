package com.stopsmoking.app.feature.smoking.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** One point of the timeline, reached [after] that long without a cigarette. */
class RecoveryPoint(
    val after: Duration,
    val label: String,
    val title: String,
    val text: String,
    val sources: String,
)

/** What is known in general about stopping cigarettes. Links: docs/TECHNICAL.md. */
object Recovery {
    const val NOTE =
        "These times come from research on large groups of people. Your own body may be faster or slower, depending on " +
            "how long and how much you smoked, your age and your health. The lungs are drawings of the general " +
            "direction, not a picture of yours. Risks fall, but some damage, such as COPD, does not heal. " +
            "See a doctor about symptoms that worry you."

    const val SOURCES =
        "Sources: World Health Organization (WHO), NHS, US Centers for Disease Control and Prevention (CDC), " +
            "US National Cancer Institute (NCI), American Cancer Society (ACS), Cochrane. Where they give different " +
            "times, the text says so. Checked December 2026."

    val points = listOf(
        RecoveryPoint(
            20.minutes, "20 minutes", "Heart rate comes down",
            "Your heart rate and blood pressure begin to drop.",
            "WHO, CDC, NHS",
        ),
        RecoveryPoint(
            1.hours, "1 hour", "The clean-up starts",
            "Your body starts to get rid of the toxins from tobacco smoke.",
            "NHS",
        ),
        RecoveryPoint(
            2.hours, "2 hours", "The first cravings",
            "Cravings can start an hour or two after a cigarette. They come and go. Drink water, move, or take the " +
                "1-minute breathing pause.",
            "NCI",
        ),
        RecoveryPoint(
            4.hours, "4 hours", "Nicotine is falling",
            "Withdrawal can start within a few hours. Feeling restless or irritable now is common, and it passes.",
            "NHS",
        ),
        RecoveryPoint(
            8.hours, "8 hours", "Half the poison gas is gone",
            "The nicotine and carbon monoxide in your blood have dropped by about half.",
            "NHS",
        ),
        RecoveryPoint(
            12.hours, "12 hours", "More oxygen",
            "Carbon monoxide in the blood drops toward normal, so your blood can carry more oxygen. WHO gives " +
                "12 hours, the NHS 24 hours, and CDC several days.",
            "WHO, NHS, CDC",
        ),
        RecoveryPoint(
            1.days, "1 day", "Nicotine leaves the blood",
            "The nicotine level in your blood drops to zero, and your chance of a heart attack starts to go down. " +
                "You may feel tense today.",
            "CDC, NHS, NCI",
        ),
        RecoveryPoint(
            2.days, "2 days", "Taste and smell",
            "Food and scents may become stronger as taste and smell improve.",
            "NHS",
        ),
        RecoveryPoint(
            3.days, "3 days", "The hardest point",
            "Breathing may feel easier and energy may rise. Withdrawal usually peaks during these first 3 days, so " +
                "if today is hard, that is expected.",
            "NHS, NCI",
        ),
        RecoveryPoint(
            5.days, "5 days", "Smoke gas cleared",
            "After several days, carbon monoxide in the blood is at the level of someone who does not smoke, even by " +
                "the most careful estimate.",
            "CDC",
        ),
        RecoveryPoint(
            7.days, "1 week", "The worst week is behind you",
            "Withdrawal is usually strongest in the first week. Anger and irritability peak within it too.",
            "NHS, NCI",
        ),
        RecoveryPoint(
            14.days, "2 weeks", "Better circulation",
            "Between 2 and 12 weeks, circulation improves and the lungs work better. Stairs and walking may get easier.",
            "WHO, NHS",
        ),
        RecoveryPoint(
            21.days, "3 weeks", "Withdrawal fades",
            "Withdrawal lasts 3 to 4 weeks on average. Irritability often settles after 2 to 4 weeks.",
            "NHS, NCI",
        ),
        RecoveryPoint(
            28.days, "4 weeks", "Five times more likely",
            "People who reach 28 days without smoking are 5 times more likely to stay quit for good.",
            "NHS",
        ),
        RecoveryPoint(
            30.days, "1 month", "Less coughing",
            "From the first month on, coughing and shortness of breath begin to decrease.",
            "WHO, CDC",
        ),
        RecoveryPoint(
            42.days, "6 weeks", "A calmer mind",
            "In studies that followed people for at least 6 weeks, those who quit had less anxiety, depression and " +
                "stress than those who went on smoking.",
            "Cochrane",
        ),
        RecoveryPoint(
            60.days, "2 months", "Moving is easier",
            "You are in the middle of the weeks in which circulation and lung function improve. Running may feel easier.",
            "WHO, NHS",
        ),
        RecoveryPoint(
            90.days, "3 months", "Stronger lungs",
            "The 2 to 12 weeks in which circulation and lung function improve are complete. From now on, tiredness and " +
                "blocked sinuses may ease as well.",
            "WHO, NHS",
        ),
        RecoveryPoint(
            150.days, "5 months", "The lungs sweep themselves",
            "During the first months, the tiny hairs that move mucus out of the airways recover. That helps the lungs " +
                "stay clean and lowers the risk of infection.",
            "ACS",
        ),
        RecoveryPoint(
            180.days, "6 months", "Strong urges are rare",
            "In one study, only 13% of people still reported strong urges to smoke after 6 months. An occasional " +
                "mild craving is still normal.",
            "Psychopharmacology 2013, NCI",
        ),
        RecoveryPoint(
            270.days, "9 months", "Up to 10% more lung function",
            "Between 3 and 9 months, lung function can improve by about 10%, with less coughing and shortness of breath.",
            "NHS, WHO",
        ),
        RecoveryPoint(
            365.days, "1 year", "Heart risk cut in half",
            "Your added risk of coronary heart disease is about half that of someone who smokes. CDC places this " +
                "point later, at 3 to 6 years.",
            "WHO, NHS, CDC",
        ),
        RecoveryPoint(
            545.days, "1 year and a half", "Heart attack risk drops fast",
            "Between 1 and 2 years after quitting, the risk of a heart attack drops sharply.",
            "CDC",
        ),
        RecoveryPoint(
            730.days, "2 years", "The sharp drop is done",
            "You have passed the 1 to 2 years in which the risk of a heart attack falls fastest. It keeps falling.",
            "CDC",
        ),
        RecoveryPoint(
            1095.days, "3 years", "A safer heart",
            "Even by the more careful CDC estimate, the added risk of coronary heart disease halves between now and year 6.",
            "CDC",
        ),
        RecoveryPoint(
            1825.days, "5 years", "Stroke, mouth and throat",
            "Between 5 and 10 years, the added risk of cancers of the mouth, throat and voice box halves, and the " +
                "risk of a stroke goes down.",
            "CDC, WHO",
        ),
        RecoveryPoint(
            2190.days, "6 years", "Every estimate agrees",
            "WHO, the NHS and CDC now all agree: your added risk of coronary heart disease is half of what it was, or less.",
            "WHO, NHS, CDC",
        ),
        RecoveryPoint(
            3650.days, "10 years", "Lung cancer risk halves",
            "The risk of lung cancer falls to about half that of someone who smokes; CDC gives 10 to 15 years. The " +
                "risk of cancers of the bladder, esophagus and kidney goes down too.",
            "WHO, NHS, CDC",
        ),
        RecoveryPoint(
            5475.days, "15 years", "Heart of a non-smoker",
            "The risk of coronary heart disease is close to that of someone who does not smoke.",
            "WHO, NHS, CDC",
        ),
        RecoveryPoint(
            7300.days, "20 years", "Two decades of clean air",
            "The risk of cancers of the mouth, throat, voice box and pancreas is close to that of someone who does " +
                "not smoke, and the added risk of cervical cancer has halved.",
            "CDC",
        ),
    )

    /** The last point passed after [elapsed]; null during the first 20 minutes. */
    fun reached(elapsed: Duration): RecoveryPoint? = points.lastOrNull { elapsed >= it.after }
}

/** Where a streak stands among the points of the timeline. */
class Journey(private val elapsed: Duration) {
    /** The point being worked towards; the last one stays current once everything is reached. */
    val currentIndex: Int = Recovery.points.indexOfFirst { !isReached(it) }.takeIf { it >= 0 } ?: Recovery.points.lastIndex

    /** The current point and up to two after it. */
    val ahead: List<IndexedValue<RecoveryPoint>> get() = Recovery.points.withIndex().drop(currentIndex).take(3)

    fun isReached(point: RecoveryPoint): Boolean = elapsed >= point.after

    /** The way from the point before: 0 until that one is reached, 1 once this one is. */
    fun fraction(point: RecoveryPoint): Float {
        val from = Recovery.points.lastOrNull { it.after < point.after }?.after ?: Duration.ZERO
        return ((elapsed - from) / (point.after - from)).toFloat().coerceIn(0f, 1f)
    }
}
