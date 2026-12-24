# Study protocol

Written on 23 December 2026, before the evaluation data was made or looked at. Changes after that go in the list at the end, with the reason.

## Question

How well does Oryvi's on-device prediction do for people with typical cycles, irregular cycles and PMOS (formerly PCOS), and does telling the app about PMOS help?

## What kind of study this is

A **simulation study**. The people are made by `population.py` from published statistics. Nobody was recruited and no user data is involved. It can show whether the method behaves as designed on realistic cycle lengths. It cannot show that Oryvi works for real people. The same code can also run on real, anonymous, public cycle data (`real.py`), and that would be reported separately.

## Data

| Set | Made with | Used for |
|---|---|---|
| Tuning | seed 101, 700 people per group | choosing the PMOS and default starting widths (`tuning.md`) |
| Evaluation | seed 404, 2,000 people per group (first run: seed 2026) | every number in the paper |
| Forgetful | evaluation people, each period start after the first lost with a 5% chance | the missed-log check |

Groups: typical, irregular from the start, PMOS. 13 cycles each. Lengths outside 10 to 90 days are left out, as in the source studies.

## Method

`core/StudyTest.kt` runs the app's own engine. On the first day of each cycle it predicts the next length from earlier cycles only. Arms:

- **nothing**: the app knows only the logs
- **age**: also the age group
- **age+varies**: also the answer "varies a lot" (irregular and PMOS groups)
- **age+pmos**: also a PMOS diagnosis (PMOS group)

Comparisons: always 28 days; the last cycle; the average of up to 6 previous cycles; the median of up to 6.

## Measures

Main: share of real lengths inside the shown range, which is meant to be 80%, in the PMOS group after 1 or 2 logged cycles, **age+pmos** against **age**.

Others: average miss of the middle date; share within 2 days; range width; 80% interval score (lower is better); share called late; real cycles wrongly called a missed log; missed logs caught.

95% intervals come from 1,000 bootstrap samples of people, not cycles.

## Known limits, stated in advance

- The source for PMOS gives means and within-person SDs but no percentiles. The shape of that spread, and how much people differ, are our assumptions.
- The app starts from averages in the same studies the simulated people are built from. This favours Oryvi over the simple comparisons early on, so differences there may be smaller in real life.
- Cycles are drawn independently. Real ones may drift or cluster.
- The simulated share of very short and very long cycles is a little low for typical people under 25 and over 50.
- Source studies are mostly from the United States.

## Changes

### Addendum 5: engine 3 (24 December 2026, 01:45)

Overnight simulations showed two weak spots: people whose usual length slowly changes, and irregular people who skipped setup. Engine 3 remembers 24 cycles instead of 12, and holds each kind of person twice, once staying put and once changing (`tuning.md`). It also gives a gap that may be two cycles less weight, instead of keeping or dropping it whole. The first part was tuned on seed 101 and compared with engine 2 on seed 303. The second was chosen on seed 101 and checked on a fresh set, seed 404, which shares its number but not its people with engine 2's evaluation. A first version was dropped because it made the first two predictions worse for irregular people. All simulated results were then made again on new people, seed 606. (A run on seed 505 came before the second part was added and is not reported.)

The real data was looked at once, after the choice was made. It changed nothing there: 89% inside, before and after. It is still **not** an untouched test for engine 2 or 3. Engine 2's results are kept in `engine-2/`.

Also new and **exploratory**: whether the daily chances shown on the home screen come true (`chances.md`).

### Addendum 3: engine 2 (23 December 2026, 20:15)

The first real-data result (range held 91%, aim 80%) led to a change: the app now learns whether someone is steady, ordinary or irregular. It was tuned on the tuning set only (`tuning.md`), and all simulated results were made again on new people, seed 404.

**This matters for the paper.** The change was prompted by the real data, so for engine 2 that data is no longer an untouched test. The untouched result is engine 1's, kept in `first-run/`. Report both, and say which is which.

### Addendum 2: day by day (23 December 2026, 19:41)

Written after the addendum 1 results were known, so everything here is **exploratory**.

The same 159 women again, this time logging their real bleeding records one day at a time. Checks that the app never contradicts itself, and records after at least 1 logged cycle: how early the period kit opens, how close the "in 2 days" reminder comes, how often someone is told they are late, and how often they are asked about a missed period when none was missed.

### Addendum 1: real cycles (23 December 2026, 19:35)

Added when the Marquette dataset arrived, after the simulated results were known. Before writing this I had looked only at its columns, counts, ages, categories and repeated rows. No prediction had been run on it.

**Data.** Fehring (2012), 159 women, 1,665 rows, from one trial of two natural family planning methods in the United States. Nothing in Oryvi was tuned on it. The engine is frozen for this test: if the results are poor, they are reported as they are.

**Repeated rows.** Four women (16 rows) are entered twice. Two of the pairs differ by one day in one cell, and only the second copy adds up (cycle length = ovulation day + luteal phase). The second copy is kept, leaving 1,649 cycles.

**Who it can speak for.** 152 of the 159 were classed as having regular cycles, and the youngest was 21. It can't say anything about PMOS, teenagers or perimenopause.

**Main measure.** Share of actual lengths inside the shown range, all women, after at least 1 logged cycle, with the app knowing the age group (or nothing where age is missing). Aim: 80%.

**Others.** The same measures as the simulated study, against the same simple rules.

**Ovulation.** The file has an estimated ovulation day from a hormone monitor or from cervical mucus. On the first day of each cycle, does Oryvi's fertile range contain that day, and all six days (it and the five before)? Compared with Oryvi's old rule (seven days around the average of the last 6 cycles minus 14) and with fixed days 8 to 19. Reported for every estimate Oryvi makes, and for those narrow enough that the app shows them (18 days or fewer).

**Sensitivity check.** The main measure again without women who were breastfeeding, partly or fully, or classed as anything other than regular.

### Addendum 4: when ovulation is known (23 December 2026, evening)

**Exploratory.** Written after looking at this same data: a prototype was tried first, and the size of one person's luteal variation (2 days) was chosen from it.

The 159 women again. From the day after their measured ovulation day, how close is the next period when the app is told about ovulation, compared with when it only has dates? Results in `ovulation.md`, made by `real_ovulation.py`.

Not tested: home test strips, waking temperature, or anyone with PMOS. The temperature rule has only been checked on made-up readings.

### Addendum 6: checks asked for by a reader (24 December 2026, 09:14)

Written after an outside review of the paper draft, and before any of these were run. All **exploratory**. Every result is reported, whichever way it goes.

1. **Is the PMOS result only circular?** The simulated people with PMOS follow the same published averages the app starts from. So make people with PMOS who differ from those averages, 2,000 people with 13 cycles in each world, and compare "told" with "not told" after 1 or 2 cycles again. The worlds: cycles shorter and steadier than published (mean 3 days less, spread x 0.7); longer and wilder (3 days more, x 1.3); no unusual cycles at all; twice as many unusual cycles; cycles that cluster (each one 0.4 correlated with the one before); people who differ from each other twice as much; and people who report PMOS but cycle like everyone else.
2. **Why is the range too wide for regular women?** Add up the chance the method itself gives to the days it shows. Whole days can't be split, so this should be over 80% even if the method is right. The rest is the method being too careful.
3. **Reporting gaps:** intervals for every table, root mean square error next to the average miss, interval scores, and how many women had no recorded age.

**What these found.** (1) The gain from telling the app holds in every world where cycles are as variable as published or more. Where they are milder, or like everyone else's, telling the app makes the range too wide and the score worse (`sensitivity.md`). (2) The method gives the days it shows 84.8% on average for the real women, and 88.8% happened. So a little over half of the extra width comes from whole days, and the rest from caution (`why_wide.py`, which also matched the app's own range on all 1,649 predictions). (3) A mistake was found and fixed: in the tables for real women, the average misses covered only each woman's first 12 cycles, and the overall widths also counted her first prediction, while the text said "1,490 predictions after at least 1 logged cycle". All now cover the same 1,490. Engine 1's figures were rebuilt with `docs/proof/kinds.py`, which reproduced its recorded results exactly first.

**Correction to 1, 24 December 2026, 09:31.** A second review noticed that "as published, new people" gave 69% and 84% where the main study gave 67% and 82%. The reason: `sensitivity.py` had its own maker of people, scaled to the published swings (9.3 days within a person), while the main study's maker comes out about 5% higher (9.8). It now uses the main study's maker and changes one thing at a time. Everything was run again on new people (seeds 80800 to 80807). The first row now gives 67% and 82%. The conclusion stands, with one change: where cycles are milder than published, telling the app no longer makes the score worse, it just doesn't improve it.

### Addendum 7: an untouched test, planned (24 December 2026, 09:37)

See `plan-mcphases.md`. Written before anyone here had access to the data. The test code was checked on a made-up dataset and by putting the 159 real women's cycles into the same layout, where it gave exactly the figures already in `results-real.md`.
