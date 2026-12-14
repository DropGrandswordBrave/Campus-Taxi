# Campus Taxi | Four-minute recording plan

**Seongwoo Choi · 5764540 · Dec 15, 2026 evaluation**

Speak the English lines. The Korean cues are short reminders for the presenter. Allow time for each tap and result. Record the actual Android app, with a cropped Console panel beside it during dispatch.

## Before recording

- Use the tested build with `MapConfig.DEMO = true`. Check internet access, map tiles, Email/Password sign-in and the published rules. Prepare two classroom accounts, A and B, and note A’s UID privately. Choose B with no prior rides on this device.
- Finish any pending trip under A. If Book still shows a terminal record, choose **Start a new booking**. Sign out and press Back once to reach Welcome. Open Realtime Database → Data in advance.
- Hide notifications, credential entry, account identifiers, project URLs, tokens and unrelated records. Use consistent labels A1 and A2 for the two request IDs in captions. Keep the last few characters visible only if needed to match the records. Never paste a key into the recording.
- Record the Console actions live. Trim typing and connection waits between actions to fit the time marks. Label any jump cuts. Keep each resulting status visible. Do not substitute design mockups for running screens.

## 0:00–0:30 · Launch and sign in

| Time | Camera and action | English narration | 한국어 큐 |
|---|---|---|---|
| 0:00–0:12 | Launch signed out. Hold Welcome and the campus illustration. | “I’m Seongwoo Choi. Campus Taxi is a passenger app for a classroom journey between Keimyung University and the station.” | 앱 실행, 캠퍼스와 시뮬레이션 안내 |
| 0:12–0:30 | Tap **Sign in** in AuthActivity. Cut around credential entry. Submit as A and hold Book. | “Firebase Authentication identifies the passenger. A returning user with a saved session goes straight to Book.” | A 계정 로그인, 자동 로그인 설명 |

## 0:30–1:30 · Select, preview and book

| Time | Camera and action | English narration | 한국어 큐 |
|---|---|---|---|
| 0:30–0:45 | Hold the map and attribution. Open Pickup and Destination. Choose campus → station. | “MapLibre displays OpenStreetMap tiles. The two markers are approximate demo points. I select them manually without sharing my location.” | 지도 출처, 수동 출발지·목적지 선택 |
| 0:45–1:00 | Tap **Add passenger** to reach two. Tap **Preview route**. Show the line, then scroll to the quote. | “The group can have one to four passengers. This fixed route covers 1,250 metres in four minutes. The line is schematic.” | 2명 선택, 경로 미리보기와 예상 시간 |
| 1:00–1:17 | Tap **Ride: Standard**. Show both bases. Confirm Large, preview again for 7,400. Switch back to Standard, confirm and preview again. | “Both rides add 700 won for each started kilometre. Large costs 7,400 won. I’ll book Standard for 5,400 won. Each change needs a fresh preview.” | 대형·일반 비교, 변경 후 다시 미리보기 |
| 1:17–1:30 | Tap **Book ride** once. Hold the request ID and verify the matching bookingRequests child for A1. | “The phone saves a request ID before sending. I’ll use this same ID to match the dispatcher’s updates.” | 한 번만 예약, 요청 ID 대조 |

## 1:30–2:30 · Live Console dispatch and cancellation

| Time | Camera and action | English narration | 한국어 큐 |
|---|---|---|---|
| 1:30–1:42 | In **Realtime Database → Data**, create the A1 trip with the five fields below. Hold SEARCHING on the phone. | “I’m acting as the dispatcher in Firebase Console. The passenger can read the trip, but only the dispatcher sets its fare and status.” | 콘솔 수동 배차, 검색 상태 확인 |
| 1:42–2:00 | Edit A1 in sequence using revisions 2–5. Show each phone update and the final **Start a new booking** button. | “The demo driver is assigned, arrives and starts the journey. When I mark it completed, the app stores a local record for this passenger.” | 배정 → 도착 중 → 운행 중 → 완료 |
| 2:00–2:13 | Tap **Start a new booking**. Preview and book Standard again. Verify a different ID, A2. Create its own SEARCHING trip. | “For cancellation I create a second request. The completed journey keeps its original ID.” | 새 예약과 별도 ID 생성 |
| 2:13–2:30 | **Cancel ride → Keep ride**. Verify no A2 cancellation. Repeat → **Request cancellation**. Show the reason, then set A2 to CANCELLED, revision 2, note “Cancellation accepted”. | “Keeping the ride writes nothing. Requesting cancellation sends a reason. The trip changes only when the dispatcher accepts.” | 유지와 요청 비교, 콘솔 승인 후 취소 확인 |

### Console cue card · edit test records only

Verify `bookingRequests/<UID>/<requestId>` first. Use the exact same keys under `trips/<UID>/<requestId>`. Add this object **only at the new trip node**, never at the database root. Use numeric fare and revision values. Repeat at A2 with its new ID.

```json
{
  "status": "SEARCHING",
  "fareWon": 5400,
  "driver": "Demo Driver",
  "updatedAt": 1,
  "note": "Waiting for dispatch"
}
```

| A1 status | updatedAt | note |
|---|---:|---|
| SEARCHING | 1 | Waiting for dispatch |
| ASSIGNED | 2 | Driver assigned |
| ARRIVING | 3 | Driver arriving |
| IN_PROGRESS | 4 | Trip started |
| COMPLETED | 5 | Trip finished |

For each update, change the note and revision first, then status. The counter is a demo revision. The receipt’s Saved time comes from the device. Confirm `cancellationRequests/<UID>/<A2>/reason` equals `Passenger requested cancellation`. The passenger can request cancellation while SEARCHING, ASSIGNED or ARRIVING.

## 2:30–3:15 · Activity and receipt

| Time | Camera and action | English narration | 한국어 큐 |
|---|---|---|---|
| 2:30–2:43 | Open **Activity**. Show **Completed**, then **Other outcomes**. Open A2, show no payment and close. | “History separates completed journeys from cancellations and no-driver outcomes. This cancelled ride has no payment action.” | 완료·기타 결과 비교, 취소 건 결제 불가 |
| 2:43–2:58 | Return to **Completed**. Open A1. Hold the accepted fare. Tap **Simulate failure** and reopen the same row. | “The accepted fare comes from the dispatcher. A failed simulation leaves payment pending, so I can try again.” | 실패 후 같은 기록에서 대기 상태 확인 |
| 2:58–3:15 | Tap **Simulate paid**. Reopen A1. Hold Paid, absence of a second payment button and the no-charge notice. Close. | “The paid flag is stored in Room on this device. Reopening the record shows Paid. No money has moved.” | 모의 결제, 재결제 불가와 실제 청구 없음 |

## 3:15–4:00 · Account, drawer and account switch

| Time | Camera and action | English narration | 한국어 큐 |
|---|---|---|---|
| 3:15–3:28 | Open **Account**, mask email and UID values but keep labels. Toggle **Larger text for booking status**. Show preview and Book status. | “Account identifies the passenger. The larger status text is a device preference saved in DataStore.” | 계정 정보 마스킹, 글자 크기 변경 |
| 3:28–3:40 | Drawer → **Settings**. Reopen drawer → **Help / About**. Tap OK and **Sign out**. | “Settings opens Account. Help describes manual pickup and classroom dispatch. Signing out takes me to the sign-in form.” | 설정과 도움말 확인, 로그아웃 |
| 3:40–4:00 | Sign in as B off camera, show **Activity** and both tabs. Confirm A1/A2 are absent. **Account → Sign out**. End on Sign in. | “This second account has separate history. The first passenger’s two records stay private. I’ll sign out to finish the demo.” | B 계정 내역 분리 확인 후 로그아웃 |

## Required screenshots checklist

Capture these six images from the running Android app as specified on pages 47–49. Use the filenames below unless the instructor supplies a naming convention. Keep attribution visible where the map appears.

- [ ] `01_welcome.png` — Campus Taxi, campus name, Sign in and Create account.
- [ ] `02_booking_demo_route.png` — campus and station markers, schematic line, attribution and Standard estimate. Use Android scrolling capture if needed.
- [ ] `03_ride_sheet.png` — both ride choices, bases and Confirm.
- [ ] `04_active_trip.png` — A1 at ASSIGNED or ARRIVING with driver, note and Cancel ride.
- [ ] `05_cancellation.png` — A2 with CANCELLED and “Cancellation accepted” visible after the Console update.
- [ ] `06_receipt.png` — reopened A1, COMPLETED, 5,400 KRW, Paid and no-charge message.

## LMS handoff · Dec 17

Attach the six screenshots, a four-minute `Campus_Taxi_Demo.mp4`, project ZIP, test results and remaining-issues list. Include the deck for evaluation. The ZIP should contain source, wrapper, build scripts, rules, README and the example configuration only. Exclude local configuration, signing material, generated builds and Git history. Check the final playback, screenshot readability and account masking before upload. The recording and six captures are separate evidence to collect.
