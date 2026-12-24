# Testing Oryvi

## On any computer

`./gradlew :core:test` runs 131 tests. No phone needed.

| Test | What it guards |
|---|---|
| `CycleEngineTest` | Periods, phases, ranges, "late", and forgotten periods |
| `PredictionTest` | The Kotlin gives the same answers as separate Python copies in `docs/proof/` |
| `SignsTest` | Ovulation from tests and temperatures, including wrong ones |
| `BackupTest` | Backups open with either secret, refuse wrong ones, and notice any change |
| `HistoryTest` | Imports: Clue, Flo, drip, spreadsheets and plain dates, all from made-up files |
| `LanguageTest` | No missing translation, and numbers match the English |
| `FeatureTest`, `MoreTest`, `UsualTest` | Reminders, supplies, patterns, summaries and the rest |
| `LifeSimulationTest` | Made-up people living through 700 days each. Fails on any crash or contradiction |
| `StudyTest`, `OutsideTest` | The study. Most of it only runs when given a data file |

**Longer simulations.** Set `ORYVI_LIVES` (how many), `ORYVI_SEED` (which ones) and `ORYVI_LOG` (a file for the results), then run:

```
./gradlew :core:test --rerun --tests "*LifeSimulationTest*"
```

## On a phone

`./gradlew :app:connectedUitestAndroidTest` uses its own copy of the app, so your record is safe.

| Test | What it does |
|---|---|
| `AppTest` | Walks every screen and saves a picture of each: large text, dark, sideways, every language |
| `ExploreTest` | Taps around at random, as different people. The seed in its log replays a run |
| `SmoothTest` | Times every frame while the lotus turns and lists scroll. Aim: under 3% stutters |
| `HealthTest` | Reads a made-up Health Connect. The real one is never opened |

## The finished app

The release version is optimised and signed, so it can break in ways a test build doesn't. `tools/Test Beta.bat` installs that exact file and goes through setup, restoring a backup, logging, closing, updating, a health page, another language and 60 random taps.

⚠️ It erases what's logged in the beta. It asks first.

## What no test covers yet

Real exports from Clue, Flo and drip. The fingerprint lock. A real reminder arriving. The widget. Backup to Google Drive. Real Health Connect data. Phones other than a Galaxy A51. TalkBack by someone who uses it.

[publishing.md](publishing.md) lists the ones to try by hand.

## Is the prediction any good?

That's a different question from whether the code works. See [`research/`](../research/). **Any change to `Prediction.kt` or `CycleEngine.kt` that moves a prediction needs the study run again, before and after.**
