# Oryvi: product plan

Last updated 24 December 2026. The look and behaviour of each screen is in [design.md](design.md).

## 1. What we're making

A cycle tracker that lives entirely on the phone. No account, no internet permission, no ads. It tells people when their next period is likely, how sure it is, and what their own patterns look like.

**The promise:** *It never pretends to know more than it does, and nobody else can see it.*

### Who it's for

| | Needs | What usually goes wrong for them |
|---|---|---|
| **The planner.** Fairly regular, wants no surprises | "Is it this week or next?" | A single confident date that turns out wrong |
| **The irregular one.** PCOS, teens, perimenopause | To be taken seriously when cycles run 24 one month and 45 the next | Apps that assume 28 days, or treat her as an error |
| **The private one.** Shared phone, strict home, or simply careful | Nobody finds out | Accounts, notifications that say "period", data sold on |

### What we won't do

- Diagnose anything, or act as contraception.
- Tell people how to feel, work or look because of a phase. The old copy ("you look your most radiant") goes.
- Ask for a name, email, weight, location, contacts or details about sex.
- Use streaks or guilt.

## 2. What the research says

| Finding | Source | What we do about it |
|---|---|---|
| Average cycle is 29.3 days, not 28. Only 13% of cycles are 28 days | [Bull 2019](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710244), 612,613 cycles | Start from 29.3, adjusted for age |
| Ovulation to next period averages 12.4 days and varies (SD 2.4). The "always 14" rule is wrong | Bull 2019; [a 2024 one-year study](https://academic.oup.com/humrep/article/39/11/2565/7775370) agrees it isn't fixed | Treat it as a spread, never a constant |
| One person's cycles vary by about 2.6 days (SD) | Bull 2019 | Always show a range |
| Fertile days fall entirely within days 10 to 17 for only about 30% of women | [Wilcox 2000](https://pmc.ncbi.nlm.nih.gov/articles/PMC27529) | Wide fertile estimate, plainly labelled |
| Calendar apps picked the right ovulation day at most 21% of the time | [Johnson 2018](https://www.tandfonline.com/doi/10.1080/03007995.2018.1475348) | Never name one ovulation day |
| Typical adult range: 24 to 38 days, bleeding up to 8 days, shortest to longest within 7 to 9 days | [FIGO, via Merck Manual](https://www.merckmanuals.com/professional/multimedia/table/normal-menstrual-parameters) | Thresholds for gentle "worth mentioning" notes |
| In the first years, 90% of cycles run 21 to 45 days | [ACOG 651, via MDedge](https://mdedge.com/obgyn/article/104579/gynecology/acog-think-menses-vital-sign-adolescents) | Different thresholds for under-18s |
| For adults, cycles under 21 or over 35 days, or fewer than 8 periods a year, count as irregular. A gap over 90 days needs a look at any age, from a year after the first period | [International PCOS guideline 2023](https://pmc.ncbi.nlm.nih.gov/articles/PMC11704221/table/T1) | A gentle note below 8 periods in a year for adults (it was below 4 until 24 December), and below 4 for under-18s, perimenopause and known PMOS |
| Period apps often call fertile days safe: 67% of cycles had at least one such day, with temperature-based apps not reliable either | [Oxford, 2026](https://www.immunology.ox.ac.uk/publication/2423264) | Never offered as contraception. "Avoid pregnancy" hides fertile days and says why |
| Forgotten logs badly damage predictions once a cycle runs past day 30 | [Li 2022](https://pmc.ncbi.nlm.nih.gov/articles/PMC8714275), 186,000 people | Detect likely missed logs |
| Bleeding on hormonal birth control comes from the drop in hormones, not ovulation | [Cleveland Clinic](https://my.clevelandclinic.org/health/symptoms/withdrawal-bleeding) | Ask about it; hide phases and fertile days |
| Users dislike inaccuracy, assumptions about sexuality or partners, and "pink and flowery form over function" | [University of Washington, 2017](https://www.washington.edu/news/?p=53022) | See "Is the lotus a mistake?" in design.md |

## 3. The maths

Everything runs on the phone in `core/CycleEngine.kt`. A cycle's **length** is the number of days from one period's first day to the next.

**Step 1. Start from people like you.**
Mean `m0` comes from age (Bull 2019). Spread between people is `τ = 3.7` days, because `√(5.2² − (2.6² + 2.5²)) ≈ 3.7`. If someone tells us their usual length `t`, we trust it to within `e = 3` days:

    prior precision   1/v = 1/τ² + 1/e²
    prior mean        m   = v · (m0/τ² + t/e²)

**Step 2. Learn from logged cycles.**
With `n` lengths averaging `x̄` (extremes pulled in, so one odd month doesn't take over):

    spread            σ² = (ν0·s0² + Σ(x − x̄)²) / (ν0 + n − 1)
    your average      μ  = P · (m/v + n·x̄/σ²),   where P = 1 / (1/v + n/σ²)

Older cycles count less, so `n`, `x̄` and the sum are weighted. How much less depends on the person: see step 2b.

With no history this is the population. As logs build up, it becomes *you*. How much cycles vary at the start (`s0`) depends on the kind of person: see step 2b. For people diagnosed with PMOS, the starting average is 31 to 36 days by age (Apple Women's Health Study 2025) and `τ = 4, ν0 = 4, s0 = 7.5`. How these were chosen: `research/tuning.md`.

**Step 2b. Learn what kind of person it is.** One starting guess can't suit both a clockwork cycle and an erratic one. So the app runs step 2 for someone steady (`s0 = 1.3`), ordinary (`2.8`) and irregular (`8`), starting at 35%, 36% and 29%. It runs each twice: for someone whose usual length stays put (each older cycle counts 7% less, starting at 60%) and for someone whose length is changing (50% less, 40%). It then weighs all six by how well each would have predicted the last 24 cycles. This gives steady people narrower ranges sooner, irregular people safer ones, and follows a length that changes over the months. People who say "varies a lot" or have PMOS get wider starting guesses and the 7% speed only. `docs/proof/kinds.py` is a separate version that the app must match.

**Step 3. Predict a range, not a date.**
The next length follows a Student-t curve centred on `μ` with width `√(σ² + P)`. We turn that into a chance for each whole day from 15 to 90, then read everything off it:

    range shown    from the 10% day to the 90% day, so it should hold 8 times in 10
    "late"         only when today is past the 90% day
    while waiting  drop the days that have already passed and rescale the rest

**Step 4. Fertile days.** Ovulation day = length − luteal phase. Both are spreads, so we combine them (a convolution) and show from 5 days before the 10% ovulation day to the 90% day. Average luteal phase depends on cycle length: 8.0, 11.0, 12.4 or 12.9 days (Bull 2019, table 1).

**Step 5. Missed logs.** A long gap may be two cycles with a forgotten period between them. The app compares:

    one cycle     0.95 · chance(gap)
    two cycles    0.05 · chance that two of this person's cycles add up to the gap

When two cycles are more likely, the gap is left out and shown as a possible missed log. Otherwise it counts, but less the more doubtful it is. The 5% starting guess is our assumption. How this compares with the old all-or-nothing rule: `research/tuning.md`.

## 4. Does it hold up?

Tested on simulated people built from the published averages. Scripts are in `docs/proof`. Settings were tuned on one set and scored on different ones.

**The newest and fullest numbers are in `research/results.md`**: 6,000 simulated people matched to published percentiles, 78,000 cycles, with and without PMOS. The tables just below are from earlier versions of the maths.

**Average miss for the next period, in days** (measured before the 15% fading was added, which changes these by 0.01 or less)

| Past cycles logged | "28 days always" | Our first version (recent cycles count more) | New maths |
|---:|---:|---:|---:|
| 0 | 3.91 | 3.31 | **2.91** |
| 1 | 3.91 | 2.83 | **2.56** |
| 3 | 3.89 | 2.34 | **2.23** |
| 6 | 3.91 | 2.24 | **2.14** |
| 12 | 3.90 | 2.25 | **2.09** |

*Why recency weighting loses:* its six weights behave like only 4.2 cycles (`1/Σw²`), so it throws information away. It only comes out ahead, barely, when someone's average is steadily drifting and they have a year of logs (2.37 against 2.44).

**Does the 80% range hold?**

| Group | 0 cycles | 3 cycles | 12 cycles |
|---|---:|---:|---:|
| Typical | 88% | 85% | 87% |
| One cycle in 12 runs very late | 85% | 83% | 87% |
| Very irregular, **not asked** | 50% | 66% | 78% |
| Very irregular, **asked in setup** | 79% | 79% | not tested |

That third row is why "How regular are you?" is in setup.

**Checked against studies we didn't tune on**

| Study | Their finding | Our model |
|---|---|---|
| Wilcox 2000 | At least 10% of women fertile on every day from 6 to 21 | Passes: lowest is 12% |
| Wilcox 2000 | Over half fertile on days 12 and 13 | **Falls short:** 43% and 44%. We're more spread out than their group |
| Johnson 2018 | 28-day cycles: ovulation most often on day 16 (21%) | Day 16 (17%) |

**Other results**

- Fertile window contains the real ovulation day 94% of the time, against 45% for the old seven-day window. The price is width: about 15 days. That's the honest answer from a calendar alone.
- Missed logs, newest study: 91% caught and 1.6% of real cycles wrongly flagged for typical people. For PMOS, told: 74% caught, 3.9% wrongly flagged.
- An ordinary cycle is called "late" 5% of the time in this test, and 9% in the newer one with realistic odd cycles.

**The app's own code, not just the scripts:** `LifeSimulationTest` lives through years of messy logging one day at a time, with forgotten periods, stray spotting and changing answers. Over 980,000 simulated days in the newest run there were no crashes or contradictions. Predictions made on day 8, for people with 0 to 2 years of logs:

| Kind of person | Inside the range | Average miss | Range width |
|---|---:|---:|---:|
| Ordinary | 90% | 2.1 days | 9 days |
| Forgets one period in 5 | 90% | 2.5 days | 11 days |
| Length sliding by up to a day every cycle | 76% | 3.3 days | 10 days |
| One cycle in 8 runs weeks over | 84% | 4.0 days | 12 days |
| Very irregular, told us | 75% | 6.0 days | 19 days |
| Very irregular, skipped setup | 71% | 6.1 days | 18 days |
| On birth control | 98% | 0.8 days | 7 days |

The weakest are still very irregular people, whose cycles in this test swing by 5 to 10 days (SD), and lengths that never stop sliding. These lives are also harder than the ones before: they mix forgotten periods, missed first days and false signs.

**On real cycles.** 159 women and 1,649 cycles from a public Marquette University study, never used for tuning. Full tables: `research/results-real.md`.

| | Oryvi | Compared with |
|---|---|---|
| Next period inside the range | 89% (aim 80%), 8.8 days wide on average. The first, untouched test gave 91% and 9.5 days | |
| Average miss | 2.1 days | 2.2 for a plain average of the last 6, 2.8 for "always 28". Others hit the same wall: on 186,106 Clue users, a neural network beat a plain average by only 0.1 days in root mean square error ([Li 2021](https://pmc.ncbi.nlm.nih.gov/articles/PMC8714275)) |
| Fertile range holds the measured ovulation day | 98%, about 15 days wide | 61% for our old rule, 7 days wide |

Replaying their real bleeding records day by day (48,351 days) gave no contradictions. It also showed that the "in 2 days" reminder came before only 73% of real periods. It now goes out the day before the likely range begins, which gives 96%.

The first test showed ranges wider than these regular women need, which led to step 2b. Because that change came from this data, a fair test of it on real people needs a new dataset.

**What this doesn't prove**

- Nobody with PMOS, no teenagers and nobody in perimenopause is in the real data. For them we only have simulations.
- Everyone in the first tables is simulated. The typical group shares its averages with our starting assumptions, which flatters us. The other groups are the fairer test.
- **The chances on the home screen** ("a 20 in 100 chance") were checked for the most likely day ([`research/chances.md`](../research/chances.md)). On real women, days given about 10, 21 and 28 in 100 came true 10, 20 and 32 times in 100. For irregular people who skip setup they're too confident: days given 21 came true 14 times. An older version of the maths was overconfident enough that we didn't show chances then.
- No calendar maths gets much below a 2-day average miss, because cycles really do vary by that much.
- The app also checks itself for each person by replaying its past predictions and showing how it did ("within the range 5 times out of 6").

## 5. Setup questions

**The rule:** ask only if the answer changes what Oryvi does. Every question can be skipped, every answer can be changed later in Settings, and it takes about a minute.

| # | Question | Answers | What it changes |
|---|---|---|---|
| 0 | *Your cycle, kept on this phone* | Get started, or restore a backup | |
| 1 | **When did your last period start?** Add earlier ones if you remember | Calendar, up to 3 dates | Starts the count. Two dates already cut the average miss |
| 2 | **What's usual for you?** | Cycle length, period length, or "Not sure" | Step 1 of the maths |
| | **How regular are you?** | Pretty regular, varies a bit, varies a lot | Width of the range (50% → 79% accuracy for irregular cycles) |
| 3 | **Does any of this apply right now?** | None, hormonal birth control, pregnant, recently gave birth or breastfeeding, perimenopause | Birth control hides phases and fertile days. Pregnancy and postpartum pause predictions. Perimenopause widens ranges |
| 4 | **How old are you?** | Under 18, 18–24, 25–34, 35–44, 45+ | Starting average and what counts as typical |
| 5 | **Has a doctor told you that you have any of these?** | PMOS, endometriosis, fibroids, thyroid, PMDD | PMOS changes the starting average and width (67% → 82% accuracy after 1 or 2 cycles). The others choose which health pages come first |
| 6 | **What would help most?** | Know when it's coming, understand my patterns, get pregnant, avoid pregnancy | What home puts first. "Avoid pregnancy" hides fertile days and says why. Under-18s see only the first two |
| 7 | **What do you want to keep track of?** | Pick from 14 symptoms | Those come first when logging |
| 8 | **Keep it private** | App lock, discreet reminders | Turns them on, asking for permission only then |
| 9 | *Here's what we know so far* | First forecast, and how sure it is | Shows the answers were worth giving |

**Left out on purpose:** name and email (no account), weight and height (Bull found only small effects), sexual activity and partner questions.

## 6. Features

### Now (this build)
Setup above. Lotus or plain home. Flow, mood, symptom and note logging. Calendar with ranges. New maths. "How well has Oryvi done for you". Gentle notes. App lock, encrypted storage and backup, discreet reminders.

### Added after the first build: what people ask for

| Feature | Who's asking |
|---|---|
| Patterns: which symptoms keep coming, and when | Symptom tracking is the top reason in [reviews of 25 apps](https://pmc.ncbi.nlm.nih.gov/articles/PMC11585065) |
| Your own symptoms, and one-tap logging of the ones you track | [drip reviews](https://play.google.com/store/apps/details?id=com.drip) complain of too little customisation |
| "Don't count this cycle", to correct a wrong prediction | [University of Washington](https://www.washington.edu/news/?p=53022): apps don't let people correct them |
| Spreadsheet export and import, and a PDF for a doctor | Same study, and drip reviews |
| Home screen widget that shows only a number | Same study asks for discreet design |

All of these passed an automated walk through the app on a Galaxy A51 (Android 17): 27 checks covering setup, every home state, dark mode, landscape, 200% text, two years of data, backup, spreadsheet and PDF.

### Added on 23 December

| Feature | Why |
|---|---|
| PMOS in setup, predictions and advice | People with it say [apps assume regular cycles](https://arno.uvt.nl/show.cgi?fid=183009). Renamed from PCOS in [May 2026](https://www.endocrine.org/news-and-advocacy/news-room/2026/pcos-name-change) |
| Period kit: a list of what to have at home, and a reminder to restock | Opens 5 days before the *early* edge of the range, so it isn't too late |
| Medicines, with a daily reminder and a "taken" mark | Common in other trackers |
| Reminder to change a pad or tampon, in 3, 4 or 6 hours | [FDA](https://www.fda.gov/medical-devices/menstrual-product-options-facts-and-safe-use/tampons): 4 to 8 hours, never more than 8 |
| Pain from 0 to 10, counted in the PDF for a doctor | Pain that stops daily life is the main sign of endometriosis |
| 8 health pages, readable offline, each with its sources | **Not yet reviewed by a doctor.** The app says so on every page |
| "Fewer than 4 periods this year" and "strong pain keeps coming back" notes | [HSE](https://www.hse.ie/conditions/polyendocrine-metabolic-ovarian-syndrome-pmos/) and NHS advice on when to see a doctor |
| Hindi, chosen on the first screen or in Settings | Every text and the 8 health pages. **Written by Claude, not yet checked by a Hindi speaker.** Tests make sure nothing is missing and that numbers match the English. Backups, spreadsheets and the doctor's PDF stay in English |
| Bring history from another app: paste dates, or pick a spreadsheet or JSON file, and check what was understood first | People won't switch if they lose their history. Has its own readers for Clue, Flo, drip and zip files, and **has not yet been tried on a real export** |

All of these except Hindi passed the phone check on 23 December (31 checks). Hindi is checked in the night run.

### Temperature, ovulation tests and health data (23 December, evening)

| What | Changes the prediction? | Why |
|---|---|---|
| Ovulation test, logged by hand or read from Health Connect | **Yes, a lot** | On 159 real women, the average miss fell from 2.0 to 1.4 days, and the range from 8.7 to 5.5 days wide. Within 1 day of the right date: 50% → 70% ([`research/ovulation.md`](../research/ovulation.md)) |
| Waking temperature | Yes, when there's a clear rise: three readings at least 0.2 °C above the six before | Many cycles show no clear rise ([Zhu 2021](https://pmc.ncbi.nlm.nih.gov/articles/PMC8238491)), so Oryvi stays with dates when it isn't sure |
| Resting heart rate, skin temperature | No, shown in Patterns | Both tend to be higher after ovulation ([Alzueta 2022](https://pmc.ncbi.nlm.nih.gov/articles/PMC9005074)), but skin temperature also "shifts" in many cycles without ovulation |
| Sleep, steps | No, shown in Patterns | Nothing we found says they can predict a period |

How Health Connect is used:
- **Read only.** Any app allowed to read Health Connect could see a period written there, so Oryvi never writes. A phone test fails if a write permission ever appears.
- Off until switched on. Android asks about each kind of data. Turning it off deletes what was read, apart from temperatures and tests, which are part of the log.
- Read when the app opens, for the last 30 days, and kept in Oryvi's encrypted record.
- Old periods saved by other apps can be brought in after a check.
- What someone types in always beats what a device says.
- Google Play asks for a separate declaration for each kind of health data before release.

Limits: with PMOS, a test can be positive without ovulation. Oryvi leaves room for a wrong sign, and drops a test when 5 or more later temperatures never rise. None of this is contraception.

### Closer to the person (23 December, night)

Decided with Shivam: work on design, numbers and warmth, and never treat periods as something to hide.

- Chance for each day, the countdown in days, "Around now, for you", replies to what's logged, a name, faces for moods, past guesses beside what really happened. Details in `design.md`.
- Reminders can say what they're for. Off at first, because a lock screen is seen by others, and that's each person's choice to make.

### More languages and pages (23 December, late)

| Feature | Notes |
|---|---|
| Bengali, Marathi, Spanish, Portuguese (Brazil), French and German, next to Hindi and English | All 721 texts, health pages included. Written by Claude, **not yet checked by people who speak them**, and the app says so. Oryvi follows the phone's language until someone picks one |
| Translations are plain files | `core/src/main/resources/lang/`. Adding a language is one file and one line. Tests catch missing lines, empty blanks and any number that differs from the English |
| 6 new health pages, 14 in all | Easing cramps, first periods, late periods, discharge, ovulation and fertile days, low iron. Each lists its sources. **No doctor has read them yet** |
| Leaflets | Any page as a PDF to print or a text to share, in the language Oryvi is set to |
| The doctor's PDF, chosen by the person | Symptoms, pain, medicines, ovulation, discharge, moods, sex, notes. The last three are off until added |

### What people ask for, ranked (24 December, 03:00)

From issue lists of other open trackers, two studies and a survey. Ranked by how often it comes up, whether it works with no internet, and how much work it is.

| # | Asked for | Who's asking | Oryvi |
|---|---|---|---|
| 1 | Don't call an irregular body "late" | Researchers with PCOS and perimenopause describe apps that kept calling them late, even in an "irregular" mode ([DIS 2026](https://arxiv.org/html/2605.13261v1)) | **Built.** See "People whose cycles vary" below |
| 2 | Better predictions with irregular cycles | A [2026 review](https://mhealth.jmir.org/2026/1/e92968) links wrong predictions to frustration, anxiety and quitting | **Built** over two nights. People who skipped "How regular are you?" are now asked on the home screen, but only during the first 3 cycles. In simulation the answer lifts early ranges from 71% to 83%. Asking later was tried and dropped: by then the maths has seen it, and it would bother most typical people |
| 3 | Share with a partner | The most discussed feature request in [Menstrudel](https://github.com/J-shw/Menstrudel/issues/454) (10 comments). In a [survey of 37](https://ceur-ws.org/Vol-4266/paper10.pdf), 81% wanted it and 73% wanted to decide what a partner sees | **Built** as "Tell someone": the dates in a message the person can edit, sent through an app they pick. Nobody gets standing access, so there's nothing to take back later |
| 4 | See symptoms, sex or the pill on the calendar | [Menstrudel #521](https://github.com/J-shw/Menstrudel/issues/521) | **Built.** Pick one thing and its days light up |
| 5 | A reminder before PMS | Menstrudel #481 | **Built**, two days before a symptom that keeps coming in the week before a period |
| 6 | Import from other apps, Health Connect, a locked database, a widget, pausing predictions | Menstrudel #480, #418, #375 and #482, Mensinator's list | Already there. Imports still need a real export to prove them |
| 7 | Being on F-Droid | Menstrudel #261, its most discussed request (17 comments) | Needs Shivam: a new public repository first |
| 8 | Logging streaks | Menstrudel #378 (4 comments) | **Not planned.** A broken streak makes people feel bad for forgetting, and nobody owes an app a daily visit |
| 9 | Pregnancy and postpartum modes | Common in the big apps | Later. It needs a clinician from the start |

**People whose cycles vary.** This means PMOS, "varies a lot", perimenopause and under-18s. Nothing tells them they're late: not the home screen, the pond, or a reminder. It says "a longer cycle this time" and "Your period could start any day". Everyone's pond now says "Past the range" where it used to say "Late". The advice to take a test, or to see a doctor after a long gap, stays for everyone.

**The symptom reminder was built twice.** The first version matched loosely and, for symptoms that come at random, would have warned in 72% to 100% of cycles. The second uses the stricter patterns: 2% to 8% at random, and about 85% for symptoms that really come before a period. When it warned about a real one, the symptom followed in 56% to 63% of cycles. The most possible was about 75%, because these made-up people only had it in 3 cycles out of 4.

### Next
1. A doctor's review of the health pages
2. The old project's 58 articles offline, after references are added to the 20 that lack them and a clinician has reviewed them
3. Native speakers' checks of all seven translations, then more languages

### Open source
Licence: **GPL-3.0**, chosen on 23 December. Anyone can use and change Oryvi, and anyone who shares a changed copy must share its code too. F-Droid needs free tools and libraries only, and a build from public source. Ours uses AndroidX, Kotlin and Poppins, all open.

### Later
Pregnancy and postpartum modes.

### Not planned
AI chat (it would need the internet), social features, ads.

## 7. Privacy

| Someone could… | What stops them |
|---|---|
| Pick up the unlocked phone | App lock with fingerprint, face or PIN |
| See the screen or a notification | Screenshots and recent-apps previews blocked. Reminders never mention periods |
| Copy files off the phone | One AES-256 file, with its key in Android Keystore |
| Get into the person's Google Drive | Backup is encrypted before it leaves; only the passphrase or recovery key opens it |
| Ask us for the data | We don't have it. No server, and no internet permission. The build fails if that changes |

**Limits we should say out loud:** someone who knows the phone PIN can open Oryvi. The lock covers the screen and isn't a second layer of encryption.

## 8. How we'll know it works

No analytics, so we rely on testing with people:

- 5 people finish setup without help, in about a minute.
- They can say, in their own words, how sure the prediction is.
- Logging a day takes under 10 seconds.
- 12 testers for 14 days, which Google Play also requires for newer personal accounts.

## 9. Before release

- [ ] Clinician reviews every health sentence and threshold
- [ ] Maths checked on real cycle data
- [ ] Tested on at least one small, one cheap and one Samsung or Xiaomi phone (they restrict reminders)
- [ ] TalkBack and 200% text size
- [ ] Privacy policy, Play's Health apps declaration, and the Health Connect declaration for each kind of data
- [ ] Release signing key made and stored outside the repo

## Beta (24 December, morning)

A public beta comes before any full release, because there's no ready group of testers.

1. **GitHub first.** A new public repository with a signed app file, marked as a pre-release. No tester quota.
2. **Then the Play Store.** A new personal account needs [12 testers for 14 days in a row](https://support.google.com/googleplay/android-developer/answer/14151465) before a full release. People who like the GitHub beta can become those testers.
3. **Full release** only after a doctor has read the health pages.

`tools/Make Beta.bat` builds the signed app, `publishing.md` lists what to check first, and `CHANGELOG.md` tells testers what isn't proven yet. `tools/Test Beta.bat` then tries it on a phone: beta1 passed all 18 checks on 24 December.

## Next for the maths (from the paper's review)

- **PMOS with mild cycles gets a range that's too wide,** and Oryvi is slow to notice: after 6 to 12 cycles it still holds 86% to 93% instead of 80% (simulated, `research/sensitivity.md`). Try mixing steadier kinds into the PMOS group, tune it on simulated people, and check that wilder cycles don't lose out.
- **An untouched test: planned and frozen.** `research/plan-mcphases.md` says exactly what will be run on the [mcPHASES dataset](https://physionet.org/content/mcphases/1.0.1/) and how the result will be read. Version 3 is frozen in `research/frozen-v3.txt`, and `tools/Run mcPHASES test.bat` stops if the engine has changed. Since 23 November 2026 the data needs PhysioNet credentialing, training and a signed agreement. The data must never be in this project's folder or be shown to an AI service.
- **Order matters:** the PMOS change above makes version 4. Tag version 3 first, so the planned test can still be run on it.
