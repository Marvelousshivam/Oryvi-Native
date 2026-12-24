"""Exploratory: hide 1 in 5 of the real women's period starts at random, 20 times over, and compare three ways of handling long gaps: the old rule (is it near twice the average?), the new one (chance of two cycles from the person's own lengths) used as all or nothing, and the new one with doubtful gaps counting for less. Only true single cycles are scored, after at least 1 logged cycle or gap."""
import sys, csv, collections, numpy as np
sys.path.insert(0, '../docs/proof'); from kinds import predict, two_cycles, curve, A, D
from why_wide import m0
H = collections.OrderedDict()
for r in csv.DictReader(open('real/cycles.csv')): H.setdefault(r['person'], (r['age'], []))[1].append(int(r['length']))
def one(rng, soft):
    out = []
    for p, (age, h) in H.items():
        seq = []
        for i, x in enumerate(h):
            if i and hide[p][i] and seq[-1][0] + x <= 400: seq[-1] = (seq[-1][0] + x, True)
            else: seq.append((x, False))
        L, S, T = [], [], []
        for k, (x, merged) in enumerate(seq):
            fs, w, mix = predict(L, T, S, A, m0(age), None); c = mix.cumsum(); q = lambda s: int(D[(c >= s - 1e-12).argmax()])
            if k and not merged: out.append((p, x, q(.1), q(.5), q(.9)))
            two = 1. if x > 90 else two_cycles(x, fs, w, mix)
            if soft == 'old':
                cc = sum(a*f[0] for a, f in zip(w, fs)); sp = 1.6*np.sqrt(sum(a*(f[1]**2 + (f[0] - cc)**2) for a, f in zip(w, fs)))
                two = 1. if x > 90 else 0. if x < 1.4*cc else float(.05*np.exp(-((x - 2*cc)/sp)**2/2)/(sp*2.5066282746) > .95*mix[x-15])
            if two > .5: continue   # both versions leave out a gap that is more likely two cycles
            if soft != 'less': two = 0.
            L.append(x); T.append(1 - two); S.append((1 - two)*np.log([curve(f)[x-15] + 1e-4 for f in fs]))
    return out
R = {'old': [], 'new': [], 'less': []}
for seed in range(20):
    rng = np.random.default_rng(900 + seed); hide = {p: rng.random(len(h)) < .2 for p, (a, h) in H.items()}
    for soft in R:
        o = one(rng, soft); y, lo, mid, hi = np.array([r[1:] for r in o], float).T; R[soft].append((len(o), abs(y-mid).mean(), (hi-lo+1).mean(), ((y >= lo) & (y <= hi)).mean()*100, (hi-lo+10*np.maximum(lo-y, 0)+10*np.maximum(y-hi, 0)).mean()))
for soft in R: a = np.array(R[soft]); print('%-5s' % soft, 'n, miss, width, inside, score:', np.round(a.mean(0), 2), 'range over 20 hidings: miss', a[:, 1].min().round(2), a[:, 1].max().round(2))
