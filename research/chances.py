"""Exploratory: when the app says a day has a 20 in 100 chance, does the period come that day 20 times in 100? Writes chances.md."""
import csv, numpy as np
out = ['# Are the chances on the home screen true?', '', 'On the first day of each cycle, after at least 1 logged cycle, the app picks its most likely day for the next period and gives that day a chance. This compares what it said with what happened. **Exploratory**, not in the plan. The app knows the age group, and nothing about regularity or PMOS unless the title says so.', '']
def table(title, path, group, arm):
    R = [r for r in csv.DictReader(open(path)) if r['group'] == group and r['arm'] == arm and int(r['known']) >= 1 and r['top_day']]
    c, hit = np.array([float(r['top_chance']) for r in R])*100, np.array([r['actual'] == r['top_day'] for r in R]); out.extend([f'## {title}', '', '| Said, in 100 | Cycles | Said on average | Happened |', '|---|---|---|---|'])
    for a, b in ((0, 8), (8, 12), (12, 18), (18, 25), (25, 100)):
        w = (c >= a) & (c < b)
        if w.sum() >= 100: out.append(f'| {a} to {b} | {w.sum():,} | {c[w].mean():.0f} | {hit[w].mean()*100:.0f} |')
    out.append('')
table('Real women', 'real/predictions.csv', 'real', 'age')
table('Simulated, typical', 'data/predictions.csv', 'typical', 'age'); table('Simulated, irregular, app not told', 'data/predictions.csv', 'irregular', 'age'); table('Simulated, irregular, app told', 'data/predictions.csv', 'irregular', 'age+varies'); table('Simulated, PMOS, app told', 'data/predictions.csv', 'pmos', 'age+pmos')
open('chances.md', 'w').write('\n'.join(out)); print('\n'.join(out))
