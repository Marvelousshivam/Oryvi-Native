"""Checks the parts of the maths that sit on top of the length prediction."""
import numpy as np
from scipy import stats
from simulate import *
NU0, S0 = 2, 2.5
D = np.arange(15, 91)
def pmf(m, s, nu): p = stats.t.pdf((D-m)/s, nu); return p/p.sum()
def lut_mean(L): return np.where(L < 21, 8.0, np.where(L < 25, 11.0, np.where(L < 31, 12.4, 12.9)))   # Bull 2019, table 1
LD = np.arange(5, 21)
def luteal(L): p = stats.norm.pdf((LD-lut_mean(L))/2.3); return p/p.sum()
def ovulation(p):
    o = np.zeros(91)
    for L, w in zip(D, p):
        for l, v in zip(LD, luteal(L)):
            if L-l > 0: o[L-l] += w*v
    return o
def fertile(o): return np.array([o[k:k+6].sum() for k in range(len(o))])    # 5 days before ovulation + the day itself

print('1. Does asking "do your cycles vary a lot?" help? Erratic group, 80% range')
x, t = people(60000, 13, 99, 'erratic')
import simulate as S
for n in (0, 1, 2, 3, 6):
    y, h = x[:, n], x[:, :n]; row = []
    for tau, nu0, s0 in ((3.7, NU0, S0), (6.0, 6, 6.0)):
        S.TAU = tau; m, sc, d = bayes(h, t, nu0, s0); q = stats.t.ppf(.9, d)*sc
        row.append(((abs(y-m) <= q+.5).mean()*100, abs(y-m).mean()))
    print(f'   past {n}: not asked {row[0][0]:.0f}% (error {row[0][1]:.1f})   asked {row[1][0]:.0f}% (error {row[1][1]:.1f})')
S.TAU = 3.7

print('\n2. Fertile days against studies we did not tune on')
f = fertile(ovulation(stats.norm.pdf((D-29.3)/5.2)/stats.norm.pdf((D-29.3)/5.2).sum()))
print('   Wilcox 2000: at least 10%% of women fertile on every day 6 to 21. Ours: lowest is %.0f%% (day %d)' % (f[6:22].min()*100, 6+f[6:22].argmin()))
print('   Wilcox 2000: over half fertile on days 12 and 13. Ours: %.0f%% and %.0f%%' % (f[12]*100, f[13]*100))
o = np.zeros(91)
for l, v in zip(LD, luteal(28)): o[28-l] = v
print('   Johnson 2018: 28-day cycle, commonest ovulation day 16 (21%%), range 11 to 20. Ours: day %d (%.0f%%), days 11 to 20 hold %.0f%%' % (o.argmax(), o.max()*100, o[11:21].sum()*100))
print('   Old rule said day 14 exactly. Chance that is right: %.0f%%' % (o[14]*100))

print('\n3. How often does a shown fertile window contain the real ovulation day? (6 past cycles)')
x, t = people(20000, 7, 5); r = np.random.default_rng(6)
ov = np.rint(x[:, 6] - r.normal(lut_mean(x[:, 6]), 2.3)).clip(1)
m, sc, d = bayes(x[:, :6], t, NU0, S0)
new = []; w = []; full = []
for i in range(4000):
    cum = np.cumsum(ovulation(pmf(m[i], sc[i], d[i]))); a, b = np.searchsorted(cum, .10), np.searchsorted(cum, .90); new.append(a-5 <= ov[i] <= b); w.append(b-a+6); full.append(a <= ov[i] <= b)
c = recency(x[:, :6]); old = (ov >= np.rint(c)-14-5) & (ov <= np.rint(c)-14+1)
print('   Old window (7 days): %.0f%%.  New window (average %.0f days): %.0f%%, and holds all six fertile days %.0f%% of the time' % (old.mean()*100, np.mean(w), np.mean(new)*100, np.mean(full)*100))
of = (ov >= np.rint(c)-14) & (ov <= np.rint(c)-14+1); print('   Old window holds all six fertile days %.0f%% of the time' % (of.mean()*100))

print('\n4. While waiting: "chance it starts in the next 3 days", predicted against what happened')
x, t = people(20000, 7, 8, 'delays'); m, sc, d = bayes(x[:, :6], t, NU0, S0); P = []; H = []
for i in range(20000):
    p = pmf(m[i], sc[i], d[i])
    for off in (-3, 0, 3, 6):
        day = int(round(m[i]))+off
        if x[i, 6] >= day-1:
            tail = p[D >= day-1].sum(); P.append(p[(D >= day-1) & (D <= day+1)].sum()/tail); H.append(x[i, 6] <= day+1)
P, H = np.array(P), np.array(H)
for a, b in ((0, .2), (.2, .4), (.4, .6), (.6, .8), (.8, 1.01)):
    k = (P >= a) & (P < b)
    if k.sum() > 200: print('   said %.0f%%  happened %.0f%%  (%d cases)' % (P[k].mean()*100, H[k].mean()*100, k.sum()))

print('\n5. Missed logs: gap that is really two cycles, 5% of the time')
x, t = people(60000, 8, 11, 'delays'); r = np.random.default_rng(12); miss = r.random(60000) < .05
gap = x[:, 6] + np.where(miss, x[:, 7], 0); m, sc, d = bayes(x[:, :6], t, NU0, S0)
one = .95*stats.t.pdf((gap-m)/sc, d)/sc; two = .05*stats.norm.pdf((gap-2*m)/(1.6*sc))/(1.6*sc); flag = two > one
print('   caught %.0f%% of missed logs, wrongly flagged %.2f%% of real cycles' % (flag[miss].mean()*100, flag[~miss].mean()*100))

print('\n6. "Late" means past the top of the 80% range')
x, t = people(60000, 7, 13)
m, sc, d = bayes(x[:, :6], t, NU0, S0); hi = np.ceil(m+stats.t.ppf(.9, d)*sc-.5)
print('   an ordinary cycle gets called late %.0f%% of the time' % ((x[:, 6] > hi).mean()*100))
