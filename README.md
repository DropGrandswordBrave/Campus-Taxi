# Campus Taxi

Campus Taxi is the passenger side of a Kotlin Android capstone for Keimyung University. It includes Firebase email/password sign-in, a campus booking flow, an OpenStreetMap raster basemap, dispatcher-updated trip status, local Room history, simulated payment receipts, and a saved larger-text preference. The Android UI is a compact functional adaptation of the instructor’s Figma design, not a pixel-for-pixel reproduction.

## Toolchain

- JDK 17 (Android Studio Gradle JDK or another JDK 17 installation)
- Android SDK Platform 35 and Build Tools
- Gradle wrapper 8.9
- Android Gradle Plugin 8.7.2
- Kotlin and kapt 1.9.24
- compileSdk / targetSdk 35, minSdk 26
- Java and Kotlin bytecode target 17

Open the project in Android Studio and sync Gradle. From PowerShell, run:

~~~
.\gradlew.bat testDebugUnitTest assembleDebug
~~~

On macOS/Linux, run:

~~~
./gradlew testDebugUnitTest assembleDebug
~~~

The debug APK is written to app/build/outputs/apk/debug/app-debug.apk.

## Firebase setup

1. Create a Firebase project and register an Android app with package edu.kmu.campustaxi.
2. Enable Email/Password under Firebase Authentication.
3. Create a Realtime Database in locked mode.
4. Copy firebase.properties.example to the untracked root file firebase.properties. Fill these values without quotes:
   - API_KEY: copy api_key.current_key exactly from the edu.kmu.campustaxi client in the same Android google-services.json as APP_ID. Capitalization matters.
   - APP_ID: the Android app’s App ID / mobilesdk_app_id.
   - PROJECT_ID: the Firebase project ID.
   - DATABASE_URL: the exact HTTPS URL shown under Realtime Database > Data.
5. Publish the rules in database.rules.json to Realtime Database. They let a signed-in passenger create one owner-scoped request, read that passenger’s requests/trips, and submit a constrained cancellation request. Passengers cannot write trip facts.
6. Sync/rebuild after changing Firebase values. Do not commit firebase.properties, passwords, signing keys, service-account files, or other credentials. The template uses API_KEY; Gradle also accepts FIREBASE_API_KEY (or the FIREBASE_API_KEY environment variable) as a fallback, and trims surrounding whitespace/quotes. APP_ID, PROJECT_ID, and DATABASE_URL are still required in firebase.properties. google-services.json is not required by this project; if another setup auto-initializes Firebase from it, the app reuses that default FirebaseApp only when its API key, app ID, and project ID match the properties file.

Without local Firebase values, the app shows a setup message and cloud sign-in/booking is unavailable. The app does not silently create local-only bookings.

### Troubleshooting sign-in

- Gradle checks API_KEY in the optional gitignored root firebase.local.properties first, followed by API_KEY and FIREBASE_API_KEY in firebase.properties, then the FIREBASE_API_KEY environment variable. The override affects only the API key. Remove it when switching projects or when the main file is corrected. Keep both local files out of Git and submissions.
- If Firebase rejects the key, download the Android configuration again from Project settings > General. Compare the key character for character, including case. Sync, rebuild and reinstall after changes.
- For blocked requests, check [API restrictions](https://firebase.google.com/docs/projects/api-keys) for Identity Toolkit and Token Service. If Android restrictions apply, verify the package and the installed build's signing SHA-1.
- For provider or credential failures, check Authentication > Sign-in method > Email/Password and the user in the same project's Authentication > Users. For connection errors, verify the device clock, internet and DNS.
- The automatic Firebase provider may report missing resource defaults before TaxiApp initializes Firebase explicitly. Check the welcome screen for configuration errors. Realtime Database rules govern data access after authentication.

## Test Account

Create a dedicated classroom account in Authentication > Users or use Create account in the app with a password that meets the project's policy. Registration signs you in. Sign out through Account, then sign in again and confirm Book opens. Use password reset with an inbox you control. Keep passwords out of source control, screenshots and reports.

To get the UID, open Authentication > Users in Firebase Console or open the app’s Account tab. To test dispatch, make a booking, copy its request ID from Book, and have the Firebase Console dispatcher create/update trips/<UID>/<requestId>. Publish database.rules.json first; the passenger app cannot write trip status or fare fields.

## Map and simulation notes

The map uses MapLibre Android SDK 11.8.0 and OpenStreetMap raster tiles at https://tile.openstreetmap.org/{z}/{x}/{y}.png; the basemap needs an internet connection. Keep the visible “© OpenStreetMap contributors” attribution. This tile endpoint is provided for a small classroom demonstration; configure a suitable tile provider for wider/public use and do not promise offline map access.

MapConfig.DEMO stays true for the assessed run. The campus-to-station quote is a 1,250 metre, four-minute schematic line between approximate markers, not road guidance. The app does not request device location. Dispatch is performed manually in Firebase Console. The app can display dispatcher-written status and fare updates. Payment is only marked as simulated and never charges money. No driver app, live traffic, scheduling, ratings, or advanced search is included.

## Local verification

The project’s six JVM tests are in app/src/test/java/edu/kmu/campustaxi/DomainTest.kt. Run them with testDebugUnitTest; run the debug APK build with assembleDebug. An API 35 emulator/device with internet access is needed for the manual map/runtime checks; Firebase Console checks require your configured classroom Firebase project.

On Dec 14, 2026, the JDK 17 debug build passed all nine JVM tests. Email/password sign-in opened Book on an API 37 emulator. The JVM suite also checks authentication feedback, including wrapped API key failures and account-neutral credential errors.

## Submission notes

Before evaluation on **Dec 15**, configure local Firebase values and published database rules, verify a test sign-in and dispatcher flow in Firebase Console, and test the map on an API 35 emulator/device with internet access. Capture screenshots and a 3–5 minute walkthrough that labels the demo route, manual dispatch, and simulated payment honestly.

Before final upload on **Dec 17**, add GitHub collaborator rafiqm-kmu to the repository, save screenshots and the recording, and submit the project ZIP, test results, screenshots, recording, and remaining-issues note to the LMS. Package firebase.properties.example, not firebase.properties, credentials, signing keys, or service-account files.
