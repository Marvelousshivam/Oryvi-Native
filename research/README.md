# Oryvi study

There are two parts. **The main study uses simulated people**, and anything written from it must say so in the title or abstract. A second, smaller test uses real, anonymous cycles from Marquette University.

| File | What it is |
|---|---|
| `protocol.md` | The plan, written before the results |
| `population.py` | Makes the simulated people. Run it alone to see how they compare with the published figures |
| `tuning.md` | How the app's starting widths were chosen, on separate people |
| `analyse.py`, `chart.py` | Make `results.md` and the figure |
| `results.md` | Results on simulated people |
| `results-real.md` | Results on real cycles |
| `real_ovulation.py`, `ovulation.md` | How much a known ovulation day helps |
| `real.py`, `real_check.py` | Prepare the real cycles, and check ovulation days |
| `real/` | The Marquette data. Not in git: its licence doesn't allow sharing changed copies |
| `chances.py`, `chances.md` | Whether the daily chances on the home screen come true |
| `forgetful.py` | The same simulated people, forgetting to log some periods |
| `first-run/`, `engine-2/` | Results from earlier versions of the maths |
| `paper.md`, `paper-sources.md`, `figures/` | The report, and the file behind each number |
| `plan-new-real-data.md`, `results-new-women.md` | Engine 3 on 1,665 women it had never seen: the plan and the results |
| `new_women.py`, `report_new_women.py` | Prepare and score those two files. The files themselves stay outside the repository |
| `plan-mcphases.md`, `frozen-v3.txt`, `outside-columns.txt` | The next test: its plan, the frozen version, and column names to fill in |
| `sensitivity.py`, `why_wide.py`, `hidden.py` | Extra checks asked for in review: other kinds of PMOS cycles, why ranges are too wide, forgotten periods |
| `data/` | The cycles and every prediction (not in git, about 24 MB) |

To run it again: `python population.py data/simulated-cycles.csv 505 2000 13` and `python forgetful.py data/simulated-cycles.csv data/simulated-forgetful.csv 5051`, then the `StudyTest` test in `core` with `ORYVI_STUDY` set to that file and `ORYVI_STUDY_OUT` to `data/predictions.csv`.
