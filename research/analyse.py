"""Tables for the paper, from data/predictions.csv and data/predictions-forgetful.csv. Writes results.md."""
import csv, sys
import numpy as np
D = sys.argv[1] if len(sys.argv) > 1 else 'data'
P = [r for r in csv.DictReader(open(f'{D}/predictions.csv'))]
col = lambda k, t=float: np.array([t(r[k]) for r in P])
person, group, arm = col('person', str), col('group', str), col('arm', str)
known, y, mid, lo, hi, miss = (col(k) for k in ('known', 'actual', 'middle', 'low', 'high', 'called_missed'))
BINS = [('0', 0, 0), ('1 to 2', 1, 2), ('3 to 5', 3, 5), ('6 or more', 6, 999), ('all', 0, 999)]
LOGGED = BINS[1:4] + [('all', 1, 999)]
inside = (y >= lo) & (y <= hi); width = hi - lo + 1; score = (hi - lo) + 10*np.maximum(lo - y, 0) + 10*np.maximum(y - hi, 0); err = abs(y - mid)

def boot(v, w, B=1000, seed=3):
    """Mean of v over rows w, with a 95% interval from resampling people."""
    ids, inv = np.unique(person[w], return_inverse=True); s = np.bincount(inv, v[w]); n = np.bincount(inv); r = np.random.default_rng(seed)
    k = r.integers(0, len(ids), (B, len(ids))); m = s[k].sum(1)/n[k].sum(1)
    return s.sum()/n.sum(), *np.percentile(m, [2.5, 97.5])
def f(t, scale=1, d=1): return f'{t[0]*scale:.{d}f} ({t[1]*scale:.{d}f} to {t[2]*scale:.{d}f})'

GROUPS = [g for g in ('typical', 'irregular', 'pmos', 'real') if (group == g).any()]
out = ['# Results', '', f'**{"Real" if "real" in GROUPS else "Simulated"} data.** {len(np.unique(person)):,} {"" if "real" in GROUPS else "simulated "}people, {int((arm == "nothing").sum()):,} cycles. Made by `analyse.py`; the plan is in `protocol.md`. Brackets are 95% intervals.', '']
w = lambda g, a, x, z: (group == g) & (arm == a) & (known >= x) & (known <= z)
if 'pmos' in GROUPS:
    a1, a2 = w('pmos', 'age', 1, 2), w('pmos', 'age+pmos', 1, 2)
    out += ['## Main result', '', f'People with PMOS, after 1 or 2 logged cycles. The range should hold 80%.', '', '| | Actual length inside the range | Range width, days |', '|---|---|---|',
            f'| App not told about PMOS | {f(boot(inside*1., a1), 100)}% | {width[a1].mean():.1f} |', f'| App told about PMOS | {f(boot(inside*1., a2), 100)}% | {width[a2].mean():.1f} |', '']
out += ['## Inside the range, by cycles already logged (%, aim 80)', '', '| Group | App knows | ' + ' | '.join(b[0] for b in BINS) + ' |', '|---|---|' + '---|'*len(BINS)]
wid = ['## Range width (days) and interval score (lower is better)', '', '| Group | App knows | ' + ' | '.join(b[0] for b in BINS) + ' |', '|---|---|' + '---|'*len(BINS)]
for g in GROUPS:
    for a in ('nothing', 'age', 'age+varies', 'age+pmos'):
        if not w(g, a, 0, 999).any(): continue
        out.append(f'| {g} | {a} | ' + ' | '.join(f(boot(inside*1., w(g, a, x, z)), 100, 1 if n == 'all' else 0) for n, x, z in BINS) + ' |')
        wid.append(f'| {g} | {a} | ' + ' | '.join(f'{width[w(g, a, x, z)].mean():.1f} / {score[w(g, a, x, z)].mean():.1f}' for _, x, z in BINS) + ' |')
out += [''] + wid + ['']

# Simple rules, on the same cycles
hist = {}; k0 = arm == 'age'
for p, k, v in zip(person[k0], known[k0], y[k0]): hist.setdefault(p, {})[int(k)] = v
def rule(fn): return np.array([fn([hist[p][i] for i in range(int(k))]) if k else 28. for p, k in zip(person, known)])
rules = {'Always 28 days': rule(lambda h: 28.), 'Last cycle': rule(lambda h: h[-1]), 'Average of last 6': rule(lambda h: np.rint(np.mean(h[-6:]))), 'Median of last 6': rule(lambda h: np.rint(np.median(h[-6:]))), 'Oryvi': mid}
out += ['## Average miss of the predicted date (days), and share within 2 days', '', 'After at least 1 logged cycle. Oryvi knows the age group' + (', and PMOS in the PMOS group.' if 'pmos' in GROUPS else '.'), '', '| Rule | ' + ' | '.join(GROUPS) + ' |', '|---|' + '---|'*len(GROUPS)]
best = {g: 'age+pmos' if g == 'pmos' else 'age' for g in GROUPS}
for n, m in rules.items():
    e = abs(y - m); out.append(f'| {n} | ' + ' | '.join(f'{f(boot(e, w(g, best[g], 1, 999)), 1, 2)}, {(e[w(g, best[g], 1, 999)] <= 2).mean()*100:.0f}%' for g in best) + ' |')
out += ['', 'By cycles already logged, average miss in days:', '', '| Group | Rule | ' + ' | '.join(b[0] for b in LOGGED) + ' |', '|---|---|' + '---|'*4]
for g in best:
    for n in ('Average of last 6', 'Median of last 6', 'Oryvi'):
        out.append(f'| {g} | {n} | ' + ' | '.join(f'{abs(y - rules[n])[w(g, best[g], x, z)].mean():.2f}' for _, x, z in LOGGED) + ' |')
if 'real' not in GROUPS:   # nobody knows which real logs were forgotten
    out += ['', '## Called late, and missed logs', '', '| Group | App knows | Went past the range (called late), % | Real cycles wrongly called a missed log, % | Missed logs caught, % |', '|---|---|---|---|---|']
    Q = [r for r in csv.DictReader(open(f'{D}/predictions-forgetful.csv'))]
    truth = {(r['person'], int(r['cycle']) - 1): int(r['merged']) for r in csv.DictReader(open(f'{D}/simulated-forgetful.csv'))}
    for g in best:
        for a in ('age', 'age+varies', 'age+pmos'):
            k = w(g, a, 0, 999)
            if not k.any(): continue
            c = [int(r['called_missed']) for r in Q if r['group'] == g and r['arm'] == a and truth[(r['person'], int(r['known']))]]
            out.append(f'| {g} | {a} | {(y > hi)[k].mean()*100:.1f} | {miss[k].mean()*100:.1f} | {np.mean(c)*100:.0f} (of {len(c):,}) |')
open(('results.md' if D == 'data' else f'{D}/results.md'), 'w').write('\n'.join(out) + '\n'); print('\n'.join(out))
