# Windows helpers

Double-click the `.bat` files. Each runs the `.ps1` script beside it.

| Double-click | What it does | Script |
|---|---|---|
| **Build Oryvi** | Tests and builds whenever the code changes. Between midnight and 7 am it also tests on a connected phone and runs new simulations until morning. Close its window to stop it | `watch.ps1` |
| **Make Beta** | Makes the signed app in `release/`. The first time, it also makes your signing key. You type the password, and it's never saved | `beta.ps1` |
| **Test Beta** | Tries the signed app on a connected phone, in about 10 minutes. ⚠️ Erases what's logged in the beta, and asks first | `try-beta.ps1` |
| **Run mcPHASES test** | The planned outside test of the prediction. See `research/plan-mcphases.md` | `outside.ps1` |

Results go to `.sync/` in the project folder, which git ignores.

**Switches for the builder.** To test on the phone in the daytime, run it from a terminal with `-Phone`. Two more switches are empty files in `.sync/`:

| File | Effect |
|---|---|
| `people-only` | Phone tests skip the walk through every screen and spend their time on random taps and made-up people |
| `pictures` | Overrides `people-only`, so the walk runs and saves its pictures |

`site/` is separate: it makes the reading pages of the [website](../website/README.md), and `readme_art.py` there draws the banner, buttons and chart in the main README.

None of these scripts unlocks a phone or takes over the computer's screen.
