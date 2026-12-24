# Results

**Simulated data.** 6,000 simulated people, 78,000 cycles. Made by `analyse.py`; the plan is in `protocol.md`. Brackets are 95% intervals.

## Main result

People with PMOS, after 1 or 2 logged cycles. The range should hold 80%.

| | Actual length inside the range | Range width, days |
|---|---|---|
| App not told about PMOS | 66.7 (65.2 to 68.1)% | 14.7 |
| App told about PMOS | 82.1 (80.9 to 83.2)% | 23.7 |

## Inside the range, by cycles already logged (%, aim 80)

| Group | App knows | 0 | 1 to 2 | 3 to 5 | 6 or more | all |
|---|---|---|---|---|---|---|
| typical | nothing | 89 (88 to 91) | 85 (84 to 86) | 84 (83 to 85) | 85 (85 to 86) | 85.4 (84.9 to 85.8) |
| typical | age | 90 (89 to 91) | 86 (85 to 87) | 84 (83 to 85) | 85 (85 to 86) | 85.5 (85.1 to 85.9) |
| irregular | nothing | 71 (69 to 73) | 71 (70 to 72) | 74 (73 to 75) | 77 (76 to 77) | 74.6 (74.1 to 75.1) |
| irregular | age | 70 (68 to 72) | 71 (70 to 73) | 74 (72 to 75) | 76 (76 to 77) | 74.5 (73.9 to 75.0) |
| irregular | age+varies | 84 (82 to 85) | 83 (82 to 84) | 80 (79 to 81) | 80 (79 to 81) | 80.8 (80.2 to 81.2) |
| pmos | nothing | 69 (67 to 71) | 66 (65 to 68) | 72 (71 to 73) | 75 (75 to 76) | 72.6 (72.1 to 73.2) |
| pmos | age | 68 (66 to 70) | 67 (65 to 68) | 72 (71 to 73) | 75 (74 to 76) | 72.5 (72.0 to 73.1) |
| pmos | age+varies | 82 (80 to 83) | 81 (80 to 82) | 79 (78 to 80) | 78 (78 to 79) | 79.0 (78.5 to 79.6) |
| pmos | age+pmos | 82 (80 to 84) | 82 (81 to 83) | 81 (80 to 82) | 81 (80 to 81) | 81.2 (80.6 to 81.8) |

## Range width (days) and interval score (lower is better)

| Group | App knows | 0 | 1 to 2 | 3 to 5 | 6 or more | all |
|---|---|---|---|---|---|---|
| typical | nothing | 15.0 / 19.6 | 11.6 / 18.6 | 11.0 / 19.3 | 10.3 / 17.4 | 11.0 / 18.2 |
| typical | age | 15.0 / 19.7 | 11.6 / 18.5 | 10.9 / 19.2 | 10.3 / 17.5 | 11.0 / 18.2 |
| irregular | nothing | 15.0 / 37.0 | 14.2 / 36.0 | 15.5 / 35.3 | 16.0 / 34.1 | 15.5 / 34.9 |
| irregular | age | 15.0 / 37.2 | 14.1 / 36.0 | 15.4 / 35.4 | 15.9 / 34.2 | 15.4 / 35.0 |
| irregular | age+varies | 22.7 / 35.1 | 20.8 / 33.9 | 18.7 / 33.8 | 17.5 / 33.6 | 18.7 / 33.8 |
| pmos | nothing | 15.0 / 40.1 | 14.7 / 41.4 | 16.4 / 38.7 | 17.1 / 38.6 | 16.4 / 39.2 |
| pmos | age | 15.0 / 40.7 | 14.7 / 41.6 | 16.3 / 39.0 | 17.0 / 38.8 | 16.3 / 39.4 |
| pmos | age+varies | 22.6 / 37.0 | 21.1 / 38.1 | 19.4 / 37.3 | 18.5 / 38.0 | 19.4 / 37.8 |
| pmos | age+pmos | 24.6 / 36.3 | 23.7 / 37.3 | 22.0 / 36.5 | 20.7 / 37.3 | 21.8 / 37.1 |

## Average miss of the predicted date (days), and share within 2 days

After at least 1 logged cycle. Oryvi knows the age group, and PMOS in the PMOS group.

| Rule | typical | irregular | pmos |
|---|---|---|---|
| Always 28 days | 3.50 (3.43 to 3.59), 53% | 6.82 (6.70 to 6.94), 29% | 7.88 (7.72 to 8.03), 26% |
| Last cycle | 4.33 (4.21 to 4.46), 52% | 8.45 (8.28 to 8.63), 29% | 9.54 (9.35 to 9.74), 25% |
| Average of last 6 | 3.52 (3.43 to 3.63), 56% | 6.88 (6.74 to 7.02), 31% | 7.66 (7.51 to 7.81), 27% |
| Median of last 6 | 3.29 (3.20 to 3.38), 61% | 6.56 (6.42 to 6.69), 35% | 7.35 (7.20 to 7.50), 31% |
| Oryvi | 3.13 (3.05 to 3.22), 61% | 6.11 (5.99 to 6.23), 37% | 6.90 (6.78 to 7.03), 31% |

By cycles already logged, average miss in days:

| Group | Rule | 1 to 2 | 3 to 5 | 6 or more | all |
|---|---|---|---|---|---|
| typical | Average of last 6 | 4.01 | 3.58 | 3.36 | 3.52 |
| typical | Median of last 6 | 4.01 | 3.28 | 3.08 | 3.29 |
| typical | Oryvi | 3.36 | 3.23 | 3.03 | 3.13 |
| irregular | Average of last 6 | 7.87 | 6.85 | 6.62 | 6.88 |
| irregular | Median of last 6 | 7.87 | 6.53 | 6.20 | 6.56 |
| irregular | Oryvi | 6.25 | 6.13 | 6.07 | 6.11 |
| pmos | Average of last 6 | 8.78 | 7.56 | 7.38 | 7.66 |
| pmos | Median of last 6 | 8.78 | 7.22 | 6.99 | 7.35 |
| pmos | Oryvi | 7.20 | 6.90 | 6.82 | 6.90 |

## Called late, and missed logs

| Group | App knows | Went past the range (called late), % | Real cycles wrongly called a missed log, % | Missed logs caught, % |
|---|---|---|---|---|
| typical | age | 8.8 | 1.6 | 91 (of 1,110) |
| irregular | age | 16.5 | 4.9 | 86 (of 1,141) |
| irregular | age+varies | 12.7 | 4.1 | 79 (of 1,141) |
| pmos | age | 18.9 | 5.9 | 87 (of 1,153) |
| pmos | age+varies | 14.5 | 5.0 | 82 (of 1,153) |
| pmos | age+pmos | 11.2 | 3.9 | 74 (of 1,153) |
