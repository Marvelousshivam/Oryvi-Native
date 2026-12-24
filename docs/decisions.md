# Why Oryvi is the way it is

Short notes on the choices that shaped it, so nobody has to guess later or undo one by accident. Dates are 2026.

## What it stands for

**No disguise (23 December).** Other private trackers can pose as a to-do list. We built that, and took it out the same evening. Hiding a period app treats periods as something shameful. Privacy comes from the lock, the encryption, and letting each person choose how plainly reminders speak.

**Ranges, not dates.** One date looks sure of itself and is usually wrong. A range with a chance for each day is true, and people can plan with it.

**It says what it doesn't know.** The home screen shows how its last guesses turned out. The report says where the ranges are too narrow.

**Never "late" when cycles vary.** For people with PMOS, irregular cycles, perimenopause, or under 18, Oryvi says "a longer cycle this time". For them, "late" would often be wrong, and frightening.

**Not planned:** accounts, ads, social features, and AI chat, which would need the internet.

## How it's built

**No internet permission.** It's the one privacy promise anyone can check for themselves, in Android's own app settings.

**Native Kotlin, not the old web app.** The old version needed an account and a server. This one was written from scratch.

**The maths sits apart from Android.** So it can be tested in seconds, and the study runs the same code that ships.

**Predictions are never saved.** They're worked out from the logs each time. Correct an old date and everything after it is right again.

**One small file, not a database.** A few years of logs is a small record. One file is easy to encrypt whole, back up and restore.

**A passphrase and a recovery key.** Nobody can reset a passphrase we never see, so there has to be a second way in.

**GPL-3.0 (23 December).** Anyone can check, change and share Oryvi, and changed copies stay open too.

## The prediction

**Three kinds of person at once: steady, ordinary, irregular.** One starting guess can't suit all three. The app weighs them by how well each explains the cycles so far.

**It asks about PMOS and irregular cycles.** In simulations, one question moved early ranges from holding 67% to 82%, with an aim of 80%.

**Fertile days are shown as a wide range, or not at all.** Counting days can't find ovulation closely. A narrow window would be easy to misuse as birth control.

**A pattern needs evidence.** The first version of the symptom reminder would have fired in 72% to 100% of cycles for symptoms logged at random. The one that shipped fires in 2% to 8%.

**Tried and dropped,** with the numbers in [`research/tuning.md`](../research/tuning.md): other starting spreads that scored better overall but hurt irregular beginners, a stricter luck test that hid too many real patterns, and asking "do your cycles vary?" later in life.

**Version 3 is frozen for an outside test (24 December).** See [`research/plan-mcphases.md`](../research/plan-mcphases.md). Changes to the maths make version 4, and version 3 must be tagged first.

## The look

**A lotus in a ring of days.** How open it is, its colour, and the bead at the front all carry information. The ring is the calendar, bent into the cycle it really is.

**Logo: option D of four (24 December).** The same picture as the home screen, so the icon and the app belong together.
