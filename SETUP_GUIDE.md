# PlotPlan — Setup & Build Guide

**Plot It. Not Procrastinate.**
Adaptive AI student planner built with Kotlin, Jetpack Compose, Material 3, Firebase Auth (Google Sign-In), Cloud Firestore, and Firebase AI Logic (Gemini).

## Features Included
- **30-Second Context Setup & Live AI Plot:** Paste fixed hours and daily goals; Gemini builds realistic time blocks around free spaces adapted to `Low`, `Balanced`, or `Peak` energy.
- **Auto-Reschedule ("Late? Fix"):** Shifts remaining incomplete tasks smoothly without guilt when you snooze or run behind.
- **Streaming AI Coach Chat:** Multi-turn Gemini chat for study roadmaps, breaking down chapters, and anti-burnout coaching.
- **Student-Friendly Plans:** Free Base (`₹0`), Amethyst (`₹99`), Platinum (`₹159`), and Emerald (`₹249`).
- **Physical IRL Pocket Planner (`₹79`):** Order flow with shipping details, 7–10 day delivery confirmation SLA, and notebook code sync.
- **UPI Payment & Mandatory Screenshot Verification:** Defaults to UPI phone `9899999228` with one-tap UPI deep link, QR code display, and required screenshot upload via zero-permission Android Photo Picker.
- **Creator Admin Panel:** Restricted to `sonisumantkumari88@gmail.com` (verified Google sign-in). Update the live UPI phone number, UPI ID, merchant name, QR code image, and delivery text anytime. Receive instant alerts when someone buys a tier or IRL Planner, inspect uploaded payment screenshots, confirm orders (auto-activating paid tiers), and track IRL fulfillment (`Confirmed → Dispatched → Delivered`).
- **Accountability Without Noise:** Shareable streak cards by `@handle` with 100% private tasks by default.

## Project Structure
- `app/src/main/java/com/example/MainActivity.kt` — App Check init, edge-to-edge shell, auth gating, adaptive NavigationBar/Rail.
- `app/src/main/java/com/example/core/` — `AppCheckInit.kt`, `FirestoreErrorHandler.kt`, `ImageUtils.kt`, `NotificationHelper.kt`.
- `app/src/main/java/com/example/data/` — `Models.kt`, `PlotPlanRepository.kt`, `GeminiAiRepository.kt`.
- `app/src/main/java/com/example/ui/` — `AuthComponents.kt`, `PlotPlanViewModel.kt`, `theme/`, and `screens/` (`TodayScreen`, `AiChatScreen`, `PlansAndCheckoutScreen`, `FriendsScreen`, `ProfileAndAdminScreen`).
- `firestore.rules`, `firebase-blueprint.json`, `firestore.test.js` — Hardened security rules and tests.

## How to Set Up & Build Locally
1. **Prerequisites:** Install Android Studio (latest stable) with JDK 17+ and Android SDK 37.
2. **Open Project:** Open this root folder in Android Studio and let Gradle sync.
3. **Firebase Configuration:**
   - The app is already wired to Firebase project `gen-lang-client-0340996091` via `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`.
   - Deploy `firestore.rules` if you modify them: `firebase deploy --only firestore:rules`.
   - Ensure your debug/release signing keystore SHA-1 and SHA-256 are registered under Project Settings → Your apps in Firebase Console so Google Sign-In works on your own builds.
4. **Build APK for Android Download:**
   - **Inside AI Studio:** Click the top-right **Settings / Export** menu → **Generate APK** (or **Export ZIP** / **Push to GitHub**).
   - **Locally with Gradle:**
     - Debug APK: `./gradlew :app:assembleDebug` → output at `app/build/outputs/apk/debug/app-debug.apk`.
     - Release APK: configure signing environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run `./gradlew :app:assembleRelease`.
5. **Run Firestore Security Rules Tests:**
   - Start emulator: `firebase emulators:start --only firestore --project demo-no-project`
   - Run tests: `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`

## Important Note on Push Notifications & Storage
- Order alerts currently trigger both live in-app inside the Creator Admin panel and as local Android notifications when the creator opens the app. For background push notifications when the app is completely closed, configure Firebase Cloud Messaging (FCM) + a Cloud Function trigger on `adminNotifications` in the Firebase Console.
- QR images and payment screenshots are automatically resized and compressed to fit cleanly inside Firestore documents (no extra Firebase Storage billing setup needed).
