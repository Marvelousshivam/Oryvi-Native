<p align="center">
  <a href="https://oryvi.space/"><img src="docs/images/readme/banner.svg" width="100%" alt="Oryvi: a period tracker that tells you how sure it is. A lotus stands in a ring of 28 beads, one for each day. The ring turns through a month, and the flower opens and closes with it."></a>
</p>

<p align="center">
  <a href="https://github.com/Marvelousshivam/Oryvi-Native/releases/latest"><img src="docs/images/readme/install.svg" height="52" alt="Install the beta"></a>
  &nbsp;
  <a href="https://oryvi.space/"><img src="docs/images/readme/website.svg" height="52" alt="See the website"></a>
  &nbsp;
  <a href="https://oryvi.space/research.html"><img src="docs/images/readme/research.svg" height="52" alt="Read the research"></a>
</p>

<p align="center">
  Free and open source, for Android 8 and later<br>
  No account. No ads. No internet permission.
</p>

<p align="center">
  <a href="https://doi.org/10.5281/zenodo.25589421"><img src="https://zenodo.org/badge/DOI/10.5281/zenodo.25589421.svg" alt="DOI: 10.5281/zenodo.25589421"></a>
</p>

<p align="center">
  <a href="#one-month-five-days-of-it">See it</a> ·
  <a href="#on-your-home-screen">Widgets</a> ·
  <a href="#what-it-does">What it does</a> ·
  <a href="#how-sure-is-it-really">How sure is it?</a> ·
  <a href="#privacy">Privacy</a> ·
  <a href="#install">Install</a> ·
  <a href="#build-it-yourself">Build</a> ·
  <a href="#help">Help</a>
</p>

Many period trackers circle one date. Bodies aren't clocks, so that date is often wrong, and the app rarely says so.

**Oryvi gives you a range, with a chance for each day.** Steady cycles get a narrow one. Cycles that vary get a wide one, and Oryvi tells you why. Then it shows you how its last guesses turned out.

> [!IMPORTANT]
> **Oryvi is in beta.** Keep your dates somewhere else too, for now. It isn't contraception, and it can't diagnose anything. No doctor has reviewed the health pages yet, and an AI wrote the translations. The full list is in the [changelog](CHANGELOG.md).

## One month, five days of it

The lotus is a reading, not a decoration. It's a closed bud during your period and fully open around ovulation. Every bead is a day, and you can drag the ring to turn it.

<p align="center">
  <img src="docs/images/readme/day-3.webp" width="150" alt="Day 3. The lotus is a closed bud. Next period likely 18 to 22 January.">
  <img src="docs/images/readme/day-10.webp" width="150" alt="Day 10. Next period in 16 to 25 days, marked as an early guess.">
  <img src="docs/images/readme/day-15.webp" width="150" alt="Day 15, around ovulation. The lotus is fully open. Next period in 12 to 16 days.">
  <img src="docs/images/readme/day-26.webp" width="150" alt="Day 26. Tired is chosen, and the app says it came around this time in 6 of 6 earlier cycles.">
  <img src="docs/images/readme/day-29.webp" width="150" alt="Day 29. Your period could start any day, most likely by 27 December.">
</p>

- **Day 3:** your period has only just come, and there's already a range for the next one.
- **Day 10:** new here? Then the range is wide, and Oryvi says it's an early guess.
- **Day 15:** fully open.
- **Day 26:** tap Tired, and it tells you that tired came around now in 6 of 6 earlier cycles.
- **Day 29:** any day now, most likely by the 27th. The chance for each day is one tap away.

Everyone on these screens is made up.

## The same app, three different people

<p align="center">
  <img src="docs/images/readme/range-steady.webp" width="250" alt="Next period in 12 to 16 days. Nine bars, tallest in the middle at 25 in 100.">
  <img src="docs/images/readme/range-pmos.webp" width="250" alt="Next period in 3 to 23 days. Many low bars, the tallest at 5 in 100.">
  <img src="docs/images/readme/range-irregular.webp" width="250" alt="Next period in 11 to 35 days. Many low bars, the tallest at 4 in 100.">
</p>

**If your cycles vary, Oryvi never tells you that you're late.** On day 51 it says "a longer cycle this time", keeps counting, and tells you what can stretch a cycle.

## On your home screen

<p align="center"><img src="docs/images/readme/widgets.webp" width="760" alt="The widgets. The lotus with day 14 and the likely dates. A ring of days around the number 24. A quiet widget that shows only the number 14. The days ahead, with bigger beads on the likelier days. A row of moods. A lily pad with a plus."></p>

Five widgets, and they start out quiet: only a number, like the one at the top right. The lotus, colours and dates appear when you switch on "Show more on widgets", and never while Oryvi is locked. Add them from Settings, under Look and language.

## What it does

| Oryvi… | |
|---|---|
| **predicts** | Your next period as a range, with a chance for each day. Fertile days too, but only when it can say something useful |
| **learns you** | From your last 24 cycles. It notices when you probably forgot to log a period |
| **fits real cycles** | Settings for PMOS, irregular cycles, perimenopause, birth control and the teenage years |
| **logs** | Flow, mood, pain, symptoms, notes, temperature and ovulation tests. Add symptoms of your own |
| **sits on your home screen** | The lotus, a ring of days, the days ahead, a row of moods, and a pad that opens today's log |
| **finds patterns** | "Headache came in the week before your period in 4 of your last 5 cycles." It stays quiet until there's enough behind it |
| **reminds you** | Before a period, before your usual symptoms, for medicines, to restock supplies, and to change a pad or tampon |
| **explains** | 14 health pages, each with its sources. They're stored in the app, so nobody can tell what you read. They also print as leaflets |
| **helps at the doctor's** | One page of plain facts as a PDF. You choose what goes in |
| **moves with you** | Brings in dates from Clue, Flo, drip or a spreadsheet. Imports have only been tried with made-up files so far. Exports to a spreadsheet whenever you like |
| **reads your watch** | Steps, sleep, heart rate and temperature through Health Connect, only if you turn it on. It never writes there |

<p align="center">
  <img src="docs/images/readme/log.webp" width="190" alt="Logging a day: flow, mood faces and symptoms">
  <img src="docs/images/readme/calendar.webp" width="190" alt="Calendar with cramps marked on the two days before a period">
  <img src="docs/images/readme/patterns.webp" width="190" alt="Your patterns: 31 days in a usual cycle, and a string of beads for each of the last six cycles">
  <img src="docs/images/readme/moods.webp" width="190" alt="Moods through the cycle: mostly tired during a period, happy before ovulation, irritable after it">
  <br>
  <img src="docs/images/readme/health.webp" width="190" alt="The list of health pages, each with its own small drawing on a lily pad">
  <img src="docs/images/readme/settings.webp" width="190" alt="Settings as six lily pads, each with a bead that shows whether it is set up">
  <img src="docs/images/readme/shelf.webp" width="190" alt="The widget shelf: lotus, ring of days, log today and days ahead">
  <img src="docs/images/readme/night.webp" width="190" alt="Patterns in dark mode">
</p>

**It speaks** English, हिन्दी, বাংলা, मराठी, Español, Português, Français and Deutsch.

## How sure is it, really?

We aim for the range to be right **80 times in 100**. Then we tested it, and we publish what we found, including where it falls short.

<p align="center"><img src="docs/images/readme/held.svg" width="760" alt="How often the range held the true cycle length, against an aim of 80%. Real women, mostly regular: 89%. Typical, simulated: 85.2%. Irregular, app not told: 74.8%. Irregular, app told: 80.5%. PMOS, app not told: 72.9%. PMOS, app told: 81.1%."></p>

<p align="center"><em>Filled: 1,490 predictions for 159 real women. Open: simulated people, 24,000 predictions a row.<br>The line behind each dot is its 95% interval.</em></p>

- **For regular cycles, the range is wider than it needs to be.** The middle date missed by 2.1 days on average, barely better than a plain average of the last six cycles (2.2).
- **For very irregular cycles, it's too narrow.** With messy logs it held only 73 to 75 times in 100.
- **Nothing is proven yet for real people with PMOS.** Those results are simulated.
- **It still needs an untouched test.** We improved the maths after seeing how it did on the real data. The next test is [planned in public](research/plan-mcphases.md), and the version it will use is frozen as [`engine-3`](https://github.com/Marvelousshivam/Oryvi-Native/tree/engine-3).

Read the [full report](research/paper.md), or [everything behind it](research/). It hasn't been peer reviewed.

<details>
<summary><b>How the prediction works, in short</b></summary>

<br>

```mermaid
flowchart LR
    A[Your logged periods] --> B[How long each cycle was]
    B --> C{A very long gap?}
    C -->|Probably a forgotten period| D[Left out, and shown to you]
    C -->|A real cycle| E[Weigh three kinds of person:<br>steady, ordinary, irregular]
    F[Published averages<br>for your age] --> E
    E --> G[A chance for every day]
    G --> H[The range: from the 10% day to the 90% day]
```

1. **It starts from published averages,** so it has something honest to say on day one.
2. **It moves towards you** as you log. Recent cycles count for more.
3. **It keeps several ideas of you at once,** and trusts the ones that would have predicted your past cycles best.
4. **It turns that into a chance for each day.** An ovulation test or a clear rise in temperature narrows it further.

The maths is in [Appendix A of the report](research/paper.md#appendix-a-the-predictor-in-full), and the code is in [`Prediction.kt`](core/src/main/kotlin/space/oryvi/core/Prediction.kt). The study runs the same code as the app.

</details>

## Privacy

**Oryvi can't send your data anywhere, because it can't go online.** It doesn't have Android's internet permission, and our release script stops if that ever changes.

| Someone could… | What's in the way |
|---|---|
| Pick up your unlocked phone | An app lock with your fingerprint, face or PIN |
| See your screen or a notification | Screenshots are blocked, and reminders stay vague unless you choose plain words |
| Copy files off your phone | One file, encrypted with AES-256. Android keeps the key |
| Get into your Google Drive | Backups are encrypted first. Only your passphrase or recovery key opens them |
| Ask us for your data | We don't have it. There's no server |

**One limit:** someone who knows your phone's PIN can open Oryvi. And if you lose both your passphrase and your recovery key, nobody can open your backup, including us.

More in the [privacy policy](PRIVACY.md) and [security notes](SECURITY.md).

## Install

<a href="https://github.com/Marvelousshivam/Oryvi-Native/releases/latest"><img src="docs/images/readme/install.svg" height="52" alt="Install the beta"></a>

1. Open the newest release and download the file ending in **`.apk`**. It's about 3 MB.
2. Open it. Android will ask whether to allow apps from your browser or file manager. Allow it for this once.
3. Android may warn that it doesn't know the app. That's because Oryvi isn't on the Play Store yet.

Updates don't come by themselves for now. Install a newer version over the old one, and your record stays.

<details>
<summary><b>Check that your download is the real one</b></summary>

<br>

Each release lists a SHA-256 fingerprint. Yours should match it exactly.

```
certutil -hashfile Oryvi-2.0.0-beta5.apk SHA256      # Windows
sha256sum Oryvi-2.0.0-beta5.apk                      # Linux
shasum -a 256 Oryvi-2.0.0-beta5.apk                  # Mac
```

</details>

## Build it yourself

You need Android Studio, or JDK 17 and the Android SDK.

```
git clone https://github.com/Marvelousshivam/Oryvi-Native.git
cd Oryvi-Native
./gradlew :core:test            # tests, no phone needed
./gradlew :app:assembleDebug    # builds the app
```

The app lands in `app/build/outputs/apk/debug/`. It's Kotlin and Jetpack Compose. Everything else, including the Windows helpers and signed releases, is in [docs/building.md](docs/building.md).

| Folder | What's in it |
|---|---|
| [`core/`](core/) | The cycle engine, backups, health pages and translations. Plain Kotlin, no Android |
| [`app/`](app/) | The Android app |
| [`research/`](research/) | The study: its plan, code, results and report |
| [`docs/`](docs/) | [How it's put together](docs/architecture.md), [why it's built this way](docs/decisions.md), [the design](docs/design.md) and [testing](docs/testing.md) |
| [`website/`](website/) | [oryvi.space](https://oryvi.space/) |
| [`tools/`](tools/) | Windows helpers that build, test on a phone, and make a release |

## What's next

- [ ] A doctor reads all 14 health pages
- [ ] People who speak them check the seven translations
- [ ] Imports tried with real files from Clue, Flo and drip
- [ ] The untouched test on new data
- [ ] Better ranges for people with mild PMOS
- [ ] The Play Store

**Never:** accounts, ads, social features, or anything that needs the internet.

## Help

- **Speak Hindi, Bengali, Marathi, Spanish, Portuguese, French or German?** Fixing one awkward sentence is a real help.
- **Work in health?** All 14 pages are in [`Learn.kt`](core/src/main/kotlin/space/oryvi/core/Learn.kt), and they need a clinician's eye.
- **Have a phone that isn't a Galaxy A51?** That's the only one it has been tested on. Tell us how it goes.
- **Found a problem?** [Open an issue](https://github.com/Marvelousshivam/Oryvi-Native/issues), with made-up dates and never your own.

[CONTRIBUTING.md](CONTRIBUTING.md) has the few rules that don't bend.

## Citing it

> Raj, S. (2026). *Oryvi: an offline period tracker that shows honest ranges* (2.0.0-beta5). Zenodo. https://doi.org/10.5281/zenodo.25589420

That link covers every version and always opens the newest. Each version also has its own link there.

## Licence

Oryvi is free software under the [GPL-3.0](LICENSE). You can use, change and share it. If you share a changed copy, share its code under the same licence.

The Poppins font by Indian Type Foundry is under the SIL Open Font License 1.1. The Marquette cycle data used in the study isn't included, because its licence doesn't allow sharing changed copies.

<p align="center"><br><b>Made by Shivam, with data.</b><br>The code, the study and most of the writing were made with Claude, an AI system by Anthropic.</p>
