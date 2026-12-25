"""Prepares two public files for the test in plan-new-real-data.md, so the app's own engine can be run on them.

Put both files in one folder OUTSIDE this repository, then: python new_women.py FOLDER
  CrMcyclelength_share.csv           University of Utah, doi 10.7278/S50d-4gxs-s4hj
  legacy_charts_cleaned_noPHI.xlsx   Marquette University, epublications.marquette.edu/data_nfp/13
It writes cycles-utah.csv, cycles-marquette.csv and cycles-marquette-all-gaps.csv there. For each, run StudyTest in core with
ORYVI_STUDY=<file> ORYVI_ARMS=age ORYVI_STUDY_OUT=<file>.predictions.csv, then report_new_women.py FOLDER.
"""
import csv, sys, zipfile, datetime as dt, xml.etree.ElementTree as ET
F = sys.argv[1].rstrip('/\\') + '/'

def longest(lengths):
    best, run = [], []
    for v in lengths + [None]:
        if v is None:
            if len(run) > len(best): best = run
            run = []
        else: run.append(v)
    return best

def save(name, people):
    with open(F + name, 'w', newline='') as f:
        w = csv.writer(f); w.writerow(['person', 'group', 'age', 'cycle', 'length'])
        for p, (age, run) in people.items():
            for i, n in enumerate(run): w.writerow([p, 'real', age, i + 1, n])
    print(name, len(people), 'women', sum(len(r) for _, r in people.values()), 'cycles')

# Utah. A missing cycle number or a pregnancy breaks the run.
band = lambda a: next((n for t, n in ((20, '<20'), (25, '20-24'), (30, '25-29'), (35, '30-34'), (40, '35-39'), (45, '40-44'), (50, '45-49')) if a < t), '50+')
rows = {}
for r in csv.DictReader(open(F + 'CrMcyclelength_share.csv', encoding='utf-8-sig')): rows.setdefault(r['new_id'], []).append(r)
utah = {}
for p, rs in rows.items():
    got, last = [], None
    for r in sorted(rs, key=lambda r: int(r['cycle_number'])):
        n = int(r['cycle_number'])
        if last is not None and n != last + 1: got.append(None)
        v = int(float(r['cycle_length'])) if r['cycle_length'] and r['conception_cycle'] != 'Yes' else 0
        got.append(v if 10 <= v <= 90 else None); last = n
    if longest(got): utah['u' + p] = (band(int(rs[0]['age'])), longest(got))
save('cycles-utah.csv', utah)

# Marquette. The workbook is saved as "strict" Excel, which common readers can't open, so it's read directly.
ns = '{http://purl.oclc.org/ooxml/spreadsheetml/main}'; z = zipfile.ZipFile(F + 'legacy_charts_cleaned_noPHI.xlsx')
words = [''.join(t.text or '' for t in s.iter(ns + 't')) for s in ET.fromstring(z.read('xl/sharedStrings.xml'))]
head, users = None, {}
for _, el in ET.iterparse(z.open('xl/worksheets/sheet1.xml')):
    if el.tag != ns + 'row': continue
    d = {}
    for c in el:
        v = c.find(ns + 'v')
        if v is not None: d[''.join(x for x in c.get('r') if x.isalpha())] = words[int(v.text)] if c.get('t') == 's' else v.text
    el.clear()
    if head is None: head = d; continue
    r = {head[k]: v for k, v in d.items() if k in head}
    start = dt.date.fromisoformat(r['StartDate'])
    if not 2005 <= start.year <= 2019: continue
    end = None if r['EndDate'] == 'NULL' else dt.date.fromisoformat(r['EndDate'])
    flow = [int(r[f'Day{i}'].split(',')[2] or 0) for i in range(1, 11)]
    users.setdefault(r['UserId'], []).append((start, sum(flow), end, any(flow[:3]), r['Pregnancy'] == 'Yes'))
def marquette(rule4):
    out = {}
    for u, cs in users.items():
        day = {}
        for c in sorted(cs, key=lambda c: c[:2]): day[c[0]] = c   # of charts with the same start, the one with most bleeding
        cs = [day[k] for k in sorted(day)]; got = []
        for a, b in zip(cs, cs[1:]):
            n = (b[0] - a[0]).days; chart = (a[2] - a[0]).days + 1 if a[2] else None
            ok = a[3] and b[3] and not a[4] and 10 <= n <= 90
            if rule4: ok = ok and chart is not None and (n - chart <= 7 or chart == 42)
            got.append(n if ok else None)
        if longest(got): out['m' + u] = ('', longest(got))
    return out
save('cycles-marquette.csv', marquette(True)); save('cycles-marquette-all-gaps.csv', marquette(False))
