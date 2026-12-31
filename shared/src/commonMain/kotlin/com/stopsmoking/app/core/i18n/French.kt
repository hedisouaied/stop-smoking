package com.stopsmoking.app.core.i18n

import com.stopsmoking.app.core.backup.BackupProblem
import com.stopsmoking.app.core.settings.ThemePreference
import com.stopsmoking.app.feature.smoking.domain.Organ
import com.stopsmoking.app.feature.smoking.domain.PartOfDay
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Speaks to the user as "tu". A space before : ? ! % is written as one that never breaks a line. */
object French : Strings() {
    override val months = listOf(
        "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
        "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre",
    )
    override val shortMonths = listOf(
        "janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc.",
    )
    override val decimalMark = ','

    /** Zero is singular in French. */
    private fun plural(count: Int, one: String, many: String = one + "s") = "$count ${if (count < 2) one else many}"

    override fun dateTime(value: Instant, zone: TimeZone) =
        "${shortDate(value.toLocalDateTime(zone).date)} à ${clock(value, zone)}"
    override fun day(value: Int) = if (value == 1) "1er" else "$value"
    override fun percent(value: Int) = "$value %"

    override fun daysHours(days: Long, hours: Int) = "$days j $hours h"
    override fun onlyDays(days: Long) = "$days j"
    override fun hoursMinutes(hours: Int, minutes: Int) = "$hours h $minutes min"
    override fun onlyHours(hours: Int) = "$hours h"
    override fun onlyMinutes(minutes: Int) = "$minutes min"

    override val noChange = "Sans changement"
    override fun fewer(percent: String) = "$percent de moins"
    override fun more(percent: String) = "$percent de plus"
    override val sameAsLastMonth = "Comme le mois dernier"
    override fun fewerThanLastMonth(percent: String) = "$percent de moins que le mois dernier"
    override fun moreThanLastMonth(percent: String) = "$percent de plus que le mois dernier"
    override fun cigarettes(count: Int) = plural(count, "cigarette")
    override val notTracked = "non suivi"
    override val notStarted = "pas commencé"

    override val badges = mapOf(
        "1h" to BadgeText("1 heure", "C'est parti", "HEURE"),
        "2h" to BadgeText("2 heures", "Toujours là", "HEURES"),
        "4h" to BadgeText("4 heures", "Tranquille", "HEURES"),
        "8h" to BadgeText("8 heures", "Une nuit paisible", "HEURES"),
        "16h" to BadgeText("16 heures", "Du bon côté", "HEURES"),
        "1" to BadgeText("1 jour", "Première journée", "JOUR"),
        "2" to BadgeText("2 jours", "Le parfum des fleurs", "JOURS"),
        "3" to BadgeText("3 jours", "Dans la tempête", "JOURS"),
        "4" to BadgeText("4 jours", "Héros du quotidien", "JOURS"),
        "5" to BadgeText("5 jours", "Cinq étoiles", "JOURS"),
        "6" to BadgeText("6 jours", "Presque une semaine", "JOURS"),
        "7" to BadgeText("1 semaine", "Semaine en or", "SEMAINE"),
        "14" to BadgeText("2 semaines", "Dans le rythme", "SEMAINES"),
        "21" to BadgeText("3 semaines", "La grande classe", "SEMAINES"),
        "30" to BadgeText("1 mois", "Éclatant", "MOIS"),
        "60" to BadgeText("2 mois", "Niveau star", "MOIS"),
        "90" to BadgeText("3 mois", "Diplôme en poche", "MOIS"),
        "120" to BadgeText("4 mois", "Léger comme l'air", "MOIS"),
        "150" to BadgeText("5 mois", "En pleine floraison", "MOIS"),
        "180" to BadgeText("6 mois", "Ange gardien", "AN"),
        "240" to BadgeText("8 mois", "Pure magie", "MOIS"),
        "300" to BadgeText("10 mois", "Les drapeaux sont de sortie", "MOIS"),
        "365" to BadgeText("1 an", "Couronne méritée", "AN"),
        "455" to BadgeText("1 an et 3 mois", "La fête continue", "+3 MOIS"),
        "545" to BadgeText("1 an et demi", "Rayonnant", "AN"),
        "730" to BadgeText("2 ans", "Héros royal", "ANS"),
        "1460" to BadgeText("4 ans", "Haut vol", "ANS"),
        "3650" to BadgeText("10 ans", "Légende", "ANS"),
    )

    override val phases = listOf(
        PhaseText("20 minutes", "Le cœur ralentit", "Ta fréquence cardiaque et ta tension artérielle commencent à baisser."),
        PhaseText(
            "1 heure", "Le nettoyage commence",
            "Ton corps commence à éliminer les toxines de la fumée de tabac.",
        ),
        PhaseText(
            "2 heures", "Les premières envies",
            "Les envies de fumer peuvent apparaître une heure ou deux après une cigarette. Elles vont et viennent. " +
                "Bois de l'eau, bouge ou fais la pause respiration d'une minute.",
        ),
        PhaseText(
            "4 heures", "La nicotine baisse",
            "Le manque peut commencer au bout de quelques heures. Se sentir agité ou irritable à ce stade est " +
                "courant, et cela passe.",
        ),
        PhaseText(
            "8 heures", "Moitié moins de gaz toxique",
            "La nicotine et le monoxyde de carbone dans ton sang ont diminué d'environ la moitié.",
        ),
        PhaseText(
            "12 heures", "Plus d'oxygène",
            "Le monoxyde de carbone dans le sang revient vers la normale, et ton sang peut transporter plus " +
                "d'oxygène. L'OMS indique 12 heures, le NHS 24 heures et les CDC plusieurs jours.",
        ),
        PhaseText(
            "1 jour", "La nicotine quitte le sang",
            "Le taux de nicotine dans ton sang tombe à zéro, et ton risque d'infarctus commence à diminuer. Tu peux " +
                "ressentir de la tension aujourd'hui.",
        ),
        PhaseText(
            "2 jours", "Le goût et l'odorat",
            "Les aliments et les odeurs peuvent paraître plus intenses, car le goût et l'odorat s'améliorent.",
        ),
        PhaseText(
            "3 jours", "Le moment le plus dur",
            "Tu respires peut-être plus facilement, avec plus d'énergie. Le manque est généralement le plus fort " +
                "pendant ces 3 premiers jours : si c'est difficile aujourd'hui, c'est normal.",
        ),
        PhaseText(
            "5 jours", "Le gaz toxique est parti",
            "Après plusieurs jours, le monoxyde de carbone dans le sang est au niveau de celui d'une personne qui ne " +
                "fume pas, même selon l'estimation la plus prudente.",
        ),
        PhaseText(
            "1 semaine", "La pire semaine est derrière toi",
            "Le manque est généralement le plus fort la première semaine. La colère et l'irritabilité y atteignent " +
                "aussi leur maximum.",
        ),
        PhaseText(
            "2 semaines", "Une meilleure circulation",
            "Entre 2 et 12 semaines, la circulation s'améliore et les poumons fonctionnent mieux. Monter les " +
                "escaliers et marcher peuvent devenir plus faciles.",
        ),
        PhaseText(
            "3 semaines", "Le manque s'estompe",
            "Le manque dure en moyenne 3 à 4 semaines. L'irritabilité se calme souvent après 2 à 4 semaines.",
        ),
        PhaseText(
            "4 semaines", "Cinq fois plus de chances",
            "Les personnes qui atteignent 28 jours sans fumer ont 5 fois plus de chances d'arrêter pour de bon.",
        ),
        PhaseText(
            "1 mois", "Moins de toux",
            "À partir du premier mois, la toux et l'essoufflement commencent à diminuer.",
        ),
        PhaseText(
            "6 semaines", "L'esprit plus calme",
            "Dans des études ayant suivi des personnes pendant au moins 6 semaines, celles qui ont arrêté avaient " +
                "moins d'anxiété, de dépression et de stress que celles qui ont continué à fumer.",
        ),
        PhaseText(
            "2 mois", "Bouger devient plus facile",
            "Tu es au milieu des semaines où la circulation et la fonction pulmonaire s'améliorent. Courir peut " +
                "sembler plus facile.",
        ),
        PhaseText(
            "3 mois", "Des poumons plus forts",
            "La période de 2 à 12 semaines où la circulation et la fonction pulmonaire s'améliorent est terminée. À " +
                "partir de maintenant, la fatigue et les sinus bouchés peuvent aussi s'atténuer.",
        ),
        PhaseText(
            "5 mois", "Les poumons font le ménage",
            "Au cours des premiers mois, les cils minuscules qui évacuent le mucus des voies respiratoires se " +
                "rétablissent. Cela aide les poumons à rester propres et réduit le risque d'infection.",
        ),
        PhaseText(
            "6 mois", "Les fortes envies sont rares",
            "Dans une étude, seulement 13 % des personnes signalaient encore de fortes envies de fumer après 6 mois. " +
                "Une légère envie de temps en temps reste normale.",
        ),
        PhaseText(
            "9 mois", "Jusqu'à 10 % de souffle en plus",
            "Entre 3 et 9 mois, la fonction pulmonaire peut s'améliorer d'environ 10 %, avec moins de toux et " +
                "d'essoufflement.",
        ),
        PhaseText(
            "1 an", "Risque cardiaque divisé par deux",
            "Ton risque supplémentaire de maladie coronarienne est environ la moitié de celui d'une personne qui fume. " +
                "Les CDC situent ce moment plus tard, entre 3 et 6 ans.",
        ),
        PhaseText(
            "1 an et demi", "Le risque d'infarctus chute",
            "Entre 1 et 2 ans après l'arrêt, le risque d'infarctus diminue fortement.",
        ),
        PhaseText(
            "2 ans", "La forte baisse est faite",
            "Tu as passé la période de 1 à 2 ans où le risque d'infarctus baisse le plus vite. Il continue de baisser.",
        ),
        PhaseText(
            "3 ans", "Un cœur plus sûr",
            "Même selon l'estimation plus prudente des CDC, le risque supplémentaire de maladie coronarienne diminue " +
                "de moitié entre maintenant et la sixième année.",
        ),
        PhaseText(
            "5 ans", "AVC, bouche et gorge",
            "Entre 5 et 10 ans, le risque supplémentaire de cancers de la bouche, de la gorge et du larynx diminue de " +
                "moitié, et le risque d'AVC baisse.",
        ),
        PhaseText(
            "6 ans", "Toutes les estimations concordent",
            "L'OMS, le NHS et les CDC sont maintenant tous d'accord : ton risque supplémentaire de maladie " +
                "coronarienne est réduit de moitié, ou plus.",
        ),
        PhaseText(
            "10 ans", "Cancer du poumon : moitié moins",
            "Le risque de cancer du poumon tombe à environ la moitié de celui d'une personne qui fume ; les CDC " +
                "indiquent 10 à 15 ans. Le risque de cancers de la vessie, de l'œsophage et du rein baisse aussi.",
        ),
        PhaseText(
            "15 ans", "Un cœur de non-fumeur",
            "Le risque de maladie coronarienne est proche de celui d'une personne qui ne fume pas.",
        ),
        PhaseText(
            "20 ans", "Vingt ans d'air pur",
            "Le risque de cancers de la bouche, de la gorge, du larynx et du pancréas est proche de celui d'une " +
                "personne qui ne fume pas, et le risque supplémentaire de cancer du col de l'utérus a diminué de moitié.",
        ),
    )

    override val organTitles = mapOf(
        Organ.LUNGS to mapOf(3 to "Respirer peut être plus facile", 14 to "Les poumons fonctionnent mieux"),
        Organ.HEART to mapOf(1 to "Le risque d'infarctus commence à baisser"),
    )

    override val recoveryNote =
        "Ces durées viennent de recherches menées sur de grands groupes de personnes. Ton corps peut aller plus vite " +
            "ou plus lentement, selon la durée et la quantité de tabac fumé, ton âge et ta santé. Les poumons " +
            "dessinés montrent la tendance générale, pas les tiens. Les risques diminuent, mais certains dommages, " +
            "comme la BPCO, ne guérissent pas. Consulte un médecin si des symptômes t'inquiètent."
    override val recoverySources =
        "Sources : Organisation mondiale de la santé (OMS), NHS (Royaume-Uni), centres américains de contrôle et de " +
            "prévention des maladies (CDC), Institut national du cancer des États-Unis (NCI), American Cancer Society " +
            "(ACS), Cochrane. Lorsqu'ils donnent des durées différentes, le texte le précise. Vérifié en décembre 2026."

    override fun source(names: String) = "Source : ${names.replace("WHO", "OMS")}"

    override val notificationChannel = "Badges et étapes de récupération"
    override fun badgeNotificationTitle(title: String) = "Badge gagné : $title"
    override fun badgeNotificationText(label: String, xp: Int) = "$label sans cigarette, soit $xp XP."
    override fun phaseNotificationTitle(title: String) = "Récupération : $title"
    override fun phaseNotificationText(label: String, text: String) = "$label sans fumer. $text"

    override val loading = "Chargement"
    override val back = "Retour"
    override val cancel = "Annuler"
    override val undo = "Annuler"
    override val done = "Fait"
    override val now = "En cours"

    override val dashboard = "Accueil"
    override val badgesTab = "Badges"
    override val history = "Historique"
    override val historyTitle = "Tes séries"
    override val analytics = "Statistiques"
    override val settings = "Réglages"
    override val showBadges = "Voir les badges"
    override val chooseYear = "Choisir une autre année"
    override val registered = "Cigarette enregistrée. Une nouvelle série commence."
    override val started = "Ton temps sans fumer est lancé."
    override val undone = "Enregistrement supprimé."
    override val undoExpired = "Cette cigarette est trop ancienne pour être annulée."

    override fun xp(amount: Int) = "$amount XP"
    override fun plusXp(amount: Int) = "+$amount XP"
    override fun xpEarned(amount: Int) = "$amount XP gagnés"
    override fun xpInTotal(amount: Int) = "+$amount XP au total"
    override fun xpWhenComplete(amount: Int) = "+$amount XP à la fin"
    override fun xpToGo(amount: Int) = "Encore $amount XP. Les XP ne sont jamais retirés."
    override fun level(level: Int) = "Niveau $level"
    override fun levelAndXp(level: Int, xp: Int) = "Niv. $level · $xp XP"

    override fun streakUnits(days: Long, hours: Int, minutes: Int) =
        if (days == 0L) "${if (hours < 2) "HEURE" else "HEURES"} · ${minutes.padded()} MIN"
        else "${if (days == 1L) "JOUR" else "JOURS"} · ${hours.padded()} H ${minutes.padded()} MIN"
    override fun streakSpoken(days: Long, hours: Int, minutes: Int) =
        "Sans fumer depuis ${plural(days.toInt(), "jour")}, ${plural(hours, "heure")} et ${plural(minutes, "minute")}"
    override fun streakShort(days: Long, hours: Int, minutes: Int) = "${days}j ${hours.padded()}h ${minutes.padded()}m"
    override fun nextBadge(label: String, xp: Int) = "Prochain : $label (+$xp XP)"
    override val everyBadge = "Tous les badges gagnés"

    override val tagline = "Ton corps mérite mieux."
    override val afterCigarette = "Ne recommence pas demain. Recommence maintenant."
    override val motivation = listOf(
        tagline,
        "Une envie fait du bruit. Ça ne la rend pas importante.",
        "Tu n'as pas à arrêter pour toujours aujourd'hui. Saute juste la prochaine.",
        "Tu as survécu à chaque envie que tu n'as pas allumée.",
        "L'ennui et l'envie se ressemblent. Vérifie lequel des deux c'est.",
        "« Juste une » n'a jamais été juste une.",
        "La cigarette sera encore là demain. Tes raisons de t'en passer aussi.",
        "Tes poumons travaillent pour toi toute la journée. Offre-leur du repos.",
        "Le café a meilleur goût que dans tes souvenirs. Attends quelques jours.",
        "Laisse le briquet à la maison. Tu ne lui manqueras pas.",
        "Une cigarette termine une série. Elle n'efface pas les jours d'avant.",
        "Chaque heure sans fumée, ton corps en profite.",
    )

    override val startHint = "Commence quand tu l'éteins. À partir de là, chaque heure sans fumer compte."
    override val start = "Commencer maintenant"
    override val plusOne = "+1 J'ai fumé une cigarette"
    override val plusOneNote = "Tu peux l'annuler pendant 1 heure"
    override fun lastCigarette(time: String) = "Dernière cigarette enregistrée à $time"
    override val undoRegistration = "Annuler l'enregistrement"
    override val body = "Ton corps"
    override fun phaseOf(reached: Int, total: Int) = "$reached étapes sur $total"
    override fun of(organ: Organ) = when (organ) {
        Organ.LUNGS -> "Poumons"
        Organ.HEART -> "Cœur"
        Organ.BRAIN -> "Cerveau"
    }
    override val nextPhase = "Prochaine étape"
    override fun timeLeft(duration: String) = "encore $duration"
    override val bodyNote = "Durées générales après la dernière cigarette, pas un examen de ton corps."
    override val missions = "Missions du jour"
    override val commit = "M'engager pour aujourd'hui"
    override val commitNote = "Décide une fois, puis tiens bon"
    override val breathing = "Pause respiration d'une minute"
    override val breathingNote = "Quand une envie arrive"
    override val smokeFreeDay = "Journée sans fumer"
    override val smokeFreeDayNote = "Comptée toute seule à minuit"
    override val tomorrowAgain = "De nouveau possible demain"
    override val doneToday = "Fait pour aujourd'hui"
    override val open = "À faire"
    override fun yearSoFar(year: Int) = "$year jusqu'ici"
    override fun dayOfYear(day: Int, days: Int) = "Jour $day sur $days"
    override fun yearSpoken(year: Int, free: Int, smoked: Int) =
        "Année $year : ${plural(free, "jour")} sans fumer, ${plural(smoked, "jour")} avec cigarette."
    override val smokeFree = "Sans fumer"
    override val smoked = "Fumé"
    override val atAGlance = "En un coup d'œil"
    override val longestStreak = "Plus longue série"
    override val allTime = "Depuis le début"
    override val smokeFreeDays = "Jours sans fumer"
    override fun ofTrackedDaysToday(days: Int) = "Sur ${plural(days, "jour suivi", "jours suivis")}, aujourd'hui compris"
    override val perDay = "Cigarettes par jour"
    override fun averageIn(year: Int) = "Moyenne en $year"
    override val today = "Aujourd'hui"
    override fun ofTotal(part: Int, total: Int) = "$part sur $total"
    override val noLimitYet = "Pas encore de limite par jour"
    override val overLimit = "Au-dessus de ta limite"
    override val atLimit = "Limite du jour atteinte"
    override fun leftBeforeLimit(count: Int) = "Encore $count avant la limite"
    override val setLimit = "Fixer une limite par jour"
    override val changeLimit = "Modifier la limite par jour"

    override val limitTitle = "Limite par jour"
    override val limitText =
        "Le maximum de cigarettes que tu t'autorises en une journée. Baisse-le petit à petit, jusqu'à zéro."
    override val oneFewer = "Une de moins"
    override val oneMore = "Une de plus"
    override val saveLimit = "Enregistrer la limite"
    override val removeLimit = "Supprimer la limite"

    override val timeline = "Étapes"
    override val smokeFreeBadges = "Badges sans tabac"
    override fun badgesLit(lit: Int, all: Int) = "$lit sur $all"
    override val badgesNote =
        "Les badges appartiennent à la série en cours. Une cigarette les éteint ; tes XP, tes records et ton " +
            "historique restent."
    override val records = "Records personnels"
    override val bestMonth = "Meilleur mois"
    override val bestMonthNeeds = "Il faut un mois suivi en entier"
    override val highestLevel = "Plus haut niveau"
    override fun badgeEarnedSpoken(date: String) = "gagné le $date"
    override fun badgeLockedSpoken(xp: Int) = "verrouillé, vaut $xp XP"
    override val importantNote = "Remarque importante"
    override fun after(label: String) = "Après $label"
    override fun reachedOn(date: String) = "Atteint le $date"

    override val previousStreaks = "Séries précédentes"
    override val noStreaks = "Aucune série terminée"
    override val noStreaksText =
        "Quand une cigarette termine une série, son début, sa fin, sa durée et son meilleur badge sont gardés ici."
    override val historyStays = "Ton historique et tes XP restent toujours."
    override val runningNow = "En ce moment"
    override val active = "En cours"
    override fun lastBadge(label: String) = "Dernier badge : $label"
    override val firstBadgeHint = "Le premier badge arrive après 1 heure"
    override fun startedOn(date: String) = "Commencée le $date"
    override fun fromTo(from: String, to: String) = "Du $from au $to"
    override val longestSoFar = "Plus longue série jusqu'ici"
    override fun timelinePoint(phase: PhaseText) = "Étape : ${phase.label}, ${phase.title}"
    override val beforeFirstPoint = "Terminée avant la première étape"

    override val last14Days = "14 derniers jours"
    override fun withinLimit(good: Int, days: Int) = "Limite respectée $good ${if (good < 2) "jour" else "jours"} sur $days"
    override fun limit(max: Int) = "Limite $max"
    override val noLimitSet = "Pas de limite fixée"
    override val showChart = "Graphique"
    override val showTable = "Tableau"
    override val perMonth = "Cigarettes par mois"
    override fun cigarettesIn(year: Int) = "Cigarettes en $year"
    override fun inTrackedDays(days: Int) = "En ${plural(days, "jour suivi", "jours suivis")}"
    override val timeBetween = "Temps entre deux"
    override val timeBetweenNeeds = "Visible après deux cigarettes"
    override val averageGap = "Écart moyen"
    override fun freeOfTracked(free: Int, days: Int) = "$free sur ${plural(days, "jour suivi", "jours suivis")}"
    override val monthByMonth = "Mois par mois"
    override val monthByMonthNeeds =
        "Cette comparaison demande un mois précédent suivi en entier, avec au moins une cigarette."
    override val sameDays = "Même nombre de jours pour les deux mois"
    override val showLastThree = "Voir les trois derniers"
    override fun showAllMonths(count: Int) = "Voir les $count mois"
    override fun streaksIn(year: Int) = "Séries en $year"
    override val averageStreak = "Série moyenne"
    override val averageStreakNeeds = "Visible après la première série terminée"
    override fun streaksEndedIn(year: Int) = "Séries terminées en $year"
    override val dayStreaks = "Séries d'un jour ou plus"
    override val dayStreaksNote = "Séries terminées"
    override val shorterStreaks = "Séries plus courtes"
    override val shorterStreaksNote = "Terminées dans les 24 premières heures"
    override val whenYouSmoke = "Quand tu fumes"
    override fun of(part: PartOfDay) = when (part) {
        PartOfDay.MORNING -> "Matin"
        PartOfDay.AFTERNOON -> "Après-midi"
        PartOfDay.EVENING -> "Soir"
        PartOfDay.NIGHT -> "Nuit"
    }
    override fun hours(from: String, to: String) = "$from à $to"
    override val perYear = "Cigarettes par an"
    override val analyticsNote = "Chaque cigarette évitée compte. Tu vas y arriver."

    override val stop = "Arrêter"
    override val breatheIn = "Inspire"
    override val breatheOut = "Expire"
    override val breatheInHint = "Laisse ta poitrine se gonfler lentement."
    override val breatheOutHint = "Relâche, un peu plus longtemps que d'habitude."
    override val breatheDone = "L'envie passe. Tu as tenu."
    override val breatheDoneHint = "Reviens dès que tu as besoin d'une autre minute."
    override val backToDashboard = "Retour à l'accueil"

    override val privacy = "Confidentialité"
    override val pin = "Code PIN"
    override val pinNote = "Six chiffres, demandés à l'ouverture de l'application"
    override val biometric = "Empreinte ou visage"
    override val biometricWithPin = "Ton code PIN reste utilisable"
    override val biometricWithoutPin = "Le verrouillage de ton téléphone reste utilisable"
    override val biometricTurnOn = "Activer le déverrouillage biométrique"
    override val notifications = "Notifications"
    override val notificationsNote = "Une notification pour chaque étape atteinte"
    override val notificationsBlocked = "Bloquées par le téléphone. Touche pour autoriser"
    override val notificationsBlockedMessage = "Les notifications sont bloquées dans les réglages du téléphone."
    override val openSettings = "Ouvrir"
    override val language = "Langue"
    override val appearance = "Apparence"
    override fun of(theme: ThemePreference) = when (theme) {
        ThemePreference.DARK -> "Sombre"
        ThemePreference.LIGHT -> "Clair"
        ThemePreference.SYSTEM -> "Système"
    }
    override val yourData = "Tes données"
    override val export = "Exporter une sauvegarde"
    override val exportNote = "Chiffrée avec un mot de passe de ton choix"
    override val restore = "Restaurer une sauvegarde"
    override val restoreNote = "Remplace tout dans l'application"
    override val clear = "Effacer toutes les données"
    override val clearNote = "Supprime tous les enregistrements et réglages"
    override val privacyNote =
        "Tout reste sur ce téléphone. L'application n'utilise jamais Internet et n'a pas de compte. Les statistiques " +
            "sont calculées ici, à partir de tes propres enregistrements."
    override val exportTitle = "Protéger cette sauvegarde"
    override val exportText = "Le fichier ne peut pas être ouvert sans ce mot de passe, et il est impossible de le récupérer."
    override val exportConfirm = "Choisir où enregistrer"
    override val restoreTitle = "Restaurer cette sauvegarde ?"
    override val restoreText = "Tout ce qui est dans l'application est remplacé par le contenu du fichier."
    override val restoreConfirm = "Remplacer et restaurer"
    override val clearTitle = "Effacer toutes les données ?"
    override val clearText =
        "Tous les enregistrements, séries, badges, limites et réglages sont supprimés de ce téléphone. C'est définitif."
    override val clearConfirm = "Tout supprimer"
    override val removePinTitle = "Supprimer le code PIN ?"
    override val removePinKeepsBiometric = "Le déverrouillage biométrique reste actif."
    override val removePinOpen = "Toute personne ayant ce téléphone déverrouillé pourra alors ouvrir l'application."
    override val removePinConfirm = "Supprimer le code"
    override val password = "Mot de passe"
    override fun passwordHint(characters: Int) = "Au moins $characters caractères"
    override val passwordRepeat = "Répéter le mot de passe"
    override val passwordDifferent = "Les mots de passe sont différents"
    override val exportInterrupted = "L'export a été interrompu. Recommence."
    override val exportSaved = "Sauvegarde enregistrée."
    override val exportFailed = "Impossible d'écrire le fichier. Essaie un autre dossier."
    override val restored = "Sauvegarde restaurée."
    override val restoreUnreadable = "Impossible de lire le fichier. Rien n'a été modifié."
    override fun of(problem: BackupProblem) = when (problem) {
        BackupProblem.NOT_A_BACKUP -> "Ce n'est pas une sauvegarde d'$APP_NAME."
        BackupProblem.NEWER_VERSION -> "Cette sauvegarde vient d'une version plus récente de l'application."
        BackupProblem.DAMAGED -> "Cette sauvegarde est endommagée."
        BackupProblem.WRONG_PASSWORD -> "Mot de passe incorrect, ou sauvegarde endommagée."
        BackupProblem.INVALID -> "Le contenu de la sauvegarde n'est pas valide."
    } + " Rien n'a été modifié."
    override val cleared = "Toutes les données sont effacées."

    override val unlockTitle = "Déverrouiller $APP_NAME"
    override val locked = "$APP_NAME est verrouillé"
    override val unlock = "Déverrouiller"
    override val enterPin = "Entre ton code PIN"
    override fun wrongPin(attemptsLeft: Int) = "Code incorrect. Encore ${plural(attemptsLeft, "essai")} avant une pause."
    override fun pinBlocked(wait: String) = "Trop de codes incorrects. Réessaie dans $wait."
    override val pinNoRecovery = "Un code PIN oublié ne peut pas être récupéré."
    override fun choosePin(digits: Int) = "Choisis un code à $digits chiffres"
    override val repeatPin = "Répète le code PIN"
    override val pinsDifferent = "Les deux codes sont différents. Recommence."
    override fun digitsEntered(entered: Int, all: Int) = "$entered chiffres saisis sur $all"
    override val checking = "Vérification…"
    override val delete = "Effacer"
    override val usePin = "Utiliser le code PIN"
    override val useFingerprint = "Utiliser l'empreinte"
    override val addFingerprint = "Ajoute d'abord une empreinte dans les réglages du téléphone"
    override fun useBiometric(name: String) = "Utiliser $name"
    override fun turnOnBiometric(name: String) = "Active d'abord $name pour cette application dans les réglages de l'iPhone"
}
