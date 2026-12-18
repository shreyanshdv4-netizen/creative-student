# Creative Student

**Creative Student** is an AI-powered personal teacher and interactive study companion for Android built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, and Firebase AI Logic (Google Gemini + App Check).

## Features

- **Home Dashboard**: Welcome header, daily learning goal tracker, daily streak counter, quick search with search history, Continue Learning, recently studied topics, recommended topics, and quick access to Practice Mode and AI Personal Teacher.
- **AI Topic Explainer (Learn)**: Enter any subject or concept with Beginner / Intermediate / Advanced difficulty to generate a complete structured lesson (Introduction, Simple Explanation, Step-by-Step Learning, Real-Life Examples, Important Points & Vocabulary & Formulas, Revision Summary, and contextual Ask AI Teacher). Every lesson is cached locally in Room for full offline access.
- **Practice Question Generator (Practice)**: Generate custom quizzes across MCQ, True or False, Fill in the Blanks, Short Answer, Long Answer, and Application-Based formats with Easy / Medium / Hard / Mixed difficulty and selectable question count. Includes AI-assisted evaluation, weak-concept identification, answer explanations, and offline retakes of downloaded quizzes.
- **AI Personal Teacher**: Dedicated streaming AI chat with difficulty controls, Hint Mode (guides with hints before revealing answers), quick study prompts, and topic context.
- **Progress Dashboard**: Live charts for Weekly Learning Activity, Correct vs. Incorrect accuracy, Improvement Over Time, Subject-Wise Performance, and Weak Topics with one-tap review.
- **Profile, Library & Settings**: Editable student profile, Personal Notes (CRUD), Bookmarks, Favorites, Learning & Search History, Light/Dark/System theme switcher, Daily Study Reminders, Reset Learning Progress, and Privacy Info.

## Secure Gemini AI Configuration (Zero API Keys in APK)

Creative Student connects to Google Gemini through **Firebase AI Logic** (`Firebase.ai`) protected by **Firebase App Check**:
- No Gemini API key is ever bundled inside the APK or `.env`.
- Debug builds use `DebugAppCheckProviderFactory` (with synchronous debug token persistence via `configureAppCheck(this, intent)` in `MainActivity.onCreate()`).
- Release builds use `RecaptchaAppCheckProviderFactory` backed by `recaptcha_site_key` in `app/src/main/res/values/firebase_applet_config.xml`.
- Primary model: `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic split-timeout failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).

## Local Database Schema (Room)

8 persistent SQLite tables stored in `creative_student.db`:
1. `students`
2. `learning_topics`
3. `lessons`
4. `quiz_questions`
5. `quiz_results`
6. `saved_notes`
7. `bookmarks`
8. `learning_history`

## Building & Testing Locally

Run unit & Robolectric tests:
```bash
./gradlew :app:testDebugUnitTest
```

Build the debug APK:
```bash
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

Build the release APK (requires signing environment variables `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`):
```bash
./gradlew :app:assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`

## Installing the APK on Android

1. Transfer the generated APK to your Android phone (or download it from AI Studio's Export / APK menu).
2. Open the APK file on your Android device and allow installation from your browser/file manager if prompted.
3. Launch **Creative Student** from your home screen.
