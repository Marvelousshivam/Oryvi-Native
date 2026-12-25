# Development log

## The night of 23 to 24 December 2026

Times are Indian time. Only what was really measured.

| Time | What | Result | What changed |
|---|---|---|---|
| 00:00 | Builder tested the evening's build on the Galaxy A51 (Android 17), 47 tests | 46 passed. Maths for 318 logged days: 8.2 ms | |
| 00:08 | Random taps, 1 run | Stopped: a tap opened something outside the app | Buttons that leave the app are now avoided, in all 7 languages |
| 00:08 | Smoothness | Turning the pond 58.0 frames a second, 3.4% stutters. Scrolling 56.9, 5.1% | The pond now rests while scrolling or out of sight. Not yet measured |
| 00:10 | Looked through the pictures | German "Schmierblutung" broke in the wrong place. German and Spanish leaflets ran to a second page | Both changed, to be checked on the next run |
| 00:15 | Imports | Clue and Flo layouts taken from Mensinator's importers, drip's from its column names | Own readers for all three, and zip files. 5 new tests with made-up files. **Not yet tried on a real export** |
| 00:20 | Research paper | First draft in `research/paper.md`, from the results files | |
| 00:23 | Full phone run after the changes | **47 of 47 passed**, random taps included | |
| 00:23 | Smoothness | Turning the pond 58.8 frames a second, 1.7% stutters (aim: under 3%). Scrolling 56.8, 4.9% | The scrolling figure also counted the pauses between swipes. The test now counts only while a finger moves |
| 00:23 | Leaflets | 89 of 98 fit one page (14 pages in 7 languages). The PMOS page needs two in every language, "late" in German and Spanish | |
| 00:12 and 00:26 | Simulation rounds 1 and 2, 7 kinds of made-up people, 200 each per round | Period inside the range: ordinary 89.3% and 87.9%, forgetful 88.9% and 88.9%, drifting 75.2% and 76.2%, disrupted 81.0% and 80.6%, irregular 74.1% and 76.0%, irregular but not saying so 72.3% and 71.9%, birth control 98.8% and 98.8%. Both finished without a crash | Aim is 80%. Drifting and irregular people fall short: looked at in part 2 |
| 00:36 | Full phone run, scrolling measured only while a finger moves, pond drawing ahead of time | **47 of 47 passed.** Turning the pond 59.1 frames a second, 1.7% stutters, worst gap 33 ms. Scrolling 58.4, 1.8%, worst gap 33 ms. Maths 8.2 ms | Both under the 3% aim. The scrolling figure can't be compared directly with the earlier ones, because the way of measuring changed |
| 00:37 | End of part 1 | Simulation round 3 running | |
| 00:45 | Shivam noticed that the phone always showed the same history | He was right: the phone tests used a few fixed, made-up histories, and random taps always began at the welcome screen | Every phone run now meets different people: 2 or more real women from the study data (laptop only, never in the project's public files) and made-up ones of 8 kinds. Checked off the phone: 134 real women read exactly as recorded, 3,000 made-up people without a crash. Run on the phone at 01:01, see below |
| 01:01 | Full phone run | **48 of 48 passed**, with 2 real women and 2 made-up people, then 250 random taps starting as someone with PMOS | |
| 01:05 | Shivam asked why the phone kept looping | Each sync gave every file a new time, so even a change to this log set off the full 9-minute walk again. Laptop rounds 1 to 3 ran, but the phone never reached its own random rounds | Only changed files are synced now. Phone tests skip the walk unless a screen changes, and a new test lives through real women's cycles in the app, period by period. Checked off the phone first: 1,266 real cycle starts, every length right, 1,128 (89%) inside the range |
| 01:10 | First run with real cycles on the phone | 3 of 3 tests passed in 4 min 16 s. 3 real women, 26 periods logged by tapping in the app: every new cycle started correctly, 24 of 26 periods came inside the range given on day 8 | Now part of every night round, with 3 women drawn afresh each time. Too few to say anything about accuracy |
| 01:26 | **Part 2.** New failures in rounds 4 to 8 | None: 5 laptop rounds and 4 phone rounds, all clean | |
| 01:30 | Why drifting and irregular people fall short | In 3 to 4% of cycles the simulation fed the app random "ovulation tests", which misled it. The rest is real: the app followed changes too slowly and trusted doubtful gaps too much | The simulated tests are now mostly realistic, so later rounds can't be compared exactly with rounds 1 to 9 |
| 01:36 | New prediction maths, first part (engine 3) | On fresh simulated people, better in 10 of 11 groups and level in the other. Real women unchanged (89% inside) | Adopted. Another version scored better overall but hurt irregular beginners, so it was dropped |
| 01:41 | Do the chances on the home screen come true? | Real women: said 10, 15, 21, 28 in 100, happened 10, 19, 20, 32 | `research/chances.md`. Too confident for irregular people who skip setup |
| 01:45 | False patterns from random symptoms (people with 8 or more cycles) | 5.9% → 3.2%, while real ones found rose from 88.6% to 91.2% | Looks at 9 cycles instead of 6. A stricter luck test was tried and dropped: it hid too many real patterns |
| 01:50 | Checked against published guidance | Under 8 periods a year counts as irregular for adults. Ours spoke up only below 4 | Changed. `plan.md` has the source |
| 01:56 | Full phone run with the first part | **49 of 49 passed.** Maths 10.8 ms (was 8.2). Pond 1.4% stutters, scrolling 1.8% | |
| 02:00 | Doubtful gaps count for less, instead of all or nothing | Real women with 1 in 5 periods hidden: average miss 2.52 → 2.37 days, range 11.5 → 10.4 | Adopted. Costs 0.2% in score for PMOS when the app isn't told |
| 02:05 | Same 1,400 messy lives, before and after tonight | Forgetful people: miss 2.97 → 2.51 days, range 13.8 → 11.0. Every group's miss is lower or level. Share inside the range moved by less than 1.5 points, mostly down | **Irregular people who skip setup are still only at 71%** |
| 03:00 | **Part 3.** Rounds 10 to 16 | All clean: 7 laptop rounds and 6 phone rounds | |
| 03:02 | Research: 2 issue lists tried, 2 papers read, 4 searches | Ranked in `plan.md`. Mensinator's own list couldn't be opened, only its search summary | |
| 03:09 | Kinder words for cycles that vary, and "How regular are you?" at the start | 3 of 3 phone tests passed | Asking later in life was simulated first and dropped |
| 03:14 | "Show on the calendar" | Phone test passed | |
| 03:19 | "Tell someone" | Phone test passed. It stops before Android's share sheet, so the last step hasn't been tried | |
| 03:24 | Reminder before usual symptoms | First version warned at random (72% to 100% of cycles). Rebuilt on the stricter patterns: 2% to 8% | A real notification hasn't been seen on the phone |
| 03:42 | Full phone run with all four | **54 of 54 passed.** Pond 1.7% stutters, scrolling 2.4%, maths 10.5 ms. 31 real periods logged, 27 inside the range | |
| 04:00 to 05:15 | **Rounds 22 to 24** | Rounds 22 and 23 clean. In round 24 the phone dropped off Wi-Fi during a test at about 04:02. Gradle kept waiting for it, so nothing ran after that | The builder now gives up on a phone test after 15 minutes (25 for the full walk). This only works once its window has been closed and opened again |
| 05:15 | **Part 4.** Can the app be built without the laptop's builder? | No. Android's tools can't be downloaded here or in the laptop's Linux side | Only work that can be checked without a phone was done |
| 05:19 | Portuguese (Brazil), the eighth language | All 721 texts. Core tests: 129 of 129, including that numbers, doses and blanks match the English | **The app hasn't been built or seen on a phone with it.** No Portuguese speaker has read it |
| 05:21 | Every figure in the paper draft compared with the result files | All match. One sentence quoted two sources as if they agreed on how much cycles vary without PMOS (4 to 5 days, and 6 to 7). It now says which is which | References 2 and 4 have full citations. **For the doctor's review:** the PMOS page's "6 to 7 days for people without it" comes from people whose cycles were regular early in life |
| 05:22 | More languages tonight? | Stopped at Portuguese. Seven translations, health pages included, are waiting for someone who speaks them | |
| 06:45 | **Part 5.** Morning check | The builder is still waiting for the phone, so nothing has been built since 03:42. Portuguese and the builder's time limit are in the folder but not built | Shivam needs to restart the builder window |
| 06:49 | Research paper laid out for posting | 7 references, each opened and checked. 3 tables, 2 charts | One slip corrected: predictions after at least 1 cycle come from 148 of the 159 women, because 11 logged only one |

## Totals for the night

- **Simulations on the laptop:** 24 rounds, 33,600 made-up lives, 23.5 million logged days, no failures.
- **Phone rounds:** 14 finished, no failures. 3,500 random taps, and 376 real periods from the study data logged by tapping, 344 of them inside the range.
- **Full walks through every screen:** 46 of 47 passed at midnight, then every one after that, up to 54 of 54 at 03:42.

## After the night (24 December, morning)

| Time | What | Result | Notes |
|---|---|---|---|
| 08:48 | Shivam built the first signed beta | 3 MB, no internet permission, Portuguese inside | |
| 09:09 to 09:19 | The signed beta on the Galaxy A51 (`Test Beta.bat`) | 17 checks passed, 1 failed. No crash or freeze. 53 random taps | Failed: after a full close, the phone showed its app list instead of Oryvi. The record was intact in both later checks. The test now tries to open the app again and says so |
| 09:10 to 09:23 | Review of the paper draft | Right about the year of reference 2, missing intervals, the interval score and the circular PMOS result | Checking it turned up two mistakes of our own. See `research/protocol.md`, addendum 6 |
| 09:26 to 09:36 | The signed beta on the phone, second run | **18 of 18 passed**, 60 random taps, no crash or freeze | The earlier failure didn't come back |
| 09:31 | Second review of the paper | It spotted that two PMOS rows didn't match. Cause: a second generator of made-up people, 5% steadier than the first. Replaced, and Table 2 run again | `research/protocol.md`, addendum 6 |
| 09:37 | An untouched test, planned and frozen | `research/plan-mcphases.md`. The test code gave exactly the known figures on the 159 real women | Needs Shivam to get access, and to post the plan publicly first |
| 09:39 | New logo, option D | Drawn into the app, the leaflets and the README. Version is now 2.0.0-beta2 | Built and tested later that morning, see below |
| 09:44 to 09:51 | Folder made ready for GitHub | Notes in `docs/`, helpers in `tools/`, full report in `research/paper.md` | Private notes and data are kept out by `.gitignore` |
| 10:10 | Shivam built the signed beta2 | 3 MB, no internet permission, all 7 language files inside | First build since the helpers moved to `tools/` |
| 10:11 to 10:21 | The signed beta2 on the Galaxy A51 | **18 of 18 passed**, 60 random taps, no crash or freeze | Installed over beta1. Fingerprint, Drive, recovery key, reminders and the widget still need trying by hand |
| 10:12 to 10:28 | Website | A front page and four reading pages in `website/` | Checked in Chrome's engine only |
| About 10:41 | **First public release, 2.0.0-beta2** | On GitHub as a pre-release. The downloaded app is the same file that was tested | Archived on Zenodo as `10.5281/zenodo.25589421` |
| About 10:51 | oryvi.space pointed at the new website | The addresses are right in public DNS | The HTTPS certificate was still being made at 10:58 |
| 17:10 | Beta 3 started, from the first feedback on Reddit | A long cycle now says how far past the range it is, and the daily chances are one tap away. 132 core tests pass, the frozen files are unchanged | Not built or tried on a phone yet |
| 17:20 | Beta 4 written: report a problem, ask for a feature, look for a new version, choose how early the period reminder comes | 134 core tests pass, texts in all 8 languages | Kept off the laptop until beta 3 has been tested. Not built or tried on a phone yet |
| 17:18 to 17:35 | 680 other starting mixes tried on simulated people | Very small gains. One group went over the limit set beforehand, and the 159 real women did slightly worse | Engine 3 stays. See `research/tuning.md` |
| 17:32 to 17:42 | Engine 3 tested on 1,665 women it had never seen, from two public files (Utah and Marquette) | 87.5% and 89.4% inside the range, and closer than a 6-cycle average in both. A new mix was tried and not used | See `research/results-new-women.md`. The files aren't in the repository |
| 18:09 to 18:23 | First build of beta 3 on the laptop failed, then passed | One import was missing in `HomeScreen.kt`. Fixed | Not tried on a phone yet |
| 18:29 to 18:40 | Signed beta 3 made, on the second try | The builder and `Make Beta` had used the same files at once. `Make Beta` now waits its turn | |
| 18:41 to 18:53 | The signed beta 3 on the Galaxy A51 | **18 of 18 passed**, 60 random taps, no crash or freeze | Installed over beta2. The new home screen texts still need the full walk on the phone |

### 25 December 2026

| Time | What | Result | Not done, or careful |
|---|---|---|---|
| 00:00 to 01:02 | Beta 3's full walk on the Galaxy A51, twice | **52 of 52 passed** both times. The three new home screens were looked at in pictures | |
| 00:16 to 00:50 | Random-tap rounds got stuck | The test library scrolls forever when something can't be shown in full, and the stuck run kept its log open. Both fixed in the tests, not in the app | Had also held up a round for 3.6 hours the night before |
| 00:50 to 07:03 | Night rounds | 47 of 47 simulation rounds passed, 46 of 47 random-tap rounds | One round stopped at Android's own question about notifications |
| About 02:15 | A sharper start for people who say "Pretty regular", planned first, then tested | Passed all five marks | Not in the app. See `research/results-pretty-regular.md` |
| About 09:40 | **Beta 3 released** | The public download is the same file that was tested | |
| 10:28 to 10:38 | Beta 4's first walk on the phone | 52 of 54 passed. Both failures were taps that landed on the floating bar, so the tests were wrong | |
| 10:40 to 10:47 | Pictures of the new report screen showed two real faults | The question was cut in half, and Cancel and Share were half behind the keyboard. Both fixed, 2 of 2 pass | The full walk should run again after this change |
| 11:00 to 11:05 | One "Send feedback" instead of two screens, and the import from Clue, Flo and drip offered during setup | Shivam found the old screens pointless and didn't know the import existed | Real files from those apps still haven't been tried |
| 11:20 to 11:42 | Settings rebuilt as lily pads, with the ring of days, bead switches and one kind of sheet for every form. Feedback goes to support@update.oryvi.space | 12 of 12 tests on the phone, 46 pictures, light, dark and at 200% text | The full walk runs tonight. No real mail has been sent to the address yet |
| 11:53 | Shivam tried "Send feedback": Gmail opened an empty mail | The message now travels inside the email link, with a test for every kind of character | Needs trying again in Gmail |
| 13:15 to 14:11 | Beta 5: five widgets, a new look for Patterns and the health pages | First walk 55 of 58. Two failures were the tests' own, one passed when run again without a change. Pictures showed five small faults, all fixed: 11 of 11 after | Widgets haven't been placed on a real home screen yet |
| 14:21 to 14:35 | Beta 4's full walk on the Galaxy A51, by day | **58 of 58 passed**, random taps and made-up people included. Settings looked at in pictures in all 8 languages, in the dark, on its side and in large text | The Hindi test first looked for Health Connect where it was before Settings changed. The test was wrong, not the app |
| 15:21 to 15:36 | Beta 5's full walk on the Galaxy A51 | **61 of 61 passed**. A picture of a made-up person who forgot a period showed her 111-day gap squashing every other cycle into a line. Fixed, with a test | |
| 15:42 to 15:50 | The fix for forgotten periods | 11 of 11 tests around it passed, and the release version builds | |
| 16:00 to 16:20 | Looked for better data for engine 4 | Leads written down: BIMORA at ICPSR, summary tables from the Apple Women's Health Study. A range that corrects itself after each miss was tried on the saved predictions: about a day narrower, right 4 to 5 points less often, no clear gain | While searching, a summary of the mcPHASES paper was seen (192 cycles, and the average length of each phase). Engine 3 was already frozen, and those figures won't be used to build engine 4 |
