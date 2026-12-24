# Plan: an untouched test of version 3 on the mcPHASES dataset

Written on 24 December 2026, before anyone involved had access to the data. Author: Shivam Raj, independent researcher. Drafted with Claude, an AI system made by Anthropic.

**The date only counts once this file is somewhere public that shows when it was posted,** such as a GitHub commit or an OSF registration. Post it before asking for the data.

## Question

Does the range that Oryvi shows on the first day of a cycle hold the cycle's true length 80% of the time, in people the method has never met?

## What is frozen

Version 3 of the predictor. `frozen-v3.txt` lists the files that decide a prediction, and the test itself, each with a SHA-256 fingerprint. The test stops if any of them has changed. Nothing in version 3 will be tuned on this dataset, whatever the result.

## What we knew when writing this

- From the dataset's public pages, paper and example code: 42 young adults in Canada, two periods of about three months (2022 and 2024), 20 people in both, and 13 who said in 2022 that their cycles were irregular.
- From the summary of a later preprint: 96 cycles from 37 people.
- The layout: a table with `id`, `study_interval`, `day_in_study` and a daily `phase`, one of which is Menstrual.
- We have seen no cycle lengths, ranges or averages from this dataset.
- We expect ranges to be a little wide for regular cycles, as they were for 159 women before (89% inside), and possibly too narrow for irregular ones, as in our simulations.

## Data

Lin G, Li JY, Kalani K, Truong KN, Mariakakis A. mcPHASES, version 1.0.1, PhysioNet, 2026, doi:10.13026/ccxq-br61. One file is needed: `hormones_and_selfreport.csv`.

- **Period days** are the days labelled Menstrual. The app's own rules decide where a period begins: bleeding up to 5 days apart is one period, and a new one can't begin within 15 days of the last.
- **The first start** in a stretch of tracking counts only if one of the three days before it was recorded as something else. Otherwise the period may have begun earlier.
- **A finished cycle** runs from one start to the next within the same three months.
- **The two periods of tracking are separate histories,** because more than two years lie between them.
- **A finished cycle is left out** if it has 5 or more days in a row with no label, because a period could be hidden there. How many is reported.

## Main measure

The share of finished cycles whose true length is inside the range the app would have shown on day 1, over all finished cycles, first ones included. The app is told nothing about the person. The 95% interval comes from drawing people, not cycles, 2,000 times.

**How the result will be read:**

| 95% interval | We will say |
|---|---|
| All of it under 80% | The range is too narrow for these people |
| 80% inside it | The result agrees with the promise, as far as this many cycles can tell |
| All of it over 80% | The range is too wide for these people |

With about 90 cycles, the interval will be roughly 8 points either way. So this test can catch a large failure, not a small one.

## Other measures, all secondary

1. Range width, average miss, root mean square error and interval score.
2. First predictions, and those with at least 1 known cycle, apart.
3. The average miss against four simple rules: always 28 days, the last cycle, and the average and median of the last six.
4. The main measure with the cycles that had days missing.
5. The main measure with unfinished cycles that had already gone past the range, counted as outside. Three months of tracking cuts off long cycles, which makes the main measure look better than it should.
6. The main measure when the app is told the age group.
7. People who said they are irregular: the app told "varies a lot" against not told. This speaks to the paper's main claim, but with about 13 people it can only suggest.

Numbers 6 and 7 need columns whose names aren't public. Once access is given, only the column names will be looked at, and written in `outside-columns.txt` before the test runs. If a column doesn't exist, that measure is dropped and the paper says so.

## What will be reported

Every measure above, whichever way it goes. The first complete run is the result. If a fault in the test code is found later, both runs and the reason will be reported.

## Keeping to the data agreement

- Access needs PhysioNet credentialing, human-subjects training and a signed agreement. Shivam applies in his own name.
- The data stays on his own computer, outside this project's folder. It is never put online or shared.
- **No AI service is given the data, a row of it, or a picture of it.** Claude wrote the test beforehand and sees only the totals it prints.
- The test prints totals only, and nothing about groups of fewer than 5 people.

## Changes after this date

None yet. Any change goes here, with the date and the reason.
