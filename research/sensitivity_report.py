"""Writes sensitivity.md from data/sensitivity-*-out.csv (protocol, addendum 6)."""
import csv, numpy as np
from sensitivity import WORLDS
SAY = {'published': 'As published (new people)', 'milder': 'Milder: 3 days shorter, spread x 0.7', 'wilder': 'Wilder: 3 days longer, spread x 1.3', 'no-odd': 'No unusual cycles', 'more-odd': 'Twice as many unusual cycles', 'clustered': 'Each cycle resembles the last', 'differ-more': 'People differ twice as much', 'like-everyone': 'Cycles like everyone else'}
def boot(v, p, B=1000, seed=3):
    ids, inv = np.unique(p, return_inverse=True); s, n = np.bincount(inv, v), np.bincount(inv); k = np.random.default_rng(seed).integers(0, len(ids), (B, len(ids))); m = s[k].sum(1)/n[k].sum(1); return s.sum()/n.sum(), *np.percentile(m, [2.5, 97.5])
out = ['# If PMOS cycles differ from the published averages', '', '**Simulated, exploratory** (`protocol.md`, addendum 6). 2,000 people in each world, after 1 or 2 logged cycles. Inside the range should be 80%. Width in days. Lower scores are better.', '',
       '| People with PMOS | Inside, app not told | Inside, app told | Width, not told | Width, told | Score, not told | Score, told | Told, 6 to 12 cycles |', '|---|---|---|---|---|---|---|---|']
for w in WORLDS:
    R = list(csv.DictReader(open(f'data/sensitivity-{w}-out.csv'))); c = {}
    for a in ('age', 'age+pmos'):
        for lo, hi in ((1, 2), (6, 12)):
            Q = [r for r in R if r['arm'] == a and lo <= int(r['known']) <= hi]; y, l, h = (np.array([float(r[k]) for r in Q]) for k in ('actual', 'low', 'high'))
            c[a, lo] = boot(((y >= l) & (y <= h))*100., np.array([r['person'] for r in Q])), (h - l + 1).mean(), (h - l + 10*np.maximum(l - y, 0) + 10*np.maximum(y - h, 0)).mean()
    n, t, late = c['age', 1], c['age+pmos', 1], c['age+pmos', 6]; g = lambda b: f'{b[0]:.0f}% ({b[1]:.0f} to {b[2]:.0f})'
    out.append(f'| {SAY[w]} | {g(n[0])} | {g(t[0])} | {n[1]:.1f} | {t[1]:.1f} | {n[2]:.1f} | {t[2]:.1f} | {g(late[0])} |')
open('sensitivity.md', 'w').write('\n'.join(out) + '\n'); print('\n'.join(out))
