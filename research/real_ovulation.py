"""Addendum 4, exploratory: how much a known ovulation day helps, on real cycles. Writes ovulation.md."""
import csv, numpy as np
R = [r for r in csv.DictReader(open('real/after-ovulation.csv')) if int(r['known']) >= 1]
def boot(v, ids, B=1000):
    _, i = np.unique(ids, return_inverse=True); s, n = np.bincount(i, v), np.bincount(i); k = np.random.default_rng(3).integers(0, len(s), (B, len(s))); m = s[k].sum(1)/n[k].sum(1)
    return v.mean(), *np.percentile(m, [2.5, 97.5])
out = ['# What knowing ovulation adds', '', f'The 159 real women, {len(R)//2:,} cycles with a measured ovulation day, after at least 1 logged cycle. Both rows look ahead from the same day, the one after ovulation. **Exploratory**: the size of one person\'s luteal variation (2 days) was chosen on this same data. Brackets are 95% intervals.', '',
       '| | Average miss, days | Within 1 day | Within 2 days | Inside the range (aim 80%) | Range width, days |', '|---|---|---|---|---|---|']
for t, n in (('0', 'Dates only'), ('1', 'Ovulation test logged')):
    S = [r for r in R if r['told'] == t]; y, m, lo, hi = (np.array([float(r[k]) for r in S]) for k in ('actual', 'middle', 'low', 'high')); e = abs(y - m); ids = [r['person'] for r in S]; f = lambda x, s=100, d=0: '%.*f (%.*f to %.*f)' % (d, x[0]*s, d, x[1]*s, d, x[2]*s)
    out.append(f'| {n} | {f(boot(e, ids), 1, 2)} | {(e <= 1).mean()*100:.0f}% | {(e <= 2).mean()*100:.0f}% | {f(boot(((y >= lo) & (y <= hi))*1., ids))}% | {(hi - lo + 1).mean():.1f} |')
out += ['', 'These women found ovulation with a hormone monitor or by checking mucus every day. Home test strips read once a day may do a little worse, and temperature does worse still: in one study a waking temperature showed the rise in only 23% of cycles that did have ovulation (Zhu 2021, PMC8238491).']
out += ['', '## Can a noisy thermometer fool it?', '', 'Checked on **made-up** temperatures (`noisy_temperature.py`), 4,000 cycles for each mix of daily noise (0.06 to 0.15 °C), rise (0.2 to 0.4 °C) and skipped days (5% to 25%), with slow drift and a few feverish days.', '',
        '- When a rise was found, the day was off by 0.6 days or less on average in most mixes (1.1 at worst), with a spread of 1.4 to 2.8 days. The app assumes 2.0.', '- It was found in 11% to 83% of cycles. The rest stay with plain dates.', '- In cycles with no ovulation, it was fooled in 2% to 9%. So the app always leaves some room for a wrong sign, more for temperature and for tests with PMOS, and goes back to plain dates if no period follows. The 2% (15% with PMOS) it assumes for false tests is our own cautious guess, not a measured figure.']
open('ovulation.md', 'w').write('\n'.join(out) + '\n'); print('\n'.join(out))
