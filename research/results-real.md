# Results on real cycles

Data: Richard J. Fehring, "Menstrual Cycle Data" (2012), Marquette University, https://epublications.marquette.edu/data_nfp/7. Anonymised, CC BY-NC-ND 4.0. 159 women, 1,649 cycles after removing 16 rows entered twice. Brackets are 95% intervals.

**Which result is the fair test?** The first run, with engine 1, on data nobody had looked at: the range held **91% (90 to 92)** of the time, against an aim of 80%. It is kept in `first-run/results-real.md`. That result showed ranges wider than regular women need, so the engine was changed twice since, using simulated people only. Engine 2 held 89% (87 to 90) (`engine-2/`). The tables below are for engine 3, the one in the app now, which held **89% (87 to 90)**. They are useful, but they are no longer an untouched test.

**Who this can't speak for:** nearly all of these women had regular cycles, and none whose age was recorded was under 21. It says nothing about PMOS, teenagers or perimenopause.

## Inside the range, after at least 1 logged cycle

| Who | Cycles | Inside the range (aim 80%) |
|---|---|---|
| Everyone | 1,490 | 89% (87 to 90) |
| Without breastfeeding or other categories | 1,305 | 89% (87 to 90) |

## Inside the range, by cycles already logged (%, aim 80)

| Group | App knows | 0 | 1 to 2 | 3 to 5 | 6 or more | all |
|---|---|---|---|---|---|---|
| real | nothing | 96 (92 to 99) | 93 (89 to 95) | 88 (85 to 92) | 88 (86 to 90) | 89.6 (88.2 to 90.8) |
| real | age | 96 (93 to 99) | 92 (89 to 95) | 88 (85 to 91) | 88 (86 to 90) | 89.5 (88.1 to 90.8) |

## Range width (days) and interval score (lower is better)

| Group | App knows | 0 | 1 to 2 | 3 to 5 | 6 or more | all |
|---|---|---|---|---|---|---|
| real | nothing | 15.0 / 15.4 | 10.8 / 11.8 | 9.0 / 10.7 | 8.0 / 10.1 | 9.4 / 11.0 |
| real | age | 15.0 / 15.3 | 10.9 / 11.8 | 9.1 / 10.7 | 8.0 / 10.1 | 9.4 / 11.0 |

## Average miss of the predicted date (days), and share within 2 days

After at least 1 logged cycle. Oryvi knows the age group.

| Rule | real |
|---|---|
| Always 28 days | 2.83 (2.52 to 3.17), 59% |
| Last cycle | 2.79 (2.52 to 3.09), 61% |
| Average of last 6 | 2.19 (1.97 to 2.43), 69% |
| Median of last 6 | 2.23 (2.01 to 2.47), 69% |
| Oryvi | 2.11 (1.91 to 2.34), 70% |

By cycles already logged, average miss in days:

| Group | Rule | 1 to 2 | 3 to 5 | 6 or more | all |
|---|---|---|---|---|---|
| real | Average of last 6 | 2.54 | 2.26 | 2.05 | 2.19 |
| real | Median of last 6 | 2.54 | 2.35 | 2.07 | 2.23 |
| real | Oryvi | 2.32 | 2.19 | 2.02 | 2.11 |

## Does the fertile range hold the measured ovulation day?

| Rule | Cycles | Width, days | Holds the ovulation day | Holds all six fertile days |
|---|---|---|---|---|
| Oryvi, every estimate | 1,502 | 15.8 | 98% (97 to 99) | 94% (92 to 95) |
| Oryvi, only those the app shows | 1,214 | 14.7 | 98% (96 to 98) | 94% (92 to 95) |
| Oryvi, shown, hormone monitor only | 727 | 14.6 | 97% (96 to 99) | 96% (94 to 97) |
| Old Oryvi rule | 1,502 | 7.0 | 61% (56 to 65) | 30% (26 to 34) |
| Fixed days 8 to 19 | 1,502 | 12.0 | 85% (81 to 89) | 73% (68 to 77) |

## Days from ovulation to the next period

| Cycle length | Cycles | Average here | What Oryvi assumes |
|---|---|---|---|
| 21 to 24 days | 67 | 11.6 | 11.0 |
| 25 to 30 days | 990 | 12.9 | 12.4 |
| 31 to more days | 444 | 14.4 | 12.9 |

## Day by day (exploratory)

The same women, logging their real bleeding records one day at a time: 1,490 cycles after the first, no contradictions on any day.

| Reminder | Came before the period | Days ahead, middle | Days ahead, 8 in 10 |
|---|---|---|---|
| Old "in 2 days" reminder | 73% | 3 | 1 to 6 |
| New reminder, the day before the range | 96% | 4 | 2 to 10 |
| Restock the period kit | 100% | 8 | 5 to 13 |

- Told they were late during the wait: 4% of cycles.
- Asked about a missed period when none was missed: 0 times.

The new reminder was designed after seeing how the old one did on this data, so it was checked on 750 simulated people:

| Simulated people | Old reminder came in time | New reminder came in time | Days ahead, middle |
|---|---|---|---|
| Typical | 70% | 95% | 5 |
| Irregular, not told | 62% | 90% | 8 |
| PMOS, told | 53% | 92% | 10 |

### Steadier and less steady women

Grouped by how much their last 6 cycles varied before each prediction, after at least 3 cycles.

| Spread of earlier cycles (SD) | Cycles | Inside the range | Range width, days | Average miss, days |
|---|---|---|---|---|
| under 1.5 days | 423 | 87% | 5.4 | 1.4 |
| 1.5 to 3 | 483 | 86% | 7.9 | 2.1 |
| 3 to 5 | 245 | 92% | 11.6 | 2.7 |
| 5 or more | 57 | 93% | 18.4 | 4.1 |
