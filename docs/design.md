# Oryvi: design

What we're building and why is in [plan.md](plan.md).

## 1. The idea

**A lotus on a night pond.** It's a closed bud during the period, opens as ovulation approaches, and folds again afterwards. A ring of beads around it is the cycle, one bead per day. Drag, and the pond turns to bring that day to the front.

### Is the lotus a mistake?

Research found people dislike period apps that put pink and flowery looks before function. So the lotus has to earn its place:

1. **It's a reading, not a decoration.** How open it is, its colour and the bead at the front all carry information. No other flower or petal appears in the app apart from the logo.
2. **The words come first.** "Day 12" and the next period range make sense with the lotus covered up.
3. **It can be turned off.** Settings → Display → Plain home keeps the ring and removes the flower.
4. **It isn't pink by default.** The base is deep plum or pale lilac. Pink means one thing: bleeding.

## 2. Principles

1. **Say how sure.** Always a range, never a lone date.
2. **Never scold.** Late, irregular and unlogged are normal words here.
3. **One thing per screen.** One question in setup, one main button.
4. **Logging is always one tap away.** From every screen, through the floating pill.
5. **Quiet everywhere else.** The lotus is the only showpiece.
6. **Safe over a shoulder.** Notifications, the app switcher and the icon give nothing away.

## 2b. Logo

A lotus in its ring of days, the same picture as the home screen. The beads grow towards the front, where today is. Chosen by Shivam on 24 December 2026 from four options.

- One drawing for everything: `ic_lotus.xml` in the app, `docs/logo.svg` outside it. The gaps are cut out, so it needs no matching background.
- App icon: on Pond dark (`#1B1230`). Android's themed icons use its outline in one colour.
- Never smaller than 24 px. Leave a bead's width of space around it.

## 3. Colour

| Name | Night | Day | Use |
|---|---|---|---|
| Pond | `#1B1230` | `#F3EEF8` | Background |
| Bank | `#241A3C` | `#FBF8FD` | Panels |
| Ink | `#F3ECF8` | `#2A1636` | Text |
| Mist | `#BFB2D0` | `#655574` | Secondary text |
| Petal | `#F7A1B5` | `#9A3568` | Buttons and links |

**Phases.** Colour is never the only signal; the name is always written too.

| Phase | Colour |
|---|---|
| Period or bleed | `#E56B93` |
| Follicular | `#3FB98A` |
| Around ovulation | `#F0B43C` |
| Early luteal | `#A78BFA` |
| Late luteal | `#7F8BF2` |
| Late | `#C58BB4` |
| Between bleeds (hormonal birth control) | `#8FA3C8` |

## 4. Type and shape

**Poppins**, one family. Its round letters suit the beads, and it includes Devanagari for Hindi.

| Role | Size / line | Weight |
|---|---|---|
| Day | 48 / 54 | Light |
| Screen title | 28 / 36 | Light |
| Section | 20 / 28 | Medium |
| Row title | 16 / 24 | Medium |
| Body | 16 / 25 | Regular |
| Secondary | 14 / 22 | Regular |

Sentence case everywhere. Side margins 22, gaps in steps of 4. Panels have 16 corners, chips and buttons are full pills, and the flow slider has 26. Touch targets are at least 48.

## 5. Screens

### Setup
One question per screen, left-aligned, main button at the bottom, "Skip" beside it. A thin line shows progress. The lotus at the top opens a little more with each answer, so finishing feels like it blooms.

    ┌────────────────────────┐
    │ ▬▬▬▬▬▬────────────     │  progress
    │        (lotus)         │
    │ How regular are you?   │  title
    │ This sets how wide     │  why we ask
    │ your range should be.  │
    │ ( Pretty regular    )  │
    │ ( Varies a bit      )  │
    │ ( Varies a lot      )  │
    │ [        Next        ] │
    │          Skip          │
    └────────────────────────┘

Each question has one line saying **why we ask**. If it can't be written, the question shouldn't be there.

### Floating pill
Navigation floats over the content instead of sitting in a bar. Four icons, and the open tab stretches to show its name. A separate round button beside it logs today from any screen. Above 130% text size the name is dropped so the pill always fits, and screen readers still hear every name. Each screen leaves 104 of space at its end so nothing hides behind it.

### Home

    ┌────────────────────────┐
    │         Day 12         │
    │    Around ovulation    │
    │        (lotus)         │
    │  ∘ ∘ • • • ◉ ∘ ∘ ∘ ∘   │  beads
    │      Back to today     │  only after dragging
    │ ┌────────────────────┐ │
    │ │ Next period likely │ │
    │ │ 6 to 12 Jan        │ │
    │ │ How sure, and why  │ │
    │ └────────────────────┘ │
    │ ┌────────────────────┐ │
    │ │ How's today?       │ │
    │ │ (Headache)(Fatigue)│ │  tracked symptoms, saved on tap
    │ │ [   Log today    ] │ │
    │ └────────────────────┘ │
    │ (  My period started ) │  only when plausible
    └────────────────────────┘

| State | Headline | Under it | Lotus |
|---|---|---|---|
| Expected | Day 12 | Phase name | By day |
| Could start any day | Day 29 | Days before your period | Nearly closed |
| Late | Day 34 | 5 days later than usual | Bud |
| Past the range, for someone whose cycles vary | Day 51 | a longer cycle this time | Bud |
| Long silence | 75 days | since your last logged period | Bud |
| Birth control | Day 12 | Between bleeds | Half open at most |
| Pregnant or postpartum | Predictions are paused | Why, and how to resume | Half open, no ring |
| Nothing logged | Ready when you are | How to begin | Bud |

**Numbers first.** The first card answers "when?" in days ("In 12 to 16 days"), then dates, then why, in a sentence. One tap opens a bar for each day's chance, and it stays open for people who like it. Tap or slide to read a day: "Tuesday 6 January: 19 in 100". Pale bars fall outside the range. It's the same calculation as the range, so the two can never disagree.

**It knows you.** "Around now, for you" lists what this person logged at the same point in at least 3 past cycles and 60% of the ones they logged then, with one dot per cycle. "In about 3 days" looks ahead. Before ovulation it counts from the last period, after it back from the next one.

**It answers back.** Logging gets a reply only when there's something true to say: a symptom that keeps coming at this time, strong pain, or a hard mood. No praise for logging, no streaks.

**Being late is said calmly.** The big number stays "Day 34". The explanation comes straight after the dates, not at the bottom.

**Plain words.** "Days before your period", not "late luteal phase". A greeting by time of day, with a name if one was given. Names stay on the phone.

Long silence used to say "Day 101", which looked like a fault to the first person who saw it. It now counts days *since* something.

Cards that come and go: the period kit (from 5 days before the earliest likely day), "Remind me to change in" (bleeding days only), at most one health note, and one page worth reading.

### Health pages
One list, one page at a time, over the whole screen. What needs help straight away comes first, in its own colour. Then plain facts, then "Talk to a doctor if", then "Pass it on" (share or save a leaflet), then sources. They never say what someone has.

### Logging sheet
Flow, mood, symptoms, pain, medicine, note, Save. Pain stays grey and empty until it's touched, so an untouched slider is never saved as "no pain". Flow is a vessel that fills from the left as you drag or tap. Tracked symptoms come first; the rest sit behind "Show all".

When "Temperature and ovulation tests" is on, both come after pain. A number that can't be a body temperature is refused before saving, and both °C and °F are understood.

Moods are faces drawn for Oryvi, four to a row. The chosen one grows a little and its expression with it. Each has its name underneath, so nobody has to guess.

### Calendar
Filled circle for bleeding (stronger means heavier), dashed ring for predicted, pale gold for the fertile estimate, dot for notes. Tapping a day opens its details right under that week.

### Patterns
Three large numbers first: usual cycle, shortest and longest, days of bleeding. Then past cycles as bars, bleeding in pink at the start. Tap one to leave it out of predictions. Below that: each past prediction as a bar with a dot where the period really came (open when it missed), symptoms that keep coming back (one dot per cycle), and the PDF for a doctor. It stays silent rather than guess: a symptom needs at least 3 cycles before it's mentioned.

"Your body through the cycle" puts three of the person's own averages side by side: period, before ovulation, after ovulation. No arrows, no colours for better or worse, and a line saying small differences are often chance.

### Marking a period
"Mark period days" under the calendar turns every past day into an outlined circle. The first tap fills in a whole period, later taps add or remove one day, and nothing is saved until Save.

### Widget
Only the day number, on a plain dark tile. Words are off until switched on in Settings, and always off while the app lock is on.

### Settings
Your cycle, About you (every setup answer), Privacy, Backup, Reminders, Display, Delete everything.

### On its side
Home splits in two: pond on the left, cards on the right. Everything else keeps to a column of 560 so lines stay readable.

### Kept quiet
- When someone's range is wider than 12 days, home says "of about 37 days" instead of naming a phase nobody can know.
- Fertile days are the faintest mark in the calendar, and hidden when the estimate is wider than 18 days.
- When a period is late, the card says when the usual range ended. It doesn't mention steadiness or past accuracy.
- There is one main button, the **+**. Everything else that logs is a chip or a link.

## 6. Motion

| What | How | Why |
|---|---|---|
| Lotus opening | Follows the day exactly. Unfolds once when the app opens, 1.1 s | It's the data |
| Logging something | One ripple crosses the pond, 1.2 s | Says "saved" without words |
| Changing tab | Slides a little the way you went, 320 ms | Keeps your sense of place |
| Turning the pond | Follows the finger, springs to the nearest day, a tick per day | Feels like an object |
| Sway and ripples | 14-second loop, barely there, drawn 24 times a second to save battery | Alive, not busy |
| Phase colour | 500 ms fade | Marks the change |
| Flow filling | Low, bouncy spring with a wave | Makes a dull task pleasant |
| Chip chosen | Small spring from 95% to 100% | Confirms the tap |
| Pill tab | Name slides open with a soft spring | Shows where you are |
| Cycle bars | Grow from the left once, 600 ms | Draws the eye to length |
| Calendar day | Expands in place | Keeps the month in view |

With Reduce motion on, or the phone's "Remove animations" setting: no sway, ripples or bloom animation. Dragging still works.

## 7. Words

| Say | Not |
|---|---|
| Next period likely 6 to 12 Jan | Your period arrives on 9 Jan |
| 5 days late | Overdue! |
| Your cycles vary quite a bit, so this is a wide range | Irregular cycle detected |
| It's worth mentioning to a doctor | Abnormal |
| Possible fertile days | Safe days, unsafe days |
| Something is coming up in 2 days | Your period is due |

No exclamation marks, no emoji, no "girl", "ladies" or "she". Health notes always follow the same order: what we noticed, that it's often nothing, then what to do.

### Languages
Oryvi starts in the phone's language when it knows it. Each language is listed by its own name, on the first screen and in Settings. There are eight. The first three points were decided for Hindi, and the same care goes into the others.

- Simple everyday words, and the English ones people really use: पीरियड, ऐप, बैकअप.
- "Bleed" is रक्तस्राव, so it takes the same grammar as पीरियड and fits the same sentences.
- Written to avoid सकता or सकती about the reader wherever possible.
- New text goes in English inside `tr("…")`, with its translation in each of the seven files in `core/src/main/resources/lang/`. A test fails if one is missing.

## 8. Accessibility

- The lotus works as a slider for TalkBack: "Day 12. Around ovulation."
- Calendar days read their date, log and prediction.
- Text contrast of at least 4.5 to 1 in both themes.
- Works at 200% text size, by scrolling rather than cutting off.
- Everything that can be dragged can also be tapped.

## 9. Check before shipping a screen

1. Can you tell what it says with the lotus hidden?
2. Is there one obvious thing to do?
3. Does it admit what it doesn't know?
4. Would you be fine with someone reading it over your shoulder?
5. Does it work in Hindi-length text, at 200%, in both themes?
