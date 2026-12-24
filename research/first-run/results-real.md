# Results on real cycles

Data: Richard J. Fehring, "Menstrual Cycle Data" (2012), Marquette University, https://epublications.marquette.edu/data_nfp/7. Anonymised, CC BY-NC-ND 4.0. 159 women, 1,649 cycles after removing 16 rows entered twice.

The engine wasn't tuned on this data, and the plan was written before the first run (`protocol.md`, addendum 1). Brackets are 95% intervals.

**In short:** the range held 91% of the time, which is more than the 80% it aims for. For women this regular, it is wider than it needs to be. The estimated fertile range held the measured ovulation day 98% of the time, against 61% for Oryvi's old rule.

**Who this can't speak for:** nearly all of these women had regular cycles, and none was under 21. It says nothing about PMOS, teenagers or perimenopause.

## Main result: inside the range, after at least 1 logged cycle

| Who | Cycles | Inside the range (aim 80%) |
|---|---|---|
| Everyone | 1,490 | 91% (90 to 92) |
| Without breastfeeding or other categories | 1,305 | 91% (90 to 93) |

## Inside the range, by cycles already logged (%, aim 80)

| Group | App knows | 0 | 1 to 2 | 3 to 5 | 6 to 12 | all |
|---|---|---|---|---|---|---|
| real | nothing | 98 (96 to 100) | 94 (90 to 96) | 90 (87 to 93) | 90 (87 to 92) | 91.5 (90.1 to 93.0) |
| real | age | 98 (96 to 100) | 94 (90 to 96) | 90 (87 to 93) | 90 (88 to 92) | 91.5 (90.2 to 93.0) |

## Range width (days) and interval score (lower is better)

| Group | App knows | 0 | 1 to 2 | 3 to 5 | 6 to 12 | all |
|---|---|---|---|---|---|---|
| real | nothing | 16.0 / 15.9 | 11.6 / 12.6 | 9.5 / 11.0 | 9.0 / 11.0 | 10.4 / 11.9 |
| real | age | 16.2 / 16.1 | 11.6 / 12.5 | 9.5 / 11.0 | 9.0 / 11.0 | 10.4 / 11.9 |

## Average miss of the predicted date (days), and share within 2 days

After at least 1 logged cycle. Oryvi knows the age group.

| Rule | real |
|---|---|
| Always 28 days | 2.95 (2.64 to 3.29), 57% |
| Last cycle | 2.88 (2.61 to 3.19), 60% |
| Average of last 6 | 2.28 (2.07 to 2.52), 68% |
| Median of last 6 | 2.33 (2.11 to 2.57), 68% |
| Oryvi | 2.22 (2.01 to 2.45), 69% |

By cycles already logged, average miss in days:

| Group | Rule | 1 to 2 | 3 to 5 | 6 to 12 | all |
|---|---|---|---|---|---|
| real | Average of last 6 | 2.54 | 2.26 | 2.18 | 2.28 |
| real | Median of last 6 | 2.54 | 2.35 | 2.21 | 2.33 |
| real | Oryvi | 2.34 | 2.23 | 2.16 | 2.22 |

## Does the fertile range hold the measured ovulation day?

| Rule | Cycles | Width, days | Holds the ovulation day | Holds all six fertile days |
|---|---|---|---|---|
| Oryvi, every estimate | 1,502 | 16.2 | 98% (97 to 99) | 95% (93 to 96) |
| Oryvi, only those the app shows | 1,215 | 15.2 | 98% (97 to 99) | 95% (93 to 96) |
| Oryvi, shown, hormone monitor only | 735 | 15.1 | 98% (97 to 99) | 97% (95 to 98) |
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
| New reminder, the day before the range | 96% | 5 | 2 to 9 |
| Restock the period kit | 100% | 9 | 6 to 13 |

- Told they were late during the wait: 4% of cycles.
- Asked about a missed period when none was missed: 0 times.

The new reminder was designed after seeing how the old one did on this data, so it was checked on 750 simulated people from the evaluation set:

| Simulated people | Old reminder came in time | New reminder came in time | Days ahead, middle |
|---|---|---|---|
| Typical | 71% | 95% | 5 |
| Irregular, not told | 64% | 91% | 8 |
| PMOS, told | 53% | 92% | 10 |

### Steadier and less steady women

Grouped by how much their last 6 cycles varied before each prediction, after at least 3 cycles.

| Spread of earlier cycles (SD) | Cycles | Inside the range | Range width, days | Average miss, days |
|---|---|---|---|---|
| under 1.5 days | 423 | 92% | 6.8 | 1.4 |
| 1.5 to 3 | 483 | 88% | 8.6 | 2.1 |
| 3 to 5 | 245 | 92% | 11.6 | 2.8 |
| 5 or more | 57 | 91% | 17.1 | 4.1 |
