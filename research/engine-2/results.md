# Results

**Simulated data.** 6,000 simulated people, 78,000 cycles. Made by `analyse.py`; the plan is in `protocol.md`. Brackets are 95% intervals.

## Main result

People with PMOS, after 1 or 2 logged cycles. The range should hold 80%.

| | Actual length inside the range | Range width, days |
|---|---|---|
| App not told about PMOS | 65.7 (64.3 to 67.1)% | 14.3 |
| App told about PMOS | 81.5 (80.4 to 82.8)% | 23.8 |

## Inside the range, by cycles already logged (%, aim 80)

| Group | App knows | 0 | 1 to 2 | 3 to 5 | 6 to 12 | all |
|---|---|---|---|---|---|---|
| typical | nothing | 87 (86 to 89) | 85 (84 to 86) | 85 (84 to 86) | 86 (85 to 86) | 85.4 (85.0 to 85.8) |
| typical | age | 89 (87 to 90) | 85 (84 to 86) | 85 (84 to 86) | 86 (85 to 86) | 85.7 (85.3 to 86.1) |
| irregular | nothing | 71 (69 to 73) | 70 (68 to 71) | 74 (72 to 75) | 77 (76 to 77) | 74.5 (73.9 to 75.0) |
| irregular | age | 72 (70 to 74) | 69 (68 to 71) | 73 (72 to 75) | 77 (76 to 78) | 74.5 (74.0 to 75.1) |
| irregular | age+varies | 86 (84 to 87) | 82 (81 to 84) | 82 (81 to 83) | 81 (80 to 82) | 81.8 (81.3 to 82.3) |
| pmos | nothing | 68 (66 to 70) | 66 (64 to 67) | 71 (69 to 72) | 75 (75 to 76) | 72.2 (71.7 to 72.8) |
| pmos | age | 68 (66 to 70) | 66 (64 to 67) | 71 (69 to 72) | 75 (74 to 76) | 72.2 (71.6 to 72.7) |
| pmos | age+varies | 82 (80 to 84) | 80 (79 to 81) | 79 (78 to 80) | 80 (79 to 81) | 79.8 (79.3 to 80.4) |
| pmos | age+pmos | 82 (80 to 84) | 82 (80 to 83) | 81 (80 to 82) | 83 (82 to 83) | 82.1 (81.5 to 82.7) |

## Range width (days) and interval score (lower is better)

| Group | App knows | 0 | 1 to 2 | 3 to 5 | 6 to 12 | all |
|---|---|---|---|---|---|---|
| typical | nothing | 15.0 / 20.1 | 11.8 / 19.3 | 11.0 / 18.5 | 10.6 / 17.6 | 11.2 / 18.3 |
| typical | age | 15.0 / 19.9 | 11.7 / 19.3 | 11.0 / 18.5 | 10.6 / 17.6 | 11.2 / 18.2 |
| irregular | nothing | 15.0 / 34.6 | 14.0 / 36.0 | 15.3 / 34.2 | 16.0 / 33.3 | 15.4 / 34.0 |
| irregular | age | 15.0 / 34.7 | 14.0 / 36.2 | 15.2 / 34.3 | 15.9 / 33.3 | 15.4 / 34.1 |
| irregular | age+varies | 22.7 / 33.1 | 21.0 / 33.6 | 19.3 / 32.9 | 18.4 / 32.8 | 19.3 / 33.0 |
| pmos | nothing | 15.0 / 41.6 | 14.3 / 42.2 | 16.0 / 41.4 | 17.0 / 36.8 | 16.2 / 39.1 |
| pmos | age | 15.0 / 41.9 | 14.3 / 42.4 | 15.9 / 41.6 | 16.9 / 36.9 | 16.1 / 39.2 |
| pmos | age+varies | 22.6 / 38.4 | 21.3 / 38.2 | 20.0 / 39.4 | 19.3 / 36.0 | 20.0 / 37.3 |
| pmos | age+pmos | 24.6 / 37.1 | 23.8 / 37.2 | 22.6 / 37.9 | 21.7 / 35.6 | 22.5 / 36.5 |

## Average miss of the predicted date (days), and share within 2 days

After at least 1 logged cycle. Oryvi knows the age group, and PMOS in the PMOS group.

| Rule | typical | irregular | pmos |
|---|---|---|---|
| Always 28 days | 3.56 (3.48 to 3.64), 52% | 6.77 (6.64 to 6.90), 30% | 7.70 (7.56 to 7.85), 26% |
| Last cycle | 4.36 (4.25 to 4.49), 52% | 8.32 (8.15 to 8.50), 29% | 9.41 (9.22 to 9.61), 25% |
| Average of last 6 | 3.55 (3.46 to 3.65), 56% | 6.73 (6.60 to 6.87), 31% | 7.63 (7.47 to 7.79), 28% |
| Median of last 6 | 3.33 (3.24 to 3.42), 61% | 6.41 (6.27 to 6.54), 36% | 7.30 (7.14 to 7.45), 31% |
| Oryvi | 3.16 (3.08 to 3.24), 62% | 5.99 (5.87 to 6.11), 38% | 6.92 (6.78 to 7.05), 29% |

By cycles already logged, average miss in days:

| Group | Rule | 1 to 2 | 3 to 5 | 6 to 12 | all |
|---|---|---|---|---|---|
| typical | Average of last 6 | 4.16 | 3.59 | 3.36 | 3.55 |
| typical | Median of last 6 | 4.16 | 3.32 | 3.09 | 3.33 |
| typical | Oryvi | 3.48 | 3.21 | 3.04 | 3.16 |
| irregular | Average of last 6 | 7.81 | 6.72 | 6.43 | 6.73 |
| irregular | Median of last 6 | 7.81 | 6.30 | 6.05 | 6.41 |
| irregular | Oryvi | 6.25 | 6.02 | 5.90 | 5.99 |
| pmos | Average of last 6 | 8.97 | 7.82 | 7.17 | 7.63 |
| pmos | Median of last 6 | 8.97 | 7.46 | 6.75 | 7.30 |
| pmos | Oryvi | 7.29 | 7.23 | 6.67 | 6.92 |

## Called late, and missed logs

| Group | App knows | Went past the range (called late), % | Real cycles wrongly called a missed log, % | Missed logs caught, % |
|---|---|---|---|---|
| typical | age | 8.7 | 1.6 | 89 (of 1,154) |
| irregular | age | 16.2 | 4.6 | 80 (of 1,095) |
| irregular | age+varies | 11.7 | 3.4 | 73 (of 1,095) |
| pmos | age | 18.8 | 6.0 | 80 (of 1,171) |
| pmos | age+varies | 13.8 | 4.6 | 74 (of 1,171) |
| pmos | age+pmos | 10.3 | 3.4 | 64 (of 1,171) |
