# Helping with Oryvi

Rules that don't bend:

1. **No internet permission.** The build fails if one appears.
2. **Nothing is written to Health Connect**, and notifications and the widget stay vague unless the person chose plain words.
3. **Show ranges, not certainty.** A change to predictions needs the study run again, before and after (`research/README.md`).
4. **Health text needs a source**, and a clinician's review before release.
5. Every new sentence goes in all the files in `core/src/main/resources/lang/`. A test checks this. If you can't write one of them, say so in the pull request.

Run `./gradlew :core:test :app:assembleDebug` before sending a change.

Never attach a real person's cycle data to an issue. Make up an example that shows the same problem.

## Translating

The files in `core/src/main/resources/lang/` hold the English on the left and the translation on the right. Change only the right side. Keep `{0}` and `{1}`, and keep every number exactly as it is: some are doses and hours.

The first versions were written by an AI and need checking by people who speak the language. Fixing one awkward sentence is a real help. For a new language, copy one file, translate it, and add a line to `Language.kt`.
