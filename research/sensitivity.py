"""Exploratory (protocol, addendum 6): PMOS cycles that differ from the averages the app starts from. SIMULATED. Writes sensitivity-*.csv in data/.

Every world starts from population.draw, the maker of the main study's people, and changes one thing. (A first version, 24 December 2026, had its own
maker whose cycles swung 5% less than the main study's. A reviewer noticed that the two didn't match, so it was replaced and everything run again.)"""
import csv, numpy as np
from population import PMOS, AGES, OTHER, draw
WORLDS = ['published', 'milder', 'wilder', 'no-odd', 'more-odd', 'clustered', 'differ-more', 'like-everyone']
def make(n, k, rng, shift=0., scale=1., cluster=0., fit=1., **change):
    """The same steps as population.draw('pmos'), with room for changes. [fit] stretches the swings within a person."""
    p = dict(OTHER, **change); a = rng.choice(8, n, p=np.array(PMOS['cycles'])/sum(PMOS['cycles'])); m, s = np.array(PMOS['mean'])[a] + shift, np.array(PMOS['sd'])[a]*scale
    own = m + p['off']*s/9.5 + rng.normal(0, p['b'], n); wob = fit*p['core']*s*rng.lognormal(-.5*p['spread']**2, p['spread'], n)
    size = fit*p['size']*s[:, None]*rng.gamma(p['shape'], 1/p['shape'], (n, k)); odd = rng.random((n, k)) < p['odd']; z = rng.normal(size=(n, k))
    for j in range(1, k): z[:, j] = cluster*z[:, j-1] + np.sqrt(1 - cluster**2)*z[:, j]
    x = own[:, None] + wob[:, None]*z + odd*np.where(rng.random((n, k)) < p['up'], size, -p['down']*size)
    for _ in range(30):
        bad = (x < 10) | (x > 90)
        if not bad.any(): break
        x = np.where(bad, own[:, None] + wob[:, None]*rng.normal(size=(n, k)), x)
    return np.rint(x).clip(10, 90).astype(int), a
swing = lambda x: np.sqrt(x.var(1, ddof=1).mean())
CHANGE = {'milder': dict(shift=-3, scale=.7), 'wilder': dict(shift=3, scale=1.3), 'no-odd': dict(odd=0.), 'more-odd': dict(odd=.30), 'clustered': dict(cluster=.4), 'differ-more': dict(b=7.)}
def world(name, n, k, seed):
    if name == 'published': return draw('pmos', n, k, np.random.default_rng(seed))
    if name == 'like-everyone': return draw('typical', n, k, np.random.default_rng(seed))
    c, fit = CHANGE[name], 1.
    if name not in ('milder', 'wilder'):   # only the shape should change, so keep the swings within a person as large as in the main study
        goal = swing(draw('pmos', 40000, k, np.random.default_rng(1))[0])
        for _ in range(4): fit *= goal/swing(make(40000, k, np.random.default_rng(2), fit=fit, **c)[0])
    return make(n, k, np.random.default_rng(seed), fit=fit, **c)
if __name__ == '__main__':
    same = make(40000, 13, np.random.default_rng(5))[0], draw('pmos', 40000, 13, np.random.default_rng(5))[0]
    print('unchanged maker against the main study:', *('mean %.2f, swing %.2f;' % (x.mean(), swing(x)) for x in same))
    for i, name in enumerate(WORLDS):
        x, a = world(name, 2000, 13, 80800 + i)
        print(f'{name:14s} mean {x.mean():.1f}  within-person SD {swing(x):.1f}  between people {x.mean(1).std():.1f}  over 60 days {(x > 60).mean()*100:.1f}%')
        with open(f'data/sensitivity-{name}.csv', 'w', newline='') as f:
            w = csv.writer(f); w.writerow(['person', 'group', 'age', 'cycle', 'length'])
            for r in range(len(x)):
                for j in range(13): w.writerow([f'P{r:05d}', 'pmos', AGES[a[r]], j + 1, x[r, j]])
