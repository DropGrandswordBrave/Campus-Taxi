# Campus Taxi

Campus Taxi is an Android passenger app for requesting a campus ride and reviewing trip history. It is a compact functional adaptation of the instructor's Figma design, not a pixel-for-pixel reproduction. The app uses classic Android views and ViewBinding.

## Toolchain

- JDK 17 (set Android Studio's **Gradle JDK** to a Java 17 installation)
- Android SDK Platform 35 and Build Tools installed through SDK Manager
- Gradle wrapper 8.9, Android Gradle Plugin 8.7.2, Kotlin and `kapt` 1.9.24
- Java and Kotlin bytecode target 17; minimum Android API 26

Open the project in Android Studio and sync Gradle. From PowerShell, run:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

On macOS/Linux, run `./gradlew testDebugUnitTest assembleDebug`.

## Firebase setup

1. Create a Firebase project and register an Android app with package `edu.kmu.campustaxi`.
2. In Firebase Authentication, enable the **Email/Password** provider.
3. Create a Realtime Database and deploy the rules from `database.rules.json`.
4. Copy `firebase.properties.example` to the untracked root file `firebase.properties` and enter that project's `API_KEY`, `APP_ID`, `PROJECT_ID`, and `DATABASE_URL` values.
5. Sync and rebuild. Never commit `firebase.properties`, service account files, passwords, signing keys, or other credentials.

Without `firebase.properties`, the app builds in local demo mode. Booking requests are saved on the device; Firebase sign-in and cloud dispatch are unavailable. Fare and route values shown in the compact passenger UI are estimates for demonstration and are not a live quote or dispatch confirmation. Enable Firebase and verify the database rules and dispatch flow in the Firebase Console before presenting cloud functionality.

## Submission checklist

- Confirm Firebase Authentication and Realtime Database behavior in the Firebase Console using a test account.
- Capture screenshots of welcome/authentication, booking, history, and account screens.
- Record a 3–5 minute walkthrough, including the demo/cloud behavior that is actually configured.
- Add GitHub collaborator `rafiqm-kmu` in the repository's collaborator settings.
- Submit the project, screenshots, and recording to the LMS before the instructor's deadline.
