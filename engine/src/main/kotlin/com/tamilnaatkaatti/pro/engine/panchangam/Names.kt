package com.tamilnaatkaatti.pro.engine.panchangam

/** Anything that has a Tamil and an English label. */
interface Bilingual {
    val ta: String
    val en: String
}

data class Label(override val ta: String, override val en: String) : Bilingual

enum class TamilWeekday(override val ta: String, override val en: String) : Bilingual {
    SUNDAY("ஞாயிறு", "Sunday"),
    MONDAY("திங்கள்", "Monday"),
    TUESDAY("செவ்வாய்", "Tuesday"),
    WEDNESDAY("புதன்", "Wednesday"),
    THURSDAY("வியாழன்", "Thursday"),
    FRIDAY("வெள்ளி", "Friday"),
    SATURDAY("சனி", "Saturday");

    companion object {
        fun of(date: java.time.LocalDate): TamilWeekday = entries[date.dayOfWeek.value % 7]
    }
}

/** Solar months. Index 0 is Chithirai (Sun in Mesham). */
enum class TamilMonth(override val ta: String, override val en: String) : Bilingual {
    CHITHIRAI("சித்திரை", "Chithirai"),
    VAIKASI("வைகாசி", "Vaikasi"),
    AANI("ஆனி", "Aani"),
    AADI("ஆடி", "Aadi"),
    AAVANI("ஆவணி", "Aavani"),
    PURATTASI("புரட்டாசி", "Purattasi"),
    AIPPASI("ஐப்பசி", "Aippasi"),
    KARTHIGAI("கார்த்திகை", "Karthigai"),
    MARGAZHI("மார்கழி", "Margazhi"),
    THAI("தை", "Thai"),
    MAASI("மாசி", "Maasi"),
    PANGUNI("பங்குனி", "Panguni"),
}

/** Amanta lunar months. Index 0 is Chaitra. */
enum class LunarMonthName(override val ta: String, override val en: String) : Bilingual {
    CHAITRA("சைத்ர", "Chaitra"),
    VAISAKHA("வைசாக", "Vaisakha"),
    JYESHTA("ஜ்யேஷ்ட", "Jyeshta"),
    ASHADHA("ஆஷாட", "Ashadha"),
    SHRAVANA("ஸ்ராவண", "Shravana"),
    BHADRAPADA("பாத்ரபத", "Bhadrapada"),
    ASHVINA("ஆஸ்வயுஜ", "Ashvina"),
    KARTIKA("கார்த்திக", "Kartika"),
    MARGASHIRSHA("மார்கசீர்ஷ", "Margashirsha"),
    PAUSHA("பௌஷ", "Pausha"),
    MAGHA("மாக", "Magha"),
    PHALGUNA("பால்குன", "Phalguna"),
}

enum class Rasi(override val ta: String, override val en: String) : Bilingual {
    MESHAM("மேஷம்", "Mesham"),
    RISHABAM("ரிஷபம்", "Rishabam"),
    MITHUNAM("மிதுனம்", "Mithunam"),
    KADAGAM("கடகம்", "Kadagam"),
    SIMMAM("சிம்மம்", "Simmam"),
    KANNI("கன்னி", "Kanni"),
    THULAM("துலாம்", "Thulam"),
    VIRUCHIGAM("விருச்சிகம்", "Viruchigam"),
    DHANUSU("தனுசு", "Dhanusu"),
    MAGARAM("மகரம்", "Magaram"),
    KUMBAM("கும்பம்", "Kumbam"),
    MEENAM("மீனம்", "Meenam"),
}

enum class Nakshatra(override val ta: String, override val en: String) : Bilingual {
    ASWINI("அஸ்வினி", "Aswini"),
    BHARANI("பரணி", "Bharani"),
    KARTHIGAI("கார்த்திகை", "Karthigai"),
    ROHINI("ரோகிணி", "Rohini"),
    MIRUGASEERIDAM("மிருகசீரிடம்", "Mirugaseeridam"),
    THIRUVATHIRAI("திருவாதிரை", "Thiruvathirai"),
    PUNARPOOSAM("புனர்பூசம்", "Punarpoosam"),
    POOSAM("பூசம்", "Poosam"),
    AAYILYAM("ஆயில்யம்", "Aayilyam"),
    MAGAM("மகம்", "Magam"),
    POORAM("பூரம்", "Pooram"),
    UTHIRAM("உத்திரம்", "Uthiram"),
    HASTHAM("அஸ்தம்", "Hastham"),
    CHITHIRAI("சித்திரை", "Chithirai"),
    SWATHI("சுவாதி", "Swathi"),
    VISAKAM("விசாகம்", "Visakam"),
    ANUSHAM("அனுஷம்", "Anusham"),
    KETTAI("கேட்டை", "Kettai"),
    MOOLAM("மூலம்", "Moolam"),
    POORADAM("பூராடம்", "Pooradam"),
    UTHIRADAM("உத்திராடம்", "Uthiradam"),
    THIRUVONAM("திருவோணம்", "Thiruvonam"),
    AVITTAM("அவிட்டம்", "Avittam"),
    SATHAYAM("சதயம்", "Sathayam"),
    POORATTATHI("பூரட்டாதி", "Poorattathi"),
    UTHIRATTATHI("உத்திரட்டாதி", "Uthirattathi"),
    REVATHI("ரேவதி", "Revathi"),
}

/** Tithi number 1..30. 1..15 is Valarpirai (waxing), 16..30 is Theipirai (waning). */
data class Tithi(val number: Int) : Bilingual {
    init {
        require(number in 1..30) { "Tithi must be 1..30, was $number" }
    }

    val paksha: Paksha get() = if (number <= 15) Paksha.VALARPIRAI else Paksha.THEIPIRAI

    /** 1..15 inside the paksha. */
    val dayInPaksha: Int get() = if (number <= 15) number else number - 15

    override val ta: String
        get() = when (number) {
            15 -> "பௌர்ணமி"
            30 -> "அமாவாசை"
            else -> TA[dayInPaksha - 1]
        }

    override val en: String
        get() = when (number) {
            15 -> "Pournami"
            30 -> "Amavasai"
            else -> EN[dayInPaksha - 1]
        }

    companion object {
        private val TA = listOf(
            "பிரதமை", "துவிதியை", "திருதியை", "சதுர்த்தி", "பஞ்சமி", "சஷ்டி", "சப்தமி",
            "அஷ்டமி", "நவமி", "தசமி", "ஏகாதசி", "துவாதசி", "திரயோதசி", "சதுர்த்தசி"
        )
        private val EN = listOf(
            "Prathamai", "Dhuvithiyai", "Thiruthiyai", "Chathurthi", "Panchami", "Sashti", "Sapthami",
            "Ashtami", "Navami", "Dasami", "Ekadasi", "Dhuvadasi", "Thirayodasi", "Chathurdasi"
        )
    }
}

enum class Paksha(override val ta: String, override val en: String) : Bilingual {
    VALARPIRAI("வளர்பிறை", "Valarpirai (Waxing)"),
    THEIPIRAI("தேய்பிறை", "Theipirai (Waning)"),
}

enum class Yogam(override val ta: String, override val en: String) : Bilingual {
    VISHKAMBHA("விஷ்கம்பம்", "Vishkambha"),
    PREETHI("ப்ரீதி", "Preethi"),
    AAYUSHMAN("ஆயுஷ்மான்", "Aayushman"),
    SOUBHAGYA("சௌபாக்கியம்", "Soubhagya"),
    SOBHANA("சோபனம்", "Sobhana"),
    ATHIGANDA("அதிகண்டம்", "Athiganda"),
    SUKARMA("சுகர்மம்", "Sukarma"),
    DHRITHI("திருதி", "Dhrithi"),
    SOOLA("சூலம்", "Soola"),
    GANDA("கண்டம்", "Ganda"),
    VRIDDHI("விருத்தி", "Vriddhi"),
    DHRUVA("துருவம்", "Dhruva"),
    VYAGHATHA("வியாகாதம்", "Vyaghatha"),
    HARSHANA("ஹர்ஷணம்", "Harshana"),
    VAJRA("வஜ்ரம்", "Vajra"),
    SIDDHI("சித்தி", "Siddhi"),
    VYATHIPATHA("வியதீபாதம்", "Vyathipatha"),
    VARIYAN("வரீயான்", "Variyan"),
    PARIGHA("பரிகம்", "Parigha"),
    SIVA("சிவம்", "Siva"),
    SIDDHA("சித்தம்", "Siddha"),
    SADHYA("சாத்தியம்", "Sadhya"),
    SUBHA("சுபம்", "Subha"),
    SUKLA("சுக்லம்", "Sukla"),
    BRAHMA("பிரம்மம்", "Brahma"),
    INDHRA("ஐந்திரம்", "Indhra"),
    VAIDHRUTHI("வைதிருதி", "Vaidhruthi");

    val isInauspicious: Boolean
        get() = this in setOf(VISHKAMBHA, ATHIGANDA, SOOLA, GANDA, VYAGHATHA, VAJRA, VYATHIPATHA, PARIGHA, VAIDHRUTHI)
}

enum class Karanam(override val ta: String, override val en: String) : Bilingual {
    BAVA("பவம்", "Bava"),
    BALAVA("பாலவம்", "Balava"),
    KAULAVA("கௌலவம்", "Kaulava"),
    TAITILA("தைதுலம்", "Taitila"),
    GARA("கரசை", "Gara"),
    VANIJA("வணிசை", "Vanija"),
    VISHTI("பத்திரை (விஷ்டி)", "Vishti (Bhadra)"),
    SAKUNI("சகுனி", "Sakuni"),
    CHATUSHPADA("சதுஷ்பாதம்", "Chatushpada"),
    NAGAVA("நாகவம்", "Nagava"),
    KIMSTUGHNA("கிம்ஸ்துக்னம்", "Kimstughna");

    companion object {
        /** [half] is the half-tithi index 0..59 counted from new moon. */
        fun fromHalfTithi(half: Int): Karanam = when (half) {
            0 -> KIMSTUGHNA
            57 -> SAKUNI
            58 -> CHATUSHPADA
            59 -> NAGAVA
            else -> entries[(half - 1) % 7]
        }
    }
}

/** The 60-year Tamil cycle. Index 0 (Prabhava) began in April 1987. */
object TamilYearNames {
    val TA = listOf(
        "பிரபவ", "விபவ", "சுக்ல", "பிரமோதூத", "பிரசோற்பத்தி", "ஆங்கீரச", "ஸ்ரீமுக", "பவ", "யுவ", "தாது",
        "ஈஸ்வர", "வெகுதானிய", "பிரமாதி", "விக்கிரம", "விஷு", "சித்திரபானு", "சுபானு", "தாரண", "பார்த்திப", "விய",
        "சர்வசித்து", "சர்வதாரி", "விரோதி", "விக்ருதி", "கர", "நந்தன", "விஜய", "ஜய", "மன்மத", "துன்முகி",
        "ஹேவிளம்பி", "விளம்பி", "விகாரி", "சார்வரி", "பிலவ", "சுபகிருது", "சோபகிருது", "குரோதி", "விசுவாவசு", "பராபவ",
        "பிலவங்க", "கீலக", "சௌமிய", "சாதாரண", "விரோதகிருது", "பரிதாபி", "பிரமாதீச", "ஆனந்த", "ராட்சச", "நள",
        "பிங்கள", "காளயுக்தி", "சித்தார்த்தி", "ரௌத்திரி", "துன்மதி", "துந்துபி", "ருத்ரோத்காரி", "ரக்தாட்சி", "குரோதன", "அட்சய"
    )
    val EN = listOf(
        "Prabhava", "Vibhava", "Sukla", "Pramodhootha", "Prajorpathi", "Aangirasa", "Srimukha", "Bhava", "Yuva", "Dhathu",
        "Eeswara", "Vehudhanya", "Pramathi", "Vikrama", "Vishu", "Chitrabhanu", "Subhanu", "Dharana", "Parthiba", "Viya",
        "Sarvajith", "Sarvadhari", "Virodhi", "Vikruthi", "Kara", "Nandhana", "Vijaya", "Jaya", "Manmatha", "Dhunmukhi",
        "Hevilambi", "Vilambi", "Vikari", "Sarvari", "Plava", "Subakrith", "Sobakrith", "Krodhi", "Visuvasu", "Parabhava",
        "Plavanga", "Keelaka", "Saumya", "Sadharana", "Virodhikrith", "Paridhabi", "Pramadhisa", "Aanandha", "Rakshasa", "Nala",
        "Pingala", "Kalayukthi", "Siddharthi", "Raudhri", "Dhunmathi", "Dhundhubi", "Rudhrodhgari", "Raktakshi", "Krodhana", "Akshaya"
    )

    fun label(index: Int): Label = Label(TA[index], EN[index])
}

enum class Direction(override val ta: String, override val en: String) : Bilingual {
    EAST("கிழக்கு", "East"),
    WEST("மேற்கு", "West"),
    NORTH("வடக்கு", "North"),
    SOUTH("தெற்கு", "South"),
}

enum class NokkuNaal(override val ta: String, override val en: String) : Bilingual {
    MEL("மேல் நோக்கு நாள்", "Mel Nokku Naal (Upward)"),
    KEEL("கீழ் நோக்கு நாள்", "Keel Nokku Naal (Downward)"),
    SAMA("சம நோக்கு நாள்", "Sama Nokku Naal (Level)"),
}

enum class GowriType(override val ta: String, override val en: String, val isGood: Boolean) : Bilingual {
    AMIRDHAM("அமிர்தம்", "Amirdham", true),
    UTHI("உத்தி", "Uthi", true),
    LAABAM("லாபம்", "Laabam", true),
    DHANAM("தனம்", "Dhanam", true),
    SUGAM("சுகம்", "Sugam", true),
    ROGAM("ரோகம்", "Rogam", false),
    SORAM("சோரம்", "Soram", false),
    VISHAM("விஷம்", "Visham", false),
}
