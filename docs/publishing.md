# Before Oryvi goes public

## On your own phone
First run `tools/Test Beta.bat` with the phone unlocked and connected. It covers setup, restoring with a passphrase, logging, reopening, updating, Portuguese, the main screens and random taps, and leaves the beta installed and empty. Results are in `.sync\beta-test.txt`. Then go through this list yourself for the parts it can't do: fingerprint, Drive, reminders, the widget and the recovery key.

The file is `release\Oryvi-….apk`. It sits next to the test version and doesn't share its record. Use made-up dates.

- [ ] It opens, and setup works from start to finish
- [ ] Log a period, close the app completely, open it again: the record is still there
- [ ] Turn on the lock, leave, come back: it asks for your fingerprint
- [ ] Save a backup to Drive. Delete everything. Restore it with the passphrase
- [ ] Delete everything again, and restore it with the recovery key
- [ ] Set the check-in reminder for the next hour: a notification comes
- [ ] Restart the phone: the reminder still comes the next day
- [ ] Add each of the five widgets from Settings: they show the right day, and only a number until "Show more on widgets" is on
- [ ] Tap a face on the Mood widget: today's log opens with it chosen, and nothing is saved until Save
- [ ] Make the PDF for a doctor, and open it
- [ ] Switch to Portuguese, then Hindi, and look through the main screens
- [ ] Import a real Clue, Flo or drip file if you can get one
- [ ] Install the same file again over itself: the record is still there

**Backup, restore and the last line must all work before anyone else gets it.** The others can be listed as known problems.

## The repository

**Check first**
- [ ] The signing key is copied somewhere safe, outside this computer
- [ ] No key, password or real person's data is in the project. `.gitignore` leaves out `private/`, `release/`, `.sync/`, `research/real/` and `research/data/`
- [ ] The report says only what is true about who checked it (Statements, Use of AI)

**The first upload**

The repository is [Marvelousshivam/Oryvi-Native](https://github.com/Marvelousshivam/Oryvi-Native). Inside this folder:

```
git init -b main
git add .
git status
```

Read the list that `git status` prints. It should hold no `.jks` except `app/debug.jks`, nothing from `research/real`, and no `.apk`. Then:

```
git commit -m "Oryvi 2.0.0-beta2"
git remote add origin https://github.com/Marvelousshivam/Oryvi-Native.git
git remote -v
git push -u origin main
```

`git remote -v` must show the new address before you push.

**Automatic builds**

On GitHub, choose Add file, then Create new file. Name it `.github/workflows/build.yml` and paste in [`github/build.yml`](github/build.yml). From then on GitHub tests every change and checks that the app still can't reach the internet. `pages.yml` puts the website online, as described in [`website/README.md`](../website/README.md). The other three files in `docs/github/` are forms for people who report something: add each one as `.github/ISSUE_TEMPLATE/` plus its name.

**Freeze the study's version, before asking for the mcPHASES data**

```
git tag -a engine-3 -m "Prediction version 3, frozen for the mcPHASES test"
git push origin engine-3
```

**Settings on GitHub**
- [ ] Private vulnerability reporting on, under Settings, Security
- [ ] A short description, and topics such as `android`, `period-tracker`, `privacy`, `pcos`

## A permanent link for the report

Zenodo keeps a copy of each release and gives it a DOI.

1. Sign in to [zenodo.org](https://zenodo.org) with GitHub, and switch the repository on.
2. Do this **before** the first release. Zenodo only copies releases made after it's switched on.
3. Check everything first. A published record leaves a trace even if it's removed.

## The release

- [ ] The date in `CHANGELOG.md` is filled in
- [ ] A GitHub release marked "pre-release", with the `.apk`, its `.sha256`, the report as a PDF, and the notes from `CHANGELOG.md`
- [ ] The new version's DOI from Zenodo put in `README.md`, `CITATION.cff` and `tools/site/research.html`. The DOI for every version, `10.5281/zenodo.25589420`, stays the same

## Before the full release, not the beta

- [ ] A doctor, ideally a gynaecologist, has read all 14 health pages
- [ ] People who speak them have checked the translations
- [ ] Imports have worked with real Clue, Flo and drip files
- [ ] TalkBack and 200% text size tried by hand
- [ ] For the Play Store: a privacy policy on a web page, the Health Connect declaration, and 12 testers for 14 days on a new personal account
