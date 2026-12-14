# Campus Taxi · Individual evaluation

## 01 / Android capstone
# Campus Taxi
Keimyung University · Seongseo, Daegu

- Seongwoo Choi | 5764540
- Project-Based Android App Development with Kotlin | Dec 15, 2026
- edu.kmu.campustaxi | https://github.com/DropGrandswordBrave/Campus-Taxi

> Speaker notes: I’m Seongwoo Choi. I’ll follow one passenger request from the Seongseo campus to the station, then show how the app handles cancellation and keeps a receipt.

## 02 / Scope
# A short ride with a clear outcome
How can a passenger check the price, follow a request and see what happened later?

- Seongseo campus | Pick one of two approximate stops. The passenger selects the direction and group size.
- Keimyung University Station | Preview a schematic 1,250 m trip in either direction. The fixed estimate is four minutes.
- Classroom dispatch | A person updates Firebase Console. The phone shows the outcome and simulates payment locally.

> Speaker notes: The two points model the campus–station connection. There is no location permission, live driver matching or charge. A connected basemap gives context, while a fixed route makes the exercise repeatable.

## 03 / Architecture
# One booking model connects three screens
MVVM · Kotlin 1.9.24 · Android Gradle Plugin 8.7.2 · Gradle 8.9 · JDK 17 · minSdk 26 · targetSdk 35

- Android views | Book, Activity and Account collect state from the same activity-scoped BookingModel.
- BookingModel | StateFlow drives the UI. Coroutines coordinate route previews, pending IDs and trip updates.
- Data services | Firebase Auth + Realtime Database handle identity and dispatch. Room and DataStore keep local state.

> Speaker notes: The minimum SDK is 26 and compile and target SDKs are 35. API 35 is the target, not an upper limit. TaxiApp initializes Firebase and Room. Retrofit handles request JSON, the Firebase SDK listens for trip changes, and MapLibre 11.8.0 draws the map.

## 04 / Navigation
# From Welcome to the passenger controls
AuthActivity opens Welcome when signed out. A saved session goes straight to MainActivity.

- BookFragment | Pick stops, compare rides in a bottom sheet, preview the route and submit.
- HistoryFragment | Open Activity, filter by outcome and tap a completed record for its receipt dialog.
- AccountFragment | View email and UID, change Larger text or sign out. Drawer Settings opens this same screen.

> Speaker notes: MainActivity hosts the bottom navigation and drawer. Help / About explains the simulation. Sign out clears the signed-in task and opens the sign-in form. Back from that form returns to Welcome.

## 05 / Map and fare
# Why does Standard cost 5,400 KRW?
MapLibre 11.8.0 displays raster tiles with visible credit to © OpenStreetMap contributors.

- 1,250 m | The schematic route takes 4 min. Choose 1–4 passengers. Group size does not multiply the fare.
- 5,400 KRW | Standard starts at 4,000 KRW. Two started kilometres add 2 × 700 KRW.
- 7,400 KRW | Large starts at 6,000 KRW. The same distance adds 1,400 KRW.

> Speaker notes: Models.kt rounds the distance up to whole kilometres before adding the charge. The same place at both ends gives no route. MapConfig.DEMO is true, so the estimate works without a routing service. Basemap tiles still need a connection.

## 06 / Realtime data
# Who can change a trip?
Each path ends in /<UID>/<requestId>. The rules deny access by default.

- bookingRequests | A signed-in owner creates a validated request once. Retrofit checks the same ID before a retry.
- trips | The passenger listens for updates. The Console dispatcher writes the status, driver, note and accepted fare.
- cancellationRequests | The owner may request cancellation once for an existing booking. The dispatcher decides the outcome.

> Speaker notes: database.rules.json limits owner reads and rejects extra request fields. There is no passenger write grant under trips. The app checks known statuses and fare bounds. The dispatcher follows the sequence manually, so the rules do not enforce the entire transition graph.

## 07 / Local persistence
# A retry keeps the original request ID
Room stores passenger records by owner. DataStore holds the device’s display preference.

- Before sending | BookingModel saves a Pending row with the UUID and request JSON before contacting Firebase.
- After interruption | On restart, the model loads the pending request and watches the same trip. Retry / reconcile checks for an existing match.
- At a final outcome | Room saves Completed or Other outcomes. Only unpaid completed rows offer simulated payment.

> Speaker notes: The local paid flag survives reopening a receipt. A failed simulation leaves it pending. A new booking clears the pending row after a terminal outcome. The large_text setting is shared on this device and is separate from each user’s trip history.

## 08 / Four-minute walkthrough
# Follow two requests through dispatch
Keep the app beside the Firebase Console. Match the request ID before editing each trip.

- 0:00–1:30 | Sign in, select stops and passengers, compare rides, preview Standard and book once.
- 1:30–2:30 | SEARCHING → ASSIGNED → ARRIVING → IN_PROGRESS → COMPLETED. Accept a cancellation on a second request.
- 2:30–4:00 | Check both history tabs. Simulate failure, retry and reopen Paid. Show Account, switch users and sign out.

> Speaker notes: Play the four-minute recording here. For the second request, Keep ride writes nothing. Request cancellation records intent. The dispatcher must set CANCELLED before it moves to Other outcomes. End by showing the second account’s separate history.

## 09 / Verification
# Nine JVM tests passed
The JDK 17 debug build succeeded. Device checks used an Android API 37 emulator.

- 6 / 6 domain | Fare boundaries, demo prices, invalid distances, terminal states, cancellation timing and demo routes.
- 3 / 3 auth | Wrapped key errors, neutral credential feedback and separate network, provider and policy messages.
- Device checks | Verified sign-in, both Account entry points, Larger text, rotation and sign-out. Live dispatch needs separate evidence.

> Speaker notes: A case mismatch in the API key caused sign-in failure. Specific messages now expose the cause without echoing server text. A compatible switch resolved the Account crash. BookFragment initializes MapLibre before inflation, forwards lifecycle events and checks for stale callbacks. The JVM tests do not exercise Firebase rules or map rendering.

## 10 / Conclusion
# The passenger can trace a booking
A single request ID ties together the estimate, dispatcher updates and local trip record.

- Delivered | A signed-in passenger can compare prices, follow status and revisit the recorded outcome.
- Next for dispatch | Add a driver app, consent-based GPS updates and live road routing with fallback handling.
- Next for payments | Integrate a payment gateway with server verification and receipts before handling real charges.

> Speaker notes: The current project demonstrates a passenger workflow under classroom conditions. My next priority would be a trusted dispatch service that enforces transitions. Real payments and location collection would need separate privacy and security review. Thank you.
