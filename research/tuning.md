# How the starting widths were chosen

23 December 2026. Tuning set only: `population.py`, seed 101, 700 simulated people per group, 13 cycles each. Each cell is **share of real lengths inside the 80% range / range width in days / interval score** (lower is better), by cycles already logged.

## PMOS

Starting averages come from the PMOS group in the Apple Women's Health Study (2025), so only the widths were tuned.

| τ | ν0 | s0 | 0 | 1 to 2 | 3 to 5 | 6 to 12 | Overall score | Real cycles wrongly flagged as missed logs |
|---|---|---|---|---|---|---|---|---|
| Not told about PMOS (old default) | | | 66% / 15.0 / 43.7 | 51% / 10.5 / 55.2 | 66% / 15.1 / 41.8 | 72% / 16.8 / 40.3 | 43.18 | 6.0% |
| 4 | 4 | 6 | 78% / 21.5 / 39.0 | 75% / 20.6 / 39.4 | 78% / 20.1 / 37.8 | 78% / 19.8 / 38.5 | 38.51 | 4.5% |
| **4** | **4** | **7.5** | 82% / 24.6 / 38.9 | 80% / 23.9 / 38.6 | 82% / 22.9 / 37.6 | 81% / 22.0 / 38.1 | **38.12** | 3.5% |
| 4 | 4 | 9 | 84% / 27.9 / 39.4 | 83% / 26.9 / 38.5 | 84% / 25.4 / 37.9 | 83% / 24.3 / 38.1 | 38.21 | 2.7% |
| 4 | 8 | 7.5 | 81% / 23.5 / 38.8 | 79% / 22.7 / 38.7 | 81% / 22.1 / 37.7 | 80% / 21.5 / 38.4 | 38.32 | 4.1% |
| 6 | 4 | 7.5 | 84% / 27.4 / 39.2 | 81% / 24.9 / 39.0 | 82% / 23.3 / 37.6 | 81% / 22.4 / 38.0 | 38.18 | 3.4% |
| 6 | 8 | 7.5 | 84% / 25.9 / 38.9 | 80% / 23.7 / 39.2 | 81% / 22.6 / 37.8 | 80% / 21.8 / 38.5 | 38.47 | 3.9% |

Six more settings were tried, with s0 of 6 or 9. None scored better.

## Everyone else

The old default, s0 = 1.5, was too sure of itself after 1 or 2 cycles.

| s0 (τ 3.7, ν0 2) | Typical, 1 to 2 cycles | Typical, overall score | Irregular but not told, 1 to 2 | Irregular, overall score |
|---|---|---|---|---|
| 1.5 (old) | 73% / 8.8 days | 19.16 | 56% / 10.2 days | 35.43 |
| 2.2 | 81% / 11.1 | 18.86 | 65% / 12.2 | 34.47 |
| **2.5** | 83% / 12.0 | **18.85** | 68% / 13.1 | 34.13 |
| 3.0 | 87% / 13.5 | 18.94 | 73% / 14.5 | 33.65 |

2.5 scored best for typical people and helped the others too. The price: a typical person's early range is about 3 days wider.

## Learning what kind of person it is (engine 2)

Same tuning set, later the same evening. The real-data test had shown ranges wider than regular women need. Instead of one starting guess for everyone, the app now holds three (steady, ordinary, irregular) and weighs them by how well each would have predicted the cycles logged so far.

| Tried on people who told the app nothing special | Typical, score | Irregular, score | PMOS, score |
|---|---|---|---|
| One guess (engine 1) | 18.85 | 34.13 | 41.42 |
| **Three: s0 1.5 / 3 / 8, shares 35 / 40 / 25** | 18.33 | 33.68 | 40.83 |
| Shares 40 / 35 / 25, s0 1.6 / 3.2 / 8 | 18.44 | 33.62 | 40.72 |
| Shares 30 / 45 / 25, s0 1.5 / 3 / 7 | 18.28 | 33.81 | 41.26 |

Others tried scored between these. For "varies a lot", three guesses (s0 3 / 6 / 10) scored 32.58 against 32.77. For PMOS, splitting changed the score by 0.06, so it keeps one.

Also tried and dropped: trimming the spare day that whole-day rounding adds. It narrowed ranges by 0.4 days with no real gain in score.

Checked on 6,000 fresh people (seed 404), engine 2 against engine 1: typical 18.24 against 18.66, irregular 34.08 against 34.83, PMOS not told 39.21 against 39.99.

## Following change, and remembering longer (engine 3)

24 December 2026, 01:30. Engine 2 believed every person's older cycles fade at the same speed (15% each). Engine 3 holds each of the three kinds twice: staying put (fading 7%, share 60%) and changing (fading 50%, share 40%). It remembers 24 cycles, not 12. The starting widths moved a little, to 1.3 / 2.8 / 8 with shares 35 / 36 / 29. People told apart by setup ("varies a lot", PMOS) keep one speed, fading 7%.

Tuned on seed 101. The table compares both engines on 2,500 new people per group, seed 303, 24 cycles each. The change in score is per prediction, with a 95% interval from resampling people. Lower is better.

| Group | Inside the range, engine 2 | Engine 3 | Width, days | Change in score |
|---|---|---|---|---|
| Typical | 85.5% | 85.5% | 10.6 → 10.6 | -0.04 (-0.07 to -0.01) |
| Steady | 97.5% | 96.1% | 6.0 → 5.6 | -0.31 (-0.33 to -0.30) |
| Irregular, not told | 75.8% | 77.0% | 15.2 → 15.8 | -0.27 (-0.32 to -0.22) |
| Irregular, told | 81.8% | 81.5% | 18.3 → 18.0 | -0.10 (-0.14 to -0.06) |
| PMOS, not told | 73.4% | 74.7% | 16.2 → 16.9 | -0.38 (-0.43 to -0.32) |
| PMOS, told | 81.8% | 81.2% | 21.8 → 21.1 | -0.10 (-0.14 to -0.06) |
| Sliding up to half a day a cycle | 81.6% | 81.4% | 11.1 → 11.0 | +0.01 (-0.02 to 0.05) |
| Sliding up to 1 day a cycle | 73.9% | 73.6% | 11.9 → 11.3 | -0.13 (-0.19 to -0.06) |
| One sudden change of 4 to 7 days | 81.9% | 81.5% | 11.6 → 11.4 | -0.12 (-0.16 to -0.08) |
| Very wide swings, not told | 72.4% | 74.7% | 18.4 → 19.2 | -0.37 (-0.41 to -0.33) |
| Very wide swings, told | 77.9% | 77.7% | 20.5 → 20.1 | -0.38 (-0.42 to -0.35) |
| **Real women (159)** | 89.6% | 89.5% | 9.4 → 9.4 | +0.01 (-0.09 to 0.10) |

The gains are small. Lengths that slide by up to a day every cycle still fall short of 80%. Their average miss fell from 4.26 to 4.08 days.

Tried and dropped: s0 of 1.1 / 2.5 / 7.5 scored better overall, but the first two predictions for irregular people got worse. Measuring spread from the distance to the running average made no clear difference.

## Gaps that may be two cycles (engine 3, second part)

24 December 2026, 02:00. Simulated lives with messy logs showed that most of the gain above disappeared when periods were forgotten. Until now a long gap was either kept whole or dropped, by comparing it with twice the average length. Now the app works out the chance of two cycles from the person's own spread of lengths, combined with itself. A gap counts for the rest: one that's 40% likely to be two cycles counts 60%. Above 50% it's left out and shown as a possible missed log, as before.

Chosen on seed 101, checked on 2,000 new people per group (a fresh set, seed 404). Score change against the first part of engine 3, lower is better:

| Group | Nothing forgotten | 1 period in 20 forgotten | 1 in 5 forgotten | Width with 1 in 5, days |
|---|---|---|---|---|
| Typical | -0.08 | -0.25 | -1.51 | 13.9 → 11.6 |
| Steady | 0.00 | -0.17 | -2.29 | 8.9 → 6.5 |
| Irregular, not told | 0.00 | -0.03 | -0.37 | 17.7 → 16.3 |
| Irregular, told | -0.01 | -0.10 | -0.25 | 20.6 → 19.6 |
| PMOS, not told | **+0.08** | **+0.07** | -0.01 | 18.2 → 16.9 |
| PMOS, told | -0.03 | -0.07 | -0.23 | 23.4 → 22.8 |
| Sliding up to 1 day a cycle | -0.04 | -0.16 | -0.94 | 14.4 → 12.9 |
| **Real women, periods hidden at random** | 0.00 | -0.18 | -1.06 | 11.5 → 10.4 |

The one cost is for people with PMOS who haven't told the app: their score gets about 0.2% worse. A higher starting guess for forgotten periods (10% or 15% instead of 5%) scored slightly better, but it wrongly doubted more real cycles, so it wasn't used.

**Correction, 24 December 2026, 09:19.** The "1 in 5 forgotten" columns above compare the final version with the *old* way of spotting two cycles (is the gap near twice the average?), and include first predictions. They don't show that counting doubtful gaps for less helps by itself. Repeated on the real women with 20 random hidings instead of one, after at least 1 logged cycle (`hidden.py`): old rule 2.37 days average miss and 10.9 days wide, new rule used as all or nothing 2.20 and 9.5, new rule with doubtful gaps counting for less 2.20 and 9.5. So the gain comes from the better way of spotting two cycles.

## A search for better starting mixes (tried, not used)

24 December 2026, 17:18. The question was whether the starting mixes for people who told the app something could be better without changing any other part of engine 3. Simulated people only.

- Tried 260 mixes for people who chose PMOS, on 700 simulated people in each of 8 versions of PMOS, and 200 for people who said their cycles vary.
- The rule was set before looking: the lowest average score, at least 80% inside for PMOS as published, and no version more than 0.15 worse than engine 3.
- Only the winner was then scored on 2,500 new people in each version.

| New people | Engine 3 | Best new mix | Change |
|---|---|---|---|
| Told PMOS, average of 8 versions | 34.91 | 34.63 | -0.28 |
| ...cycles as steady as everyone's | 21.81 | 20.24 | -1.57 |
| ...more odd cycles than published | 37.74 | 37.93 | **+0.19** |
| ...as published | 36.55 | 36.62 | +0.07 |
| Told "my cycles vary", irregular | 32.72 | 32.73 | +0.01 |
| Told "my cycles vary", PMOS as published | 37.34 | 37.09 | -0.25 |

**Not used.** The PMOS winner broke the 0.15 limit on new people, in one version. The one clear gain is for people with PMOS whose cycles are steady: after 6 cycles their range would go from 17.1 to 12.9 days, with 89.7% inside. How common that is can't be learned from simulated people, so the next step is real cycles from women with PMOS or irregular cycles.

**For people who told the app nothing.** 220 mixes were tried, with a limit of 0.03 worse for typical cycles. The winner did better on new simulated people, but not on the real women, so it isn't used either.

| New people | Engine 3 | Best new mix | Change |
|---|---|---|---|
| Typical | 18.20 | 18.23 | +0.03 |
| Irregular | 33.74 | 33.59 | -0.15 |
| PMOS as published | 39.03 | 38.74 | -0.29 |
| **Real women (159, 1,649 cycles)** | 11.11 | 11.21 | **+0.10** |

These scores include the first prediction, before any cycle is logged. What this shows: the starting mixes are close to as good as simulated people can make them. Better predictions now need more real cycles.
