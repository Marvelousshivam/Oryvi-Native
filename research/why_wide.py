"""Exploratory (protocol, addendum 6): how much chance the method itself gives to the days it shows, for the real women. Uses docs/proof/kinds.py, an independent copy, and checks that it shows the same range as the app."""
import csv, sys, numpy as np
sys.path.insert(0, '../docs/proof'); from kinds import predict, two_cycles, curve, A, D
import collections
M0 = {'': 29.3, '<20': 32.0}
def m0(age): return 29.3 if not age else {'<20': 32.0, '20-24': 30.3, '25-29': 29.5, '30-34': 29.5, '35-39': 28.0, '40-44': 28.0, '45-49': 27.4, '50+': 27.4}[age]
def run(path, group, limit=10**9):
    H = collections.OrderedDict()
    for r in csv.DictReader(open(path)):
        if r['group'] == group: H.setdefault(r['person'], (r['age'], []))[1].append(int(r['length']))
    out = []
    for i, (p, (age, h)) in enumerate(H.items()):
        if i >= limit: break
        S, trust = [], []
        for k, x in enumerate(h):
            fs, w, mix = predict(h[:k], trust, S, A, m0(age), None); c = mix.cumsum()
            lo, hi = int(D[(c >= .1 - 1e-12).argmax()]), int(D[(c >= .9 - 1e-12).argmax()])
            out.append((p, k, x, lo, hi, mix[lo-15:hi-14].sum()))
            if 15 <= x <= 90: sure = 1 - two_cycles(x, fs, w, mix); S.append(sure*np.log([curve(f)[x-15] + 1e-4 for f in fs]))
            else: sure = 0.; S.append(np.zeros(len(A)))
            trust.append(sure)
    return out
if __name__ == '__main__':
    for path, group, pred, lim in (('real/cycles.csv', 'real', 'real/predictions.csv', 10**9), ('data/simulated-cycles.csv', 'typical', 'data/predictions.csv', 400)):
        R = run(path, group, lim); app = {(r['person'], int(r['known'])): (int(float(r['low'])), int(float(r['high']))) for r in csv.DictReader(open(pred)) if r['arm'] == 'age' and r['group'] == group}
        same = np.mean([app.get((p, k)) == (lo, hi) for p, k, x, lo, hi, m in R]); B = [r for r in R if r[1] >= 1]
        print(f'{group}: {len(R)} predictions, same range as the app {same*100:.1f}%; after >=1 cycle n={len(B)}: chance inside the shown range {np.mean([r[5] for r in B])*100:.1f}%, happened {np.mean([r[3] <= r[2] <= r[4] for r in B])*100:.1f}%')
        W = np.array([r[4] - r[3] + 1 for r in B]); m = np.array([r[5] for r in B]); ok = np.array([r[3] <= r[2] <= r[4] for r in B])
        for a, b in ((1, 6), (7, 9), (10, 14), (15, 99)):
            w = (W >= a) & (W <= b)
            if w.sum() > 30: print(f'   width {a}-{b}: n={w.sum()}, said {m[w].mean()*100:.1f}, happened {ok[w].mean()*100:.1f}')
