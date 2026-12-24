"""Addendum 2, exploratory: what the app would have said to 159 real women, day by day. Writes real/days.md."""
import csv, numpy as np
D = [r for r in csv.DictReader(open('real/days.csv')) if int(r['known']) >= 1]; n = len(D); pc = lambda x: f'{100*x/n:.0f}%'
v = lambda k: [int(r[k].split(';')[0]) for r in D if r[k]]
def row(name, k): a = v(k); return f'| {name} | {pc(sum(x >= 1 for x in a))} | {np.median(a):.0f} | {np.percentile(a, 10):.0f} to {np.percentile(a, 90):.0f} |'
out = ['## Day by day (exploratory)', '', f'The same women, logging their real bleeding records one day at a time: {n:,} cycles after the first, no contradictions on any day.', '',
 '| Reminder | Came before the period | Days ahead, middle | Days ahead, 8 in 10 |', '|---|---|---|---|', row('Old "in 2 days" reminder', 'heads_up_old'), row('New reminder, the day before the range', 'heads_up'), row('Restock the period kit', 'kit_reminders'), '',
 f'- Told they were late during the wait: {pc(sum(int(r["late_days"]) > 0 for r in D))} of cycles.', f'- Asked about a missed period when none was missed: {sum(int(r["asked_missed_days"]) > 0 for r in D)} times.', '',
 'The new reminder was designed after seeing how the old one did on this data, so its figure needs checking on fresh data.', '']
P = [r for r in csv.DictReader(open('real/predictions.csv')) if r['arm'] == 'age']; H = {}
for r in P: H.setdefault(r['person'], {})[int(r['known'])] = int(r['actual'])
R = np.array([(np.std([H[r['person']][i] for i in range(int(r['known']))][-6:], ddof=1), float(r['low']) <= float(r['actual']) <= float(r['high']), float(r['high']) - float(r['low']) + 1, abs(float(r['actual']) - float(r['middle']))) for r in P if int(r['known']) >= 3])
out += ['### Steadier and less steady women', '', 'Grouped by how much their last 6 cycles varied before each prediction, after at least 3 cycles.', '', '| Spread of earlier cycles (SD) | Cycles | Inside the range | Range width, days | Average miss, days |', '|---|---|---|---|---|']
for a, b, t in ((0, 1.5, 'under 1.5 days'), (1.5, 3, '1.5 to 3'), (3, 5, '3 to 5'), (5, 99, '5 or more')):
    w = (R[:, 0] >= a) & (R[:, 0] < b); out.append(f'| {t} | {w.sum()} | {R[w, 1].mean()*100:.0f}% | {R[w, 2].mean():.1f} | {R[w, 3].mean():.1f} |')
open('real/days.md', 'w').write('\n'.join(out) + '\n'); print('\n'.join(out))
