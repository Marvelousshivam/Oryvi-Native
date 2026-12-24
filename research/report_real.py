"""Puts results-real.md together from the pieces in real/ and data/. Run after analyse.py, real_check.py and real_days.py."""
import csv, re, numpy as np
a, o, d = (open(f'real/{f}.md').read() for f in ('results', 'ovulation', 'days'))
main, fertile = o[o.index('## Inside the range'):].split('## Does the fertile', 1)
D = [r for r in csv.DictReader(open('data/days-simulated.csv')) if int(r['known']) >= 1]; T = []
for g, n in (('T', 'Typical'), ('I', 'Irregular, not told'), ('P', 'PMOS, told')):
    R = [r for r in D if r['person'][0] == g]; f = lambda k: np.mean([bool(r[k]) for r in R])*100
    T.append(f"| {n} | {f('heads_up_old'):.0f}% | {f('heads_up'):.0f}% | {np.median([int(r['heads_up']) for r in R if r['heads_up']]):.0f} |")
d = d.replace('so its figure needs checking on fresh data.\n', 'so it was checked on 750 simulated people:\n\n| Simulated people | Old reminder came in time | New reminder came in time | Days ahead, middle |\n|---|---|---|---|\n' + '\n'.join(T) + '\n')
first = open('first-run/results-real.md').read(); old = re.search(r'\| Everyone \| 1,490 \| ([^|]+) \|', first)[1]; two = re.search(r'\| Everyone \| 1,490 \| ([^|]+) \|', open('engine-2/results-real.md').read())[1]; new = re.search(r'\| Everyone \| 1,490 \| ([^|]+) \|', main)[1]
open('results-real.md', 'w').write(f'''# Results on real cycles

Data: Richard J. Fehring, "Menstrual Cycle Data" (2012), Marquette University, https://epublications.marquette.edu/data_nfp/7. Anonymised, CC BY-NC-ND 4.0. 159 women, 1,649 cycles after removing 16 rows entered twice. Brackets are 95% intervals.

**Which result is the fair test?** The first run, with engine 1, on data nobody had looked at: the range held **{old}** of the time, against an aim of 80%. It is kept in `first-run/results-real.md`. That result showed ranges wider than regular women need, so the engine was changed twice since, using simulated people only. Engine 2 held {two} (`engine-2/`). The tables below are for engine 3, the one in the app now, which held **{new}**. They are useful, but they are no longer an untouched test.

**Who this can't speak for:** nearly all of these women had regular cycles, and none whose age was recorded was under 21. It says nothing about PMOS, teenagers or perimenopause.

''' + main.replace('## Inside the range, after', '## Inside the range, after') + a[a.index('## Inside the range'):].rstrip() + '\n\n## Does the fertile' + fertile.rstrip() + '\n\n' + d)
