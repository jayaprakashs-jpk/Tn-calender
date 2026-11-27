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

Phase 2 and Phase 3 features are not built yet.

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

## Known gaps

- **Drik vs Vakya.** The engine uses the Drik (Thirukanitha) method. Many printed Tamil calendars use Vakya. They can be one day apart. Example: Thai 1 2026 is 14 Jan by Drik, but the Govt Pongal holiday is 15 Jan.
- **Gowri table.** Published tables do not all agree, mainly for Monday and for night slots. The table is plain data in `engine/.../panchangam/WeekdayRules.kt`. Check it against your trusted Pambu Panchangam.
- **Muhurtham days are rule-based.** They use thithi, star, weekday, karanam and month only. No lagnam. Treat them as a shortlist.
- **Vasthu days** follow the fixed Tamil dates, so the Drik vs Vakya gap can move them by a day. No pooja time is given.
- **2027 Govt list.** Telugu New Year, Mahaveer Jayanthi, Krishna Jayanthi and Vinayagar Chathurthi 2027 are computed dates and marked `tentative`. Check them against G.O.(Ms.) No. 613.
- **Muslim holidays** depend on moon sighting.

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

If the file has a mistake, the app still opens. It shows an error in Settings and on the daily sheet.

To rebuild the file from the engine rules, run `./gradlew :engine:generateHolidaySeed`. This **overwrites** hand edits. The Govt list lives in `engine/src/test/.../seed/HolidaySeedGenerator.kt`.
