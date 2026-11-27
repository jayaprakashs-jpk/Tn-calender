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
}
