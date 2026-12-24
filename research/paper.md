# Honest ranges: an offline period predictor tested on simulated people and 159 real women

Shivam Raj, independent researcher · Dec 24, 2026

*Technical report. Not peer reviewed.*

> **One gap is left**, in square brackets under Statements: the author's own check.
>
> The files behind each number are listed in [paper-sources.md](paper-sources.md).

## Abstract

**Background.** Period trackers usually show one date, which hides how much cycles vary. This matters most for people with polyendocrine metabolic ovarian syndrome (PMOS, called PCOS until May 2026). We built a predictor that runs entirely on a phone and gives a range meant to hold the true day 80% of the time.

**Methods.** We tested it on 6,000 simulated people (78,000 cycles) in typical, irregular and PMOS groups, built from published statistics. We also tested it on 1,649 real cycles from 159 women in a public dataset. The main question, fixed in advance, was how often the range held the true length for people with PMOS after 1 or 2 logged cycles, with and without telling the app about PMOS.

**Results.** In simulation, the range held 66.7% of the time (95% interval 65.2 to 68.1) when the app wasn’t told about PMOS, and 82.1% (80.9 to 83.2) when it was. In further simulations the gain held where cycles varied as much as published or more, but where they were milder, telling the app made ranges too wide. On its first contact with the real data, the method held 91% (90 to 92), wider than it needed to be. After two revisions it held 89% (87 to 90), but that is no longer an untouched test. Its middle date missed by 2.11 days on average, against 2.19 for a plain average of the last six cycles.

**Conclusions.** In simulation, asking one question about PMOS brought early ranges close to their promise. On real, mostly regular cycles, the predicted date is only 0.08 days better than a plain average. What the method adds is a statement of uncertainty that errs on the wide side. Nothing here shows how it performs for real people with PMOS.

## Introduction

No single date can be right for everyone, because cycles vary between people and within one person. In a study of 165,668 cycles, half ran from 26 to 30 days, and the 5th to 95th percentiles were 22 and 38 days \[1\].

PMOS is the name an international consensus gave to polycystic ovary syndrome in May 2026 \[7\]. People with it have longer cycles that swing more. Their within-person standard deviation is about 8 to 11 days before age 50 \[2\]. For people without it, the same study gives 4 to 5 days in one analysis \[1\]. A later one, limited to those whose cycles were regular early in life, gives 6 to 7 before age 45 \[2\].

How a prediction is shown matters too. In a 2026 interview study, users read their bodies and moods through an app’s predictions, even when logging errors could make those predictions wrong \[3\]. Users outside typical patterns reported feeling isolated.

We asked three questions:

1. Does a range hold the true day as often as it says?
2. Does telling the app about PMOS help?
3. How does the method compare with rules anyone could work out by hand?

## Methods

### The predictor

The method starts from published averages and moves towards a person’s own cycles as they log. A cycle’s length is the number of days from one period’s first day to the next.

The starting mean m comes from the person’s age group, their own stated usual length, or PMOS averages \[2\] if they report a diagnosis. Its variance is v. As lengths are logged, with extremes pulled in and older cycles counting less, the spread and the person’s average become:

```math
\sigma^2 = \frac{\nu_0 s_0^2 + \sum_i w_i (x_i - \bar{x})^2}{\nu_0 + n_w - 1}
```

```math
\mu = P\left(\frac{m}{v} + \frac{n_w\bar{x}}{\sigma^2}\right)
```

```math
P = \left(\frac{1}{v} + \frac{n_w}{\sigma^2}\right)^{-1}
```

Here n\_w is the sum of the weights w. The next length follows a Student-t curve centred on μ with squared width σ² + P. This gives a chance for each whole day from 15 to 90. The range shown runs from the 10% day to the 90% day.

**Kinds of person.** One starting spread can’t suit both a very steady and a very irregular person. The method therefore holds three kinds at once: steady (s₀ = 1.3), ordinary (2.8) and irregular (8). Each is held twice, once with a usual length that stays put and once with one that is changing. The six are weighed by how well each would have predicted the last 24 cycles. People who report PMOS, or cycles that vary a lot, get wider starting spreads.

**Forgotten periods.** A long gap g may be two cycles with a forgotten period between them. The method compares two explanations, where p is the person’s current distribution of lengths:

```math
\text{one cycle: } 0.95\,p(g)
```

```math
\text{two cycles: } 0.05 \sum_{a} p(a)\,p(g - a)
```

A doubtful gap counts for less. When two cycles are the better explanation, the gap is left out. The 5% starting guess is our assumption.

**Fertile days** are estimated by combining the length distribution with published luteal phase lengths \[4\]. Everything runs on the phone, and the app has no internet permission. Appendix A gives every constant.

### Simulated people

Each group had 2,000 people with 13 cycles each. Typical cycles were fitted to the percentiles, means, within-person spreads, and shares of short and long cycles in reference 1. Irregular and PMOS cycles used the means and within-person spreads in reference 2. That paper gives no percentiles, so the shape of their spread is our assumption. The cycles we made swing slightly more within a person than published: 9.8 days against 9.4 for PMOS, and 8.7 against 8.2 for irregular.

Tuning and each evaluation used different random people. A second, messier simulation lived through two years of logging one day at a time, with forgotten periods, missed first days, stray spotting and false signs.

### Real cycles

The real data come from a randomised comparison of two internet-supported methods of natural family planning \[5\]. The file has 1,665 rows from 159 women. We removed 16 rows entered twice, which left 1,649 cycles. The median woman had 12 cycles (range 1 to 45). Lengths averaged 29.3 days (SD 3.9). Of the women, 152 were classed as having regular cycles, and the youngest whose age was recorded was 21.

Eleven women had only one cycle. The other 148 gave 1,490 predictions made after at least one logged cycle, and all results on real cycles use these unless stated. No age was recorded for 21 women. For them the method starts from its average for all ages, as the app does when someone skips the question.

### Measures

On the first day of each cycle, the method predicted that cycle’s length from earlier cycles only. We measured:

- **Inside the range:** the share of true lengths inside it (aim 80%).
- **Width:** the number of days in the range, counting both ends.
- **Average miss:** the mean absolute error of the middle date, in days.
- **RMSE:** the root mean square error of the middle date. It punishes large misses more, so it is always at least as big as the average miss.
- **Interval score:** the last day minus the first, plus 10 points for each day the true length falls outside. Lower is better. It rewards narrow ranges and punishes misses.

We compared the middle date with four simple rules: always 28 days, the last cycle, and the average and the median of the last six. The 95% intervals come from resampling people, not cycles.

### Planned and exploratory parts

The simulated study was planned before its evaluation data were made. The real-data test was planned after the simulated results were known, but before any prediction was run on the real data.

The method then changed twice. Version 2 followed from the first real result. Version 3 followed from weak spots in the messy simulation. Both were tuned on simulated people only. Results below are for version 3 unless stated. The analyses of ovulation, hidden periods, daily chances and symptoms are exploratory.

Critical reviews of earlier drafts asked for three more checks: whether the PMOS result is circular, why ranges are too wide for regular women, and fuller reporting. We wrote down what we would run before running it. These are exploratory too. Along the way we found and fixed three mistakes in the drafts. Average misses for the real women had covered only each woman’s first 12 cycles. The gain from handling forgotten periods had been credited to the wrong step. And the people behind Table 2 were first made by a separate generator whose cycles swung 5% less than those in Table 1. They now come from the same one, and Table 2 was run again.

## Results

### Simulated people

Telling the app about PMOS raised the share of true lengths inside the range from 66.7% to 82.1% after 1 or 2 logged cycles (Figure 1).

![Line chart. Told about PMOS, the range held 82, 82, 81 and 81% as cycles were logged. Not told, 68, 67, 72 and 75%. The aim is 80%.](figures/ranges-pmos.png)

**Figure 1.** Simulated people with PMOS, 2,000 people with 13 cycles each. The app also knew the age group.

The price is width: 23.7 days on average instead of 14.7. The interval score, which weighs both, still improved. The same holds for irregular cycles without PMOS when the person says their cycles vary a lot (Table 1). For typical people the range is wider than it needs to be.

**Table 1.** Simulated people, 2,000 per group. The app always knew the age group. Brackets are 95% intervals. The last three columns cover all 24,000 predictions per row made after at least 1 logged cycle.

| Group | App also told | Inside, after 1 or 2 cycles | Inside, after 1 or more | Width, days | Interval score |
| --- | --- | --- | --- | --- | --- |
| Typical | nothing | 86% (85 to 87) | 85.2% (84.7 to 85.6) | 10.7 | 18.1 (17.6 to 18.6) |
| Irregular | nothing | 71% (70 to 73) | 74.8% (74.3 to 75.3) | 15.5 | 34.8 (34.0 to 35.6) |
| Irregular | varies a lot | 83% (82 to 84) | 80.5% (80.0 to 81.0) | 18.4 | 33.7 (33.0 to 34.4) |
| PMOS | nothing | 67% (65 to 68) | 72.9% (72.3 to 73.5) | 16.4 | 39.3 (38.4 to 40.2) |
| PMOS | PMOS | 82% (81 to 83) | 81.1% (80.5 to 81.7) | 21.5 | 37.1 (36.4 to 37.9) |

### If the published PMOS averages are wrong

The simulated people with PMOS follow the same averages the method starts from, so the result above is partly circular. We therefore built seven more groups with the same generator, each breaking those averages in one way (Table 2).

In every group, telling the app raised the share inside the range, to between 76% and 95%. But it wasn’t always worth it. Where cycles were milder than published, the wider range bought nothing: the interval score didn’t improve. Where they were no different from anyone else’s, the range became far too wide and the score got clearly worse. It was also slow to recover: after 6 to 12 logged cycles the ranges in these two groups still held 86% and 93%.

**Table 2.** Simulated, after 1 or 2 logged cycles, 2,000 people per row. Exploratory.

| PMOS cycles are | Inside, not told | Inside, told | Width, not told / told | Interval score, not told / told |
| --- | --- | --- | --- | --- |
| As in Table 1, new people | 67% (66 to 69) | 82% (81 to 84) | 14.4 / 23.7 | 41.5 / 37.0 |
| 3 days longer, 1.3 times the spread | 61% (59 to 62) | 77% (76 to 79) | 15.8 / 24.0 | 56.0 / 46.6 |
| Free of unusually long or short cycles | 60% (58 to 61) | 76% (75 to 77) | 15.9 / 23.8 | 44.5 / 38.9 |
| Twice as often unusual | 65% (64 to 67) | 82% (80 to 83) | 15.0 / 23.9 | 45.3 / 37.2 |
| Similar from one cycle to the next | 69% (68 to 70) | 83% (82 to 84) | 14.4 / 23.6 | 41.5 / 37.6 |
| Twice as different between people | 63% (61 to 64) | 76% (75 to 78) | 15.7 / 23.7 | 45.3 / 40.1 |
| **3 days shorter, 0.7 times the spread** | 75% (74 to 76) | 86% (85 to 88) | 13.6 / 23.3 | **29.3 / 29.5** |
| **Like everyone else’s** | 86% (85 to 87) | 95% (94 to 95) | 11.5 / 23.0 | **18.4 / 24.5** |

### The predicted date

The predicted date beat every simple rule in all three groups (Table 3). The simulated people were built from the same studies the method starts from, which favours it.

**Table 3.** Average miss (mean absolute error) of the predicted date, in days, after at least 1 logged cycle. Simulated. The app knew about PMOS in the PMOS group. Brackets are 95% intervals.

| Rule | Typical | Irregular | PMOS |
| --- | --- | --- | --- |
| Always 28 days | 3.50 (3.43 to 3.59) | 6.82 (6.70 to 6.94) | 7.88 (7.72 to 8.03) |
| Last cycle | 4.33 (4.21 to 4.46) | 8.45 (8.28 to 8.63) | 9.54 (9.35 to 9.74) |
| Average of last 6 | 3.52 (3.43 to 3.63) | 6.88 (6.74 to 7.02) | 7.66 (7.51 to 7.81) |
| Median of last 6 | 3.29 (3.20 to 3.38) | 6.56 (6.42 to 6.69) | 7.35 (7.20 to 7.50) |
| **This method** | **3.13 (3.05 to 3.22)** | **6.11 (5.99 to 6.23)** | **6.90 (6.78 to 7.03)** |

### Messier simulated lives

When logs are messy, very irregular people and people whose cycles keep sliding still get ranges that are too narrow (Table 4). This run covered 21,000 simulated lives and 14.7 million logged days. The app’s own code finished it without a crash or a contradiction. Appendix B describes each kind of person.

**Table 4.** Predictions made on day 8 of a cycle. Simulated, 3,000 lives per row, in 15 rounds. Brackets are 95% intervals from the differences between rounds.

| Kind of person | Inside the range (aim 80%) | Average miss, days | Width, days |
| --- | --- | --- | --- |
| Ordinary | 90.0% (89.6 to 90.4) | 2.26 (2.14 to 2.39) | 9.7 (9.3 to 10.0) |
| Forgets one period in 5 | 89.2% (88.7 to 89.8) | 2.70 (2.59 to 2.82) | 11.5 (11.2 to 11.8) |
| One cycle in 8 runs weeks over | 82.7% (82.3 to 83.2) | 4.27 (4.17 to 4.36) | 12.7 (12.4 to 13.0) |
| Length sliding by up to a day every cycle | 78.0% (77.6 to 78.5) | 3.25 (3.17 to 3.33) | 10.5 (10.3 to 10.7) |
| Very irregular, told the app | 75.4% (74.7 to 76.2) | 5.96 (5.89 to 6.03) | 19.1 (18.9 to 19.4) |
| Very irregular, didn’t tell the app | 73.1% (72.4 to 73.7) | 6.02 (5.96 to 6.09) | 18.5 (18.3 to 18.7) |
| On hormonal birth control | 97.4% (97.3 to 97.5) | 0.80 (0.78 to 0.81) | 6.3 (6.2 to 6.4) |

### Real cycles

On real cycles the range holds more often than it promises, and the date barely beats a plain average (Table 5). Compared prediction by prediction, the method’s average miss was 0.08 days smaller than the plain average’s (95% interval 0.04 to 0.12). That is consistent, but too small for anyone to notice.

**Table 5.** Real women, 1,490 predictions after at least 1 logged cycle. Brackets are 95% intervals. Version 1 was rerun with a separate copy of its code, which first had to reproduce its recorded results.

|  | Inside the range (aim 80%) | Width, days | Average miss, days | RMSE, days | Interval score |
| --- | --- | --- | --- | --- | --- |
| Version 1, untouched test | 91% (90 to 92) | 9.5 (9.1 to 9.9) | 2.12 (1.91 to 2.36) | 3.07 (2.75 to 3.41) | 10.9 (10.0 to 11.9) |
| Version 2, changed after seeing that | 89% (87 to 90) | 8.9 (8.3 to 9.4) | 2.11 (1.91 to 2.34) | 3.05 (2.73 to 3.38) | 10.6 (9.6 to 11.6) |
| **Version 3, current** | **89% (87 to 90)** | **8.8 (8.2 to 9.4)** | **2.11 (1.91 to 2.34)** | **3.05 (2.74 to 3.39)** | **10.6 (9.6 to 11.6)** |
| Average of last 6 |  |  | 2.19 (1.97 to 2.43) | 3.19 (2.87 to 3.53) |  |
| Median of last 6 |  |  | 2.23 (2.01 to 2.47) | 3.26 (2.93 to 3.62) |  |
| Last cycle |  |  | 2.79 (2.52 to 3.09) | 4.01 (3.60 to 4.42) |  |
| Always 28 days |  |  | 2.83 (2.52 to 3.17) | 4.07 (3.58 to 4.57) |  |

**Why the range is too wide.** A little over half of the extra comes from whole days. The app can’t show a third of a day, so a range that runs from the 10% day to the 90% day always holds a little more than 80%. Added up, the method itself gave the days it showed a chance of 84.8% on average. The true length fell inside 88.8% of the time. The remaining 4 points are caution, most likely because the starting spreads were tuned on simulated people who vary more than these women did. It shows most in wide ranges. Ranges of 6 days or fewer held 87%, as the method expected, while ranges of 15 days or more held 93% against an expected 82%.

On the first day of a cycle, the range of possible fertile days held the measured ovulation day in 98% of cycles (97 to 99). It was 15.8 days wide. A common calendar rule, a 7-day window counted back 14 days from the expected period, held it in 61% (56 to 65). A range this wide is honest, but it can’t be used to prevent pregnancy.

### When periods are forgotten

Judging a long gap by the person’s own spread of lengths made predictions sturdier. We hid 1 in 5 of the real women’s periods at random, as if they had forgotten to log them, and repeated this 20 times. The first version’s rule asked only whether a gap was near twice the average. Against that rule, the average miss fell from 2.37 to 2.20 days and the width from 10.9 to 9.5 days, with 90% inside in both. Counting doubtful gaps for less, instead of keeping or dropping them whole, added nothing measurable here.

In simulated people who forgot 1 period in 20, the method recognised 91% of merged cycles for typical people and 74% for people who had reported PMOS. It wrongly doubted 1.6% and 3.9% of their real cycles.

### When ovulation is known

Knowing the ovulation day helped more than any change to the method. In 1,357 real cycles, looking ahead from the day after ovulation, it cut the average miss from 2.04 to 1.38 days. The width fell from 8.6 to 5.4 days, with 89% inside. These women used a hormone monitor or checked mucus every day, so home tests may do worse. One setting was chosen on this same data.

### Do the daily chances come true?

The app gives its most likely day a chance, such as “20 in 100”. For the real women, those chances were close to what happened. For simulated irregular people who had told the app nothing, they were too high (Figure 2).

![Line chart. For real women the stated chances of 10, 15, 21 and 28 in 100 came true 10, 19, 20 and 32 times. For simulated irregular people who had not said so, a stated 28 came true 18 times.](figures/daily-chances.png)

**Figure 2.** 1,417 of the 1,490 predictions for real women, and 24,000 for simulated irregular people, after at least 1 logged cycle. The other 73 fell in groups of under 100 predictions, which are left out.

### Symptoms and reminders

Loose pattern matching raises false alarms. We gave simulated people symptoms on random days, with no link to their cycle:

- A first version of a “your usual symptoms may be coming” reminder would have fired in 72% to 100% of cycles.
- A stricter version, which needs the symptom in the week before a period in at least three cycles, fired in 2% to 8%.
- Looking back over nine cycles instead of six cut false patterns from 5.9% to 3.2%, for people with 8 or more cycles. It also found more real ones, 91.2% instead of 88.6%.

Timing matters as well. On the real women’s bleeding records, a reminder set for two days before the predicted date came before only 73% of periods. One sent the day before the range opens came before 96%, a median of 4 days ahead. That second reminder was designed after seeing the first one on this data.

## Discussion

The clearest result is about what to ask, not how to calculate. In simulation, one question about PMOS moved early ranges from holding two cycles in three to holding four in five. Asking how much cycles vary did the same for irregular people. An app that skips these questions gives false confidence to the people who most need honest numbers.

That result needs care, because the simulated people were built from the averages the method starts from. It shows that the method does what it was designed to do, not that it helps real people. Table 2 loosens this a little: the gain survives if real PMOS cycles are wilder, more skewed or more clustered than published. It doesn’t survive if they are mild. Someone with PMOS and fairly regular cycles would get a range that is needlessly wide.

Appendix A shows why the method is slow to notice. For most people it holds steady, ordinary and irregular kinds at once, and can shift its belief from one to another. For people who report PMOS it holds a single kind, with a starting spread of 7.5 days, so there is no steadier kind to shift to. Adding one is the clearest improvement to try next.

The predicted date itself barely beats a plain average on real, regular cycles. We think this is worth saying plainly, because apps are often sold on accuracy. Others have met the same limit. On 186,106 app users, the RMSE for the next cycle was 7.50 days for a plain average, 7.40 for the best neural network and 7.38 for a model that allows for forgotten logs \[6\]. Our RMSE on real women, 3.05 days against 3.19 for a plain average, can’t be compared with those figures. A plain average also did far better here than there, so the difference lies in the people and their logs, not in the method. Without a sign from the body, regular cycles leave little to improve.

Two design choices follow from these results:

- **Show a range and the chance for each day,** not one date.
- **Don’t call people late when their cycles vary.** The app says “a longer cycle this time” to people with PMOS, people in perimenopause, under-18s and anyone who reports that their cycles vary a lot. We haven’t yet tested how people respond to this.

The ranges are not yet as honest as the title hopes, in both directions. For the regular women in our real data they are too wide, 89% inside when they promise 80%. We accept part of that on purpose: a range that is a day too wide costs less than a period that arrives unannounced. But a promise of 80% should mean 80%, and the app could state the chance it really gives. For very irregular people the ranges are too narrow, at 73% to 75% in the messier simulation. That is the more harmful direction, and it is not solved.

## Limits

- **There are no known real people with PMOS in the data, nobody known to be under 21, and few irregular cycles.** The main result is simulated.
- **The current version has never met untouched real data.** Versions 2 and 3 came after we had seen how version 1 did on these women. The size of a person’s luteal variation, used when ovulation is known, was also chosen on them.
- The shape of the spread in PMOS cycles is an assumption, because the source gives only means and standard deviations. Table 2 tests some other shapes, not all.
- The simulated people come from the same studies the method starts from. This flatters it against the simple rules.
- In the main simulation, each person’s cycles are independent of each other. Real ones may drift or cluster.
- Both source studies of cycle length come from one cohort in the United States.
- The real women were tracking fertility closely, so their logs are probably more complete than most.
- The app also reads waking temperatures. That part has only been checked on made-up readings, so we report no results for it.
- No user has yet been studied using the app.

The next step is an untouched test of the current version. We have frozen version 3 and written a plan for testing it on the mcPHASES dataset, before having access to the data: [github.com/Marvelousshivam/Oryvi-Native, research/plan-mcphases.md](https://github.com/Marvelousshivam/Oryvi-Native/blob/engine-3/research/plan-mcphases.md). It covers 42 young adults in Canada, 13 of whom reported irregular cycles, followed for about three months at a time \[8, 9\]. That is too short to test learning over many cycles, but it tests early ranges on people the method has never met. After that comes a study with volunteers who have PMOS, with ethics approval and a plan registered beforehand.

## Statements

**Author.** Shivam Raj, independent researcher.

**Funding.** No external funding.

**Use of AI.** Claude, an AI system made by Anthropic, wrote the app, the study code and this draft, and ran the analyses. \[To be confirmed by the author before posting: the author checked the code, the numbers and the references, and takes responsibility for the paper.\] No outside statistician or clinician has reviewed it.

**Ethics.** This work used only simulated data and a public, anonymised dataset \[5\]. No new data were collected from people, and no ethics review was sought.

**Competing interests.** The author makes the app that was tested.

**Data and code.** The study code, the plan with its dated additions, and the full result tables are released under GPL-3.0 with the app at [github.com/Marvelousshivam/Oryvi-Native](https://github.com/Marvelousshivam/Oryvi-Native/tree/engine-3). The version described here is tagged engine-3. The simulated data can be remade from the code. The real dataset is available from its publisher \[5\]. Its licence, CC BY-NC-ND 4.0, doesn’t allow sharing changed copies, so ours isn’t included.

## References

1. Li H, Gibson EA, Jukic AMZ, et al. Menstrual cycle length variation by demographic characteristics from the Apple Women’s Health Study. *npj Digital Medicine* 2023;6:100. [doi:10.1038/s41746-023-00848-1](https://doi.org/10.1038/s41746-023-00848-1)
2. Mortimer R, Asokan G, Baird DD, et al. Variability of menstrual cycles by age, polycystic ovary syndrome, and early-life cycle irregularity in the Apple Women’s Health Study. *Am J Obstet Gynecol* 2026;234(4):1042-1069. [doi:10.1016/j.ajog.2025.11.031](https://doi.org/10.1016/j.ajog.2025.11.031)
3. Zhou W, Karaturhan P, Weilenmann A, Zhu J. “It became a self-fulfilling prophecy”: How lived experiences are entangled with AI predictions in menstrual cycle tracking apps. Proceedings of the 2026 Designing Interactive Systems Conference (DIS ‘26), 2176-2192. doi:10.1145/3800645.3812954. Preprint: [arXiv:2605.13261](https://arxiv.org/abs/2605.13261)
4. Bull JR, Rowland SP, Berglund Scherwitzl E, Scherwitzl R, Gemzell Danielsson K, Harper J. Real-world menstrual cycle characteristics of more than 600,000 menstrual cycles. *npj Digital Medicine* 2019;2:83. [doi:10.1038/s41746-019-0152-7](https://doi.org/10.1038/s41746-019-0152-7)
5. Fehring RJ. Menstrual Cycle Data. Randomized Comparison of Two Internet-Supported Methods of Natural Family Planning, 7. Marquette University, 2012. [epublications.marquette.edu/data\_nfp/7](https://epublications.marquette.edu/data_nfp/7)
6. Li K, Urteaga I, Shea A, Vitzthum VJ, Wiggins CH, Elhadad N. A predictive model for next cycle start date that accounts for adherence in menstrual self-tracking. *J Am Med Inform Assoc* 2021;29(1):3-11. [doi:10.1093/jamia/ocab182](https://doi.org/10.1093/jamia/ocab182)
7. Teede HJ, Khomami MB, Morman R, et al.; Global Name Change Consortium. Polyendocrine metabolic ovarian syndrome, the new name for polycystic ovary syndrome: a multistep global consensus process. *Lancet* 2026;407(10545):2329-2339. [doi:10.1016/S0140-6736(26)00717-8](https://pubmed.ncbi.nlm.nih.gov/42119588/)
8. Lin G, Li JY, Kalani K, Truong KN, Mariakakis A. A longitudinal dataset of physiological, hormonal, metabolic, and self-reported menstrual health data. *Scientific Data* 2026;13:411. [doi:10.1038/s41597-026-06805-3](https://doi.org/10.1038/s41597-026-06805-3)
9. Lin G, Li JY, Kalani K, Truong KN, Mariakakis A. mcPHASES: a dataset of physiological, hormonal, and self-reported events and symptoms for menstrual health tracking with wearables (version 1.0.1). PhysioNet, 2026. [doi:10.13026/ccxq-br61](https://doi.org/10.13026/ccxq-br61)

## Appendix A: the predictor in full

**Lengths.** Whole days from 15 to 90. A gap over 90 days is treated as a forgotten period and left out.

**Starting mean, in days.** Without PMOS, from reference 4, except under 18, which is our own estimate. With PMOS, from reference 2.

| Age group | No PMOS reported | PMOS reported |
| --- | --- | --- |
| Under 18 | 32.0 | 36.4 |
| 18 to 24 | 30.3 | 35.7 |
| 25 to 34 | 29.5 | 33.8 |
| 35 to 44 | 28.0 | 32.1 |
| 45 or over | 27.4 | 31.1 |
| Not told | 29.3 | 32.9 |

The variance v of the starting mean is τ², from the next table. If the person states a usual length u, it is taken to have a standard deviation of 3 days and is combined with the mean m₀ above:

```math
v = \left(\frac{1}{\tau^2} + \frac{1}{3^2}\right)^{-1}
```

```math
m = v\left(\frac{m_0}{\tau^2} + \frac{u}{3^2}\right)
```

Otherwise m is m₀.

**Kinds of person.** Each kind has a share, a spread between people τ, a starting spread within a person s₀, a strength ν₀ in cycles, and a fading rate k. A cycle counts k times as much as the one after it.

| Who | Share | τ | s₀ | ν₀ | k |
| --- | --- | --- | --- | --- | --- |
| Anyone: steady | 35% | 3 | 1.3 | 6 | 0.93 (60%) or 0.5 (40%) |
| Anyone: ordinary | 36% | 3 | 2.8 | 6 | 0.93 (60%) or 0.5 (40%) |
| Anyone: irregular | 29% | 5 | 8 | 6 | 0.93 (60%) or 0.5 (40%) |
| Says cycles vary a lot | 20% | 4 | 3 | 6 | 0.93 |
| Says cycles vary a lot | 40% | 5 | 6 | 6 | 0.93 |
| Says cycles vary a lot | 40% | 5 | 10 | 6 | 0.93 |
| Reports PMOS | 100% | 4 | 7.5 | 4 | 0.93 |

**Learning.** Only the last 24 counted cycles are used. With no cycles, the curve has centre m, squared width s₀² + v and ν₀ degrees of freedom. From three cycles on, each length is pulled in for the mean, but not for the spread, to within this distance of the median:

```math
2.5\sqrt{\frac{\nu_0 s_0^2 + N\,(1.4826\,\mathrm{MAD})^2}{\nu_0 + N}}
```

Here N is the plain number of cycles and MAD is the median distance from the median. The curve then has ν₀ + max(n\_w, 1) − 1 degrees of freedom, where n\_w is the sum of the weights, as in Methods.

**Weighing the kinds.** Each kind’s weight is its share times how well it predicted the cycles so far:

```math
W_k \propto \pi_k \prod_i \left(p_{k,i}(x_i) + 10^{-4}\right)^{t_i}
```

The small constant keeps one odd cycle from ruling a kind out. The trust t is 1 minus the chance that the gap is two cycles, and it also multiplies the cycle’s weight in the mean and spread.

**Forgotten periods.** The chance of two cycles is worked out only for gaps of at least 1.4 times the current centre. If it is over 50%, the gap is left out.

**What is shown.** The range runs from the first day by which 10% of the chance has passed to the first day by which 90% has. The middle date is the 50% day. During a cycle, only the days that are still possible count.

**Fertile days.** The luteal phase is taken as normal with an SD of 2.3 days, limited to 5 to 20 days. Reference 4 reports 2.2 to 2.4 days for cycles of up to 35 days, and 2.4 overall. Its mean is 8.0 days for cycles under 21 days, 11.0 for 21 to 24, 12.4 for 25 to 30 and 12.9 for longer ones, from reference 4. Combined with the chances for each length, this gives a chance for each ovulation day. The range shown starts five days before the 10% ovulation day and ends on the 90% ovulation day. The app hides it when it is wider than 18 days.

**When ovulation is known** on day o, with a possible error of e days, the chance of each length L is multiplied by:

```math
d + (1 - d)\exp\!\left(-\frac{(L - o - \ell(L) - \delta)^2}{2\,(2^2 + e^2)}\right)
```

The 2 in the formula is how much one person’s own luteal phase varies, in days. It is smaller than the 2.3 above, which also covers differences between people, and it was chosen on the real women’s data. Here ℓ is the mean luteal phase for that length and δ is how much longer than average this person’s luteal phases have been. For an ovulation test, e is 0.5 and the allowance for a false sign d is 0.004, or 0.02 with PMOS.

## Appendix B: the messier simulated lives

Each life lasts 700 days, and the app is asked for its state on every one of them. Table 4 uses what it said on day 8 of each cycle. In this run some first days go unlogged, and bleeding lasts 2 to 7 days. By day 8 the period is over and the app has settled on when it began.

**Table 6.** How each kind of person was made.

| Kind of person | Usual length across people, mean and SD | Spread within a person, SD | Never logged | Also |
| --- | --- | --- | --- | --- |
| Ordinary | 29.3, 3.7 | median 1.9 days, limited to 0.5 to 8 | 1 period in 20, 1 bleeding day in 8 |  |
| Forgets one period in 5 | as ordinary | as ordinary | 1 period in 5, 1 bleeding day in 3 |  |
| Runs weeks over | as ordinary | as ordinary | as ordinary | 1 cycle in 8 is 7 to 27 days longer |
| Sliding length | as ordinary | as ordinary | as ordinary | the usual length moves by a fixed amount each cycle, up to 1 day either way |
| Very irregular, told or not | 29.3, 6.0 | 5 to 10 days | as ordinary | told: “varies a lot” is chosen at setup |
| On hormonal birth control | 28 | 0.7 days | as ordinary | the app is told |

Half the people stated a usual length at setup, with an error of 3 days (SD). A quarter logged temperatures and ovulation tests with a few wrong results, and an eighth logged random ones. Now and then someone changed a setting by mistake and later changed it back.
