# QUIZLY — Native Android Studio App

QUIZLY is a role-based AI quiz platform built in Kotlin and Jetpack Compose (Material 3) with Firebase Authentication, Cloud Firestore, Firebase App Check, and Firebase AI Logic (Gemini).

## Opening in Android Studio

1. Open this repository root folder directly in **Android Studio**.
2. Wait for Gradle Sync to finish (`compileSdk = 36`, `minSdk = 26`, JDK 17).
3. Ensure `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` are present (pre-configured for the project).
4. Run the `app` configuration on an Android emulator or physical device (with Google Play Services for Google Sign-In via Credential Manager).

## Architecture & Modules

- `app/src/main/java/com/example/MainActivity.kt` — App Check initialization (`configureAppCheck`), edge-to-edge theming, Credential Manager auto-sign-in, `quizly://join` deep-link handling, and role-scoped routing.
- `app/src/main/java/com/example/firebase/` — Firebase App Check initialization and named-database Firestore client (`R.string.firestore_database_id`).
- `app/src/main/java/com/example/data/` — `AuthRepository` (Google Sign-In + Firestore profiles), `QuizRepository` (atomic quiz/join-code writes, snapshot listeners, submissions), and `AiQuizRepository` (Firebase AI Logic quiz generation from PDF/PPT/PPTX/notes, single-question regeneration, and semantic short-answer grading).
- `app/src/main/java/com/example/ui/` — Jetpack Compose screens preserving the Neutral Landing, Student Arctic Harbor Blue, and Teacher Deep Navy & Crimson visual identities, including interactive Guest Demo, Quiz Generator, Quiz Editor, Live Preview, Share Sheet, Class Analytics with CSV export, Student Quiz Runner, and Results.
- `firestore.rules` & `firestore.test.js` — Zero-trust Firestore security rules and local emulator verification suite.
