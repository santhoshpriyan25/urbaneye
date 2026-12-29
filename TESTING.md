# UrbanEye – Testing Documentation

## 1. Status: be honest about what is verified

| Area | How it's tested | Status |
|---|---|---|
| Backend unit tests (JUnit 5 + Mockito) | `mvn test` | **Passed: 22 tests, 0 failures** |
| Backend compile | `mvn test` (compiles first) | **Passed** |
| Frontend type-check and build | `npm run build` | **Passed** (tsc + vite build, no errors) |
| API end-to-end | Postman collection (assertions included) | Must be run against a live backend + PostgreSQL |
| UI flows | Manual checklist (section 4) | Must be run in the browser |

Build and unit-test results were recorded on 25 Dec 2026. The app was also run against PostgreSQL and the main citizen and admin flows were seen working (registration, report with photo and map, assignment, dashboards, analytics). Postman and the remaining UI checks are still to be filled in below.

## 2. Unit tests (`backend/src/test/java`)

| Test class | What it checks |
|---|---|
| `PriorityServiceTest` | Score formula, LOW/MEDIUM/HIGH/CRITICAL thresholds, caps, age escalation |
| `ComplaintStatusTest` | Allowed and blocked lifecycle transitions |
| `DuplicateDetectionServiceTest` | Nearby same-category match, far/self excluded, ±7-day window query (Mockito), Haversine accuracy |
| `AuthServiceTest` | BCrypt hashing, CITIZEN role forced, duplicate email → 409, wrong password → 401, tampered/foreign JWT rejected |
| `FileStorageServiceTest` | Valid PNG stored, wrong MIME / fake content / oversize rejected |
| `ComplaintServiceTest` | Code generation, full lifecycle → confirm, reopen, invalid transitions, "assign department first", ownership (403), confirm only when resolved |

Run: `cd backend && mvn test`. **Result (25 Dec 2026): 22 tests run, 0 failures, 0 errors, BUILD SUCCESS** (ComplaintStatusTest 2, AuthServiceTest 4, ComplaintServiceTest 7, DuplicateDetectionServiceTest 2, FileStorageServiceTest 2, PriorityServiceTest 5).

## 3. API tests (Postman)
Import `postman/UrbanEye.postman_collection.json` → **Run collection** (keep folder order). The collection saves tokens and IDs automatically.

| # | Request | Expected | Result |
|---|---|---|---|
| 1 | Health | 200 | |
| 2 | Register citizen | 201 + token | |
| 3 | Register with invalid data | 400 + fieldErrors | |
| 4 | Login admin | 200 | |
| 5 | Login wrong password | 401 | |
| 6 | Create complaint (JSON) | 201, code `CP-YYYY-NNNNNN` | |
| 7 | Create nearby complaint | 201 | |
| 8 | Create with photo (attach a JPG in the `images` field first) | 201, image URL | |
| 9 | Create invalid complaint | 400 | |
| 10 | Citizen calls admin API | 403 | |
| 11 | No token | 401 | |
| 12 | SUBMITTED → IN_PROGRESS | 400 (invalid transition) | |
| 13 | → UNDER_REVIEW → assign → IN_PROGRESS | 200, status ASSIGNED after assign | |
| 14 | Duplicates of complaint | ≥ 1 candidate | |
| 15 | Resolve with remark (+ optional photo) | 200 RESOLVED | |
| 16 | Citizen reopens | 200 REOPENED | |
| 17 | Re-resolve, citizen confirms | 200, `citizenVerified: true` | |

Upload validation (manual in Postman): a `.pdf` → 400; a `.txt` renamed to `.png` → 400 "does not match"; a 7 MB image → 413.

## 4. Manual UI checklist

| Flow | Steps | Result |
|---|---|---|
| Registration | Register with a weak password (error), then a valid one → citizen dashboard | |
| Login/roles | Admin login → /admin; citizen visiting /admin is redirected | |
| Report issue | Fill form, add 2 photos, click map / "Use my location", submit → details page | |
| Validation | Submit empty form → inline errors; add a 6th photo / PDF → error | |
| My complaints | Search and status filter work | |
| Admin manage | Filters (status, category, priority, department), sort, pagination | |
| Admin details | Assign → ASSIGNED; status → IN_PROGRESS; resolve with photo | |
| Duplicates | Two reports of the same category ~30 m apart → shown on both | |
| Verification | Citizen sees "Was it fixed?" → reopen → admin re-resolves → citizen confirms with rating | |
| Dashboards | Counts, category chart, map markers coloured by priority | |
| Analytics | All 5 charts render | |
| Responsive | Width < 1024 px → hamburger sidebar; forms usable on mobile | |
| Session | Delete the token in DevTools → next API call redirects to login | |

## 5. Known limitations
- Email notifications are not implemented (P2, listed as future work).
- Duplicate and nearby queries filter in Java after a category + time-window DB query. Fine for a demo; use PostGIS at scale.
- Map tiles need internet access (OpenStreetMap).


---

## 6. Results recorded on 25 Dec 2026

### Automated API script (`postman/run-api-tests.ps1`)
**26 checks: 26 passed, 0 failed.** (The first run showed 1 "fail" because the script expected HTTP 200 for registration; the API correctly returns 201 Created, and the script was corrected.)

Covered: health, validation errors (400), duplicate email (409), wrong password (401), missing token (401), citizen blocked from admin API (403), create complaint (201, priority HIGH score 56), my complaints, detail, citizen dashboard, invalid status jump rejected (400), assign department, IN_PROGRESS, duplicates endpoint, admin filters, confirm-before-resolve rejected (400), resolve, reopen, re-resolve, citizen confirm (`citizenVerified = true`).

### Manual UI checks (screenshots taken)
| Flow | Result |
|---|---|
| Registration: weak password `abc` shows an error; valid password creates the account | Pass |
| Login: wrong credentials show "Invalid email or password" | Pass |
| Report issue with photo and map location | Pass |
| Upload a `.docx` as a photo is rejected | Pass |
| Priority rule breakdown shown (severity 40 + impact 8 + nearby 5 + age 0 = 53) | Pass |
| Admin: assign department, In Progress, resolve with a resolution photo | Pass |
| Citizen: confirm resolution with rating and comment | Pass |
| Citizen: reopen with reason, status becomes REOPENED | Pass |
| Duplicate detection: complaint 2 found 68 m / 49 h from complaint 1 | Pass |
| Admin: mark as duplicate, history shows "Marked as duplicate of CP-2026-000001" | Pass |
| Admin and citizen dashboards, analytics charts, issue map | Pass |
| Complaint history timeline shows each change with user and time | Pass |
| Citizen opening /admin is redirected to the citizen dashboard | Pass |

### Build
`mvn test`: 22 tests, 0 failures. `npm run build`: no errors.


---

## 7. Add-on features (verified closure, SLA, scorecard, "me too", public page)

Recorded 25 Dec 2026.

| Check | Result |
|---|---|
| `mvn test` (backend unit tests, including new SLA, auto-close, support and scorecard tests) | Pass |
| `npm run build` (TypeScript and Vite build) | Pass |
| API script `postman/run-api-tests.ps1`: **45 checks, 45 passed, 0 failed** | Pass |

Verified by the API script:
- Resolving without a photo is rejected (400); resolving with a photo works.
- Public overview works without login and contains no emails.
- Department scorecard works for admin and is blocked for citizens (403).
- Nearby suggestions found; "me too" raised the priority score 56 to 61; reporter name hidden from supporters; duplicate support 409; own complaint 400; support removable.
- With the category SLA set to 0.05 h the complaint became overdue and its priority rose to CRITICAL ("overdue 15", score 71).
- Invalid SLA value rejected (400).

Not covered by automated tests (checked by eye in the browser): the new screens (Department Scorecard, /transparency, the "Already reported nearby?" box, Accountability cards) and the 7-day auto-close, which is covered by a unit test but not run live.
