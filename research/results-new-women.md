# Engine 3 on women it had never seen

24 December 2026. Rules set beforehand in `plan-new-real-data.md`. Brackets are 95% intervals. Made with `new_women.py`, the app's own engine (`StudyTest`) and `report_new_women.py`.

| After at least 1 logged cycle | Utah | Marquette charts |
|---|---|---|
| Women scored | 466 | 1,199 |
| Cycles scored | 2,235 | 10,680 |
| **Inside the shown range (aim 80%)** | **87.5%** (86.1 to 88.9) | **89.4%** (88.8 to 90.0) |
| Range width, days | 10.2 (9.8 to 10.6) | 9.4 (9.1 to 9.7) |
| Average miss, days | 2.85 (2.58 to 3.15) | 2.24 (2.16 to 2.32) |
| RMSE, days | 5.40 (4.58 to 6.17) | 3.39 (3.23 to 3.56) |
| Interval score | 16.2 (14.3 to 18.3) | 11.5 (11.1 to 12.0) |

Average miss of simple rules on the same cycles, in days:

| | Utah | Marquette charts |
|---|---|---|
| Always 28 days | 3.65 | 2.81 |
| Same as last cycle | 3.48 | 2.88 |
| Median of up to 6 cycles | 3.08 | 2.45 |
| Average of up to 6 cycles | 3.14 | 2.47 |
| **Oryvi, engine 3** | **2.85** | **2.24** |

How much closer than the average of up to 6 cycles, in days:

| Logged | First 159 women | Utah | Marquette charts |
|---|---|---|---|
| 1 or 2 | 0.23 (0.07 to 0.38) | 0.51 (0.21 to 0.85) | 0.60 (0.49 to 0.71) |
| 3 to 5 | 0.08 (0.00 to 0.16) | 0.20 (-0.02 to 0.42) | 0.30 (0.23 to 0.37) |
| 6 or more | 0.04 (0.00 to 0.08) | 0.08 (-0.05 to 0.20) | 0.07 (0.04 to 0.11) |

By number of logged cycles:

| Logged | Utah: inside, width | Marquette: inside, width |
|---|---|---|
| None | 88.6%, 15.0 | 85.1%, 15.0 |
| 1 to 2 | 87.3%, 11.5 | 89.4%, 12.1 |
| 3 to 5 | 86.4%, 10.0 | 88.5%, 10.4 |
| 6 or more | 89.3%, 8.5 | 89.7%, 8.0 |

Women whose lengths differed by 8 days or more (known only afterwards, among those with 3 cycles or more): 80.1% inside in Utah (146 women), 87.8% in Marquette (489 women).

**Check.** With the rule about missing charts switched off, Marquette has 1,266 women scored, 87.7% inside and an average miss of 2.82 days.

## What it means

- The ranges hold up on real women from two new sources, and they're a little wider than they need to be.
- Oryvi's middle date missed by less than a plain average, mostly in the first few cycles. After six, there's little between them.
- It says nothing about PMOS. Neither file records it, and Utah women had regular bleeding when they joined.
- Women who chart for family planning aren't everyone.

## Part 2: a new starting mix (engine 4, not adopted)

320 mixes were scored on the first half of the Marquette women. The best cut the range from 9.4 to 8.3 days with the same average miss, but it made simulated people with irregular cycles or PMOS who hadn't told the app much worse (up to 5.1 points). None of the best 60 passed the PMOS limit.

A second search kept the "irregular" kind and sharpened the others: 120 mixes, 22 passed. This second search wasn't in the plan. The best was scored once on women it hadn't seen:

| | Second half of Marquette (592 women) | Utah (466 women) |
|---|---|---|
| Change in score (lower is better) | -0.07 (-0.11 to -0.02) | -0.17 (-0.28 to -0.07) |
| Change in width, days | -0.19 (-0.23 to -0.16) | -0.27 (-0.32 to -0.21) |
| Inside the range | 88.9% → 88.3% | 87.5% → 86.3% |

On new simulated people it was better in 5 of the 8 versions of PMOS, but one version got 0.18 worse, over the 0.15 limit set beforehand. **So engine 3 stays.** The gain was only about a quarter of a day anyway.

**What was learned.** One starting mix can't be sharp for regular people and safe for irregular ones. Asking is the way out: a sharper mix only for people who answer "Pretty regular", which setup already asks. That needs its own plan and test.
