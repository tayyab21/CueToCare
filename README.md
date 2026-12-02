# CueToCare

Android app for NCLEX-RN exam practice. Kotlin + Jetpack Compose, works fully offline.

> Independent educational material. Not affiliated with or endorsed by NCSBN. "NCLEX" is a registered trademark of NCSBN.
> All questions are currently **beta**: they have not yet been reviewed by a licensed RN educator.

## What's in the app

| Mode | What it does |
|---|---|
| Practice by category | All questions, or one NCLEX category. Answer and rationale shown after each question. |
| Timed quiz | 10–100 random questions, 72 s each, results at the end. |
| Mock exam | 85 questions weighted by the 2026 NCLEX-RN Test Plan, 2 min each, results at the end. Not adaptive (yet). |
| Review mistakes | Every question you last got wrong. |
| Bookmarks | Questions you saved with ☆. |
| My progress | Accuracy per category (weakest first) and recent sessions. |

Every question in the bank is available in every mode. Progress is stored only on the phone.

## Repository layout

```
app/                     Android app (Kotlin, Compose)
  src/main/assets/questions.json   bundled question bank (generated)
content/questions.json   same file, for over-the-air updates (generated)
question-bank/           source of truth for all questions
  authoring/batch_001/   full NGN-format items (B001)
  authoring/mcq_NNN/     multiple-choice batches
  tools/                 validators and exporters
  docs/FOUNDATION.md     blueprint, validation framework, roadmap
tools/build_content.py   turns the question bank into the app's questions.json
.github/workflows/       CI: validate questions, build APKs, publish releases
```

## Adding a new batch of questions

1. Add the batch files under `question-bank/authoring/mcq_NNN/`.
2. Increase `CONTENT_VERSION` in `tools/build_content.py`.
3. Run `pip install jsonschema reportlab && python3 tools/build_content.py`.
4. Commit and push. CI validates the questions and builds a new APK.

## Getting the APK

- **Every push to `main`:** open the repo's **Actions** tab → latest "Build CueToCare" run → download the `CueToCare-…` artifact (zip containing the APK).
- **Releases:** every push to `main` publishes a beta release with the APK attached (see the repo's **Releases** page). Pushing a tag such as `v1.0.0` publishes a full release.

Install on a phone: open the APK and allow "Install unknown apps" for your browser or file manager.

## Question updates without reinstalling (optional)

The app checks `CONTENT_URL` on start and downloads `questions.json` if its `version` is higher than the bundled one.
This repository is private, so its files are not publicly downloadable. To turn this on, host `content/questions.json`
at a public URL (for example a separate public repo or GitHub Pages), then set a repository variable
**Settings → Secrets and variables → Actions → Variables → `CONTENT_URL`** and rebuild.

## Before publishing on Google Play

- Create a release keystore and configure signing (release builds currently use the debug key, which Play will not accept).
- Build an `.aab` (`./gradlew bundleRelease`) and upload it in the Play Console with your developer account.
- Add a privacy policy (the app stores progress locally and makes no other network calls than the optional content check).
- Complete RN-educator review of the questions.

## Build locally

Android Studio (Ladybug or newer), JDK 17: open the folder and run the `app` configuration, or `./gradlew assembleDebug`.
