package com.tamilnaatkaatti.pro.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.engine.panchangam.Bilingual
import com.tamilnaatkaatti.pro.engine.panchangam.Label

val LocalLanguage = staticCompositionLocalOf { AppLanguage.TAMIL }

fun Bilingual.text(lang: AppLanguage): String = if (lang == AppLanguage.TAMIL) ta else en

/** Picks the label for the language chosen in settings. */
@Composable
@ReadOnlyComposable
fun tr(label: Bilingual): String = label.text(LocalLanguage.current)

private fun t(ta: String, en: String) = Label(ta, en)

/** Every fixed UI string, in Tamil and English. */
object S {
    val appName = t("தமிழ் நாட்காட்டி ப்ரோ", "Tamil Naatkaatti Pro")
    val daily = t("தினசரி", "Daily")
    val monthly = t("மாதம்", "Monthly")
    val settings = t("அமைப்புகள்", "Settings")
    val today = t("இன்று", "Today")
    val pickDate = t("தேதி தேர்வு", "Pick date")
    val ok = t("சரி", "OK")
    val cancel = t("ரத்து", "Cancel")
    val loading = t("கணக்கிடுகிறது…", "Calculating…")
    val year = t("வருடம்", "Year")
    val previousMonth = t("முந்தைய மாதம்", "Previous month")
    val nextMonth = t("அடுத்த மாதம்", "Next month")

    val nallaNeram = t("நல்ல நேரம்", "Nalla Neram")
    val morning = t("காலை", "Morning")
    val evening = t("மாலை", "Evening")
    val gowriNallaNeram = t("கௌரி நல்ல நேரம்", "Gowri Nalla Neram")
    val rahuKalam = t("ராகு காலம்", "Rahu Kalam")
    val yamagandam = t("எமகண்டம்", "Yamagandam")
    val kuligai = t("குளிகை", "Kuligai")
    val soolam = t("சூலம்", "Soolam")
    val parigaram = t("பரிகாரம்", "Parigaram")
    val nokkuNaal = t("நோக்கு நாள்", "Nokku Naal")
    val chandrashtamam = t("சந்திராஷ்டமம்", "Chandrashtamam")
    val panchangam = t("பஞ்சாங்கம்", "Panchangam")
    val thithi = t("திதி", "Thithi")
    val natchathiram = t("நட்சத்திரம்", "Natchathiram")
    val yogam = t("யோகம்", "Yogam")
    val karanam = t("கரணம்", "Karanam")
    val paksha = t("பட்சம்", "Paksha")
    val lunarMonth = t("சந்திர மாதம்", "Lunar month")
    val adhika = t("அதிக", "Adhika")
    val sunRasi = t("சூரியன் ராசி", "Sun rasi")
    val moonRasi = t("சந்திரன் ராசி", "Moon rasi")
    val sunrise = t("சூரிய உதயம்", "Sunrise")
    val sunset = t("சூரிய அஸ்தமனம்", "Sunset")
    val moonrise = t("சந்திர உதயம்", "Moonrise")
    val noMoonrise = t("இன்று இல்லை", "None today")
    val ayanamsa = t("அயனாம்சம் (லஹிரி)", "Ayanamsa (Lahiri)")
    val sankranti = t("மாதப் பிறப்பு", "Month begins (Sankranti)")
    val upTo = t("வரை", "until")
    val then = t("பின்", "then")
    val nextDay = t("மறுநாள்", "next day")
    val gowriPanchangam = t("கௌரி பஞ்சாங்கம்", "Gowri Panchangam")
    val day = t("பகல்", "Day")
    val night = t("இரவு", "Night")
    val showGowri = t("கௌரி அட்டவணை காட்டு", "Show Gowri table")
    val hideGowri = t("கௌரி அட்டவணை மறை", "Hide Gowri table")
    val festivals = t("விசேஷங்கள்", "Festivals & events")
    val governmentHoliday = t("அரசு விடுமுறை", "Govt holiday")
    val tentative = t("உறுதி செய்யவும்", "to be confirmed")
    val noEvents = t("இந்த மாதம் நிகழ்வுகள் இல்லை", "No events this month")
    val kalamTraditional = t("நேரங்கள்: பாரம்பரிய காலை 6 மணி கணக்கு", "Times: traditional 6 AM clock")
    val kalamSunrise = t("நேரங்கள்: உண்மையான சூரிய உதயக் கணக்கு", "Times: from actual sunrise")
    val holidayFileError = t("விடுமுறை கோப்பைப் படிக்க முடியவில்லை", "Could not read the holiday file")

    val language = t("மொழி", "Language")
    val tamil = t("தமிழ்", "Tamil")
    val english = t("ஆங்கிலம்", "English")
    val theme = t("வண்ணத் தீம்", "Colour theme")
    val themeRedGold = t("பாரம்பரிய சிவப்பு & தங்கம்", "Traditional Red & Gold")
    val themeSaffron = t("கோயில் காவி", "Temple Saffron")
    val themeDark = t("இருண்ட தீம்", "Dark Mode")
    val themeGreen = t("தூய பச்சை", "Clean Green")
    val location = t("ஊர்", "Location")
    val kalamMode = t("ராகு காலம் / கௌரி கணக்கு முறை", "Rahu Kalam / Gowri method")
    val modeTraditional = t("பாரம்பரியம் (காலை 6 முதல் மாலை 6)", "Traditional (6 AM to 6 PM)")
    val modeSunrise = t("சூரிய உதயம் முதல் அஸ்தமனம் வரை", "Actual sunrise to sunset")
    val about = t("பற்றி", "About")
    val aboutOffline = t(
        "இணையம் தேவையில்லை. விளம்பரம் இல்லை. கண்காணிப்பு இல்லை. அனைத்து வசதிகளும் இலவசம்.",
        "No internet needed. No ads. No tracking. Every feature is free."
    )
    val proUnlocked = t("ப்ரோ வசதிகள்: திறக்கப்பட்டது", "Pro features: unlocked")
    val engineNote = t(
        "பஞ்சாங்கம் திருக்கணித (Drik) முறையில் Meeus/VSOP87 கணக்கீடு மற்றும் லஹிரி அயனாம்சம் கொண்டு கணக்கிடப்படுகிறது. வாக்கிய பஞ்சாங்கத்துடன் சில நாட்கள் ஒரு நாள் வேறுபடலாம்.",
        "Panchangam is computed with the Thirukanitha (Drik) method using Meeus and VSOP87 formulas with Lahiri ayanamsa. Printed Vakya panchangams can differ by a day on some dates."
    )
    val holidayCount = t("விடுமுறை கோப்பில் உள்ள நிகழ்வுகள்", "Events in holiday file")

    // Phase 2
    val share = t("பகிர்", "Share")
    val shareSheet = t("தினசரி தாளைப் பகிர்", "Share daily sheet")
    val astrology = t("ஜோதிடம்", "Astrology")
    val rasipalan = t("ராசி பலன்", "Rasipalan")
    val rasipalanSub = t("தினசரி, வார, மாத, வருட பலன்", "Daily, weekly, monthly, yearly")
    val guruPeyarchi = t("குரு பெயர்ச்சி பலன்கள்", "Guru Peyarchi Palangal")
    val guruPeyarchiSub = t("குரு ராசி மாற்றமும் 12 ராசி பலனும்", "Jupiter's rasi changes and results for all 12 rasis")
    val porutham = t("திருமணப் பொருத்தம்", "Thirumana Porutham")
    val poruthamSub = t("நட்சத்திர அடிப்படையில் 10 பொருத்தங்கள்", "The 10 poruthams from birth stars")
    val guide = t("ஜோதிட கையேடு", "Astrology Guide")
    val guideSub = t("கேள்வி பதில், தேடலாம்", "Searchable questions and answers")
    val back = t("பின்செல்", "Back")
    val myRasi = t("என் ராசி", "My rasi")
    val pickRasi = t("உங்கள் ஜென்ம ராசியைத் தேர்ந்தெடுக்கவும்", "Pick your birth rasi")
    val tabDaily = t("இன்று", "Daily")
    val tabWeekly = t("வாரம்", "Weekly")
    val tabMonthly = t("மாதம்", "Monthly")
    val tabYearly = t("வருடம்", "Yearly")
    val house = t("ஆம் இடம்", "th house")
    val moonIn = t("சந்திரன்", "Moon in")
    val chandrashtamamWarning = t("இன்று உங்களுக்குச் சந்திராஷ்டமம்", "Chandrashtamam for you today")
    val fromTime = t("முதல்", "from")
    val goodDays = t("நல்ல நாட்கள்", "Good days")
    val cautionDays = t("கவனமான நாட்கள்", "Careful days")
    val chandrashtamamDays = t("சந்திராஷ்டம நாட்கள்", "Chandrashtamam days")
    val summary = t("சுருக்கம்", "Summary")
    val sunTransit = t("சூரியன் சஞ்சாரம்", "Sun transit")
    val jupiterTransit = t("குரு சஞ்சாரம்", "Jupiter transit")
    val saturnTransit = t("சனி சஞ்சாரம்", "Saturn transit")
    val rahuTransit = t("ராகு சஞ்சாரம்", "Rahu transit")
    val ketuTransit = t("கேது சஞ்சாரம்", "Ketu transit")
    val saniPhase = t("சனி நிலை", "Sani phase")
    val vakra = t("வக்கிரம்", "retrograde")
    val gocharaNote = t(
        "இந்த பலன் கோசார முறையில் (கிரகங்களின் உண்மையான நிலை) கணக்கிடப்பட்டது. தனிப்பட்ட ஜாதகத்தின் தசா புக்தியை இது கணக்கில் கொள்ளாது.",
        "Worked out from gochara (where the planets really are). It does not include your personal dasa periods."
    )
    val girl = t("பெண்", "Girl")
    val boy = t("ஆண்", "Boy")
    val star = t("நட்சத்திரம்", "Star")
    val rasi = t("ராசி", "Rasi")
    val check = t("பொருத்தம் பார்", "Check match")
    val scoreOutOf = t("மதிப்பெண் (10 இல்)", "Score (out of 10)")
    val poruthamNote = t(
        "இது நட்சத்திரப் பொருத்தம் மட்டுமே. செவ்வாய் தோஷம், தசா சந்தி போன்றவற்றை ஜோதிடர் முழு ஜாதகத்தில் பார்க்க வேண்டும்.",
        "This is star matching only. An astrologer should still check Sevvai dosham, dasa periods and the full charts."
    )
    val search = t("தேடு", "Search")
    val all = t("அனைத்தும்", "All")
    val noResults = t("எதுவும் கிடைக்கவில்லை", "Nothing found")
    val fileError = t("கோப்பைப் படிக்க முடியவில்லை", "Could not read the file")
    val notifications = t("தினசரி அறிவிப்பு", "Daily notification")
    val notificationsSub = t("தினமும் காலை தமிழ் தேதி, நல்ல நேரம், விசேஷம்", "Tamil date, Nalla Neram and festival each morning")
    val notificationTime = t("அறிவிப்பு நேரம்", "Notification time")
    val notificationDenied = t("அறிவிப்பு அனுமதி மறுக்கப்பட்டது. Android அமைப்புகளில் இயக்கவும்.", "Notification permission was denied. Turn it on in Android settings.")
    val changeTime = t("நேரம் மாற்று", "Change time")
}
