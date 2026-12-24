"""Turns the public Marquette University cycle file into the format the study uses, so the same engine can be tested on real people.

1. Open https://epublications.marquette.edu/data_nfp/7 and download the spreadsheet version, "FedCycleData071012 (2).csv", into real/.
2. python real.py "real/FedCycleData071012 (2).csv"

It writes real/cycles.csv. The dataset is by Fehring (2012), anonymised, under CC BY-NC-ND 4.0: cite it, don't sell it, and don't publish
changed copies of it. That is why the real/ folder is kept out of git. Report results from it separately from the simulated ones.
"""
import csv, sys

def band(a):
    for top, name in ((20, '<20'), (25, '20-24'), (30, '25-29'), (35, '30-34'), (40, '35-39'), (45, '40-44'), (50, '45-49')):
        if a < top: return name
    return '50+'

num = lambda s: int(float(s)) if s and s.strip() else None
people, plain = {}, {}
for r in csv.DictReader(open(sys.argv[1], encoding='utf-8-sig', errors='replace')):
    p = r['ClientID'].strip(); q = people.setdefault(p, {'age': None, 'cycles': {}, 'regular': True})
    if num(r['Age']): q['age'] = num(r['Age'])
    if num(r['Breastfeeding']) in (1, 2, 3) or num(r['ReproductiveCategory']) != 0: q['regular'] = False
    # Four women are entered twice. The later copy replaces the earlier one: see protocol.md.
    q['cycles'][num(r['CycleNumber'])] = (num(r['LengthofCycle']), num(r['EstimatedDayofOvulation']), num(r['Group']),
        ';'.join(str(num(v)) for k, v in r.items() if k and k.startswith('MensesScoreDay') and num(v)))
n = 0
with open('real/cycles.csv', 'w', newline='') as f:
    w = csv.writer(f); w.writerow(['person', 'group', 'age', 'cycle', 'length', 'ovulation', 'method', 'plain', 'flow'])
    for p, q in people.items():
        for i, k in enumerate(sorted(q['cycles'])):
            length, ov, method, flow = q['cycles'][k]; n += 1
            w.writerow([p, 'real', band(q['age']) if q['age'] else '', i + 1, length, ov if ov is not None else '', 'monitor' if method == 0 else 'mucus', int(q['regular']), flow])
print(f'{len(people)} people, {n} cycles')
