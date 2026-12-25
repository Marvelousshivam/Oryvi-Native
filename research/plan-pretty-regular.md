# Plan: a sharper start for people who say "Pretty regular"

Written 25 December 2026, 02:12 IST, before any mix was scored on this question. Written by Claude overnight; not published beforehand.

## The question

Setup asks how regular someone's cycles are. "Varies a lot" already changes the prediction. "Pretty regular" changes nothing. If it started with a mix that expects steadier cycles, would the first ranges be narrower and still hold?

## The honest problem

No file we have records what a woman would have answered. So a stand-in is used, taken only from cycles that aren't scored:

- Women with at least 8 cycles in a row. Cycles 1 to 5 are scored. Cycles 6 and later decide the group.
- **Would say regular:** the longest and shortest of cycles 6 onwards differ by 7 days or less.
- **Would be wrong to say it:** the rest. In life some people will say "Pretty regular" and be mistaken, so they have to stay safe too.

## Data

Marquette women are split in two by a hash of their number (SHA-256, even or odd). Mixes are chosen on the first half only. The second half and Utah are scored once, with the one chosen mix. Both files were already used today to test engine 3 and another idea, so this is a second look, not a fresh test. Simulated people with irregular cycles or PMOS, made with new seeds, stand in for people who say "Pretty regular" and don't know about their PMOS.

## Choosing

300 mixes of the same three kinds and two speeds. The winner has the lowest interval score (80% range) on cycles 2 to 5 of the first half, with the regular group counted for 85% and the mistaken group for 15%. It must first pass, on the first half and on simulated people: mistaken group inside at least 70%, and no simulated group more than 5 points less inside than with engine 3.

## Kept only if all of these hold

1. Second half, regular group, cycles 2 to 5: better score, with a 95% interval (2,000 bootstrap samples of women) that leaves out zero. Utah: better too.
2. Regular group inside the range at least 80% in both.
3. Range narrower by at least half a day on average in both. Less than that isn't worth a new engine.
4. Mistaken group: inside at least 70% in both, and score no more than 0.5 worse than with engine 3.
5. New simulated people with PMOS or irregular cycles: inside no more than 5 points lower than with engine 3 over a whole record.

If any fails, engine 3 stays as it is. Even if all hold, engine 3's files stay frozen until the outside test is done, and any change would be engine 4.
