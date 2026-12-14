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
   - API_KEY: the Web API key under Project settings > General (or the matching Android client’s api_key current_key in google-services.json).
   - APP_ID: the Android app’s App ID / mobilesdk_app_id.
   - PROJECT_ID: the Firebase project ID.
   - DATABASE_URL: the exact HTTPS URL shown under Realtime Database > Data.
5. Publish the rules in database.rules.json to Realtime Database. They let a signed-in passenger create one owner-scoped request, read that passenger’s requests/trips, and submit a constrained cancellation request. Passengers cannot write trip facts.
6. Sync/rebuild after changing Firebase values. Do not commit firebase.properties, passwords, signing keys, service-account files, or other credentials. The template uses API_KEY; Gradle also accepts FIREBASE_API_KEY (or the FIREBASE_API_KEY environment variable) as a fallback, and trims surrounding whitespace/quotes. APP_ID, PROJECT_ID, and DATABASE_URL are still required in firebase.properties. google-services.json is not required by this project; if another setup auto-initializes Firebase from it, the app reuses that default FirebaseApp only when its API key, app ID, and project ID match the properties file.

Without local Firebase values, the app shows a setup message and cloud sign-in/booking is unavailable. The app does not silently create local-only bookings.

## Test Account

This checkout does not provision a Firebase user automatically. Once your own Firebase project is configured, use this dedicated demo account:

- Email: test@campustaxi.edu
- Password: Test1234!

These are shared demo credentials, not a production account. Use them only in the classroom Firebase project and do not reuse the password elsewhere. The app’s form accepts a standard email, a non-empty password, and matching confirmation; the Firebase project’s configured password policy still applies.

Create the account using either method:

1. In Firebase Console, open Authentication > Users > Add user, enter the email and password above, then save. In the app choose Sign in and use the same credentials.
2. In the app choose Create account, enter the email/password, repeat the password in the confirmation field, and register. Firebase signs the account in after successful registration.

Or, from PowerShell in the project root after filling in firebase.properties, run this one-liner. It reads either FIREBASE_API_KEY or this project’s existing API_KEY property, creates the user if needed, signs in to verify it, and prints only the UID:

~~~powershell
$p=Get-Content .\firebase.properties; $l=$p | Where-Object { $_ -match '^(FIREBASE_API_KEY|API_KEY)\s*=' } | Select-Object -First 1; if(-not $l){throw 'firebase.properties must contain FIREBASE_API_KEY or API_KEY'}; $env:FIREBASE_API_KEY=($l -split '=',2)[1].Trim(); if(-not $env:FIREBASE_API_KEY -or $env:FIREBASE_API_KEY -match '^(replace-with|your_)'){throw 'Set the real Firebase Web API key in firebase.properties'}; $b=@{email='test@campustaxi.edu';password='Test1234!';returnSecureToken=$true} | ConvertTo-Json -Compress; $base='https://identitytoolkit.googleapis.com/v1/accounts:'; try { try { $null=Invoke-RestMethod -Uri ($base+'signUp?key='+[uri]::EscapeDataString($env:FIREBASE_API_KEY)) -Method Post -ContentType 'application/json' -Body $b } catch { if($_.ErrorDetails.Message -notmatch 'EMAIL_EXISTS'){throw} }; $s=Invoke-RestMethod -Uri ($base+'signInWithPassword?key='+[uri]::EscapeDataString($env:FIREBASE_API_KEY)) -Method Post -ContentType 'application/json' -Body $b; $uid=$s.localId } finally { $p=$null; $l=$null; $b=$null; $s=$null; Remove-Item Env:FIREBASE_API_KEY -ErrorAction SilentlyContinue }; 'Test account UID: '+$uid
~~~

The REST endpoint follows the [Firebase Authentication REST API](https://firebase.google.com/docs/reference/rest/auth) email/password sign-up and sign-in calls; enable Email/Password first. If sign-in fails after an EMAIL_EXISTS response, the existing account may use a different password; reset it in Firebase Console or choose another dedicated test email. The API key is read locally and is not included in this command text or committed files.

To get the UID, open Authentication > Users in Firebase Console or open the app’s Account tab. To test dispatch, make a booking, copy its request ID from Book, and have the Firebase Console dispatcher create/update trips/<UID>/<requestId>. Publish database.rules.json first; the passenger app cannot write trip status or fare fields.

## Map and simulation notes

The map uses MapLibre Android SDK 11.8.0 and OpenStreetMap raster tiles at https://tile.openstreetmap.org/{z}/{x}/{y}.png; the basemap needs an internet connection. Keep the visible “© OpenStreetMap contributors” attribution. This tile endpoint is provided for a small classroom demonstration; configure a suitable tile provider for wider/public use and do not promise offline map access.

MapConfig.DEMO stays true for the assessed run. The campus-to-station quote is a 1,250 metre, four-minute schematic line between approximate markers, not road guidance. The app does not request device location. Dispatch is performed manually in Firebase Console. The app can display dispatcher-written status and fare updates. Payment is only marked as simulated and never charges money. No driver app, live traffic, scheduling, ratings, or advanced search is included.

## Local verification

The project’s six JVM tests are in app/src/test/java/edu/kmu/campustaxi/DomainTest.kt. Run them with testDebugUnitTest; run the debug APK build with assembleDebug. An API 35 emulator/device with internet access is needed for the manual map/runtime checks; Firebase Console checks require your configured classroom Firebase project.

Audit verification on Dec 14, 2026 used Microsoft OpenJDK 17.0.10: all six JVM tests passed and assembleDebug succeeded. A device/emulator run was not available in this environment because ADB is unavailable. Record the tested device/emulator model and API level here after the manual screen checks.

## Submission notes

Before evaluation on **Dec 15**, configure local Firebase values and published database rules, verify a test sign-in and dispatcher flow in Firebase Console, and test the map on an API 35 emulator/device with internet access. Capture screenshots and a 3–5 minute walkthrough that labels the demo route, manual dispatch, and simulated payment honestly.

Before final upload on **Dec 17**, add GitHub collaborator rafiqm-kmu to the repository, save screenshots and the recording, and submit the project ZIP, test results, screenshots, recording, and remaining-issues note to the LMS. Package firebase.properties.example, not firebase.properties, credentials, signing keys, or service-account files.
