package com.tamilnaatkaatti.pro.engine.panchangam

/**
 * Fixed weekday tables used by Tamil daily sheets. Index 0 is Sunday.
 *
 * Every table here is plain data on purpose, so it can be checked line by line
 * against a printed Pambu Panchangam and corrected in one place.
 */
object WeekdayRules {
    /** 1-based position of each period among the 8 equal parts of daytime. */
    val RAHU_PART = intArrayOf(8, 2, 7, 5, 6, 4, 3)
    val YAMAGANDAM_PART = intArrayOf(5, 4, 3, 2, 1, 7, 6)
    val KULIGAI_PART = intArrayOf(7, 6, 5, 4, 3, 2, 1)

    private val A = GowriType.AMIRDHAM
    private val U = GowriType.UTHI
    private val L = GowriType.LAABAM
    private val D = GowriType.DHANAM
    private val S = GowriType.SUGAM
    private val R = GowriType.ROGAM
    private val C = GowriType.SORAM
    private val V = GowriType.VISHAM

    /**
     * Daytime Gowri slots (sunrise onwards, 8 parts). Sunday and Tuesday to Saturday follow the
     * cycle Uthi, Amirdham, Rogam, Laabam, Dhanam, Sugam, Soram, Visham. Monday follows the
     * widely printed variant. Published panchangams do not all agree on this table.
     */
    val GOWRI_DAY: List<List<GowriType>> = listOf(
        listOf(U, A, R, L, D, S, C, V),
        listOf(A, V, R, L, D, S, C, U),
        listOf(R, L, D, S, C, V, U, A),
        listOf(L, D, S, C, V, U, A, R),
        listOf(D, S, C, V, U, A, R, L),
        listOf(S, C, V, U, A, R, L, D),
        listOf(C, V, U, A, R, L, D, S),
    )

    /** Night slots (sunset onwards). Each night uses the day row of the weekday four days later. */
    val GOWRI_NIGHT: List<List<GowriType>> = List(7) { GOWRI_DAY[(it + 4) % 7] }

    data class SoolamRule(val direction: Direction, val parigaram: Label)

    val SOOLAM: List<SoolamRule> = listOf(
        SoolamRule(Direction.WEST, Label("வெல்லம்", "Jaggery")),
        SoolamRule(Direction.EAST, Label("தயிர்", "Curd")),
        SoolamRule(Direction.NORTH, Label("பால்", "Milk")),
        SoolamRule(Direction.NORTH, Label("பால்", "Milk")),
        SoolamRule(Direction.SOUTH, Label("தைலம்", "Oil")),
        SoolamRule(Direction.WEST, Label("வெல்லம்", "Jaggery")),
        SoolamRule(Direction.EAST, Label("தயிர்", "Curd")),
    )

    private val MEL = setOf(
        Nakshatra.ROHINI, Nakshatra.THIRUVATHIRAI, Nakshatra.POOSAM, Nakshatra.UTHIRAM, Nakshatra.UTHIRADAM,
        Nakshatra.THIRUVONAM, Nakshatra.AVITTAM, Nakshatra.SATHAYAM, Nakshatra.UTHIRATTATHI
    )
    private val KEEL = setOf(
        Nakshatra.BHARANI, Nakshatra.KARTHIGAI, Nakshatra.AAYILYAM, Nakshatra.MAGAM, Nakshatra.POORAM,
        Nakshatra.VISAKAM, Nakshatra.MOOLAM, Nakshatra.POORADAM, Nakshatra.POORATTATHI
    )

    fun nokkuNaal(n: Nakshatra): NokkuNaal = when (n) {
        in MEL -> NokkuNaal.MEL
        in KEEL -> NokkuNaal.KEEL
        else -> NokkuNaal.SAMA
    }

    /** Natal rasi that has Chandrashtamam when the Moon transits [moonRasi] (Moon in the 8th). */
    fun chandrashtamamRasi(moonRasi: Rasi): Rasi = Rasi.entries[(moonRasi.ordinal + 5) % 12]

    /** Natchathirams that have at least one padam inside [rasi]. */
    fun nakshatrasIn(rasi: Rasi): List<Nakshatra> {
        val first = (rasi.ordinal * 9) / 4
        val last = ((rasi.ordinal + 1) * 9 + 3) / 4 - 1
        return (first..last).map { Nakshatra.entries[it] }
    }
}
