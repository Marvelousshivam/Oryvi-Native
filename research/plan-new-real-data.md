# Plan: engine 3 on women it has never seen

Written 24 December 2026, 17:34 IST, after checking how clean the two files are and before any prediction was scored.

## Data

| File | Where from | What it is |
|---|---|---|
| Utah | University of Utah, doi 10.7278/S50d-4gxs-s4hj. Three studies of couples, 1990 to 2013 | 581 women, 3,324 cycles, with age |
| Marquette charts | epublications.marquette.edu/data_nfp/13, CC BY-NC-ND 4.0 | 28,734 online charts from 2,813 women, mostly 2008 to 2019, with daily bleeding. No age |

Both were used in or alongside published work on natural family planning. The files stay out of the repository. Only totals are reported.

**Are these new women?** The 159 women used before were looked for by runs of 5, 6 and 7 cycle lengths in a row. Matches were no more common than with their lengths reversed, which is chance (7 in a row: 5 or fewer of 106 women, against 2 or 3 by chance). A few shared women can't be ruled out.

## Cleaning, fixed now

Many Marquette charts are restarts of a monitor, not periods, so:

1. Charts that start before 2005 or after 2019 are typing errors and are dropped. Of charts with the same start day, the one with most bleeding is kept.
2. A chart counts as a period start only if bleeding was logged on days 1 to 3.
3. Length is the number of days to the next chart's start, if that one is a period start too.
4. If a chart ends more than 7 days before the next starts, a chart is probably missing, so there's no length. The exception is a chart that ran its full 42 days, because the file can't hold more.
5. Charts marked as a pregnancy, and lengths outside 10 to 90 days, give no length.
6. Each woman's longest unbroken run is used. In the Utah file, a missing cycle number or a pregnancy breaks the run.

## Part 1: test of engine 3, unchanged

The app's own engine, frozen (`frozen-v3.txt`). Before each cycle it sees only that woman's earlier ones. Utah women's age group is given. Nothing else is.

- **Main:** share of cycles inside the shown range after at least 1 logged cycle (aim 80%), in each file.
- Also: range width, average miss of the middle date, interval score, by number of logged cycles, and for women whose lengths differ by 8 days or more.
- Compared with: always 28 days, the last cycle, and the average of up to 6.
- 95% intervals from 1,000 bootstrap samples of women.
- Check: the same with rule 4 switched off.

## Part 2: engine 4, only if it earns it

Marquette women are split in two at random (by a hash of their number). Other starting mixes are chosen on the first half only. The best is then scored once on the second half and on Utah. It's kept only if its score is better on both, with an interval that leaves out zero on the second half, at least 80% stay inside, and simulated PMOS doesn't get worse by more than 0.15.

## Known limits

- Women who chart to plan or avoid a pregnancy, mostly in the United States. Utah women had regular bleeding when they joined.
- PMOS, breastfeeding and time since a birth aren't recorded. Some Marquette women were probably breastfeeding.
- Cycles over 42 days are partly lost in the Marquette file.
