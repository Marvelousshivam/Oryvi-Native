"""Should older cycles count a little less? Weight = keep ** (cycles ago). keep = 1 is the version in simulate.py."""
import numpy as np
from scipy import stats
import simulate as S

def bayes(h, typical, keep, nu0=2, s0=2.5):
    n = h.shape[1]; m, v = S.prior(typical); w = keep**np.arange(n)[::-1]; N = w.sum()
    c = h.copy()
    if n >= 3:
        med = np.median(h, 1, keepdims=True); mad = 1.4826*np.median(abs(h-med), 1, keepdims=True)
        lim = 2.5*np.sqrt((nu0*s0**2 + n*mad**2)/(nu0+n)); c = np.clip(h, med-lim, med+lim)
    xb = (c*w).sum(1)/N; nu = nu0 + N - 1
    s2 = (nu0*s0**2 + (((h-xb[:, None])**2)*w).sum(1)*(n > 1))/nu; post = 1/(1/v + N/s2)
    return post*(m/v + N*xb/s2), np.sqrt(s2 + post), nu

def sliding(n, k, seed):                       # everyone's usual length slides by up to a day per cycle
    r = np.random.default_rng(seed); x, t = S.people(n, k, seed)
    return np.rint(x + r.uniform(-1, 1, n)[:, None]*np.arange(k)).clip(15, 90), t

if __name__ == '__main__':
    print('average miss in days / how often the 80% range holds, by number of past cycles')
    for name in ('base', 'steady', 'drift', 'delays', 'erratic', 'sliding'):
        x, t = sliding(40000, 13, 77) if name == 'sliding' else S.people(40000, 13, 77, name)
        for keep in (1, .95, .9, .85, .8):
            out = []
            for n in (3, 6, 12):
                m, s, nu = bayes(x[:, :n], t, keep); q = stats.t.ppf(.9, nu)*s; y = x[:, n]
                out.append('%5.2f / %2.0f%%' % (abs(y-np.rint(m)).mean(), ((y >= np.floor(m-q+.5)) & (y <= np.ceil(m+q-.5))).mean()*100))
            print('  %-8s keep %.2f  ' % (name, keep) + '   '.join(out))
