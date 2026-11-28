package com.tamilnaatkaatti.pro.engine.astrology

import com.tamilnaatkaatti.pro.engine.panchangam.Bilingual
import com.tamilnaatkaatti.pro.engine.panchangam.Label
import com.tamilnaatkaatti.pro.engine.panchangam.Nakshatra
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import com.tamilnaatkaatti.pro.engine.panchangam.WeekdayRules

/** Result grade for one porutham. */
enum class Grade(override val ta: String, override val en: String) : Bilingual {
    UTHAMAM("உத்தமம்", "Good"),
    MADHYAMAM("மத்திமம்", "Average"),
    ILLAI("இல்லை", "No match"),
}

enum class PoruthamType(override val ta: String, override val en: String, val essential: Boolean) : Bilingual {
    DINAM("தினப் பொருத்தம்", "Dinam", false),
    GANAM("கணப் பொருத்தம்", "Ganam", false),
    MAHENDRAM("மகேந்திரப் பொருத்தம்", "Mahendram", false),
    STREE_DEERGHAM("ஸ்திரீ தீர்க்கம்", "Stree Deergham", false),
    YONI("யோனிப் பொருத்தம்", "Yoni", false),
    RASI("ராசிப் பொருத்தம்", "Rasi", false),
    RASI_ATHIPATHI("ராசி அதிபதி பொருத்தம்", "Rasi Athipathi", false),
    VASIYAM("வசியப் பொருத்தம்", "Vasiyam", false),
    RAJJU("ரஜ்ஜுப் பொருத்தம்", "Rajju", true),
    VEDHAI("வேதைப் பொருத்தம்", "Vedhai", true),
}

data class PoruthamResult(val type: PoruthamType, val grade: Grade, val reason: Label)

data class PoruthamReport(val results: List<PoruthamResult>) {
    /** Uthamam counts 1, Madhyamam counts half. Out of 10. */
    val score: Double get() = results.sumOf { if (it.grade == Grade.UTHAMAM) 1.0 else if (it.grade == Grade.MADHYAMAM) 0.5 else 0.0 }
    val essentialFailed: List<PoruthamType> get() = results.filter { it.type.essential && it.grade == Grade.ILLAI }.map { it.type }

    val verdict: Label
        get() = when {
            essentialFailed.isNotEmpty() -> Label(
                "ரஜ்ஜு அல்லது வேதை பொருத்தம் இல்லை. பெரும்பாலான ஜோதிடர்கள் இதை ஏற்க மாட்டார்கள்.",
                "Rajju or Vedhai fails. Most astrologers will not accept this match."
            )
            score >= 7.0 -> Label("நல்ல பொருத்தம்.", "Good match.")
            score >= 5.0 -> Label("சராசரி பொருத்தம். ஜாதகம் முழுமையாகப் பார்க்கவும்.", "Average match. Check the full horoscopes.")
            else -> Label("பொருத்தம் குறைவு.", "Weak match.")
        }
}

enum class Gana(override val ta: String, override val en: String) : Bilingual {
    DEVA("தேவ கணம்", "Deva"), MANUSHYA("மனுஷ கணம்", "Manushya"), RAKSHASA("ராட்சச கணம்", "Rakshasa")
}

enum class Yoni(override val ta: String, override val en: String) : Bilingual {
    HORSE("குதிரை", "Horse"), ELEPHANT("யானை", "Elephant"), GOAT("ஆடு", "Goat"), SNAKE("பாம்பு", "Snake"),
    DOG("நாய்", "Dog"), CAT("பூனை", "Cat"), RAT("எலி", "Rat"), COW("பசு", "Cow"), BUFFALO("எருமை", "Buffalo"),
    TIGER("புலி", "Tiger"), DEER("மான்", "Deer"), MONKEY("குரங்கு", "Monkey"), MONGOOSE("கீரி", "Mongoose"), LION("சிங்கம்", "Lion"),
}

enum class Rajju(override val ta: String, override val en: String) : Bilingual {
    PAADHA("பாத ரஜ்ஜு", "Paadha (foot)"), KATI("கடி ரஜ்ஜு", "Kati (hip)"), NAABHI("நாபி ரஜ்ஜு", "Naabhi (navel)"),
    KANTA("கண்ட ரஜ்ஜு", "Kanta (neck)"), SIRO("சிரோ ரஜ்ஜு", "Siro (head)"),
}

enum class Planet { SUN, MOON, MARS, MERCURY, JUPITER, VENUS, SATURN }

/**
 * The ten Tamil marriage poruthams from the boy's and girl's birth star and rasi.
 * Counts run from the girl's star (or rasi) to the boy's, inclusive, as Tamil practice does.
 */
object PoruthamCalculator {
    private val N = Nakshatra.entries

    val GANA: Map<Nakshatra, Gana> = buildMap {
        listOf(0, 4, 6, 7, 12, 14, 16, 21, 26).forEach { put(N[it], Gana.DEVA) }
        listOf(1, 3, 5, 10, 11, 19, 20, 24, 25).forEach { put(N[it], Gana.MANUSHYA) }
        listOf(2, 8, 9, 13, 15, 17, 18, 22, 23).forEach { put(N[it], Gana.RAKSHASA) }
    }

    val YONI: List<Yoni> = listOf(
        Yoni.HORSE, Yoni.ELEPHANT, Yoni.GOAT, Yoni.SNAKE, Yoni.SNAKE, Yoni.DOG, Yoni.CAT, Yoni.GOAT, Yoni.CAT,
        Yoni.RAT, Yoni.RAT, Yoni.COW, Yoni.BUFFALO, Yoni.TIGER, Yoni.BUFFALO, Yoni.TIGER, Yoni.DEER, Yoni.DEER,
        Yoni.DOG, Yoni.MONKEY, Yoni.MONGOOSE, Yoni.MONKEY, Yoni.LION, Yoni.HORSE, Yoni.LION, Yoni.COW, Yoni.ELEPHANT,
    )

    private val YONI_ENEMIES = setOf(
        setOf(Yoni.HORSE, Yoni.BUFFALO), setOf(Yoni.ELEPHANT, Yoni.LION), setOf(Yoni.GOAT, Yoni.MONKEY),
        setOf(Yoni.SNAKE, Yoni.MONGOOSE), setOf(Yoni.DOG, Yoni.DEER), setOf(Yoni.CAT, Yoni.RAT), setOf(Yoni.COW, Yoni.TIGER),
    )

    /** Rajju runs foot, hip, navel, neck, head, neck, navel, hip, foot and repeats every 9 stars. */
    fun rajju(n: Nakshatra): Rajju {
        val pattern = listOf(Rajju.PAADHA, Rajju.KATI, Rajju.NAABHI, Rajju.KANTA, Rajju.SIRO, Rajju.KANTA, Rajju.NAABHI, Rajju.KATI, Rajju.PAADHA)
        return pattern[n.ordinal % 9]
    }

    private val VEDHAI_GROUPS: List<Set<Nakshatra>> = listOf(
        setOf(N[0], N[17]), setOf(N[1], N[16]), setOf(N[2], N[15]), setOf(N[3], N[14]), setOf(N[5], N[21]),
        setOf(N[6], N[20]), setOf(N[7], N[19]), setOf(N[8], N[18]), setOf(N[9], N[26]), setOf(N[10], N[25]),
        setOf(N[11], N[24]), setOf(N[12], N[23]), setOf(N[4], N[13], N[22]),
    )

    fun isVedhai(a: Nakshatra, b: Nakshatra): Boolean = a != b && VEDHAI_GROUPS.any { a in it && b in it }

    val RASI_LORD: List<Planet> = listOf(
        Planet.MARS, Planet.VENUS, Planet.MERCURY, Planet.MOON, Planet.SUN, Planet.MERCURY,
        Planet.VENUS, Planet.MARS, Planet.JUPITER, Planet.SATURN, Planet.SATURN, Planet.JUPITER,
    )

    /** Natural friendship (Parasara). 1 friend, 0 neutral, -1 enemy. */
    private val FRIENDS: Map<Planet, Pair<Set<Planet>, Set<Planet>>> = mapOf(
        Planet.SUN to (setOf(Planet.MOON, Planet.MARS, Planet.JUPITER) to setOf(Planet.VENUS, Planet.SATURN)),
        Planet.MOON to (setOf(Planet.SUN, Planet.MERCURY) to emptySet()),
        Planet.MARS to (setOf(Planet.SUN, Planet.MOON, Planet.JUPITER) to setOf(Planet.MERCURY)),
        Planet.MERCURY to (setOf(Planet.SUN, Planet.VENUS) to setOf(Planet.MOON)),
        Planet.JUPITER to (setOf(Planet.SUN, Planet.MOON, Planet.MARS) to setOf(Planet.MERCURY, Planet.VENUS)),
        Planet.VENUS to (setOf(Planet.MERCURY, Planet.SATURN) to setOf(Planet.SUN, Planet.MOON)),
        Planet.SATURN to (setOf(Planet.MERCURY, Planet.VENUS) to setOf(Planet.SUN, Planet.MOON, Planet.MARS)),
    )

    fun relation(from: Planet, to: Planet): Int {
        if (from == to) return 1
        val (friends, enemies) = FRIENDS.getValue(from)
        return when (to) {
            in friends -> 1
            in enemies -> -1
            else -> 0
        }
    }

    private val R = Rasi.entries

    /** Vasiyam: rasis that a rasi attracts. */
    private val VASIYAM: Map<Rasi, Set<Rasi>> = mapOf(
        R[0] to setOf(R[4], R[7]), R[1] to setOf(R[3], R[6]), R[2] to setOf(R[5]), R[3] to setOf(R[7], R[8]),
        R[4] to setOf(R[6]), R[5] to setOf(R[1], R[11]), R[6] to setOf(R[9]), R[7] to setOf(R[3]),
        R[8] to setOf(R[11]), R[9] to setOf(R[0], R[10]), R[10] to setOf(R[0]), R[11] to setOf(R[9]),
    )

    /** Rasis a star can fall in (two for stars that span a rasi boundary). */
    fun rasisOf(n: Nakshatra): List<Rasi> = Rasi.entries.filter { n in WeekdayRules.nakshatrasIn(it) }

    private fun count(from: Int, to: Int, size: Int): Int = Math.floorMod(to - from, size) + 1

    fun calculate(girlStar: Nakshatra, girlRasi: Rasi, boyStar: Nakshatra, boyRasi: Rasi): PoruthamReport {
        val starCount = count(girlStar.ordinal, boyStar.ordinal, 27)
        val rasiCount = count(girlRasi.ordinal, boyRasi.ordinal, 12)
        val out = ArrayList<PoruthamResult>()

        // 1. Dinam
        val dinamOk = starCount % 9 in setOf(0, 2, 4, 6, 8) && starCount != 27
        out += PoruthamResult(
            PoruthamType.DINAM, if (dinamOk) Grade.UTHAMAM else Grade.ILLAI,
            Label("பெண் நட்சத்திரம் முதல் எண்ணிக்கை $starCount", "Count from girl's star: $starCount"),
        )

        // 2. Ganam
        val gG = GANA.getValue(girlStar)
        val bG = GANA.getValue(boyStar)
        val ganaGrade = when {
            gG == bG -> Grade.UTHAMAM
            gG != Gana.RAKSHASA && bG != Gana.RAKSHASA -> Grade.MADHYAMAM
            else -> Grade.ILLAI
        }
        out += PoruthamResult(PoruthamType.GANAM, ganaGrade, Label("பெண் ${gG.ta}, ஆண் ${bG.ta}", "Girl ${gG.en}, boy ${bG.en}"))

        // 3. Mahendram
        val mahendram = starCount in setOf(4, 7, 10, 13, 16, 19, 22, 25)
        out += PoruthamResult(
            PoruthamType.MAHENDRAM, if (mahendram) Grade.UTHAMAM else Grade.ILLAI,
            Label("எண்ணிக்கை $starCount", "Count $starCount"),
        )

        // 4. Stree Deergham
        val deergham = when {
            starCount > 13 -> Grade.UTHAMAM
            starCount > 9 -> Grade.MADHYAMAM
            else -> Grade.ILLAI
        }
        out += PoruthamResult(PoruthamType.STREE_DEERGHAM, deergham, Label("எண்ணிக்கை $starCount", "Count $starCount"))

        // 5. Yoni
        val gY = YONI[girlStar.ordinal]
        val bY = YONI[boyStar.ordinal]
        val yoniGrade = when {
            setOf(gY, bY) in YONI_ENEMIES -> Grade.ILLAI
            gY == bY -> Grade.UTHAMAM
            else -> Grade.MADHYAMAM
        }
        out += PoruthamResult(PoruthamType.YONI, yoniGrade, Label("பெண் ${gY.ta}, ஆண் ${bY.ta}", "Girl ${gY.en}, boy ${bY.en}"))

        // 6. Rasi: boy's rasi counted from girl's. 6/8 and 2/12 positions fail.
        val rasiGrade = when (rasiCount) {
            1, 7, 9, 10, 11 -> Grade.UTHAMAM
            else -> Grade.ILLAI
        }
        out += PoruthamResult(PoruthamType.RASI, rasiGrade, Label("பெண் ராசி முதல் $rasiCount ஆம் ராசி", "Boy's rasi is $rasiCount from girl's"))

        // 7. Rasi Athipathi
        val gL = RASI_LORD[girlRasi.ordinal]
        val bL = RASI_LORD[boyRasi.ordinal]
        val rel = relation(gL, bL) + relation(bL, gL)
        val lordGrade = when {
            relation(gL, bL) < 0 || relation(bL, gL) < 0 -> Grade.ILLAI
            rel == 2 -> Grade.UTHAMAM
            else -> Grade.MADHYAMAM
        }
        out += PoruthamResult(
            PoruthamType.RASI_ATHIPATHI, lordGrade,
            Label("அதிபதிகள்: ${planetTa(gL)}, ${planetTa(bL)}", "Lords: ${planetEn(gL)}, ${planetEn(bL)}"),
        )

        // 8. Vasiyam
        val vasiyam = boyRasi in VASIYAM.getValue(girlRasi) || girlRasi in VASIYAM.getValue(boyRasi)
        out += PoruthamResult(
            PoruthamType.VASIYAM, if (vasiyam) Grade.UTHAMAM else Grade.ILLAI,
            Label("${girlRasi.ta} – ${boyRasi.ta}", "${girlRasi.en} – ${boyRasi.en}"),
        )

        // 9. Rajju: same rajju fails.
        val gR = rajju(girlStar)
        val bR = rajju(boyStar)
        out += PoruthamResult(
            PoruthamType.RAJJU, if (gR != bR) Grade.UTHAMAM else Grade.ILLAI,
            Label("பெண் ${gR.ta}, ஆண் ${bR.ta}", "Girl ${gR.en}, boy ${bR.en}"),
        )

        // 10. Vedhai
        val vedhai = isVedhai(girlStar, boyStar)
        out += PoruthamResult(
            PoruthamType.VEDHAI, if (vedhai) Grade.ILLAI else Grade.UTHAMAM,
            if (vedhai) Label("வேதை நட்சத்திர ஜோடி", "Vedhai star pair") else Label("வேதை இல்லை", "No vedhai"),
        )
        return PoruthamReport(out)
    }

    private fun planetTa(p: Planet) = when (p) {
        Planet.SUN -> "சூரியன்"; Planet.MOON -> "சந்திரன்"; Planet.MARS -> "செவ்வாய்"; Planet.MERCURY -> "புதன்"
        Planet.JUPITER -> "குரு"; Planet.VENUS -> "சுக்கிரன்"; Planet.SATURN -> "சனி"
    }

    private fun planetEn(p: Planet) = when (p) {
        Planet.SUN -> "Sun"; Planet.MOON -> "Moon"; Planet.MARS -> "Mars"; Planet.MERCURY -> "Mercury"
        Planet.JUPITER -> "Jupiter"; Planet.VENUS -> "Venus"; Planet.SATURN -> "Saturn"
    }
}
