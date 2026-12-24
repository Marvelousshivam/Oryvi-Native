"""The parts of addendum 1 that analyse.py doesn't cover: ovulation and the sensitivity check. Writes real/ovulation.md."""
import csv, numpy as np
C = {(r['person'], int(r['cycle']) - 1): r for r in csv.DictReader(open('real/cycles.csv'))}
P = [r for r in csv.DictReader(open('real/predictions.csv')) if r['arm'] == 'age']
def boot(v, ids, B=1000):
    v = np.array(v, float); _, inv = np.unique(ids, return_inverse=True); s, n = np.bincount(inv, v), np.bincount(inv); k = np.random.default_rng(3).integers(0, len(s), (B, len(s)))
    m = s[k].sum(1)/n[k].sum(1); return f'{v.mean()*100:.0f}% ({np.percentile(m, 2.5)*100:.0f} to {np.percentile(m, 97.5)*100:.0f})'
out = ['# Real cycles: ovulation and sensitivity', '', 'Marquette University data (Fehring 2012). Brackets are 95% intervals. Plan: `protocol.md`, addendum 1.', '']
k = [r for r in P if int(r['known']) >= 1]; ins = lambda r: float(r['low']) <= float(r['actual']) <= float(r['high'])
s = [r for r in k if C[r['person'], int(r['known'])]['plain'] == '1']
out += ['## Inside the range, after at least 1 logged cycle', '', '| Who | Cycles | Inside the range (aim 80%) |', '|---|---|---|', f'| Everyone | {len(k):,} | {boot([ins(r) for r in k], [r["person"] for r in k])} |', f'| Without breastfeeding or other categories | {len(s):,} | {boot([ins(r) for r in s], [r["person"] for r in s])} |', '']
O = []
for r in P:
    c = C[r['person'], int(r['known'])]
    if not c['ovulation']: continue
    h = [int(C[r['person'], i]['length']) for i in range(int(r['known']))][-6:]; m = round(np.mean(h)) if h else 28
    O.append((r['person'], int(c['ovulation']), int(r['fertile_from']), int(r['fertile_to']), m - 14 - 5, m - 14 + 1, int(r['known']), int(c['length']), c['method']))
def row(name, o, a, b):
    return f'| {name} | {len(o):,} | {np.mean([b(x) - a(x) + 1 for x in o]):.1f} | {boot([a(x) <= x[1] <= b(x) for x in o], [x[0] for x in o])} | {boot([a(x) <= x[1] - 5 and x[1] <= b(x) for x in o], [x[0] for x in o])} |'
new = (lambda x: x[2]), (lambda x: x[3]); shown = [x for x in O if x[3] - x[2] + 1 <= 18]
out += ['## Does the fertile range hold the measured ovulation day?', '', '| Rule | Cycles | Width, days | Holds the ovulation day | Holds all six fertile days |', '|---|---|---|---|---|',
        row('Oryvi, every estimate', O, *new), row('Oryvi, only those the app shows', shown, *new), row('Oryvi, shown, hormone monitor only', [x for x in shown if x[8] == 'monitor'], *new),
        row('Old Oryvi rule', O, lambda x: x[4], lambda x: x[5]), row('Fixed days 8 to 19', O, lambda x: 8, lambda x: 19), '']
L = np.array([(x[7], x[7] - x[1]) for x in O]); out += ['## Days from ovulation to the next period', '', '| Cycle length | Cycles | Average here | What Oryvi assumes |', '|---|---|---|---|']
for a, b, t in ((21, 24, 11.0), (25, 30, 12.4), (31, 90, 12.9)):
    w = (L[:, 0] >= a) & (L[:, 0] <= b); out.append(f'| {a} to {b if b < 90 else "more"} days | {w.sum():,} | {L[w, 1].mean():.1f} | {t} |')
open('real/ovulation.md', 'w').write('\n'.join(out) + '\n'); print('\n'.join(out))
