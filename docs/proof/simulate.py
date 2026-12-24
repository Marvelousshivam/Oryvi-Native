"""Does Oryvi's prediction maths hold up? Simulated people, built from published averages.
Published inputs (Bull 2019, 612,613 cycles): length 29.3 +/- 5.2; per-person SD 2.6 +/- 2.5; luteal 12.4 +/- 2.4.
Run: python3 simulate.py"""
import numpy as np
from scipy import stats
M0, TAU, E = 29.3, 3.7, 3.0        # population mean, spread between people, error of a self-reported length

def people(n, k, seed, world='base'):
    r = np.random.default_rng(seed)
    mu = r.normal(M0, TAU, n).clip(20, 60)
    sd = r.lognormal(np.log(2.6) - .5*np.log(1+(2.5/2.6)**2), np.sqrt(np.log(1+(2.5/2.6)**2)), n).clip(.5, 14)
    if world == 'steady': sd = np.full(n, 1.5)
    if world == 'erratic': mu, sd = r.normal(36, 6, n).clip(22, 70), r.uniform(5, 10, n)
    drift = np.cumsum(r.normal(0, .6 if world == 'drift' else 0, (n, k)), 1)
    x = mu[:, None] + drift + sd[:, None]*r.normal(size=(n, k))
    if world == 'delays':                                # one cycle in 12 runs well over
        x += (r.random((n, k)) < 1/12) * r.exponential(8, (n, k))
    x = np.rint(x).clip(15, 90)
    typical = np.rint(mu + r.normal(0, E, n)).clip(18, 60)
    return x, typical

def prior(typical=None):
    if typical is None: return M0, TAU**2
    p = 1/TAU**2 + 1/E**2
    return (M0/TAU**2 + typical/E**2)/p, 1/p

def bayes(h, typical, nu0, s0, robust=True):
    """Normal model with a population prior on both the mean and the spread. Student-t prediction."""
    n = h.shape[1]; m, v = prior(typical)
    if n == 0: return np.broadcast_to(m, (len(h),)).astype(float), np.full(len(h), np.sqrt(s0**2+v)), np.full(len(h), float(nu0))
    c = h.copy()
    if robust and n >= 3:                                # pull in one-off extremes before averaging
        med = np.median(h, 1, keepdims=True); mad = 1.4826*np.median(abs(h-med), 1, keepdims=True)
        lim = 2.5*np.sqrt((nu0*s0**2 + n*mad**2)/(nu0+n)); c = np.clip(h, med-lim, med+lim)
    xb = c.mean(1); ss = ((h-xb[:, None])**2).sum(1)*(n > 1); nu = nu0 + n - 1
    s2 = (nu0*s0**2 + ss)/nu; post = 1/(1/v + n/s2)
    return post*(m/v + n*xb/s2), np.sqrt(s2 + post), np.full(len(h), float(nu))

W = np.array([.35, .25, .20, .10, .05, .05])
def recency(h):
    k = min(6, h.shape[1]); w = W[:k]/W[:k].sum(); return (h[:, ::-1][:, :k]*w).sum(1)

def score(y, c): e = abs(y - np.rint(c)); return e.mean(), (e <= 2).mean()*100
if __name__ == '__main__':
    N = 60000
    x, t = people(N, 13, 1)
    print('Tuning the spread prior on seed 1: average log score (higher is better)')
    best = None
    for nu0 in (2, 3, 4, 6):
        for s0 in (1.5, 2.0, 2.5, 3.0):
            s = np.mean([stats.t.logpdf(x[:, n], d, m, sc).mean() for n in (0, 1, 3, 6) for m, sc, d in [bayes(x[:, :n], t, nu0, s0)]])
            if best is None or s > best[0]: best = (s, nu0, s0)
    _, nu0, s0 = best; print('  chosen nu0=%d s0=%.1f' % (nu0, s0))
    for world in ('base', 'steady', 'drift', 'delays', 'erratic'):
        x, t = people(N, 13, 99, world)
        print(f'\n{world}: mean error in days (and % within 2 days)')
        print('  past |  28 always | old weighted |    average |   median   |   Oryvi    | 80% range holds | width')
        for n in (0, 1, 2, 3, 6, 12):
            y, h = x[:, n], x[:, :n]
            cols = [np.full(N, 28.)] + ([t]*3 if n == 0 else [recency(h), h.mean(1), np.median(h, 1)])
            m, sc, d = bayes(h, t, nu0, s0); q = stats.t.ppf(.9, d)*sc
            lo, hi = np.floor(m-q+.5), np.ceil(m+q-.5)
            cols.append(m)
            print('  %4d | ' % n + ' | '.join('%5.2f (%2.0f)' % score(y, c) for c in cols) + ' |       %4.1f%%     | %4.1f' % (((y >= lo) & (y <= hi)).mean()*100, (hi-lo+1).mean()))
