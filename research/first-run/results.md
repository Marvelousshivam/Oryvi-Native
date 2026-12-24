# Results

**Simulated data.** 6,000 simulated people, 78,000 cycles. Made by `analyse.py`; the plan is in `protocol.md`. Brackets are 95% intervals.

## Main result

People with PMOS, after 1 or 2 logged cycles. The range should hold 80%.

| | Actual length inside the range | Range width, days |
|---|---|---|
| App not told about PMOS | 60.8 (59.4 to 62.3)% | 13.4 |
| App told about PMOS | 81.2 (80.0 to 82.4)% | 23.8 |

## Inside the range, by cycles already logged (%, aim 80)

| Group | App knows | 0 | 1 to 2 | 3 to 5 | 6 to 12 | all |
|---|---|---|---|---|---|---|
| typical | nothing | 90 (88 to 91) | 84 (83 to 85) | 87 (86 to 88) | 86 (86 to 87) | 86.3 (85.8 to 86.7) |
| typical | age | 91 (90 to 92) | 84 (83 to 85) | 87 (86 to 88) | 86 (86 to 87) | 86.4 (85.9 to 86.8) |
| irregular | nothing | 73 (71 to 75) | 65 (63 to 66) | 73 (72 to 74) | 76 (76 to 77) | 73.5 (72.9 to 74.1) |
| irregular | age | 74 (72 to 76) | 65 (63 to 66) | 73 (72 to 74) | 76 (76 to 77) | 73.7 (73.1 to 74.2) |
| irregular | age+varies | 86 (84 to 87) | 80 (79 to 81) | 81 (80 to 82) | 81 (81 to 82) | 81.3 (80.7 to 81.9) |
| pmos | nothing | 67 (65 to 70) | 61 (60 to 62) | 71 (69 to 72) | 74 (73 to 75) | 70.7 (70.1 to 71.4) |
| pmos | age | 68 (66 to 70) | 61 (59 to 62) | 70 (69 to 71) | 74 (73 to 75) | 70.7 (70.1 to 71.3) |
| pmos | age+varies | 81 (79 to 82) | 78 (77 to 79) | 78 (77 to 79) | 78 (77 to 79) | 78.3 (77.6 to 78.9) |
| pmos | age+pmos | 80 (78 to 82) | 81 (80 to 82) | 82 (81 to 83) | 81 (81 to 82) | 81.3 (80.8 to 81.9) |

## Range width (days) and interval score (lower is better)

| Group | App knows | 0 | 1 to 2 | 3 to 5 | 6 to 12 | all |
|---|---|---|---|---|---|---|
| typical | nothing | 16.0 / 19.7 | 11.9 / 19.9 | 11.1 / 17.6 | 10.8 / 18.2 | 11.5 / 18.5 |
| typical | age | 16.1 / 19.6 | 11.9 / 19.8 | 11.0 / 17.7 | 10.8 / 18.3 | 11.4 / 18.5 |
| irregular | nothing | 16.0 / 34.2 | 13.2 / 40.5 | 15.1 / 35.3 | 15.6 / 33.5 | 15.1 / 35.1 |
| irregular | age | 16.1 / 34.3 | 13.1 / 40.7 | 15.0 / 35.4 | 15.6 / 33.6 | 15.1 / 35.1 |
| irregular | age+varies | 22.8 / 33.6 | 20.1 / 35.4 | 19.0 / 33.8 | 18.2 / 32.9 | 19.0 / 33.5 |
| pmos | nothing | 16.0 / 42.8 | 13.4 / 47.8 | 15.9 / 41.3 | 16.9 / 38.9 | 16.1 / 41.1 |
| pmos | age | 16.1 / 43.2 | 13.4 / 47.9 | 15.9 / 41.5 | 16.9 / 39.0 | 16.1 / 41.2 |
| pmos | age+varies | 22.9 / 40.1 | 20.2 / 41.1 | 19.2 / 39.4 | 18.8 / 38.2 | 19.4 / 39.0 |
| pmos | age+pmos | 24.6 / 38.9 | 23.8 / 39.1 | 22.6 / 38.0 | 21.8 / 37.0 | 22.5 / 37.7 |

## Average miss of the predicted date (days), and share within 2 days

After at least 1 logged cycle. Oryvi knows the age group, and PMOS in the PMOS group.

| Rule | typical | irregular | pmos |
|---|---|---|---|
| Always 28 days | 3.50 (3.42 to 3.57), 53% | 6.72 (6.58 to 6.84), 30% | 7.97 (7.82 to 8.13), 26% |
| Last cycle | 4.32 (4.20 to 4.44), 52% | 8.37 (8.17 to 8.55), 28% | 9.62 (9.43 to 9.82), 25% |
| Average of last 6 | 3.50 (3.40 to 3.59), 56% | 6.78 (6.63 to 6.91), 31% | 7.83 (7.68 to 7.98), 27% |
| Median of last 6 | 3.28 (3.19 to 3.38), 61% | 6.49 (6.34 to 6.62), 35% | 7.49 (7.34 to 7.64), 31% |
| Oryvi | 3.13 (3.04 to 3.21), 62% | 6.09 (5.95 to 6.21), 37% | 7.07 (6.94 to 7.21), 30% |

By cycles already logged, average miss in days:

| Group | Rule | 1 to 2 | 3 to 5 | 6 to 12 | all |
|---|---|---|---|---|---|
| typical | Average of last 6 | 3.93 | 3.40 | 3.41 | 3.50 |
| typical | Median of last 6 | 3.93 | 3.17 | 3.14 | 3.28 |
| typical | Oryvi | 3.41 | 3.07 | 3.07 | 3.13 |
| irregular | Average of last 6 | 8.02 | 6.72 | 6.45 | 6.78 |
| irregular | Median of last 6 | 8.02 | 6.35 | 6.11 | 6.49 |
| irregular | Oryvi | 6.73 | 6.12 | 5.89 | 6.09 |
| pmos | Average of last 6 | 9.23 | 7.77 | 7.45 | 7.83 |
| pmos | Median of last 6 | 9.23 | 7.40 | 7.03 | 7.49 |
| pmos | Oryvi | 7.48 | 7.09 | 6.95 | 7.07 |

## Called late, and missed logs

| Group | App knows | Went past the range (called late), % | Real cycles wrongly called a missed log, % | Missed logs caught, % |
|---|---|---|---|---|
| typical | age | 8.6 | 1.7 | 87 (of 1,065) |
| irregular | age | 16.7 | 4.8 | 76 (of 1,126) |
| irregular | age+varies | 12.3 | 4.1 | 82 (of 1,126) |
| pmos | age | 19.4 | 5.9 | 75 (of 1,187) |
| pmos | age+varies | 14.8 | 5.7 | 82 (of 1,187) |
| pmos | age+pmos | 10.8 | 3.6 | 67 (of 1,187) |
