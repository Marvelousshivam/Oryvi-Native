# What knowing ovulation adds

The 159 real women, 1,357 cycles with a measured ovulation day, after at least 1 logged cycle. Both rows look ahead from the same day, the one after ovulation. **Exploratory**: the size of one person's luteal variation (2 days) was chosen on this same data. Brackets are 95% intervals.

| | Average miss, days | Within 1 day | Within 2 days | Inside the range (aim 80%) | Range width, days |
|---|---|---|---|---|---|
| Dates only | 2.04 (1.84 to 2.25) | 50% | 71% | 90 (88 to 91)% | 8.7 |
| Ovulation test logged | 1.37 (1.21 to 1.57) | 70% | 87% | 89 (87 to 92)% | 5.5 |

These women found ovulation with a hormone monitor or by checking mucus every day. Home test strips read once a day may do a little worse, and temperature does worse still: in one study a waking temperature showed the rise in only 23% of cycles that did have ovulation (Zhu 2021, PMC8238491).

## Can a noisy thermometer fool it?

Checked on **made-up** temperatures (`noisy_temperature.py`), 4,000 cycles for each mix of daily noise (0.06 to 0.15 °C), rise (0.2 to 0.4 °C) and skipped days (5% to 25%), with slow drift and a few feverish days.

- When a rise was found, the day was off by 0.6 days or less on average in most mixes (1.1 at worst), with a spread of 1.4 to 2.8 days. The app assumes 2.0.
- It was found in 11% to 83% of cycles. The rest stay with plain dates.
- In cycles with no ovulation, it was fooled in 2% to 9%. So the app always leaves some room for a wrong sign, more for temperature and for tests with PMOS, and goes back to plain dates if no period follows. The 2% (15% with PMOS) it assumes for false tests is our own cautious guess, not a measured figure.
