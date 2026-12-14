# Campus Taxi | Test and verification report

**Seongwoo Choi · 5764540**

Project-Based Android App Development with Kotlin · Keimyung University

Individual evaluation · 15 December 2026 · [Campus-Taxi](https://github.com/DropGrandswordBrave/Campus-Taxi)

## Result

**9 passed · 0 failed · 0 errors · 0 skipped.** The debug APK built successfully. This run verifies the JVM suite and packaging. Firebase deployment and a complete dispatcher-led trip require separate evidence.

| Build record | Value |
|---|---|
| Application | `edu.kmu.campustaxi` · version 1.0 (1) · code revision `d9d9c84` |
| Run | 14 December 2026, 15:39 KST · Windows · Microsoft OpenJDK 17.0.10 |
| Toolchain | Gradle 8.9 · Android Gradle Plugin 8.7.2 · Kotlin 1.9.24 · Java/Kotlin target 17 |
| Android | minSdk 26 · compileSdk 35 · targetSdk 35 |
| Execution | 1 min 30 s · BUILD SUCCESSFUL · re-executed tasks |
| HTML evidence | `app/build/reports/tests/testDebugUnitTest/index.html` |
| XML evidence | `app/build/test-results/testDebugUnitTest/TEST-edu.kmu.campustaxi.{DomainTest,AuthFailureTest}.xml` |
| Local build | `app/build/outputs/apk/debug/app-debug.apk` · 53,518,558 bytes |
| APK SHA-256 | `8BEEFFFDBF10B5FC1A3690FE6DBB6FEB3C402DAF558A469DBA0E3B8E5E1E6E3A` |

Run from the project root in PowerShell with JDK 17 selected.

```powershell
.\gradlew.bat testDebugUnitTest --rerun-tasks assembleDebug
```

The two compiler warnings concern deprecated MapLibre MarkerOptions and PolylineOptions imports in BookFragment.kt. The configured APK embeds local Firebase client settings. Keep it outside the public submission package.

## Test cases

JUnit 4.13.2 · `app/src/test/java/edu/kmu/campustaxi/` · results read from the newly generated XML suites.

### DomainTest · 6 passed in 1.587 s

| Test | Assertion verified | Result |
|---|---|---|
| kilometreBoundary | Standard costs 4,700 / 5,400 / 6,800 KRW at 1,000 / 1,001 / 3,200 m. | Pass |
| demoFare | 1,250 m costs 5,400 KRW for Standard and 7,400 for Large. | Pass |
| invalidDistances | −1, 0 and 100,001 m throw IllegalArgumentException. | Pass |
| terminalStatesNeverAdvance | canMove rejects every known successor from COMPLETED, CANCELLED and NO_DRIVERS. | Pass |
| cancellationWindow | SEARCHING and ARRIVING permit a request. IN_PROGRESS and COMPLETED reject it. | Pass |
| demoRoutes | Equal and unknown endpoints return null. Campus → station returns 1,250 m with the two expected points. | Pass |

### AuthFailureTest · 3 passed in 0.037 s

| Test | Assertion verified | Result |
|---|---|---|
| recognizesWrappedKeyFailureWithoutEchoingServerText | Wrapped invalid-key text gives a current_key hint without leaking the private detail. | Pass |
| credentialsDoNotRevealWhetherAnAccountExists | Missing-user, wrong-password and invalid-credential errors give identical feedback. | Pass |
| separatesNetworkProviderAndPolicyFailures | Connection, provider and weak-password messages differ. Unknown details stay hidden. | Pass |

The fare rule in Models.kt adds 700 KRW per started kilometre. The 4-minute duration is defined in Routes.kt. The route test asserts distance and endpoints only. The auth tests run the message mapper locally.

## Security rules review

Parsed `database.rules.json` as JSON and checked the default-deny root, exact owner read conditions, create-only write conditions, unknown-field rejection and lack of a passenger trip write grant. Compared field validators with Models.kt and Cloud.kt. **Static review only.** Deployment, authentication enforcement and live allow/deny responses were not tested by the JVM suite.

| Path under the database root | Expected behavior from the checked-in rules |
|---|---|
| `bookingRequests/<UID>/<requestId>` | Authenticated owner creates once. Requires eight fields, labels of 1–200 characters, standard/large, integer count 1–4, latitude ±90 and longitude ±180. Rejects extra fields. |
| `trips/<UID>/<requestId>` | Owner reads the trip. No client write grant. The privileged classroom dispatcher controls status and accepted fare. |
| `cancellationRequests/<UID>/<requestId>` | Owner creates once only when that booking exists. Only the exact reason “Passenger requested cancellation” is accepted. |

Owner rules operate at UID level for reads. Test a signed-out read and a different UID read for denial. With the owner, check valid creation, duplicate writes, deletion, invalid counts, additional fields, direct trip updates and cancellation without a booking. Only valid first creates should succeed. Use isolated classroom test records. The client checks cancellation timing and validates known trip states and fare bounds. The rules do not enforce the transition graph or cancellation window.

## Android observations and remaining checks

Prior development checks on Medium Phone API 37 verified a corrected case-sensitive Firebase key, sign-in to Book, Account via both navigation paths, larger text across navigation, rotation of registration, sign-out and signed-out relaunch. The Account crash was traced to switch measurement and resolved with SwitchMaterial. BookFragment initializes MapLibre before inflation, forwards lifecycle callbacks and guards stale map callbacks. These are separate observations and code checks from the fresh JVM run.

Before final handoff, capture or record the following checks from capstone pages 45–49.

- [ ] Complete A1 through Console, observe each state, simulate failure then Paid, and reopen the receipt offline.
- [ ] For A2 check Keep ride, request cancellation, accept it and verify Other outcomes has no payment action. Separately verify rejection after departure and NO_DRIVERS using new requests.
- [ ] Restart while pending, retry offline, reconnect and reconcile. Compare IDs in Room-backed UI and Console. Confirm only one request exists before claiming recovery.
- [ ] Verify the preference after process restart, keyboard visibility, registration, reset with an accessible inbox and two-account isolation. Check the deployed rules with the negative cases above.
- [ ] Attach the six Android screenshots and recording described in `demo_video_script.md`. Record unresolved discrepancies alongside the evidence.

**Known limits.** The markers and 1,250 m line are approximate. Tiles need internet. Console dispatch is manual, payments are simulated, and local receipts stay on the device. Live GPS, automated matching and production payment handling are outside this build.
