# Tamil Naatkaatti Pro

An offline Tamil calendar and panchangam app for Android. No ads. No tracking. No internet permission. Every feature is free.

Package: `com.tamilnaatkaatti.pro` · Android 8.0 (API 26) to Android 15 (API 35)

## Build status

Phase 1 is in this repo:

- Gradle project with an `:app` module (Android, Compose, Material 3) and an `:engine` module (pure Kotlin).
- Panchangam engine with JVM unit tests.
- Room database schema for every tool (Moi, Chit, Notes, Expiry, Invoice, Water).
- Daily sheet view and Monthly grid view, swipe to change day or month, Today button, date picker.
- Tamil and English toggle, 4 colour themes, 26 locations.
- `app/src/main/assets/holidays_2026_2027.json` with 431 events.
- GitHub Actions workflow that runs the engine tests and builds `app-debug.apk`.

Phase 2 is in this repo too:

- Rasipalan for all 12 rasis: daily, weekly, monthly, yearly. Worked out from real transits (gochara), not random text.
- Guru Peyarchi Palangal: every Jupiter rasi change in 2026 and 2027, with the result for each rasi.
- Thirumana Porutham: the 10 poruthams from the girl's and boy's star and rasi.
- Astrology guide: 36 searchable questions and answers in Tamil and English.
- Share Daily Sheet: draws the day as a 1080 x 1600 PNG and opens the share sheet (WhatsApp and others).
- Daily morning notification at a time you pick, with Tamil date, Nalla Neram, Rahu Kalam and festival.
- 4 themes, applied to the app and to the share image.

Phase 3 is in this repo too (Tools tab):

- Moi Ledger: functions, entries (name, village, amount, received or given), live totals, search, CSV and PDF export.
- Chit Fund: group setup, one row per month, auction discount, dividend and payable worked out for you, paid status.
- Invoice: customer, item list, discount, tax, totals, PDF save and PDF share.
- Age Calculator and Age Difference.
- Expiry Manager: medicines, documents, groceries, with a daily alert check.
- Water Reminder: daily goal, quick add, interval reminders inside your waking hours.
- Notes and To-Do tied to calendar dates, with optional reminders. Shown on the daily sheet and as a dot on the month grid.
- Devotional Sounds: temple bell and Om, made inside the app (no audio files).
- JSON Backup and Restore of every table.

Exports and backups use the Android file picker, so the app needs no storage permission.

## Get the APK

Every push runs `.github/workflows/build-apk.yml`. Open the run in the Actions tab and download the `tamil-naatkaatti-pro-debug-apk` artifact.

Local build: `./gradlew :engine:test :app:assembleDebug` (needs JDK 17 and the Android SDK).

## How the panchangam is worked out

- Sun: truncated VSOP87 Earth series (Meeus, Appendix III). About 1 arc second.
- Moon: Meeus chapter 47, full longitude table. About 10 arc seconds.
- Ayanamsa: Lahiri, set so the 2026 Makara and Mesha sankranti times match Drik Panchang to about a minute.
- Tamil month: if the sankranti is before sunset, that day is day 1. Otherwise the next day.
- Thithi, Natchathiram, Yogam and Karanam come with start and end times.
- Rahu Kalam, Yamagandam, Kuligai and Gowri use 8 equal parts of the day. Pick the fixed 6 AM clock (like printed sheets) or real sunrise in Settings.
- Nalla Neram is the good Gowri slots that do not clash with Rahu Kalam or Yamagandam.

The tests check the engine against real published times. These include the 2026 eclipse new and full moons, the March equinox, the December solstice and the Drik sankranti times.

## How the rasipalan works

Nothing is made up per day. The app finds where each graha really is, counts the house from your birth rasi, and shows the classical result for that house from `app/src/main/assets/rasipalan_rules.json`.

- Daily: the Moon at sunrise. House 8 is flagged as Chandrashtamam.
- Weekly: the Moon for each of the 7 days, with good and careful days.
- Monthly: the Sun's house, plus the daily Moon count.
- Yearly: Jupiter, Saturn, Rahu and Ketu, with Ezharai, Ashtama and Ardhashtama Sani.

Jupiter, Saturn and Rahu are tested against the 2026 Drik dates. Guru into Kadagam on 2 Jun 2026 and into Simmam on 31 Oct 2026 both land within an hour. Rahu into Magaram on 5 Dec 2026 lands within 2 hours.

Limits: gochara only. It does not know your lagnam or dasa periods, so it cannot match a personal horoscope reading.

## Known gaps

- **Drik vs Vakya.** The engine uses the Drik (Thirukanitha) method. Many printed Tamil calendars use Vakya. They can be one day apart. Example: Thai 1 2026 is 14 Jan by Drik, but the Govt Pongal holiday is 15 Jan.
- **Gowri table.** Published tables do not all agree, mainly for Monday and for night slots. The table is plain data in `engine/.../panchangam/WeekdayRules.kt`. Check it against your trusted Pambu Panchangam.
- **Muhurtham days are rule-based.** They use thithi, star, weekday, karanam and month only. No lagnam. Treat them as a shortlist.
- **Vasthu days** follow the fixed Tamil dates, so the Drik vs Vakya gap can move them by a day. No pooja time is given.
- **2027 Govt list.** Telugu New Year, Mahaveer Jayanthi, Krishna Jayanthi and Vinayagar Chathurthi 2027 are computed dates and marked `tentative`. Check them against G.O.(Ms.) No. 613.
- **Muslim holidays** depend on moon sighting.
- **Porutham** checks stars and rasis only. Some rules (Rasi, Vasiyam, Stree Deergham cut-offs) differ between families and books. The rules are plain code in `engine/.../astrology/Porutham.kt`.
- **Notification time** uses WorkManager. Android can delay it by a few minutes in battery saver. Exact alarms would need an extra permission.
- **Chit maths** assumes the common auction rule: discount minus commission, shared equally by all members. Some chit companies split it another way. The rule lives in `engine/.../tools/Calculators.kt`.
- **Water reminders** cannot run more often than every 15 minutes (an Android limit).
- **Restore replaces data.** It does not merge. It runs in one transaction, so a bad file changes nothing.
- **Vakya Guru Peyarchi** dates are weeks apart from Drik ones (for 2026 Vakya says 26 May). The app shows Drik.

## Editing the holiday file

`app/src/main/assets/holidays_2026_2027.json` has one event per line:

```json
{"date":"2026-11-08","kind":"GOVT_HOLIDAY","ta":"தீபாவளி","en":"Deepavali","holiday":true}
```

- `kind`: `GOVT_HOLIDAY`, `FESTIVAL`, `VIRATHAM`, `MUHURTHAM`, `VASTHU`
- `religion`: `HINDU` (default), `MUSLIM`, `CHRISTIAN`, `JAIN`, `NATIONAL`, `OTHER`
- `holiday`: true if offices close
- `tentative`: true if the date is not final
- `tag`, `note`: optional

The same goes for `rasipalan_rules.json` (result text for each house) and `astro_guide.json` (the Q&A guide).

If a file has a mistake, the app still opens. It shows an error in Settings and on the daily sheet.

To rebuild the file from the engine rules, run `./gradlew :engine:generateHolidaySeed`. This **overwrites** hand edits. The Govt list lives in `engine/src/test/.../seed/HolidaySeedGenerator.kt`.
