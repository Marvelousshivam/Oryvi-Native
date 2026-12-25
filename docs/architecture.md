# How Oryvi is put together

## Two parts

**`core`** is plain Kotlin with no Android in it. It holds everything that must be right: the prediction, the record format, encryption of backups, imports, health pages and translations. Its tests run in seconds on any computer.

**`app`** is the Android side: screens in Jetpack Compose, storage on the phone, reminders, the widget and Health Connect. It holds no cycle maths.

The rule: if a mistake could give someone a wrong date or lose their record, the code belongs in `core`, with a test.

## What happens when someone logs a day

1. A screen calls `OryviModel.log(date, log)`.
2. The model makes a new copy of the whole record. Nothing is changed in place, so a screen can't show half an update.
3. The new record goes to the screens at once, and to disk in the background. Closing the app doesn't cancel the save.
4. After saving, the next reminder is set and the widgets redrawn.
5. If a backup location is chosen, the backup is marked as due. It's written when the person leaves the app.

`CycleEngine.state(data, today)` then answers everything the home screen asks: the day, the phase, the range, the chance for each day, and whether the period is late. **It's worked out from the logs every time and never saved,** so correcting an old date corrects everything after it.

## `core`, file by file

| File | Job |
|---|---|
| `Model.kt` | What a record is made of: `OryviData`, `DayLog`, `CycleSettings` |
| `CycleEngine.kt` | Turns logs into periods, cycles, phases, ranges and reminders that are due |
| `Prediction.kt` | The maths: learns a person's cycles and gives a chance for each length |
| `Signs.kt` | Works out ovulation from tests and temperatures, looking back only |
| `Patterns.kt`, `Usual.kt`, `BodyPatterns.kt`, `Thing.kt` | Symptoms that keep coming back, what's usual around now, averages by phase, and one thing followed across the calendar |
| `Codec.kt` | The record as JSON, and back |
| `Backup.kt` | The encrypted backup file |
| `Csv.kt`, `History.kt`, `OtherApps.kt` | Spreadsheets, any list of dates, and files from Clue, Flo and drip |
| `PeriodDays.kt` | Marking a period by tapping days |
| `Summary.kt` | The page for a doctor |
| `Learn.kt` | The 14 health pages, with their sources |
| `Language.kt` | The languages. The words are in `resources/lang/*.json` |

## `app`, file by file

| File | Job |
|---|---|
| `MainActivity.kt` | Starts the app, asks for the fingerprint, and blocks screenshots in the released version |
| `OryviModel.kt` | Holds the record while the app is open. Every change goes through it |
| `Store.kt` | Reads and writes the encrypted file |
| `Reminders.kt` | Sets one alarm at a time. Each sets the next |
| `Health.kt` | Reads Health Connect. It never writes there |
| `Pdf.kt`, `Words.kt` | The PDF and leaflets, and `tr("…")` for translated text |
| `Widget.kt`, `WidgetArt.kt`, `Shapes.kt` | The widgets, how they're drawn (Android's own canvas, because widgets can't use Compose), and the shapes and colours they share with the app |
| `ui/OryviApp.kt` | Decides what to show: setup, the lock, or one of the four tabs |
| `ui/HomeScreen.kt`, `Lotus.kt`, `NextPeriod.kt` | The home screen, the lotus and its ring of days, and the chance for each day |
| `ui/CalendarScreen.kt`, `PatternsScreen.kt`, `SettingsScreen.kt` | The other tabs |
| `ui/Onboarding.kt`, `LogSheet.kt`, `LearnScreen.kt`, `Care.kt`, `HealthPanel.kt`, `BringHistory.kt` | Setup, logging, health pages, medicines and supplies, body signs, and imports |
| `ui/Parts.kt`, `FloatingPill.kt`, `MoodFace.kt`, `Theme.kt` | Shared pieces |

## Storage

**On the phone.** One file, `oryvi.bin`, in the app's private folder that Android never backs up. It's AES-256-GCM, with a key that stays in Android Keystore. Each save writes a new file and then swaps it in, so a crash can't leave half a record.

If the file can't be opened, Oryvi says so and **does not overwrite it** until the person decides.

**The backup file.**

```
ORYVI1
{ header as JSON: how the keys were made, and the data key locked twice }
12-byte nonce + the record, AES-256-GCM
```

- A random key encrypts the record.
- That key is locked once with the passphrase (PBKDF2-HMAC-SHA256, 600,000 rounds) and once with a 160-bit recovery key.
- The header is authenticated along with the record, so changing either breaks the file.
- Losing both the passphrase and the recovery key means the backup can't be opened by anyone.

**Changing the format.** Add new fields so that old files still open: `Codec.decode` treats a missing field as "not told". Raise `VERSION` only if an old app would misread a new file. Don't rename the values of an `enum` in `Model.kt`, because their names are what's stored.

## Privacy rules the code enforces

- `AndroidManifest.xml` removes the internet permission even if a library asks for it, and both the release script and the GitHub build ([`github/build.yml`](github/build.yml)) check the finished app.
- Nothing about periods is written to Health Connect, because other apps can read it.
- Notifications and the widgets give nothing away unless the person chose plain words.
- Android's own cloud backup is off.

## Adding text

Write English inside `tr("…")`, then add the translation to all seven files in `core/src/main/resources/lang/`. `LanguageTest` fails if one is missing, or if a number or a `{0}` doesn't match.
