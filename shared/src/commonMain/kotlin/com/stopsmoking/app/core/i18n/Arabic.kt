package com.stopsmoking.app.core.i18n

import com.stopsmoking.app.core.backup.BackupProblem
import com.stopsmoking.app.core.settings.ThemePreference
import com.stopsmoking.app.feature.smoking.domain.Organ
import com.stopsmoking.app.feature.smoking.domain.PartOfDay
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toLocalDateTime

/** Modern Standard Arabic with the digits 0 to 9, as written in Tunisia and the rest of the Maghreb. */
object Arabic : Strings() {
    override val rightToLeft = true
    override val medalScale = 1.4f

    override val months = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )
    override val shortMonths = months
    /** Several months share their first letter. */
    override fun monthInitial(value: YearMonth) = "${value.month.ordinal + 1}"
    override val decimalMark = ','

    /** An invisible mark that keeps signs such as + and % on the right side of their number. */
    private fun ltr(text: String) = "\u200E$text\u200E"

    /** Counted nouns: 1, 2, 3 to 10, 11 to 99 and round hundreds each have their own form. */
    private fun count(n: Int, one: String, two: String, few: String, many: String, hundred: String): String = when {
        n == 1 -> one
        n == 2 -> two
        n % 100 in 3..10 -> "$n $few"
        n % 100 in 11..99 -> "$n $many"
        else -> "$n $hundred"
    }

    private fun days(n: Int) = count(n, "يوم واحد", "يومان", "أيام", "يومًا", "يوم")
    private fun hoursOf(n: Int) = count(n, "ساعة واحدة", "ساعتان", "ساعات", "ساعة", "ساعة")
    private fun minutesOf(n: Int) = count(n, "دقيقة واحدة", "دقيقتان", "دقائق", "دقيقة", "دقيقة")

    /** After a preposition: the dual changes its ending. */
    private fun trackedDays(n: Int) =
        count(n, "يوم مسجَّل واحد", "يومين مسجَّلين", "أيام مسجَّلة", "يومًا مسجَّلًا", "يوم مسجَّل")
    private fun pointsWord(n: Int) = if (n % 100 in 3..10) "نقاط" else "نقطة"
    private fun points(n: Int) = "$n ${pointsWord(n)}"
    private fun plusPoints(n: Int) = "${ltr("+$n")} ${pointsWord(n)}"

    override fun dateTime(value: Instant, zone: TimeZone) =
        "${shortDate(value.toLocalDateTime(zone).date)}، ${clock(value, zone)}"
    override fun percent(value: Int) = ltr("$value%")

    override fun daysHours(days: Long, hours: Int) = "$days ي $hours س"
    override fun onlyDays(days: Long) = days(days.toInt())
    override fun hoursMinutes(hours: Int, minutes: Int) = "$hours س $minutes د"
    override fun onlyHours(hours: Int) = hoursOf(hours)
    override fun onlyMinutes(minutes: Int) = minutesOf(minutes)

    override val noChange = "دون تغيير"
    override fun fewer(percent: String) = "أقل بنسبة $percent"
    override fun more(percent: String) = "أكثر بنسبة $percent"
    override val sameAsLastMonth = "مثل الشهر الماضي"
    override fun fewerThanLastMonth(percent: String) = "أقل من الشهر الماضي بنسبة $percent"
    override fun moreThanLastMonth(percent: String) = "أكثر من الشهر الماضي بنسبة $percent"
    override fun cigarettes(count: Int) = count(count, "سيجارة واحدة", "سيجارتان", "سجائر", "سيجارة", "سيجارة")
    override val notTracked = "غير مسجَّل"
    override val notStarted = "لم يبدأ بعد"

    override val badges = mapOf(
        "1h" to BadgeText("ساعة واحدة", "ها قد بدأنا", "ساعة"),
        "2h" to BadgeText("ساعتان", "ما زلت هنا", "ساعة"),
        "4h" to BadgeText("4 ساعات", "بكل هدوء", "ساعات"),
        "8h" to BadgeText("8 ساعات", "ليلة هادئة", "ساعات"),
        "16h" to BadgeText("16 ساعة", "الجانب المشرق", "ساعة"),
        "1" to BadgeText("يوم واحد", "أول يوم كامل", "يوم"),
        "2" to BadgeText("يومان", "عطر الزهور", "يوم"),
        "3" to BadgeText("3 أيام", "عبور العاصفة", "أيام"),
        "4" to BadgeText("4 أيام", "بطل كل يوم", "أيام"),
        "5" to BadgeText("5 أيام", "خمس نجوم", "أيام"),
        "6" to BadgeText("6 أيام", "أسبوع تقريبًا", "أيام"),
        "7" to BadgeText("أسبوع واحد", "أسبوع ذهبي", "أسبوع"),
        "14" to BadgeText("أسبوعان", "على الإيقاع", "أسبوع"),
        "21" to BadgeText("3 أسابيع", "بكامل الأناقة", "أسابيع"),
        "30" to BadgeText("شهر واحد", "تألّق", "شهر"),
        "60" to BadgeText("شهران", "مستوى النجوم", "شهر"),
        "90" to BadgeText("3 أشهر", "التخرّج", "أشهر"),
        "120" to BadgeText("4 أشهر", "خفيف كالهواء", "أشهر"),
        "150" to BadgeText("5 أشهر", "في أوج التفتّح", "أشهر"),
        "180" to BadgeText("نصف سنة", "الملاك الحارس", "سنة"),
        "240" to BadgeText("8 أشهر", "سحر خالص", "أشهر"),
        "300" to BadgeText("10 أشهر", "ارفعوا الأعلام", "أشهر"),
        "365" to BadgeText("سنة واحدة", "التتويج", "سنة"),
        "455" to BadgeText("سنة و3 أشهر", "الاحتفال مستمر", "${ltr("+3")} أشهر"),
        "545" to BadgeText("سنة ونصف", "إشراق", "سنة"),
        "730" to BadgeText("سنتان", "بطل ملكي", "سنة"),
        "1460" to BadgeText("4 سنوات", "تحليق عالٍ", "سنوات"),
        "3650" to BadgeText("10 سنوات", "أسطورة", "سنوات"),
    )

    override val phases = listOf(
        PhaseText("20 دقيقة", "نبض القلب يهدأ", "يبدأ معدل ضربات قلبك وضغط دمك بالانخفاض."),
        PhaseText("ساعة واحدة", "بداية التنظيف", "يبدأ جسمك بالتخلص من سموم دخان التبغ."),
        PhaseText(
            "ساعتان", "أولى الرغبات",
            "قد تبدأ الرغبة في التدخين بعد ساعة أو ساعتين من آخر سيجارة، وهي تأتي وتذهب. اشرب الماء، أو تحرّك، أو خذ " +
                "استراحة التنفّس لدقيقة واحدة.",
        ),
        PhaseText(
            "4 ساعات", "النيكوتين ينخفض",
            "قد تبدأ أعراض الانسحاب خلال بضع ساعات. الشعور بالتوتر أو سرعة الانفعال الآن أمر شائع، وسيمرّ.",
        ),
        PhaseText(
            "8 ساعات", "زوال نصف الغاز السام",
            "انخفض النيكوتين وأول أكسيد الكربون في دمك إلى النصف تقريبًا.",
        ),
        PhaseText(
            "12 ساعة", "أكسجين أكثر",
            "ينخفض أول أكسيد الكربون في الدم نحو المستوى الطبيعي، فيستطيع دمك حمل أكسجين أكثر. تذكر منظمة الصحة العالمية " +
                "(WHO) مدة 12 ساعة، وNHS مدة 24 ساعة، وCDC عدة أيام.",
        ),
        PhaseText(
            "يوم واحد", "النيكوتين يغادر الدم",
            "ينخفض مستوى النيكوتين في دمك إلى الصفر، ويبدأ خطر إصابتك بنوبة قلبية بالتراجع. قد تشعر بالتوتر اليوم.",
        ),
        PhaseText(
            "يومان", "التذوّق والشم",
            "قد تصبح نكهة الطعام والروائح أقوى مع تحسّن حاستَي التذوّق والشم.",
        ),
        PhaseText(
            "3 أيام", "أصعب مرحلة",
            "قد يصبح التنفّس أسهل وقد تزداد طاقتك. تبلغ أعراض الانسحاب ذروتها عادةً خلال هذه الأيام الثلاثة الأولى، فإن كان " +
                "اليوم صعبًا فهذا متوقَّع.",
        ),
        PhaseText(
            "5 أيام", "زوال غاز الدخان",
            "بعد عدة أيام، يصبح أول أكسيد الكربون في الدم بمستوى شخص لا يدخّن، حتى وفق أكثر التقديرات حذرًا.",
        ),
        PhaseText(
            "أسبوع واحد", "أصعب أسبوع صار خلفك",
            "تكون أعراض الانسحاب عادةً في أشدّها خلال الأسبوع الأول، وفيه يبلغ الغضب وسرعة الانفعال ذروتهما أيضًا.",
        ),
        PhaseText(
            "أسبوعان", "دورة دموية أفضل",
            "بين أسبوعين و12 أسبوعًا، تتحسّن الدورة الدموية وتعمل الرئتان بشكل أفضل. قد يصبح صعود الدرج والمشي أسهل.",
        ),
        PhaseText(
            "3 أسابيع", "أعراض الانسحاب تتلاشى",
            "تستمر أعراض الانسحاب من 3 إلى 4 أسابيع في المتوسط. وغالبًا ما تهدأ سرعة الانفعال بعد أسبوعين إلى 4 أسابيع.",
        ),
        PhaseText(
            "4 أسابيع", "فرصتك أكبر بخمس مرات",
            "من يصل إلى 28 يومًا دون تدخين تزداد فرصته في الإقلاع نهائيًا بخمس مرات.",
        ),
        PhaseText(
            "شهر واحد", "سعال أقل",
            "ابتداءً من الشهر الأول، يبدأ السعال وضيق التنفّس بالتراجع.",
        ),
        PhaseText(
            "6 أسابيع", "ذهن أهدأ",
            "في دراسات تابعت أشخاصًا لمدة 6 أسابيع على الأقل، كان القلق والاكتئاب والتوتر أقل لدى من أقلعوا مقارنةً بمن " +
                "واصلوا التدخين.",
        ),
        PhaseText(
            "شهران", "الحركة أسهل",
            "أنت في منتصف الأسابيع التي تتحسّن فيها الدورة الدموية ووظائف الرئة. قد يبدو الجري أسهل.",
        ),
        PhaseText(
            "3 أشهر", "رئتان أقوى",
            "اكتملت الفترة من أسبوعين إلى 12 أسبوعًا التي تتحسّن فيها الدورة الدموية ووظائف الرئة. ومن الآن قد يخفّ أيضًا " +
                "التعب وانسداد الجيوب الأنفية.",
        ),
        PhaseText(
            "5 أشهر", "الرئتان تنظّفان نفسيهما",
            "خلال الأشهر الأولى، تتعافى الأهداب الدقيقة التي تُخرج المخاط من المجاري التنفسية. وهذا يساعد الرئتين على " +
                "البقاء نظيفتين ويقلّل خطر العدوى.",
        ),
        PhaseText(
            "6 أشهر", "الرغبة القوية نادرة",
            "في إحدى الدراسات، لم يذكر سوى ${ltr("13%")} من الأشخاص رغبة قوية في التدخين بعد 6 أشهر. والرغبة الخفيفة من " +
                "حين إلى آخر تبقى أمرًا طبيعيًا.",
        ),
        PhaseText(
            "9 أشهر", "تحسّن الرئة حتى ${ltr("10%")}",
            "بين 3 و9 أشهر، قد تتحسّن وظائف الرئة بنحو ${ltr("10%")}، مع سعال وضيق تنفّس أقل.",
        ),
        PhaseText(
            "سنة واحدة", "خطر القلب إلى النصف",
            "الخطر الإضافي لإصابتك بمرض القلب التاجي يعادل نحو نصف خطر شخص مدخّن. وتضع CDC هذه المرحلة لاحقًا، بين 3 و6 سنوات.",
        ),
        PhaseText(
            "سنة ونصف", "خطر النوبة القلبية يهبط",
            "بين سنة وسنتين بعد الإقلاع، ينخفض خطر الإصابة بنوبة قلبية انخفاضًا حادًا.",
        ),
        PhaseText(
            "سنتان", "اكتمل الانخفاض الحاد",
            "تجاوزت فترة السنة إلى السنتين التي ينخفض فيها خطر النوبة القلبية بأسرع وتيرة. وهو يواصل الانخفاض.",
        ),
        PhaseText(
            "3 سنوات", "قلب أكثر أمانًا",
            "حتى وفق تقدير CDC الأكثر حذرًا، ينخفض الخطر الإضافي لمرض القلب التاجي إلى النصف بين الآن والسنة السادسة.",
        ),
        PhaseText(
            "5 سنوات", "السكتة الدماغية والفم والحلق",
            "بين 5 و10 سنوات، ينخفض الخطر الإضافي لسرطانات الفم والحلق والحنجرة إلى النصف، ويتراجع خطر السكتة الدماغية.",
        ),
        PhaseText(
            "6 سنوات", "كل التقديرات متفقة",
            "تتفق الآن منظمة الصحة العالمية (WHO) وNHS وCDC: صار الخطر الإضافي لإصابتك بمرض القلب التاجي نصف ما كان عليه " +
                "أو أقل.",
        ),
        PhaseText(
            "10 سنوات", "خطر سرطان الرئة إلى النصف",
            "ينخفض خطر سرطان الرئة إلى نحو نصف خطر شخص مدخّن؛ وتذكر CDC مدة 10 إلى 15 سنة. كما يتراجع خطر سرطانات المثانة " +
                "والمريء والكلى.",
        ),
        PhaseText(
            "15 سنة", "قلب كقلب غير المدخّن",
            "يصبح خطر مرض القلب التاجي قريبًا من خطر شخص لا يدخّن.",
        ),
        PhaseText(
            "20 سنة", "عقدان من الهواء النقي",
            "يصبح خطر سرطانات الفم والحلق والحنجرة والبنكرياس قريبًا من خطر شخص لا يدخّن، وقد انخفض الخطر الإضافي لسرطان عنق " +
                "الرحم إلى النصف.",
        ),
    )

    override val organTitles = mapOf(
        Organ.LUNGS to mapOf(3 to "قد يصبح التنفس أسهل", 14 to "الرئتان تعملان بشكل أفضل"),
        Organ.HEART to mapOf(1 to "خطر النوبة القلبية يبدأ بالانخفاض"),
    )

    override val recoveryNote =
        "هذه المدد مأخوذة من أبحاث على مجموعات كبيرة من الناس. قد يكون جسمك أسرع أو أبطأ، بحسب مدة التدخين وكميته وعمرك " +
            "وصحتك. رسوم الرئتين تبيّن الاتجاه العام وليست صورة لرئتيك. تنخفض المخاطر، لكن بعض الأضرار، مثل مرض الانسداد " +
            "الرئوي المزمن، لا تُشفى. راجع الطبيب إذا كانت لديك أعراض تقلقك."
    override val recoverySources =
        "المصادر: منظمة الصحة العالمية (WHO)، هيئة الخدمات الصحية البريطانية (NHS)، المراكز الأمريكية لمكافحة الأمراض " +
            "والوقاية منها (CDC)، المعهد الوطني الأمريكي للسرطان (NCI)، الجمعية الأمريكية للسرطان (ACS)، كوكرين " +
            "(Cochrane). وحيث تختلف المدد بينها يذكر النص ذلك. تاريخ المراجعة: ديسمبر 2026."

    override fun source(names: String) = "المصدر: ${names.replace(", ", "، ")}"

    override val notificationChannel = "الشارات ومراحل التعافي"
    override fun badgeNotificationTitle(title: String) = "شارة جديدة: $title"
    override fun badgeNotificationText(label: String, xp: Int) = "$label دون سيجارة، مقابل ${points(xp)}."
    override fun phaseNotificationTitle(title: String) = "التعافي: $title"
    override fun phaseNotificationText(label: String, text: String) = "$label دون تدخين. $text"

    override val loading = "جارٍ التحميل"
    override val back = "رجوع"
    override val cancel = "إلغاء"
    override val undo = "تراجع"
    override val done = "تم"
    override val now = "الآن"

    override val dashboard = "الرئيسية"
    override val badgesTab = "الشارات"
    override val history = "السجل"
    override val historyTitle = "سجل السلاسل"
    override val analytics = "الإحصاءات"
    override val settings = "الإعدادات"
    override val showBadges = "عرض الشارات"
    override val chooseYear = "اختيار سنة أخرى"
    override val registered = "تم تسجيل السيجارة. تبدأ الآن سلسلة جديدة."
    override val started = "بدأ وقتك دون تدخين."
    override val undone = "تم حذف التسجيل."
    override val undoExpired = "مضى وقت طويل على هذه السيجارة، لا يمكن التراجع عنها."

    override fun xp(amount: Int) = points(amount)
    override fun plusXp(amount: Int) = plusPoints(amount)
    override fun xpEarned(amount: Int) = "كسبت ${points(amount)}"
    override fun xpInTotal(amount: Int) = "المجموع ${plusPoints(amount)}"
    override fun xpWhenComplete(amount: Int) = "${plusPoints(amount)} عند الإكمال"
    override fun xpToGo(amount: Int) = "بقي ${points(amount)}. النقاط لا تُسحب أبدًا."
    override fun level(level: Int) = "المستوى $level"
    override fun levelAndXp(level: Int, xp: Int) = "المستوى $level · ${points(xp)}"

    override fun streakUnits(days: Long, hours: Int, minutes: Int) =
        if (days == 0L) "${if (hours in 3..10) "ساعات" else "ساعة"} · ${minutes.padded()} دقيقة"
        else "${if (days % 100 in 3..10) "أيام" else "يوم"} · ${hours.padded()} س ${minutes.padded()} د"
    override fun streakSpoken(days: Long, hours: Int, minutes: Int) =
        "دون تدخين منذ: ${days(days.toInt())}، ${hoursOf(hours)}، ${minutesOf(minutes)}"
    override fun streakShort(days: Long, hours: Int, minutes: Int) = "$days ي ${hours.padded()} س ${minutes.padded()} د"
    override fun nextBadge(label: String, xp: Int) = "التالية: $label (${plusPoints(xp)})"
    override val everyBadge = "حصلت على كل الشارات"

    override val tagline = "جسمك يستحق الأفضل."
    override val afterCigarette = "لا تبدأ من جديد غدًا. ابدأ الآن."
    override val motivation = listOf(
        tagline,
        "الرغبة صوتها عالٍ، لكن هذا لا يجعلها مهمة.",
        "ليس عليك الإقلاع إلى الأبد اليوم. فقط تجاوز السيجارة التالية.",
        "لقد صمدت أمام كل رغبة لم تُشعلها.",
        "الملل والرغبة متشابهان. تحقّق أيهما تشعر به.",
        "«واحدة فقط» لم تكن يومًا واحدة فقط.",
        "ستبقى السيجارة موجودة غدًا، وكذلك أسبابك لتركها.",
        "رئتاك تعملان من أجلك طوال اليوم. امنحهما يومًا سهلًا.",
        "طعم القهوة أفضل مما تتذكّر. انتظر بضعة أيام.",
        "اترك الولّاعة في البيت. لن تشتاق إليك.",
        "سيجارة واحدة تنهي السلسلة، لكنها لا تمحو الأيام التي سبقتها.",
        "كل ساعة دون دخان هي ساعة يستفيد منها جسمك.",
    )

    override val startHint = "ابدأ عند إطفاء آخر سيجارة. من تلك اللحظة، كل ساعة دون تدخين تُحسب."
    override val start = "ابدأ الآن دون تدخين"
    override val plusOne = "${ltr("+1")} دخّنت سيجارة"
    override val plusOneNote = "يمكنك التراجع خلال ساعة"
    override fun lastCigarette(time: String) = "آخر سيجارة سُجّلت في $time"
    override val undoRegistration = "التراجع عن التسجيل"
    override val body = "جسمك"
    override fun phaseOf(reached: Int, total: Int) = "$reached من $total مرحلة"
    override fun of(organ: Organ) = when (organ) {
        Organ.LUNGS -> "الرئتان"
        Organ.HEART -> "القلب"
        Organ.BRAIN -> "الدماغ"
    }
    override val nextPhase = "المرحلة التالية"
    override fun timeLeft(duration: String) = "المتبقي: $duration"
    override val bodyNote = "مدد عامة بعد آخر سيجارة، وليست فحصًا لجسمك."
    override val missions = "مهام اليوم"
    override val commit = "ألتزم اليوم"
    override val commitNote = "قرّر مرة واحدة، ثم اثبت"
    override val breathing = "استراحة تنفّس لدقيقة واحدة"
    override val breathingNote = "عندما تأتي الرغبة في التدخين"
    override val smokeFreeDay = "يوم دون تدخين"
    override val smokeFreeDayNote = "يُحتسب تلقائيًا عند منتصف الليل"
    override val tomorrowAgain = "متاح من جديد غدًا"
    override val doneToday = "تم لهذا اليوم"
    override val open = "لم يتم بعد"
    override fun yearSoFar(year: Int) = "$year حتى الآن"
    override fun dayOfYear(day: Int, days: Int) = "اليوم $day من $days"
    override fun yearSpoken(year: Int, free: Int, smoked: Int) =
        "سنة $year. دون تدخين: ${days(free)}. مع سيجارة: ${days(smoked)}."
    override val smokeFree = "دون تدخين"
    override val smoked = "مع تدخين"
    override val atAGlance = "نظرة سريعة"
    override val longestStreak = "أطول سلسلة"
    override val allTime = "منذ البداية"
    override val smokeFreeDays = "أيام دون تدخين"
    override fun ofTrackedDaysToday(days: Int) = "من أصل ${trackedDays(days)}، مع اليوم"
    override val perDay = "السجائر في اليوم"
    override fun averageIn(year: Int) = "المتوسط في $year"
    override val today = "اليوم"
    override fun ofTotal(part: Int, total: Int) = "$part من $total"
    override val noLimitYet = "لم يُحدَّد حد يومي بعد"
    override val overLimit = "تجاوزت حدك اليومي"
    override val atLimit = "بلغت حدك اليومي"
    override fun leftBeforeLimit(count: Int) = "بقي $count قبل بلوغ الحد"
    override val setLimit = "تحديد حد يومي"
    override val changeLimit = "تغيير الحد اليومي"

    override val limitTitle = "الحد اليومي"
    override val limitText = "أكبر عدد من السجائر تسمح به لنفسك في اليوم. خفّضه خطوة بخطوة حتى الصفر."
    override val oneFewer = "أقل بواحدة"
    override val oneMore = "أكثر بواحدة"
    override val saveLimit = "حفظ الحد"
    override val removeLimit = "إزالة الحد"

    override val timeline = "المراحل"
    override val smokeFreeBadges = "شارات دون تدخين"
    override fun badgesLit(lit: Int, all: Int) = "$lit من $all"
    override val badgesNote = "الشارات تخص السلسلة الحالية. السيجارة تطفئها، أما نقاطك وأرقامك القياسية وسجلك فتبقى."
    override val records = "أرقامك القياسية"
    override val bestMonth = "أفضل شهر"
    override val bestMonthNeeds = "يتطلب شهرًا كاملًا مسجَّلًا"
    override val highestLevel = "أعلى مستوى"
    override fun badgeEarnedSpoken(date: String) = "حصلت عليها في $date"
    override fun badgeLockedSpoken(xp: Int) = "مقفلة، قيمتها ${points(xp)}"
    override val importantNote = "ملاحظة مهمة"
    override fun after(label: String) = "بعد " + when (label) {
        "ساعتان" -> "ساعتين"
        "يومان" -> "يومين"
        "أسبوعان" -> "أسبوعين"
        "شهران" -> "شهرين"
        "سنتان" -> "سنتين"
        else -> label
    }
    override fun reachedOn(date: String) = "تحققت في $date"

    override val previousStreaks = "السلاسل السابقة"
    override val noStreaks = "لا توجد سلاسل منتهية"
    override val noStreaksText = "عندما تنهي سيجارة سلسلةً ما، تُحفظ هنا بدايتها ونهايتها ومدتها وأفضل شارة فيها."
    override val historyStays = "سجلك ونقاطك تبقى دائمًا."
    override val runningNow = "السلسلة الحالية"
    override val active = "مستمرة"
    override fun lastBadge(label: String) = "آخر شارة: $label"
    override val firstBadgeHint = "الشارة الأولى بعد ساعة واحدة"
    override fun startedOn(date: String) = "بدأت في $date"
    override fun fromTo(from: String, to: String) = "من $from إلى $to"
    override val longestSoFar = "أطول سلسلة حتى الآن"
    override fun timelinePoint(phase: PhaseText) = "المرحلة: ${phase.label}، ${phase.title}"
    override val beforeFirstPoint = "انتهت قبل المرحلة الأولى"

    override val last14Days = "آخر 14 يومًا"
    override fun withinLimit(good: Int, days: Int) = "ضمن الحد: $good من $days"
    override fun limit(max: Int) = "الحد $max"
    override val noLimitSet = "لم يُحدَّد حد يومي"
    override val showChart = "عرض الرسم"
    override val showTable = "عرض الجدول"
    override val perMonth = "السجائر في الشهر"
    override fun cigarettesIn(year: Int) = "السجائر في $year"
    override fun inTrackedDays(days: Int) = "خلال ${trackedDays(days)}"
    override val timeBetween = "الوقت بين سيجارتين"
    override val timeBetweenNeeds = "يظهر بعد سيجارتين"
    override val averageGap = "متوسط الفاصل"
    override fun freeOfTracked(free: Int, days: Int) = "$free من أصل ${trackedDays(days)}"
    override val monthByMonth = "شهرًا بشهر"
    override val monthByMonthNeeds = "تتطلب هذه المقارنة شهرًا سابقًا مسجَّلًا بالكامل وفيه سيجارة واحدة على الأقل."
    override val sameDays = "عدد الأيام نفسه في الشهرين"
    override val showLastThree = "عرض آخر ثلاثة"
    override fun showAllMonths(count: Int) = "عرض كل الأشهر ($count)"
    override fun streaksIn(year: Int) = "السلاسل في $year"
    override val averageStreak = "متوسط السلسلة"
    override val averageStreakNeeds = "يظهر بعد انتهاء أول سلسلة"
    override fun streaksEndedIn(year: Int) = "السلاسل التي انتهت في $year"
    override val dayStreaks = "سلاسل ليوم أو أكثر"
    override val dayStreaksNote = "السلاسل المنتهية"
    override val shorterStreaks = "سلاسل أقصر"
    override val shorterStreaksNote = "انتهت خلال أول 24 ساعة"
    override val whenYouSmoke = "متى تدخّن"
    override fun of(part: PartOfDay) = when (part) {
        PartOfDay.MORNING -> "الصباح"
        PartOfDay.AFTERNOON -> "بعد الظهر"
        PartOfDay.EVENING -> "المساء"
        PartOfDay.NIGHT -> "الليل"
    }
    override fun hours(from: String, to: String) = "من $from إلى $to"
    override val perYear = "السجائر في السنة"
    override val analyticsNote = "كل سيجارة تتركها لها قيمة. أنت قادر على ذلك."

    override val stop = "إيقاف"
    override val breatheIn = "شهيق"
    override val breatheOut = "زفير"
    override val breatheInHint = "دع صدرك يرتفع ببطء."
    override val breatheOutHint = "أخرج الهواء، أطول قليلًا من المعتاد."
    override val breatheDone = "الرغبة تمرّ. وأنت صمدت."
    override val breatheDoneHint = "عُد كلما احتجت إلى دقيقة أخرى."
    override val backToDashboard = "العودة إلى الرئيسية"
    override fun timer(elapsed: Int, total: Int) = ltr(super.timer(elapsed, total))

    override val privacy = "الخصوصية"
    override val pin = "رمز PIN"
    override val pinNote = "ستة أرقام، تُطلب عند فتح التطبيق"
    override val biometric = "البصمة أو الوجه"
    override val biometricWithPin = "يبقى رمز PIN متاحًا"
    override val biometricWithoutPin = "يبقى قفل شاشة هاتفك متاحًا"
    override val biometricTurnOn = "تفعيل الفتح بالبصمة أو الوجه"
    override val notifications = "الإشعارات"
    override val notificationsNote = "إشعار واحد عند بلوغ كل منها"
    override val notificationsBlocked = "يحظرها الهاتف. اضغط للسماح بها"
    override val notificationsBlockedMessage = "الإشعارات محظورة في إعدادات الهاتف."
    override val openSettings = "فتح"
    override val language = "اللغة"
    override val appearance = "المظهر"
    override fun of(theme: ThemePreference) = when (theme) {
        ThemePreference.DARK -> "داكن"
        ThemePreference.LIGHT -> "فاتح"
        ThemePreference.SYSTEM -> "النظام"
    }
    override val yourData = "بياناتك"
    override val export = "تصدير نسخة احتياطية"
    override val exportNote = "مشفّرة بكلمة مرور تختارها"
    override val restore = "استعادة نسخة احتياطية"
    override val restoreNote = "تستبدل كل ما في التطبيق"
    override val clear = "مسح كل البيانات"
    override val clearNote = "يحذف كل السجلات والإعدادات"
    override val privacyNote =
        "كل شيء يبقى على هذا الهاتف. لا يستخدم التطبيق الإنترنت أبدًا ولا يحتاج إلى حساب. تُحسب الإحصاءات هنا من سجلاتك أنت."
    override val exportTitle = "حماية هذه النسخة"
    override val exportText = "لا يمكن فتح الملف دون كلمة المرور هذه، ولا يمكن استرجاعها."
    override val exportConfirm = "اختيار مكان الحفظ"
    override val restoreTitle = "استعادة هذه النسخة؟"
    override val restoreText = "تُستبدل كل السجلات الموجودة في التطبيق بما في الملف."
    override val restoreConfirm = "استبدال واستعادة"
    override val clearTitle = "مسح كل البيانات؟"
    override val clearText = "تُحذف من هذا الهاتف كل السجلات والسلاسل والشارات والحدود والإعدادات. لا يمكن التراجع عن ذلك."
    override val clearConfirm = "حذف كل شيء"
    override val removePinTitle = "إزالة رمز PIN؟"
    override val removePinKeepsBiometric = "يبقى الفتح بالبصمة أو الوجه مفعّلًا."
    override val removePinOpen = "عندها يستطيع أي شخص يحمل هذا الهاتف وهو مفتوح أن يفتح التطبيق."
    override val removePinConfirm = "إزالة الرمز"
    override val password = "كلمة المرور"
    override fun passwordHint(characters: Int) =
        "على الأقل " + count(characters, "حرف واحد", "حرفان", "أحرف", "حرفًا", "حرف")
    override val passwordRepeat = "تكرار كلمة المرور"
    override val passwordDifferent = "كلمتا المرور مختلفتان"
    override val exportInterrupted = "توقّف التصدير. ابدأ من جديد."
    override val exportSaved = "تم حفظ النسخة الاحتياطية."
    override val exportFailed = "تعذّرت كتابة الملف. جرّب مجلدًا آخر."
    override val restored = "تمت استعادة النسخة الاحتياطية."
    override val restoreUnreadable = "تعذّرت قراءة الملف. لم يتغيّر شيء."
    override fun of(problem: BackupProblem) = when (problem) {
        BackupProblem.NOT_A_BACKUP -> "هذا ليس ملف نسخة احتياطية من $APP_NAME."
        BackupProblem.NEWER_VERSION -> "أُنشئت هذه النسخة بإصدار أحدث من التطبيق."
        BackupProblem.DAMAGED -> "ملف النسخة الاحتياطية تالف."
        BackupProblem.WRONG_PASSWORD -> "كلمة المرور خاطئة، أو الملف تالف."
        BackupProblem.INVALID -> "محتوى النسخة الاحتياطية غير صالح."
    } + " لم يتغيّر شيء."
    override val cleared = "تم مسح كل البيانات."

    override val unlockTitle = "فتح قفل $APP_NAME"
    override val locked = "تطبيق $APP_NAME مقفل"
    override val unlock = "فتح القفل"
    override val enterPin = "أدخل رمز PIN"
    override fun wrongPin(attemptsLeft: Int) =
        "الرمز خاطئ. المحاولات المتبقية قبل التوقف المؤقت: $attemptsLeft."
    override fun pinBlocked(wait: String) = "محاولات خاطئة كثيرة. الوقت المتبقي قبل المحاولة من جديد: $wait."
    override val pinNoRecovery = "لا يمكن استرجاع رمز PIN إذا نسيته."
    override fun choosePin(digits: Int) = "اختر رمزًا من $digits أرقام"
    override val repeatPin = "أعد إدخال الرمز"
    override val pinsDifferent = "الرمزان مختلفان. ابدأ من جديد."
    override fun digitsEntered(entered: Int, all: Int) = "أُدخل $entered من $all أرقام"
    override val checking = "جارٍ التحقق…"
    override val delete = "حذف"
    override val usePin = "استخدام رمز PIN"
    override val useFingerprint = "استخدام البصمة"
    override val addFingerprint = "أضف بصمة في إعدادات الهاتف أولًا"
    override fun useBiometric(name: String) = "استخدام $name"
    override fun turnOnBiometric(name: String) = "فعّل $name لهذا التطبيق في إعدادات iPhone أولًا"
}
