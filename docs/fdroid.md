# Getting into F-Droid

Checked on 25 December 2026. The rules are F-Droid's own: [inclusion policy](https://www.f-droid.org/en/docs/Inclusion_Policy/) and [quick start](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/).

## Where Oryvi stands

| F-Droid asks for | Oryvi |
|---|---|
| A free licence and public code | Yes, GPL-3.0 |
| No tracking, ads or Google services | Yes. No internet permission either |
| Free build tools and libraries | Yes as far as we know. Every library still needs its licence checked by hand |
| An app ID on a domain we own | Yes, `space.oryvi.app` |
| 6 months of public development, or proven users | **Not yet.** Public since 24 December 2026, so about 24 June 2027 unless people are clearly using it sooner |
| Descriptions and pictures in `fastlane/` | Text and icon are there. Pictures come after beta 5 |

IzzyOnDroid, the usual shortcut, doesn't take apps whose code was written with AI. Most of Oryvi's was, and we say so, here and when we apply.

## Steps

1. Keep releasing in public, with a tag for each version.
2. Check that two builds of the same version come out identical. Then F-Droid can publish our signed file, and people can move between GitHub and F-Droid without losing their data.
3. Put pictures in `fastlane/metadata/android/en-US/images/phoneScreenshots/`, with made-up people only.
4. Open a request at F-Droid (`rfp` on GitLab) in June 2027, or earlier if there are clear signs of use. Say up front that most of the code was written with Claude.
5. Add `metadata/space.oryvi.app.yml` in a copy of `fdroiddata`, run their checks, open a merge request, and answer the reviewers.
