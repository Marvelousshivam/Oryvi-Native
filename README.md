<p align="center"><img src="docs/logo.svg" width="130" alt="Oryvi logo: a lotus in a ring of beads"></p>

# Oryvi

**A period tracker for Android that tells you how sure it is, and keeps everything on your phone.**

**[Website](https://oryvi.space/)** · **[Download the beta](https://github.com/Marvelousshivam/Oryvi-Native/releases)** · **[The research](https://oryvi.space/research.html)**

[![DOI](https://zenodo.org/badge/DOI/10.5281/zenodo.25589421.svg)](https://doi.org/10.5281/zenodo.25589421)

Most trackers give you one date. Oryvi gives you a range, with the chance for each day, because cycles vary and one date hides that. There is no account, no ads and no internet permission.

<p align="center">
<img src="docs/images/home.png" width="270" alt="Home screen: day 19, next period likely 30 December to 7 January, with a bar for each day's chance">
&nbsp;&nbsp;
<img src="docs/images/calendar.png" width="270" alt="Calendar with period days and the days cramps were logged">
</p>
<p align="center"><em>Both screens show made-up people.</em></p>

> [!IMPORTANT]
> **Oryvi is in beta.** Keep your dates somewhere else too, for now. It isn't contraception and it can't diagnose anything. No doctor has reviewed the health pages yet, and the translations were written by an AI and need checking. The full list is in [CHANGELOG.md](CHANGELOG.md).

## What it does

- **Predicts your next period as a range,** and shows how its last guesses turned out
- **Takes real cycles seriously:** settings for PMOS (formerly PCOS), irregular cycles, perimenopause, birth control and the teenage years. It never calls you late when your cycles vary
- **Logs** flow, pain, mood, symptoms, temperature and ovulation tests, and shows a pattern only when there's enough behind it
- **Reminds you** before a period, before your usual symptoms, and to restock supplies. Reminders stay vague unless you choose plain words
- **Backs up** to a file only your passphrase or recovery key can open
- **Speaks** English, Hindi, Bengali, Marathi, Spanish, Portuguese, French and German
- **Explains:** 14 health pages with sources, which also print as leaflets

## How accurate is it?

We tested it and publish what we found, including where it falls short.

| | Result | Aim |
|---|---|---|
| 159 real women, 1,490 predictions: true length inside the range | 89% | 80% |
| Same women: average miss of the middle date | 2.1 days (a plain average of the last six: 2.2) | |
| Simulated people with PMOS, first cycles, app **not** told | 67% | 80% |
| Simulated people with PMOS, first cycles, app told | 82% | 80% |
| Simulated people with very irregular cycles and messy logs | 73% to 75% | 80% |

The ranges are a little too wide for regular cycles and too narrow for very irregular ones. The real women mostly had regular cycles, and **nothing here is proven for real people with PMOS yet.** The study is in [`research/`](research/), and the full report is [`research/paper.md`](research/paper.md). It hasn't been peer reviewed.

## Privacy

Your record is one file on your phone, encrypted with a key that Android keeps. The build fails if the app ever gains internet access. More in [PRIVACY.md](PRIVACY.md) and [SECURITY.md](SECURITY.md).

## Build it

You need Android Studio, or JDK 17 and the Android SDK.

```
git clone https://github.com/Marvelousshivam/Oryvi-Native.git
cd Oryvi-Native
./gradlew :core:test            # the cycle engine, backups and translations. No phone needed
./gradlew :app:assembleDebug    # app/build/outputs/apk/debug/app-debug.apk
```

Android 8 or later. Everything else, including the Windows helpers and release builds, is in [docs/building.md](docs/building.md).

## Find your way around

| Folder | What's in it |
|---|---|
| [`core/`](core/) | The cycle engine, record format, backups, health pages and translations. Plain Kotlin, no Android |
| [`app/`](app/) | The Android app, in Jetpack Compose |
| [`docs/`](docs/) | How it works, why it's built this way, and how to build, test and publish it |
| [`research/`](research/) | The study: its plan, code, results and report |
| [`website/`](website/) | The website |
| [`tools/`](tools/) | Windows helpers that build, test on a phone, and make a release |

## Help

- **Speak Hindi, Bengali, Marathi, Spanish, Portuguese, French or German?** Checking the translations is the most useful thing you can do.
- **Work in health?** The 14 pages need a clinician's eye. They're all in [`Learn.kt`](core/src/main/kotlin/space/oryvi/core/Learn.kt).
- **Found a problem?** Open an issue, with made-up dates and never your own.

[CONTRIBUTING.md](CONTRIBUTING.md) has the few rules that don't bend.

## Citing it

Raj, S. (2026). *Oryvi: an offline period tracker that shows honest ranges* (2.0.0-beta2). Zenodo. https://doi.org/10.5281/zenodo.25589421

To cite every version at once, use https://doi.org/10.5281/zenodo.25589420. It always opens the newest.

## Licence

Oryvi is free software under the [GPL-3.0](LICENSE). You can use, change and share it. If you share a changed copy, share its code under the same licence.

The Poppins font by Indian Type Foundry is under the SIL Open Font License 1.1. The Marquette cycle data used in the study isn't included, because its licence doesn't allow sharing changed copies.

Made by Shivam Raj. The code, the study and most of the writing were made with Claude, an AI system by Anthropic.
