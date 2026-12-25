"""Scores what StudyTest wrote for the files made by new_women.py. Same measures and resampling as the rest of the study.
python report_new_women.py FOLDER"""
import csv, sys, numpy as np
F = sys.argv[1].rstrip('/\\') + '/'
def boot(v, ids, B=1000, root=False):
    v = np.asarray(v, float); _, inv = np.unique(ids, return_inverse=True); s, n = np.bincount(inv, v), np.bincount(inv)
    k = np.random.default_rng(3).integers(0, len(s), (B, len(s))); m = s[k].sum(1) / n[k].sum(1); g = np.sqrt if root else (lambda x: x)
    return g(v.mean()), *g(np.percentile(m, [2.5, 97.5]))
def f(t, k=1, d=2): return f'{t[0]*k:.{d}f} ({t[1]*k:.{d}f} to {t[2]*k:.{d}f})'
for name, file in (('Utah', 'cycles-utah.csv'), ('Marquette charts', 'cycles-marquette.csv'), ('Marquette charts, missing charts not removed', 'cycles-marquette-all-gaps.csv')):
    past, R = {}, []
    for r in csv.DictReader(open(F + file + '.predictions.csv')):
        h = past.setdefault(r['person'], []); y = int(r['actual']); lo, hi, mid = (float(r[x]) for x in ('low', 'high', 'middle'))
        rules = (28., h[-1], np.rint(np.mean(h[-6:])), np.rint(np.median(h[-6:]))) if h else (28.,) * 4
        R.append((r['person'], int(r['known']), y, lo, hi, mid, *rules, int(r['called_missed']))); h.append(y)
    ids = np.array([r[0] for r in R]); known, y, lo, hi, mid, c28, last, avg, med, missed = np.array([r[1:] for r in R], float).T
    inside = ((lo <= y) & (y <= hi)) * 1.; width = hi - lo + 1; score = hi - lo + 10 * (np.maximum(lo - y, 0) + np.maximum(y - hi, 0)); k = known >= 1
    L = [x for h in past.values() for x in h]; n = [len(h) for h in past.values()]
    print(f'\n## {name}\n{len(past)} women, {len(L)} cycles, mean {np.mean(L):.1f}, SD {np.std(L, ddof=1):.1f}, median per woman {np.median(n):.0f} (1 to {max(n)}); scored {len(set(ids[k]))} women, {k.sum()} predictions')
    b = lambda v, w=k, **o: boot(v[w], ids[w], **o)
    print('inside', f(b(inside), 100, 1), '| width', f(b(width), 1, 1), '| miss', f(b(abs(y - mid))), '| rmse', f(b((y - mid) ** 2, root=True)), '| score', f(b(score), 1, 1))
    for t, m in (('28', c28), ('last', last), ('avg6', avg), ('med6', med)):
        print(' ', t, 'miss', f(b(abs(y - m))), '| rmse', f(b((y - m) ** 2, root=True)), '| rule minus method', f(b(abs(y - m) - abs(y - mid))))
    for t, w in (('0', known == 0), ('1-2', (known > 0) & (known < 3)), ('3-5', (known > 2) & (known < 6)), ('6+', known > 5)):
        print(f'  logged {t}: n {w.sum()}, inside', f(b(inside, w), 100, 1), '| width', f(b(width, w), 1, 1), '| miss', f(b(abs(y - mid), w)), '| avg6 minus method', f(b(abs(y - avg) - abs(y - mid), w)))
    d = {p: max(h) - min(h) for p, h in past.items() if len(h) > 2}; g = np.array([d.get(p, -1) for p in ids])
    for t, w in (('differ 8+ days', k & (g >= 8)), ('differ less', k & (g >= 0) & (g < 8))): print(f'  {t}: women {len(set(ids[w]))}, inside', f(b(inside, w), 100, 1), '| width', f(b(width, w), 1, 1), '| miss', f(b(abs(y - mid), w)))
    for t, w in (('range up to 6', k & (width <= 6)), ('7 to 14', k & (width > 6) & (width < 15)), ('15+', k & (width >= 15))): print(f'  {t}: n {w.sum()}, inside {inside[w].mean()*100:.1f}')
    print(f'  longer than range {(y > hi)[k].mean()*100:.1f}%, shorter {(y < lo)[k].mean()*100:.1f}%; called a missed log {missed[k].mean()*100:.1f}%; cycles over 45 days {np.mean(np.array(L) > 45)*100:.1f}%')
