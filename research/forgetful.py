"""The same simulated people, forgetting to log some periods. Each period start after the first is lost with a 5% chance, so two cycles become one.
Usage: python forgetful.py data/simulated-cycles.csv data/simulated-forgetful.csv SEED"""
import csv, sys
import numpy as np
src, out, seed = sys.argv[1], sys.argv[2], int(sys.argv[3]); rng = np.random.default_rng(seed); P = {}
for r in csv.DictReader(open(src)): P.setdefault(r['person'], []).append(r)
with open(out, 'w', newline='') as f:
    w = csv.writer(f); w.writerow(['person', 'group', 'age', 'cycle', 'length', 'merged'])
    for p, rows in P.items():
        kept = []
        for i, r in enumerate(rows):
            if i and rng.random() < .05: kept[-1][0] += int(r['length']); kept[-1][1] = 1
            else: kept.append([int(r['length']), 0])
        for i, (length, merged) in enumerate(kept): w.writerow([p, rows[0]['group'], rows[0]['age'], i + 1, length, merged])
