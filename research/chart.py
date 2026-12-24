"""Figure 1: does the 80% range hold for people with PMOS? Reads data/predictions.csv."""
import csv, numpy as np, matplotlib; matplotlib.use('Agg'); import matplotlib.pyplot as plt
R = [r for r in csv.DictReader(open('data/predictions.csv')) if r['group'] == 'pmos' and r['arm'] in ('age', 'age+pmos')]
plt.rcParams.update({'font.family': 'DejaVu Sans', 'font.size': 11}); fig, ax = plt.subplots(figsize=(8, 4.8), dpi=200, facecolor='#fcfcfb'); ax.set_facecolor('#fcfcfb')
ax.axhline(80, color='#8a8984', lw=1, ls=(0, (4, 3)))
for arm, c, name, dy in (('age+pmos', '#2a78d6', 'App told about PMOS', 5), ('age', '#eb6834', 'App not told', -7)):
    v = [np.mean([float(r['low']) <= float(r['actual']) <= float(r['high']) for r in R if r['arm'] == arm and int(r['known']) == k])*100 for k in range(13)]
    ax.plot(range(13), v, color=c, lw=2, marker='o', ms=7, mec='#fcfcfb', mew=1.5, label=name, solid_capstyle='round')
    ax.annotate(f'{v[1]:.0f}%', (1, v[1]), (0, 11 if dy > 0 else -19), textcoords='offset points', ha='center', color='#0b0b0b', fontsize=11)
    ax.annotate(f'{v[12]:.0f}%', (12, v[12]), (0, 11 if dy > 0 else -19), textcoords='offset points', ha='center', color='#0b0b0b', fontsize=11)
ax.annotate('aim: 80%', (12.35, 80), (6, 0), textcoords='offset points', va='center', color='#52514e', fontsize=10, annotation_clip=False)
ax.set(ylim=(0, 100), xlim=(-.4, 12.4), xticks=range(13), yticks=range(0, 101, 20), xlabel='Cycles already logged'); ax.set_yticklabels([f'{t}%' for t in range(0, 101, 20)])
ax.grid(axis='y', color='#e4e3df', lw=.8); ax.set_axisbelow(True); ax.tick_params(length=0, colors='#52514e'); ax.xaxis.label.set_color('#52514e')
for s in ax.spines.values(): s.set_visible(False)
fig.text(.065, .955, 'Knowing about PMOS keeps early predictions honest', fontsize=14, weight='bold', color='#0b0b0b', va='top')
fig.text(.065, .895, 'How often the next period came inside the range Oryvi showed. 2,000 simulated people with PMOS.', fontsize=10, color='#52514e', va='top')
ax.legend(loc='lower right', frameon=False, labelcolor='#0b0b0b', bbox_to_anchor=(1, .06)); fig.subplots_adjust(left=.065, right=.9, top=.83, bottom=.13)
fig.savefig('figure-1-pmos.png')
