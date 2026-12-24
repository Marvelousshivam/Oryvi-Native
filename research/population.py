"""Simulated people for the Oryvi study. SIMULATED DATA: no row describes a real person.

People without PMOS are fitted to Li 2023 (npj Digit Med 6:100; 165,668 cycles): the 5th, 25th, 50th, 75th and 95th percentiles,
the overall mean, the within-person SD at each age, and the shares of cycles under 24 and over 38 days at each age.
People with PMOS, and people whose cycles were irregular from the start, use the means and within-person SDs in the Apple Women's
Health Study paper of 2025 (PMC12915291, tables 3 and 4). That paper gives no percentiles, so the shape of their spread, and how much
people differ from each other, are assumptions.
"""
import csv, os, sys
import numpy as np
AGES = ['<20', '20-24', '25-29', '30-34', '35-39', '40-44', '45-49', '50+']
REG = dict(mean=[30.37, 30.17, 29.86, 29.31, 28.74, 28.25, 28.41, 30.76], sd=[5.33, 5.07, 4.70, 4.28, 3.79, 3.99, 5.42, 11.19],
           cycles=[2709, 13054, 15578, 20520, 21806, 20582, 14295, 4733], short=[8.4, 7.7, 6.5, 7.0, 8.4, 12.2, 16.7, 21.9], long=[9.0, 7.4, 6.6, 4.8, 3.2, 2.8, 5.0, 18.2])
PMOS = dict(mean=[36.4, 35.7, 34.4, 33.4, 32.6, 31.5, 30.8, 31.9], sd=[10.5, 11.0, 10.3, 9.2, 9.4, 8.4, 7.9, 10.4], cycles=[118, 1254, 2962, 4125, 4458, 3400, 1839, 719])
IRREG = dict(mean=[33.8, 32.8, 32.2, 31.5, 30.7, 30.1, 30.5, 32.8], sd=[10.6, 9.4, 8.2, 7.4, 7.5, 7.3, 8.2, 12.0], cycles=[591, 3756, 4828, 5630, 4969, 4312, 3006, 962])
GROUPS = dict(typical=REG, pmos=PMOS, irregular=IRREG)
# b: SD between people. core: ordinary wobble as a share of the SD. spread: how much wobble differs between people.
# odd: share of unusual cycles, up: how many of those are long, shape and size: how unusual, down: short ones relative to long ones.
FIT = dict(b=2.02, core=.531, spread=.541, odd=.087, up=.786, shape=3.581, off=-1.361, down=.321, size=2.928)
OTHER = dict(FIT, b=3.5, core=.60, odd=.15, up=.82, size=2.25, off=-2.6)

def draw(group, n, k, rng):
    G, p = GROUPS[group], FIT if group == 'typical' else OTHER
    a = rng.choice(8, n, p=np.array(G['cycles'])/sum(G['cycles'])); m, s = np.array(G['mean'])[a], np.array(G['sd'])[a]
    own = m + p['off']*(1 if group == 'typical' else s/9.5) + rng.normal(0, p['b'], n)
    wob = p['core']*s*rng.lognormal(-.5*p['spread']**2, p['spread'], n)
    size = p['size']*s[:, None]*rng.gamma(p['shape'], 1/p['shape'], (n, k)); odd = rng.random((n, k)) < p['odd']
    x = own[:, None] + wob[:, None]*rng.normal(size=(n, k)) + odd*np.where(rng.random((n, k)) < p['up'], size, -p['down']*size)
    # The published studies drop cycles outside 10 to 90 days, so these are drawn again rather than piled up at the edges.
    for _ in range(30):
        bad = (x < 10) | (x > 90)
        if not bad.any(): break
        x = np.where(bad, own[:, None] + wob[:, None]*rng.normal(size=(n, k)), x)
    return np.rint(x).clip(10, 90).astype(int), a

def check():
    out = []; rng = np.random.default_rng(7)
    for g, G in GROUPS.items():
        x, a = draw(g, 80000, 11, rng); f = x.ravel()
        out.append(f'\n{g}: mean {f.mean():.1f}, SD {f.std():.1f}, percentiles 5/25/50/75/95: ' + '/'.join('%d' % v for v in np.percentile(f, [5, 25, 50, 75, 95])))
        if g == 'typical': out.append('published: mean 28.7, SD 6.1, percentiles 22/26/28/30/38')
        out.append('age     mean sim/pub    within-person SD sim/pub' + ('   under 24 days sim/pub   over 38 days sim/pub' if g == 'typical' else ''))
        for i in range(8):
            y = x[a == i]; t = '%-6s  %.1f / %.1f       %4.1f / %4.1f' % (AGES[i], y.mean(), G['mean'][i], np.sqrt(y.var(1, ddof=1).mean()), G['sd'][i])
            if g == 'typical': t += '              %4.1f%% / %4.1f%%         %4.1f%% / %4.1f%%' % ((y < 24).mean()*100, G['short'][i], (y > 38).mean()*100, G['long'][i])
            out.append(t)
    return '\n'.join(out)

def write(path, seed, n, k):
    rng = np.random.default_rng(seed)
    with open(path, 'w', newline='') as f:
        w = csv.writer(f); w.writerow(['person', 'group', 'age', 'cycle', 'length'])
        for g in GROUPS:
            x, a = draw(g, n, k, rng)
            for i in range(n):
                for j in range(k): w.writerow([f'{g[0].upper()}{i:05d}', g, AGES[a[i]], j + 1, x[i, j]])

if __name__ == '__main__':
    if len(sys.argv) == 1: print(check())
    else: write(sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]))
